package com.mapgie.secondtimezone.ui.screens.home

import android.content.Context
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.mapgie.secondtimezone.data.model.PlacedClock
import com.mapgie.secondtimezone.data.model.SavedClock
import com.mapgie.secondtimezone.data.model.placedClocks
import com.mapgie.secondtimezone.widget.ClockWidgetProvider
import com.mapgie.secondtimezone.widget.ClockWidgetStore
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import java.time.Instant

class HomeViewModel(
    private val appContext: Context,
    private val store: ClockWidgetStore,
) : ViewModel() {

    // The launcher has no change feed for placed widgets, so the screen calls refresh() on resume.
    private val placedIds = MutableStateFlow(ClockWidgetProvider.placedIds(appContext).toList())

    /** Null until the first read completes, so the empty state does not flash. */
    val clocks: StateFlow<List<PlacedClock>?> =
        combine(placedIds, store.all) { ids, configs -> placedClocks(ids, configs, Instant.now()) }
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), null)

    /** Clocks put away when their widgets were removed, ready to be placed again. */
    val saved: StateFlow<List<SavedClock>> =
        store.saved.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    /** Deletes a put-away clock's settings for good. */
    fun forget(savedKey: String) {
        viewModelScope.launch { store.forget(savedKey) }
    }

    fun refresh() {
        placedIds.value = ClockWidgetProvider.placedIds(appContext).toList()
    }

    class Factory(private val appContext: Context, private val store: ClockWidgetStore) :
        ViewModelProvider.Factory {
        override fun <T : ViewModel> create(modelClass: Class<T>): T {
            @Suppress("UNCHECKED_CAST")
            return HomeViewModel(appContext, store) as T
        }
    }
}
