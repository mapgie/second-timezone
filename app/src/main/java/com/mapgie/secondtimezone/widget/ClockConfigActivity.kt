package com.mapgie.secondtimezone.widget

import android.appwidget.AppWidgetManager
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Bundle
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.lifecycle.lifecycleScope
import androidx.lifecycle.viewmodel.compose.viewModel
import com.mapgie.secondtimezone.SecondTimezoneApplication
import com.mapgie.secondtimezone.data.model.WidgetShape
import com.mapgie.secondtimezone.ui.theme.AppThemeHost
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import kotlinx.coroutines.runBlocking
import java.util.UUID

/**
 * Settings for one clock widget: timezone, label, face, shape, colours, second hand.
 *
 * Opened four ways. Three carry EXTRA_APPWIDGET_ID: by the launcher when a widget is
 * placed from its list (ACTION_APPWIDGET_CONFIGURE), by the launcher's "reconfigure"
 * menu, and by tapping a clock (on the home screen or in the app's list). The fourth is
 * the app's Add clock ([newClockIntent]): the clock is set up first, with no widget yet,
 * and then placed at a size that suits its face ([ClockPlacement]).
 */
class ClockConfigActivity : ComponentActivity() {

    private var appWidgetId = AppWidgetManager.INVALID_APPWIDGET_ID

    /** Tags the placement asked for by this screen, so it closes once the clock is placed. */
    private var placementToken: String? = null

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        // If the user backs out of first-time setup, the launcher drops the widget.
        setResult(RESULT_CANCELED)

        val placing = intent?.getBooleanExtra(EXTRA_NEW_CLOCK, false) == true
        // A put-away clock being placed again.
        val savedKey = if (placing) intent?.getStringExtra(EXTRA_SAVED_KEY) else null
        appWidgetId = intent?.getIntExtra(
            AppWidgetManager.EXTRA_APPWIDGET_ID,
            AppWidgetManager.INVALID_APPWIDGET_ID,
        ) ?: AppWidgetManager.INVALID_APPWIDGET_ID

        // The activity is exported (launchers must reach it), so only act on our own widgets.
        val shape = if (placing) WidgetShape.STANDARD else shapeOf(this, appWidgetId)
        if (shape == null) {
            finish()
            return
        }

        val app = application as SecondTimezoneApplication
        val initialPrefs = runBlocking { app.preferencesStore.preferences.first() }

        // A placed clock's size as the launcher reports it, held upright: the screen
        // suggests widening it when its face would show bigger.
        val options = if (placing) null else AppWidgetManager.getInstance(this).getAppWidgetOptions(appWidgetId)
        val widthDp = options?.getInt(AppWidgetManager.OPTION_APPWIDGET_MIN_WIDTH)?.toFloat() ?: 0f
        val heightDp = options?.getInt(AppWidgetManager.OPTION_APPWIDGET_MAX_HEIGHT)?.toFloat() ?: 0f

        if (placing) {
            placementToken = savedInstanceState?.getString(STATE_PLACEMENT)
            lifecycleScope.launch {
                ClockPlacement.placed.collect { token ->
                    if (token != null && token == placementToken) finish()
                }
            }
        }

        setContent {
            AppThemeHost(app = app, initialPrefs = initialPrefs) {
                val vm: ClockConfigViewModel = viewModel(
                    factory = ClockConfigViewModel.Factory(app.clockWidgetStore, appWidgetId, shape, savedKey)
                )
                ClockConfigScreen(
                    viewModel = vm,
                    onCancel = { finish() },
                    onSave = { if (placing) place(vm, savedKey) else save(vm) },
                    askRedrawOnOpen = intent?.getBooleanExtra(EXTRA_ASK_REDRAW, false) == true,
                    placing = placing,
                    placedWidthDp = widthDp,
                    placedHeightDp = heightDp,
                )
            }
        }
    }

    override fun onSaveInstanceState(outState: Bundle) {
        super.onSaveInstanceState(outState)
        outState.putString(STATE_PLACEMENT, placementToken)
    }

    /**
     * Asks the launcher to place the clock. The screen stays open behind the launcher's
     * confirmation, so backing out of it returns here with the settings kept; it closes
     * when the launcher reports the clock placed.
     */
    private fun place(vm: ClockConfigViewModel, savedKey: String?) {
        val draft = vm.config.value ?: return
        val token = UUID.randomUUID().toString()
        placementToken = token
        if (!ClockPlacement.request(this, draft, token, savedKey)) {
            Toast.makeText(
                this,
                "This home screen can't add clocks from apps. Long-press it, pick Widgets, then Second Timezone.",
                Toast.LENGTH_LONG,
            ).show()
        }
    }

    private fun save(vm: ClockConfigViewModel) {
        val app = application as SecondTimezoneApplication
        lifecycleScope.launch {
            if (!vm.save()) return@launch
            ClockWidgetProvider.render(
                this@ClockConfigActivity,
                AppWidgetManager.getInstance(this@ClockConfigActivity),
                app.clockWidgetStore,
                appWidgetId,
            )
            WidgetRefresh.schedule(this@ClockConfigActivity, app.clockWidgetStore)
            setResult(
                RESULT_OK,
                Intent().putExtra(AppWidgetManager.EXTRA_APPWIDGET_ID, appWidgetId),
            )
            finish()
        }
    }

    companion object {
        /** Set by an LCD or LED widget waiting for leave to redraw: open at that question. */
        private const val EXTRA_ASK_REDRAW = "com.mapgie.secondtimezone.extra.ASK_REDRAW"

        /** Set by the app's Add clock: set up a clock that isn't placed yet. */
        private const val EXTRA_NEW_CLOCK = "com.mapgie.secondtimezone.extra.NEW_CLOCK"

        /** With [EXTRA_NEW_CLOCK]: start from this put-away clock, to place it again. */
        private const val EXTRA_SAVED_KEY = "com.mapgie.secondtimezone.extra.SAVED_KEY"

        private const val STATE_PLACEMENT = "placement"

        /**
         * Sets up a new clock in the app, then places it ([ClockPlacement]); with [savedKey],
         * a put-away clock, to place it again. Started from the app's own screen, so it opens
         * in the app's task and closes back to the list.
         */
        fun newClockIntent(context: Context, savedKey: String? = null): Intent =
            Intent(context, ClockConfigActivity::class.java)
                .putExtra(EXTRA_NEW_CLOCK, true)
                .putExtra(EXTRA_SAVED_KEY, savedKey)

        /**
         * Opens the settings for an existing widget; with [askRedraw], straight at the
         * question about alarms (an LCD or LED clock the app may not redraw yet).
         */
        fun editIntent(context: Context, appWidgetId: Int, askRedraw: Boolean = false): Intent =
            Intent(context, ClockConfigActivity::class.java)
                .putExtra(AppWidgetManager.EXTRA_APPWIDGET_ID, appWidgetId)
                .putExtra(EXTRA_ASK_REDRAW, askRedraw)
                // A distinct data URI per widget keeps each widget's tap intent separate.
                .setData(Uri.parse("secondtimezone://widget/$appWidgetId"))
                .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
    }
}
