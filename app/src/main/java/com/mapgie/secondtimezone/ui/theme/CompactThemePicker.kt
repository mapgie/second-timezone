package com.mapgie.secondtimezone.ui.theme

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.ChevronRight
import androidx.compose.material.icons.outlined.DarkMode
import androidx.compose.material.icons.outlined.SettingsBrightness
import androidx.compose.material.icons.outlined.WbSunny
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.clipPath
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import com.mapgie.secondtimezone.ui.screens.settings.SwitchRow

// ── Theme mode ────────────────────────────────────────────────────────────────

private enum class ThemeMode(val label: String) {
    LIGHT("Light"), DARK("Dark"), SYSTEM("Auto")
}

// ── Standard palette catalogue ────────────────────────────────────────────────
//
// Maps named palettes to their light, dark, and system AppTheme variants.
// previewArgb is the primary colour; accentArgb is the tertiary/accent colour,
// used to draw the lower-right half of the 2-tone palette circle.

private enum class StandardPalette(
    val displayName: String,
    val lightTheme: AppTheme,
    val darkTheme: AppTheme,
    val systemTheme: AppTheme,
    val previewArgb: Long,
    val accentArgb: Long,
) {
    // Classic
    CORAL        ("Coral",               AppTheme.CORAL,        AppTheme.CORAL_DARK,        AppTheme.CORAL_SYSTEM,        0xFFC15542L, 0xFFB5307AL),
    TEAL         ("Teal",                AppTheme.TURQUOISE,    AppTheme.TURQUOISE_DARK,    AppTheme.SYSTEM,              0xFF00696FL, 0xFF4E6078L),
    SAGE         ("Sage",                AppTheme.GREEN,        AppTheme.GREEN_DARK,        AppTheme.GREEN_SYSTEM,        0xFF386A20L, 0xFF6B5BAEL),
    // Fun
    SUMMER_CANDY ("Summer Candy",        AppTheme.SUMMER_CANDY, AppTheme.SUMMER_CANDY_DARK, AppTheme.SUMMER_CANDY_SYSTEM, 0xFFC2185BL, 0xFF9B27AFL),
    BEACH_VIBES  ("Beach Vibes",         AppTheme.BEACH_VIBES,  AppTheme.BEACH_VIBES_DARK,  AppTheme.BEACH_VIBES_SYSTEM,  0xFF0D47A1L, 0xFFD4700AL),
    PEACH_MELBA  ("Peach Melba",         AppTheme.PEACH_MELBA,  AppTheme.PEACH_MELBA_DARK,  AppTheme.PEACH_MELBA_SYSTEM,  0xFFBF360CL, 0xFF9C5BA0L),
    DISCO        ("Disco Party",         AppTheme.DISCO,        AppTheme.DISCO_DARK,        AppTheme.DISCO_SYSTEM,        0xFF7B0EA0L, 0xFF76B900L),
    METAL_CHICK  ("Metal Chic",          AppTheme.METAL_CHICK,  AppTheme.METAL_CHICK_DARK,  AppTheme.METAL_CHICK_SYSTEM,  0xFF4A4A5AL, 0xFF6B2D3EL),
    WHIMSY       ("Whimsy",              AppTheme.WHIMSY,       AppTheme.WHIMSY_DARK,       AppTheme.WHIMSY_SYSTEM,       0xFF5050A0L, 0xFF2D7A6EL),
    COLOUR_HAPPY ("Colour Me Happy",     AppTheme.COLOUR_HAPPY, AppTheme.COLOUR_HAPPY_DARK, AppTheme.COLOUR_HAPPY_SYSTEM, 0xFFD63A26L, 0xFF00A8E8L),
    DRAGON_FIRE  ("Dragon Fire",         AppTheme.DRAGON_FIRE,  AppTheme.DRAGON_FIRE_DARK,  AppTheme.DRAGON_FIRE_SYSTEM,  0xFFB71C1CL, 0xFFE07800L),
    MIDNIGHT_NEON("Midnight Neon",       AppTheme.MIDNIGHT_NEON,AppTheme.MIDNIGHT_NEON_DARK,AppTheme.MIDNIGHT_NEON_SYSTEM,0xFF6200EAL, 0xFF76B900L),
    // Accessibility
    MAX_CONTRAST ("Max Contrast",        AppTheme.HIGH_CONTRAST_LIGHT, AppTheme.HIGH_CONTRAST_DARK, AppTheme.HIGH_CONTRAST_LIGHT, 0xFF1A1A1AL, 0xFF000000L),
    BLUE_ORANGE  ("Blue & Orange",       AppTheme.BLUE_ORANGE,  AppTheme.BLUE_ORANGE,       AppTheme.BLUE_ORANGE,         0xFF005FADL, 0xFF8B5000L),
}

