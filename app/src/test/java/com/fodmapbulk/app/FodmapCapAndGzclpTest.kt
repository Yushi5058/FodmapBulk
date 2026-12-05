package com.fodmapbulk.app

import com.fodmapbulk.app.data.local.ChallengeStateEntity
import com.fodmapbulk.app.data.local.DayPlanMealEntity
import com.fodmapbulk.app.data.local.WorkoutSetEntity
import com.fodmapbulk.app.domain.engine.FodmapCapGuardrailEngine
import com.fodmapbulk.app.domain.engine.FodmapRuleEngine
import com.fodmapbulk.app.domain.engine.GzclpProgressionEngine
import com.fodmapbulk.app.domain.model.FodmapRisk
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test

class FodmapCapAndGzclpTest {

    @Test
    fun testPhase1CapGuardrailsDetectOatsPbBananaEggsFishAndAvoids() {
        val now = System.currentTimeMillis()
        val meals = listOf(
            DayPlanMealEntity(date = "2026-12-05", mealType = "Breakfast", foodName = "Plain Rolled Oats (Dry)", grams = 40, calories = 155f, protein = 5f, carbs = 27f, fat = 3f, stackingLoad = 0.5f, risk = FodmapRisk.GREEN),
            DayPlanMealEntity(date = "2026-12-05", mealType = "Breakfast", foodName = "Nutberry Peanut Butter", grams = 35, calories = 219f, protein = 9f, carbs = 6f, fat = 17f, stackingLoad = 0.5f, risk = FodmapRisk.GREEN),
            DayPlanMealEntity(date = "2026-12-05", mealType = "Mid-Day", foodName = "Firm Yellow-Green Banana", grams = 120, calories = 107f, protein = 1f, carbs = 27f, fat = 0f, stackingLoad = 0.5f, risk = FodmapRisk.GREEN),
            DayPlanMealEntity(date = "2026-12-05", mealType = "Lunch", foodName = "Whole Eggs", grams = 275, calories = 360f, protein = 31f, carbs = 2f, fat = 24f, stackingLoad = 0.5f, risk = FodmapRisk.GREEN),
            DayPlanMealEntity(date = "2026-12-05", mealType = "Dinner", foodName = "Canned Tuna (drained)", grams = 250, calories = 280f, protein = 60f, carbs = 0f, fat = 2f, stackingLoad = 0.5f, risk = FodmapRisk.GREEN),
            DayPlanMealEntity(date = "2026-12-05", mealType = "Snacks", foodName = "Gullon Biscuits", grams = 30, calories = 140f, protein = 2f, carbs = 20f, fat = 5f, stackingLoad = 1.5f, risk = FodmapRisk.RED)
        )
        val challenge = ChallengeStateEntity(isActive = true, currentDay = 1, lastDoseAtMillis = now - 60_000L, lastDoseGrams = 80)

        val summary = FodmapCapGuardrailEngine.evaluate(meals, challenge, now)

        assertTrue(summary.hasWarnings)
        assertTrue(summary.caps.all { it.status == FodmapRisk.RED })
        assertTrue(summary.avoidItemsLogged.contains("Gullon Biscuits"))
        assertNotNull(summary.challengeResetWarning)
        assertTrue(summary.challengeResetWarning!!.contains("Reset / Postpone Test"))
    }

    @Test
    fun testAvoidsDetectMoroccanHighFodmapSnacks() {
        val bimo = FodmapRuleEngine.analyzePackaged("", "Bimo Ben Laban")
        assertEquals(FodmapRisk.RED, bimo.risk)

        val bbq = FodmapRuleEngine.analyzePackaged("water, sugar", "BBQ Sauce")
        assertEquals(FodmapRisk.RED, bbq.risk)
    }

    @Test
    fun testGzclpProgressionAndLbsConversion() {
        val t1Clean = WorkoutSetEntity(sessionId = 1, exerciseName = "Deadlift", tier = "T1", sets = 5, reps = 3, weightValue = 95f, weightUnit = "kg", completedCleanly = true)
        val t1Advice = GzclpProgressionEngine.evaluateSet(t1Clean)
        assertEquals(97.5f, t1Advice.suggestedWeight, 0.01f)

        val t1Fail = t1Clean.copy(completedCleanly = false)
        assertEquals("6x2+", GzclpProgressionEngine.evaluateSet(t1Fail).nextScheme)

        val t2Fail = WorkoutSetEntity(sessionId = 1, exerciseName = "DB Press", tier = "T2", sets = 3, reps = 10, weightValue = 20f, weightUnit = "kg", completedCleanly = false)
        assertEquals("3x8", GzclpProgressionEngine.evaluateSet(t2Fail).nextScheme)

        val t3Amrap = WorkoutSetEntity(sessionId = 1, exerciseName = "V-Grip Lat Pulldown", tier = "T3", sets = 3, reps = 15, amrapReps = 25, weightValue = 120f, weightUnit = "lbs", completedCleanly = true)
        val t3Advice = GzclpProgressionEngine.evaluateSet(t3Amrap)
        assertEquals(125f, t3Advice.suggestedWeight, 0.01f)
        // Volume in kg: (15 + 15 + 25) * (120 * 0.45359237) = 55 * 54.431084 = 2993.7 kg
        assertTrue(t3Amrap.volumeKg() in 2990f..2998f)
    }
}
