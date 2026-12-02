package com.mapgie.secondtimezone.widget

import android.content.Context
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.mapgie.secondtimezone.data.model.ClockConfig
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map

private val Context.clockWidgetDataStore by preferencesDataStore(name = "clock_widgets")

/**
 * One [ClockConfig] per placed widget, keyed by appWidgetId. Lives on the device only.
 */
class ClockWidgetStore(private val context: Context) {

    private fun key(appWidgetId: Int) = stringPreferencesKey("$PREFIX$appWidgetId")

    /** Every stored config by widget id. Ids of widgets since removed are cleaned up in [remove]. */
    val all: Flow<Map<Int, ClockConfig>> = context.clockWidgetDataStore.data.map { prefs ->
        prefs.asMap().mapNotNull { (k, v) ->
            val id = k.name.removePrefix(PREFIX).toIntOrNull() ?: return@mapNotNull null
            val config = ClockConfig.decode(v as? String) ?: return@mapNotNull null
            id to config
        }.toMap()
    }

    suspend fun get(appWidgetId: Int): ClockConfig? =
        ClockConfig.decode(context.clockWidgetDataStore.data.first()[key(appWidgetId)])

    suspend fun put(appWidgetId: Int, config: ClockConfig) {
        context.clockWidgetDataStore.edit { it[key(appWidgetId)] = config.encode() }
    }

    suspend fun remove(appWidgetIds: IntArray) {
        context.clockWidgetDataStore.edit { prefs -> appWidgetIds.forEach { prefs.remove(key(it)) } }
    }

    /** After a restore the launcher hands out new ids; move each config across. */
    suspend fun remap(oldIds: IntArray, newIds: IntArray) {
        context.clockWidgetDataStore.edit { prefs ->
            val moved = oldIds.zip(newIds).mapNotNull { (old, new) -> prefs[key(old)]?.let { new to it } }
            oldIds.forEach { prefs.remove(key(it)) }
            moved.forEach { (new, raw) -> prefs[key(new)] = raw }
        }
    }

    private companion object {
        const val PREFIX = "widget_"
    }
}
