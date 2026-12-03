package com.mapgie.secondtimezone.data.model

/**
 * TextClock patterns for the digital face. TextClock shows [time12] when the phone uses
 * 12-hour time and [time24] when it uses 24-hour time, so forcing a format means giving
 * both slots the same pattern. An empty AM/PM pattern shows nothing.
 */
data class DigitalPatterns(
    val time12: String,
    val time24: String,
    val ampm12: String,
    val ampm24: String,
)

fun digitalPatterns(
    format: HourFormat,
    showSeconds: Boolean,
    style: DigitalStyle = DigitalStyle.CLEAN,
): DigitalPatterns {
    // Stacked: hours over minutes, both two digits so the block stays square.
    val h12 = when {
        style.stacked -> "hh\nmm"
        showSeconds -> "h:mm:ss"
        else -> "h:mm"
    }
    val h24 = when {
        style.stacked -> "HH\nmm"
        showSeconds -> "HH:mm:ss"
        else -> "HH:mm"
    }
    return when (format) {
        HourFormat.SYSTEM -> DigitalPatterns(h12, h24, "a", "")
        HourFormat.H12 -> DigitalPatterns(h12, h12, "a", "a")
        HourFormat.H24 -> DigitalPatterns(h24, h24, "", "")
    }
}

/**
 * Sizes (dp) for the digital face in one widget size. The time sits on a landscape panel
 * that fits around it, like the display of a bedside or wall clock, rather than in a square:
 * the digits take most of the panel's height, and a wide widget gets a wide panel.
 */
data class DigitalLayout(
    /** The panel the label, time and date sit on, which is also the background's size. */
    val panelWidthDp: Float,
    val panelHeightDp: Float,
    /** The panel's corner radius: rounded, or half its height (a pill) for the circle shape. */
    val cornerDp: Float,
    val timeTextDp: Float,
    val ampmTextDp: Float,
    val dateTextDp: Float,
)

private const val AMPM_EM = 1.45f
private const val AMPM_GAP_DP = 3f
private const val AMPM_PER_TIME = 0.30f
/** The date line's text against the time's, a quiet line under the digits. */
private const val DATE_PER_TIME = 0.22f
private const val MAX_DATE_DP = 16f
/** Gap between the time and the date line, which is a little taller than its text (icon). */
private const val DATE_GAP_DP = 2f
private const val DATE_LINE_HEIGHT = 1.3f
/** Space between the content and the panel's edge, as a share of the time's text size. */
private const val PAD_X_PER_TIME = 0.32f
private const val PAD_Y_PER_TIME = 0.20f
private const val MIN_PAD_DP = 5f
/** On a pill, each rounded end takes this share of the panel's height on top of the padding. */
private const val PILL_END_PER_HEIGHT = 0.28f
private const val CORNER_PER_HEIGHT = 0.22f
private const val MAX_CORNER_DP = 28f
/** The digits stop growing here, so a very large widget isn't all numbers. */
private const val MAX_TIME_DP = 110f
private const val MIN_TEXT_DP = 6f

/** Width in ems of the widest time in a pattern ("88:88", "88:88:88", or "88" stacked). */
internal fun timeWidthEm(showSeconds: Boolean, style: DigitalStyle = DigitalStyle.CLEAN): Float = when {
    style.stacked -> 2 * style.digitEm
    showSeconds -> 6 * style.digitEm + 2 * style.colonEm
    else -> 4 * style.digitEm + style.colonEm
}

/** Line height of a stacked line, as a share of the text size (widget_digital_stacked.xml). */
internal const val STACKED_LINE_HEIGHT = 0.95f
/**
 * Height of one line of digits as a share of the text size, with includeFontPadding off:
 * the segment fonts' line box is 0.82 em (tools/generate_segment_fonts.py), Roboto's 1.17.
 */
private fun DigitalStyle.lineEm(): Float = when {
    stacked -> 2 * STACKED_LINE_HEIGHT
    segment -> 0.82f
    else -> 1.17f
}

/**
 * Text and panel sizes for the digital face in a widget [widthDp] by [heightDp]: the
 * largest time for which the panel, with the label on the face ([faceLabel]) and the date
 * line ([dateLine]) when shown, fits the widget. A [pill] panel has round ends, so it keeps
 * more room at the sides.
 */
