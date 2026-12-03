package com.mapgie.secondtimezone.widget

import android.app.AlarmManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import com.mapgie.secondtimezone.data.model.nextSundayChange
import java.time.Instant

/**
 * Rebuilds day-date clocks when Sunday starts or ends in their timezone, so the weekday
 * turns red and back. Everything else on the widgets ticks by itself; this is the one
 * thing a TextClock cannot do.
 *
 * One inexact, non-waking alarm at a time, for the earliest change across all day-date
 * clocks: no permission, and no wake-ups while the phone sleeps. It can run up to ten
 * minutes late, or when the screen next comes on, which is when anyone would look.
 * Cancelled when no day-date clock is left. Boot and app updates send APPWIDGET_UPDATE,
 * which re-arms it.
 */
object SundayRefresh {
    const val ACTION = "com.mapgie.secondtimezone.action.SUNDAY_REFRESH"

    private const val WINDOW_MS = 10 * 60 * 1000L
    /** A moment past midnight, so the rebuild sees the new day. */
    private const val SETTLE_MS = 2_000L

    suspend fun schedule(context: Context, store: ClockWidgetStore) {
        val zones = ClockWidgetProvider.placedIds(context).toList()
            .mapNotNull { store.get(it) }
            .filter { it.face.hasWeekday }
            .map { it.zoneId }
        val alarms = context.getSystemService(AlarmManager::class.java) ?: return
        val intent = pendingIntent(context)
        val next = nextSundayChange(zones, Instant.now())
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
