package com.mapgie.secondtimezone.widget

import android.app.AlarmManager
import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import com.mapgie.secondtimezone.SecondTimezoneApplication
import kotlinx.coroutines.launch

/**
 * The clock widget. All it does is hand each widget its views; the launcher keeps time.
 * Updates happen on placement, on reconfigure, on resize, when the system asks
 * (updatePeriodMillis is 0, so that is after boot and app updates), and when the phone's
 * 12/24-hour setting, timezone or language changes (the digital face is sized and worded
 * for them, the time difference is measured from the phone's zone), and when a clock's
 * look changes with the hour ([WidgetRefresh]).
 *
 * The LCD and LED clocks are the exception to the launcher keeping time: they are rebuilt
 * each minute ([MinuteRedraw]), and all clocks are rebuilt when the user allows exact
 * alarms, so those two switch from the phone's font to their digits.
 */
class ClockWidgetProvider : AppWidgetProvider() {

    override fun onReceive(context: Context, intent: Intent) {
        when (intent.action) {
            Intent.ACTION_TIME_CHANGED, Intent.ACTION_TIMEZONE_CHANGED, Intent.ACTION_LOCALE_CHANGED,
            AlarmManager.ACTION_SCHEDULE_EXACT_ALARM_PERMISSION_STATE_CHANGED, WidgetRefresh.ACTION ->
                onUpdate(context, AppWidgetManager.getInstance(context), placedIds(context))
            MinuteRedraw.ACTION -> redrawMinute(context)
            else -> super.onReceive(context, intent)
        }
    }

    override fun onUpdate(context: Context, manager: AppWidgetManager, appWidgetIds: IntArray) {
        val pending = goAsync()
        val app = context.applicationContext as SecondTimezoneApplication
        app.appScope.launch {
            try {
                appWidgetIds.forEach { id -> render(context, manager, app.clockWidgetStore, id) }
                WidgetRefresh.schedule(context, app.clockWidgetStore)
            } finally {
                pending.finish()
            }
        }
    }

    /** The minute has turned: rebuild only the clocks whose time the app draws. */
    private fun redrawMinute(context: Context) {
        val pending = goAsync()
        val app = context.applicationContext as SecondTimezoneApplication
        val manager = AppWidgetManager.getInstance(context)
        app.appScope.launch {
            try {
                val store = app.clockWidgetStore
                placedIds(context).forEach { id ->
                    if (store.get(id)?.redrawnEveryMinute == true) render(context, manager, store, id)
                }
                WidgetRefresh.schedule(context, store)
            } finally {
                pending.finish()
            }
        }
    }

    /** Resized: the date window and the digits are sized per widget size, so rebuild. */
    override fun onAppWidgetOptionsChanged(
        context: Context,
        manager: AppWidgetManager,
        appWidgetId: Int,
        newOptions: android.os.Bundle,
    ) {
        onUpdate(context, manager, intArrayOf(appWidgetId))
    }

    override fun onDeleted(context: Context, appWidgetIds: IntArray) {
        val pending = goAsync()
        val app = context.applicationContext as SecondTimezoneApplication
        app.appScope.launch {
            try {
                app.clockWidgetStore.remove(appWidgetIds)
                WidgetRefresh.schedule(context, app.clockWidgetStore)
            } finally {
                pending.finish()
            }
        }
    }

    override fun onRestored(context: Context, oldWidgetIds: IntArray, newWidgetIds: IntArray) {
        val pending = goAsync()
        val app = context.applicationContext as SecondTimezoneApplication
        app.appScope.launch {
            try {
                app.clockWidgetStore.remap(oldWidgetIds, newWidgetIds)
            } finally {
                pending.finish()
            }
        }
    }

    companion object {
        suspend fun render(context: Context, manager: AppWidgetManager, store: ClockWidgetStore, id: Int) {
            val config = store.get(id)
            val views = if (config != null) {
                ClockRemoteViews.build(context, id, config, manager.getAppWidgetOptions(id))
            } else {
                ClockRemoteViews.unconfigured(context, id)
            }
            manager.updateAppWidget(id, views)
        }

        /** Ids of every clock widget this app currently has on any home screen. */
        fun placedIds(context: Context): IntArray =
            AppWidgetManager.getInstance(context)
                .getAppWidgetIds(ComponentName(context, ClockWidgetProvider::class.java))

        /** True when [appWidgetId] is one of this app's clock widgets. */
        fun isOurs(context: Context, appWidgetId: Int): Boolean {
            val info = AppWidgetManager.getInstance(context).getAppWidgetInfo(appWidgetId) ?: return false
            return info.provider == ComponentName(context, ClockWidgetProvider::class.java)
        }
    }
}