// ── ThemeMode extension — derived from AppTheme ───────────────────────────────

private val AppTheme.themeMode: ThemeMode? get() = when (this) {
    AppTheme.SYSTEM,
    AppTheme.CORAL_SYSTEM,
    AppTheme.GREEN_SYSTEM,
    AppTheme.SUMMER_CANDY_SYSTEM,
    AppTheme.BEACH_VIBES_SYSTEM,
    AppTheme.PEACH_MELBA_SYSTEM,
    AppTheme.DISCO_SYSTEM,
    AppTheme.METAL_CHICK_SYSTEM,
    AppTheme.WHIMSY_SYSTEM,
    AppTheme.COLOUR_HAPPY_SYSTEM,
    AppTheme.DRAGON_FIRE_SYSTEM,
    AppTheme.MIDNIGHT_NEON_SYSTEM,
    AppTheme.HIGH_CONTRAST_LIGHT -> ThemeMode.SYSTEM
    AppTheme.CORAL_DARK,
    AppTheme.TURQUOISE_DARK,
    AppTheme.GREEN_DARK,
    AppTheme.SUMMER_CANDY_DARK,
    AppTheme.BEACH_VIBES_DARK,
    AppTheme.PEACH_MELBA_DARK,
    AppTheme.DISCO_DARK,
    AppTheme.METAL_CHICK_DARK,
    AppTheme.WHIMSY_DARK,
    AppTheme.COLOUR_HAPPY_DARK,
    AppTheme.DRAGON_FIRE_DARK,
    AppTheme.MIDNIGHT_NEON_DARK,
    AppTheme.HIGH_CONTRAST_DARK  -> ThemeMode.DARK
    else                         -> ThemeMode.LIGHT
}

private val AppTheme.standardPalette: StandardPalette? get() = when (this) {
    AppTheme.CORAL, AppTheme.CORAL_DARK, AppTheme.CORAL_SYSTEM                             -> StandardPalette.CORAL
    AppTheme.TURQUOISE, AppTheme.TURQUOISE_DARK, AppTheme.SYSTEM                           -> StandardPalette.TEAL
    AppTheme.GREEN, AppTheme.GREEN_DARK, AppTheme.GREEN_SYSTEM                             -> StandardPalette.SAGE
    AppTheme.SUMMER_CANDY, AppTheme.SUMMER_CANDY_DARK, AppTheme.SUMMER_CANDY_SYSTEM        -> StandardPalette.SUMMER_CANDY
    AppTheme.BEACH_VIBES, AppTheme.BEACH_VIBES_DARK, AppTheme.BEACH_VIBES_SYSTEM           -> StandardPalette.BEACH_VIBES
    AppTheme.PEACH_MELBA, AppTheme.PEACH_MELBA_DARK, AppTheme.PEACH_MELBA_SYSTEM           -> StandardPalette.PEACH_MELBA
    AppTheme.DISCO, AppTheme.DISCO_DARK, AppTheme.DISCO_SYSTEM                             -> StandardPalette.DISCO
    AppTheme.METAL_CHICK, AppTheme.METAL_CHICK_DARK, AppTheme.METAL_CHICK_SYSTEM           -> StandardPalette.METAL_CHICK
    AppTheme.WHIMSY, AppTheme.WHIMSY_DARK, AppTheme.WHIMSY_SYSTEM                         -> StandardPalette.WHIMSY
    AppTheme.COLOUR_HAPPY, AppTheme.COLOUR_HAPPY_DARK, AppTheme.COLOUR_HAPPY_SYSTEM        -> StandardPalette.COLOUR_HAPPY
    AppTheme.DRAGON_FIRE, AppTheme.DRAGON_FIRE_DARK, AppTheme.DRAGON_FIRE_SYSTEM           -> StandardPalette.DRAGON_FIRE
    AppTheme.MIDNIGHT_NEON, AppTheme.MIDNIGHT_NEON_DARK, AppTheme.MIDNIGHT_NEON_SYSTEM     -> StandardPalette.MIDNIGHT_NEON
    AppTheme.HIGH_CONTRAST_LIGHT, AppTheme.HIGH_CONTRAST_DARK                             -> StandardPalette.MAX_CONTRAST
    AppTheme.BLUE_ORANGE                                                                   -> StandardPalette.BLUE_ORANGE
    AppTheme.CUSTOM                                                                        -> null
}

