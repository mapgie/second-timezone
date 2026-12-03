package com.mapgie.secondtimezone.data.model

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.Instant
import java.time.ZoneId

class NightFadeTest {

    private fun utc(time: String) = Instant.parse("2026-12-09T${time}:00Z")

    private val fading = ClockConfig(zoneId = "UTC", fadeToNight = true)
        .withPalette(ClockPalette.PAPER)
        .withNightPalette(ClockPalette.MIDNIGHT)

    @Test
    fun `the face holds its day colours from half past six to half past five`() {
        listOf("06:30", "12:00", "17:29").forEach { assertEquals(it, 1f, daylight("UTC", utc(it)), 0f) }
    }

    @Test
    fun `the face holds its night colours from half past six in the evening to half past five`() {
        listOf("18:30", "23:59", "00:00", "05:29").forEach { assertEquals(it, 0f, daylight("UTC", utc(it)), 0f) }
    }

    @Test
    fun `the fade is judged in the clock's own timezone`() {
        // 12:00 UTC is 21:00 in Tokyo and 04:00 in Los Angeles: night in both.
        assertEquals(1f, daylight("Europe/London", utc("12:00")), 0f)
        assertEquals(0f, daylight("Asia/Tokyo", utc("12:00")), 0f)
        assertEquals(0f, daylight("America/Los_Angeles", utc("12:00")), 0f)
    }

    @Test
    fun `dawn brightens in six even steps over the hour around six`() {
        val steps = listOf("05:30", "05:40", "05:50", "06:00", "06:10", "06:20").map { daylight("UTC", utc(it)) }
        steps.forEachIndexed { k, d -> assertEquals((k + 0.5f) / 6, d, 0.0001f) }
        // Each step holds for its ten minutes.
        assertEquals(daylight("UTC", utc("05:40")), daylight("UTC", utc("05:49")), 0f)
    }

    @Test
    fun `dusk is dawn in reverse`() {
        val dawn = Instant.parse("2026-12-09T05:30:00Z")
        val dusk = Instant.parse("2026-12-09T17:30:00Z")
        (0L until 6L).forEach { k ->
            val morning = daylight("UTC", dawn.plusSeconds(k * 600))
            val evening = daylight("UTC", dusk.plusSeconds(k * 600))
            assertEquals(1f - morning, evening, 0.0001f)
        }
    }

    @Test
    fun `six o'clock is the middle of the fade, neither day nor night`() {
        assertTrue(daylight("UTC", utc("05:59")) < 0.5f)
        assertTrue(daylight("UTC", utc("06:00")) > 0.5f)
        assertTrue(daylight("UTC", utc("17:59")) > 0.5f)
        assertTrue(daylight("UTC", utc("18:00")) < 0.5f)
    }

    @Test
    fun `the clock is redrawn at each ten-minute step of dawn and dusk`() {
        assertEquals(utc("17:30"), nextFadeStep("UTC", utc("12:00")))
        assertEquals(utc("17:40"), nextFadeStep("UTC", utc("17:31")))
        assertEquals(utc("18:30"), nextFadeStep("UTC", utc("18:20")))
        // After the last step of dusk comes the first of tomorrow's dawn.
        assertEquals(Instant.parse("2026-12-10T05:30:00Z"), nextFadeStep("UTC", utc("18:30")))
    }

    @Test
    fun `every step of the fade is a change`() {
        var at = utc("05:00")
        var last = daylight("UTC", at)
        repeat(14) {
            at = nextFadeStep("UTC", at)
            val now = daylight("UTC", at)
            assertTrue("no change at $at", now != last)
            last = now
        }
    }

    @Test
    fun `a fading clock asks for a refresh at the next step`() {
        val next = nextWidgetRefresh(listOf(fading), ZoneId.of("UTC"), utc("17:31"))
        assertEquals(utc("17:40"), next)
    }

    @Test
    fun `a clock that does not fade looks the same all day`() {
        val plain = fading.copy(fadeToNight = false)
        assertEquals(plain, plain.shownAt(utc("23:00")))
        assertEquals(plain, plain.fadedTo(0f))
    }

