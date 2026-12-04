package com.mapgie.secondtimezone.widget

import android.graphics.Typeface
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.ChevronRight
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Slider
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.VerticalDivider
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.CompositingStrategy
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.mapgie.secondtimezone.data.model.AnalogueStyle
import com.mapgie.secondtimezone.data.model.ClockConfig
import com.mapgie.secondtimezone.data.model.ClockFace
import com.mapgie.secondtimezone.data.model.ClockPalette
import com.mapgie.secondtimezone.data.model.DateDisplay
import com.mapgie.secondtimezone.data.model.DayNightIndicator
import com.mapgie.secondtimezone.data.model.DialMarks
import com.mapgie.secondtimezone.data.model.DialRim
import com.mapgie.secondtimezone.data.model.DialShape
import com.mapgie.secondtimezone.data.model.HandStyle
import com.mapgie.secondtimezone.data.model.DigitalStyle
import com.mapgie.secondtimezone.data.model.HourFormat
import com.mapgie.secondtimezone.data.model.LabelFont
import com.mapgie.secondtimezone.data.model.LabelPlacement
import com.mapgie.secondtimezone.data.model.TimeInDigits
import com.mapgie.secondtimezone.data.model.ZoneChoice
import com.mapgie.secondtimezone.data.model.cityName
import com.mapgie.secondtimezone.data.model.contrastRatio
import com.mapgie.secondtimezone.data.model.deviceZone
import com.mapgie.secondtimezone.data.model.fadedTo
import com.mapgie.secondtimezone.data.model.isDaytime
import com.mapgie.secondtimezone.data.model.formatUtcOffset
import com.mapgie.secondtimezone.data.model.opacityPercent
import com.mapgie.secondtimezone.data.model.regionName
import com.mapgie.secondtimezone.data.model.relativeOffsetLabel
import com.mapgie.secondtimezone.data.model.searchZones
import com.mapgie.secondtimezone.data.model.shape
import com.mapgie.secondtimezone.data.model.wantsWider
import com.mapgie.secondtimezone.data.model.withOpacity
import com.mapgie.secondtimezone.ui.components.ClockPreview
import com.mapgie.secondtimezone.ui.screens.settings.SwitchRow
import com.mapgie.secondtimezone.ui.theme.ColorPickerDialog
import java.time.Instant
import java.time.ZoneId

/** Which colour the picker dialog is editing. */
private enum class ColorSlot(val label: String) {
    FACE("Background"),
    MARKS("Markings and label"),
    HANDS("Hands"),
    SECONDS("Second hand"),
}

