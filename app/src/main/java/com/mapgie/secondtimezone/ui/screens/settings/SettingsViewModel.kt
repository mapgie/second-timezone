package com.mapgie.secondtimezone.ui.screens.settings

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.mapgie.secondtimezone.data.db.dao.CustomColorThemeDao
import com.mapgie.secondtimezone.data.db.entities.CustomColorTheme
import com.mapgie.secondtimezone.data.preferences.AppPreferences
import com.mapgie.secondtimezone.data.preferences.AppPreferencesStore
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

class SettingsViewModel(
    private val preferencesStore: AppPreferencesStore,
    private val customColorThemeDao: CustomColorThemeDao,
) : ViewModel() {

    /** Exposes the full preferences as a [StateFlow] for the settings UI. */
    val preferences: StateFlow<AppPreferences> = preferencesStore.preferences
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5_000),
            initialValue = AppPreferences(),
        )

    /** Live list of all user-saved custom colour themes. */
    val customColorThemes: StateFlow<List<CustomColorTheme>> = customColorThemeDao.getAll()
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5_000),
            initialValue = emptyList(),
        )

    fun setTheme(theme: String) {
        viewModelScope.launch { preferencesStore.setTheme(theme) }
    }

    fun setWcagMode(enabled: Boolean) {
        viewModelScope.launch { preferencesStore.setWcagMode(enabled) }
    }

    fun setCustomHues(primaryHue: Float, secondaryHue: Float, tertiaryHue: Float) {
        viewModelScope.launch {
            preferencesStore.setCustomHues(primaryHue, secondaryHue, tertiaryHue)
        }
    }

    fun setCustomArgbs(primaryArgb: Int, secondaryArgb: Int, tertiaryArgb: Int) {
        viewModelScope.launch {
            preferencesStore.setCustomArgbs(primaryArgb, secondaryArgb, tertiaryArgb)
        }
    }

    fun setCustomBackgroundArgbs(lightArgb: Int, darkArgb: Int) {
        viewModelScope.launch {
            preferencesStore.setCustomBackgroundArgbs(lightArgb, darkArgb)
        }
    }

    fun setCustomThemeMode(mode: String) {
        viewModelScope.launch { preferencesStore.setCustomThemeMode(mode) }
    }

    /**
     * Saves the current custom colours as a new named profile and makes it the
     * active profile.
     */
    fun saveCustomColorTheme(name: String) {
        viewModelScope.launch {
            val prefs = preferences.value
            val theme = CustomColorTheme(
                name                = name,
                primaryHue          = prefs.customPrimaryHue,
                secondaryHue        = prefs.customSecondaryHue,
                tertiaryHue         = prefs.customTertiaryHue,
                mode                = prefs.customThemeMode,
                primaryArgb         = prefs.customPrimaryArgb,
                secondaryArgb       = prefs.customSecondaryArgb,
                tertiaryArgb        = prefs.customTertiaryArgb,
                lightBackgroundArgb = prefs.customLightBackgroundArgb,
                darkBackgroundArgb  = prefs.customDarkBackgroundArgb,
            )
            val id = customColorThemeDao.upsert(theme)
            preferencesStore.setCustomActiveProfileId(id)
        }
    }

    /**
     * Loads a saved profile: writes its colours and mode to DataStore, marks it
     * as active, and switches the app theme to AppTheme.CUSTOM.
     */
    fun loadCustomColorTheme(theme: CustomColorTheme) {
        viewModelScope.launch {
            preferencesStore.setCustomHues(theme.primaryHue, theme.secondaryHue, theme.tertiaryHue)
            preferencesStore.setCustomArgbs(theme.primaryArgb, theme.secondaryArgb, theme.tertiaryArgb)
            preferencesStore.setCustomBackgroundArgbs(theme.lightBackgroundArgb, theme.darkBackgroundArgb)
            preferencesStore.setCustomThemeMode(theme.mode)
            preferencesStore.setCustomActiveProfileId(theme.id)
            preferencesStore.setTheme("CUSTOM")
        }
    }

    /**
     * Deletes a saved profile. If the deleted profile was the active one,
     * resets [customActiveProfileId] to -1.
     */
    fun deleteCustomColorTheme(theme: CustomColorTheme) {
        viewModelScope.launch {
            customColorThemeDao.delete(theme)
            if (preferences.value.customActiveProfileId == theme.id) {
                preferencesStore.setCustomActiveProfileId(-1L)
            }
        }
    }

    /**
     * Renames a saved profile by upserting it with the new name.
     * The active profile ID is unchanged (same row, same ID).
     */
    fun renameCustomColorTheme(theme: CustomColorTheme, newName: String) {
        viewModelScope.launch {
            customColorThemeDao.upsert(theme.copy(name = newName))
        }
    }

    /**
     * Overwrites the active saved profile with the current colours and the given name.
     * No-ops if no profile is currently active.
     */
    fun updateCustomColorTheme(name: String) {
        viewModelScope.launch {
            val prefs = preferences.value
            val id = prefs.customActiveProfileId
            if (id == -1L) return@launch
            customColorThemeDao.upsert(
                CustomColorTheme(
                    id                  = id,
                    name                = name,
                    primaryHue          = prefs.customPrimaryHue,
                    secondaryHue        = prefs.customSecondaryHue,
                    tertiaryHue         = prefs.customTertiaryHue,
                    mode                = prefs.customThemeMode,
                    primaryArgb         = prefs.customPrimaryArgb,
                    secondaryArgb       = prefs.customSecondaryArgb,
                    tertiaryArgb        = prefs.customTertiaryArgb,
                    lightBackgroundArgb = prefs.customLightBackgroundArgb,
                    darkBackgroundArgb  = prefs.customDarkBackgroundArgb,
                )
            )
        }
    }

    class Factory(
        private val preferencesStore: AppPreferencesStore,
        private val customColorThemeDao: CustomColorThemeDao,
    ) : ViewModelProvider.Factory {
        override fun <T : ViewModel> create(modelClass: Class<T>): T {
            @Suppress("UNCHECKED_CAST")
            return SettingsViewModel(preferencesStore, customColorThemeDao) as T
        }
    }
}
