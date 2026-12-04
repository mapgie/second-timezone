package com.mapgie.secondtimezone.ui.screens.home

import android.appwidget.AppWidgetManager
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
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material.icons.filled.ChevronRight
import androidx.compose.material3.Card
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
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
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.IconButton
import androidx.compose.material.icons.filled.Delete
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.ui.text.style.TextOverflow
import com.mapgie.secondtimezone.data.model.SavedClock
import com.mapgie.secondtimezone.data.model.putAwayCaption
import com.mapgie.secondtimezone.ui.components.ClockPreview
import com.mapgie.secondtimezone.ui.screens.settings.ChangelogDialog
import com.mapgie.secondtimezone.ui.screens.settings.parseChangelog
import com.mapgie.secondtimezone.widget.ClockConfigActivity
import com.mapgie.secondtimezone.widget.rememberRedrawAllowed
import java.time.Instant

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun HomeScreen() {
    val context = LocalContext.current
    val app = context.applicationContext as SecondTimezoneApplication
    val vm: HomeViewModel = viewModel(factory = HomeViewModel.Factory(app, app.clockWidgetStore))
    val clocks by vm.clocks.collectAsState()
    val saved by vm.saved.collectAsState()
    // The put-away clock whose settings the user is about to delete, by key.
    var forgetting by rememberSaveable { mutableStateOf<String?>(null) }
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

    // The widget whose clock the user is about to take off the board, by id.
    var puttingAway by rememberSaveable { mutableStateOf<Int?>(null) }

    // Add clock is in the bottom bar (MainActivity), clear of the list.
    Scaffold(
        topBar = { TopAppBar(title = { Text("Clocks") }) },
    ) { innerPadding ->
        val list = clocks
        when {
            list == null -> Box(
                Modifier.fillMaxSize().padding(innerPadding),
                contentAlignment = Alignment.Center,
            ) { CircularProgressIndicator() }

            list.isEmpty() && saved.isEmpty() -> EmptyState(
                canPin = canPin,
                modifier = Modifier.padding(innerPadding),
            )

            else -> ClockBoard(
                clocks = list,
                saved = saved,
                onEdit = { id -> context.startActivity(ClockConfigActivity.editIntent(context, id)) },
                onPlaceSaved = { key -> context.startActivity(ClockConfigActivity.newClockIntent(context, key)) },
                onForget = { key -> forgetting = key },
                onPutAway = { id -> puttingAway = id },
                onVersion = { showChangelog = true },
                modifier = Modifier.padding(innerPadding),
            )
        }
    }

    val forgettingClock = saved.firstOrNull { it.key == forgetting }
    if (forgettingClock != null) {
        ForgetDialog(
            label = forgettingClock.config.displayLabel,
            onForget = {
                vm.forget(forgettingClock.key)
                forgetting = null
            },
            onKeep = { forgetting = null },
        )
    }

    val puttingAwayClock = clocks?.firstOrNull { it.appWidgetId == puttingAway }
    if (puttingAwayClock != null) {
        PutAwayDialog(
            label = puttingAwayClock.config?.displayLabel,
            onPutAway = {
                vm.putAway(puttingAwayClock.appWidgetId)
                puttingAway = null
            },
            onCancel = { puttingAway = null },
        )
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
 * full-width rows. Tapping a clock opens its settings. Clocks removed from the home
 * screen are listed after them, put away, to be placed again.
 */
@Composable
private fun ClockBoard(
    clocks: List<PlacedClock>,
    saved: List<SavedClock>,
    onEdit: (Int) -> Unit,
    onPlaceSaved: (String) -> Unit,
    onForget: (String) -> Unit,
    onPutAway: (Int) -> Unit,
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
            contentPadding = PaddingValues(start = side, end = side, top = 8.dp, bottom = 24.dp),
            horizontalArrangement = Arrangement.spacedBy(gap),
            verticalArrangement = Arrangement.spacedBy(24.dp),
        ) {
            items(ready, key = { it.appWidgetId }) { clock ->
                BoardClock(
                    config = clock.config!!,
                    onClick = { onEdit(clock.appWidgetId) },
                    onPutAway = { onPutAway(clock.appWidgetId) },
                )
            }
            items(unset, key = { it.appWidgetId }, span = { GridItemSpan(maxLineSpan) }) { clock ->
                UnsetClockRow(
                    onClick = { onEdit(clock.appWidgetId) },
                    onPutAway = { onPutAway(clock.appWidgetId) },
                )
            }
            if (saved.isNotEmpty()) {
                item(key = "put-away", span = { GridItemSpan(maxLineSpan) }) {
                    PutAwayHeader(first = clocks.isEmpty())
                }
                items(saved, key = { it.key }, span = { GridItemSpan(maxLineSpan) }) { clock ->
                    PutAwayRow(
                        config = clock.config,
                        onPlace = { onPlaceSaved(clock.key) },
                        onForget = { onForget(clock.key) },
                    )
                }
            }
            item(span = { GridItemSpan(maxLineSpan) }) {
                VersionLink(onClick = onVersion)
            }
        }
    }
}

