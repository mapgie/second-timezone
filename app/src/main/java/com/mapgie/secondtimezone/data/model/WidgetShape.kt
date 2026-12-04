package com.mapgie.secondtimezone.data.model

/**
 * The size a clock is placed at on the home screen, in launcher cells.
 *
 * Android places a widget at its type's default size and never lets the app resize it, so
 * there is one widget type per shape (res/xml/clock_widget_*info.xml, widget/WidgetTypes.kt)
 * and the app places the one that suits the face.
 *
 * A phone's cells are taller than they are wide (about 73 by 118dp on Android's reference
 * grid), so a row of digits is held back by the widget's width: two cells wide shows the
 * same digits however tall. Width is what the shapes differ in.
 */
enum class WidgetShape(
    /** Mirrors targetCellWidth and targetCellHeight in the shape's widget info. */
    val cellsWide: Int,
    val cellsHigh: Int,
    /** The face a clock of this shape starts on when placed from the launcher's list. */
    val defaultFace: ClockFace,
) {
    /** Hands and Stacked: three cells square, room for the dial and the label under it. */
    STANDARD(3, 3, ClockFace.ANALOGUE),

    /** Digital, LCD and LED: the full width of a four-column grid, for a row of digits. */
    WIDE(4, 2, ClockFace.DIGITAL);

    /** About how wide the widget is on Android's reference grid, held upright, in dp. */
    val referenceWidthDp: Float get() = REFERENCE_CELL_WIDTH_DP * cellsWide - REFERENCE_INSET_DP

    /** About how tall the widget is on Android's reference grid, held upright, in dp. */
    val referenceHeightDp: Float get() = REFERENCE_CELL_HEIGHT_DP * cellsHigh - REFERENCE_INSET_DP
}

// Android's sizing table for a phone held upright: n cells are 73n - 16dp wide, m cells
// 118m - 16dp tall. Launchers differ; it is a guide, not a promise.
private const val REFERENCE_CELL_WIDTH_DP = 73f
private const val REFERENCE_CELL_HEIGHT_DP = 118f
private const val REFERENCE_INSET_DP = 16f

/** The shape that suits this face: a row of digits wants the width. */
val ClockFace.shape: WidgetShape
    get() = if (isDigital && digits?.stacked != true) WidgetShape.WIDE else WidgetShape.STANDARD

/** A widget at least this much wider than tall counts as wide. 4 by 2 cells is about 1.25. */
private const val WIDE_ASPECT = 1.15f

/**
 * True when the clock's face wants a wide widget and it is in one that isn't, so its digits
 * would grow if the user dragged it wider. Android won't let the app resize it.
 */
fun wantsWider(face: ClockFace, widthDp: Float, heightDp: Float): Boolean =
    face.shape == WidgetShape.WIDE && widthDp > 0f && widthDp < heightDp * WIDE_ASPECT
