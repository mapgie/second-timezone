package com.mapgie.secondtimezone.data.model

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class WidgetShapeTest {

    private fun dial(shape: WidgetShape) =
        dialSizeFor(shape.referenceWidthDp, shape.referenceHeightDp, showLabel = true, fontScale = 1f)

    private fun digits(face: ClockFace, widthDp: Float, heightDp: Float) =
        digitalLayoutFor(ClockConfig(zoneId = "Asia/Kolkata", face = face), widthDp, heightDp, 1f, twelveHour = false)
            .timeTextDp

    @Test
    fun `hands and Stacked are placed three cells by two`() {
        listOf(ClockFace.MINIMAL, ClockFace.CLASSIC, ClockFace.BOLD, ClockFace.NUMERALS, ClockFace.CHRONOGRAPH, ClockFace.STACKED)
            .forEach { assertEquals(it.id, WidgetShape.STANDARD, it.shape) }
        assertEquals(3, WidgetShape.STANDARD.cellsWide)
        assertEquals(2, WidgetShape.STANDARD.cellsHigh)
    }

    @Test
    fun `Digital, LCD and LED are placed four cells by two`() {
        listOf(ClockFace.DIGITAL, ClockFace.LCD, ClockFace.LED)
            .forEach { assertEquals(it.id, WidgetShape.WIDE, it.shape) }
        assertEquals(4, WidgetShape.WIDE.cellsWide)
        assertEquals(2, WidgetShape.WIDE.cellsHigh)
    }

    @Test
    fun `a clock placed from the launcher starts on a face that suits its shape`() {
        WidgetShape.entries.forEach { assertEquals(it, it.defaultFace.shape) }
        assertEquals(ClockFace.DIGITAL, WidgetShape.WIDE.defaultFace)
    }

    @Test
    fun `the standard shape gives hands a dial half as big again as the old two by two`() {
        // 2 x 2 cells on the reference grid: 130 x 220dp.
        val old = dialSizeFor(130f, 220f, showLabel = true, fontScale = 1f)
        assertTrue(dial(WidgetShape.STANDARD) >= old * 1.5f)
    }

    @Test
    fun `the wide shape gives Digital bigger digits than the standard one`() {
        val standard = WidgetShape.STANDARD
        val wide = WidgetShape.WIDE
        assertTrue(
            digits(ClockFace.DIGITAL, wide.referenceWidthDp, wide.referenceHeightDp) >
                digits(ClockFace.DIGITAL, standard.referenceWidthDp, standard.referenceHeightDp) * 1.2f,
        )
    }

    @Test
    fun `a taller widget shows Stacked no bigger, so it has no tall shape`() {
        // Two cells wide, two or three high: 130 x 220 and 130 x 338dp. Width holds the digits back.
        assertEquals(digits(ClockFace.STACKED, 130f, 220f), digits(ClockFace.STACKED, 130f, 338f), 0.5f)
    }

    @Test
    fun `a digital clock in a widget no wider than it is tall is asked to widen`() {
        assertTrue(wantsWider(ClockFace.DIGITAL, 203f, 220f))
        assertTrue(wantsWider(ClockFace.LCD, 130f, 220f))
    }

    @Test
    fun `a digital clock already wide is not asked`() {
        assertFalse(wantsWider(ClockFace.DIGITAL, WidgetShape.WIDE.referenceWidthDp, WidgetShape.WIDE.referenceHeightDp))
        assertFalse(wantsWider(ClockFace.LED, 276f, 102f))
    }

    @Test
    fun `hands and Stacked are never asked to widen`() {
        assertFalse(wantsWider(ClockFace.CLASSIC, 130f, 220f))
        assertFalse(wantsWider(ClockFace.STACKED, 130f, 220f))
    }

    @Test
    fun `a widget whose size is unknown is not asked`() {
        assertFalse(wantsWider(ClockFace.DIGITAL, 0f, 0f))
    }
}
