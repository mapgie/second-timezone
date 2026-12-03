package com.mapgie.secondtimezone.widget

import android.appwidget.AppWidgetManager
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.lifecycle.lifecycleScope
import androidx.lifecycle.viewmodel.compose.viewModel
import com.mapgie.secondtimezone.SecondTimezoneApplication
import com.mapgie.secondtimezone.ui.theme.AppThemeHost
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import kotlinx.coroutines.runBlocking

/**
 * Settings for one clock widget: timezone, label, face, shape, colours, second hand.
 *
 * Opened three ways, all carrying EXTRA_APPWIDGET_ID: by the launcher when a widget is
 * placed (ACTION_APPWIDGET_CONFIGURE), by the launcher's "reconfigure" menu, and by
 * tapping a clock (on the home screen or in the app's list).
 */
class ClockConfigActivity : ComponentActivity() {

    private var appWidgetId = AppWidgetManager.INVALID_APPWIDGET_ID

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        // If the user backs out of first-time setup, the launcher drops the widget.
        setResult(RESULT_CANCELED)

        appWidgetId = intent?.getIntExtra(
            AppWidgetManager.EXTRA_APPWIDGET_ID,
            AppWidgetManager.INVALID_APPWIDGET_ID,
        ) ?: AppWidgetManager.INVALID_APPWIDGET_ID

        // The activity is exported (launchers must reach it), so only act on our own widgets.
        if (appWidgetId == AppWidgetManager.INVALID_APPWIDGET_ID ||
            !ClockWidgetProvider.isOurs(this, appWidgetId)
        ) {
            finish()
            return
        }

        val app = application as SecondTimezoneApplication
        val initialPrefs = runBlocking { app.preferencesStore.preferences.first() }

        setContent {
            AppThemeHost(app = app, initialPrefs = initialPrefs) {
                val vm: ClockConfigViewModel = viewModel(
                    factory = ClockConfigViewModel.Factory(app.clockWidgetStore, appWidgetId)
                )
                ClockConfigScreen(
                    viewModel = vm,
                    onCancel = { finish() },
                    onSave = { save(vm) },
                )
            }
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
            SundayRefresh.schedule(this@ClockConfigActivity, app.clockWidgetStore)
            setResult(
                RESULT_OK,
                Intent().putExtra(AppWidgetManager.EXTRA_APPWIDGET_ID, appWidgetId),
            )
            finish()
        }
    }

    companion object {
        /** Opens the settings for an existing widget. */
        fun editIntent(context: Context, appWidgetId: Int): Intent =
            Intent(context, ClockConfigActivity::class.java)
                .putExtra(AppWidgetManager.EXTRA_APPWIDGET_ID, appWidgetId)
                // A distinct data URI per widget keeps each widget's tap intent separate.
                .setData(Uri.parse("secondtimezone://widget/$appWidgetId"))
                .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
    }
}
