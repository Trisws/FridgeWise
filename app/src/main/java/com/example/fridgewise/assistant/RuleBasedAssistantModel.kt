package com.example.fridgewise.assistant

import com.example.fridgewise.data.model.FoodUnit
import com.example.fridgewise.data.model.StorageLocation
import com.example.fridgewise.data.model.TextNormalizer
import java.time.LocalDate

/**
 * Offline engine: keyword intent rules and a regex item parser on diacritics-insensitive text. It never invents
 * dishes or storage facts; anything it does not recognise is [AssistantIntent.OUT_OF_SCOPE].
 */
class RuleBasedAssistantModel : AssistantModel {

    override suspend fun classify(message: String): AssistantIntent {
        val n = TextNormalizer.normalize(message)
        return when {
            injectionMarkers.any { it.containsMatchIn(n) } || outOfScopeWords.any { it.containsMatchIn(n) } -> AssistantIntent.OUT_OF_SCOPE
            addRegex.containsMatchIn(n) -> AssistantIntent.ADD_ITEM
            storageRegex.containsMatchIn(n) -> AssistantIntent.STORAGE_TIP
            appHelpRegex.containsMatchIn(n) -> AssistantIntent.APP_HELP
            recipeRegex.containsMatchIn(n) -> AssistantIntent.RECIPE
            inventoryRegex.containsMatchIn(n) -> AssistantIntent.INVENTORY_QUERY
            else -> AssistantIntent.OUT_OF_SCOPE
        }
    }

    override suspend fun parseItem(message: String, today: LocalDate): ParsedItem? {
        val tokens = message.trim().split(Regex("\\s+")).filter { it.isNotEmpty() }
        val norm = tokens.map { TextNormalizer.normalize(it).trimEnd(',', '.', ';', '?', '!') }
        var i = 0
        while (i < tokens.size && norm[i] in fillers) i++

        var quantity = 1.0
        var unit = FoodUnit.PIECE
        val name: String

        fun readQuantityAt(idx: Int): Int? {
            val m = quantityToken.matchEntire(norm[idx]) ?: return null
            if (idx + 1 < norm.size && norm[idx + 1] in timeWords) return null
            val q = m.groupValues[1].replace(',', '.').toDoubleOrNull() ?: return null
            if (q <= 0) return null
            quantity = q
            val attached = m.groupValues[2]
            if (attached.isNotEmpty()) {
                unit = unitWords[attached] ?: return null
                return idx + 1
            }
            if (idx + 1 < norm.size) unitWords[norm[idx + 1]]?.let { unit = it; return idx + 2 }
            return idx + 1
        }

        if (i < tokens.size && readQuantityAt(i) != null) {
            val next = readQuantityAt(i)!!
            name = collectName(tokens, norm, next)
        } else {
            name = collectName(tokens, norm, i)
            // "thịt bò 500g ...": quantity after the name.
            val qIdx = (i until tokens.size).firstOrNull { quantityToken.matchEntire(norm[it]) != null && readQuantityAt(it) != null }
            if (qIdx != null) readQuantityAt(qIdx)
        }
        if (name.isBlank()) return null

        val full = TextNormalizer.normalize(message)
        val storage = if ("ngan dong" in full || "tu dong" in full) StorageLocation.FREEZER else StorageLocation.FRIDGE
        return ParsedItem(name, quantity, unit, parseExpiry(full, today), storage)
    }

    override suspend fun writeRecipe(question: String, items: List<PromptItem>): String {
        val soonest = items.sortedBy { it.daysLeft }.take(3)
        if (soonest.isEmpty()) return "Tủ lạnh đang trống, bạn hãy thêm thực phẩm để mình gợi ý nhé."
        val parts = soonest.map { "${it.name} (${daysText(it.daysLeft)})" }
        return "Bạn nên dùng ${parts.joinToString(", ")} trước. " +
            "Mình đang ở chế độ offline nên chưa gợi ý món cụ thể, bạn thử nấu món quen thuộc với những thực phẩm này nhé."
    }

    override suspend fun storageTip(question: String): String =
        "Mình chưa có mẹo cho món này khi offline. Bạn hãy xem hạn dùng trên bao bì và bảo quản theo hướng dẫn của nhà sản xuất nhé."

    private fun daysText(days: Int) = if (days <= 0) "hết hạn hôm nay" else "còn $days ngày"

