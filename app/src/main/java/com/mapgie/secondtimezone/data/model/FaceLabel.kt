package com.mapgie.secondtimezone.data.model

/**
 * The label written across the face, in dp: centred horizontally, [offsetDp] above the
 * centre of the clock area, at most [widthDp] wide.
 */
data class FaceLabel(val offsetDp: Float, val textDp: Float, val widthDp: Float)

/** Label centre on the 200-unit dial, above the centre: halfway to 12, clear of the numerals. */
private const val LABEL_RADIUS_UNITS = 40f
private const val LABEL_TEXT_PER_DIAL = 0.065f
/** Inside the hour markers at that height the dial is about 0.57 of its width across. */
private const val LABEL_WIDTH_PER_DIAL = 0.5f
private const val DIGITAL_LABEL_WIDTH_PER_BOX = 0.7f
private const val DIGITAL_LABEL_GAP_DP = 3f
/** Matches digital_date's layout_marginTop in widget_digital.xml. */
private const val DIGITAL_DATE_GAP_DP = 2f
private const val MIN_LABEL_DP = 7f

/** The on-face label for an analogue dial of [dialDp], or null when too small to read. */
fun faceLabelFor(dialDp: Float): FaceLabel? {
    val text = dialDp * LABEL_TEXT_PER_DIAL
    if (text < MIN_LABEL_DP) return null
    return FaceLabel(
        offsetDp = dialDp * LABEL_RADIUS_UNITS / 200f,
        textDp = text,
        widthDp = dialDp * LABEL_WIDTH_PER_DIAL,
    )
}

/**
 * The on-face label for the digital face: just above the time, which sits with the date
 * line in a block centred on the square.
 */
fun faceLabelFor(layout: DigitalLayout): FaceLabel? {
    val text = maxOf(layout.dateTextDp * 1.1f, MIN_LABEL_DP)
    if (text > layout.timeTextDp) return null
    val block = layout.timeTextDp + DIGITAL_DATE_GAP_DP + layout.dateTextDp
    return FaceLabel(
        offsetDp = block / 2 + DIGITAL_LABEL_GAP_DP + text / 2,
        textDp = text,
        widthDp = layout.boxDp * DIGITAL_LABEL_WIDTH_PER_BOX,
    )
}
