package com.fodmapbulk.app.ui.assistant

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.fodmapbulk.app.FodmapBulkApp
import com.fodmapbulk.app.data.local.DayPlanMealEntity
import com.fodmapbulk.app.data.local.FridgeItemEntity
import com.fodmapbulk.app.data.local.GroceryItemEntity
import com.fodmapbulk.app.data.local.GroceryNoteEntity
import com.fodmapbulk.app.domain.engine.ChatMessage
import com.fodmapbulk.app.domain.engine.CoachAction
import com.fodmapbulk.app.domain.engine.LocalFodmapAiCoach
import com.fodmapbulk.app.domain.engine.MessageSender
import com.fodmapbulk.app.domain.model.FodmapRisk
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

data class AssistantUiState(
    val messages: List<ChatMessage> = listOf(
        ChatMessage(
            sender = MessageSender.AI_COACH,
            text = "Salam! I am your Monash-backed **FODMAP Bulking Coach & Agent**. I can answer clinical IBS questions, provide Moroccan bulking recipes, and **execute tasks** like building your meal plan from your fridge or updating your grocery list!"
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
            val response = LocalFodmapAiCoach.processMessage(prompt)

            // Execute agentic action if triggered
            response.action?.let { action ->
                executeCoachAction(action)
            }

            val coachMessage = ChatMessage(
                sender = MessageSender.AI_COACH,
                text = response.replyText,
                actionSummary = response.actionSummary
            )

            _uiState.update {
                it.copy(
                    messages = it.messages + coachMessage,
                    isThinking = false
                )
            }
        }
    }

    private suspend fun executeCoachAction(action: CoachAction) {
        val container = FodmapBulkApp.container
        when (action) {
            is CoachAction.GenerateDayPlan -> {
                val today = SimpleDateFormat("yyyy-MM-dd", Locale.getDefault()).format(Date())
                val fridgeList = container.dayPlanDao.getAllFridgeItems().first()
                if (fridgeList.isNotEmpty()) {
                    container.dayPlanDao.clearMealsForDate(today)
                    // Create 4 structured meals strictly from fridge
                    val calsPerMeal = 750f
                    val mealTypes = listOf("Breakfast", "Lunch", "Pre-Workout Snack", "Dinner")
                    for (i in 0 until 4) {
                        val foodDesc = "${fridgeList[i % fridgeList.size].name} + ${fridgeList[(i + 1) % fridgeList.size].name}"
                        container.dayPlanDao.insertMeal(
                            DayPlanMealEntity(
                                date = today,
                                mealType = mealTypes[i],
                                foodName = foodDesc,
                                grams = 300,
                                calories = calsPerMeal,
                                protein = 40f,
                                carbs = 95f,
                                fat = 18f,
                                stackingLoad = 0.65f,
                                risk = FodmapRisk.GREEN
                            )
                        )
                    }
                }
            }

            is CoachAction.AddToGrocery -> {
                for (item in action.items) {
                    container.groceryDao.insertItem(
                        GroceryItemEntity(
                            name = item,
                            quantity = "1 pack",
                            category = "AI Added",
                            risk = FodmapRisk.GREEN
                        )
                    )
                }
            }

            is CoachAction.AppendNote -> {
                val current = container.groceryDao.getNote(1)
                val newContent = if (current != null) {
                    "${current.markdownContent}\n- [ ] ${action.text}"
                } else {
                    "# Notes\n- [ ] ${action.text}"
                }
                container.groceryDao.saveNote(
                    GroceryNoteEntity(
                        id = 1,
                        title = current?.title ?: "Shopping Notes",
                        markdownContent = newContent
                    )
                )
            }

            is CoachAction.AddToFridge -> {
                for (item in action.items) {
                    container.dayPlanDao.insertFridgeItem(
                        FridgeItemEntity(
                            name = item,
                            quantityGrams = 500,
                            category = "Pantry",
                            risk = FodmapRisk.GREEN
                        )
                    )
                }
            }
        }
    }
}
