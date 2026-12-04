package com.mapgie.secondtimezone.widget

import android.content.ActivityNotFoundException
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.provider.Settings
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalContext
import androidx.lifecycle.compose.LifecycleResumeEffect

/**
 * Whether the app may redraw the LCD and LED clocks ([MinuteRedraw.allowed]), checked
 * again each time the screen resumes: the user turns it on in Settings and comes back.
 */
@Composable
fun rememberRedrawAllowed(): Boolean {
    val context = LocalContext.current
    var allowed by remember { mutableStateOf(MinuteRedraw.allowed(context)) }
    LifecycleResumeEffect(context) {
        allowed = MinuteRedraw.allowed(context)
        onPauseOrDispose { }
    }
    return allowed
}

/** Opens Android's "Alarms & reminders" page for this app, or its app info if a phone lacks it. */
fun openRedrawSettings(context: Context) {
    try {
        context.startActivity(MinuteRedraw.settingsIntent(context))
    } catch (e: ActivityNotFoundException) {
        context.startActivity(
            Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS, Uri.parse("package:${context.packageName}")),
        )
    }
}
