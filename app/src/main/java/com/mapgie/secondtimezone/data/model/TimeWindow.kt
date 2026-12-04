package com.mapgie.secondtimezone.data.model

/**
 * The time in digits towards 6 o'clock on an analogue face ([ClockConfig.hasTimeWindow]),
 * in dp: this clock's own time, or the phone's. It takes the small dial's place.
 *
 * Like the date window it is a live TextClock under the AnalogClock: the launcher ticks
 * it, so it needs no alarm, and the hands sweep over it. It sits [offsetDp] below the dial
 * centre, between the hands' pivot and the 6 o'clock marker, narrow enough to stay inside
 * the 5 and 7 o'clock ones with AM/PM after the time. These constants mirror
 * res/layout/widget_clock*.xml and tools/generate_clock_faces.py; change them together.
 */
data class TimeWindow(
    /** Distance from the dial centre down to the window's centre. */
    val offsetDp: Float,
    /** Text size of the hours and minutes. */
    val textDp: Float,
) {
    /** AM/PM after the time, smaller, as on a watch. */
    val ampmTextDp: Float get() = textDp * AMPM_SCALE

    /** Space inside the frame, left and right: the same on both sides. */
    val sidePaddingDp: Float get() = textDp * 0.3f
}

/** Window centre on the generated 200-unit viewport, below the centre. */
private const val TIME_WINDOW_RADIUS_UNITS = 44f
private const val TIME_TEXT_PER_DIAL = 0.062f
private const val AMPM_SCALE = 0.7f
private const val MIN_TIME_TEXT_DP = 7f

/** The time window for an analogue dial of [dialDp], or null when too small to read. */
fun timeWindowFor(dialDp: Float): TimeWindow? {
    val text = dialDp * TIME_TEXT_PER_DIAL
    if (text < MIN_TIME_TEXT_DP) return null
    return TimeWindow(offsetDp = dialDp * TIME_WINDOW_RADIUS_UNITS / 200f, textDp = text)
}

/**
 * The time window's TextClock patterns in the clock's time format: hours and minutes, then
 * AM/PM with its own space before it, so 24-hour time leaves no gap after the minutes.
 */
fun timeWindowPatterns(format: HourFormat): DigitalPatterns {
    val p = digitalPatterns(format, showSeconds = false)
    fun spaced(ampm: String) = if (ampm.isEmpty()) ampm else " $ampm"
    return p.copy(ampm12 = spaced(p.ampm12), ampm24 = spaced(p.ampm24))
}
