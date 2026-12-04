package com.mapgie.secondtimezone.widget

import android.content.Context
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.mapgie.secondtimezone.data.model.ClockConfig
import com.mapgie.secondtimezone.data.model.SavedClock
import com.mapgie.secondtimezone.data.model.newestFirst
import com.mapgie.secondtimezone.data.model.putAway
import java.util.UUID
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map

private val Context.clockWidgetDataStore by preferencesDataStore(name = "clock_widgets")

/**
 * One [ClockConfig] per placed widget, keyed by appWidgetId, and the clocks put away when
 * their widgets were removed ([SavedClock]), each under a key of its own. Lives on the
 * device only.
 */
class ClockWidgetStore(private val context: Context) {

    private fun key(appWidgetId: Int) = stringPreferencesKey("$PREFIX$appWidgetId")

    /** Every stored config by widget id. Widgets since removed are put away in [putAwayWidgets]. */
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

    /** Clocks put away, the most recently put away first. */
    val saved: Flow<List<SavedClock>> = context.clockWidgetDataStore.data.map { prefs ->
        newestFirst(
            prefs.asMap().mapNotNull { (k, v) ->
                if (!k.name.startsWith(SAVED_PREFIX)) null else SavedClock.decode(k.name, v as? String)
            },
        )
    }

    suspend fun getSaved(savedKey: String): ClockConfig? =
        SavedClock.decode(savedKey, context.clockWidgetDataStore.data.first()[stringPreferencesKey(savedKey)])?.config

    /**
     * Widgets removed from the home screen: their clocks are put away rather than deleted,
     * so they can be placed again later ([putAway]). Widgets never set up leave nothing.
     */
    suspend fun putAwayWidgets(appWidgetIds: IntArray, nowMillis: Long = System.currentTimeMillis()) {
        context.clockWidgetDataStore.edit { prefs ->
            val removed = appWidgetIds.asList().mapNotNull { ClockConfig.decode(prefs[key(it)]) }
            appWidgetIds.forEach { prefs.remove(key(it)) }
            val before = prefs.asMap().mapNotNull { (k, v) ->
                if (!k.name.startsWith(SAVED_PREFIX)) null else SavedClock.decode(k.name, v as? String)
            }
            val after = putAway(before, removed, nowMillis) { "$SAVED_PREFIX${UUID.randomUUID()}" }
            val kept = after.map { it.key }.toSet()
            before.filter { it.key !in kept }.forEach { prefs.remove(stringPreferencesKey(it.key)) }
            after.forEach { prefs[stringPreferencesKey(it.key)] = it.encode() }
        }
    }

    /** Forgets a put-away clock: placed again, or deleted from the app's list. */
    suspend fun forget(savedKey: String) {
        if (!savedKey.startsWith(SAVED_PREFIX)) return
        context.clockWidgetDataStore.edit { it.remove(stringPreferencesKey(savedKey)) }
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
        const val SAVED_PREFIX = "saved_"
    }
}
