package com.fodmapbulk.app.domain.engine

import kotlin.math.roundToInt

data class MacroTotals(
    val calories: Float = 0f,
    val protein: Float = 0f,
    val carbs: Float = 0f,
    val fat: Float = 0f
) {
    operator fun plus(other: MacroTotals) = MacroTotals(
        calories = calories + other.calories,
        protein = protein + other.protein,
        carbs = carbs + other.carbs,
        fat = fat + other.fat
    )

    companion object {
        fun of(items: Iterable<MacroTotals>): MacroTotals = items.fold(MacroTotals()) { acc, item -> acc + item }
    }
}

data class RemainingMacros(
    val calories: Int,
    val protein: Int,
    val carbs: Int,
    val fat: Int
)

/**
 * Pure math shared by the diary, custom-food editor, and tests.
 * All food sources are normalized to per-100 g values before logging.
 */
object NutritionMath {

    fun portionOfPer100g(valuePer100g: Float, grams: Float): Float {
        if (grams <= 0f) return 0f
        return valuePer100g * grams / 100f
    }

    fun perServingToPer100g(valuePerServing: Float, servingGrams: Float): Float? {
        if (servingGrams <= 0f) return null
        return valuePerServing * 100f / servingGrams
    }

    fun per100gToPerServing(valuePer100g: Float, servingGrams: Float): Float? {
        if (servingGrams <= 0f) return null
        return valuePer100g * servingGrams / 100f
    }

    fun portion(
        caloriesPer100g: Float,
        proteinPer100g: Float,
        carbsPer100g: Float,
        fatPer100g: Float,
        grams: Float
    ): MacroTotals = MacroTotals(
        calories = portionOfPer100g(caloriesPer100g, grams),
        protein = portionOfPer100g(proteinPer100g, grams),
        carbs = portionOfPer100g(carbsPer100g, grams),
        fat = portionOfPer100g(fatPer100g, grams)
    )

    fun remaining(targets: MacroTargets, consumed: MacroTotals): RemainingMacros = RemainingMacros(
        calories = (targets.calories - consumed.calories).roundToInt(),
        protein = (targets.protein - consumed.protein).roundToInt(),
        carbs = (targets.carbs - consumed.carbs).roundToInt(),
        fat = (targets.fat - consumed.fat).roundToInt()
    )

    fun progress(current: Float, target: Int): Float {
        if (target <= 0) return 0f
        return (current / target).coerceIn(0f, 1f)
    }
}

data class MacroTargets(
    val calories: Int,
    val protein: Int,
    val carbs: Int,
    val fat: Int
)
