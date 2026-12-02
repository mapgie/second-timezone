package com.mapgie.secondtimezone.data.model

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.Instant
import java.time.ZoneId

class TimeZonesTest {

    // Mid-January and mid-July, so daylight saving is settled either way.
    private val january = Instant.parse("2026-01-15T12:00:00Z")
    private val july = Instant.parse("2026-07-15T12:00:00Z")

    private val catalog = zoneCatalog(january)

    @Test
    fun `only real places are offered, not aliases or technical ids`() {
        assertTrue(isPlaceZone("Europe/Lisbon"))
        assertTrue(isPlaceZone("America/Argentina/Salta"))
        listOf("UTC", "US/Eastern", "Etc/GMT+3", "EST5EDT", "SystemV/AST4", "Japan").forEach {
            assertFalse(it, isPlaceZone(it))
        }
        assertTrue(catalog.none { it.id.startsWith("Etc/") || it.id.startsWith("US/") })
    }

    @Test
    fun `plain UTC is offered and found by searching utc`() {
        val utc = catalog.single { it.id == "UTC" }
        assertEquals("UTC", utc.city)
        assertEquals("", utc.region)
        assertTrue(searchZones(catalog, "utc").any { it.id == "UTC" })
    }

    @Test
    fun `a UTC clock is a valid stored timezone`() {
        assertEquals("UTC", ClockConfig.decode(ClockConfig(zoneId = "UTC").encode())?.displayLabel)
    }

    @Test
    fun `city names drop the region and underscores`() {
        assertEquals("Buenos Aires", cityName("America/Argentina/Buenos_Aires"))
        assertEquals("America / Argentina", regionName("America/Argentina/Buenos_Aires"))
        assertEquals("UTC", cityName("UTC"))
    }

    @Test
    fun `offsets read as UTC plus or minus hours and minutes`() {
        assertEquals("UTC", formatUtcOffset(0))
        assertEquals("UTC+1", formatUtcOffset(3600))
        assertEquals("UTC-3:30", formatUtcOffset(-(3 * 3600 + 1800)))
        assertEquals("UTC+5:45", formatUtcOffset(5 * 3600 + 45 * 60))
    }

    @Test
    fun `the list runs west to east`() {
        val offsets = catalog.map { it.offsetSeconds }
        assertEquals(offsets.sorted(), offsets)
    }

    @Test
    fun `search ignores case, underscores and accents`() {
        assertEquals("America/New_York", searchZones(catalog, "new york").first().id)
        assertEquals("America/Sao_Paulo", searchZones(catalog, "São Paulo").first().id)
        assertEquals("Asia/Tokyo", searchZones(catalog, "TOKYO").first().id)
    }

    @Test
    fun `search matches regions too`() {
        assertTrue(searchZones(catalog, "argentina").all { it.id.startsWith("America/Argentina/") })
    }

    @Test
    fun `cities starting with the query come before other matches`() {
        val results = searchZones(catalog, "lon")
        assertEquals("Europe/London", results.first().id)
    }

    @Test
    fun `typing an offset lists the zones at that offset`() {
        val india = searchZones(catalog, "+5:30")
        assertTrue(india.any { it.id == "Asia/Kolkata" })
        assertTrue(india.all { it.offsetSeconds == 19800 })
        assertTrue(searchZones(catalog, "utc-3").any { it.id == "America/Sao_Paulo" })
        assertTrue(searchZones(catalog, "gmt").any { it.id == "Europe/London" })
    }

    @Test
    fun `an empty query lists everything`() {
        assertEquals(catalog, searchZones(catalog, "  "))
    }

    @Test
    fun `the difference from here is said in words`() {
        val lisbon = ZoneId.of("Europe/Lisbon")
        assertEquals("Same time as here", relativeOffsetLabel(lisbon, lisbon, january))
        assertEquals("9 hours ahead", relativeOffsetLabel(ZoneId.of("Asia/Tokyo"), lisbon, january))
        assertEquals("1 hour behind", relativeOffsetLabel(lisbon, ZoneId.of("Europe/Paris"), january))
        assertEquals("5 h 30 min ahead", relativeOffsetLabel(ZoneId.of("Asia/Kolkata"), lisbon, january))
        assertEquals("15 min ahead", relativeOffsetLabel(ZoneId.of("Asia/Kathmandu"), ZoneId.of("Asia/Kolkata"), january))
    }

    @Test
    fun `the difference follows daylight saving`() {
        val london = ZoneId.of("Europe/London")
        val newYork = ZoneId.of("America/New_York")
        assertEquals("5 hours behind", relativeOffsetLabel(newYork, london, january))
        assertEquals("5 hours behind", relativeOffsetLabel(newYork, london, july))
        val brisbane = ZoneId.of("Australia/Brisbane")
        assertEquals("10 hours ahead", relativeOffsetLabel(brisbane, london, january))
        assertEquals("9 hours ahead", relativeOffsetLabel(brisbane, london, july))
    }

    @Test
    fun `unknown timezone ids are rejected`() {
        assertTrue(isKnownZone("Asia/Tokyo"))
        assertFalse(isKnownZone("Atlantis/Lost_City"))
        assertFalse(isKnownZone("not a zone"))
    }
}
