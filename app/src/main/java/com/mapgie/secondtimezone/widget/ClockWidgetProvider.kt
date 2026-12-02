package com.mapgie.secondtimezone.widget

import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.ComponentName
import android.content.Context
import com.mapgie.secondtimezone.SecondTimezoneApplication
import kotlinx.coroutines.launch

/**
 * The analogue clock widget. All it does is hand each widget its views; the launcher
 * keeps time. Updates happen on placement, on reconfigure, and when the system asks
 * (updatePeriodMillis is 0, so that is after boot and app updates).
 */
class ClockWidgetProvider : AppWidgetProvider() {

    override fun onUpdate(context: Context, manager: AppWidgetManager, appWidgetIds: IntArray) {
        val pending = goAsync()
        val app = context.applicationContext as SecondTimezoneApplication
        app.appScope.launch {
            try {
                appWidgetIds.forEach { id -> render(context, manager, app.clockWidgetStore, id) }
            } finally {
                pending.finish()
            }
        }
    }

    /** Resized: the date window is placed per size, so rebuild. */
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
