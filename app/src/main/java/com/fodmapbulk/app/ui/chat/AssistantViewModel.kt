package com.fodmapbulk.app.ui.chat

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.fodmapbulk.app.data.local.MealLogEntity
import com.fodmapbulk.app.data.repository.MealPlanRepository
import com.fodmapbulk.app.domain.assistant.AssistantBrain
import com.fodmapbulk.app.domain.assistant.AssistantMessage
import com.fodmapbulk.app.domain.assistant.MealLoggingPayload
import com.fodmapbulk.app.domain.assistant.MessageSender
import com.fodmapbulk.app.domain.assistant.ToolRegistry
import com.fodmapbulk.app.domain.model.FodmapRisk
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

data class ChatUiState(
    val messages: List<AssistantMessage> = listOf(
        AssistantMessage(
            sender = MessageSender.COACH,
            text = "Salam! I am **FodmapBulk AI**, your autonomous diet coach for a ~2,900 kcal lean bulk in Low-FODMAP Phase 1.\n\n" +
                    "Ask me questions like:\n" +
                    "• *\"Can I eat 200g of boiled potatoes with 2 cans of tuna and olive oil?\"*\n" +
                    "• *\"What are my daily macros today?\"*\n" +
                    "• *\"Generate my grocery list for tomorrow's plan\"*"
        )
    ),
    val inputText: String = "",
    val isThinking: Boolean = false,
    val apiKey: String = "",
    val showApiKeyDialog: Boolean = false,
    val actionToast: String? = null
)

class AssistantViewModel(
    private val assistantBrain: AssistantBrain,
    private val mealPlanRepository: MealPlanRepository
) : ViewModel() {

    private val _uiState = MutableStateFlow(ChatUiState())
    val uiState: StateFlow<ChatUiState> = _uiState.asStateFlow()

    fun setInputText(text: String) {
        _uiState.update { it.copy(inputText = text) }
    }

    fun openApiKeyDialog() = _uiState.update { it.copy(showApiKeyDialog = true) }
    fun closeApiKeyDialog() = _uiState.update { it.copy(showApiKeyDialog = false) }

    fun setApiKey(key: String) {
        assistantBrain.setApiKey(key)
        _uiState.update { it.copy(apiKey = key, showApiKeyDialog = false, actionToast = "✓ BYOK Gemini API Key configured!") }
    }

    fun sendMessage(text: String = _uiState.value.inputText) {
        val prompt = text.trim()
        if (prompt.isBlank()) return

        val userMsg = AssistantMessage(sender = MessageSender.USER, text = prompt)
        _uiState.update {
            it.copy(
                messages = it.messages + userMsg,
                inputText = "",
                isThinking = true,
                actionToast = null
            )
        }

        viewModelScope.launch {
            val response = assistantBrain.processQuery(prompt)
            _uiState.update {
                it.copy(
                    messages = it.messages + response,
                    isThinking = false
                )
            }
        }
    }

    /**
     * Executes the quick "Log to Meal [1, 2, 3, 4]" from the interactive chat card!
     */
    fun logMealFromCard(payload: MealLoggingPayload, mealNumber: Int) {
        viewModelScope.launch {
            val today = SimpleDateFormat("yyyy-MM-dd", Locale.getDefault()).format(Date())
            val mealName = when (mealNumber) {
                1 -> "Meal 1 - Breakfast"
                2 -> "Meal 2 - Lunch"
                3 -> "Meal 3 - Pre-Workout Snack"
                4 -> "Meal 4 - Dinner"
                else -> "Meal $mealNumber"
            }

            mealPlanRepository.logMealDirectly(
                date = today,
                mealNumber = mealNumber,
                mealName = mealName,
                foodName = "${payload.foodName} (${payload.grams}g)",
                grams = payload.grams,
                calories = payload.calories,
                protein = payload.protein,
                carbs = payload.carbs,
                fat = payload.fat,
                risk = payload.risk
            )

            _uiState.update {
                it.copy(
                    actionToast = "✓ Logged ${payload.foodName} (${payload.grams}g) to $mealName!"
                )
            }
        }
    }

    fun dismissToast() {
        _uiState.update { it.copy(actionToast = null) }
    }

    class Factory(
        private val assistantBrain: AssistantBrain,
        private val mealPlanRepository: MealPlanRepository
    ) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T {
            if (modelClass.isAssignableFrom(AssistantViewModel::class.java)) {
                return AssistantViewModel(assistantBrain, mealPlanRepository) as T
            }
            throw IllegalArgumentException("Unknown ViewModel class: ${modelClass.name}")
        }
    }
}

