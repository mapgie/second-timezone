package com.mapgie.secondtimezone.ui

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.mapgie.secondtimezone.SecondTimezoneApplication
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

enum class AppState { LOADING, READY }

class MainViewModel(private val app: SecondTimezoneApplication) : ViewModel() {

    private val _appState = MutableStateFlow(AppState.LOADING)
    val appState: StateFlow<AppState> = _appState.asStateFlow()

    init {
        viewModelScope.launch {
            // Perform any async startup work here (e.g. DB migrations, one-time seeds).
            // Set READY when the app is ready to show content.
            _appState.value = AppState.READY
        }
    }

    class Factory(private val app: SecondTimezoneApplication) : ViewModelProvider.Factory {
        override fun <T : ViewModel> create(modelClass: Class<T>): T {
            @Suppress("UNCHECKED_CAST")
            return MainViewModel(app) as T
        }
    }
}
