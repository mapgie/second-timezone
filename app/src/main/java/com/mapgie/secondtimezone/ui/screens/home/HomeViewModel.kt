package com.mapgie.secondtimezone.ui.screens.home

import android.appwidget.AppWidgetManager
import android.content.Context
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.mapgie.secondtimezone.data.model.PlacedClock
import com.mapgie.secondtimezone.data.model.SavedClock
import com.mapgie.secondtimezone.data.model.placedClocks
import com.mapgie.secondtimezone.widget.ClockWidgetProvider
import com.mapgie.secondtimezone.widget.ClockWidgetStore
import com.mapgie.secondtimezone.widget.WidgetRefresh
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
        combine(placedIds, store.all, store.hidden) { ids, configs, hidden ->
            placedClocks(ids, configs, Instant.now(), hidden)
        }
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), null)

    /** Clocks put away when their widgets were removed, ready to be placed again. */
    val saved: StateFlow<List<SavedClock>> =
        store.saved.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    /** Deletes a put-away clock's settings for good. */
    fun forget(savedKey: String) {
        viewModelScope.launch { store.forget(savedKey) }
    }

    /**
     * Takes a clock off the board and puts it away, for a widget Android lists that isn't
     * on the home screen ([ClockWidgetStore.putAwayFromBoard]). Redrawn, in case it is
     * there after all: it then asks to be set up.
     */
    fun putAway(appWidgetId: Int) {
        viewModelScope.launch {
            store.putAwayFromBoard(appWidgetId)
            ClockWidgetProvider.render(appContext, AppWidgetManager.getInstance(appContext), store, appWidgetId)
            WidgetRefresh.schedule(appContext, store)
        }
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
