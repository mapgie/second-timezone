package com.mapgie.secondtimezone.widget

import android.app.AlarmManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.provider.Settings
import com.mapgie.secondtimezone.data.model.ClockConfig
import com.mapgie.secondtimezone.data.model.nextMinute
import java.time.Instant

/**
 * Redraws the LCD and LED clocks once a minute ([ClockConfig.redrawnEveryMinute]).
 *
 * A widget can't use the app's fonts (the launcher inflates it in a restricted context), so
 * the launcher can't tick seven-segment digits: they are pictures the app swaps. That takes
 * one exact alarm at the start of each minute, and an exact alarm takes the user's leave
 * (SCHEDULE_EXACT_ALARM, "Alarms & reminders"). On Android 14 and later it is off until
 * they turn it on; without it the clocks are built in the phone's font instead
 * ([ClockConfig.withoutRedraw]), so the time is never stale.
 *
 * The alarm doesn't wake the phone (RTC): while the screen is off Android holds it, and
 * delivers it as soon as the screen comes on. So the clocks are redrawn only while the
 * screen is on, and the first redraw after it comes on is straight away. A widget's app is
 * always in the most active standby bucket, so the alarm isn't rationed either.
 *
 * Turning the permission off cancels the alarm without telling the app, and would leave
 * the last minute drawn on the home screen. WidgetRefresh keeps a slower, inexact alarm
 * behind it that every redraw pushes back; if the redraws stop, it fires and the clocks
 * are rebuilt in the phone's font.
 */
object MinuteRedraw {
    const val ACTION = "com.mapgie.secondtimezone.action.MINUTE"

    /** True when the app may set exact alarms, so the LCD and LED digits can be drawn. */
    fun allowed(context: Context): Boolean =
        context.getSystemService(AlarmManager::class.java)?.canScheduleExactAlarms() == true

    /** Android's "Alarms & reminders" page for this app, where the user turns it on. */
    fun settingsIntent(context: Context): Intent =
        Intent(Settings.ACTION_REQUEST_SCHEDULE_EXACT_ALARM, Uri.parse("package:${context.packageName}"))

    /** Arms the next minute's redraw while any placed clock needs one, and cancels it otherwise. */
    fun schedule(context: Context, configs: Collection<ClockConfig>) {
        val alarms = context.getSystemService(AlarmManager::class.java) ?: return
        val intent = pendingIntent(context)
        if (configs.none { it.redrawnEveryMinute } || !alarms.canScheduleExactAlarms()) {
            alarms.cancel(intent)
            return
        }
        try {
            alarms.setExact(AlarmManager.RTC, nextMinute(Instant.now()).toEpochMilli(), intent)
        } catch (e: SecurityException) {
            // Turned off between the check and the call: the clocks fall back on their next build.
        }
    }

    private fun pendingIntent(context: Context): PendingIntent =
        PendingIntent.getBroadcast(
            context,
            REQUEST_CODE,
            Intent(context, ClockWidgetProvider::class.java).setAction(ACTION),
            PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT,
        )

    // WidgetRefresh's alarm uses 0; a different request code keeps the two apart.
    private const val REQUEST_CODE = 1
}
