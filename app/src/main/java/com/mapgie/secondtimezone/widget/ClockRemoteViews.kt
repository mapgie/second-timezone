package com.mapgie.secondtimezone.widget

import android.app.PendingIntent
import android.appwidget.AppWidgetManager
import android.content.Context
import android.content.res.ColorStateList
import android.graphics.Color
import android.graphics.drawable.Icon
import android.os.Bundle
import android.text.format.DateFormat
import android.util.SizeF
import android.util.TypedValue
import android.view.View
import android.view.ViewGroup
import android.widget.RemoteViews
import com.mapgie.secondtimezone.R
import com.mapgie.secondtimezone.data.model.ClockConfig
import com.mapgie.secondtimezone.data.model.DateWindow
import com.mapgie.secondtimezone.data.model.DateDisplay
import com.mapgie.secondtimezone.data.model.DayNightIndicator
import com.mapgie.secondtimezone.data.model.DigitalArrangement
import com.mapgie.secondtimezone.data.model.DigitalLayout
import com.mapgie.secondtimezone.data.model.DigitalPatterns
import com.mapgie.secondtimezone.data.model.SubDial
import com.mapgie.secondtimezone.data.model.TimeWindow
import com.mapgie.secondtimezone.data.model.sixOClockFor
import com.mapgie.secondtimezone.data.model.timeWindowPatterns
import com.mapgie.secondtimezone.data.model.FaceLabel
import com.mapgie.secondtimezone.data.model.LabelFont
import com.mapgie.secondtimezone.data.model.dialSizeFor
import com.mapgie.secondtimezone.data.model.faceLabelFor
import com.mapgie.secondtimezone.data.model.isSunday
import com.mapgie.secondtimezone.data.model.sundayRed
import java.time.Instant
import com.mapgie.secondtimezone.data.model.cityName
import com.mapgie.secondtimezone.data.model.dateWindowFor
import com.mapgie.secondtimezone.data.model.digitalLayoutFor
import com.mapgie.secondtimezone.data.model.digitalPatterns
import com.mapgie.secondtimezone.data.model.digitalTimeHeightDp
import com.mapgie.secondtimezone.data.model.ghostColor
import com.mapgie.secondtimezone.data.model.segmentDigits
import com.mapgie.secondtimezone.data.model.segmentGhostDigits
import com.mapgie.secondtimezone.data.model.segmentTimeText
import com.mapgie.secondtimezone.data.model.shownAt
import java.time.ZoneId
import java.util.Locale

/**
 * Builds a widget's views from its [ClockConfig].
 *
 * The clock is the platform AnalogClock, so the launcher ticks it: no alarms, no
 * redraws from this app, no battery cost. Its dial and hands are the generated
 * white vectors, coloured by tint lists, and its timezone is set by id, so it
 * follows daylight saving on its own. The digital face is the same idea with TextClocks.
 *
 * The exception is the LCD and LED faces: their digits are pictures, set here for the
 * minute being built and redrawn each minute ([MinuteRedraw]). Without leave to redraw,
 * they are built as the Digital face instead, with "Tap to allow alarms" under the clock
 * and a tap that opens the clock's settings at the question ([ClockConfig.askingForRedraw]).
 */
object ClockRemoteViews {

