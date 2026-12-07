package com.example.fridgewise.ui.components

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDate

class FormattersTest {

    @Test
    fun `formatQuantity drops trailing zero decimals for whole numbers`() {
        assertEquals("1", formatQuantity(1.0))
    }

    @Test
    fun `formatQuantity uses Vietnamese comma decimal separator`() {
        assertEquals("0,5", formatQuantity(0.5))
    }

    @Test
    fun `formatQuantity keeps at most two decimals`() {
        assertEquals("1,23", formatQuantity(1.234))
    }

    @Test
    fun `formatQuantity never uses scientific notation for large values`() {
        val text = formatQuantity(10_000_000.0)
        assertFalse(text, text.contains('E', ignoreCase = true))
        assertEquals("10000000", text.filter { it.isDigit() })
    }

    @Test
    fun `formatDate uses day month year with leading zeros`() {
        assertEquals("07/12/2026", formatDate(LocalDate.of(2026, 12, 7)))
        assertEquals("01/01/2027", formatDate(LocalDate.of(2027, 1, 1)))
    }

    @Test
    fun `formatPrice has digits grouping and dong suffix`() {
        val text = formatPrice(32000)
        assertEquals("32000", text.filter { it.isDigit() })
        assertTrue(text, text.endsWith(" ₫"))
        assertTrue(text, text.startsWith("32"))
    }

    @Test
    fun `formatPrice of zero`() {
        val text = formatPrice(0)
        assertEquals("0", text.filter { it.isDigit() })
        assertTrue(text, text.endsWith(" ₫"))
    }
}
