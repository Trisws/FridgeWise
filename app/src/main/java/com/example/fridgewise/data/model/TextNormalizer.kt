package com.example.fridgewise.data.model

import java.text.Normalizer

/** Normalizes text for case- and accent-insensitive search (e.g. "Sữa Tươi" -> "sua tuoi"). */
object TextNormalizer {
    private val combiningMarks = Regex("\\p{Mn}+")

    fun normalize(s: String): String {
        val decomposed = Normalizer.normalize(s.lowercase(), Normalizer.Form.NFD)
        return combiningMarks.replace(decomposed, "")
            .replace('đ', 'd') // 'Đ' is already lowercased to 'đ'; 'đ' has no NFD decomposition.
            .trim()
    }
}
