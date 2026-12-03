package com.mapgie.secondtimezone.data.model

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.Instant
import java.time.ZoneId

class DayNightTest {

    // Wednesday 9 Dec 2026, 12:00 UTC: 21:00 in Tokyo, 04:00 in Los Angeles.
    private val noonUtc = Instant.parse("2026-12-09T12:00:00Z")

    @Test
    fun `day and night are judged in the clock's own timezone`() {
        assertTrue(isDaytime("Europe/London", noonUtc))
        assertFalse(isDaytime("Asia/Tokyo", noonUtc))
        assertFalse(isDaytime("America/Los_Angeles", noonUtc))
    }

    @Test
    fun `day starts at six and ends at eighteen`() {
        assertTrue(isDaytime("UTC", Instant.parse("2026-12-09T06:00:00Z")))
        assertFalse(isDaytime("UTC", Instant.parse("2026-12-09T05:59:00Z")))
        assertFalse(isDaytime("UTC", Instant.parse("2026-12-09T18:00:00Z")))
    }

    @Test
    fun `the next change is the coming six or eighteen o'clock`() {
        assertEquals(Instant.parse("2026-12-09T18:00:00Z"), nextDaylightChange("UTC", noonUtc))
        // 21:00 in Tokyo: next is 06:00 there, 21:00 UTC.
        assertEquals(Instant.parse("2026-12-09T21:00:00Z"), nextDaylightChange("Asia/Tokyo", noonUtc))
    }

    @Test
    fun `the time difference reads as a signed number of hours`() {
        val london = ZoneId.of("Europe/London")
        assertEquals("+9", offsetBadge(ZoneId.of("Asia/Tokyo"), london, noonUtc))
        assertEquals("-8", offsetBadge(ZoneId.of("America/Los_Angeles"), london, noonUtc))
        assertEquals("+5:30", offsetBadge(ZoneId.of("Asia/Kolkata"), london, noonUtc))
        assertEquals("-3:30", offsetBadge(ZoneId.of("America/St_Johns"), london, noonUtc))
        assertEquals("±0", offsetBadge(london, london, noonUtc))
    }

    @Test
    fun `the time difference never uses an en dash`() {
        assertFalse(offsetBadge(ZoneId.of("America/New_York"), ZoneId.of("UTC"), noonUtc).contains('–'))
    }

    @Test
    fun `a time difference clock refreshes at the next daylight saving change`() {
        // London moves to summer time on 28 Mar 2027 at 01:00 UTC; Tokyo has none.
        val c = ClockConfig(zoneId = "Asia/Tokyo", indicator = DayNightIndicator.OFFSET)
        assertEquals(
            Instant.parse("2027-03-28T01:00:00Z"),
            nextWidgetRefresh(listOf(c), ZoneId.of("Europe/London"), noonUtc),
        )
    }

    @Test
    fun `the earliest change across clocks wins`() {
        val sunMoon = ClockConfig(zoneId = "UTC", indicator = DayNightIndicator.SUN_MOON)
        val dayDate = ClockConfig(zoneId = "UTC", date = DateDisplay.DAY_DATE)
        val next = nextWidgetRefresh(listOf(sunMoon, dayDate), ZoneId.of("UTC"), noonUtc)
        assertEquals(Instant.parse("2026-12-09T18:00:00Z"), next)
    }

    @Test
    fun `clocks that never change on their own need no refresh`() {
        assertNull(nextWidgetRefresh(listOf(ClockConfig(zoneId = "UTC")), ZoneId.of("UTC"), noonUtc))
    }

    @Test
    fun `the sub-dial sits below the centre, clear of the 6 o'clock markers`() {
        val s = subDialFor(200f)!!
        assertEquals(46f, s.offsetDp, 0.01f)
        // Bold's 6 o'clock index starts 62 units out.
        assertTrue(s.offsetDp + s.diameterDp / 2 <= 62f)
        // The hands' centre cap is 8 units; leave it clear.
        assertTrue(s.offsetDp - s.diameterDp / 2 > 8f)
    }

    @Test
    fun `a small clock has no sub-dial`() {
        assertNull(subDialFor(100f))
        assertNotNull(subDialFor(160f))
    }

    @Test
    fun `two-tone icons stand out on their fills`() {
        assertTrue(contrastRatio(DAY_ICON, DAY_FILL) >= 4.5)
        assertTrue(contrastRatio(NIGHT_ICON, NIGHT_FILL) >= 4.5)
    }
}
