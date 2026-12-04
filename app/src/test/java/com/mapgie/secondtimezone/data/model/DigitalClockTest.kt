package com.mapgie.secondtimezone.data.model

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.Instant
import java.time.LocalTime
import java.time.ZoneId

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

    // Widget sizes (dp) from a small square up to a wide 4x1 and a large tablet widget.
    private val sizes = listOf(80f to 80f, 110f to 110f, 160f to 160f, 250f to 110f, 320f to 75f, 400f to 400f, 600f to 200f)

    @Test
    fun `the panel fits inside the widget at every size and setting`() {
        for ((w, h) in sizes) {
            for (seconds in listOf(false, true)) {
                for (twelve in listOf(false, true)) {
                    for (style in DigitalStyle.entries) {
                        for (pill in listOf(false, true)) {
                            val l = digitalLayoutFor(w, h, showLabel = true, fontScale = 1.3f, showSeconds = seconds, twelveHour = twelve, style = style, faceLabel = true, pill = pill)
                            if (l.timeTextDp <= 6f) continue // floor reached on a tiny widget
                            val label = labelRowHeightDp(1.3f)
                            val what = "${w}x$h seconds=$seconds 12h=$twelve $style pill=$pill"
                            assertTrue(what, l.panelWidthDp <= w - 12f + 0.01f)
                            assertTrue(what, l.panelHeightDp <= h - 12f - label + 0.01f)
                        }
                    }
                }
            }
        }
    }

    @Test
    fun `the time and AM-PM fit across the panel with room at the sides`() {
        for ((w, h) in sizes) {
            for (twelve in listOf(false, true)) {
                for (style in DigitalStyle.entries) {
                    val l = digitalLayoutFor(w, h, false, 1f, showSeconds = true, twelveHour = twelve, style = style)
                    val time = digitalTimeWidthDp(l, true, twelve, style)
                    assertTrue("${w}x$h $style", time + 2 * 5f <= l.panelWidthDp + 0.01f)
                }
            }
        }
    }

    @Test
    fun `the time, date and label fit down the panel`() {
        for ((w, h) in sizes) {
            for (style in DigitalStyle.entries) {
                val l = digitalLayoutFor(w, h, false, 1f, false, twelveHour = false, style = style, faceLabel = true)
                val label = faceLabelFor(l)
                val beside = l.arrangement == DigitalArrangement.SIDES
                val content = digitalTimeHeightDp(l, style) + (if (beside) 0f else 2f + l.dateTextDp * 1.3f) +
                    (label?.let { it.textDp * 1.3f + it.offsetDp } ?: 0f)
                assertTrue("${w}x$h $style", content + 2 * 5f <= l.panelHeightDp + 0.01f)
            }
        }
    }

    private val everything = DigitalExtras(weekday = true, date = true, indicator = true)

    @Test
    fun `a wide, short widget puts the weekday and AM-PM beside the time`() {
        val l = digitalLayoutFor(330f, 80f, false, 1f, false, twelveHour = true, style = DigitalStyle.LCD, extras = everything)
        assertEquals(DigitalArrangement.SIDES, l.arrangement)
    }

    @Test
    fun `a square widget keeps the date under the time`() {
        val l = digitalLayoutFor(160f, 160f, false, 1f, false, twelveHour = true, style = DigitalStyle.LCD, extras = everything)
        assertEquals(DigitalArrangement.BELOW, l.arrangement)
    }

    @Test
    fun `with nothing to go beside it, the time stands alone`() {
        val l = digitalLayoutFor(330f, 80f, false, 1f, false, twelveHour = false, style = DigitalStyle.LED, extras = DigitalExtras())
        assertEquals(DigitalArrangement.BELOW, l.arrangement)
    }

    @Test
    fun `the side columns and the digits fit across the panel`() {
        for ((w, h) in sizes) {
            for (style in DigitalStyle.entries) {
                val l = digitalLayoutFor(w, h, false, 1f, false, twelveHour = true, style = style, extras = everything)
                if (l.arrangement != DigitalArrangement.SIDES || l.timeTextDp <= 6f) continue
                val digits = l.timeTextDp * timeWidthEm(false, style)
                val columns = l.sideTextDp * (2.4f + 3.8f) + 2 * l.sideGapDp
                assertTrue("${w}x$h $style", digits + columns + 2 * 5f <= l.panelWidthDp + 0.01f)
                // Two lines of side text stand beside the digits without making the panel taller.
                assertTrue("${w}x$h $style", 2 * l.sideTextDp * 1.3f <= l.panelHeightDp)
            }
        }
    }

    @Test
    fun `a one-line time sits on a landscape panel, not a square`() {
        for (style in DigitalStyle.entries.filter { !it.stacked }) {
            val l = digitalLayoutFor(160f, 160f, false, 1f, false, false, style)
            assertTrue("$style", l.panelHeightDp < l.panelWidthDp * 0.7f)
        }
    }

    @Test
    fun `the digits take most of the panel's height`() {
        val l = digitalLayoutFor(320f, 75f, false, 1f, false, false, DigitalStyle.LED, extras = DigitalExtras())
        assertTrue(digitalTimeHeightDp(l, DigitalStyle.LED) >= l.panelHeightDp * 0.6f)
    }

    @Test
    fun `a wide widget gets bigger digits than a square one of the same height`() {
        val square = digitalLayoutFor(110f, 110f, false, 1f, false, false, DigitalStyle.LCD)
        val wide = digitalLayoutFor(320f, 110f, false, 1f, false, false, DigitalStyle.LCD)
        assertTrue(wide.timeTextDp > square.timeTextDp * 1.5f)
    }

    @Test
    fun `a pill panel keeps the time clear of its round ends`() {
        val plain = digitalLayoutFor(400f, 400f, false, 1f, false, false)
        val pill = digitalLayoutFor(400f, 400f, false, 1f, false, false, pill = true)
        assertEquals(pill.panelHeightDp / 2, pill.cornerDp, 0.01f)
        val room = (pill.panelWidthDp - digitalTimeWidthDp(pill, false, false)) / 2
        assertTrue(room >= pill.panelHeightDp * 0.28f)
        assertTrue(plain.cornerDp < plain.panelHeightDp / 2)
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
        assertFalse(ClockConfig(zoneId = "UTC", face = ClockFace.STACKED, showSeconds = true).secondsShown)
    }

    @Test
    fun `wider typefaces get smaller digits`() {
        fun time(style: DigitalStyle) = digitalLayoutFor(200f, 200f, false, 1f, false, false, style).timeTextDp
        assertTrue(time(DigitalStyle.MONO) < time(DigitalStyle.CLEAN))
        assertTrue(time(DigitalStyle.CONDENSED) >= time(DigitalStyle.CLEAN))
    }

    @Test
    fun `the digits stop growing on a very large widget`() {
        val layout = digitalLayoutFor(2000f, 2000f, false, 1f, showSeconds = false, twelveHour = false)
        assertEquals(110f, layout.timeTextDp, 0.01f)
    }

    @Test
    fun `a clock's own settings shape its panel`() {
        val base = ClockConfig(zoneId = "UTC", face = ClockFace.DIGITAL, date = DateDisplay.NONE)
        val bare = digitalLayoutFor(base, 160f, 160f, 1f, false)
        val dated = digitalLayoutFor(base.copy(date = DateDisplay.DATE), 160f, 160f, 1f, false)
        val pill = digitalLayoutFor(base.copy(shape = DialShape.CIRCLE), 160f, 160f, 1f, false)
        assertTrue(dated.panelHeightDp > bare.panelHeightDp)
        assertEquals(pill.panelHeightDp / 2, pill.cornerDp, 0.01f)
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

    @Test
    fun `on the digital face the circle background is called a pill`() {
        assertEquals("Pill", DialShape.CIRCLE.labelFor(ClockFace.DIGITAL))
        assertEquals("Circle", DialShape.CIRCLE.labelFor(ClockFace.ANALOGUE))
        assertEquals("Rounded", DialShape.ROUNDED.labelFor(ClockFace.DIGITAL))
    }

    private fun at(time: String) = LocalTime.parse(time)

    @Test
    fun `only the LCD and LED faces are redrawn by the app every minute`() {
        val redrawn = ClockFace.entries.filter { ClockConfig(zoneId = "UTC", face = it).redrawnEveryMinute }
        assertEquals(listOf(ClockFace.LCD, ClockFace.LED), redrawn)
    }

    @Test
    fun `an LCD or LED clock shows no seconds`() {
        listOf(ClockFace.LCD, ClockFace.LED).forEach { face ->
            assertFalse(ClockConfig(zoneId = "UTC", face = face, showSeconds = true).secondsShown)
        }
        assertTrue(ClockConfig(zoneId = "UTC", face = ClockFace.DIGITAL, showSeconds = true).secondsShown)
    }

    @Test
    fun `without leave to redraw, an LCD or LED clock shows the time in the phone's font, colours kept`() {
        val lcd = ClockConfig(zoneId = "Asia/Tokyo", face = ClockFace.LCD, showSeconds = true)
            .withPalette(ClockPalette.LCD)
        val shown = lcd.withoutRedraw()
        assertEquals(ClockFace.DIGITAL, shown.face)
        assertEquals(DigitalStyle.CLEAN, shown.digits)
        assertFalse(shown.secondsShown)
        assertFalse(shown.redrawnEveryMinute)
        assertEquals(ClockPalette.LCD, shown.matchingPalette)
        assertEquals(lcd.zoneId, shown.zoneId)
    }

    @Test
    fun `any other clock looks the same without leave to redraw`() {
        ClockFace.entries.filter { it != ClockFace.LCD && it != ClockFace.LED }.forEach { face ->
            val c = ClockConfig(zoneId = "UTC", face = face, digitalStyle = DigitalStyle.MONO, showSeconds = true)
            assertEquals(c, c.withoutRedraw())
        }
    }

    @Test
    fun `a 24-hour segment clock lights every place, with a leading zero`() {
        assertEquals(listOf(0, 9, 4, 1), segmentDigits(at("09:41"), twelveHour = false))
        assertEquals(listOf(2, 1, 0, 5), segmentDigits(at("21:05"), twelveHour = false))
        assertEquals(listOf(0, 0, 0, 0), segmentDigits(at("00:00"), twelveHour = false))
    }

    @Test
    fun `a 12-hour segment clock leaves its first place dark before 10 o'clock`() {
        assertEquals(listOf(null, 9, 4, 1), segmentDigits(at("09:41"), twelveHour = true))
        assertEquals(listOf(null, 9, 4, 1), segmentDigits(at("21:41"), twelveHour = true))
        assertEquals(listOf(1, 0, 0, 5), segmentDigits(at("10:05"), twelveHour = true))
    }

    @Test
    fun `a 12-hour segment clock shows midnight and noon as 12`() {
        assertEquals(listOf(1, 2, 3, 0), segmentDigits(at("00:30"), twelveHour = true))
        assertEquals(listOf(1, 2, 0, 0), segmentDigits(at("12:00"), twelveHour = true))
    }

    @Test
    fun `a 12-hour first place only ever lights a 1, which is all its unlit segments cover`() {
        val firsts = (0 until 24 * 60).map { segmentDigits(LocalTime.of(it / 60, it % 60), twelveHour = true).first() }
        assertEquals(setOf(null, 1), firsts.toSet())
        assertEquals(1, segmentGhostDigits(twelveHour = true).first())
    }

    @Test
    fun `the widget's unlit digits match the ones the preview writes`() {
        for (twelve in listOf(false, true)) {
            val (a, b, c, d) = segmentGhostDigits(twelve)
            assertEquals(segmentGhost(showSeconds = false, twelveHour = twelve), "$a$b:$c$d")
        }
    }

    @Test
    fun `a screen reader hears the time as the segment clock shows it`() {
        assertEquals("9:41", segmentTimeText(at("21:41"), twelveHour = true))
        assertEquals("21:41", segmentTimeText(at("21:41"), twelveHour = false))
        assertEquals("09:41", segmentTimeText(at("09:41"), twelveHour = false))
    }

    @Test
    fun `the redraw lands at the start of the next minute`() {
        assertEquals(Instant.parse("2026-12-09T12:01:00Z"), nextMinute(Instant.parse("2026-12-09T12:00:36.500Z")))
        // Exactly on the minute, the next redraw is the following one.
        assertEquals(Instant.parse("2026-12-09T12:02:00Z"), nextMinute(Instant.parse("2026-12-09T12:01:00Z")))
    }

    @Test
    fun `the minute turns at the same moment in every timezone`() {
        val now = Instant.parse("2026-12-09T12:00:36Z")
        ZoneId.getAvailableZoneIds().forEach { id ->
            val turn = nextMinute(now).atZone(ZoneId.of(id))
            assertEquals(id, 0, turn.second)
        }
    }

    @Test
    fun `an LCD or LED clock waiting for alarms keeps the line under it for the prompt`() {
        listOf(
            ClockConfig(zoneId = "UTC", face = ClockFace.LCD, showLabel = false),
            ClockConfig(zoneId = "UTC", face = ClockFace.LED, labelPlacement = LabelPlacement.ON_FACE),
        ).forEach { c ->
            val asking = c.askingForRedraw()
            assertTrue(asking.labelBelow)
            assertFalse(asking.labelOnFace)
            assertEquals(ClockFace.DIGITAL, asking.face)
        }
    }

    @Test
    fun `on a short widget the prompt takes room under the clock, so the digits shrink to make it`() {
        val lcd = ClockConfig(zoneId = "UTC", face = ClockFace.LCD, showLabel = false, date = DateDisplay.NONE)
        val plain = digitalLayoutFor(lcd.withoutRedraw(), 300f, 90f, 1f, false)
        val asking = digitalLayoutFor(lcd.askingForRedraw(), 300f, 90f, 1f, false)
        assertTrue(asking.timeTextDp < plain.timeTextDp)
    }

    @Test
    fun `a clock that needs no alarms is never asked about them`() {
        ClockFace.entries.filter { it != ClockFace.LCD && it != ClockFace.LED }.forEach { face ->
            val c = ClockConfig(zoneId = "UTC", face = face, showLabel = false)
            assertEquals(c, c.askingForRedraw())
        }
    }
}
