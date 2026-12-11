package com.example.fridgewise.ui.viewmodels

import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider.AndroidViewModelFactory.Companion.APPLICATION_KEY
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.example.fridgewise.assistant.AssistantAction
import com.example.fridgewise.assistant.AssistantService
import com.example.fridgewise.assistant.AssistantTexts
import com.example.fridgewise.assistant.ParsedItem
import com.example.fridgewise.di.FridgeWiseApplication
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class ChatMessage(
    val id: Long,
    val fromUser: Boolean,
    val text: String,
    /** Assistant bubbles only: answered by the offline rule-based engine. */
    val offline: Boolean = false,
    /** Assistant bubbles only: parsed item the user can (re)open in the add form. */
    val addItem: ParsedItem? = null,
)

data class AssistantUiState(
    val messages: List<ChatMessage> = emptyList(),
    val input: String = "",
    val isSending: Boolean = false,
) {
    val canSend: Boolean get() = input.isNotBlank() && !isSending
}

sealed interface AssistantEvent {
    /** Navigate to the add form pre-filled with [item]; the user still taps Lưu. */
    data class OpenAddForm(val item: ParsedItem) : AssistantEvent
}

class AssistantViewModel(
    private val service: AssistantService,
    /** Called with unexpected service failures (logged on Android; no-op in unit tests). */
    private val onError: (Throwable) -> Unit = {},
) : ViewModel() {
    private val _uiState = MutableStateFlow(AssistantUiState())
    val uiState: StateFlow<AssistantUiState> = _uiState.asStateFlow()

    private val eventChannel = Channel<AssistantEvent>(Channel.BUFFERED)
    val events: Flow<AssistantEvent> = eventChannel.receiveAsFlow()

    private var nextId = 1L

    fun onInputChange(value: String) = _uiState.update { it.copy(input = value) }

    /** Suggestion chip: sends its text right away and keeps any typed draft. */
    fun onChipClick(text: String) = submit(text, clearInput = false)

    /** Chip that needs the user to edit it first: puts [text] into the input field instead of sending. */
    fun onFillChipClick(text: String) = onInputChange(text)

    fun send() = submit(_uiState.value.input, clearInput = true)

    private fun submit(raw: String, clearInput: Boolean) {
        val text = raw.trim()
        if (text.isEmpty() || _uiState.value.isSending) return
        val userId = nextId++
        _uiState.update {
            it.copy(
                messages = it.messages + ChatMessage(userId, fromUser = true, text = text),
                input = if (clearInput) "" else it.input,
                isSending = true,
            )
        }
        viewModelScope.launch {
            val reply = try {
                service.reply(text)
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                onError(e)
                null
            }
            val addItem = (reply?.action as? AssistantAction.OpenAddForm)?.item
            val replyId = nextId++
            _uiState.update {
                it.copy(
                    messages = it.messages + ChatMessage(
                        id = replyId,
                        fromUser = false,
                        text = reply?.text ?: AssistantTexts.GENERIC_ERROR,
                        offline = reply?.offline == true,
                        addItem = addItem,
                    ),
                    isSending = false,
                )
            }
            if (addItem != null) eventChannel.send(AssistantEvent.OpenAddForm(addItem))
        }
    }

    companion object {
        val Factory = viewModelFactory {
            initializer {
                val app = this[APPLICATION_KEY] as FridgeWiseApplication
                AssistantViewModel(app.container.assistantService) { Log.w("AssistantViewModel", "Assistant reply failed", it) }
            }
        }
    }
}
