package com.mapgie.secondtimezone.widget

import android.app.AlarmManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import com.mapgie.secondtimezone.data.model.deviceZone
import com.mapgie.secondtimezone.data.model.nextWidgetRefresh
import java.time.Instant

/**
 * Rebuilds the clocks when something on them changes that a TextClock or AnalogClock
 * cannot change by itself: a day-and-date weekday turning red on Sunday and back, a
 * day/night indicator at 6:00 and 18:00, a time difference at a daylight-saving change
 * (see [nextWidgetRefresh]).
 *
 * One inexact, non-waking alarm at a time, for the earliest change across all clocks: no
 * permission, and no wake-ups while the phone sleeps. It can run up to ten minutes late,
 * or when the screen next comes on, which is when anyone would look. Cancelled when no
 * clock needs one. Boot and app updates send APPWIDGET_UPDATE, which re-arms it.
 *
 * It also arms the LCD and LED clocks' exact minute alarm ([MinuteRedraw]), and while
 * those are being redrawn it stands behind them: each redraw reschedules this alarm
 * [WATCHDOG_MS] ahead, so it only fires if the redraws stop (the permission was turned
 * off), and the rebuild then shows those clocks in the phone's font.
 */
object WidgetRefresh {
    // Kept from when this only handled Sundays, so an alarm set by an older version still lands.
    const val ACTION = "com.mapgie.secondtimezone.action.SUNDAY_REFRESH"

    private const val WINDOW_MS = 10 * 60 * 1000L
    private const val WATCHDOG_MS = 15 * 60 * 1000L
    /** A moment past the change, so the rebuild sees the new state. */
    private const val SETTLE_MS = 2_000L

    suspend fun schedule(context: Context, store: ClockWidgetStore) {
        val configs = ClockWidgetProvider.placedIds(context).toList().mapNotNull { store.get(it) }
        val alarms = context.getSystemService(AlarmManager::class.java) ?: return
        val intent = pendingIntent(context)
        val now = Instant.now()
        MinuteRedraw.schedule(context, configs)
        val redrawing = configs.any { it.redrawnEveryMinute } && MinuteRedraw.allowed(context)
        val watchdog = if (redrawing) now.plusMillis(WATCHDOG_MS) else null
        val next = listOfNotNull(nextWidgetRefresh(configs, deviceZone(), now), watchdog).minOrNull()
        if (next == null) {
            alarms.cancel(intent)
        } else {
            alarms.setWindow(AlarmManager.RTC, next.toEpochMilli() + SETTLE_MS, WINDOW_MS, intent)
        }
    }

    private fun pendingIntent(context: Context): PendingIntent =
        PendingIntent.getBroadcast(
            context,
            0,
            Intent(context, ClockWidgetProvider::class.java).setAction(ACTION),
            PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT,
        )
}
