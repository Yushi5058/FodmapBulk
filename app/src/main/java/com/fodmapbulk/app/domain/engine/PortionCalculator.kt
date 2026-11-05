package com.fodmapbulk.app.domain.engine

import com.fodmapbulk.app.data.local.FoodEntity
import com.fodmapbulk.app.domain.model.FodmapRisk
import com.fodmapbulk.app.domain.model.PortionAnalysis

object PortionCalculator {
    fun analyze(food: FoodEntity, grams: Int): PortionAnalysis {
        val safeGrams = grams.coerceAtLeast(0)
        val factor = safeGrams / 100f
        val calories = food.caloriesPer100g * factor
        val protein = food.proteinPer100g * factor
        val carbs = food.carbsPer100g * factor
        val fat = food.fatPer100g * factor

        val risk = when {
            safeGrams <= food.greenMaxGrams -> FodmapRisk.GREEN
            safeGrams <= food.amberMaxGrams -> FodmapRisk.AMBER
            else -> FodmapRisk.RED
        }

        val stackingLoad = safeGrams.toFloat() / food.greenMaxGrams.coerceAtLeast(1).toFloat()

        return PortionAnalysis(
            food = food,
            grams = safeGrams,
            calories = calories,
            protein = protein,
            carbs = carbs,
            fat = fat,
            risk = risk,
            stackingLoad = stackingLoad
        )
    }
}
