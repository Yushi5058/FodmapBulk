package com.fodmapbulk.app.ui.chat

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.fodmapbulk.app.data.remote.AiProvider
import com.fodmapbulk.app.data.repository.AiConfigStore
import com.fodmapbulk.app.data.repository.MealPlanRepository
import com.fodmapbulk.app.domain.assistant.AssistantBrain
import com.fodmapbulk.app.domain.assistant.AssistantMessage
import com.fodmapbulk.app.domain.assistant.MealLoggingPayload
import com.fodmapbulk.app.domain.assistant.MessageSender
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
            text = "Salam! I am **FodmapBulk Coach**, your low-FODMAP diet and meal-planning companion.\n\n" +
                    "Ask me questions like:\n" +
                    "• *\"Can I eat 200g of boiled potatoes with 2 cans of tuna and olive oil?\"*\n" +
                    "• *\"What are my daily macros today?\"*\n" +
                    "• *\"Generate my kitchen shopping list for tomorrow's plan\"*"
        )
    ),
    val inputText: String = "",
    val isThinking: Boolean = false,
    val aiProvider: AiProvider = AiProvider.OLLAMA,
    val apiKey: String = "",
    val baseUrl: String = "",
    val model: String = "",
    val aiEnabled: Boolean = true,
    val aiStatus: String = "Offline coach",
    val showProviderDialog: Boolean = false,
    val actionToast: String? = null
)

class AssistantViewModel(
    private val assistantBrain: AssistantBrain,
    private val mealPlanRepository: MealPlanRepository,
    private val aiConfigStore: AiConfigStore = AiConfigStore.fromCurrentApp()
) : ViewModel() {

    private val _uiState = MutableStateFlow(ChatUiState())
    val uiState: StateFlow<ChatUiState> = _uiState.asStateFlow()

    val aiStatus: StateFlow<String> = aiConfigStore.status
    private val chatHistory = mutableListOf<Pair<String, String>>()

    init {
        viewModelScope.launch {
            aiStatus.collect { status ->
                _uiState.update { it.copy(aiStatus = status) }
            }
        }
        syncConfig()
    }

    private fun syncConfig() {
        val config = aiConfigStore.config()
        _uiState.update {
            it.copy(
                aiProvider = config.provider,
                apiKey = config.apiKey,
                baseUrl = config.baseUrl,
                model = config.model,
                aiEnabled = config.enabled,
                aiStatus = aiConfigStore.configurationStatus()
            )
        }
    }

    fun setInputText(text: String) {
        _uiState.update { it.copy(inputText = text) }
    }

    fun openProviderDialog() {
        syncConfig()
        _uiState.update { it.copy(showProviderDialog = true) }
    }

    fun closeProviderDialog() = _uiState.update { it.copy(showProviderDialog = false) }

    fun applyProviderPreset(provider: AiProvider) {
        _uiState.update { state ->
            state.copy(
                aiProvider = provider,
                model = AiConfigStore.providerDefaultModel(provider),
                baseUrl = AiConfigStore.providerDefaultBaseUrl(provider),
                apiKey = if (provider == AiProvider.XAI) state.apiKey else ""
            )
        }
    }

    fun saveAiSettings(
        provider: AiProvider,
        baseUrl: String,
        model: String,
        apiKey: String,
        enabled: Boolean
    ) {
        aiConfigStore.applySettings(provider, baseUrl, model, apiKey, enabled)
        syncConfig()
        val toast = when {
            !enabled -> "${provider.label} disabled — offline coach active."
            provider == AiProvider.XAI && apiKey.isBlank() -> "Add a Grok key to enable cloud coaching."
            else -> "✓ ${provider.label} saved locally."
        }
        _uiState.update {
            it.copy(showProviderDialog = false, actionToast = toast)
        }
    }

    /** Kept for compatibility with older callers. */
    fun setApiKey(key: String) {
        aiConfigStore.setApiKey(key)
        syncConfig()
    }

    fun sendMessage(text: String = _uiState.value.inputText) {
        val prompt = text.trim()
        if (prompt.isBlank()) return

        val userMsg = AssistantMessage(sender = MessageSender.USER, text = prompt)
        val historySnapshot = chatHistory.toList()
        _uiState.update {
            it.copy(
                messages = it.messages + userMsg,
                inputText = "",
                isThinking = true,
                actionToast = null
            )
        }

        viewModelScope.launch {
            val response = assistantBrain.processQuery(prompt, historySnapshot)
            chatHistory.add("user" to prompt)
            chatHistory.add("assistant" to response.text)
            while (chatHistory.size > 16) {
                chatHistory.removeAt(0)
            }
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
        private val mealPlanRepository: MealPlanRepository,
        private val aiConfigStore: AiConfigStore = AiConfigStore.fromCurrentApp()
    ) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T {
            if (modelClass.isAssignableFrom(AssistantViewModel::class.java)) {
                return AssistantViewModel(assistantBrain, mealPlanRepository, aiConfigStore) as T
            }
            throw IllegalArgumentException("Unknown ViewModel class: ${modelClass.name}")
        }
    }
}
