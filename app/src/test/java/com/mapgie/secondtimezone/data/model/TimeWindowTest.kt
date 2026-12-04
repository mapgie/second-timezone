package com.mapgie.secondtimezone.data.model

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.Instant
import java.time.ZoneId

class TimeWindowTest {

    private val tokyo = ClockConfig(zoneId = "Asia/Tokyo")
    private val both = tokyo.copy(timeInDigits = TimeInDigits.PHONE, indicator = DayNightIndicator.SUN_MOON)

    /** Window height on the dial: one line of text (about 1.17 em) and 1 unit above and below. */
    private fun TimeWindow.heightDp() = textDp * 1.17f + 2f

    @Test
    fun `this clock's time in digits shows the clock's own time`() {
        val c = tokyo.copy(timeInDigits = TimeInDigits.CLOCK)
        assertTrue(c.hasTimeWindow)
        assertEquals("Asia/Tokyo", c.timeWindowZoneId)
    }

    @Test
    fun `the phone's time follows the phone, wherever it is`() {
        // No zone of its own: the TextClock takes the phone's, and changes with it.
        val c = tokyo.copy(timeInDigits = TimeInDigits.PHONE)
        assertTrue(c.hasTimeWindow)
        assertNull(c.timeWindowZoneId)
    }

    @Test
    fun `the time in digits and day and night can both be on`() {
        assertTrue(both.hasTimeWindow)
        assertTrue(both.hasSubDial)
    }

    @Test
    fun `a digital face shows no time window, and keeps the choice for when the hands come back`() {
        val digital = both.copy(face = ClockFace.DIGITAL)
        assertFalse(digital.hasTimeWindow)
        assertEquals(TimeInDigits.PHONE, digital.timeInDigits)
        assertTrue(digital.copy(face = ClockFace.ANALOGUE).hasTimeWindow)
    }

    @Test
    fun `a time window needs no refresh, since the launcher ticks it`() {
        val clocks = listOf(tokyo.copy(timeInDigits = TimeInDigits.CLOCK), tokyo.copy(timeInDigits = TimeInDigits.PHONE))
        assertNull(nextWidgetRefresh(clocks, ZoneId.of("Europe/London"), Instant.parse("2026-12-09T12:00:00Z")))
    }

    @Test
    fun `on its own the time window sits between the hands' pivot and the 6 o'clock markers, AM and PM included`() {
        // On the 200-unit dial the generator draws, so dp are units.
        val w = sixOClockFor(tokyo.copy(timeInDigits = TimeInDigits.CLOCK), 200f).timeWindow!!
        val top = w.offsetDp - w.heightDp() / 2
        val bottom = w.offsetDp + w.heightDp() / 2
        // "12:59 PM": four digits and a colon in a sans-serif, then a space and AM/PM
        // at about 1.75 em (wider than "AM" or "PM" in most languages).
        val sans = DigitalStyle.CLEAN
        val time = (4 * sans.digitEm + sans.colonEm) * w.textDp
        val ampm = 1.75f * w.ampmTextDp
        val halfWidth = (time + ampm) / 2 + w.sidePaddingDp

        // The hands' centre cap is 8 units.
        assertTrue(top > 8f)
        // Bold's 6 o'clock index starts 62 out, the Numerals face's 6 at 63; the
        // Chronograph's 5 and 7 o'clock indices come up to about 56.
        assertTrue("bottom $bottom", bottom < 54f)
        // Those indices start about 31 units either side of the 6 o'clock line.
        assertTrue("half width $halfWidth", halfWidth < 31f)
    }

    @Test
    fun `with day and night on too, the digits sit above the small dial with a gap between`() {
        val six = sixOClockFor(both, 200f)
        val w = six.timeWindow!!
        val sub = six.subDial!!
        val top = w.offsetDp - w.heightDp() / 2
        val bottom = w.offsetDp + w.heightDp() / 2
        // Clear of the hands' cap (8 units), level with the longest hour or minute tail (12).
        assertTrue("top $top", top >= 12f)
        assertTrue("gap ${sub.offsetDp - sub.diameterDp / 2 - bottom}", sub.offsetDp - sub.diameterDp / 2 - bottom >= 3f)
        // The small dial stays where it was, clear of Bold's 6 o'clock index at 62.
        assertEquals(subDialFor(200f)!!.offsetDp, sub.offsetDp, 0.01f)
        assertTrue(sub.offsetDp + sub.diameterDp / 2 <= 60f)
    }

    @Test
    fun `a clock too small for both shows the digits alone, in their usual place`() {
        // 2 by 2 cells on Android's reference grid, label below: a 118dp dial.
        val twoByTwo = dialSizeFor(2 * 73f - 16f, 2 * 118f - 16f, showLabel = true, fontScale = 1f)
        val six = sixOClockFor(both, twoByTwo)
        assertNull(six.subDial)
        assertEquals(timeWindowFor(twoByTwo), six.timeWindow)
    }

    @Test
    fun `with the digits off the small dial keeps its own size and place`() {
        val six = sixOClockFor(tokyo.copy(indicator = DayNightIndicator.OFFSET), 200f)
        assertNull(six.timeWindow)
        assertEquals(subDialFor(200f), six.subDial)
    }

    @Test
    fun `the time window shows on a two by two clock and hides on anything smaller`() {
        val twoByTwo = dialSizeFor(2 * 73f - 16f, 2 * 118f - 16f, showLabel = true, fontScale = 1f)
        assertNotNull(timeWindowFor(twoByTwo))
        assertNull(timeWindowFor(100f))
    }

    @Test
    fun `the time window puts a space before AM and PM, and none in 24-hour time`() {
        assertEquals(" a", timeWindowPatterns(HourFormat.H12).ampm24)
        assertEquals("h:mm", timeWindowPatterns(HourFormat.H12).time24)
        assertEquals("", timeWindowPatterns(HourFormat.H24).ampm12)
        assertEquals("HH:mm", timeWindowPatterns(HourFormat.H24).time12)
        // Following the phone: 12-hour with AM/PM, or 24-hour without.
        val system = timeWindowPatterns(HourFormat.SYSTEM)
        assertEquals(" a", system.ampm12)
        assertEquals("", system.ampm24)
    }
}
