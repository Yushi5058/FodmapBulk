package com.fodmapbulk.app.ui.assistant

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.fodmapbulk.app.domain.engine.ChatMessage
import com.fodmapbulk.app.domain.engine.LocalFodmapAiCoach
import com.fodmapbulk.app.domain.engine.MessageSender
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class AssistantUiState(
    val messages: List<ChatMessage> = listOf(
        ChatMessage(
            sender = MessageSender.AI_COACH,
            text = "Salam! I am your offline Low-FODMAP Bulking Coach. How can I help you reach your bulking goals today? Tap a suggestion below or type your question."
        )
    ),
    val inputText: String = "",
    val isThinking: Boolean = false
)

class AssistantViewModel : ViewModel() {
    private val _uiState = MutableStateFlow(AssistantUiState())
    val uiState: StateFlow<AssistantUiState> = _uiState.asStateFlow()

    fun setInputText(text: String) {
        _uiState.update { it.copy(inputText = text) }
    }

    fun sendMessage(text: String = _uiState.value.inputText) {
        val prompt = text.trim()
        if (prompt.isBlank()) return

        val userMessage = ChatMessage(sender = MessageSender.USER, text = prompt)
        _uiState.update {
            it.copy(
                messages = it.messages + userMessage,
                inputText = "",
                isThinking = true
            )
        }

        viewModelScope.launch {
            val responseText = LocalFodmapAiCoach.ask(prompt)
            val coachMessage = ChatMessage(sender = MessageSender.AI_COACH, text = responseText)
            _uiState.update {
                it.copy(
                    messages = it.messages + coachMessage,
                    isThinking = false
                )
            }
        }
    }
}
