package com.mapgie.secondtimezone.widget

import android.appwidget.AppWidgetManager
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.mapgie.secondtimezone.data.model.ClockConfig
import com.mapgie.secondtimezone.data.model.WidgetShape
import com.mapgie.secondtimezone.data.model.ZoneChoice
import com.mapgie.secondtimezone.data.model.deviceZone
import com.mapgie.secondtimezone.data.model.isPlaceZone
import com.mapgie.secondtimezone.data.model.zoneCatalog
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.time.Instant

/**
 * Holds the draft config for one widget while the settings screen is open. A clock set up
 * in the app before it is placed has no widget id yet ([AppWidgetManager.INVALID_APPWIDGET_ID]);
 * it starts from a put-away clock ([savedKey]) or, new, on a face that suits its [shape].
 */
class ClockConfigViewModel(
    private val store: ClockWidgetStore,
    private val appWidgetId: Int,
    private val shape: WidgetShape,
    private val savedKey: String? = null,
) : ViewModel() {

    private val _config = MutableStateFlow<ClockConfig?>(null)
    /** Null until the stored config (or a fresh default) has loaded. */
    val config: StateFlow<ClockConfig?> = _config.asStateFlow()

    private val _opened = MutableStateFlow<ClockConfig?>(null)
    /** The clock as the screen opened on it, to tell whether anything has changed since. */
    val opened: StateFlow<ClockConfig?> = _opened.asStateFlow()

    private val _isNew = MutableStateFlow(true)
    val isNew: StateFlow<Boolean> = _isNew.asStateFlow()

    private val _zones = MutableStateFlow<List<ZoneChoice>>(emptyList())
    val zones: StateFlow<List<ZoneChoice>> = _zones.asStateFlow()

    init {
        viewModelScope.launch {
            val stored = when {
                appWidgetId != AppWidgetManager.INVALID_APPWIDGET_ID -> store.get(appWidgetId)
                savedKey != null -> store.getSaved(savedKey)
                else -> null
            }
            _isNew.value = stored == null
            val start = stored ?: ClockConfig(zoneId = defaultZoneId(), face = shape.defaultFace)
            _opened.value = start
            _config.value = start
        }
        viewModelScope.launch {
            _zones.value = withContext(Dispatchers.Default) { zoneCatalog(Instant.now()) }
        }
    }

    fun update(transform: (ClockConfig) -> ClockConfig) {
        _config.update { it?.let(transform) }
    }

    /** Stores the draft. Returns false if nothing has loaded yet. */
    suspend fun save(): Boolean {
        val draft = _config.value ?: return false
        store.put(appWidgetId, draft)
        return true
    }

    private fun defaultZoneId(): String =
        deviceZone().id.takeIf(::isPlaceZone) ?: "Europe/London"

    class Factory(
        private val store: ClockWidgetStore,
        private val appWidgetId: Int,
        private val shape: WidgetShape,
        private val savedKey: String? = null,
    ) : ViewModelProvider.Factory {
        override fun <T : ViewModel> create(modelClass: Class<T>): T {
            @Suppress("UNCHECKED_CAST")
            return ClockConfigViewModel(store, appWidgetId, shape, savedKey) as T
        }
    }
}
