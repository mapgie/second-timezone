package com.mapgie.secondtimezone.data.model

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class DigitalClockTest {

    @Test
    fun `following the phone gives TextClock both patterns and AM-PM only in 12-hour`() {
        assertEquals(DigitalPatterns("h:mm", "HH:mm", "a", ""), digitalPatterns(HourFormat.SYSTEM, showSeconds = false))
    }

    @Test
    fun `a forced 12-hour clock uses the 12-hour pattern in both slots`() {
        assertEquals(DigitalPatterns("h:mm", "h:mm", "a", "a"), digitalPatterns(HourFormat.H12, showSeconds = false))
    }

    @Test
    fun `a forced 24-hour clock uses the 24-hour pattern in both slots and no AM-PM`() {
        assertEquals(DigitalPatterns("HH:mm", "HH:mm", "", ""), digitalPatterns(HourFormat.H24, showSeconds = false))
    }

    @Test
    fun `seconds add to the time pattern`() {
        val p = digitalPatterns(HourFormat.SYSTEM, showSeconds = true)
        assertEquals("h:mm:ss", p.time12)
        assertEquals("HH:mm:ss", p.time24)
    }

    @Test
    fun `whether the hour reads 1 to 12 depends on the setting, then the phone`() {
        assertTrue(HourFormat.SYSTEM.isTwelveHour(phoneIs24Hour = false))
        assertFalse(HourFormat.SYSTEM.isTwelveHour(phoneIs24Hour = true))
        assertTrue(HourFormat.H12.isTwelveHour(phoneIs24Hour = true))
        assertFalse(HourFormat.H24.isTwelveHour(phoneIs24Hour = false))
    }

    @Test
    fun `the widest time fits across the square at every size and setting`() {
        for (size in listOf(80f, 110f, 160f, 240f, 400f)) {
            for (seconds in listOf(false, true)) {
                for (twelve in listOf(false, true)) {
                    for (style in DigitalStyle.entries) {
                        val layout = digitalLayoutFor(size, size, showLabel = true, fontScale = 1.3f, showSeconds = seconds, twelveHour = twelve, style = style)
                        if (layout.timeTextDp <= 6f) continue // floor reached on a tiny widget
                        val width = digitalTimeWidthDp(layout, seconds, twelve, style)
                        assertTrue("size=$size seconds=$seconds 12h=$twelve $style", width <= layout.boxDp * 0.8f + 0.01f)
                    }
                }
            }
        }
    }

    @Test
    fun `seconds and AM-PM make the time smaller, never larger`() {
        fun time(seconds: Boolean, twelve: Boolean) =
            digitalLayoutFor(200f, 200f, false, 1f, seconds, twelve).timeTextDp
        assertTrue(time(true, false) < time(false, false))
        assertTrue(time(false, true) < time(false, false))
    }

    @Test
    fun `stacked digits put hours over minutes, with leading zeros and no seconds`() {
        val p = digitalPatterns(HourFormat.SYSTEM, showSeconds = true, style = DigitalStyle.STACKED)
        assertEquals("hh\nmm", p.time12)
        assertEquals("HH\nmm", p.time24)
        assertFalse(ClockConfig(zoneId = "UTC", face = ClockFace.DIGITAL, digitalStyle = DigitalStyle.STACKED, showSeconds = true).secondsShown)
    }

    @Test
    fun `stacked digits, date and label fit inside the square`() {
        for (size in listOf(110f, 160f, 240f, 400f)) {
            val layout = digitalLayoutFor(size, size, false, 1f, false, twelveHour = false, style = DigitalStyle.STACKED)
            val label = faceLabelFor(layout)
            val height = digitalTimeHeightDp(layout, DigitalStyle.STACKED) + 2f + layout.dateTextDp +
                (label?.let { it.textDp + it.offsetDp } ?: 0f)
            assertTrue("size=$size", height <= layout.boxDp * 0.85f)
        }
    }

    @Test
    fun `wider typefaces get smaller digits`() {
        fun time(style: DigitalStyle) = digitalLayoutFor(200f, 200f, false, 1f, false, false, style).timeTextDp
        assertTrue(time(DigitalStyle.MONO) < time(DigitalStyle.CLEAN))
        assertTrue(time(DigitalStyle.CONDENSED) >= time(DigitalStyle.CLEAN))
    }

    @Test
    fun `the time never grows past a third of the square`() {
        val layout = digitalLayoutFor(1000f, 1000f, false, 1f, showSeconds = false, twelveHour = false)
        assertTrue(layout.timeTextDp <= layout.boxDp * 0.32f + 0.01f)
    }

    @Test
    fun `the digital square matches the dial size used by the date window`() {
        val digital = digitalLayoutFor(180f, 300f, true, 1f, false, false)
        assertEquals(dialSizeFor(180f, 300f, true, 1f), digital.boxDp, 0.001f)
    }

    @Test
    fun `a digital clock's hour format survives storage`() {
        val config = ClockConfig(zoneId = "Asia/Tokyo", face = ClockFace.DIGITAL, hourFormat = HourFormat.H24)
        assertEquals(config, ClockConfig.decode(config.encode()))
    }

    @Test
    fun `older records without an hour format follow the phone`() {
        assertEquals(HourFormat.SYSTEM, ClockConfig.decode("zone=Asia/Tokyo")?.hourFormat)
    }

    @Test
    fun `unlit segments cover every digit a 24-hour time can light`() {
        for (seconds in listOf(false, true)) {
            val p = digitalPatterns(HourFormat.H24, seconds, DigitalStyle.LCD)
            val widest = p.time24.replace("H", "8").replace("m", "8").replace("s", "8")
            assertEquals(widest, segmentGhost(seconds, twelveHour = false))
        }
    }

    @Test
    fun `a 12-hour display has a half digit that can only show 1`() {
        assertEquals("18:88", segmentGhost(showSeconds = false, twelveHour = true))
        assertEquals("18:88:88", segmentGhost(showSeconds = true, twelveHour = true))
    }

    @Test
    fun `unlit segments are as wide as the widest time they sit behind`() {
        for (seconds in listOf(false, true)) {
            for (twelve in listOf(false, true)) {
                val format = if (twelve) HourFormat.H12 else HourFormat.H24
                val pattern = digitalPatterns(format, seconds, DigitalStyle.LED).time12
                // The widest time has a two-digit hour ("12:00" or "23:00").
                val widest = pattern.replace("HH", "88").replace("h", "88")
                assertEquals(widest.length, segmentGhost(seconds, twelve).length)
            }
        }
    }

    @Test
    fun `unlit segments are a faint copy of the time colour`() {
        val ghost = ghostColor(0xFF1B2316.toInt(), 0.10f)
        assertEquals(0x1B2316, ghost and 0x00FFFFFF)
        assertEquals(Math.round(255 * 0.10f), ghost ushr 24)
    }

    @Test
    fun `both segment styles show their unlit segments and no other style does`() {
        assertEquals(listOf(DigitalStyle.LCD, DigitalStyle.LED), DigitalStyle.entries.filter { it.ghost })
        assertEquals(DigitalStyle.entries.filter { it.segment }, DigitalStyle.entries.filter { it.ghost })
    }
}