    /**
     * The widget's views. Everything placed by arithmetic (the date window on the 3 o'clock
     * radius, the sub-dial towards 6, the label towards 12, the digits filling the
     * background) needs the widget's size, so the result maps each size the launcher may
     * show the widget at to its own views; the launcher picks the closest one itself.
     *
     * A clock that fades to its night colours is built in the colours of the moment
     * ([shownAt]); WidgetRefresh rebuilds it at each step of the fade.
     */
    fun build(context: Context, appWidgetId: Int, stored: ClockConfig, options: Bundle?): RemoteViews {
        val fontScale = context.resources.configuration.fontScale
        val now = Instant.now()
        val shown = stored.shownAt(now)
        val waiting = shown.redrawnEveryMinute && !MinuteRedraw.allowed(context)
        val config = if (waiting) shown.askingForRedraw() else shown
        if (config.face.isDigital) {
            val twelveHour = config.hourFormat.isTwelveHour(DateFormat.is24HourFormat(context))
            return perSize(options) { s ->
                val layout = digitalLayoutFor(config, s.width, s.height, fontScale, twelveHour)
                val label = if (config.labelOnFace) faceLabelFor(layout) else null
                buildDigital(context, appWidgetId, config, layout, label, twelveHour, now, askingForRedraw = waiting)
            }
        }
        val placed = config.hasDateWindow || config.labelOnFace || config.hasSubDial || config.hasTimeWindow
        if (!placed) return buildSized(context, appWidgetId, config, null, null, null, null, now)
        return perSize(options) { s ->
            val dial = dialSizeFor(s.width, s.height, config.labelBelow, fontScale)
            val date = if (config.hasDateWindow) {
                dateWindowFor(s.width, s.height, config.labelBelow, fontScale, config.showsWeekday)
            } else null
            val label = if (config.labelOnFace) faceLabelFor(dial) else null
            // The time in digits and the small dial, the digits above when both fit.
            val six = sixOClockFor(config, dial)
            buildSized(context, appWidgetId, config, date, label, six.subDial, six.timeWindow, now)
        }
    }

    private fun perSize(options: Bundle?, build: (SizeF) -> RemoteViews): RemoteViews {
        val sizes = widgetSizes(options)
        return if (sizes.size == 1) build(sizes.first()) else RemoteViews(sizes.associateWith(build))
    }

    /** Sizes (dp) the launcher reports for this widget, newest API first. */
    private fun widgetSizes(options: Bundle?): List<SizeF> {
        @Suppress("DEPRECATION")
        val reported = options?.getParcelableArrayList<SizeF>(AppWidgetManager.OPTION_APPWIDGET_SIZES)
        if (!reported.isNullOrEmpty()) return reported.distinct().take(MAX_SIZES)

        // Older launchers: portrait is narrowest by tallest, landscape widest by shortest.
        val minW = options?.getInt(AppWidgetManager.OPTION_APPWIDGET_MIN_WIDTH) ?: 0
        val maxW = options?.getInt(AppWidgetManager.OPTION_APPWIDGET_MAX_WIDTH) ?: 0
        val minH = options?.getInt(AppWidgetManager.OPTION_APPWIDGET_MIN_HEIGHT) ?: 0
        val maxH = options?.getInt(AppWidgetManager.OPTION_APPWIDGET_MAX_HEIGHT) ?: 0
        if (minW <= 0 || maxH <= 0) return listOf(SizeF(DEFAULT_SIZE_DP, DEFAULT_SIZE_DP))
        return listOf(SizeF(minW.toFloat(), maxH.toFloat()), SizeF(maxW.toFloat(), minH.toFloat())).distinct()
    }

    private fun buildSized(
        context: Context,
        appWidgetId: Int,
        config: ClockConfig,
        date: DateWindow?,
        faceLabel: FaceLabel?,
        subDial: SubDial?,
        timeWindow: TimeWindow?,
        now: Instant,
    ): RemoteViews {
        // A separate layout for the second hand: the launcher re-applies an update to the
        // existing view when the layout id is unchanged, so a hand set once would linger
        // after the toggle is turned off. A different layout forces a fresh inflate.
        val layout = if (config.secondsShown) R.layout.widget_clock_seconds else R.layout.widget_clock
        val views = RemoteViews(context.packageName, layout)
        val face = checkNotNull(config.drawables) { "${config.face} has no hands" }

        // The dated dial leaves 3 o'clock clear for the window.
        views.setIcon(R.id.clock, "setDial", Icon.createWithResource(context, face.dial))
        views.setIcon(R.id.clock, "setHourHand", Icon.createWithResource(context, face.hour))
        views.setIcon(R.id.clock, "setMinuteHand", Icon.createWithResource(context, face.minute))
        views.setColorStateList(R.id.clock, "setDialTintList", tint(config.markColor))
        views.setColorStateList(R.id.clock, "setHourHandTintList", tint(config.handColor))
        views.setColorStateList(R.id.clock, "setMinuteHandTintList", tint(config.handColor))
        if (config.secondsShown) {
            views.setIcon(R.id.clock, "setSecondHand", Icon.createWithResource(context, face.second))
            views.setColorStateList(R.id.clock, "setSecondHandTintList", tint(config.secondColor))
        }
        views.setString(R.id.clock, "setTimeZone", config.zoneId)
        applyRim(views, config, face.rim)

        applyDateWindow(context, views, config, date, now)
        applySubDial(views, config, subDial, now)
        applyTimeWindow(context, views, config, timeWindow)
        applyFaceLabel(views, config, faceLabel)
        applyCommon(context, views, appWidgetId, config)
        return views
    }