@Composable
private fun BoardClock(config: ClockConfig, onClick: () -> Unit, onPutAway: () -> Unit) {
    // Re-read the offset each minute, so "3 hours ahead" follows a daylight-saving change.
    var now by remember { mutableStateOf(Instant.now()) }
    LaunchedEffect(Unit) {
        while (true) {
            delay(60_000 - System.currentTimeMillis() % 60_000)
            now = Instant.now()
        }
    }
    Box(Modifier.fillMaxWidth()) {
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
        ClockMenu(
            label = config.displayLabel,
            onPutAway = onPutAway,
            modifier = Modifier.align(Alignment.TopEnd),
        )
    }
}

/**
 * A clock's menu on the board. Its one item takes the clock off the board, for a widget
 * Android lists that no home screen shows ([PutAwayDialog]).
 */
@Composable
private fun ClockMenu(label: String?, onPutAway: () -> Unit, modifier: Modifier = Modifier) {
    var open by remember { mutableStateOf(false) }
    Box(modifier) {
        IconButton(onClick = { open = true }) {
            Icon(
                Icons.Filled.MoreVert,
                contentDescription = if (label != null) "More for $label" else "More for this clock",
            )
        }
        DropdownMenu(expanded = open, onDismissRequest = { open = false }) {
            DropdownMenuItem(
                text = { Text("Put away") },
                onClick = {
                    open = false
                    onPutAway()
                },
            )
        }
    }
}

/**
 * Asks before taking a clock off the board. Removing a widget from the home screen puts
 * its clock away by itself; this is for one that is listed but isn't there.
 */
@Composable
private fun PutAwayDialog(label: String?, onPutAway: () -> Unit, onCancel: () -> Unit) {
    AlertDialog(
        onDismissRequest = onCancel,
        title = { Text(if (label != null) "Put $label away?" else "Take this clock off the list?") },
        text = {
            Text(
                "For a clock that isn't on your home screen, though it's listed here. " +
                    (if (label != null) "It moves to Put away with its settings, ready to place again. " else "") +
                    "If it is on your home screen after all, it asks to be set up there.",
            )
        },
        confirmButton = { TextButton(onClick = onPutAway) { Text("Put away") } },
        dismissButton = { TextButton(onClick = onCancel) { Text("Cancel") } },
    )
}

@Composable
private fun UnsetClockRow(onClick: () -> Unit, onPutAway: () -> Unit) {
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
            ClockMenu(label = null, onPutAway = onPutAway)
        }
    }
}

@Composable
private fun PutAwayHeader(first: Boolean) {
    Column(Modifier.padding(top = if (first) 0.dp else 8.dp)) {
        Text(
            "Put away",
            style = MaterialTheme.typography.titleSmall,
            color = MaterialTheme.colorScheme.primary,
        )
        Text(
            "Clocks you removed from your home screen, kept with their settings. Tap one to place it again.",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
}

@Composable
private fun PutAwayRow(config: ClockConfig, onPlace: () -> Unit, onForget: () -> Unit) {
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .semantics { role = Role.Button }
            .clickable(onClickLabel = "Place on home screen", onClick = onPlace),
    ) {
        Row(
            modifier = Modifier.padding(start = 12.dp, top = 8.dp, bottom = 8.dp, end = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            ClockPreview(
                config = config,
                modifier = Modifier.size(56.dp),
                showLabelRow = false,
                redrawAllowed = rememberRedrawAllowed(),
            )
            Spacer(Modifier.width(12.dp))
            Column(Modifier.weight(1f)) {
                Text(
                    config.displayLabel,
                    style = MaterialTheme.typography.titleMedium,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Text(
                    putAwayCaption(config, deviceZone(), Instant.now()),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            IconButton(onClick = onForget) {
                Icon(Icons.Filled.Delete, contentDescription = "Forget ${config.displayLabel}")
            }
        }
    }
}

/** Deleting a put-away clock loses its settings, so ask first. */
@Composable
private fun ForgetDialog(label: String, onForget: () -> Unit, onKeep: () -> Unit) {
    AlertDialog(
        onDismissRequest = onKeep,
        title = { Text("Forget $label?") },
        text = { Text("Its settings are deleted. To use it again you would set it up from the start.") },
        confirmButton = {
            TextButton(onClick = onForget) {
                Text("Forget", color = MaterialTheme.colorScheme.error)
            }
        },
        dismissButton = { TextButton(onClick = onKeep) { Text("Keep") } },
    )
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