// ── CompactThemePicker ────────────────────────────────────────────────────────

/**
 * A self-contained theme picker for use in Settings > Appearance.
 *
 * Shows a Light / Dark / Auto mode row, a WCAG accessibility toggle, and a
 * 4-column palette grid. Changing the mode re-selects the same palette in the
 * new mode; while the custom theme is active the mode row drives the custom
 * theme's own light/dark/system preference instead. Changing the palette keeps
 * the current mode.
 *
 * The custom section shows one row per colour role (primary, secondary,
 * tertiary) plus light/dark background overrides. Each row opens the shared
 * [ColorPickerDialog]; the exact picked colour is what the applied theme uses.
 *
 * @param currentTheme     The currently active [AppTheme].
 * @param wcagMode         Whether WCAG high-contrast adjustment is enabled.
 * @param onThemeSelected  Called when the user taps a palette or switches mode.
 * @param onWcagToggled    Called when the user toggles the WCAG switch.
 */
@Composable
fun CompactThemePicker(
    currentTheme: AppTheme,
    wcagMode: Boolean,
    onThemeSelected: (AppTheme) -> Unit,
    onWcagToggled: (Boolean) -> Unit,
    customPrimaryHue: Float = 0f,
    customSecondaryHue: Float = 120f,
    customTertiaryHue: Float = 240f,
    customPrimaryArgb: Int = 0,
    customSecondaryArgb: Int = 0,
    customTertiaryArgb: Int = 0,
    customLightBackgroundArgb: Int = 0,
    customDarkBackgroundArgb: Int = 0,
    customThemeMode: String = "SYSTEM",
    onCustomHuesChange: (Float, Float, Float) -> Unit = { _, _, _ -> },
    onCustomArgbsChange: (Int, Int, Int) -> Unit = { _, _, _ -> },
    onCustomBackgroundArgbsChange: (Int, Int) -> Unit = { _, _ -> },
    onCustomThemeModeChange: (String) -> Unit = {},
) {
    val isCustom       = currentTheme == AppTheme.CUSTOM
    val currentMode    = currentTheme.themeMode ?: ThemeMode.LIGHT
    val currentPalette = currentTheme.standardPalette
    val systemDark     = isSystemInDarkTheme()
    val customIsDark   = when (customThemeMode) {
        "DARK"  -> true
        "LIGHT" -> false
        else    -> systemDark
    }

    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {

        // ── Mode selector ─────────────────────────────────────────────────────
        Text(
            "Mode",
            style = MaterialTheme.typography.titleSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(IntrinsicSize.Min)
                .clip(RoundedCornerShape(8.dp))
                .border(1.dp, MaterialTheme.colorScheme.outline, RoundedCornerShape(8.dp))
        ) {
            val modes = listOf(ThemeMode.LIGHT, ThemeMode.DARK, ThemeMode.SYSTEM)
            modes.forEachIndexed { index, mode ->
                val selected = if (isCustom) customThemeMode == mode.name else mode == currentMode
                val modeIcon = when (mode) {
                    ThemeMode.LIGHT  -> Icons.Outlined.WbSunny
                    ThemeMode.DARK   -> Icons.Outlined.DarkMode
                    ThemeMode.SYSTEM -> Icons.Outlined.SettingsBrightness
                }
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxHeight()
                        .background(
                            if (selected) MaterialTheme.colorScheme.primary
                            else Color.Transparent
                        )
                        .semantics { role = Role.RadioButton }
                        .clickable {
                            if (isCustom) {
                                // Keep the custom theme selected; the mode row
                                // drives its own light/dark/system preference.
                                onCustomThemeModeChange(mode.name)
                            } else {
                                val palette = currentPalette ?: StandardPalette.TEAL
                                onThemeSelected(
                                    when (mode) {
                                        ThemeMode.DARK   -> palette.darkTheme
                                        ThemeMode.SYSTEM -> palette.systemTheme
                                        ThemeMode.LIGHT  -> palette.lightTheme
                                    }
                                )
                            }
                        }
                        .padding(vertical = 10.dp),
                    contentAlignment = Alignment.Center,
                ) {
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(3.dp),
                    ) {
                        Icon(
                            imageVector        = modeIcon,
                            contentDescription = mode.label,
                            tint               = if (selected) MaterialTheme.colorScheme.onPrimary
                                                 else MaterialTheme.colorScheme.onSurface,
                            modifier           = Modifier.size(18.dp),
                        )
                        Text(
                            text  = mode.label,
                            style = MaterialTheme.typography.labelSmall,
                            color = if (selected) MaterialTheme.colorScheme.onPrimary
                                    else MaterialTheme.colorScheme.onSurface,
                        )
                    }
                }
                if (index < modes.size - 1) {
                    Box(
                        modifier = Modifier
                            .width(1.dp)
                            .fillMaxHeight()
                            .background(MaterialTheme.colorScheme.outline)
                    )
                }
            }
        }

        // ── WCAG toggle (standard palettes only — custom colours are exact) ───
        if (!isCustom) {
            SwitchRow(
                label           = "WCAG accessible colours",
                supportingText  = "Increases contrast for text and interactive elements",
                checked         = wcagMode,
                onCheckedChange = onWcagToggled,
            )
        }

        // ── Colour grid ───────────────────────────────────────────────────────
        Text(
            "Colour",
            style = MaterialTheme.typography.titleSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )

        // 4-column grid of palette circles. Fill incomplete rows with spacers.
        val allPalettes = StandardPalette.entries
        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
            allPalettes.chunked(4).forEach { row ->
                Row(Modifier.fillMaxWidth()) {
                    row.forEach { palette ->
                        PaletteOption(
                            palette  = palette,
                            selected = !isCustom && palette == currentPalette,
                            onClick  = {
                                val mode = if (isCustom) ThemeMode.LIGHT else currentMode
                                onThemeSelected(
                                    when (mode) {
                                        ThemeMode.DARK   -> palette.darkTheme
                                        ThemeMode.SYSTEM -> palette.systemTheme
                                        ThemeMode.LIGHT  -> palette.lightTheme
                                    }
                                )
                            },
                            modifier = Modifier.weight(1f),
                        )
                    }
                    repeat(4 - row.size) { Spacer(Modifier.weight(1f)) }
                }
            }
        }

        // ── Custom palette card + per-role colour pickers ─────────────────────
        // Swatches show exactly what the applied theme will use for the
        // currently selected custom mode.
        val customPrimaryPreview   = resolveCustomRoleColor(customPrimaryArgb,   customPrimaryHue,   isPrimary = true,  isDark = customIsDark)
        val customSecondaryPreview = resolveCustomRoleColor(customSecondaryArgb, customSecondaryHue, isPrimary = false, isDark = customIsDark)
        val customTertiaryPreview  = resolveCustomRoleColor(customTertiaryArgb,  customTertiaryHue,  isPrimary = false, isDark = customIsDark)

        CustomPaletteOption(
            selected       = isCustom,
            primaryColor   = customPrimaryPreview,
            secondaryColor = customSecondaryPreview,
            tertiaryColor  = customTertiaryPreview,
            onClick        = { onThemeSelected(AppTheme.CUSTOM) },
        )

        AnimatedVisibility(visible = isCustom) {
            Column(
                modifier            = Modifier.padding(top = 4.dp),
                verticalArrangement = Arrangement.spacedBy(4.dp),
            ) {
                CustomColorRow(
                    label        = "Primary",
                    color        = customPrimaryPreview,
                    onArgbChange = { argb ->
                        onCustomArgbsChange(argb, customSecondaryArgb, customTertiaryArgb)
                        onCustomHuesChange(argb.hueDegrees(), customSecondaryHue, customTertiaryHue)
                    },
                )
                CustomColorRow(
                    label        = "Secondary",
                    color        = customSecondaryPreview,
                    onArgbChange = { argb ->
                        onCustomArgbsChange(customPrimaryArgb, argb, customTertiaryArgb)
                        onCustomHuesChange(customPrimaryHue, argb.hueDegrees(), customTertiaryHue)
                    },
                )
                CustomColorRow(
                    label        = "Tertiary",
                    color        = customTertiaryPreview,
                    onArgbChange = { argb ->
                        onCustomArgbsChange(customPrimaryArgb, customSecondaryArgb, argb)
                        onCustomHuesChange(customPrimaryHue, customSecondaryHue, argb.hueDegrees())
                    },
                )
                CustomColorRow(
                    label         = "Background (light)",
                    color         = if (customLightBackgroundArgb != 0) Color(customLightBackgroundArgb) else null,
                    autoFallback  = Color.hsl(customPrimaryPreview.hueDegreesOf(), 0.08f, 0.98f),
                    onArgbChange  = { argb -> onCustomBackgroundArgbsChange(argb, customDarkBackgroundArgb) },
                    onReset       = { onCustomBackgroundArgbsChange(0, customDarkBackgroundArgb) },
                )
                CustomColorRow(
                    label         = "Background (dark)",
                    color         = if (customDarkBackgroundArgb != 0) Color(customDarkBackgroundArgb) else null,
                    autoFallback  = Color.hsl(customPrimaryPreview.hueDegreesOf(), 0.05f, 0.10f),
                    onArgbChange  = { argb -> onCustomBackgroundArgbsChange(customLightBackgroundArgb, argb) },
                    onReset       = { onCustomBackgroundArgbsChange(customLightBackgroundArgb, 0) },
                )
            }
        }
    }
}