    /**
     * The ring round the edge, under the hands, in its own colour or the markings'. Set either way:
     * the host re-applies an update onto the views it has, so a rim turned off would linger.
     */
    private fun applyRim(views: RemoteViews, config: ClockConfig, rim: Int?) {
        if (rim == null) {
            views.setViewVisibility(R.id.clock_rim, View.GONE)
            return
        }
        views.setViewVisibility(R.id.clock_rim, View.VISIBLE)
        views.setImageViewResource(R.id.clock_rim, rim)
        views.setColorStateList(R.id.clock_rim, "setImageTintList", tint(config.rimShown))
    }

    private fun applyDateWindow(context: Context, views: RemoteViews, config: ClockConfig, date: DateWindow?, now: Instant) {
        if (date == null) {
            views.setViewVisibility(R.id.date_window, View.GONE)
            return
        }
        views.setViewVisibility(R.id.date_window, View.VISIBLE)
        views.setString(R.id.date, "setTimeZone", config.zoneId)
        views.setTextColor(R.id.date, config.markColor)
        views.setColorStateList(R.id.date_window, "setBackgroundTintList", tint(config.markColor))
        views.setTextViewTextSize(R.id.date, TypedValue.COMPLEX_UNIT_DIP, date.textDp)
        // Equal space left and right inside the frame, scaled with the text.
        val side = px(context, date.sidePaddingDp)
        views.setViewPadding(R.id.date_window, side, px(context, 1f), side, px(context, 1f))
        if (config.showsWeekday) {
            views.setViewVisibility(R.id.window_day, View.VISIBLE)
            views.setString(R.id.window_day, "setTimeZone", config.zoneId)
            views.setTextViewTextSize(R.id.window_day, TypedValue.COMPLEX_UNIT_DIP, date.textDp)
            views.setViewLayoutMargin(R.id.window_day, RemoteViews.MARGIN_END, date.gapDp, TypedValue.COMPLEX_UNIT_DIP)
            views.setTextColor(R.id.window_day, weekdayColor(config, now))
            // Snug to the day number beside it.
            views.setViewLayoutWidth(R.id.date, ViewGroup.LayoutParams.WRAP_CONTENT.toFloat(), TypedValue.COMPLEX_UNIT_PX)
        } else {
            views.setViewVisibility(R.id.window_day, View.GONE)
            // On its own, one width for "3" and "14" keeps the frame from jumping.
            views.setViewLayoutWidth(R.id.date, date.dayOnlyWidthDp, TypedValue.COMPLEX_UNIT_DIP)
        }
        // Centred on the dial, then pushed right along the 3 o'clock radius.
        // MARGIN_LEFT, not START: 3 o'clock is on the right in every language.
        views.setViewLayoutMargin(R.id.date_window, RemoteViews.MARGIN_LEFT, date.offsetDp, TypedValue.COMPLEX_UNIT_DIP)
    }

    /**
     * A TextClock cannot recolour itself at midnight, so WidgetRefresh rebuilds the widget
     * when Sunday starts and ends in this clock's timezone.
     */
    private fun weekdayColor(config: ClockConfig, now: Instant): Int =
        if (isSunday(config.zoneId, now)) sundayRed(config.faceColor) else config.markColor

