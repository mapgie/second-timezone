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

/** Sizes (dp) for the digital face in one widget size. */
data class DigitalLayout(
    /** Side of the square the time and date sit in, the same as the background's. */
    val boxDp: Float,
    val timeTextDp: Float,
    val ampmTextDp: Float,
    val dateTextDp: Float,
)

private const val AMPM_EM = 1.45f
private const val AMPM_GAP_DP = 3f

private const val AMPM_PER_TIME = 0.30f
/** Share of the square the time may span: inside a circle, the centre line is the widest. */
private const val TIME_WIDTH_SHARE = 0.80f
/** The time never gets taller than this share of the square. */
private const val MAX_TIME_SHARE = 0.32f
/** A stacked line never gets taller than this share; two of them fill most of the square. */
private const val MAX_STACKED_SHARE = 0.27f
private const val DATE_PER_BOX = 0.085f
private const val MIN_TEXT_DP = 6f

/** Width in ems of the widest time in a pattern ("88:88", "88:88:88", or "88" stacked). */
internal fun timeWidthEm(showSeconds: Boolean, style: DigitalStyle = DigitalStyle.CLEAN): Float = when {
    style.stacked -> 2 * style.digitEm
    showSeconds -> 6 * style.digitEm + 2 * style.colonEm
    else -> 4 * style.digitEm + style.colonEm
}

/**
 * Text sizes for the digital face in a widget [widthDp] by [heightDp], so the widest
 * time, with AM/PM when [twelveHour], fits across the background at every size.
 */
fun digitalLayoutFor(
    widthDp: Float,
    heightDp: Float,
    showLabel: Boolean,
    fontScale: Float,
    showSeconds: Boolean,
    twelveHour: Boolean,
    style: DigitalStyle = DigitalStyle.CLEAN,
): DigitalLayout {
    val box = dialSizeFor(widthDp, heightDp, showLabel, fontScale)
    val available = box * TIME_WIDTH_SHARE
    val seconds = showSeconds && !style.stacked
    val timeEm = timeWidthEm(seconds, style)

    var time: Float
    var ampm = 0f
    if (twelveHour) {
        time = (available - AMPM_GAP_DP) / (timeEm + AMPM_PER_TIME * AMPM_EM)
        ampm = (time * AMPM_PER_TIME).coerceAtLeast(MIN_TEXT_DP)
        // On a small clock AM/PM sits at its floor and takes more than its share:
        // give the time only what is left.
        time = (available - AMPM_GAP_DP - ampm * AMPM_EM) / timeEm
    } else {
        time = available / timeEm
    }
    val maxShare = if (style.stacked) MAX_STACKED_SHARE else MAX_TIME_SHARE
    time = minOf(time, box * maxShare).coerceAtLeast(MIN_TEXT_DP)
    return DigitalLayout(
        boxDp = box,
        timeTextDp = time,
        ampmTextDp = if (twelveHour) ampm else (time * AMPM_PER_TIME).coerceAtLeast(MIN_TEXT_DP),
        dateTextDp = (box * DATE_PER_BOX).coerceAtLeast(MIN_TEXT_DP),
    )
}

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

/** Line height of a stacked line, as a share of the text size (widget_digital_stacked.xml). */
internal const val STACKED_LINE_HEIGHT = 0.95f

/** Height (dp) of the digits: one line, or two stacked lines. */
fun digitalTimeHeightDp(layout: DigitalLayout, style: DigitalStyle): Float =
    if (style.stacked) 2 * STACKED_LINE_HEIGHT * layout.timeTextDp else layout.timeTextDp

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