/** The digital face has no hands or markings: its colours are the time and the rest. */
private fun ColorSlot.labelFor(face: ClockFace): String = when {
    !face.isDigital -> label
    this == ColorSlot.MARKS -> "Date and label"
    this == ColorSlot.HANDS -> "Time"
    else -> label
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ClockConfigScreen(
    viewModel: ClockConfigViewModel,
    onCancel: () -> Unit,
    onSave: () -> Unit,
    /** Opened from a widget asking for leave to redraw: ask again here, with the reasons. */
    askRedrawOnOpen: Boolean = false,
    /** A clock set up in the app, not placed yet: saving places it ([ClockPlacement]). */
    placing: Boolean = false,
    /** A placed clock's size on the home screen, held upright, or 0 when unknown. */
    placedWidthDp: Float = 0f,
    placedHeightDp: Float = 0f,
) {
    val config by viewModel.config.collectAsState()
    val isNew by viewModel.isNew.collectAsState()
    val zones by viewModel.zones.collectAsState()
    var pickingZone by rememberSaveable { mutableStateOf(false) }
    // Which colours of a fading clock are being edited, and shown in the preview. Until
    // picked, the ones in use there now.
    var editingNight by rememberSaveable { mutableStateOf<Boolean?>(null) }
    // LCD and LED need the app to redraw them each minute, which needs the user's leave.
    val redrawAllowed = rememberRedrawAllowed()
    var askingRedraw by rememberSaveable { mutableStateOf(false) }
    var askedOnOpen by rememberSaveable { mutableStateOf(false) }
    val context = LocalContext.current

    val opened by viewModel.opened.collectAsState()
    // Leaving with changes asks first: back and the close button would otherwise drop them.
    var askingToLeave by rememberSaveable { mutableStateOf(false) }
    val changed = config != null && opened != null && config != opened
    fun leave() {
        if (changed) askingToLeave = true else onCancel()
    }

    BackHandler(enabled = pickingZone) { pickingZone = false }
    BackHandler(enabled = !pickingZone && changed) { askingToLeave = true }

    val current = config
    if (current == null) {
        Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) { CircularProgressIndicator() }
        return
    }

    val night = current.fadeToNight && (editingNight ?: !isDaytime(current.zoneId, Instant.now()))
    val previewDaylight = if (current.fadeToNight) (if (night) 0f else 1f) else null
    val city = cityName(current.zoneId)

    LaunchedEffect(current.redrawnEveryMinute) {
        if (askRedrawOnOpen && !askedOnOpen && current.redrawnEveryMinute && !redrawAllowed) {
            askedOnOpen = true
            askingRedraw = true
        }
    }

    if (askingToLeave) {
        LeaveDialog(
            placing = placing,
            onSave = {
                askingToLeave = false
                onSave()
            },
            onDiscard = {
                askingToLeave = false
                onCancel()
            },
            onKeepEditing = { askingToLeave = false },
        )
    }

    if (askingRedraw) {
        RedrawDialog(
            onAllow = {
                askingRedraw = false
                openRedrawSettings(context)
            },
            onDismiss = { askingRedraw = false },
        )
    }

    if (pickingZone) {
        ZonePicker(
            zones = zones,
            selectedId = current.zoneId,
            onPick = { id ->
                viewModel.update { it.copy(zoneId = id) }
                pickingZone = false
            },
            onBack = { pickingZone = false },
        )
        return
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text(if (isNew) "New clock" else "Edit clock") },
                navigationIcon = {
                    IconButton(onClick = { leave() }) {
                        Icon(Icons.Filled.Close, contentDescription = "Cancel")
                    }
                },
                actions = { TextButton(onClick = onSave) { Text(if (placing) "Place" else "Save") } },
            )
        },
    ) { innerPadding ->
        val scroll = rememberScrollState()
        val settings: @Composable ColumnScope.() -> Unit = {
            SectionHeader("Timezone")
            ZoneRow(zoneId = current.zoneId, onClick = { pickingZone = true })

            SectionHeader("Label")
            OutlinedTextField(
                value = current.label,
                onValueChange = { text -> viewModel.update { it.copy(label = text.take(40)) } },
                singleLine = true,
                placeholder = { Text(cityName(current.zoneId)) },
                supportingText = { Text("Leave blank to use the city name") },
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp),
            )
            Box(Modifier.padding(horizontal = 16.dp, vertical = 4.dp)) {
                SwitchRow(
                    label = "Show label",
                    supportingText = "The clock's name, under it or on the face",
                    checked = current.showLabel,
                    onCheckedChange = { on -> viewModel.update { it.copy(showLabel = on) } },
                )
            }
            if (current.showLabel) {
                Row(
                    modifier = Modifier.padding(horizontal = 16.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    LabelPlacement.entries.forEach { placement ->
                        val selected = current.labelPlacement == placement
                        FilterChip(
                            selected = selected,
                            onClick = { viewModel.update { it.copy(labelPlacement = placement) } },
                            label = { Text(placement.label) },
                            leadingIcon = if (selected) {
                                { Icon(Icons.Filled.Check, contentDescription = null, modifier = Modifier.size(18.dp)) }
                            } else null,
                        )
                    }
                }
            }
            if (current.labelOnFace) {
                ChipRow(
                    options = LabelFont.entries,
                    selected = current.labelFont,
                    label = { it.label },
                    typeface = { Typeface.create(it.family, Typeface.NORMAL) },
                    onPick = { font -> viewModel.update { it.copy(labelFont = font) } },
                )
            }

            SectionHeader("Face")
            FacePicker(current, onPick = { face ->
                viewModel.update { it.copy(face = face) }
                // Ask straight away: without leave the home screen can't show these digits.
                if (current.copy(face = face).redrawnEveryMinute && !redrawAllowed) askingRedraw = true
            })
            if (current.redrawnEveryMinute) {
                RedrawNotice(allowed = redrawAllowed, onAllow = { openRedrawSettings(context) })
            }
            // Android won't let the app resize a placed clock, so say how.
            if (wantsWider(current.face, placedWidthDp, placedHeightDp)) {
                Hint(
                    "These digits grow with the width. Drag the clock's corners on your home screen to make it wider.",
                    modifier = Modifier.semantics { liveRegion = LiveRegionMode.Polite },
                )
            }

            if (!current.face.isDigital) {
                // A ready-made look, then each part on its own: picking a preset sets all three.
                SectionHeader("Style")
                LookPicker(
                    options = AnalogueStyle.entries,
                    selected = current.matchingStyle,
                    label = { it.label },
                    look = { current.withStyle(it) },
                    onPick = { style -> viewModel.update { it.withStyle(style) } },
                )
                SectionHeader("Markings")
                LookPicker(
                    options = DialMarks.entries,
                    selected = current.marks,
                    label = { it.label },
                    look = { current.copy(marks = it) },
                    onPick = { marks -> viewModel.update { it.copy(marks = marks) } },
                )
                SectionHeader("Hands")
                LookPicker(
                    options = HandStyle.entries,
                    selected = current.hands,
                    label = { it.label },
                    look = { current.copy(hands = it) },
                    onPick = { hands -> viewModel.update { it.copy(hands = hands) } },
                )
                SectionHeader("Rim")
                LookPicker(
                    options = DialRim.entries,
                    selected = current.rim,
                    label = { it.label },
                    look = { current.copy(rim = it) },
                    onPick = { rim -> viewModel.update { it.copy(rim = rim) } },
                )
                if (current.rim != DialRim.NONE) {
                    OwnColourRows(
                        current,
                        listOf(OwnColour("Rim colour", "Rim", current.rimColor, current.markColor) { c, v -> c.copy(rimColor = v) }),
                        onChange = { change -> viewModel.update(change) },
                    )
                }
            }

            if (current.face == ClockFace.DIGITAL) {
                SectionHeader("Font")
                ChipRow(
                    options = DigitalStyle.fonts,
                    selected = current.digitalStyle,
                    label = { it.label },
                    typeface = { it.typeface(context) },
                    onPick = { style -> viewModel.update { it.copy(digitalStyle = style) } },
                )
            }

            // The digital face, and the time in digits towards 6 o'clock on a face with hands.
            if (current.face.isDigital || current.hasTimeWindow) {
                SectionHeader("Time format")
                Row(
                    modifier = Modifier.padding(horizontal = 16.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    HourFormat.entries.forEach { format ->
                        val selected = current.hourFormat == format
                        FilterChip(
                            selected = selected,
                            onClick = { viewModel.update { it.copy(hourFormat = format) } },
                            label = { Text(format.label) },
                            leadingIcon = if (selected) {
                                { Icon(Icons.Filled.Check, contentDescription = null, modifier = Modifier.size(18.dp)) }
                            } else null,
                        )
                    }
                }
            }

            SectionHeader("Date")
            ChipRow(
                options = DateDisplay.entries,
                selected = current.date,
                label = { it.label },
                onPick = { date -> viewModel.update { it.copy(date = date) } },
            )
            if (current.showsWeekday) {
                Hint("Sunday is shown in red.")
            }

            SectionHeader("Day and night")
            ChipRow(
                options = DayNightIndicator.entries,
                selected = current.indicator,
                label = { it.label },
                onPick = { indicator -> viewModel.update { it.copy(indicator = indicator) } },
            )
            when {
                current.indicator.followsDaylight -> Hint(
                    if (current.face.isDigital) "Beside the date. Day is 6:00 to 18:00 in $city."
                    else "A small dial towards 6 o'clock. Day is 6:00 to 18:00 in $city.",
                )
                current.indicator == DayNightIndicator.OFFSET -> Hint("Hours ahead of or behind your phone's time.")
            }
            Box(Modifier.padding(horizontal = 16.dp, vertical = 4.dp)) {
                SwitchRow(
                    label = "Fade to night colours",
                    supportingText = "Over the hour around 18:00 and back around 6:00 in $city. " +
                        "Pick both under Colours.",
                    checked = current.fadeToNight,
                    onCheckedChange = { on ->
                        viewModel.update { it.copy(fadeToNight = on) }
                        // Show the night straight away: that is what was just turned on.
                        editingNight = if (on) true else null
                    },
                )
            }

            // A digital face is digits already: this is for faces with hands.
            if (!current.face.isDigital) {
                SectionHeader("Add mini digital clock")
                ChipRow(
                    options = TimeInDigits.entries,
                    selected = current.timeInDigits,
                    label = { it.label },
                    onPick = { choice -> viewModel.update { it.copy(timeInDigits = choice) } },
                )
                val whose = when (current.timeInDigits) {
                    TimeInDigits.CLOCK -> "The time in $city"
                    TimeInDigits.PHONE -> "Your phone's time, wherever you are,"
                    TimeInDigits.NONE -> null
                }
                if (whose != null) {
                    val where = if (current.hasSubDial) "above the day and night dial" else "towards 6 o'clock"
                    Hint("$whose in digits, $where. The hands sweep over it.", Modifier.semantics { liveRegion = LiveRegionMode.Polite })
                }
                if (current.hasTimeWindow) {
                    MiniClockColours(current, onChange = { change -> viewModel.update(change) })
                }
            }

            SectionHeader("Background")
            Row(
                modifier = Modifier.padding(horizontal = 16.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                DialShape.entries.forEach { shape ->
                    val selected = current.shape == shape
                    FilterChip(
                        selected = selected,
                        onClick = { viewModel.update { it.copy(shape = shape) } },
                        label = { Text(shape.labelFor(current.face)) },
                        leadingIcon = if (selected) {
                            { Icon(Icons.Filled.Check, contentDescription = null, modifier = Modifier.size(18.dp)) }
                        } else null,
                    )
                }
            }
            if (current.shape != DialShape.NONE) {
                OpacitySlider(
                    percent = opacityPercent(current.faceColor),
                    onChange = { p -> viewModel.update { it.copy(faceColor = withOpacity(it.faceColor, p)) } },
                )
            }

            SectionHeader("Colours")
            if (current.fadeToNight) {
                // One end of the fade at a time; the preview shows the one being edited.
                Row(
                    modifier = Modifier.padding(horizontal = 16.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    listOf(false to "By day", true to "At night").forEach { (isNight, label) ->
                        val selected = night == isNight
                        FilterChip(
                            selected = selected,
                            onClick = { editingNight = isNight },
                            label = { Text(label) },
                            leadingIcon = if (selected) {
                                { Icon(Icons.Filled.Check, contentDescription = null, modifier = Modifier.size(18.dp)) }
                            } else null,
                        )
                    }
                }
            }
            if (night) {
                // The night colours, edited through the clock as it looks at night.
                val atNight = current.fadedTo(0f)
                PalettePicker(
                    selected = current.matchingNightPalette,
                    onPick = { palette -> viewModel.update { it.withNightPalette(palette) } },
                )
                ContrastHint(atNight)
                ColorSlots(atNight, onChange = { slot, argb ->
                    viewModel.update {
                        when (slot) {
                            ColorSlot.FACE -> it.copy(nightFaceColor = argb)
                            ColorSlot.MARKS -> it.copy(nightMarkColor = argb)
                            ColorSlot.HANDS -> it.copy(nightHandColor = argb)
                            ColorSlot.SECONDS -> it.copy(nightSecondColor = argb)
                        }
                    }
                })
            } else {
                PalettePicker(
                    selected = current.matchingPalette,
                    onPick = { palette ->
                        viewModel.update {
                            // Keep the chosen background opacity across presets.
                            val keep = opacityPercent(it.faceColor)
                            it.withPalette(palette).let { c -> c.copy(faceColor = withOpacity(c.faceColor, keep)) }
                        }
                    },
                )
                ContrastHint(current)
                ColorSlots(current, onChange = { slot, argb ->
                    viewModel.update {
                        when (slot) {
                            ColorSlot.FACE -> it.copy(faceColor = withOpacity(argb, opacityPercent(it.faceColor)))
                            ColorSlot.MARKS -> it.copy(markColor = argb)
                            ColorSlot.HANDS -> it.copy(handColor = argb)
                            ColorSlot.SECONDS -> it.copy(secondColor = argb)
                        }
                    }
                })
            }
            if (current.fadeToNight) FadeHint(current)

            // Stacked digits have no room for seconds; LCD and LED change once a minute.
            if (current.canShowSeconds) {
                SectionHeader(if (current.face.isDigital) "Seconds" else "Second hand")
                Box(Modifier.padding(horizontal = 16.dp)) {
                    SwitchRow(
                        label = if (current.face.isDigital) "Show seconds" else "Show second hand",
                        supportingText = "Ticks once a second",
                        checked = current.showSeconds,
                        onCheckedChange = { on -> viewModel.update { it.copy(showSeconds = on) } },
                    )
                }
            }

            Spacer(Modifier.height(24.dp))
            Button(
                onClick = onSave,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp)
                    .height(48.dp),
            ) {
                Text(
                    when {
                        placing -> "Place on home screen"
                        isNew -> "Add clock"
                        else -> "Save changes"
                    },
                )
            }
            if (placing) {
                val shape = current.face.shape
                Hint(
                    "Placed ${shape.cellsWide} × ${shape.cellsHigh}, a size that suits this face. " +
                        "Drag its corners to resize it.",
                    modifier = Modifier
                        .padding(top = 4.dp)
                        .semantics { liveRegion = LiveRegionMode.Polite },
                )
            }
            Spacer(Modifier.height(24.dp))
        }

        // The preview stays in view while the settings scroll, so every choice shows at once:
        // above them on a phone held upright, beside them when the screen is wider than tall.
        BoxWithConstraints(
            Modifier
                .fillMaxSize()
                .padding(innerPadding),
        ) {
            // Read here: the layout scopes below hide this one's maxWidth and maxHeight.
            val wide = maxWidth > maxHeight
            val besideWidth = minOf(maxHeight * 0.7f, 240.dp)
            val aboveWidth = minOf(maxHeight * 0.24f, 170.dp)
            if (wide) {
                Row(Modifier.fillMaxSize()) {
                    Box(
                        modifier = Modifier
                            .fillMaxHeight()
                            .padding(horizontal = 24.dp),
                        contentAlignment = Alignment.Center,
                    ) {
                        ClockPreview(
                            config = current,
                            daylight = previewDaylight,
                            modifier = Modifier.width(besideWidth),
                            redrawAllowed = redrawAllowed,
                        )
                    }
                    VerticalDivider()
                    Column(
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxHeight()
                            .verticalScroll(scroll),
                        content = settings,
                    )
                }
            } else {
                Column(Modifier.fillMaxSize()) {
                    ClockPreview(
                        config = current,
                        daylight = previewDaylight,
                        modifier = Modifier
                            .align(Alignment.CenterHorizontally)
                            .padding(vertical = 12.dp)
                            .width(aboveWidth),
                        redrawAllowed = redrawAllowed,
                    )
                    // A line under the preview once the settings scroll beneath it.
                    HorizontalDivider(
                        color = if (scroll.value > 0) MaterialTheme.colorScheme.outlineVariant else Color.Transparent,
                    )
                    Column(
                        modifier = Modifier
                            .weight(1f)
                            .verticalScroll(scroll),
                        content = settings,
                    )
                }
            }
        }
    }
}

/**
 * A scrolling row of single-choice chips. With [typeface], each chip is written in its own
 * font, so the choice shows what it looks like.
 */
@Composable
private fun <T> ChipRow(
    options: List<T>,
    selected: T,
    label: (T) -> String,
    onPick: (T) -> Unit,
    typeface: ((T) -> Typeface)? = null,
) {
    val scroll = rememberScrollState()
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .fadingEdges(back = scroll.canScrollBackward, forward = scroll.canScrollForward)
            .horizontalScroll(scroll)
            .padding(horizontal = 16.dp, vertical = 4.dp),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        options.forEach { option ->
            val isSelected = option == selected
            val font = typeface?.let { f -> remember(option) { FontFamily(f(option)) } }
            FilterChip(
                selected = isSelected,
                onClick = { onPick(option) },
                label = { Text(label(option), fontFamily = font) },
                leadingIcon = if (isSelected) {
                    { Icon(Icons.Filled.Check, contentDescription = null, modifier = Modifier.size(18.dp)) }
                } else null,
            )
        }
    }
}