    /** The day/night sub-dial towards 6 o'clock; WidgetRefresh redraws it at 6:00 and 18:00. */
    private fun applySubDial(views: RemoteViews, config: ClockConfig, sub: SubDial?, now: Instant) {
        if (sub == null) {
            views.setViewVisibility(R.id.subdial, View.GONE)
            return
        }
        views.setViewVisibility(R.id.subdial, View.VISIBLE)
        views.setViewLayoutWidth(R.id.subdial, sub.diameterDp, TypedValue.COMPLEX_UNIT_DIP)
        views.setViewLayoutHeight(R.id.subdial, sub.diameterDp, TypedValue.COMPLEX_UNIT_DIP)
        // FrameLayout centres it, then a top margin moves it down by that much.
        views.setViewLayoutMargin(R.id.subdial, RemoteViews.MARGIN_TOP, sub.offsetDp, TypedValue.COMPLEX_UNIT_DIP)
        views.setViewLayoutWidth(R.id.subdial_icon, sub.iconDp, TypedValue.COMPLEX_UNIT_DIP)
        views.setViewLayoutHeight(R.id.subdial_icon, sub.iconDp, TypedValue.COMPLEX_UNIT_DIP)

        val look = indicatorLook(config, now)
        views.setImageViewResource(R.id.subdial_bg, R.drawable.indicator_ring)
        views.setColorStateList(R.id.subdial_bg, "setImageTintList", tint(look.background))
        if (look.text != null) {
            views.setViewVisibility(R.id.subdial_icon, View.GONE)
            views.setViewVisibility(R.id.subdial_text, View.VISIBLE)
            views.setTextViewText(R.id.subdial_text, look.text)
            views.setTextColor(R.id.subdial_text, look.foreground)
            views.setTextViewTextSize(R.id.subdial_text, TypedValue.COMPLEX_UNIT_DIP, sub.textDp)
        } else {
            views.setViewVisibility(R.id.subdial_text, View.GONE)
            views.setViewVisibility(R.id.subdial_icon, View.VISIBLE)
            views.setImageViewResource(R.id.subdial_icon, look.icon)
            views.setColorStateList(R.id.subdial_icon, "setImageTintList", tint(look.foreground))
        }
    }

    /**
     * The time in digits towards 6 o'clock, above the small dial when both show: this
     * clock's time, or the phone's. TextClocks, so the launcher ticks them and the window
     * needs no refresh.
     */
    private fun applyTimeWindow(context: Context, views: RemoteViews, config: ClockConfig, window: TimeWindow?) {
        if (window == null) {
            views.setViewVisibility(R.id.time_window, View.GONE)
            return
        }
        views.setViewVisibility(R.id.time_window, View.VISIBLE)
        val patterns = timeWindowPatterns(config.hourFormat)
        for (id in intArrayOf(R.id.window_time, R.id.window_ampm)) {
            // Null for the phone's time: a TextClock with no zone follows the phone's, and
            // changes with it on a trip. Always set: the launcher may re-apply this to a
            // view that still holds the clock's own zone.
            views.setString(id, "setTimeZone", config.timeWindowZoneId)
            views.setTextColor(id, config.miniText)
        }
        views.setCharSequence(R.id.window_time, "setFormat12Hour", patterns.time12)
        views.setCharSequence(R.id.window_time, "setFormat24Hour", patterns.time24)
        views.setCharSequence(R.id.window_ampm, "setFormat12Hour", patterns.ampm12)
        views.setCharSequence(R.id.window_ampm, "setFormat24Hour", patterns.ampm24)
        views.setTextViewTextSize(R.id.window_time, TypedValue.COMPLEX_UNIT_DIP, window.textDp)
        views.setTextViewTextSize(R.id.window_ampm, TypedValue.COMPLEX_UNIT_DIP, window.ampmTextDp)
        // The fill is clear unless chosen; set either way, as the host re-applies updates.
        views.setColorStateList(R.id.time_window, "setBackgroundTintList", tint(config.miniFillColor ?: Color.TRANSPARENT))
        views.setColorStateList(R.id.time_window_frame, "setBackgroundTintList", tint(config.miniRim))
        val side = px(context, window.sidePaddingDp)
        views.setViewPadding(R.id.time_window_frame, side, px(context, 1f), side, px(context, 1f))
        // FrameLayout centres it, then a top margin moves it down by that much.
        views.setViewLayoutMargin(R.id.time_window, RemoteViews.MARGIN_TOP, window.offsetDp, TypedValue.COMPLEX_UNIT_DIP)
    }

