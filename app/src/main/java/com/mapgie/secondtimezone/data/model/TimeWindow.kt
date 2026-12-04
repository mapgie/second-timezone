package com.mapgie.secondtimezone.data.model

/**
 * The time in digits towards 6 o'clock on an analogue face ([ClockConfig.hasTimeWindow]),
 * in dp: this clock's own time, or the phone's.
 *
 * Like the date window it is a live TextClock under the AnalogClock: the launcher ticks
 * it, so it needs no alarm, and the hands sweep over it. It sits [offsetDp] below the dial
 * centre, between the hands' pivot and the 6 o'clock marker, narrow enough to stay inside
 * the 5 and 7 o'clock ones with AM/PM after the time; with the small dial as well, it moves
 * up to sit above it ([sixOClockFor]). These constants mirror res/layout/widget_clock*.xml
 * and tools/generate_clock_faces.py; change them together.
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
/**
 * Above the small dial: the window's top 12 units out, clear of the hands' cap (8) and
 * level with the longest hour or minute tail; the small dial starts 33 out.
 */
private const val ABOVE_SUBDIAL_RADIUS_UNITS = 20.5f
private const val TIME_TEXT_PER_DIAL = 0.062f
private const val AMPM_SCALE = 0.7f
private const val MIN_TIME_TEXT_DP = 7f

/**
 * The time window for an analogue dial of [dialDp], or null when too small to read. Above
 * the small dial ([aboveSubDial]) it sits nearer the centre, at the same size.
 */
fun timeWindowFor(dialDp: Float, aboveSubDial: Boolean = false): TimeWindow? {
    val text = dialDp * TIME_TEXT_PER_DIAL
    if (text < MIN_TIME_TEXT_DP) return null
    val radius = if (aboveSubDial) ABOVE_SUBDIAL_RADIUS_UNITS else TIME_WINDOW_RADIUS_UNITS
    return TimeWindow(offsetDp = dialDp * radius / 200f, textDp = text)
}

/** What shows towards 6 o'clock on a face with hands; either may be null. */
data class SixOClock(val timeWindow: TimeWindow?, val subDial: SubDial?)

/**
 * What [config] shows towards 6 o'clock on a dial of [dialDp]: the time in digits, the
 * small dial (sun and moon, or the time difference), or both, the digits above. A dial too
 * small for both shows the digits alone, in their usual place.
 */
fun sixOClockFor(config: ClockConfig, dialDp: Float): SixOClock {
    if (config.hasTimeWindow && config.hasSubDial) {
        val time = timeWindowFor(dialDp, aboveSubDial = true)
        val sub = subDialFor(dialDp, belowTimeWindow = true)
        if (time != null && sub != null) return SixOClock(time, sub)
    }
    val time = if (config.hasTimeWindow) timeWindowFor(dialDp) else null
    val sub = if (config.hasSubDial && time == null) subDialFor(dialDp) else null
    return SixOClock(time, sub)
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