fun digitalLayoutFor(
    widthDp: Float,
    heightDp: Float,
    showLabel: Boolean,
    fontScale: Float,
    showSeconds: Boolean,
    twelveHour: Boolean,
    style: DigitalStyle = DigitalStyle.CLEAN,
    dateLine: Boolean = true,
    faceLabel: Boolean = false,
    pill: Boolean = false,
): DigitalLayout {
    val labelRow = if (showLabel) labelRowHeightDp(fontScale) else 0f
    val maxWidth = (widthDp - 2 * WIDGET_PADDING_DP).coerceAtLeast(0f)
    val maxHeight = (heightDp - 2 * WIDGET_PADDING_DP - labelRow).coerceAtLeast(0f)
    val seconds = showSeconds && !style.stacked

    fun layoutAt(time: Float): DigitalLayout {
        val ampm = if (twelveHour) (time * AMPM_PER_TIME).coerceAtLeast(MIN_TEXT_DP) else 0f
        val date = (time * DATE_PER_TIME).coerceIn(MIN_TEXT_DP, MAX_DATE_DP)
        val contentWidth = time * timeWidthEm(seconds, style) +
            if (twelveHour) AMPM_GAP_DP + ampm * AMPM_EM else 0f
        var contentHeight = time * style.lineEm()
        if (dateLine) contentHeight += DATE_GAP_DP + date * DATE_LINE_HEIGHT
        if (faceLabel) contentHeight += digitalLabelTextDp(date) * DATE_LINE_HEIGHT + DIGITAL_LABEL_GAP_DP
        val height = contentHeight + 2 * maxOf(time * PAD_Y_PER_TIME, MIN_PAD_DP)
        val ends = if (pill) height * PILL_END_PER_HEIGHT else 0f
        val width = contentWidth + 2 * (maxOf(time * PAD_X_PER_TIME, MIN_PAD_DP) + ends)
        val corner = if (pill) height / 2 else minOf(height * CORNER_PER_HEIGHT, MAX_CORNER_DP)
        return DigitalLayout(
            panelWidthDp = width,
            panelHeightDp = height,
            cornerDp = corner,
            timeTextDp = time,
            ampmTextDp = if (twelveHour) ampm else (time * AMPM_PER_TIME).coerceAtLeast(MIN_TEXT_DP),
            dateTextDp = date,
        )
    }
    fun fits(l: DigitalLayout) = l.panelWidthDp <= maxWidth && l.panelHeightDp <= maxHeight

    // Every size grows with the time, so search for the largest time that fits.
    var low = MIN_TEXT_DP
    var high = MAX_TIME_DP
    if (!fits(layoutAt(low))) return layoutAt(low)
    if (fits(layoutAt(high))) return layoutAt(high)
    repeat(30) {
        val mid = (low + high) / 2
        if (fits(layoutAt(mid))) low = mid else high = mid
    }
    return layoutAt(low)
}

/** [digitalLayoutFor] for a clock's own settings. */
fun digitalLayoutFor(
    config: ClockConfig,
    widthDp: Float,
    heightDp: Float,
    fontScale: Float,
    twelveHour: Boolean,
): DigitalLayout = digitalLayoutFor(
    widthDp, heightDp, config.labelBelow, fontScale, config.secondsShown, twelveHour, config.digitalStyle,
    dateLine = config.date != DateDisplay.NONE || config.indicator != DayNightIndicator.NONE,
    faceLabel = config.labelOnFace,
    pill = config.shape == DialShape.CIRCLE,
)

/** The width (dp) the widest time and its AM/PM take up at [layout]'s sizes. */
fun digitalTimeWidthDp(
    layout: DigitalLayout,
    showSeconds: Boolean,
    twelveHour: Boolean,
    style: DigitalStyle = DigitalStyle.CLEAN,
): Float {
    val time = layout.timeTextDp * timeWidthEm(showSeconds && !style.stacked, style)
    return if (twelveHour) time + AMPM_GAP_DP + layout.ampmTextDp * AMPM_EM else time
}

/** Height (dp) of the digits' line box: one line, or two stacked lines. */
fun digitalTimeHeightDp(layout: DigitalLayout, style: DigitalStyle): Float =
    layout.timeTextDp * style.lineEm()

/**
 * The unlit segments behind a segment display's time, written in the same font so they
 * line up under the end-aligned time. Each place shows every segment it could light: an 8,
 * except a 12-hour clock's first place, which only ever shows a 1 (10 to 12), so it is
 * a half digit, as on a real bedside clock.
 */
fun segmentGhost(showSeconds: Boolean, twelveHour: Boolean): String {
    val hours = if (twelveHour) "18" else "88"
    return if (showSeconds) "$hours:88:88" else "$hours:88"
}

/** The unlit segments' colour: the time's colour at [alpha], so it reads on any background. */
fun ghostColor(timeColor: Int, alpha: Float): Int {
    val a = Math.round(((timeColor ushr 24) and 0xFF) * alpha)
    return (a shl 24) or (timeColor and 0x00FFFFFF)
}