    private fun buildDigital(
        context: Context,
        appWidgetId: Int,
        config: ClockConfig,
        layout: DigitalLayout,
        faceLabel: FaceLabel?,
        twelveHour: Boolean,
        now: Instant,
        askingForRedraw: Boolean,
    ): RemoteViews {
        // One layout per style: a widget cannot change a view's font.
        val views = RemoteViews(context.packageName, config.digits.layout)
        val patterns = digitalPatterns(config.hourFormat, config.secondsShown, config.digits)

        // The background is a panel fitted around the time (DigitalLayout), not a square:
        // a plain rectangle the size of the column, its corners rounded through its outline.
        for (id in intArrayOf(R.id.digital_box, R.id.clock_bg)) {
            views.setViewLayoutWidth(id, layout.panelWidthDp, TypedValue.COMPLEX_UNIT_DIP)
            views.setViewLayoutHeight(id, layout.panelHeightDp, TypedValue.COMPLEX_UNIT_DIP)
        }
        views.setViewOutlinePreferredRadius(R.id.clock_bg, layout.cornerDp, TypedValue.COMPLEX_UNIT_DIP)

        if (config.digits.segment) {
            applySegmentTime(views, config, layout, twelveHour, now)
        } else {
            // TextClock picks the 12- or 24-hour pattern from the phone's setting; a forced
            // format puts the same pattern in both.
            views.setCharSequence(R.id.digital_time, "setFormat12Hour", patterns.time12)
            views.setCharSequence(R.id.digital_time, "setFormat24Hour", patterns.time24)
            views.setString(R.id.digital_time, "setTimeZone", config.zoneId)
            views.setTextColor(R.id.digital_time, config.handColor)
            views.setTextViewTextSize(R.id.digital_time, TypedValue.COMPLEX_UNIT_DIP, layout.timeTextDp)
        }
        views.setCharSequence(R.id.digital_ampm, "setFormat12Hour", patterns.ampm12)
        views.setCharSequence(R.id.digital_ampm, "setFormat24Hour", patterns.ampm24)

        // "14 Dec" in the phone's language and order; the weekday is its own view so it
        // can turn red on Sundays.
        val datePattern = DateFormat.getBestDateTimePattern(Locale.getDefault(), "dMMM")
        for (id in intArrayOf(R.id.digital_date, R.id.side_date)) {
            views.setCharSequence(id, "setFormat12Hour", datePattern)
            views.setCharSequence(id, "setFormat24Hour", datePattern)
        }

        for (id in DIGITAL_CLOCKS) views.setString(id, "setTimeZone", config.zoneId)
        views.setTextColor(R.id.digital_ampm, config.markColor)
        views.setTextColor(R.id.digital_date, config.markColor)
        views.setTextViewTextSize(R.id.digital_ampm, TypedValue.COMPLEX_UNIT_DIP, layout.ampmTextDp)

        applyDigitalExtras(views, config, layout, patterns, twelveHour, now)
        applyFaceLabel(views, config, faceLabel)
        val panel = if (config.shape.background != null) R.drawable.digital_panel else null
        applyCommon(context, views, appWidgetId, config, panel, askingForRedraw)
        return views
    }