// ── Colour helpers ────────────────────────────────────────────────────────────

private fun Int.hueDegrees(): Float {
    val hsv = FloatArray(3)
    android.graphics.Color.colorToHSV(this, hsv)
    return hsv[0]
}

private fun Color.hueDegreesOf(): Float = toArgb().hueDegrees()

// ── Palette circle ────────────────────────────────────────────────────────────

@Composable
private fun PaletteOption(
    palette:  StandardPalette,
    selected: Boolean,
    onClick:  () -> Unit,
    modifier: Modifier = Modifier,
) {
    Column(
        modifier            = modifier
            .semantics { role = Role.RadioButton }
            .clickable(onClick = onClick)
            .padding(vertical = 4.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(4.dp),
    ) {
        val primaryColor = Color(palette.previewArgb)
        val accentColor  = Color(palette.accentArgb)
        val selRingColor = MaterialTheme.colorScheme.primary
        val outlineColor = MaterialTheme.colorScheme.outline.copy(alpha = 0.4f)

        Box(
            modifier         = Modifier.size(44.dp),
            contentAlignment = Alignment.Center,
        ) {
            Canvas(modifier = Modifier.size(40.dp)) {
                val w = size.width
                val h = size.height
                val r = w / 2f

                // 2-tone circle: primary upper-left, accent lower-right
                clipPath(
                    Path().apply { addOval(Rect(0f, 0f, w, h)) }
                ) {
                    drawPath(
                        path  = Path().apply { moveTo(0f, 0f); lineTo(w, 0f); lineTo(0f, h); close() },
                        color = primaryColor,
                    )
                    drawPath(
                        path  = Path().apply { moveTo(w, 0f); lineTo(w, h); lineTo(0f, h); close() },
                        color = accentColor,
                    )
                }

                val strokePx = if (selected) 3.dp.toPx() else 1.dp.toPx()
                drawCircle(
                    color  = if (selected) selRingColor else outlineColor,
                    radius = r - strokePx / 2f,
                    style  = Stroke(width = strokePx),
                )
            }

            if (selected) {
                Icon(
                    imageVector        = Icons.Default.Check,
                    contentDescription = "Selected",
                    tint               = Color.White,
                    modifier           = Modifier.size(20.dp),
                )
            }
        }

        Text(
            text  = palette.displayName,
            style = MaterialTheme.typography.labelSmall,
            color = if (selected) MaterialTheme.colorScheme.primary
                    else MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
}

// ── Custom palette card ───────────────────────────────────────────────────────

@Composable
private fun CustomPaletteOption(
    selected: Boolean,
    primaryColor: Color,
    secondaryColor: Color,
    tertiaryColor: Color,
    onClick: () -> Unit,
) {
    val borderColor = if (selected) MaterialTheme.colorScheme.primary
                      else MaterialTheme.colorScheme.outline.copy(alpha = 0.4f)
    val borderWidth = if (selected) 2.dp else 1.dp

    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .semantics { role = Role.RadioButton }
            .clickable(onClick = onClick),
        shape  = RoundedCornerShape(8.dp),
        border = androidx.compose.foundation.BorderStroke(borderWidth, borderColor),
        color  = if (selected) MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.3f)
                 else Color.Transparent,
    ) {
        Row(
            modifier            = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
            verticalAlignment   = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                listOf(primaryColor, secondaryColor, tertiaryColor).forEach { color ->
                    Box(
                        modifier = Modifier
                            .size(20.dp)
                            .clip(CircleShape)
                            .background(color)
                    )
                }
            }
            Text(
                text  = "Custom",
                style = MaterialTheme.typography.bodyMedium,
                color = if (selected) MaterialTheme.colorScheme.primary
                        else MaterialTheme.colorScheme.onSurface,
                modifier = Modifier.weight(1f),
            )
            if (selected) {
                Icon(
                    imageVector        = Icons.Default.Check,
                    contentDescription = null,
                    tint               = MaterialTheme.colorScheme.primary,
                    modifier           = Modifier.size(18.dp),
                )
            }
        }
    }
}

