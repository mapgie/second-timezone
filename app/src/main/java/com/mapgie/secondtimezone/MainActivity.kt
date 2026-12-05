package com.mapgie.secondtimezone

import android.appwidget.AppWidgetManager
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Schedule
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import com.mapgie.secondtimezone.ui.AppState
import com.mapgie.secondtimezone.ui.MainViewModel
import com.mapgie.secondtimezone.ui.navigation.Screen
import com.mapgie.secondtimezone.ui.screens.home.HomeScreen
import com.mapgie.secondtimezone.ui.screens.licenses.LicensesScreen
import com.mapgie.secondtimezone.ui.screens.settings.SettingsScreen
import com.mapgie.secondtimezone.ui.theme.AppThemeHost
import com.mapgie.secondtimezone.widget.ClockConfigActivity
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking

class MainActivity : ComponentActivity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        val app = application as SecondTimezoneApplication
        val initialPrefs = runBlocking { app.preferencesStore.preferences.first() }

        setContent {
            val mainVm: MainViewModel = viewModel(
                factory = MainViewModel.Factory(app)
            )
            val appState by mainVm.appState.collectAsState()
            AppThemeHost(app = app, initialPrefs = initialPrefs) {
                when (appState) {
                    AppState.LOADING -> Box(
                        Modifier.fillMaxSize(),
                        contentAlignment = Alignment.Center
                    ) {
                        CircularProgressIndicator()
                    }

                    AppState.READY -> MainNavHost(app = app)
                }
            }
        }
    }
}

@androidx.compose.runtime.Composable
private fun MainNavHost(app: SecondTimezoneApplication) {
    val navController = rememberNavController()
    val backStackEntry by navController.currentBackStackEntryAsState()
    val currentRoute = backStackEntry?.destination?.route

    val bottomNavRoutes = listOf(Screen.Home.route, Screen.Settings.route)
    val showBottomBar = bottomNavRoutes.any { currentRoute?.startsWith(it) == true }
    val context = LocalContext.current
    val canPin = remember { AppWidgetManager.getInstance(context).isRequestPinAppWidgetSupported }

    Scaffold(
        bottomBar = {
            if (showBottomBar) {
                NavigationBar {
                    NavigationBarItem(
                        selected = currentRoute == Screen.Home.route,
                        onClick = {
                            navController.navigate(Screen.Home.route) {
                                popUpTo(navController.graph.findStartDestination().id) {
                                    saveState = true
                                }
                                launchSingleTop = true
                                restoreState = true
                            }
                        },
                        icon = { Icon(Icons.Default.Schedule, contentDescription = "Clocks") },
                        label = { Text("Clocks") }
                    )
                    if (canPin) {
                        // Not a destination: sets a clock up, then places it on the home screen.
                        NavigationBarItem(
                            selected = false,
                            onClick = { context.startActivity(ClockConfigActivity.newClockIntent(context)) },
                            icon = { Icon(Icons.Default.Add, contentDescription = "Add clock") },
                            label = { Text("Add clock") }
                        )
                    }
                    NavigationBarItem(
                        selected = currentRoute == Screen.Settings.route,
                        onClick = {
                            navController.navigate(Screen.Settings.route) {
                                popUpTo(navController.graph.findStartDestination().id) {
                                    saveState = true
                                }
                                launchSingleTop = true
                                restoreState = true
                            }
                        },
                        icon = { Icon(Icons.Default.Settings, contentDescription = "Settings") },
                        label = { Text("Settings") }
                    )
                }
            }
        }
    ) { innerPadding ->
        NavHost(
            navController = navController,
            startDestination = Screen.Home.route,
            modifier = Modifier.padding(innerPadding)
        ) {
            composable(Screen.Home.route) {
                HomeScreen()
            }
            composable(Screen.Settings.route) {
                SettingsScreen(
                    onNavigateToLicenses = { navController.navigate(Screen.Licenses.route) }
                )
            }
            composable(Screen.Licenses.route) {
                LicensesScreen(onBack = { navController.popBackStack() })
            }
        }
    }
}