/** A line of explanation under a setting. */
@Composable
private fun Hint(text: String, modifier: Modifier = Modifier) {
    Text(
        text,
        style = MaterialTheme.typography.bodySmall,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        modifier = modifier.padding(horizontal = 16.dp, vertical = 2.dp),
    )
}

@Composable
private fun SectionHeader(title: String) {
    Text(
        text = title,
        style = MaterialTheme.typography.titleSmall,
        color = MaterialTheme.colorScheme.primary,
        modifier = Modifier.padding(start = 16.dp, end = 16.dp, top = 20.dp, bottom = 8.dp),
    )
}

@Composable
private fun ZoneRow(zoneId: String, onClick: () -> Unit) {
    val now = remember { Instant.now() }
    val zone = remember(zoneId) { ZoneId.of(zoneId) }
    val offset = formatUtcOffset(zone.rules.getOffset(now).totalSeconds)
    val relative = relativeOffsetLabel(zone, deviceZone(), now)
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .semantics { role = Role.Button }
            .clickable(onClick = onClick)
            .padding(horizontal = 16.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(Modifier.weight(1f)) {
            Text(cityName(zoneId), style = MaterialTheme.typography.bodyLarge)
            Text(
                listOf(regionName(zoneId), offset, relative).filter { it.isNotEmpty() }.joinToString(" · "),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
        Icon(Icons.Filled.ChevronRight, contentDescription = "Change timezone")
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun ZonePicker(
    zones: List<ZoneChoice>,
    selectedId: String,
    onPick: (String) -> Unit,
    onBack: () -> Unit,
) {
    var query by rememberSaveable { mutableStateOf("") }
    val results = remember(zones, query) { searchZones(zones, query) }
    val now = remember { Instant.now() }
    val here = remember { deviceZone() }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Choose a timezone") },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back")
                    }
                },
            )
        },
    ) { innerPadding ->
        Column(Modifier.padding(innerPadding).fillMaxSize()) {
            OutlinedTextField(
                value = query,
                onValueChange = { query = it },
                singleLine = true,
                leadingIcon = { Icon(Icons.Filled.Search, contentDescription = null) },
                placeholder = { Text("City, region, or offset like +5:30") },
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 8.dp),
            )
            Text(
                text = if (results.isEmpty() && zones.isNotEmpty()) "No timezones match" else "${results.size} timezones",
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier
                    .padding(horizontal = 16.dp, vertical = 4.dp)
                    .semantics { liveRegion = LiveRegionMode.Polite },
            )
            LazyColumn(Modifier.fillMaxSize()) {
                items(results, key = { it.id }) { zone ->
                    val selected = zone.id == selectedId
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .semantics { role = Role.RadioButton; this.selected = selected }
                            .clickable { onPick(zone.id) }
                            .padding(horizontal = 16.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Column(Modifier.weight(1f)) {
                            Text(zone.city, style = MaterialTheme.typography.bodyLarge)
                            Text(
                                listOf(zone.region, zone.offsetLabel, relativeOffsetLabel(ZoneId.of(zone.id), here, now))
                                    .filter { it.isNotEmpty() && it != zone.city }
                                    .joinToString(" · "),
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                        if (selected) {
                            Icon(Icons.Filled.Check, contentDescription = "Selected")
                        }
                    }
                    HorizontalDivider()
                }
            }
        }
    }
}

