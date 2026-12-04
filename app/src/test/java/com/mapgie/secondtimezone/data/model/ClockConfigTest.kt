package com.mapgie.secondtimezone.data.model

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class ClockConfigTest {

    private val tokyo = ClockConfig(zoneId = "Asia/Tokyo")

    @Test
    fun `stored settings read back unchanged`() {
        val config = ClockConfig(
            zoneId = "America/Argentina/Buenos_Aires",
            label = "Mum",
            showLabel = false,
            marks = DialMarks.MINUTE_NUMERALS,
            hands = HandStyle.ORBIT,
            rim = DialRim.BAND,
            rimColor = 0xFFC0C0C0.toInt(),
            timeInDigits = TimeInDigits.PHONE,
            miniFillColor = 0xFF102030.toInt(),
            miniTextColor = 0xFFFFFFFF.toInt(),
            shape = DialShape.ROUNDED,
            faceColor = 0x80123456.toInt(),
            markColor = 0xFFABCDEF.toInt(),
            handColor = 0xFF000000.toInt(),
            secondColor = 0xFFFF0000.toInt(),
            showSeconds = true,
        )
        assertEquals(config, ClockConfig.decode(config.encode()))
    }

    @Test
    fun `a label with line breaks, backslashes and equals signs survives storage`() {
        val config = tokyo.copy(label = "a\\b\nc=d\\n")
        assertEquals(config, ClockConfig.decode(config.encode()))
    }

    @Test
    fun `missing or unreadable fields fall back to defaults`() {
        val decoded = ClockConfig.decode("zone=Europe/Lisbon\nface=sundial\nhandColor=blue")
        assertEquals(ClockConfig(zoneId = "Europe/Lisbon"), decoded)
    }

    @Test
    fun `a record with no known timezone gives no clock`() {
        assertNull(ClockConfig.decode(null))
        assertNull(ClockConfig.decode(""))
        assertNull(ClockConfig.decode("label=Home"))
        assertNull(ClockConfig.decode("zone=Atlantis/Lost_City"))
    }

    @Test
    fun `a blank label shows the city name`() {
        assertEquals("Tokyo", tokyo.displayLabel)
        assertEquals("Tokyo", tokyo.copy(label = "   ").displayLabel)
        assertEquals("New York", ClockConfig(zoneId = "America/New_York").displayLabel)
    }

    @Test
    fun `a typed label replaces the city name, trimmed`() {
        assertEquals("Office", tokyo.copy(label = "  Office ").displayLabel)
    }

    @Test
    fun `every preset keeps hands and markings readable on its dial`() {
        ClockPalette.entries.forEach { p ->
            assertTrue("${p.label} hands", contrastRatio(p.hands, p.face) >= 4.5)
            assertTrue("${p.label} marks", contrastRatio(p.marks, p.face) >= 4.5)
            assertTrue("${p.label} second hand", contrastRatio(p.seconds, p.face) >= 3.0)
        }
    }

    @Test
    fun `colours set from a preset are recognised as that preset`() {
        assertEquals(ClockPalette.OCEAN, tokyo.withPalette(ClockPalette.OCEAN).matchingPalette)
    }

    @Test
    fun `a preset is still recognised after its background is made see-through`() {
        val ocean = tokyo.withPalette(ClockPalette.OCEAN)
        assertEquals(ClockPalette.OCEAN, ocean.copy(faceColor = withOpacity(ocean.faceColor, 60)).matchingPalette)
    }

    @Test
    fun `night colours set from a preset are recognised as that preset`() {
        assertEquals(ClockPalette.NOIR, tokyo.withNightPalette(ClockPalette.NOIR).matchingNightPalette)
        assertNull(tokyo.withNightPalette(ClockPalette.NOIR).copy(nightHandColor = 0xFF00FF00.toInt()).matchingNightPalette)
    }

    @Test
    fun `a new clock fades to the midnight colours when the fade is turned on`() {
        assertFalse(tokyo.fadeToNight)
        assertEquals(ClockPalette.MIDNIGHT, tokyo.matchingNightPalette)
    }

    @Test
    fun `the fade and the night colours survive a round trip`() {
        val c = tokyo.copy(fadeToNight = true).withNightPalette(ClockPalette.OCEAN).copy(nightSecondColor = 0xFF00FF00.toInt())
        assertEquals(c, ClockConfig.decode(c.encode()))
    }

    @Test
    fun `a record from before the fade does not fade`() {
        val c = ClockConfig.decode("zone=UTC\nindicator=sunmoon")!!
        assertFalse(c.fadeToNight)
        assertEquals(ClockPalette.MIDNIGHT, c.matchingNightPalette)
    }

    @Test
    fun `the old day and night colours become the fade, keeping the sun and moon`() {
        val c = ClockConfig.decode("zone=UTC\nindicator=twotone")!!
        assertTrue(c.fadeToNight)
        assertEquals(DayNightIndicator.SUN_MOON, c.indicator)
    }

    @Test
    fun `day and night backgrounds alike in lightness are flagged`() {
        assertTrue(tokyo.withPalette(ClockPalette.PAPER).withNightPalette(ClockPalette.SAGE).dayAndNightAlike)
        assertTrue(tokyo.withPalette(ClockPalette.OCEAN).withNightPalette(ClockPalette.MIDNIGHT).dayAndNightAlike)
        assertFalse(tokyo.withPalette(ClockPalette.PAPER).withNightPalette(ClockPalette.MIDNIGHT).dayAndNightAlike)
    }

    @Test
    fun `Stacked, LCD and LED are faces, each with its own digits`() {
        assertEquals(DigitalStyle.STACKED, tokyo.copy(face = ClockFace.STACKED).digits)
        assertEquals(DigitalStyle.LCD, tokyo.copy(face = ClockFace.LCD, digitalStyle = DigitalStyle.SERIF).digits)
        assertEquals(DigitalStyle.LED, tokyo.copy(face = ClockFace.LED).digits)
        assertTrue(listOf(ClockFace.STACKED, ClockFace.LCD, ClockFace.LED).all { it.isDigital })
    }

    @Test
    fun `the Digital face draws in the font picked for it`() {
        assertEquals(DigitalStyle.SERIF, tokyo.copy(face = ClockFace.DIGITAL, digitalStyle = DigitalStyle.SERIF).digits)
    }

    @Test
    fun `the Digital face's fonts leave out the looks that are faces`() {
        assertEquals(listOf("clean", "thin", "bold", "condensed", "serif", "mono"), DigitalStyle.fonts.map { it.id })
    }

    @Test
    fun `a Digital clock in the LCD style becomes the LCD face`() {
        val c = ClockConfig.decode("zone=UTC\nface=digital\ndate=date\ndigitalStyle=lcd")!!
        assertEquals(ClockFace.LCD, c.face)
        assertEquals(DigitalStyle.LCD, c.digits)
        // Going back to Digital later starts from the default font.
        assertEquals(DigitalStyle.CLEAN, c.digitalStyle)
        assertEquals(DateDisplay.DATE, c.date)
    }

    @Test
    fun `Digital clocks in the Stacked and LED styles become those faces`() {
        assertEquals(ClockFace.STACKED, ClockConfig.decode("zone=UTC\nface=digital\ndigitalStyle=stacked")!!.face)
        assertEquals(ClockFace.LED, ClockConfig.decode("zone=UTC\nface=digital\ndigitalStyle=led")!!.face)
        assertEquals(ClockFace.DIGITAL, ClockConfig.decode("zone=UTC\nface=digital\ndigitalStyle=mono")!!.face)
    }

    @Test
    fun `the new faces survive a round trip`() {
        listOf(ClockFace.STACKED, ClockFace.LCD, ClockFace.LED).forEach { face ->
            val c = tokyo.copy(face = face, digitalStyle = DigitalStyle.THIN)
            assertEquals(c, ClockConfig.decode(c.encode()))
        }
    }

    @Test
    fun `a hand-picked colour no longer matches any preset`() {
        assertNull(tokyo.withPalette(ClockPalette.OCEAN).copy(handColor = 0xFF00FF00.toInt()).matchingPalette)
    }

    @Test
    fun `hands close in colour to the dial are flagged as hard to see`() {
        val grey = tokyo.copy(faceColor = 0xFF808080.toInt(), handColor = 0xFF909090.toInt())
        assertTrue(grey.handsHardToSee)
    }

    @Test
    fun `contrast is not flagged when the dial has no background`() {
        val grey = tokyo.copy(shape = DialShape.NONE, faceColor = 0xFF808080.toInt(), handColor = 0xFF909090.toInt())
        assertFalse(grey.handsHardToSee)
    }

    @Test
    fun `background opacity converts to and from percent without drift`() {
        (0..100).forEach { p -> assertEquals(p, opacityPercent(withOpacity(0xFF123456.toInt(), p))) }
        assertEquals(0x123456, withOpacity(0xFF123456.toInt(), 40) and 0xFFFFFF)
    }

    @Test
    fun `contrast ratio spans 1 to 21`() {
        assertEquals(21.0, contrastRatio(0xFF000000.toInt(), 0xFFFFFFFF.toInt()), 0.01)
        assertEquals(1.0, contrastRatio(0xFF777777.toInt(), 0xFF777777.toInt()), 0.0001)
    }

    @Test
    fun `face, part and shape ids are stable for storage`() {
        assertEquals(
            listOf("analogue", "digital", "stacked", "lcd", "led"),
            ClockFace.entries.map { it.id },
        )
        // Also the drawables' names: tools/generate_clock_faces.py uses the same ids.
        assertEquals(
            listOf("none", "dots", "fives", "batons", "minutes", "railway", "quarters", "numerals",
                "minutenumerals", "pilot", "chronograph"),
            DialMarks.entries.map { it.id },
        )
        assertEquals(
            listOf("rounded", "tapered", "block", "slender", "baton", "sword", "skeleton", "paddle",
                "squiggle", "pointers", "orbit"),
            HandStyle.entries.map { it.id },
        )
        assertEquals(listOf("none", "line", "band"), DialRim.entries.map { it.id })
        assertEquals(listOf("circle", "rounded", "none"), DialShape.entries.map { it.id })
        assertNotNull(ClockFace.fromId("analogue"))
    }

    @Test
    fun `any analogue face can have a date window, the digital face has a date line instead`() {
        ClockFace.entries.filterNot { it.isDigital }.forEach { face ->
            assertTrue(ClockConfig(zoneId = "UTC", face = face, date = DateDisplay.DATE).hasDateWindow)
            assertFalse(ClockConfig(zoneId = "UTC", face = face).hasDateWindow)
        }
        assertFalse(ClockConfig(zoneId = "UTC", face = ClockFace.DIGITAL, date = DateDisplay.DAY_DATE).hasDateWindow)
    }

    @Test
    fun `date, indicator and digital style survive a round trip`() {
        val c = ClockConfig(
            zoneId = "Asia/Tokyo", date = DateDisplay.DAY_DATE,
            indicator = DayNightIndicator.OFFSET, digitalStyle = DigitalStyle.MONO,
        )
        val back = ClockConfig.decode(c.encode())!!
        assertEquals(DateDisplay.DAY_DATE, back.date)
        assertEquals(DayNightIndicator.OFFSET, back.indicator)
        assertEquals(DigitalStyle.MONO, back.digitalStyle)
    }

    @Test
    fun `older records keep their date - the chronograph a date, digital the day and date`() {
        assertEquals(DateDisplay.DATE, ClockConfig.decode("zone=UTC\nface=chronograph")!!.date)
        assertEquals(DateDisplay.DAY_DATE, ClockConfig.decode("zone=UTC\nface=digital")!!.date)
        assertEquals(DateDisplay.NONE, ClockConfig.decode("zone=UTC\nface=bold")!!.date)
    }

    @Test
    fun `a clock on the old day-date face becomes classic with the day and date`() {
        val c = ClockConfig.decode("zone=UTC\nface=daydate")!!
        assertEquals(AnalogueStyle.CLASSIC, c.matchingStyle)
        assertEquals(DateDisplay.DAY_DATE, c.date)
    }

    @Test
    fun `a date chosen after the change wins over the old face default`() {
        assertEquals(DateDisplay.NONE, ClockConfig.decode("zone=UTC\nface=chronograph\ndate=none")!!.date)
    }

    @Test
    fun `the time in digits towards 6 o'clock survives storage`() {
        for (choice in TimeInDigits.entries) {
            val c = ClockConfig(zoneId = "Asia/Tokyo", timeInDigits = choice, indicator = DayNightIndicator.SUN_MOON)
            val back = ClockConfig.decode(c.encode())!!
            assertEquals(choice, back.timeInDigits)
            assertEquals(DayNightIndicator.SUN_MOON, back.indicator)
        }
    }

    @Test
    fun `a clock stored before the time in digits has it off`() {
        assertEquals(TimeInDigits.NONE, ClockConfig.decode("zone=UTC\nface=classic")!!.timeInDigits)
    }

    @Test
    fun `date, indicator and style ids are stable for storage`() {
        assertEquals(listOf("none", "date", "daydate"), DateDisplay.entries.map { it.id })
        assertEquals(listOf("none", "sunmoon", "offset"), DayNightIndicator.entries.map { it.id })
        assertEquals(listOf("none", "clock", "phone"), TimeInDigits.entries.map { it.id })
        assertEquals(
            listOf("clean", "thin", "bold", "condensed", "serif", "mono", "stacked", "lcd", "led"),
            DigitalStyle.entries.map { it.id },
        )
    }

    @Test
    fun `label placement survives a round trip`() {
        val c = ClockConfig(zoneId = "Asia/Tokyo", labelPlacement = LabelPlacement.ON_FACE)
        assertEquals(LabelPlacement.ON_FACE, ClockConfig.decode(c.encode())!!.labelPlacement)
    }

    @Test
    fun `the label font survives a round trip`() {
        val c = ClockConfig(zoneId = "Asia/Tokyo", labelFont = LabelFont.SERIF)
        assertEquals(LabelFont.SERIF, ClockConfig.decode(c.encode())!!.labelFont)
    }

    @Test
    fun `an unknown or missing label font falls back to sans`() {
        assertEquals(LabelFont.SANS, ClockConfig.decode("zone=Asia/Tokyo")!!.labelFont)
        assertEquals(LabelFont.SANS, ClockConfig.decode("zone=Asia/Tokyo\nlabelFont=comic")!!.labelFont)
    }

    @Test
    fun `label font ids are stable for storage`() {
        assertEquals(
            listOf("sans", "serif", "condensed", "smallcaps", "mono", "script", "casual"),
            LabelFont.entries.map { it.id },
        )
    }

    @Test
    fun `a record from before label placement puts the label under the clock`() {
        val old = "zone=Asia/Tokyo\nshowLabel=true"
        assertEquals(LabelPlacement.BELOW, ClockConfig.decode(old)!!.labelPlacement)
    }

    @Test
    fun `a label on the face takes no row under the clock`() {
        val c = ClockConfig(zoneId = "Asia/Tokyo", labelPlacement = LabelPlacement.ON_FACE)
        assertTrue(c.labelOnFace)
        assertFalse(c.labelBelow)
        assertFalse(c.copy(showLabel = false).labelOnFace)
    }

    @Test
    fun `a clock on one of the old analogue faces keeps its look as the preset of that name`() {
        for (style in listOf(AnalogueStyle.MINIMAL, AnalogueStyle.CLASSIC, AnalogueStyle.BOLD, AnalogueStyle.NUMERALS, AnalogueStyle.CHRONOGRAPH)) {
            val c = ClockConfig.decode("zone=UTC\nface=${style.id}")!!
            assertEquals(ClockFace.ANALOGUE, c.face)
            assertEquals(style.marks, c.marks)
            assertEquals(style.hands, c.hands)
            assertEquals(DialRim.NONE, c.rim)
        }
    }

    @Test
    fun `markings, hands and rim stored after the split win over the old face`() {
        val c = ClockConfig.decode("zone=UTC\nface=bold\nmarks=none\nhands=orbit\nrim=line")!!
        assertEquals(DialMarks.NONE, c.marks)
        assertEquals(HandStyle.ORBIT, c.hands)
        assertEquals(DialRim.LINE, c.rim)
    }

    @Test
    fun `a new clock is the classic look`() {
        assertEquals(AnalogueStyle.CLASSIC, tokyo.matchingStyle)
    }

    @Test
    fun `a preset sets markings, hands and rim and nothing else`() {
        val start = tokyo.copy(face = ClockFace.LCD, shape = DialShape.ROUNDED, showSeconds = true)
        val c = start.withStyle(AnalogueStyle.POP)
        assertEquals(ClockFace.ANALOGUE, c.face)
        assertEquals(AnalogueStyle.POP, c.matchingStyle)
        assertEquals(start.copy(face = ClockFace.ANALOGUE, marks = c.marks, hands = c.hands, rim = c.rim), c)
    }

    @Test
    fun `a look of one's own matches no preset, and a digital face none at all`() {
        assertNull(tokyo.copy(hands = HandStyle.SQUIGGLE).matchingStyle)
        assertNull(tokyo.copy(face = ClockFace.DIGITAL).matchingStyle)
    }

    @Test
    fun `no two presets give the same look`() {
        val looks = AnalogueStyle.entries.map { Triple(it.marks, it.hands, it.rim) }
        assertEquals(looks.size, looks.toSet().size)
    }

    @Test
    fun `preset ids never read as another face`() {
        AnalogueStyle.entries.forEach { assertNull(ClockFace.fromId(it.id)) }
    }

    @Test
    fun `the markings follow the edge only on the squircle background`() {
        assertTrue(tokyo.copy(shape = DialShape.ROUNDED).squircleDial)
        assertFalse(tokyo.copy(shape = DialShape.CIRCLE).squircleDial)
        assertFalse(tokyo.copy(shape = DialShape.NONE).squircleDial)
    }

    @Test
    fun `the mini clock follows the clock's colours until given its own`() {
        val c = tokyo.copy(markColor = 0xFF112233.toInt(), timeInDigits = TimeInDigits.CLOCK)
        assertNull(c.miniFillColor)
        assertEquals(c.markColor, c.miniText)
        assertEquals(c.markColor, c.miniRim)
        val own = c.copy(miniTextColor = 0xFFFF0000.toInt(), miniRimColor = 0xFF00FF00.toInt())
        assertEquals(0xFFFF0000.toInt(), own.miniText)
        assertEquals(0xFF00FF00.toInt(), own.miniRim)
    }

    @Test
    fun `a clock stored before the mini clock had colours keeps following the clock`() {
        val c = ClockConfig.decode("zone=UTC\ntimeInDigits=clock")!!
        assertNull(c.miniFillColor)
        assertNull(c.miniTextColor)
        assertNull(c.miniRimColor)
    }

    @Test
    fun `a mini clock colour put back to the clock's reads back as the clock's`() {
        val c = tokyo.copy(miniRimColor = 0xFF00FF00.toInt()).copy(miniRimColor = null)
        assertEquals(c, ClockConfig.decode(c.encode()))
        assertNull(ClockConfig.decode(c.encode())!!.miniRimColor)
    }

    @Test
    fun `the rim takes the markings' colour until given its own`() {
        val c = tokyo.copy(markColor = 0xFF112233.toInt(), rim = DialRim.BAND)
        assertEquals(c.markColor, c.rimShown)
        assertEquals(0xFFC0C0C0.toInt(), c.copy(rimColor = 0xFFC0C0C0.toInt()).rimShown)
        assertNull(ClockConfig.decode("zone=UTC\nrim=band")!!.rimColor)
    }
}
