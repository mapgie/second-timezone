package com.mapgie.secondtimezone.ui.theme

import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import com.mapgie.secondtimezone.SecondTimezoneApplication
import com.mapgie.secondtimezone.data.preferences.AppPreferences

/** Applies the user's chosen app theme. Shared by every activity. */
@Composable
fun AppThemeHost(
    app: SecondTimezoneApplication,
    initialPrefs: AppPreferences,
    content: @Composable () -> Unit,
) {
    val appPrefs by app.preferencesStore.preferences.collectAsState(initial = initialPrefs)
    val currentTheme = runCatching { AppTheme.valueOf(appPrefs.theme) }.getOrDefault(AppTheme.CORAL)

    SecondTimezoneTheme(
        appTheme   = currentTheme,
        wcag       = appPrefs.wcagMode,
        customHues = Triple(
            appPrefs.customPrimaryHue,
            appPrefs.customSecondaryHue,
            appPrefs.customTertiaryHue,
        ),
        customArgbs = Triple(
            appPrefs.customPrimaryArgb,
            appPrefs.customSecondaryArgb,
            appPrefs.customTertiaryArgb,
        ),
        customThemeMode           = appPrefs.customThemeMode,
        customLightBackgroundArgb = appPrefs.customLightBackgroundArgb,
        customDarkBackgroundArgb  = appPrefs.customDarkBackgroundArgb,
        content = content,
    )
}