    @Test
    fun `by day the clock is in its day colours, by night in its night colours`() {
        val day = fading.shownAt(utc("12:00"))
        assertEquals(ClockPalette.PAPER.face, day.faceColor)
        assertEquals(ClockPalette.PAPER.hands, day.handColor)
        val night = fading.shownAt(utc("23:00"))
        assertEquals(ClockPalette.MIDNIGHT.face, night.faceColor)
        assertEquals(ClockPalette.MIDNIGHT.marks, night.markColor)
        assertEquals(ClockPalette.MIDNIGHT.hands, night.handColor)
        assertEquals(ClockPalette.MIDNIGHT.seconds, night.secondColor)
    }

    @Test
    fun `the background keeps the day's opacity at night`() {
        val seeThrough = fading.copy(faceColor = withOpacity(fading.faceColor, 60))
        assertEquals(60, opacityPercent(seeThrough.fadedTo(0f).faceColor))
        assertEquals(60, opacityPercent(seeThrough.fadedTo(0.5f).faceColor))
    }

    @Test
    fun `the time stays readable at every step of the fade between any two presets`() {
        val steps = listOf(1f) + (0 until 6).map { (it + 0.5f) / 6 } + listOf(0f)
        ClockPalette.entries.forEach { day ->
            ClockPalette.entries.forEach { night ->
                val c = ClockConfig(zoneId = "UTC", fadeToNight = true).withPalette(day).withNightPalette(night)
                steps.forEach { d ->
                    val shown = c.fadedTo(d)
                    val ratio = contrastRatio(shown.handColor, shown.faceColor)
                    assertTrue("${day.label} to ${night.label} at $d: %.2f".format(ratio), ratio >= 3.0)
                }
            }
        }
    }

    @Test
    fun `where neither time reads halfway, the background holds back until one does`() {
        // LED's red digits and Paper's dark ones both fade into the grey between.
        val c = ClockConfig(zoneId = "UTC", fadeToNight = true)
            .withPalette(ClockPalette.PAPER).withNightPalette(ClockPalette.LED)
        val d = 2.5f / 6
        val shown = c.fadedTo(d)
        assertTrue(shown.faceColor != blendOklab(c.faceColor, c.nightFaceColor, 1f - d))
        assertTrue(contrastRatio(shown.handColor, shown.faceColor) >= 3.0)
    }

    @Test
    fun `the hands and markings change together, once each way`() {
        val sets = (0 until 6).map { (it + 0.5f) / 6 }.map { fading.fadedTo(it) }
        sets.forEach { shown ->
            val night = shown.handColor == ClockPalette.MIDNIGHT.hands
            assertEquals(if (night) ClockPalette.MIDNIGHT.marks else ClockPalette.PAPER.marks, shown.markColor)
        }
        val switches = sets.zipWithNext().count { (a, b) -> a.handColor != b.handColor }
        assertEquals(1, switches)
    }

    @Test
    fun `a blend starts at one colour and ends at the other`() {
        val a = ClockPalette.PAPER.face
        val b = ClockPalette.MIDNIGHT.face
        assertEquals(a, blendOklab(a, b, 0f))
        assertEquals(b, blendOklab(a, b, 1f))
    }

    @Test
    fun `blending a colour with itself leaves it as it is`() {
        listOf(0xFFF4EFE6.toInt(), 0xFF1C2230.toInt(), 0xFF123456.toInt(), 0xFFC8553D.toInt(), 0xFF808080.toInt())
            .forEach { assertEquals(Integer.toHexString(it), it, blendOklab(it, it, 0.5f)) }
    }

    @Test
    fun `the fade changes lightness in even steps`() {
        val a = ClockPalette.PAPER.face
        val b = ClockPalette.MIDNIGHT.face
        val l = (0..4).map { oklabLightness(blendOklab(a, b, it / 4f)) }
        val gaps = l.zipWithNext { x, y -> x - y }
        gaps.forEach { assertEquals(gaps.first(), it, 0.005) }
    }

    @Test
    fun `halfway between two hues is not darker than either end`() {
        val red = 0xFFFF0000.toInt()
        val green = 0xFF00FF00.toInt()
        val mid = oklabLightness(blendOklab(red, green, 0.5f))
        assertTrue(mid >= minOf(oklabLightness(red), oklabLightness(green)))
    }
}
