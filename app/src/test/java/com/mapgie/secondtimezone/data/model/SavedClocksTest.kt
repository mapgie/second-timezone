package com.mapgie.secondtimezone.data.model

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test
import java.time.Instant
import java.time.ZoneId

class SavedClocksTest {

    private val tokyo = ClockConfig(zoneId = "Asia/Tokyo", label = "Tokyo office")
    private val bengaluru = ClockConfig(zoneId = "Asia/Kolkata", label = "Bengaluru")
    private val lisbon = ClockConfig(zoneId = "Europe/Lisbon", face = ClockFace.DIGITAL)

    private fun keys(): () -> String {
        var n = 0
        return { "saved_${n++}" }
    }

    @Test
    fun `a removed clock is put away at the top`() {
        val before = listOf(SavedClock("old", tokyo, 1_000))
        val after = putAway(before, listOf(bengaluru), nowMillis = 2_000, newKey = keys())
        assertEquals(listOf(bengaluru, tokyo), after.map { it.config })
        assertEquals(2_000L, after.first().savedAtMillis)
    }

    @Test
    fun `putting the same clock away again keeps one copy, moved to the top`() {
        val before = listOf(SavedClock("a", tokyo, 3_000), SavedClock("b", bengaluru, 1_000))
        val after = putAway(before, listOf(bengaluru), nowMillis = 5_000, newKey = keys())
        assertEquals(listOf(bengaluru, tokyo), after.map { it.config })
        assertEquals(5_000L, after.first().savedAtMillis)
    }

    @Test
    fun `two widgets with the same settings removed together are put away once`() {
        val after = putAway(emptyList(), listOf(lisbon, lisbon), nowMillis = 1_000, newKey = keys())
        assertEquals(listOf(lisbon), after.map { it.config })
    }

    @Test
    fun `a changed clock is put away beside the old one, not over it`() {
        val renamed = tokyo.copy(label = "Tokyo")
        val after = putAway(listOf(SavedClock("a", tokyo, 1_000)), listOf(renamed), nowMillis = 2_000, newKey = keys())
        assertEquals(listOf(renamed, tokyo), after.map { it.config })
    }

    @Test
    fun `only the newest twenty put-away clocks are kept`() {
        val zones = listOf("Asia/Tokyo", "Asia/Kolkata", "Europe/Lisbon", "America/New_York", "Australia/Sydney")
        val many = (0 until MAX_SAVED_CLOCKS).map { i ->
            SavedClock("k$i", ClockConfig(zoneId = zones[i % zones.size], label = "Clock $i"), savedAtMillis = i.toLong())
        }
        val after = putAway(many, listOf(bengaluru.copy(label = "New")), nowMillis = 1_000, newKey = keys())
        assertEquals(MAX_SAVED_CLOCKS, after.size)
        assertEquals("New", after.first().config.label)
        // The oldest, put away at 0, is the one forgotten.
        assertEquals(false, after.any { it.key == "k0" })
    }

    @Test
    fun `put-away clocks are listed newest first`() {
        val list = newestFirst(listOf(SavedClock("a", tokyo, 1_000), SavedClock("b", lisbon, 3_000), SavedClock("c", bengaluru, 2_000)))
        assertEquals(listOf("b", "c", "a"), list.map { it.key })
    }

    @Test
    fun `a put-away clock reads back with its settings and when it was put away`() {
        val clock = SavedClock("saved_x", lisbon.copy(label = "Lisbon\nhome"), 1_733_270_400_000)
        assertEquals(clock, SavedClock.decode("saved_x", clock.encode()))
    }

    @Test
    fun `a put-away record without its time reads as the oldest`() {
        val read = SavedClock.decode("k", tokyo.encode())
        assertEquals(tokyo, read?.config)
        assertEquals(0L, read?.savedAtMillis)
    }

    @Test
    fun `a put-away record with no usable timezone is skipped`() {
        assertNull(SavedClock.decode("k", "v=1\nzone=Nowhere/Atlantis\nsavedAt=5"))
    }

    @Test
    fun `a put-away clock named for something else shows its city and how far ahead it is`() {
        val january = Instant.parse("2026-01-15T12:00:00Z")
        assertEquals("Tokyo · 9 hours ahead", putAwayCaption(tokyo, ZoneId.of("Europe/London"), january))
    }

    @Test
    fun `a put-away clock named for its city shows only how far ahead it is`() {
        val january = Instant.parse("2026-01-15T12:00:00Z")
        val plain = ClockConfig(zoneId = "Asia/Kolkata")
        assertEquals("5 h 30 min ahead", putAwayCaption(plain, ZoneId.of("Europe/London"), january))
    }
}
