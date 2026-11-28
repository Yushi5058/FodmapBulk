package com.fodmapbulk.app.domain.engine

import com.fodmapbulk.app.data.local.DailyNutritionAggregate
import java.text.SimpleDateFormat
import java.util.Locale
import java.util.TimeZone

enum class ProgressPeriod(val displayName: String, val dayCount: Int) {
    DAY("Day", 1),
    WEEK("Week", 7),
    MONTH("Month", 30)
}

data class NutritionTarget(
    val calories: Float = 0f,
    val protein: Float = 0f,
    val carbs: Float = 0f,
    val fat: Float = 0f
)

data class PeriodStats(
    val period: ProgressPeriod,
    val daysLogged: Int,
    val avgCalories: Float,
    val avgProtein: Float,
    val avgCarbs: Float,
    val avgFat: Float,
    val totalCalories: Float,
    val calorieAdherence: Float,
    val proteinAdherence: Float,
    val carbsAdherence: Float,
    val fatAdherence: Float,
    val target: NutritionTarget
)

object ProgressStats {
    private const val MILLIS_PER_DAY = 24L * 60L * 60L * 1000L
    private val UTC = TimeZone.getTimeZone("UTC")

    /**
     * Windows end at the most recent logged date so stats stay deterministic when a user
     * misses a day or has not logged today yet.
     */
    fun window(
        totals: List<DailyNutritionAggregate>,
        period: ProgressPeriod
    ): List<DailyNutritionAggregate> {
        val dated = totals.mapNotNull { total ->
            epochDay(total.date)?.let { day -> total to day }
        }
        if (dated.isEmpty()) return emptyList()

        val anchorDay = dated.maxOf { it.second }
        val firstDay = anchorDay - period.dayCount + 1
        return dated
            .filter { it.second in firstDay..anchorDay }
            .sortedBy { it.first.date }
            .map { it.first }
    }

    fun statsFor(
        totals: List<DailyNutritionAggregate>,
        period: ProgressPeriod,
        target: NutritionTarget = NutritionTarget()
    ): PeriodStats {
        val window = window(totals, period)
        val daysLogged = window.size
        val totalCalories = window.sumOf { it.calories.toDouble() }.toFloat()
        val totalProtein = window.sumOf { it.protein.toDouble() }.toFloat()
        val totalCarbs = window.sumOf { it.carbs.toDouble() }.toFloat()
        val totalFat = window.sumOf { it.fat.toDouble() }.toFloat()

        val safeTarget = NutritionTarget(
            calories = target.calories.coerceAtLeast(0f),
            protein = target.protein.coerceAtLeast(0f),
            carbs = target.carbs.coerceAtLeast(0f),
            fat = target.fat.coerceAtLeast(0f)
        )

        val avgCalories = average(totalCalories, daysLogged)
        val avgProtein = average(totalProtein, daysLogged)
        val avgCarbs = average(totalCarbs, daysLogged)
        val avgFat = average(totalFat, daysLogged)

        return PeriodStats(
            period = period,
            daysLogged = daysLogged,
            avgCalories = avgCalories,
            avgProtein = avgProtein,
            avgCarbs = avgCarbs,
            avgFat = avgFat,
            totalCalories = totalCalories,
            calorieAdherence = adherence(avgCalories, safeTarget.calories),
            proteinAdherence = adherence(avgProtein, safeTarget.protein),
            carbsAdherence = adherence(avgCarbs, safeTarget.carbs),
            fatAdherence = adherence(avgFat, safeTarget.fat),
            target = safeTarget
        )
    }

    private fun average(total: Float, count: Int): Float =
        if (count == 0) 0f else total / count

    private fun adherence(value: Float, target: Float): Float =
        if (target > 0f && value.isFinite()) value / target else 0f

    private fun epochDay(date: String): Long? {
        if (date.length != 10) return null
        return try {
            val format = SimpleDateFormat("yyyy-MM-dd", Locale.US).apply {
                timeZone = UTC
                isLenient = false
            }
            format.parse(date)?.time?.let { it / MILLIS_PER_DAY }
        } catch (_: Exception) {
            null
        }
    }
}
