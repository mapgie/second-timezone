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

    @Test
    fun `digital time shows this clock's own time`() {
        val c = tokyo.copy(indicator = DayNightIndicator.TIME)
        assertTrue(c.hasTimeWindow)
        assertEquals("Asia/Tokyo", c.timeWindowZoneId)
    }

    @Test
    fun `phone's time follows the phone, wherever it is`() {
        // No zone of its own: the TextClock takes the phone's, and changes with it.
        val c = tokyo.copy(indicator = DayNightIndicator.PHONE_TIME)
        assertTrue(c.hasTimeWindow)
        assertNull(c.timeWindowZoneId)
    }

    @Test
    fun `the time window takes the small dial's place`() {
        val c = tokyo.copy(indicator = DayNightIndicator.TIME)
        assertFalse(c.hasSubDial)
        assertTrue(tokyo.copy(indicator = DayNightIndicator.SUN_MOON).hasSubDial)
        assertFalse(tokyo.copy(indicator = DayNightIndicator.OFFSET).hasTimeWindow)
    }

    @Test
    fun `a digital face shows no time window, and keeps the choice for when the hands come back`() {
        val digital = tokyo.copy(face = ClockFace.DIGITAL, indicator = DayNightIndicator.PHONE_TIME)
        assertFalse(digital.hasTimeWindow)
        assertFalse(digital.hasSubDial)
        assertEquals(DayNightIndicator.NONE, digital.shownIndicator)
        assertEquals(DayNightIndicator.PHONE_TIME, digital.indicator)
        assertTrue(digital.copy(face = ClockFace.CLASSIC).hasTimeWindow)
    }

    @Test
    fun `a digital face still shows sun and moon or the time difference beside its date`() {
        val digital = tokyo.copy(face = ClockFace.DIGITAL, indicator = DayNightIndicator.OFFSET)
        assertEquals(DayNightIndicator.OFFSET, digital.shownIndicator)
    }

    @Test
    fun `a time window needs no refresh, since the launcher ticks it`() {
        val clocks = listOf(
            tokyo.copy(indicator = DayNightIndicator.TIME),
            tokyo.copy(indicator = DayNightIndicator.PHONE_TIME),
        )
        assertNull(nextWidgetRefresh(clocks, ZoneId.of("Europe/London"), Instant.parse("2026-12-09T12:00:00Z")))
    }

    @Test
    fun `the time window sits between the hands' pivot and the 6 o'clock markers, AM and PM included`() {
        // On the 200-unit dial the generator draws, so dp are units.
        val w = timeWindowFor(200f)!!
        val height = w.textDp * 1.17f + 2f
        val top = w.offsetDp - height / 2
        val bottom = w.offsetDp + height / 2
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
    fun `the time window shows on a two by two clock and hides on anything smaller`() {
        // 2 by 2 cells on Android's reference grid, label below: a 118dp dial.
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
