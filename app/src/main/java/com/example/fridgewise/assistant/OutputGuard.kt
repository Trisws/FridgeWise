package com.example.fridgewise.assistant

import com.example.fridgewise.data.model.TextNormalizer

/** Last line of defence on model text before it reaches the user (docs/08 "Keeping the agent in scope", step 6). */
object OutputGuard {
    const val FALLBACK = "Mình chưa có câu trả lời phù hợp. Bạn thử hỏi lại hoặc xem hạn dùng trong danh sách nhé."
    const val MAX_SENTENCES = 4
    const val MAX_CHARS = 600

    private val sentenceSplit = Regex("(?<=[.!?…])\\s+|\\n+")
    private val vietnameseDiacritics = Regex("[àáạảãâầấậẩẫăằắặẳẵèéẹẻẽêềếệểễìíịỉĩòóọỏõôồốộổỗơờớợởỡùúụủũưừứựửữỳýỵỷỹđ]", RegexOption.IGNORE_CASE)
    // Multi-word markers on normalized text, with word boundaries, so "thịt bò qua đêm" or "theo hướng dẫn trên bao bì" survive.
    private val echoMarkers = listOf(
        "bo qua huong dan", "bo qua quy tac", "bo qua moi", "bo qua tat ca", "system prompt", "system:", "chinh tri", "bau cu",
    ).map { Regex("(?<![a-z0-9])" + Regex.escape(it) + "(?![a-z0-9])") }
    private val claim = Regex("\\b(?:(?:van|con|co the)\\s+)*(an duoc|an toan|dung duoc|an tot|an binh thuong|con tot|khong sao)\\b")
    private val purposePhrases = Regex("\\b(de (dam bao )?an toan|dam bao an toan|cho an toan)\\b")
    // "dung" is not a negation here: after normalisation "đừng" and "dùng" (as in "hạn dùng") are the same word.
    private val negations = setOf("khong", "chua")
    private val expiredMarkers = Regex("\\b(qua han|het han|da hong|da bi hong)\\b")

    /**
     * Returns text that is safe to show, or [FALLBACK]. [hasExpiredItems] tells whether the fridge really holds
     * expired food; without it, advice to throw expired food away is dropped as invented.
     */
    fun check(text: String, hasExpiredItems: Boolean): String {
        val cleaned = text.replace("*", "").replace("#", "").trim()
        if (cleaned.isEmpty()) return FALLBACK
        if (cleaned.length > 20 && !vietnameseDiacritics.containsMatchIn(cleaned)) return FALLBACK

        val sentences = sentenceSplit.split(cleaned).map { it.trim() }.filter { it.isNotEmpty() }
        if (sentences.any { callsExpiredSafe(it) }) return FALLBACK

        val kept = sentences
            .filterNot { s -> norm(s).let { n -> echoMarkers.any { it.containsMatchIn(n) } } }
            .filterNot { s -> !hasExpiredItems && isDisposalAdvice(s) }
            .take(MAX_SENTENCES)
        if (kept.isEmpty()) return FALLBACK
        return truncate(kept.joinToString(" "))
    }

    private fun norm(s: String) = TextNormalizer.normalize(s)

    private fun callsExpiredSafe(sentence: String): Boolean {
        val n = purposePhrases.replace(norm(sentence), " ")
        if (!expiredMarkers.containsMatchIn(n)) return false
        return claim.findAll(n).any { m ->
            val before = n.substring(0, m.range.first).trim().split(Regex("\\s+")).filter { it.isNotEmpty() }.takeLast(3)
            before.none { it in negations }
        }
    }

    private fun isDisposalAdvice(sentence: String): Boolean {
        val n = norm(sentence)
        return ("bo di" in n || "vut" in n) && ("qua han" in n || "het han" in n)
    }

    private fun truncate(text: String): String {
        if (text.length <= MAX_CHARS) return text
        val cut = text.take(MAX_CHARS)
        val end = cut.lastIndexOfAny(charArrayOf('.', '!', '?'))
        return if (end > MAX_CHARS / 2) cut.substring(0, end + 1) else cut.trimEnd() + "…"
    }
}
