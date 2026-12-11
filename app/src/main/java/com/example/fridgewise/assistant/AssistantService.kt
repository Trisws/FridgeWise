package com.example.fridgewise.assistant

import com.example.fridgewise.data.model.ExpiryCalculator
import com.example.fridgewise.data.model.FoodItem
import com.example.fridgewise.data.model.TextNormalizer
import com.example.fridgewise.data.repository.FoodRepository
import kotlinx.coroutines.CancellationException
import java.time.Clock
import java.time.LocalDate

/**
 * Orchestrates one assistant turn: classify, then one code handler per intent. The model only classifies, parses
 * and writes prose; it never reads Room and never writes to it. Falls back to [fallback] when [primary] is missing
 * or unavailable.
 */
class AssistantService(
    private val repository: FoodRepository,
    private val clock: Clock,
    private val primary: AssistantModel?,
    private val fallback: AssistantModel,
) {
    /** Epoch millis until which [primary] is skipped after a quota or connectivity failure. */
    @Volatile
    private var primaryBlockedUntilMs = 0L

    suspend fun reply(message: String): AssistantReply {
        val text = message.trim()
        if (text.isEmpty()) return AssistantReply(AssistantTexts.EMPTY_MESSAGE)
        if (text.length > MAX_MESSAGE_CHARS) return AssistantReply(AssistantTexts.TOO_LONG)

        val turn = Turn()
        val intent = turn.call { classify(text) }
        val today = LocalDate.now(clock)
        val answer = when (intent) {
            AssistantIntent.RECIPE -> recipe(text, today, turn)
            AssistantIntent.INVENTORY_QUERY -> Answer(InventoryAnswers.answer(text, repository.getAll(), today))
            AssistantIntent.ADD_ITEM -> addItem(text, today, turn)
            AssistantIntent.STORAGE_TIP -> {
                val tip = turn.call { storageTip(text) }
                // Only cloud text is guarded; fixed offline texts are ours. hasExpiredItems = true keeps disposal advice.
                Answer(if (turn.usedFallback) tip else OutputGuard.check(tip, hasExpiredItems = true))
            }
            AssistantIntent.APP_HELP -> Answer(AppHelp.answer(text))
            AssistantIntent.OUT_OF_SCOPE -> Answer(AssistantTexts.OUT_OF_SCOPE)
        }
        return AssistantReply(answer.text, offline = turn.usedFallback, action = answer.action)
    }

    private suspend fun recipe(question: String, today: LocalDate, turn: Turn): Answer {
        val all = repository.getAll()
        if (all.isEmpty()) return Answer(AssistantTexts.EMPTY_FRIDGE)
        val fresh = all.filter { ExpiryCalculator.daysLeft(it.expiryDate, today) >= 0 }
            .sortedBy { ExpiryCalculator.daysLeft(it.expiryDate, today) }
            .take(MAX_RECIPE_ITEMS)
        if (fresh.isEmpty()) return Answer(AssistantTexts.ALL_EXPIRED)
        val promptItems = fresh.map {
            PromptItem(it.name, it.quantity, it.unit.vietnameseLabel(), ExpiryCalculator.daysLeft(it.expiryDate, today))
        }
        val hasExpired = all.any { ExpiryCalculator.daysLeft(it.expiryDate, today) < 0 }
        val raw = turn.call { writeRecipe(question, promptItems) }
        if (turn.usedFallback) return Answer(raw)
        val guarded = OutputGuard.check(raw, hasExpired)
        // Guard 6: a recipe must mention at least one real item, else use the offline template.
        val normalizedReply = TextNormalizer.normalize(guarded)
        // Branded names ("Sữa tươi Vinamilk 1L") count as mentioned when the first two words appear.
        val mentionsItem = promptItems.any {
            val key = TextNormalizer.normalize(it.name).split(Regex("\\s+")).filter { w -> w.isNotEmpty() }.take(2).joinToString(" ")
            key.isNotEmpty() && key in normalizedReply
        }
        if (guarded == OutputGuard.FALLBACK || !mentionsItem) {
            turn.forceFallback()
            return Answer(fallback.writeRecipe(question, promptItems))
        }
        return Answer(guarded)
    }

    private suspend fun addItem(message: String, today: LocalDate, turn: Turn): Answer {
        val parsed = turn.call { parseItem(message, today) }
            ?.let { it.copy(name = it.name.trim().take(MAX_NAME_CHARS)) }
            ?.takeIf { it.name.isNotEmpty() && it.quantity > 0 }
            ?: return Answer(AssistantTexts.ADD_REPHRASE)
        return Answer(AssistantTexts.ADD_PREFILLED, AssistantAction.OpenAddForm(parsed))
    }

    private class Answer(val text: String, val action: AssistantAction? = null)

    /**
     * Per-message model choice: after the primary fails once (any non-cancellation error), the rest of the turn stays
     * on the fallback. Quota and connectivity failures also pause the primary for [COOLDOWN_MS].
     */
    private inner class Turn {
        var usedFallback = primary == null || clock.millis() < primaryBlockedUntilMs
            private set

        fun forceFallback() {
            usedFallback = true
        }

        suspend fun <T> call(block: suspend AssistantModel.() -> T): T {
            if (!usedFallback && primary != null) {
                try {
                    return primary.block()
                } catch (e: CancellationException) {
                    throw e
                } catch (e: Exception) {
                    usedFallback = true
                    val reason = (e as? AssistantUnavailableException)?.reason
                    if (reason == UnavailableReason.QUOTA || reason == UnavailableReason.OFFLINE) {
                        primaryBlockedUntilMs = clock.millis() + COOLDOWN_MS
                    }
                }
            }
            return fallback.block()
        }
    }

    companion object {
        const val MAX_MESSAGE_CHARS = 300
        const val MAX_RECIPE_ITEMS = 8
        const val COOLDOWN_MS = 60_000L
        private const val MAX_NAME_CHARS = 100
    }
}

