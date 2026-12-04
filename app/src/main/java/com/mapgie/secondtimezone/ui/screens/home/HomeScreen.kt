package com.mapgie.secondtimezone.ui.screens.home

import android.app.PendingIntent
import android.appwidget.AppWidgetManager
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.ui.draw.clip
import com.mapgie.secondtimezone.data.model.BOARD_MAX_CLOCK_DP
import com.mapgie.secondtimezone.data.model.ClockConfig
import com.mapgie.secondtimezone.data.model.boardCaption
import com.mapgie.secondtimezone.data.model.boardColumns
import kotlinx.coroutines.delay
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
import com.mapgie.secondtimezone.data.model.deviceZone
import com.mapgie.secondtimezone.ui.components.ClockPreview
import com.mapgie.secondtimezone.ui.screens.settings.ChangelogDialog
import com.mapgie.secondtimezone.ui.screens.settings.parseChangelog
import com.mapgie.secondtimezone.widget.ClockConfigActivity
import com.mapgie.secondtimezone.widget.ClockWidgetProvider
import com.mapgie.secondtimezone.widget.rememberRedrawAllowed
import java.time.Instant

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

            else -> ClockBoard(
                clocks = list,
                onEdit = { id -> context.startActivity(ClockConfigActivity.editIntent(context, id)) },
                onVersion = { showChangelog = true },
                modifier = Modifier.padding(innerPadding),
            )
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

/**
 * The clocks, large and live, as they look on the home screen: one or two fill the
 * width, more sit in a grid ([boardColumns]). Widgets that were never set up follow as
 * full-width rows. Tapping a clock opens its settings.
 */
@Composable
private fun ClockBoard(
    clocks: List<PlacedClock>,
    onEdit: (Int) -> Unit,
    onVersion: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val (ready, unset) = clocks.partition { it.config != null }
    BoxWithConstraints(modifier.fillMaxSize()) {
        val side = 16.dp
        val gap = 16.dp
        val columns = boardColumns((maxWidth - side * 2).value, ready.size)
        LazyVerticalGrid(
            columns = GridCells.Fixed(columns),
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(start = side, end = side, top = 8.dp, bottom = 96.dp),
            horizontalArrangement = Arrangement.spacedBy(gap),
            verticalArrangement = Arrangement.spacedBy(24.dp),
        ) {
            items(ready, key = { it.appWidgetId }) { clock ->
                BoardClock(clock.config!!, onClick = { onEdit(clock.appWidgetId) })
            }
            items(unset, key = { it.appWidgetId }, span = { GridItemSpan(maxLineSpan) }) { clock ->
                UnsetClockRow(onClick = { onEdit(clock.appWidgetId) })
            }
            item(span = { GridItemSpan(maxLineSpan) }) {
                VersionLink(onClick = onVersion)
            }
        }
    }
}

@Composable
private fun BoardClock(config: ClockConfig, onClick: () -> Unit) {
    // Re-read the offset each minute, so "3 hours ahead" follows a daylight-saving change.
    var now by remember { mutableStateOf(Instant.now()) }
    LaunchedEffect(Unit) {
        while (true) {
            delay(60_000 - System.currentTimeMillis() % 60_000)
            now = Instant.now()
        }
    }
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(16.dp))
            .semantics(mergeDescendants = true) { role = Role.Button }
            .clickable(onClickLabel = "Edit clock", onClick = onClick)
            .padding(vertical = 8.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        ClockPreview(
            config = config,
            modifier = Modifier.widthIn(max = BOARD_MAX_CLOCK_DP.dp).fillMaxWidth(),
            // As the home screen shows it: LCD and LED in the phone's font until allowed.
            redrawAllowed = rememberRedrawAllowed(),
        )
        Spacer(Modifier.height(6.dp))
        Text(
            text = boardCaption(config, deviceZone(), now),
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = TextAlign.Center,
        )
    }
}

@Composable
private fun UnsetClockRow(onClick: () -> Unit) {
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .semantics { role = Role.Button }
            .clickable(onClick = onClick),
    ) {
        Row(
            modifier = Modifier.padding(16.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Column(Modifier.weight(1f)) {
                Text("Clock not set up", style = MaterialTheme.typography.titleMedium)
                Text(
                    "Tap to choose its timezone",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            Icon(Icons.Filled.ChevronRight, contentDescription = null)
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
