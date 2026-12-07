package com.example.fridgewise.data.model

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class TextNormalizerTest {

    @Test
    fun `normalize lowercases text`() {
        assertEquals("trung ga", TextNormalizer.normalize("TRUNG Ga"))
    }

    @Test
    fun `normalize strips Vietnamese accents so Sua and sua match`() {
        assertEquals(TextNormalizer.normalize("sua"), TextNormalizer.normalize("Sữa"))
        assertEquals("sua tuoi", TextNormalizer.normalize("Sữa Tươi"))
    }

    @Test
    fun `normalize maps lowercase and uppercase d-stroke to d`() {
        assertEquals("dau phu", TextNormalizer.normalize("Đậu phụ"))
        assertEquals("dau", TextNormalizer.normalize("đậu"))
        assertEquals(TextNormalizer.normalize("dau"), TextNormalizer.normalize("Đậu"))
    }

    @Test
    fun `normalize trims surrounding whitespace`() {
        assertEquals("ca rot", TextNormalizer.normalize("   Cà rốt \t\n"))
    }

    @Test
    fun `normalize handles precomposed and decomposed input identically`() {
        val precomposed = "Thịt" // "Thịt" precomposed
        val decomposed = "Thịt" // i + combining dot below
        assertEquals(TextNormalizer.normalize(precomposed), TextNormalizer.normalize(decomposed))
        assertEquals("thit", TextNormalizer.normalize(precomposed))
    }

    @Test
    fun `normalize of empty or blank string is empty`() {
        assertEquals("", TextNormalizer.normalize(""))
        assertEquals("", TextNormalizer.normalize("   "))
    }

    @Test
    fun `normalized name contains normalized partial query`() {
        assertTrue(TextNormalizer.normalize("Sữa chua Vinamilk").contains(TextNormalizer.normalize("SUA CHUA")))
    }
}