@Composable
private fun FacePicker(config: ClockConfig, onPick: (ClockFace) -> Unit) {
    // Rows of three keep each preview big enough to tell the faces apart. Each shows the
    // clock in its own colours: picking a face changes the face, nothing else.
    ClockFace.entries.chunked(3).forEach { row -> Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 12.dp),
        horizontalArrangement = Arrangement.SpaceEvenly,
    ) {
        row.forEach { face ->
            val selected = config.face == face
            Column(
                modifier = Modifier
                    .weight(1f)
                    .padding(4.dp)
                    .border(
                        BorderStroke(
                            if (selected) 2.dp else 1.dp,
                            if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outlineVariant,
                        ),
                        RoundedCornerShape(12.dp),
                    )
                    .semantics { role = Role.RadioButton; this.selected = selected }
                    .clickable { onPick(face) }
                    .padding(8.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                ClockPreview(
                    config = config.copy(face = face),
                    showLabelRow = false,
                    modifier = Modifier.size(64.dp),
                )
                Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.padding(top = 6.dp)) {
                    if (selected) {
                        Icon(Icons.Filled.Check, contentDescription = null, modifier = Modifier.size(14.dp))
                    }
                    Text(face.label, style = MaterialTheme.typography.labelMedium)
                }
            }
        }
        // Keep a short last row's cards the same width as the others.
        repeat(3 - row.size) { Spacer(Modifier.weight(1f).padding(4.dp)) }
    } }
}