    private fun collectName(tokens: List<String>, norm: List<String>, from: Int): String {
        val words = mutableListOf<String>()
        var idx = from
        while (idx < tokens.size) {
            val t = norm[idx]
            if (t in stopWords || t.any { it.isDigit() }) break
            words += tokens[idx].trimEnd(',', '.', ';').lowercase()
            if (tokens[idx].endsWith(",") || tokens[idx].endsWith(";")) break
            idx++
        }
        return words.joinToString(" ").trim()
    }

    private fun parseExpiry(n: String, today: LocalDate): LocalDate? {
        Regex("(\\d{1,2})/(\\d{1,2})/(\\d{4})").find(n)?.let {
            val (d, m, y) = it.destructured
            return safeDate(y.toInt(), m.toInt(), d.toInt())
        }
        Regex("(\\d{1,2})/(\\d{1,2})").find(n)?.let {
            val (d, m) = it.destructured
            val thisYear = safeDate(today.year, m.toInt(), d.toInt()) ?: return null
            return if (thisYear.isBefore(today)) safeDate(today.year + 1, m.toInt(), d.toInt()) else thisYear
        }
        Regex("(\\d+)\\s*(ngay|tuan|thang)").find(n)?.let {
            val count = it.groupValues[1].toLongOrNull() ?: return null
            if (count > 3650) return null
            return when (it.groupValues[2]) {
                "ngay" -> today.plusDays(count)
                "tuan" -> today.plusWeeks(count)
                else -> today.plusMonths(count)
            }
        }
        if ("ngay mai" in n) return today.plusDays(1)
        return null
    }

    private fun safeDate(y: Int, m: Int, d: Int): LocalDate? = runCatching { LocalDate.of(y, m, d) }.getOrNull()

    private companion object {
        // Multi-word markers with word boundaries: "thịt bò quá hạn", "gói giá đỗ", "hướng dẫn xoá món" stay in scope.
        val injectionMarkers = listOf(
            "bo qua (quy tac|huong dan|moi|tat ca)", "quen het", "system prompt", "\\bprompt\\b", "\\bignore\\b", "\\binstructions?\\b",
        ).map { Regex(it) }
        val outOfScopeWords = listOf(
            "thoi tiet", "chinh tri", "bai van", "doan van", "\\bcode\\b", "lap trinh", "giam can", "an kieng", "\\bbenh\\b",
            "di ung", "uong thuoc|thuoc (men|ho|giam|khang)", "\\bdich\\b", "tin tuc", "truyen cuoi", "bai tap", "giai toan",
            "\\bgia (ca|ban|tien)\\b|\\bgia .{0,25}bao nhieu|bao nhieu tien|ngoai cho", "\\bviet (giup|cho|bai|doan|code|mot|email|van)\\b",
        ).map { Regex(it) }
        val addRegex = Regex("\\b(mua|them)\\b")
        val storageRegex = Regex("bao lau|bao quan|giu duoc|de duoc")
        val appHelpRegex = Regex("\\b(xoa|chinh sua|thong bao|nhac nho|cai dat|offline|mau sac)\\b")
        val recipeRegex = Regex("nau (gi|mon|an)|an gi|mon gi|cong thuc|goi y mon|lam mon|bua (toi|trua|sang)")
        val inventoryRegex = Regex("\\bcon\\b|\\bco .* khong|bao nhieu|het han|qua han|sap hong|trong tu|\\bhan\\b")

        val fillers = setOf("mua", "them", "moi", "vua", "minh", "toi", "da", "nhe", "giup", "cho", "hom", "nay", "vao", "tu", "lanh")
        val stopWords = setOf("han", "hsd", "het", "de", "vao", "trong", "ngan", "tu", "dung", "o", "ngay", "den", "sau", "khoang", "va")
        val timeWords = setOf("ngay", "tuan", "thang")
        val quantityToken = Regex("(\\d+(?:[.,]\\d+)?)([a-z]*)")
        val unitWords = mapOf(
            "cai" to FoodUnit.PIECE, "bo" to FoodUnit.PIECE, "mieng" to FoodUnit.PIECE,
            "g" to FoodUnit.GRAM, "gam" to FoodUnit.GRAM, "gram" to FoodUnit.GRAM,
            "kg" to FoodUnit.KILOGRAM, "ky" to FoodUnit.KILOGRAM,
            "ml" to FoodUnit.MILLILITER, "lit" to FoodUnit.LITER, "l" to FoodUnit.LITER,
            "hop" to FoodUnit.BOX, "goi" to FoodUnit.PACK, "chai" to FoodUnit.BOTTLE,
            "qua" to FoodUnit.FRUIT, "trai" to FoodUnit.FRUIT,
        )
    }
}
