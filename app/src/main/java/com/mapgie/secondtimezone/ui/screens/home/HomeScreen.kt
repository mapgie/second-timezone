package com.mapgie.secondtimezone.ui.screens.home

import android.app.PendingIntent
import android.appwidget.AppWidgetManager
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.ChevronRight
import androidx.compose.material3.Card
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExtendedFloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.viewmodel.compose.viewModel
import com.mapgie.secondtimezone.BuildConfig
import com.mapgie.secondtimezone.SecondTimezoneApplication
import com.mapgie.secondtimezone.data.model.PlacedClock
import com.mapgie.secondtimezone.data.model.cityName
import com.mapgie.secondtimezone.data.model.deviceZone
import com.mapgie.secondtimezone.data.model.formatUtcOffset
import com.mapgie.secondtimezone.data.model.relativeOffsetLabel
import com.mapgie.secondtimezone.ui.components.ClockPreview
import com.mapgie.secondtimezone.ui.screens.settings.ChangelogDialog
import com.mapgie.secondtimezone.ui.screens.settings.parseChangelog
import com.mapgie.secondtimezone.widget.ClockConfigActivity
import com.mapgie.secondtimezone.widget.ClockWidgetProvider
import java.time.Instant
import java.time.ZoneId

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun HomeScreen() {
    val context = LocalContext.current
    val app = context.applicationContext as SecondTimezoneApplication
    val vm: HomeViewModel = viewModel(factory = HomeViewModel.Factory(app, app.clockWidgetStore))
    val clocks by vm.clocks.collectAsState()
    var showChangelog by rememberSaveable { mutableStateOf(false) }

    val lifecycleOwner = LocalLifecycleOwner.current
    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) vm.refresh()
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    val canPin = remember { AppWidgetManager.getInstance(context).isRequestPinAppWidgetSupported }

    Scaffold(
        topBar = { TopAppBar(title = { Text("Clocks") }) },
        floatingActionButton = {
            if (canPin) {
                ExtendedFloatingActionButton(
                    onClick = { requestPinClock(context) },
                    icon = { Icon(Icons.Filled.Add, contentDescription = null) },
                    text = { Text("Add clock") },
                )
            }
        },
    ) { innerPadding ->
        val list = clocks
        when {
            list == null -> Box(
                Modifier.fillMaxSize().padding(innerPadding),
                contentAlignment = Alignment.Center,
            ) { CircularProgressIndicator() }

            list.isEmpty() -> EmptyState(
                canPin = canPin,
                modifier = Modifier.padding(innerPadding),
            )

            else -> LazyColumn(
                modifier = Modifier.fillMaxSize().padding(innerPadding),
                contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 8.dp, bottom = 96.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                items(list, key = { it.appWidgetId }) { clock ->
                    ClockCard(clock, onClick = {
                        context.startActivity(ClockConfigActivity.editIntent(context, clock.appWidgetId))
                    })
                }
                item {
                    VersionLink(onClick = { showChangelog = true })
                }
            }
        }
    }

    if (showChangelog) {
        val entries = remember {
            runCatching {
                parseChangelog(context.assets.open("CHANGELOG.md").bufferedReader().readText())
            }.getOrDefault(emptyList())
        }
        ChangelogDialog(entries = entries, onDismiss = { showChangelog = false })
    }
}

@Composable
private fun ClockCard(clock: PlacedClock, onClick: () -> Unit) {
    val config = clock.config
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .semantics { role = Role.Button }
            .clickable(onClick = onClick),
    ) {
        Row(
            modifier = Modifier.padding(12.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            if (config != null) {
                ClockPreview(config = config, showLabelRow = false, modifier = Modifier.size(72.dp))
                Spacer(Modifier.width(16.dp))
                Column(Modifier.weight(1f)) {
                    Text(config.displayLabel, style = MaterialTheme.typography.titleMedium)
                    val now = Instant.now()
                    val zone = ZoneId.of(config.zoneId)
                    val details = buildList {
                        if (config.displayLabel != cityName(config.zoneId)) add(cityName(config.zoneId))
                        add(formatUtcOffset(zone.rules.getOffset(now).totalSeconds))
                        add(relativeOffsetLabel(zone, deviceZone(), now))
                    }
                    Text(
                        details.joinToString(" · "),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            } else {
                Column(Modifier.weight(1f)) {
                    Text("Clock not set up", style = MaterialTheme.typography.titleMedium)
                    Text(
                        "Tap to choose its timezone",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
            Icon(Icons.Filled.ChevronRight, contentDescription = "Edit clock")
        }
    }
}

@Composable
private fun EmptyState(canPin: Boolean, modifier: Modifier = Modifier) {
    Column(
        modifier = modifier
            .fillMaxSize()
            .padding(32.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
    ) {
        Text("No clocks yet", style = MaterialTheme.typography.headlineSmall)
        Spacer(Modifier.height(8.dp))
        Text(
            text = if (canPin) {
                "Tap Add clock, or long-press your home screen and pick Widgets, then Second Timezone."
            } else {
                "Long-press your home screen, pick Widgets, then Second Timezone."
            },
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = TextAlign.Center,
        )
    }
}

@Composable
private fun VersionLink(onClick: () -> Unit) {
    TextButton(onClick = onClick, modifier = Modifier.fillMaxWidth()) {
        Text(
            text = "v${BuildConfig.VERSION_NAME}",
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
}

/**
 * Asks the launcher to place a clock. Once it is placed, the system fills the widget id
 * into the callback intent, which opens its settings. If the launcher ignores the callback
 * the widget shows "Tap to choose a timezone" instead.
 */
private fun requestPinClock(context: Context) {
    val manager = AppWidgetManager.getInstance(context)
    val callback = PendingIntent.getActivity(
        context,
        0,
        Intent(context, ClockConfigActivity::class.java).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK),
        // Mutable so the system can add EXTRA_APPWIDGET_ID. The intent is explicit.
        PendingIntent.FLAG_MUTABLE or PendingIntent.FLAG_UPDATE_CURRENT,
    )
    manager.requestPinAppWidget(ComponentName(context, ClockWidgetProvider::class.java), null, callback)
}