    /**
     * The LCD or LED time at [now] in the clock's timezone: each place its unlit segments
     * (an 8, or a 1 for a 12-hour clock's first place) with the lit digit over them, sized
     * from the style's advances so the row is the width the layout arithmetic expects.
     * Opacity goes through the image alpha, not the tint (see applyCommon).
     */
    private fun applySegmentTime(
        views: RemoteViews,
        config: ClockConfig,
        layout: DigitalLayout,
        twelveHour: Boolean,
        now: Instant,
    ) {
        val style = config.digits
        val pictures = checkNotNull(style.segmentDrawables) { "$style has no digit pictures" }
        val time = now.atZone(ZoneId.of(config.zoneId)).toLocalTime()
        val lit = segmentDigits(time, twelveHour)
        val unlit = segmentGhostDigits(twelveHour)
        val height = digitalTimeHeightDp(layout, style)
        val ink = tint(opaque(config.handColor))
        val litAlpha = Color.alpha(config.handColor)
        val unlitAlpha = Color.alpha(ghostColor(config.handColor, style.ghostAlpha))

        fun paint(id: Int, alpha: Int) {
            views.setColorStateList(id, "setImageTintList", ink)
            views.setInt(id, "setImageAlpha", alpha)
        }
        SEGMENT_PLACES.forEachIndexed { i, place ->
            views.setViewLayoutWidth(place.frame, layout.timeTextDp * style.digitEm, TypedValue.COMPLEX_UNIT_DIP)
            views.setViewLayoutHeight(place.frame, height, TypedValue.COMPLEX_UNIT_DIP)
            views.setImageViewResource(place.unlit, pictures.digits[unlit[i]])
            paint(place.unlit, unlitAlpha)
            val digit = lit[i]
            if (digit == null) {
                // INVISIBLE, not GONE: the dark place keeps its width.
                views.setViewVisibility(place.lit, View.INVISIBLE)
            } else {
                views.setViewVisibility(place.lit, View.VISIBLE)
                views.setImageViewResource(place.lit, pictures.digits[digit])
                paint(place.lit, litAlpha)
            }
        }
        views.setViewLayoutWidth(R.id.segment_colon, layout.timeTextDp * style.colonEm, TypedValue.COMPLEX_UNIT_DIP)
        views.setViewLayoutHeight(R.id.segment_colon, height, TypedValue.COMPLEX_UNIT_DIP)
        views.setImageViewResource(R.id.segment_colon, pictures.colon)
        paint(R.id.segment_colon, litAlpha)
        views.setContentDescription(R.id.segment_time, segmentTimeText(time, twelveHour))
    }

    /** One place of a segment time: its frame, unlit segments and lit digit. */
    private class SegmentPlace(val frame: Int, val unlit: Int, val lit: Int)

    private val SEGMENT_PLACES = listOf(
        SegmentPlace(R.id.segment_place_1, R.id.segment_ghost_1, R.id.segment_digit_1),
        SegmentPlace(R.id.segment_place_2, R.id.segment_ghost_2, R.id.segment_digit_2),
        SegmentPlace(R.id.segment_place_3, R.id.segment_ghost_3, R.id.segment_digit_3),
        SegmentPlace(R.id.segment_place_4, R.id.segment_ghost_4, R.id.segment_digit_4),
    )

    /**
     * The weekday, AM/PM, date and day/night indicator: AM/PM after the time and the rest on
     * a line under it, or in columns beside it ([DigitalArrangement.SIDES]). The layout is
     * re-applied, not re-inflated, so every view's visibility is set either way.
     */
    private fun applyDigitalExtras(
        views: RemoteViews,
        config: ClockConfig,
        layout: DigitalLayout,
        patterns: DigitalPatterns,
        twelveHour: Boolean,
        now: Instant,
    ) {
        val beside = layout.arrangement == DigitalArrangement.SIDES
        val hasDate = config.date != DateDisplay.NONE
        val hasIndicator = config.indicator != DayNightIndicator.NONE
        val look = if (hasIndicator) indicatorLook(config, now) else null
        val weekday = weekdayColor(config, now)
        fun visible(show: Boolean) = if (show) View.VISIBLE else View.GONE

        // Under the time.
        val noAmPm = patterns.ampm12.isEmpty() && patterns.ampm24.isEmpty()
        views.setViewVisibility(R.id.digital_ampm, visible(!beside && !noAmPm))
        views.setViewVisibility(R.id.digital_date_row, visible(!beside && (hasDate || hasIndicator)))
        val text = layout.dateTextDp
        views.setViewVisibility(R.id.digital_date, visible(hasDate))
        views.setTextViewTextSize(R.id.digital_date, TypedValue.COMPLEX_UNIT_DIP, text)
        views.setViewVisibility(R.id.digital_weekday, visible(config.showsWeekday))
        views.setTextViewTextSize(R.id.digital_weekday, TypedValue.COMPLEX_UNIT_DIP, text)
        views.setTextColor(R.id.digital_weekday, weekday)
        applyIndicator(views, R.id.digital_indicator, R.id.digital_offset, if (beside) null else look, text)

        // Beside the time: weekday over AM/PM on the left, indicator over date on the right.
        val side = layout.sideTextDp
        views.setViewVisibility(R.id.side_left, visible(beside && (config.showsWeekday || twelveHour)))
        views.setViewVisibility(R.id.side_right, visible(beside && (hasDate || hasIndicator)))
        views.setViewLayoutMargin(R.id.side_left, RemoteViews.MARGIN_END, layout.sideGapDp, TypedValue.COMPLEX_UNIT_DIP)
        views.setViewLayoutMargin(R.id.side_right, RemoteViews.MARGIN_START, layout.sideGapDp, TypedValue.COMPLEX_UNIT_DIP)
        views.setViewVisibility(R.id.side_weekday, visible(config.showsWeekday))
        views.setTextColor(R.id.side_weekday, weekday)
        views.setViewVisibility(R.id.side_ampm, visible(twelveHour))
        views.setTextColor(R.id.side_ampm, config.markColor)
        views.setViewVisibility(R.id.side_date, visible(hasDate))
        views.setTextColor(R.id.side_date, config.markColor)
        for (id in intArrayOf(R.id.side_weekday, R.id.side_ampm, R.id.side_date)) {
            views.setTextViewTextSize(id, TypedValue.COMPLEX_UNIT_DIP, side)
        }
        applyIndicator(views, R.id.side_indicator, R.id.side_offset, if (beside) look else null, side)
    }

