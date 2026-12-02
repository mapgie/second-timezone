package com.mapgie.secondtimezone.data.model

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class DateWindowTest {

    @Test
    fun `the dial fills the narrower side, less padding`() {
        val w = dateWindowFor(180f, 400f, showLabel = false, fontScale = 1f)!!
        assertEquals(168f, w.dialDp, 0.01f)
    }

    @Test
    fun `the label row takes its height from the clock area`() {
        val withLabel = dateWindowFor(300f, 200f, showLabel = true, fontScale = 1f)!!
        val without = dateWindowFor(300f, 200f, showLabel = false, fontScale = 1f)!!
        assertEquals(labelRowHeightDp(1f), without.dialDp - withLabel.dialDp, 0.01f)
    }

    @Test
    fun `larger system text leaves a smaller dial when the label shows`() {
        val normal = dateWindowFor(300f, 200f, showLabel = true, fontScale = 1f)!!
        val large = dateWindowFor(300f, 200f, showLabel = true, fontScale = 1.5f)!!
        assertTrue(large.dialDp < normal.dialDp)
    }

    @Test
    fun `the dial never grows past the face artwork`() {
        val w = dateWindowFor(1000f, 1000f, showLabel = false, fontScale = 1f)!!
        assertEquals(MAX_DIAL_DP, w.dialDp, 0.01f)
    }

    @Test
    fun `the window sits on the 3 o'clock radius, scaled with the dial`() {
        val small = dateWindowFor(112f, 112f, showLabel = false, fontScale = 1f)!!
        val big = dateWindowFor(312f, 312f, showLabel = false, fontScale = 1f)!!
        assertEquals(28f, small.offsetDp, 0.01f)
        assertEquals(84f, big.offsetDp, 0.01f)
        assertEquals(small.offsetDp / small.dialDp, big.offsetDp / big.dialDp, 0.0001f)
    }

    @Test
    fun `the window stays clear of the centre and the hour index`() {
        // The 3 o'clock index starts at 80 of 100 units of radius; the hands' pivot cap is 5.
        val w = dateWindowFor(212f, 212f, showLabel = false, fontScale = 1f)!!
        val unit = w.dialDp / 200f
        val halfWidth = w.textDp * 1.4f / 2 + 2f + 1f
        assertTrue(w.offsetDp - halfWidth > 5 * unit)
        assertTrue(w.offsetDp + halfWidth < 80 * unit)
    }

    @Test
    fun `a clock too small for a readable date shows none`() {
        assertNull(dateWindowFor(80f, 80f, showLabel = true, fontScale = 1f))
        assertNotNull(dateWindowFor(110f, 110f, showLabel = false, fontScale = 1f))
    }
}
