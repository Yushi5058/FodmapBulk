package com.fodmapbulk.app.domain.assistant

import com.fodmapbulk.app.domain.model.FodmapRisk

enum class MessageSender {
    USER,
    COACH
}

data class FoodSafetyVerdict(
    val foodName: String,
    val risk: FodmapRisk,
    val primaryFodmapSubgroup: String,
    val safePortionGrams: Int,
    val amberCutoffGrams: Int,
    val rationale: String,
    val stackingWarning: String? = null
)

data class MealLoggingPayload(
    val foodName: String,
    val grams: Int,
    val calories: Float,
    val protein: Float,
    val carbs: Float,
    val fat: Float,
    val suggestedMealNumber: Int = 1,
    val risk: FodmapRisk = FodmapRisk.GREEN
)

data class MacroTrackingPayload(
    val targetCalories: Int = 2900,
    val consumedCalories: Float,
    val consumedProtein: Float,
    val targetProtein: Int,
    val consumedCarbs: Float,
    val targetCarbs: Int,
    val consumedFat: Float,
    val targetFat: Int,
    val stackingScore: Float
)

data class AssistantMessage(
    val id: Long = System.currentTimeMillis() + (0..999).random(),
    val sender: MessageSender,
    val text: String,
    val verdictCard: FoodSafetyVerdict? = null,
    val mealLoggingCard: MealLoggingPayload? = null,
    val macroTrackingCard: MacroTrackingPayload? = null,
    val actionSummary: String? = null,
    val timestamp: Long = System.currentTimeMillis()
)

