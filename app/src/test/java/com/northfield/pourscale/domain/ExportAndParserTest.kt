package com.northfield.pourscale.domain

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class ExportAndParserTest {

    @Test
    fun `csv sanitization escapes formula injection prefixes without double quoting`() {
        assertEquals("\"'=SUM(A1:A2)\"", ExportCodec.sanitizeCsvCell("=SUM(A1:A2)"))
        assertEquals("\"'+1234\"", ExportCodec.sanitizeCsvCell("+1234"))
        assertEquals("\"'-cmd\"", ExportCodec.sanitizeCsvCell("-cmd"))
        assertEquals("\"'@alert\"", ExportCodec.sanitizeCsvCell("@alert"))
        assertEquals("Safe Event", ExportCodec.sanitizeCsvCell("Safe Event"))
    }

    @Test
    fun `csv shopping list escapes malicious event name`() {
        val result = EventScalerEngine.calculate(
            EventScalerInput(eventName = "=HYPERLINK(\"http://bad.test\")", guestCount = 50),
        )
        val csv = ExportCodec.toCsvShoppingList(result)
        assertTrue(csv.contains("\"'=HYPERLINK"))
        assertFalse(csv.contains(",=HYPERLINK"))
    }

    @Test
    fun `json backup enforces max payload size and record cap`() {
        val oversized = "x".repeat(600 * 1024)
        val thrown = runCatching { ExportCodec.parseJsonBackup(oversized) }.exceptionOrNull()
        assertTrue(thrown is IllegalArgumentException)

        val tooMany = (1..205).map { EventScalerInput(id = "e-$it", guestCount = 20) }
        val encoded = ExportCodec.toJsonBackup(tooMany)
        val parsed = ExportCodec.parseJsonBackup(encoded)
        assertEquals(200, parsed.size)
    }

    @Test
    fun `local inquiry parser extracts guests hours weather bar style and dietary flags`() {
        val parsed = LocalInquiryParser.parse(
            "Hi! We are hosting an outdoor wedding for 165 guests for 5 hours in hot August sun. " +
                "Full open bar plus gluten-free apps and 2 mocktail options. Best, Elena",
        )

        assertEquals(165, parsed.guestCount)
        assertEquals(5.0, parsed.durationHours ?: 0.0, 0.01)
        assertEquals(WeatherCondition.HOT_OUTDOOR, parsed.weatherCondition)
        assertEquals(BarServiceStyle.FULL_OPEN_BAR, parsed.barServiceStyle)
        assertTrue(parsed.dietaryFlags.contains("Gluten-Free Options"))
        assertTrue(parsed.dietaryFlags.contains("Zero-Proof Reserve"))
    }
}
