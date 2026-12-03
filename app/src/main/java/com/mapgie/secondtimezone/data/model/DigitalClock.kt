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

fun digitalPatterns(format: HourFormat, showSeconds: Boolean): DigitalPatterns {
    val h12 = if (showSeconds) "h:mm:ss" else "h:mm"
    val h24 = if (showSeconds) "HH:mm:ss" else "HH:mm"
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

// Widths in ems of the default sans-serif face with tabular figures. A little generous,
// so the estimate errs towards text that fits.
private const val DIGIT_EM = 0.58f
private const val COLON_EM = 0.30f
private const val AMPM_EM = 1.45f
private const val AMPM_GAP_DP = 3f

private const val AMPM_PER_TIME = 0.30f
/** Share of the square the time may span: inside a circle, the centre line is the widest. */
private const val TIME_WIDTH_SHARE = 0.80f
/** The time never gets taller than this share of the square. */
private const val MAX_TIME_SHARE = 0.32f
private const val DATE_PER_BOX = 0.085f
private const val MIN_TEXT_DP = 6f

/** Width in ems of the widest time in a pattern ("88:88" or "88:88:88"). */
internal fun timeWidthEm(showSeconds: Boolean): Float =
    if (showSeconds) 6 * DIGIT_EM + 2 * COLON_EM else 4 * DIGIT_EM + COLON_EM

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
): DigitalLayout {
    val box = dialSizeFor(widthDp, heightDp, showLabel, fontScale)
    val available = box * TIME_WIDTH_SHARE
    val timeEm = timeWidthEm(showSeconds)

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
    time = minOf(time, box * MAX_TIME_SHARE).coerceAtLeast(MIN_TEXT_DP)
    return DigitalLayout(
        boxDp = box,
        timeTextDp = time,
        ampmTextDp = if (twelveHour) ampm else (time * AMPM_PER_TIME).coerceAtLeast(MIN_TEXT_DP),
        dateTextDp = (box * DATE_PER_BOX).coerceAtLeast(MIN_TEXT_DP),
    )
}

/** The width (dp) the widest time and its AM/PM take up at [layout]'s sizes. */
fun digitalTimeWidthDp(layout: DigitalLayout, showSeconds: Boolean, twelveHour: Boolean): Float {
    val time = layout.timeTextDp * timeWidthEm(showSeconds)
    return if (twelveHour) time + AMPM_GAP_DP + layout.ampmTextDp * AMPM_EM else time
}
