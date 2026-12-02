package com.mapgie.secondtimezone

import android.app.Application
import com.mapgie.secondtimezone.data.db.AppDatabase
import com.mapgie.secondtimezone.data.preferences.AppPreferencesStore
import com.mapgie.secondtimezone.widget.ClockWidgetStore
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob

class SecondTimezoneApplication : Application() {

    val preferencesStore by lazy { AppPreferencesStore(this) }

    /** Per-widget clock settings (timezone, face, colours), keyed by appWidgetId. */
    val clockWidgetStore by lazy { ClockWidgetStore(this) }

    // Application-level coroutine scope for one-shot background work.
    val appScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    val database by lazy { AppDatabase.getInstance(this) }
    val customColorThemeDao by lazy { database.customColorThemeDao() }
}
