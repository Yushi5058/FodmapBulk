package com.fodmapbulk.app

import com.fodmapbulk.app.data.local.UserSettingsEntity
import com.fodmapbulk.app.data.remote.OFFNutriments
import com.fodmapbulk.app.data.repository.missingNutritionFields
import com.fodmapbulk.app.domain.engine.DiarySlot
import com.fodmapbulk.app.domain.engine.MacroTargets
import com.fodmapbulk.app.domain.engine.MacroTotals
import com.fodmapbulk.app.domain.engine.NutritionMath
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class NutritionCoreTest {

    @Test
    fun defaultTargetsMatchBulkPlan() {
        val settings = UserSettingsEntity.default()
        assertEquals(3000, settings.getEffectiveTargetCalories())
        assertEquals(150, settings.getEffectiveTargetProtein())
        assertEquals(430, settings.getEffectiveTargetCarbs())
        assertEquals(80, settings.getEffectiveTargetFat())
    }

    @Test
    fun legacyMealNamesFoldIntoFourDiarySlots() {
        assertEquals(DiarySlot.BREAKFAST, DiarySlot.fromLegacy("Breakfast"))
        assertEquals(DiarySlot.LUNCH, DiarySlot.fromLegacy("Mid-Day"))
        assertEquals(DiarySlot.SNACKS, DiarySlot.fromLegacy("Pre-Gym"))
        assertEquals(DiarySlot.DINNER, DiarySlot.fromLegacy("Dinner"))
        assertEquals(DiarySlot.DINNER, DiarySlot.fromLegacy("Post-Workout / Evening"))
        assertEquals(DiarySlot.SNACKS, DiarySlot.fromLegacy("Morning Snack"))
        assertEquals("Snacks", DiarySlot.normalize("Pre-Workout Snack"))
    }

    @Test
    fun per100gPortionScalesWithGrams() {
        val portion = NutritionMath.portion(
            caloriesPer100g = 200f,
            proteinPer100g = 20f,
            carbsPer100g = 30f,
            fatPer100g = 5f,
            grams = 150f
        )
        assertEquals(300f, portion.calories, 0.01f)
        assertEquals(30f, portion.protein, 0.01f)
        assertEquals(45f, portion.carbs, 0.01f)
        assertEquals(7.5f, portion.fat, 0.01f)
    }

    @Test
    fun perServingConvertsToPer100g() {
        val per100 = NutritionMath.perServingToPer100g(120f, 40f)
        assertEquals(300f, per100 ?: 0f, 0.01f)
        assertEquals(null, NutritionMath.perServingToPer100g(120f, 0f))
    }

    @Test
    fun remainingMacrosCanGoNegativeForSurplus() {
        val remaining = NutritionMath.remaining(
            MacroTargets(calories = 3000, protein = 150, carbs = 430, fat = 80),
            MacroTotals(calories = 3200f, protein = 160f, carbs = 400f, fat = 90f)
        )
        assertEquals(-200, remaining.calories)
        assertEquals(-10, remaining.protein)
        assertEquals(30, remaining.carbs)
        assertEquals(-10, remaining.fat)
    }

    @Test
    fun offNutritionMustIncludeAllFourPer100gMacros() {
        val incomplete = OFFNutriments(
            energyKcal100g = 250f,
            proteins100g = 10f,
            carbohydrates100g = null,
            fat100g = 5f
        )
        assertTrue(missingNutritionFields(incomplete).contains("carbs"))

        val complete = OFFNutriments(
            energyKcal100g = 250f,
            proteins100g = 10f,
            carbohydrates100g = 30f,
            fat100g = 5f
        )
        assertTrue(missingNutritionFields(complete).isEmpty())
        assertEquals(4, missingNutritionFields(null).size)
    }
}