/**
 * A scrolling row of small live clocks, one per option, each showing this clock with that
 * option ([look]), so the choice is made by eye. [selected] is null when none matches.
 */
@Composable
private fun <T> LookPicker(
    options: List<T>,
    selected: T?,
    label: (T) -> String,
    look: (T) -> ClockConfig,
    onPick: (T) -> Unit,
) {
    // Three and a half cards across, so the half card at the edge says there are more.
    BoxWithConstraints(Modifier.fillMaxWidth()) {
    val card = ((maxWidth - LOOK_EDGE * 2) / 3.5f).coerceIn(84.dp, 120.dp)
    val preview = (card - 16.dp).coerceAtMost(80.dp)
    val state = rememberLazyListState()
    LazyRow(
        state = state,
        modifier = Modifier.fadingEdges(back = state.canScrollBackward, forward = state.canScrollForward),
        contentPadding = androidx.compose.foundation.layout.PaddingValues(horizontal = LOOK_EDGE),
        horizontalArrangement = Arrangement.spacedBy(4.dp),
    ) {
        items(options) { option ->
            val isSelected = option == selected
            Column(
                modifier = Modifier
                    .width(card)
                    .border(
                        BorderStroke(
                            if (isSelected) 2.dp else 1.dp,
                            if (isSelected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outlineVariant,
                        ),
                        RoundedCornerShape(12.dp),
                    )
                    .semantics { role = Role.RadioButton; this.selected = isSelected }
                    .clickable { onPick(option) }
                    .padding(8.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                ClockPreview(
                    config = look(option),
                    showLabelRow = false,
                    modifier = Modifier.size(preview),
                )
                Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.padding(top = 6.dp)) {
                    if (isSelected) {
                        Icon(Icons.Filled.Check, contentDescription = null, modifier = Modifier.size(14.dp))
                    }
                    Text(
                        label(option),
                        style = MaterialTheme.typography.labelMedium,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }
        }
    }
    }
}

/** Space before the first card and after the last. */
private val LOOK_EDGE = 12.dp

/**
 * Fades a sideways-scrolling row out at an edge while there is more beyond it, so it is
 * plain the row scrolls. [back] and [forward] follow the reading direction.
 */
private fun Modifier.fadingEdges(back: Boolean, forward: Boolean, width: Dp = 32.dp): Modifier = this
    .graphicsLayer { compositingStrategy = CompositingStrategy.Offscreen }
    .drawWithContent {
        drawContent()
        val w = width.toPx().coerceAtMost(size.width / 2)
        val rtl = layoutDirection == LayoutDirection.Rtl
        val fadeLeft = if (rtl) forward else back
        val fadeRight = if (rtl) back else forward
        // DstIn keeps the row where the mask is opaque: clear at the very edge.
        if (fadeLeft) {
            drawRect(
                Brush.horizontalGradient(listOf(Color.Transparent, Color.Black), startX = 0f, endX = w),
                size = Size(w, size.height),
                blendMode = BlendMode.DstIn,
            )
        }
        if (fadeRight) {
            drawRect(
                Brush.horizontalGradient(listOf(Color.Black, Color.Transparent), startX = size.width - w, endX = size.width),
                topLeft = Offset(size.width - w, 0f),
                size = Size(w, size.height),
                blendMode = BlendMode.DstIn,
            )
        }
    }

@Composable
private fun PalettePicker(selected: ClockPalette?, onPick: (ClockPalette) -> Unit) {
    LazyRow(
        contentPadding = androidx.compose.foundation.layout.PaddingValues(horizontal = 12.dp),
        horizontalArrangement = Arrangement.spacedBy(4.dp),
    ) {
        items(ClockPalette.entries) { palette ->
            val isSelected = palette == selected
            Column(
                modifier = Modifier
                    .width(64.dp)
                    .semantics { role = Role.RadioButton; this.selected = isSelected }
                    .clickable { onPick(palette) }
                    .padding(vertical = 4.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                Box(
                    modifier = Modifier
                        .size(44.dp)
                        .border(
                            BorderStroke(
                                if (isSelected) 3.dp else 1.dp,
                                if (isSelected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outlineVariant,
                            ),
                            CircleShape,
                        )
                        .padding(3.dp)
                        .background(Color(palette.face), CircleShape),
                    contentAlignment = Alignment.Center,
                ) {
                    if (isSelected) {
                        Icon(
                            Icons.Filled.Check,
                            contentDescription = null,
                            tint = Color(palette.hands),
                            modifier = Modifier.size(20.dp),
                        )
                    } else {
                        Box(Modifier.size(10.dp).background(Color(palette.seconds), CircleShape))
                    }
                }
                Text(
                    palette.label,
                    style = MaterialTheme.typography.labelSmall,
                    modifier = Modifier.padding(top = 4.dp),
                )
            }
        }
    }
}

@Composable
private fun OpacitySlider(percent: Int, onChange: (Int) -> Unit) {
    Column(Modifier.padding(horizontal = 16.dp, vertical = 8.dp)) {
        Text("Opacity: $percent%", style = MaterialTheme.typography.bodyMedium)
        Slider(
            value = percent.toFloat(),
            onValueChange = { onChange(it.toInt()) },
            valueRange = 0f..100f,
            steps = 19,
            modifier = Modifier.semantics { stateDescription = "$percent percent" },
        )
    }
}

/**
 * Asked as soon as LCD or LED is picked without leave to redraw: what it costs, and the way
 * to Android's Alarms & reminders page.
 */
/**
 * Leaving with unsaved changes: save them (or place the clock), drop them, or stay.
 * Back and a tap outside keep editing, so nothing is lost by a stray gesture.
 */
@Composable
private fun LeaveDialog(placing: Boolean, onSave: () -> Unit, onDiscard: () -> Unit, onKeepEditing: () -> Unit) {
    AlertDialog(
        onDismissRequest = onKeepEditing,
        title = { Text(if (placing) "Place this clock?" else "Save your changes?") },
        text = {
            Text(
                if (placing) "Leaving now drops the clock you have set up."
                else "You've changed this clock. Leaving now without saving drops the changes.",
            )
        },
        confirmButton = { TextButton(onClick = onSave) { Text(if (placing) "Place" else "Save") } },
        dismissButton = {
            Row {
                TextButton(onClick = onKeepEditing) { Text("Keep editing") }
                TextButton(onClick = onDiscard) { Text("Discard") }
            }
        },
    )
}

@Composable
private fun RedrawDialog(onAllow: () -> Unit, onDismiss: () -> Unit) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Redraw every minute?") },
        text = {
            Text(
                "Your home screen can't draw LCD and LED digits by itself, so the app redraws " +
                    "them at the start of each minute while the screen is on. That uses a little " +
                    "more battery than the other faces, and needs Alarms & reminders turned on " +
                    "for this app.\n\nWithout it, this clock shows the time in your phone's font.",
            )
        },
        confirmButton = { TextButton(onClick = onAllow) { Text("Open settings") } },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Not now") } },
    )
}

/** Under the faces while LCD or LED is picked: the battery cost, or what is still missing. */
@Composable
private fun RedrawNotice(allowed: Boolean, onAllow: () -> Unit) {
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 8.dp)
            .semantics { liveRegion = LiveRegionMode.Polite },
    ) {
        Row(Modifier.padding(12.dp), verticalAlignment = Alignment.CenterVertically) {
            Icon(Icons.Filled.Info, contentDescription = null, modifier = Modifier.size(20.dp))
            Spacer(Modifier.width(8.dp))
            Column(Modifier.weight(1f)) {
                Text(
                    if (allowed) {
                        "The app redraws this face at the start of each minute while the screen " +
                            "is on, which uses a little more battery than the other faces. No seconds."
                    } else {
                        "Needs Alarms & reminders to show these digits. Until it's on, your home " +
                            "screen shows the time in your phone's font, as in the preview."
                    },
                    style = MaterialTheme.typography.bodySmall,
                )
                if (!allowed) {
                    TextButton(onClick = onAllow) { Text("Turn on") }
                }
            }
        }
    }
}

@Composable
private fun ContrastHint(config: ClockConfig) {
    if (!config.handsHardToSee) return
    val ratio = contrastRatio(config.handColor, config.faceColor)
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 8.dp)
            .semantics { liveRegion = LiveRegionMode.Polite },
    ) {
        Row(Modifier.padding(12.dp), verticalAlignment = Alignment.CenterVertically) {
            Icon(Icons.Filled.Info, contentDescription = null, modifier = Modifier.size(20.dp))
            Spacer(Modifier.width(8.dp))
            Text(
                if (config.face.isDigital) {
                    "The time may be hard to see on this background (contrast %.1f to 1). ".format(ratio) +
                        "A lighter or darker time colour will read better at a glance."
                } else {
                    "The hands may be hard to see on this background (contrast %.1f to 1). ".format(ratio) +
                        "A lighter or darker hand colour will read better at a glance."
                },
                style = MaterialTheme.typography.bodySmall,
            )
        }
    }
}

