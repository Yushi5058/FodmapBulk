package com.fodmapbulk.app

import com.fodmapbulk.app.data.local.DailyNutritionAggregate
import com.fodmapbulk.app.domain.engine.NutritionTarget
import com.fodmapbulk.app.domain.engine.ProgressPeriod
import com.fodmapbulk.app.domain.engine.ProgressStats
import org.junit.Assert.assertEquals
import org.junit.Test

class ProgressStatsTest {

    private val target = NutritionTarget(
        calories = 2000f,
        protein = 150f,
        carbs = 250f,
        fat = 70f
    )

    @Test
    fun dayStatsUseLatestLoggedDay() {
        val totals = listOf(
            total("2026-01-01", calories = 1800f, protein = 90f, carbs = 220f, fat = 55f),
            total("2026-01-02", calories = 2200f, protein = 130f, carbs = 260f, fat = 70f)
        )

        val stats = ProgressStats.statsFor(totals, ProgressPeriod.DAY, target)

        assertEquals(1, stats.daysLogged)
        assertEquals(2200f, stats.totalCalories, 0.001f)
        assertEquals(2200f, stats.avgCalories, 0.001f)
        assertEquals(130f, stats.avgProtein, 0.001f)
        assertEquals(260f, stats.avgCarbs, 0.001f)
        assertEquals(70f, stats.avgFat, 0.001f)
    }

    @Test
    fun weekStatsAverageLastSevenCalendarDays() {
        val calories = listOf(1800f, 1900f, 2000f, 2100f, 2200f, 2300f, 2400f)
        val totals = calories.mapIndexed { index, value ->
            total(january(index + 1), calories = value)
        } + total("2025-12-31", calories = 9999f)

        val stats = ProgressStats.statsFor(totals, ProgressPeriod.WEEK, target)

        assertEquals(7, stats.daysLogged)
        assertEquals(14700f, stats.totalCalories, 0.001f)
        assertEquals(2100f, stats.avgCalories, 0.001f)
        assertEquals(100f, stats.avgProtein, 0.001f)
        assertEquals(200f, stats.avgCarbs, 0.001f)
        assertEquals(50f, stats.avgFat, 0.001f)
    }

    @Test
    fun monthStatsAverageLastThirtyCalendarDays() {
        val totals = (1..31).map { day ->
            total(january(day), calories = 1000f, protein = 100f, carbs = 200f, fat = 50f)
        }

        val stats = ProgressStats.statsFor(totals, ProgressPeriod.MONTH, target)

        assertEquals(30, stats.daysLogged)
        assertEquals(30000f, stats.totalCalories, 0.001f)
        assertEquals(1000f, stats.avgCalories, 0.001f)
        assertEquals(100f, stats.avgProtein, 0.001f)
        assertEquals(200f, stats.avgCarbs, 0.001f)
        assertEquals(50f, stats.avgFat, 0.001f)
    }

    @Test
    fun adherenceComparesAveragesWithTarget() {
        val totals = listOf(
            total("2026-01-01", calories = 1800f, protein = 120f, carbs = 200f, fat = 60f)
        )

        val stats = ProgressStats.statsFor(totals, ProgressPeriod.DAY, target)

        assertEquals(0.9f, stats.calorieAdherence, 0.001f)
        assertEquals(0.8f, stats.proteinAdherence, 0.001f)
        assertEquals(0.8f, stats.carbsAdherence, 0.001f)
        assertEquals(stats.target.fat, 70f, 0.001f)
        assertEquals(stats.fatAdherence, 60f / 70f, 0.001f)
    }

    private fun january(day: Int): String =
        "2026-01-${day.toString().padStart(2, '0')}"

    private fun total(
        date: String,
        calories: Float,
        protein: Float = 100f,
        carbs: Float = 200f,
        fat: Float = 50f
    ): DailyNutritionAggregate = DailyNutritionAggregate(
        date = date,
        calories = calories,
        protein = protein,
        carbs = carbs,
        fat = fat,
        stackingLoad = 0f,
        mealCount = 1
    )
}