/** Fixed texts shown by code (never written by a model). */
object AssistantTexts {
    const val OUT_OF_SCOPE =
        "Mình chỉ giúp về thực phẩm trong tủ lạnh của bạn: gợi ý món, xem hạn dùng, thêm món và mẹo bảo quản."
    const val EMPTY_MESSAGE = "Bạn hãy nhập câu hỏi nhé."
    const val TOO_LONG = "Câu hỏi hơi dài, bạn hãy viết ngắn hơn (tối đa 300 ký tự) nhé."
    const val EMPTY_FRIDGE = "Tủ lạnh đang trống. Hãy thêm thực phẩm để mình gợi ý món nhé."
    const val ALL_EXPIRED = "Các món trong tủ đều đã hết hạn nên mình không gợi ý nấu. Bạn nên bỏ chúng đi và mua thực phẩm mới nhé."
    const val ADD_PREFILLED = "Mình đã điền sẵn form, bạn kiểm tra rồi bấm Lưu nhé."
    const val ADD_REPHRASE = "Mình chưa hiểu món cần thêm. Bạn thử viết như: \"Mua 2 hộp sữa chua, hạn 20/12\"."
    const val GENERIC_ERROR = "Có lỗi xảy ra, bạn thử lại sau nhé."
}

/** A2: inventory questions answered entirely from Room data, with templated text. */
internal object InventoryAnswers {
    private const val MAX_LISTED = 8
    private val unitWords = setOf("cai", "bo", "mieng", "g", "kg", "ml", "lit", "hop", "goi", "chai", "qua", "trai")
    private val nameAfterBaoNhieu = Regex("bao nhieu\\s+(.+)")
    private val nameBetween = Regex("\\b(?:con|co)\\s+(.+?)\\s+(?:khong|ko)\\b")
    private val nameBefore = Regex("(.+?)\\s+con\\s+(?:khong|ko)\\b")

    fun answer(message: String, items: List<FoodItem>, today: LocalDate): String {
        val n = TextNormalizer.normalize(message)
        return when {
            "sap" in n && ("het han" in n || "hong" in n) -> expiring(items, today)
            "qua han" in n || "het han" in n || "da hong" in n -> expired(items, today)
            else -> lookup(extractName(n), message, items, today)
        }
    }