    /** A day/night indicator as an icon ([iconId]) or a time difference ([textId]), or neither. */
    private fun applyIndicator(views: RemoteViews, iconId: Int, textId: Int, look: IndicatorLook?, textDp: Float) {
        val showText = look?.text != null
        val showIcon = look != null && !showText
        views.setViewVisibility(textId, if (showText) View.VISIBLE else View.GONE)
        views.setViewVisibility(iconId, if (showIcon) View.VISIBLE else View.GONE)
        if (look == null) return
        if (showText) {
            views.setTextViewText(textId, look.text)
            views.setTextColor(textId, look.foreground)
            views.setTextViewTextSize(textId, TypedValue.COMPLEX_UNIT_DIP, textDp)
        } else {
            val size = textDp * 1.3f
            views.setViewLayoutWidth(iconId, size, TypedValue.COMPLEX_UNIT_DIP)
            views.setViewLayoutHeight(iconId, size, TypedValue.COMPLEX_UNIT_DIP)
            views.setImageViewResource(iconId, look.icon)
            views.setColorStateList(iconId, "setImageTintList", tint(look.foreground))
        }
    }

    /**
     * Every TextClock on the digital face but the time, all set to the clock's timezone.
     * The time is a TextClock too except on the LCD and LED faces, so it is set apart.
     */
    private val DIGITAL_CLOCKS = intArrayOf(
        R.id.digital_ampm, R.id.digital_date, R.id.digital_weekday,
        R.id.side_weekday, R.id.side_ampm, R.id.side_date,
    )

    private fun px(context: Context, dp: Float): Int =
        Math.round(dp * context.resources.displayMetrics.density)

    /** The label written on the face, lifted above the centre; hidden when it would not fit. */
    private fun applyFaceLabel(views: RemoteViews, config: ClockConfig, faceLabel: FaceLabel?) {
        // Every font's view is set on every update: the host re-applies onto the views it
        // already has, so one shown earlier would otherwise linger.
        LabelFont.entries.forEach { font ->
            if (font != config.labelFont || faceLabel == null) views.setViewVisibility(font.faceLabelView, View.GONE)
        }
        if (faceLabel == null) return
        val id = config.labelFont.faceLabelView
        views.setViewVisibility(id, View.VISIBLE)
        views.setTextViewText(id, config.displayLabel)
        views.setTextColor(id, config.markColor)
        views.setTextViewTextSize(id, TypedValue.COMPLEX_UNIT_DIP, faceLabel.textDp)
        // A fixed width with centred text: a long name ends in an ellipsis inside the dial.
        views.setViewLayoutWidth(id, faceLabel.widthDp, TypedValue.COMPLEX_UNIT_DIP)
        // FrameLayout centres the label, then a bottom margin lifts it by that much.
        views.setViewLayoutMargin(id, RemoteViews.MARGIN_BOTTOM, faceLabel.offsetDp, TypedValue.COMPLEX_UNIT_DIP)
    }

