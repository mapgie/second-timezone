package com.mapgie.secondtimezone.data.model

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.Instant

class WeekdayTest {

    // Sunday 6 Dec 2026, 12:00 UTC.
    private val sundayNoonUtc = Instant.parse("2026-12-06T12:00:00Z")

    @Test
    fun `sunday is judged in the clock's own timezone`() {
        assertTrue(isSunday("Europe/London", sundayNoonUtc))
        // Already Monday 01:00 in Auckland (UTC+13).
        assertFalse(isSunday("Pacific/Auckland", sundayNoonUtc))
    }

    @Test
    fun `on a sunday the next change is the coming midnight`() {
        assertEquals(Instant.parse("2026-12-07T00:00:00Z"), nextSundayChange(listOf("Europe/London"), sundayNoonUtc))
    }

    @Test
    fun `midweek the next change is the start of sunday`() {
        val wednesday = Instant.parse("2026-12-09T15:00:00Z")
        assertEquals(Instant.parse("2026-12-13T00:00:00Z"), nextSundayChange(listOf("UTC"), wednesday))
    }

    @Test
    fun `with several clocks the earliest change wins`() {
        val wednesday = Instant.parse("2026-12-09T15:00:00Z")
        // Sunday starts in Tokyo (UTC+9) at 15:00 UTC on Saturday.
        assertEquals(
            Instant.parse("2026-12-12T15:00:00Z"),
            nextSundayChange(listOf("Europe/London", "Asia/Tokyo"), wednesday),
        )
    }

    @Test
    fun `no day-date clocks means nothing to schedule`() {
        assertNull(nextSundayChange(emptyList(), sundayNoonUtc))
    }

    @Test
    fun `sunday red stays readable on every preset background`() {
        ClockPalette.entries.forEach { p ->
            assertTrue(p.label, contrastRatio(sundayRed(p.face), p.face) >= 3.0)
        }
    }
}
