package com.mapgie.secondtimezone.data.model

import org.junit.Assert.assertEquals
import org.junit.Test
import java.time.Instant

class PlacedClocksTest {

    private val at = Instant.parse("2026-01-15T12:00:00Z")
    private val tokyo = ClockConfig(zoneId = "Asia/Tokyo")
    private val lisbon = ClockConfig(zoneId = "Europe/Lisbon")
    private val chicago = ClockConfig(zoneId = "America/Chicago")

    @Test
    fun `clocks are listed west to east`() {
        val rows = placedClocks(listOf(1, 2, 3), mapOf(1 to tokyo, 2 to lisbon, 3 to chicago), at)
        assertEquals(listOf(3, 2, 1), rows.map { it.appWidgetId })
    }

    @Test
    fun `clocks in the same timezone are listed by label`() {
        val rows = placedClocks(
            listOf(1, 2),
            mapOf(1 to tokyo.copy(label = "Work"), 2 to tokyo.copy(label = "aunt Mia")),
            at,
        )
        assertEquals(listOf(2, 1), rows.map { it.appWidgetId })
    }

    @Test
    fun `widgets that were never set up go last`() {
        val rows = placedClocks(listOf(9, 1, 5), mapOf(1 to tokyo), at)
        assertEquals(listOf(1, 5, 9), rows.map { it.appWidgetId })
        assertEquals(null, rows[1].config)
    }

    @Test
    fun `settings left behind by removed widgets are not listed`() {
        val rows = placedClocks(listOf(1), mapOf(1 to tokyo, 7 to lisbon), at)
        assertEquals(listOf(1), rows.map { it.appWidgetId })
    }

    @Test
    fun `clocks taken off the board are not listed`() {
        val rows = placedClocks(listOf(1, 2, 5), mapOf(1 to tokyo, 2 to lisbon), at, hidden = setOf(2, 5))
        assertEquals(listOf(1), rows.map { it.appWidgetId })
    }

    @Test
    fun `hiding a widget that is not placed changes nothing`() {
        val rows = placedClocks(listOf(1, 2), mapOf(1 to tokyo, 2 to lisbon), at, hidden = setOf(9))
        assertEquals(listOf(2, 1), rows.map { it.appWidgetId })
    }

    @Test
    fun `one clock on the board takes the whole row`() {
        assertEquals(1, boardColumns(widthDp = 380f, clocks = 1))
    }

    @Test
    fun `two clocks on a phone sit side by side`() {
        assertEquals(2, boardColumns(widthDp = 380f, clocks = 2))
    }

    @Test
    fun `a phone fits two clocks a row however many there are`() {
        assertEquals(2, boardColumns(widthDp = 380f, clocks = 7))
    }

    @Test
    fun `a wide screen fits more clocks a row`() {
        assertEquals(5, boardColumns(widthDp = 800f, clocks = 9))
    }

    @Test
    fun `a narrow screen still shows one clock a row`() {
        assertEquals(1, boardColumns(widthDp = 120f, clocks = 3))
    }

    @Test
    fun `caption leaves out a label the clock already shows`() {
        val here = java.time.ZoneId.of("Europe/Lisbon")
        assertEquals("9 hours ahead", boardCaption(tokyo, here, at))
    }

    @Test
    fun `caption names a clock whose label is hidden`() {
        val here = java.time.ZoneId.of("Europe/Lisbon")
        assertEquals("Tokyo · 9 hours ahead", boardCaption(tokyo.copy(showLabel = false), here, at))
    }

    @Test
    fun `caption adds the city to a custom label`() {
        val here = java.time.ZoneId.of("Europe/Lisbon")
        assertEquals("Tokyo · 9 hours ahead", boardCaption(tokyo.copy(label = "Kenji"), here, at))
        assertEquals("Kenji · Tokyo · 9 hours ahead", boardCaption(tokyo.copy(label = "Kenji", showLabel = false), here, at))
    }
}
