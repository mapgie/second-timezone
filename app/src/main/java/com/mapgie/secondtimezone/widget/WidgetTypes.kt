package com.mapgie.secondtimezone.widget

import android.appwidget.AppWidgetManager
import android.content.ComponentName
import android.content.Context
import com.mapgie.secondtimezone.data.model.WidgetShape

/**
 * The wide clock (res/xml/clock_widget_wide_info.xml): the same widget as
 * [ClockWidgetProvider], placed four cells by two for a row of digits. Android takes a
 * widget's default size from its type and won't let the app resize a placed one, so each
 * [WidgetShape] is a type of its own.
 */
class WideClockWidgetProvider : ClockWidgetProvider()

/** The widget type placed at this shape. The standard one keeps its name, so clocks placed before stay. */
fun WidgetShape.component(context: Context): ComponentName = when (this) {
    WidgetShape.STANDARD -> ComponentName(context, ClockWidgetProvider::class.java)
    WidgetShape.WIDE -> ComponentName(context, WideClockWidgetProvider::class.java)
}

/** The shape [appWidgetId] was placed as, or null when it is not one of this app's clocks. */
fun shapeOf(context: Context, appWidgetId: Int): WidgetShape? {
    val provider = AppWidgetManager.getInstance(context).getAppWidgetInfo(appWidgetId)?.provider ?: return null
    return WidgetShape.entries.firstOrNull { it.component(context) == provider }
}
