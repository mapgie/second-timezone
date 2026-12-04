package com.mapgie.secondtimezone.widget

import android.app.PendingIntent
import android.appwidget.AppWidgetManager
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.os.Bundle
import android.util.SizeF
import android.widget.RemoteViews
import com.mapgie.secondtimezone.SecondTimezoneApplication
import com.mapgie.secondtimezone.data.model.ClockConfig
import com.mapgie.secondtimezone.data.model.WidgetShape
import com.mapgie.secondtimezone.data.model.shape
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

/**
 * Places a clock set up in the app. The launcher is asked to place the widget type that
 * suits the face ([shape]), so a digital clock arrives wide, and its confirmation shows
 * the clock itself. Android won't let the app choose a size any other way, or resize a
 * placed widget.
 *
 * The launcher answers through a callback once the clock is on the home screen, filling
 * in its widget id; [ClockPlacedReceiver] then saves the settings to it. A launcher that
 * ignores the callback leaves a clock that asks to be set up, as one placed from its list.
 */
object ClockPlacement {
    private const val EXTRA_CONFIG = "com.mapgie.secondtimezone.extra.CONFIG"
    private const val EXTRA_TOKEN = "com.mapgie.secondtimezone.extra.PLACEMENT"
    private const val EXTRA_SAVED_KEY = "com.mapgie.secondtimezone.extra.SAVED_KEY"

    private val _placed = MutableStateFlow<String?>(null)

    /** The token of the last clock placed in this process: the editor that asked closes on it. */
    val placed: StateFlow<String?> = _placed.asStateFlow()

    /**
     * Asks the launcher to place [config], tagged [token]. A clock that was put away
     * ([savedKey]) leaves the put-away list once placed. False when the launcher can't
     * place widgets for apps; the user then adds one from the launcher's widget list.
     */
    fun request(context: Context, config: ClockConfig, token: String, savedKey: String? = null): Boolean {
        val manager = AppWidgetManager.getInstance(context)
        if (!manager.isRequestPinAppWidgetSupported) return false
        val shape = config.face.shape
        val callback = PendingIntent.getBroadcast(
            context,
            0,
            Intent(context, ClockPlacedReceiver::class.java)
                .putExtra(EXTRA_CONFIG, config.encode())
                .putExtra(EXTRA_TOKEN, token)
                .putExtra(EXTRA_SAVED_KEY, savedKey),
            // Mutable so the system can add EXTRA_APPWIDGET_ID. The intent is explicit, to a
            // receiver no other app can reach.
            PendingIntent.FLAG_MUTABLE or PendingIntent.FLAG_UPDATE_CURRENT,
        )
        val extras = Bundle().apply {
            putParcelable(AppWidgetManager.EXTRA_APPWIDGET_PREVIEW, preview(context, config, shape))
        }
        return manager.requestPinAppWidget(shape.component(context), extras, callback)
    }

    /** The clock as it will look at the shape's usual size, for the launcher's confirmation. */
    private fun preview(context: Context, config: ClockConfig, shape: WidgetShape): RemoteViews {
        val size = SizeF(shape.referenceWidthDp, shape.referenceHeightDp)
        val options = Bundle().apply {
            putParcelableArrayList(AppWidgetManager.OPTION_APPWIDGET_SIZES, arrayListOf(size))
        }
        return ClockRemoteViews.build(context, AppWidgetManager.INVALID_APPWIDGET_ID, config, options)
    }

    internal fun config(intent: Intent): ClockConfig? = ClockConfig.decode(intent.getStringExtra(EXTRA_CONFIG))

    internal fun token(intent: Intent): String? = intent.getStringExtra(EXTRA_TOKEN)

    internal fun savedKey(intent: Intent): String? = intent.getStringExtra(EXTRA_SAVED_KEY)

    internal fun markPlaced(token: String?) {
        _placed.value = token
    }
}

/** Saves a clock set up in the app to the widget the launcher has just placed ([ClockPlacement]). */
class ClockPlacedReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        val id = intent.getIntExtra(AppWidgetManager.EXTRA_APPWIDGET_ID, AppWidgetManager.INVALID_APPWIDGET_ID)
        val config = ClockPlacement.config(intent)
        if (id == AppWidgetManager.INVALID_APPWIDGET_ID || config == null || !ClockWidgetProvider.isOurs(context, id)) {
            return
        }
        val pending = goAsync()
        val app = context.applicationContext as SecondTimezoneApplication
        app.appScope.launch {
            try {
                app.clockWidgetStore.put(id, config)
                ClockPlacement.savedKey(intent)?.let { app.clockWidgetStore.forget(it) }
                ClockWidgetProvider.render(context, AppWidgetManager.getInstance(context), app.clockWidgetStore, id)
                WidgetRefresh.schedule(context, app.clockWidgetStore)
                ClockPlacement.markPlaced(ClockPlacement.token(intent))
            } finally {
                pending.finish()
            }
        }
    }
}
