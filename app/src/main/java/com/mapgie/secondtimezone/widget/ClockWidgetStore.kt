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

    private fun hiddenKey(appWidgetId: Int) = stringPreferencesKey("$HIDDEN_PREFIX$appWidgetId")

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

    /** Saves a widget's settings. A widget set up again comes back onto the board ([hidden]). */
    suspend fun put(appWidgetId: Int, config: ClockConfig) {
        context.clockWidgetDataStore.edit {
            it[key(appWidgetId)] = config.encode()
            it.remove(hiddenKey(appWidgetId))
        }
    }

    /**
     * Widget ids taken off the app's board ([putAwayFromBoard]). Android can report a widget
     * id as placed that no home screen shows: a launcher that answered a placement and then
     * never put the widget down keeps it bound, and only the launcher can delete it.
     */
    val hidden: Flow<Set<Int>> = context.clockWidgetDataStore.data.map { prefs ->
        prefs.asMap().keys.mapNotNull { k ->
            if (!k.name.startsWith(HIDDEN_PREFIX)) null else k.name.removePrefix(HIDDEN_PREFIX).toIntOrNull()
        }.toSet()
    }

    /**
     * Takes a widget off the board: its clock is put away with its settings, as if the
     * widget had been removed, and the id is no longer listed. If the widget is on a home
     * screen after all it asks to be set up there, and setting it up lists it again ([put]).
     */
    suspend fun putAwayFromBoard(appWidgetId: Int, nowMillis: Long = System.currentTimeMillis()) {
        putAwayWidgets(intArrayOf(appWidgetId), nowMillis)
        context.clockWidgetDataStore.edit { it[hiddenKey(appWidgetId)] = HIDDEN }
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
            appWidgetIds.forEach {
                prefs.remove(key(it))
                prefs.remove(hiddenKey(it))
            }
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
            val hiddenNew = oldIds.zip(newIds).filter { (old, _) -> prefs[hiddenKey(old)] != null }.map { it.second }
            oldIds.forEach {
                prefs.remove(key(it))
                prefs.remove(hiddenKey(it))
            }
            moved.forEach { (new, raw) -> prefs[key(new)] = raw }
            hiddenNew.forEach { prefs[hiddenKey(it)] = HIDDEN }
        }
    }

    private companion object {
        const val PREFIX = "widget_"
        const val SAVED_PREFIX = "saved_"
        const val HIDDEN_PREFIX = "hidden_"
        const val HIDDEN = "1"
    }
}
