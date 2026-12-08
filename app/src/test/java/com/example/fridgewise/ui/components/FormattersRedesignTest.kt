package com.example.fridgewise.ui.components

import org.junit.Assert.assertEquals
import org.junit.Test
import java.time.LocalDate

class FormattersRedesignTest {

    @Test
    fun `formatDayMonth is dd slash MM`() {
        assertEquals("09/12", formatDayMonth(LocalDate.of(2026, 12, 9)))
        assertEquals("01/03", formatDayMonth(LocalDate.of(2027, 3, 1)))
    }

    @Test
    fun `weekdayName is Vietnamese`() {
        assertEquals("Thứ Ba", weekdayName(LocalDate.of(2026, 12, 8)))
        assertEquals("Chủ Nhật", weekdayName(LocalDate.of(2026, 12, 13)))
    }

    @Test
    fun `avatarInitial is the uppercased first letter`() {
        assertEquals("S", avatarInitial("sữa tươi"))
        assertEquals("Đ", avatarInitial("đậu phụ"))
        assertEquals("T", avatarInitial("Thịt bò"))
    }

    @Test
    fun `avatarInitial skips leading symbols and falls back for blank names`() {
        assertEquals("C", avatarInitial("  - cà chua"))
        assertEquals("?", avatarInitial("   "))
        assertEquals("?", avatarInitial(""))
    }
}