/**
 * What the fade will and will not show: with no background only the time and markings
 * change, and two backgrounds alike in lightness differ by hue alone.
 */
@Composable
private fun FadeHint(config: ClockConfig) {
    val marks = if (config.face.isDigital) "the time and date" else "the hands and markings"
    when {
        config.shape == DialShape.NONE ->
            Hint("With no background, only $marks change, in one step.")
        config.dayAndNightAlike && config.indicator != DayNightIndicator.SUN_MOON ->
            Hint(
                "The day and night backgrounds are close in lightness, so the change is hard to see " +
                    "for some people. Make one lighter or darker, or add Sun and moon under Day and night.",
            )
    }
}

@Composable
private fun ColorSlots(config: ClockConfig, onChange: (ColorSlot, Int) -> Unit) {
    var editing by remember { mutableStateOf<ColorSlot?>(null) }

    val slots = ColorSlot.entries.filter { slot ->
        when (slot) {
            ColorSlot.FACE -> config.shape != DialShape.NONE
            ColorSlot.SECONDS -> config.showSeconds && !config.face.isDigital
            else -> true
        }
    }
    slots.forEach { slot ->
        val argb = slot.valueIn(config)
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .semantics { role = Role.Button }
                .clickable { editing = slot }
                .padding(horizontal = 16.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(slot.labelFor(config.face), style = MaterialTheme.typography.bodyMedium, modifier = Modifier.weight(1f))
            Text(
                "#%06X".format(argb and 0xFFFFFF),
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(end = 12.dp),
            )
            Box(
                Modifier
                    .size(32.dp)
                    .border(1.dp, MaterialTheme.colorScheme.outline, CircleShape)
                    .padding(2.dp)
                    .background(Color(argb or 0xFF000000.toInt()), CircleShape)
                    .semantics { contentDescription = "${slot.labelFor(config.face)} colour" },
            )
        }
    }

    editing?.let { slot ->
        ColorPickerDialog(
            label = slot.labelFor(config.face),
            currentArgb = slot.valueIn(config) or 0xFF000000.toInt(),
            onDismiss = { editing = null },
            onConfirm = { argb ->
                onChange(slot, argb or 0xFF000000.toInt())
                editing = null
            },
        )
    }
}

