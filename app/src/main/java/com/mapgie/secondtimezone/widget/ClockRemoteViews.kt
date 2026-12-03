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
import android.widget.RemoteViews
import com.mapgie.secondtimezone.R
import com.mapgie.secondtimezone.data.model.ClockConfig
import com.mapgie.secondtimezone.data.model.DateWindow
import com.mapgie.secondtimezone.data.model.DigitalLayout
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
import java.util.Locale

/**
 * Builds a widget's views from its [ClockConfig].
 *
 * The clock is the platform AnalogClock, so the launcher ticks it: no alarms, no
 * redraws from this app, no battery cost. Its dial and hands are the generated
 * white vectors, coloured by tint lists, and its timezone is set by id, so it
 * follows daylight saving on its own. The digital face is the same idea with TextClocks.
 */
object ClockRemoteViews {

    /**
     * The widget's views. For a face with a date window, the digital face, or a label
     * written on the face, the result maps each size the launcher may show the widget at
     * to its own views, so the date lands on the 3 o'clock radius, the digits fill the
     * background and the label sits in its place at every size; the launcher picks the
     * closest one itself.
     */
    fun build(context: Context, appWidgetId: Int, config: ClockConfig, options: Bundle?): RemoteViews {
        val fontScale = context.resources.configuration.fontScale
        return when {
            config.face.isDigital -> {
                val twelveHour = config.hourFormat.isTwelveHour(DateFormat.is24HourFormat(context))
                perSize(options) { s ->
                    val layout = digitalLayoutFor(
                        s.width, s.height, config.labelBelow, fontScale, config.showSeconds, twelveHour,
                    )
                    val label = if (config.labelOnFace) faceLabelFor(layout) else null
                    buildDigital(context, appWidgetId, config, layout, label)
                }
            }
            config.face.hasDateWindow || config.labelOnFace -> perSize(options) { s ->
                val date = if (config.face.hasDateWindow) {
                    dateWindowFor(s.width, s.height, config.labelBelow, fontScale, config.face.hasWeekday)
                } else null
                val label = if (config.labelOnFace) {
                    faceLabelFor(dialSizeFor(s.width, s.height, config.labelBelow, fontScale))
                } else null
                buildSized(context, appWidgetId, config, date, label)
            }
            else -> buildSized(context, appWidgetId, config, null, null)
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
    ): RemoteViews {
        // A separate layout for the second hand: the launcher re-applies an update to the
        // existing view when the layout id is unchanged, so a hand set once would linger
        // after the toggle is turned off. A different layout forces a fresh inflate.
        val layout = if (config.showSeconds) R.layout.widget_clock_seconds else R.layout.widget_clock
        val views = RemoteViews(context.packageName, layout)
        val face = checkNotNull(config.face.drawables) { "${config.face} has no hands" }

        views.setIcon(R.id.clock, "setDial", Icon.createWithResource(context, face.dial))
        views.setIcon(R.id.clock, "setHourHand", Icon.createWithResource(context, face.hour))
        views.setIcon(R.id.clock, "setMinuteHand", Icon.createWithResource(context, face.minute))
        views.setColorStateList(R.id.clock, "setDialTintList", tint(config.markColor))
        views.setColorStateList(R.id.clock, "setHourHandTintList", tint(config.handColor))
        views.setColorStateList(R.id.clock, "setMinuteHandTintList", tint(config.handColor))
        if (config.showSeconds) {
            views.setIcon(R.id.clock, "setSecondHand", Icon.createWithResource(context, face.second))
            views.setColorStateList(R.id.clock, "setSecondHandTintList", tint(config.secondColor))
        }
        views.setString(R.id.clock, "setTimeZone", config.zoneId)

        if (date != null) {
            views.setViewVisibility(R.id.date_window, View.VISIBLE)
            views.setString(R.id.date, "setTimeZone", config.zoneId)
            views.setTextColor(R.id.date, config.markColor)
            views.setColorStateList(R.id.date_window, "setBackgroundTintList", tint(config.markColor))
            views.setTextViewTextSize(R.id.date, TypedValue.COMPLEX_UNIT_DIP, date.textDp)
            if (config.face.hasWeekday) {
                views.setViewVisibility(R.id.window_day, View.VISIBLE)
                views.setString(R.id.window_day, "setTimeZone", config.zoneId)
                views.setTextViewTextSize(R.id.window_day, TypedValue.COMPLEX_UNIT_DIP, date.textDp)
                // A TextClock cannot recolour itself at midnight, so SundayRefresh rebuilds
                // the widget when Sunday starts and ends in this clock's timezone.
                val sunday = isSunday(config.zoneId, Instant.now())
                views.setTextColor(R.id.window_day, if (sunday) sundayRed(config.faceColor) else config.markColor)
            } else {
                views.setViewVisibility(R.id.window_day, View.GONE)
            }
            // Centred on the dial, then pushed right along the 3 o'clock radius.
            // MARGIN_LEFT, not START: 3 o'clock is on the right in every language.
            views.setViewLayoutMargin(R.id.date_window, RemoteViews.MARGIN_LEFT, date.offsetDp, TypedValue.COMPLEX_UNIT_DIP)
        } else {
            views.setViewVisibility(R.id.date_window, View.GONE)
        }

        applyFaceLabel(views, config, faceLabel)
        applyCommon(context, views, appWidgetId, config)
        return views
    }

    private fun buildDigital(
        context: Context,
        appWidgetId: Int,
        config: ClockConfig,
        layout: DigitalLayout,
        faceLabel: FaceLabel?,
    ): RemoteViews {
        val views = RemoteViews(context.packageName, R.layout.widget_digital)
        val patterns = digitalPatterns(config.hourFormat, config.showSeconds)

        views.setViewLayoutWidth(R.id.digital_box, layout.boxDp, TypedValue.COMPLEX_UNIT_DIP)
        views.setViewLayoutHeight(R.id.digital_box, layout.boxDp, TypedValue.COMPLEX_UNIT_DIP)

        // TextClock picks the 12- or 24-hour pattern from the phone's setting; a forced
        // format puts the same pattern in both.
        views.setCharSequence(R.id.digital_time, "setFormat12Hour", patterns.time12)
        views.setCharSequence(R.id.digital_time, "setFormat24Hour", patterns.time24)
        views.setCharSequence(R.id.digital_ampm, "setFormat12Hour", patterns.ampm12)
        views.setCharSequence(R.id.digital_ampm, "setFormat24Hour", patterns.ampm24)
        if (patterns.ampm12.isEmpty() && patterns.ampm24.isEmpty()) {
            views.setViewVisibility(R.id.digital_ampm, View.GONE)
        }
        // "Thu 14 Dec" in the phone's language and order.
        val datePattern = DateFormat.getBestDateTimePattern(Locale.getDefault(), "EEEdMMM")
        views.setCharSequence(R.id.digital_date, "setFormat12Hour", datePattern)
        views.setCharSequence(R.id.digital_date, "setFormat24Hour", datePattern)

        for (id in intArrayOf(R.id.digital_time, R.id.digital_ampm, R.id.digital_date)) {
            views.setString(id, "setTimeZone", config.zoneId)
        }
        views.setTextColor(R.id.digital_time, config.handColor)
        views.setTextColor(R.id.digital_ampm, config.markColor)
        views.setTextColor(R.id.digital_date, config.markColor)
        views.setTextViewTextSize(R.id.digital_time, TypedValue.COMPLEX_UNIT_DIP, layout.timeTextDp)
        views.setTextViewTextSize(R.id.digital_ampm, TypedValue.COMPLEX_UNIT_DIP, layout.ampmTextDp)
        views.setTextViewTextSize(R.id.digital_date, TypedValue.COMPLEX_UNIT_DIP, layout.dateTextDp)

        applyFaceLabel(views, config, faceLabel)
        applyCommon(context, views, appWidgetId, config)
        return views
    }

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

    /** Background, label pill, description and tap: the same on every face. */
    private fun applyCommon(context: Context, views: RemoteViews, appWidgetId: Int, config: ClockConfig) {
        val background = config.shape.background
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
        views.setTextViewText(R.id.label, label)
        views.setString(R.id.weekday, "setTimeZone", config.zoneId)
        views.setTextColor(R.id.label, config.markColor)
        views.setTextColor(R.id.label_separator, config.markColor)
        views.setTextColor(R.id.weekday, config.markColor)
        // Faces that show the weekday themselves leave it out of the pill.
        val pillWeekday = if (config.face.isDigital || config.face.hasWeekday) View.GONE else View.VISIBLE
        views.setViewVisibility(R.id.label_separator, pillWeekday)
        views.setViewVisibility(R.id.weekday, pillWeekday)
        // The label sits in a pill the colour of the dial, so it stays readable on any
        // wallpaper. With no dial background there is no pill either.
        val pill = if (background != null) config.faceColor else Color.TRANSPARENT
        views.setColorStateList(R.id.label_row, "setBackgroundTintList", tint(pill))

        val place = if (label == cityName(config.zoneId)) label else "$label, ${cityName(config.zoneId)}"
        views.setContentDescription(
            R.id.widget_root,
            context.getString(R.string.widget_content_description, place),
        )
        views.setOnClickPendingIntent(R.id.widget_root, editIntent(context, appWidgetId))
    }

    /** Shown for a widget whose config is missing (placed but never configured). */
    fun unconfigured(context: Context, appWidgetId: Int): RemoteViews =
        RemoteViews(context.packageName, R.layout.widget_unconfigured).apply {
            setOnClickPendingIntent(R.id.widget_root, editIntent(context, appWidgetId))
        }

    private fun editIntent(context: Context, appWidgetId: Int): PendingIntent =
        PendingIntent.getActivity(
            context,
            appWidgetId,
            ClockConfigActivity.editIntent(context, appWidgetId),
            PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT,
        )

    private fun tint(argb: Int) = ColorStateList.valueOf(argb)

    private fun opaque(argb: Int) = argb or 0xFF000000.toInt()

    // RemoteViews accepts at most 16 sizes in one mapping.
    private const val MAX_SIZES = 16
    private const val DEFAULT_SIZE_DP = 110f
}
