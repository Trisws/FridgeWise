package com.example.fridgewise.ui.viewmodels

import com.example.fridgewise.assistant.AssistantIntent
import com.example.fridgewise.assistant.AssistantModel
import com.example.fridgewise.assistant.AssistantService
import com.example.fridgewise.assistant.AssistantTexts
import com.example.fridgewise.assistant.ParsedItem
import com.example.fridgewise.assistant.PromptItem
import com.example.fridgewise.data.model.FoodUnit
import com.example.fridgewise.data.model.StorageLocation
import com.example.fridgewise.testutil.FakeFoodRepository
import com.example.fridgewise.testutil.MainDispatcherRule
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import java.time.Clock
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId

@OptIn(ExperimentalCoroutinesApi::class)
class AssistantViewModelTest {
    @get:Rule
    val mainDispatcherRule = MainDispatcherRule()

    private val clock = Clock.fixed(Instant.parse("2026-12-11T03:00:00Z"), ZoneId.of("Asia/Ho_Chi_Minh"))
    private val parsed = ParsedItem("sữa chua", 2.0, FoodUnit.BOX, LocalDate.of(2026, 12, 20), StorageLocation.FRIDGE)

    private class Model(var intent: AssistantIntent, var parsed: ParsedItem? = null, var fail: Boolean = false) : AssistantModel {
        override suspend fun classify(message: String): AssistantIntent {
            if (fail) throw IllegalStateException("boom")
            return intent
        }
        override suspend fun parseItem(message: String, today: LocalDate) = parsed
        override suspend fun writeRecipe(question: String, items: List<PromptItem>) = ""
        override suspend fun storageTip(question: String) = ""
    }

    private fun vm(model: Model) = AssistantViewModel(AssistantService(FakeFoodRepository(), clock, model, model))

    @Test
    fun `send appends user and assistant bubbles and clears input`() {
        val vm = vm(Model(AssistantIntent.OUT_OF_SCOPE))
        vm.onInputChange("  Thời tiết?  ")
        vm.send()
        val s = vm.uiState.value
        assertEquals(listOf(true, false), s.messages.map { it.fromUser })
        assertEquals("Thời tiết?", s.messages[0].text)
        assertEquals(AssistantTexts.OUT_OF_SCOPE, s.messages[1].text)
        assertEquals("", s.input)
        assertFalse(s.isSending)
    }

    @Test
    fun `blank input is ignored`() {
        val vm = vm(Model(AssistantIntent.OUT_OF_SCOPE))
        vm.onInputChange("   ")
        assertFalse(vm.uiState.value.canSend)
        vm.send()
        assertTrue(vm.uiState.value.messages.isEmpty())
    }

    @Test
    fun `chip click sends its text`() {
        val vm = vm(Model(AssistantIntent.OUT_OF_SCOPE))
        vm.onChipClick("Tối nay nấu gì?")
        assertEquals("Tối nay nấu gì?", vm.uiState.value.messages.first().text)
    }

    @Test
    fun `add item emits OpenAddForm event`() = runTest {
        val vm = vm(Model(AssistantIntent.ADD_ITEM, parsed))
        vm.onChipClick("Mua 2 hộp sữa chua, hạn 20/12")
        assertEquals(AssistantEvent.OpenAddForm(parsed), vm.events.first())
        assertEquals(AssistantTexts.ADD_PREFILLED, vm.uiState.value.messages.last().text)
    }

    @Test
    fun `fill chip puts text in the input without sending`() {
        val vm = vm(Model(AssistantIntent.OUT_OF_SCOPE))
        vm.onFillChipClick("Mua 2 hộp sữa chua, hạn 20/12")
        assertEquals("Mua 2 hộp sữa chua, hạn 20/12", vm.uiState.value.input)
        assertTrue(vm.uiState.value.messages.isEmpty())
    }

    @Test
    fun `send chip keeps a typed draft`() {
        val vm = vm(Model(AssistantIntent.OUT_OF_SCOPE))
        vm.onInputChange("đang gõ dở")
        vm.onChipClick("Tối nay nấu gì?")
        assertEquals("đang gõ dở", vm.uiState.value.input)
        assertEquals(2, vm.uiState.value.messages.size)
    }

    @Test
    fun `assistant bubble keeps the parsed item so the form can be reopened`() {
        val vm = vm(Model(AssistantIntent.ADD_ITEM, parsed))
        vm.onChipClick("Mua 2 hộp sữa chua, hạn 20/12")
        assertEquals(parsed, vm.uiState.value.messages.last().addItem)
    }

    @Test
    fun `unexpected service failure shows a generic error bubble`() {
        val vm = vm(Model(AssistantIntent.RECIPE, fail = true))
        vm.onChipClick("nấu gì")
        val s = vm.uiState.value
        assertEquals(AssistantTexts.GENERIC_ERROR, s.messages.last().text)
        assertFalse(s.isSending)
    }
}
