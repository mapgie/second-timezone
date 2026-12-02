package com.mapgie.secondtimezone.widget

import android.app.PendingIntent
import android.appwidget.AppWidgetManager
import android.content.Context
import android.content.res.ColorStateList
import android.graphics.Color
import android.graphics.drawable.Icon
import android.os.Bundle
import android.util.SizeF
import android.util.TypedValue
import android.view.View
import android.widget.RemoteViews
import com.mapgie.secondtimezone.R
import com.mapgie.secondtimezone.data.model.ClockConfig
import com.mapgie.secondtimezone.data.model.DateWindow
import com.mapgie.secondtimezone.data.model.dateWindowFor
import com.mapgie.secondtimezone.data.model.cityName

/**
 * Builds a widget's views from its [ClockConfig].
 *
 * The clock is the platform AnalogClock, so the launcher ticks it: no alarms, no
 * redraws from this app, no battery cost. Its dial and hands are the generated
 * white vectors, coloured by tint lists, and its timezone is set by id, so it
 * follows daylight saving on its own.
 */
object ClockRemoteViews {

    /**
     * The widget's views. For a face with a date window the result maps each size the
     * launcher may show the widget at to its own views, so the date lands on the 3 o'clock
     * radius at every size; the launcher picks the closest one itself.
     */
    fun build(context: Context, appWidgetId: Int, config: ClockConfig, options: Bundle?): RemoteViews {
        if (!config.face.hasDateWindow) return buildSized(context, appWidgetId, config, null)

        val fontScale = context.resources.configuration.fontScale
        val sizes = widgetSizes(options)
        if (sizes.size == 1) {
            val s = sizes.first()
            return buildSized(context, appWidgetId, config, dateWindowFor(s.width, s.height, config.showLabel, fontScale))
        }
        return RemoteViews(
            sizes.associateWith { s ->
                buildSized(context, appWidgetId, config, dateWindowFor(s.width, s.height, config.showLabel, fontScale))
            }
        )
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

    private fun buildSized(context: Context, appWidgetId: Int, config: ClockConfig, date: DateWindow?): RemoteViews {
        // A separate layout for the second hand: the launcher re-applies an update to the
        // existing view when the layout id is unchanged, so a hand set once would linger
        // after the toggle is turned off. A different layout forces a fresh inflate.
        val layout = if (config.showSeconds) R.layout.widget_clock_seconds else R.layout.widget_clock
        val views = RemoteViews(context.packageName, layout)
        val face = config.face.drawables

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
            views.setViewVisibility(R.id.date, View.VISIBLE)
            views.setString(R.id.date, "setTimeZone", config.zoneId)
            views.setTextColor(R.id.date, config.markColor)
            views.setColorStateList(R.id.date, "setBackgroundTintList", tint(config.markColor))
            views.setTextViewTextSize(R.id.date, TypedValue.COMPLEX_UNIT_DIP, date.textDp)
            // Centred on the dial, then pushed right along the 3 o'clock radius.
            // MARGIN_LEFT, not START: 3 o'clock is on the right in every language.
            views.setViewLayoutMargin(R.id.date, RemoteViews.MARGIN_LEFT, date.offsetDp, TypedValue.COMPLEX_UNIT_DIP)
        } else {
            views.setViewVisibility(R.id.date, View.GONE)
        }

        val background = config.shape.background
        if (background != null) {
            views.setViewVisibility(R.id.clock_bg, View.VISIBLE)
            views.setImageViewResource(R.id.clock_bg, background)
            views.setColorStateList(R.id.clock_bg, "setImageTintList", tint(config.faceColor))
        } else {
            views.setViewVisibility(R.id.clock_bg, View.GONE)
        }

        val label = config.displayLabel
        views.setViewVisibility(R.id.label_row, if (config.showLabel) View.VISIBLE else View.GONE)
        views.setTextViewText(R.id.label, label)
        views.setString(R.id.weekday, "setTimeZone", config.zoneId)
        views.setTextColor(R.id.label, config.markColor)
        views.setTextColor(R.id.label_separator, config.markColor)
        views.setTextColor(R.id.weekday, config.markColor)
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
        return views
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

    // RemoteViews accepts at most 16 sizes in one mapping.
    private const val MAX_SIZES = 16
    private const val DEFAULT_SIZE_DP = 110f
}
