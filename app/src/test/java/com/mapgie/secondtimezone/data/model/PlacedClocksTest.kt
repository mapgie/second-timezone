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
}