// ── Custom colour row (opens the shared picker dialog) ───────────────────────

/**
 * One row per customisable colour. Shows the resolved swatch and hex, and opens
 * [ColorPickerDialog] on tap. For background rows [color] may be null, meaning
 * "Auto" (derived from the primary colour); [autoFallback] seeds the picker and
 * [onReset] restores Auto.
 */
@Composable
private fun CustomColorRow(
    label:        String,
    color:        Color?,
    onArgbChange: (Int) -> Unit,
    autoFallback: Color? = null,
    onReset:      (() -> Unit)? = null,
) {
    var showPicker by remember { mutableStateOf(false) }
    val displayColor = color ?: autoFallback ?: Color.Gray
    val isAuto       = color == null

    if (showPicker) {
        ColorPickerDialog(
            label       = label,
            currentArgb = displayColor.toArgb(),
            onDismiss   = { showPicker = false },
            onConfirm   = { newArgb ->
                onArgbChange(newArgb)
                showPicker = false
            },
        )
    }

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .semantics { role = Role.Button }
            .clickable { showPicker = true }
            .padding(vertical = 10.dp),
        verticalAlignment     = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Box(
            modifier = Modifier
                .size(32.dp)
                .clip(CircleShape)
                .background(displayColor)
                .border(1.dp, MaterialTheme.colorScheme.outline, CircleShape)
        )
        Text(
            text     = label,
            modifier = Modifier.weight(1f),
            style    = MaterialTheme.typography.bodyMedium,
        )
        if (isAuto) {
            Text(
                text  = "Auto",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        } else {
            Text(
                text  = "#%06X".format(displayColor.toArgb() and 0xFFFFFF),
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            if (onReset != null) {
                TextButton(onClick = onReset) { Text("Auto") }
            }
        }
        Icon(
            imageVector        = Icons.Default.ChevronRight,
            contentDescription = null,
            tint               = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
}
