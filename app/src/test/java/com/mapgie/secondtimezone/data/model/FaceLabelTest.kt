package com.mapgie.secondtimezone.data.model

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class FaceLabelTest {

    @Test
    fun `the label sits halfway between the centre and 12`() {
        val l = faceLabelFor(200f)!!
        assertEquals(40f, l.offsetDp, 0.01f)
    }

    @Test
    fun `the label clears the 12 numeral and the date window`() {
        val dial = 200f
        val l = faceLabelFor(dial)!!
        // Numerals' 12 reaches down to 37 units from the top (63 above centre).
        assertTrue(l.offsetDp + l.textDp / 2 < 63f)
        // The date window is on the centre line; the label's lower edge stays above it.
        val w = dateWindowFor(dial + 12f, dial + 12f, showLabel = false, fontScale = 1f)!!
        assertTrue(l.offsetDp - l.textDp / 2 > w.textDp)
    }

    @Test
    fun `a tiny clock has no label on the face`() {
        assertNull(faceLabelFor(60f))
        assertNotNull(faceLabelFor(140f))
    }

    @Test
    fun `on the digital face the label sits above the time`() {
        val layout = digitalLayoutFor(200f, 200f, false, 1f, showSeconds = false, twelveHour = false)
        val l = faceLabelFor(layout)!!
        val timeTop = (layout.timeTextDp + 2f + layout.dateTextDp) / 2
        assertTrue(l.offsetDp - l.textDp / 2 >= timeTop)
        assertTrue(l.offsetDp + l.textDp / 2 < layout.boxDp / 2)
    }
}
