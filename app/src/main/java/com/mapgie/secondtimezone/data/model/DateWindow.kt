package com.mapgie.secondtimezone.data.model

/**
 * Where the date window goes on an analogue face with a date ([ClockConfig.hasDateWindow]), in dp.
 *
 * The window is a live TextClock under the AnalogClock (the hands sweep over it, and the
 * dated dial leaves its spot clear), so it has to be placed by arithmetic: the dial is a
 * square as big as the clock area allows (never more than the drawables' intrinsic size),
 * centred in it, and the window sits on the 3 o'clock radius. These constants mirror res/layout/widget_clock*.xml and
 * tools/generate_clock_faces.py; change them together.
 */
data class DateWindow(
    /** Dial diameter. */
    val dialDp: Float,
    /** Distance from the dial centre to the window's centre, towards 3 o'clock. */
    val offsetDp: Float,
    /** Text size of the day number (and the weekday beside it). */
    val textDp: Float,
) {
    /** Space inside the frame, left and right: the same on both sides. */
    val sidePaddingDp: Float get() = textDp * 0.3f
    /** Between the weekday and the day number. */
    val gapDp: Float get() = textDp * 0.3f
    /** A day number on its own keeps one width for "3" and "14", so the frame stays put. */
    val dayOnlyWidthDp: Float get() = textDp * 1.25f
}

/** Widget padding on each side (widget_root android:padding). */
internal const val WIDGET_PADDING_DP = 6f

/** Largest dial: the faces' intrinsic size (SIZE_DP in the generator). */
internal const val MAX_DIAL_DP = 320f

/** Window centre on the generated 200-unit viewport, measured from the centre. */
private const val WINDOW_RADIUS_UNITS = 56f
/** The day-and-date window is wider ("SUN 14"), so its centre sits further in. */
private const val DAY_DATE_RADIUS_UNITS = 46f
private const val TEXT_PER_DIAL = 0.075f
private const val DAY_DATE_TEXT_PER_DIAL = 0.068f
private const val MIN_TEXT_DP = 7f

/**
 * Height the label row takes under the clock: 4dp top margin, 2dp padding above and
 * below, and one line of 13sp text (about 1.17 line height), scaled by [fontScale].
 */
fun labelRowHeightDp(fontScale: Float): Float = 8f + 13f * 1.17f * fontScale

/**
 * Diameter (dp) of the dial, or the digital face's square, in a widget [widthDp] by
 * [heightDp]: the clock area's shorter side, never more than the artwork's size.
 */
fun dialSizeFor(widthDp: Float, heightDp: Float, showLabel: Boolean, fontScale: Float): Float {
    val label = if (showLabel) labelRowHeightDp(fontScale) else 0f
    return minOf(
        widthDp - 2 * WIDGET_PADDING_DP,
        heightDp - 2 * WIDGET_PADDING_DP - label,
        MAX_DIAL_DP,
    ).coerceAtLeast(0f)
}

/**
 * The date window for a widget [widthDp] by [heightDp], or null when the clock area
 * is too small to fit a readable date.
 */
fun dateWindowFor(
    widthDp: Float,
    heightDp: Float,
    showLabel: Boolean,
    fontScale: Float,
    withWeekday: Boolean = false,
): DateWindow? {
    val dial = dialSizeFor(widthDp, heightDp, showLabel, fontScale)
    // The weekday makes the window about twice as wide: slightly smaller text keeps it
    // between the hands' pivot and the 3 o'clock marker.
    val text = dial * if (withWeekday) DAY_DATE_TEXT_PER_DIAL else TEXT_PER_DIAL
    if (text < MIN_TEXT_DP) return null
    val radius = if (withWeekday) DAY_DATE_RADIUS_UNITS else WINDOW_RADIUS_UNITS
    return DateWindow(
        dialDp = dial,
        offsetDp = dial * radius / 200f,
        textDp = text,
    )
}
