package com.fodmapbulk.app.data.repository

import com.fodmapbulk.app.data.local.DailyNutritionAggregate
import com.fodmapbulk.app.data.local.MealLogDao
import com.fodmapbulk.app.data.local.WeightDao
import com.fodmapbulk.app.data.local.WeightEntryEntity
import com.fodmapbulk.app.domain.engine.NutritionTarget
import com.fodmapbulk.app.domain.engine.PeriodStats
import com.fodmapbulk.app.domain.engine.ProgressPeriod
import com.fodmapbulk.app.domain.engine.ProgressStats
import kotlinx.coroutines.flow.Flow

class ProgressRepository(
    private val mealLogDao: MealLogDao,
    private val weightDao: WeightDao
) {
    val dailyTotals: Flow<List<DailyNutritionAggregate>> = mealLogDao.observeDailyTotals()
    val weights: Flow<List<WeightEntryEntity>> = weightDao.observeWeights()

    suspend fun saveWeight(date: String, kg: Float) {
        val cleanDate = date.trim()
        if (cleanDate.isBlank() || !kg.isFinite() || kg <= 0f) return
        weightDao.upsert(WeightEntryEntity(date = cleanDate, weightKg = kg))
    }

    suspend fun deleteWeight(date: String) {
        weightDao.delete(date.trim())
    }

    fun statsFor(
        totals: List<DailyNutritionAggregate>,
        period: ProgressPeriod,
        target: NutritionTarget = NutritionTarget()
    ): PeriodStats = ProgressStats.statsFor(totals, period, target)
}
