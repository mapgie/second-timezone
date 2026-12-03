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
            face = ClockFace.NUMERALS,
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
    fun `face and shape ids are stable for storage`() {
        assertEquals(listOf("minimal", "classic", "bold", "numerals", "chronograph", "daydate", "digital"), ClockFace.entries.map { it.id })
        assertEquals(listOf("circle", "rounded", "none"), DialShape.entries.map { it.id })
        assertNotNull(ClockFace.fromId("bold"))
    }

    @Test
    fun `the chronograph and day-date faces have a date window, only day-date a weekday`() {
        assertEquals(listOf(ClockFace.CHRONOGRAPH, ClockFace.DAY_DATE), ClockFace.entries.filter { it.hasDateWindow })
        assertEquals(listOf(ClockFace.DAY_DATE), ClockFace.entries.filter { it.hasWeekday })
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
}