/**
 * A colour a part of the clock can have of its own, or take from the clock: [clock] is what
 * it shows then, null for nothing (a clear fill).
 */
private class OwnColour(
    val label: String,
    /** The name on its own, for the picker and screen readers: "Mini clock text". */
    val fullName: String,
    val own: Int?,
    val clock: Int?,
    val set: (ClockConfig, Int?) -> ClockConfig,
)

/** One row per [slots], each its own colour or "Same as clock", with a way back to it. */
@Composable
private fun OwnColourRows(config: ClockConfig, slots: List<OwnColour>, onChange: ((ClockConfig) -> ClockConfig) -> Unit) {
    var editing by remember { mutableStateOf<OwnColour?>(null) }

    slots.forEach { slot ->
        val shown = slot.own ?: slot.clock
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .semantics { role = Role.Button }
                .clickable { editing = slot }
                .padding(start = 16.dp, end = 8.dp, top = 2.dp, bottom = 2.dp)
                .height(48.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Column(Modifier.weight(1f)) {
                Text(slot.label, style = MaterialTheme.typography.bodyMedium)
                Text(
                    if (slot.own == null) "Same as clock" else "#%06X".format(slot.own and 0xFFFFFF),
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            if (slot.own != null) {
                TextButton(onClick = { onChange { slot.set(it, null) } }) { Text("Reset") }
            }
            Box(
                Modifier
                    .padding(start = 8.dp, end = 8.dp)
                    .size(32.dp)
                    .border(1.dp, MaterialTheme.colorScheme.outline, CircleShape)
                    .padding(2.dp)
                    .background(if (shown != null) Color(shown or 0xFF000000.toInt()) else Color.Transparent, CircleShape)
                    .semantics {
                        contentDescription = "${slot.fullName} colour" + if (slot.own == null) ", same as clock" else ""
                    },
            )
        }
    }

    editing?.let { slot ->
        ColorPickerDialog(
            label = slot.fullName,
            currentArgb = (slot.own ?: slot.clock ?: config.faceColor) or 0xFF000000.toInt(),
            onDismiss = { editing = null },
            onConfirm = { argb ->
                onChange { slot.set(it, argb or 0xFF000000.toInt()) }
                editing = null
            },
        )
    }
}

/** The mini clock's background, text and rim: by default no fill, and the markings' colour. */
@Composable
private fun MiniClockColours(config: ClockConfig, onChange: ((ClockConfig) -> ClockConfig) -> Unit) =
    OwnColourRows(
        config,
        listOf(
            OwnColour("Background", "Mini clock background", config.miniFillColor, null) { c, v -> c.copy(miniFillColor = v) },
            OwnColour("Text", "Mini clock text", config.miniTextColor, config.markColor) { c, v -> c.copy(miniTextColor = v) },
            OwnColour("Rim", "Mini clock rim", config.miniRimColor, config.markColor) { c, v -> c.copy(miniRimColor = v) },
        ),
        onChange,
    )

private fun ColorSlot.valueIn(config: ClockConfig): Int = when (this) {
    ColorSlot.FACE -> config.faceColor
    ColorSlot.MARKS -> config.markColor
    ColorSlot.HANDS -> config.handColor
    ColorSlot.SECONDS -> config.secondColor
}