    /**
     * Background, label pill, description and tap: the same on every face. While
     * [askingForRedraw], the pill asks for leave to redraw instead of naming the clock, and
     * a tap opens the settings at that question.
     */
    private fun applyCommon(
        context: Context,
        views: RemoteViews,
        appWidgetId: Int,
        config: ClockConfig,
        background: Int? = config.shape.background,
        askingForRedraw: Boolean = false,
    ) {
        if (background != null) {
            views.setViewVisibility(R.id.clock_bg, View.VISIBLE)
            views.setImageViewResource(R.id.clock_bg, background)
            // Opacity goes through the view's image alpha, not the tint: a translucent tint
            // on the vector background did not fade it on device.
            views.setColorStateList(R.id.clock_bg, "setImageTintList", tint(opaque(config.faceColor)))
            views.setInt(R.id.clock_bg, "setImageAlpha", Color.alpha(config.faceColor))
        } else {
            views.setViewVisibility(R.id.clock_bg, View.GONE)
        }

        val label = config.displayLabel
        views.setViewVisibility(R.id.label_row, if (config.labelBelow) View.VISIBLE else View.GONE)
        views.setTextViewText(R.id.label, if (askingForRedraw) context.getString(R.string.widget_redraw_prompt) else label)
        views.setString(R.id.weekday, "setTimeZone", config.zoneId)
        views.setTextColor(R.id.label, config.markColor)
        views.setTextColor(R.id.label_separator, config.markColor)
        views.setTextColor(R.id.weekday, config.markColor)
        // Faces that show the weekday themselves leave it out of the pill, and so does the prompt.
        val pillWeekday = if (config.showsWeekday || askingForRedraw) View.GONE else View.VISIBLE
        views.setViewVisibility(R.id.label_separator, pillWeekday)
        views.setViewVisibility(R.id.weekday, pillWeekday)
        // The label sits in a pill the colour of the dial, so it stays readable on any
        // wallpaper. With no dial background there is no pill either.
        val pill = if (background != null) config.faceColor else Color.TRANSPARENT
        views.setColorStateList(R.id.label_row, "setBackgroundTintList", tint(pill))

        val place = if (label == cityName(config.zoneId)) label else "$label, ${cityName(config.zoneId)}"
        val description = context.getString(R.string.widget_content_description, place)
        views.setContentDescription(
            R.id.widget_root,
            if (askingForRedraw) "$description. ${context.getString(R.string.widget_redraw_prompt_description)}" else description,
        )
        views.setOnClickPendingIntent(R.id.widget_root, editIntent(context, appWidgetId, askingForRedraw))
    }

    /** Shown for a widget whose config is missing (placed but never configured). */
    fun unconfigured(context: Context, appWidgetId: Int): RemoteViews =
        RemoteViews(context.packageName, R.layout.widget_unconfigured).apply {
            setOnClickPendingIntent(R.id.widget_root, editIntent(context, appWidgetId))
        }

    /**
     * The tap: the clock's settings, at the question about alarms when [askRedraw]. One
     * PendingIntent per widget; FLAG_UPDATE_CURRENT replaces its extras on each build, so
     * the question goes once leave is given.
     */
    private fun editIntent(context: Context, appWidgetId: Int, askRedraw: Boolean = false): PendingIntent =
        PendingIntent.getActivity(
            context,
            appWidgetId,
            ClockConfigActivity.editIntent(context, appWidgetId, askRedraw),
            PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT,
        )

    private fun tint(argb: Int) = ColorStateList.valueOf(argb)

    private fun opaque(argb: Int) = argb or 0xFF000000.toInt()

    // RemoteViews accepts at most 16 sizes in one mapping.
    private const val MAX_SIZES = 16
    private const val DEFAULT_SIZE_DP = 110f
}