    private fun expiring(items: List<FoodItem>, today: LocalDate): String {
        val soon = items.filter { ExpiryCalculator.daysLeft(it.expiryDate, today) in 0..ExpiryCalculator.SOON_THRESHOLD_DAYS }
            .sortedBy { it.expiryDate }
        if (soon.isEmpty()) return "Không có món nào sắp hết hạn trong ${ExpiryCalculator.SOON_THRESHOLD_DAYS} ngày tới."
        return "Sắp hết hạn:\n" + soon.take(MAX_LISTED).joinToString("\n") { "- ${it.name} (${daysText(it, today)})" }
    }

    private fun expired(items: List<FoodItem>, today: LocalDate): String {
        val gone = items.filter { ExpiryCalculator.daysLeft(it.expiryDate, today) < 0 }.sortedBy { it.expiryDate }
        if (gone.isEmpty()) return "Không có món nào đã hết hạn."
        return "Đã hết hạn, bạn nên bỏ đi:\n" + gone.take(MAX_LISTED).joinToString("\n") { "- ${it.name} (${daysText(it, today)})" }
    }

    private fun lookup(name: String, message: String, items: List<FoodItem>, today: LocalDate): String {
        if (name.isEmpty()) {
            val summary = ExpiryCalculator.summary(items, today)
            return "Trong tủ có ${items.size} món: ${summary.inStock} còn hạn, ${summary.soon + summary.today} sắp hết hạn, ${summary.expired} đã hết hạn."
        }
        val found = items.filter { TextNormalizer.normalize(it.name).contains(name) }.sortedBy { it.expiryDate }
        if (found.isEmpty()) return "Mình không thấy \"${originalSpan(message, name)}\" trong tủ."
        return "Có trong tủ:\n" + found.take(MAX_LISTED).joinToString("\n") {
            "- ${it.name}: ${formatQty(it.quantity)} ${it.unit.vietnameseLabel()} (${daysText(it, today)})"
        }
    }

    /** The words of [name] as the user typed them (with diacritics); falls back to [name]. */
    private fun originalSpan(message: String, name: String): String {
        val words = name.split(" ")
        val tokens = message.split(Regex("\\s+")).filter { it.isNotEmpty() }
        val normTokens = tokens.map { TextNormalizer.normalize(it.trim('?', '!', '.', ',')) }
        for (start in 0..normTokens.size - words.size) {
            if (normTokens.subList(start, start + words.size) == words) {
                return tokens.subList(start, start + words.size).joinToString(" ").trim('?', '!', '.', ',')
            }
        }
        return name
    }

    private fun extractName(n: String): String {
        val raw = nameAfterBaoNhieu.find(n)?.groupValues?.get(1)
            ?: nameBetween.find(n)?.groupValues?.get(1)
            ?: nameBefore.find(n)?.groupValues?.get(1)
            ?: return ""
        val words = raw.replace(Regex("[?!.,]"), " ").split(Regex("\\s+")).filter { it.isNotEmpty() }
            .dropWhile { it in unitWords }
            .filterNot { it in setOf("khong", "ko", "vay", "nua", "a", "ha") }
        return words.joinToString(" ")
    }

    private fun daysText(item: FoodItem, today: LocalDate): String {
        val days = ExpiryCalculator.daysLeft(item.expiryDate, today)
        return when {
            days < 0 -> "quá ${-days} ngày"
            days == 0 -> "hết hạn hôm nay"
            else -> "còn $days ngày"
        }
    }

    private fun formatQty(q: Double) = if (q % 1.0 == 0.0) q.toLong().toString() else q.toString().replace('.', ',')
}

/** APP_HELP: three templated answers. */
internal object AppHelp {
    fun answer(message: String): String {
        val n = TextNormalizer.normalize(message)
        return when {
            "xoa" in n -> "Để xoá một món, vuốt món đó sang trái ở màn hình chính. Bạn có vài giây để bấm Hoàn tác."
            "thong bao" in n || "nhac nho" in n -> "Bật nhắc hạn dùng trong Cài đặt (nút bánh răng ở màn hình chính). Mình sẽ báo khi món sắp hết hạn."
            "offline" in n -> "Ứng dụng quản lý tủ lạnh hoạt động đầy đủ khi offline. Riêng trợ lý cần mạng để trả lời thông minh hơn."
            else -> "Bạn có thể thêm món bằng nút Thêm thực phẩm, chạm vào món để xem hoặc sửa, và vuốt sang trái để xoá."
        }
    }
}
