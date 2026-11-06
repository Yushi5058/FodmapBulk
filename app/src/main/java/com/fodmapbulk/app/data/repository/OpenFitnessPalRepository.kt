package com.fodmapbulk.app.data.repository

import com.fodmapbulk.app.data.local.FoodDao
import com.fodmapbulk.app.data.local.LocalProductDao
import com.fodmapbulk.app.data.local.LocalProductEntity
import com.fodmapbulk.app.data.remote.OFPFoodItemDto
import com.fodmapbulk.app.data.remote.OpenFitnessPalApi
import com.fodmapbulk.app.domain.engine.FodmapRuleEngine
import com.fodmapbulk.app.domain.model.FodmapRisk
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

class OpenFitnessPalRepository(
    private val api: OpenFitnessPalApi?,
    private val localProductDao: LocalProductDao,
    private val foodDao: FoodDao
) {
    /**
     * Searches OpenFitnessPal database. Evaluates FODMAP risk, converts to LocalProductEntity,
     * caches to local Room database, and returns results.
     */
    suspend fun search(query: String, maxResults: Int = 10): Result<List<LocalProductEntity>> = withContext(Dispatchers.IO) {
        if (query.isBlank()) return@withContext Result.success(emptyList())

        // 1. Try local search first
        val localMatches = localProductDao.searchDirect(query)
        if (localMatches.isNotEmpty()) {
            return@withContext Result.success(localMatches)
        }

        // 2. Query OpenFitnessPal API if available
        if (api == null) {
            return@withContext Result.success(emptyList())
        }

        try {
            val response = api.searchFoods(query = query.trim().replace(' ', '+'), results = maxResults)
            val entities = response.map { dto ->
                val analysis = FodmapRuleEngine.analyzePackaged("${dto.name.orEmpty()} ${dto.brand.orEmpty()}")
                LocalProductEntity(
                    barcode = "ofp_${dto.id ?: dto.name.hashCode()}",
                    productName = dto.name ?: "Unknown Food",
                    brand = dto.brand,
                    ingredientsText = null,
                    caloriesPer100g = dto.calories ?: 0f,
                    proteinPer100g = dto.protein ?: 0f,
                    carbsPer100g = dto.carbs ?: 0f,
                    fatPer100g = dto.fat ?: 0f,
                    risk = analysis.risk,
                    flaggedTriggers = analysis.flaggedTriggers.joinToString(", "),
                    primaryFodmapSubgroup = analysis.flaggedTriggers.firstOrNull() ?: "None",
                    notes = "OpenFitnessPal entry. Risk: ${analysis.risk.name} based on name triggers.",
                    isCustom = false
                )
            }

            // Cache to local Room database
            for (entity in entities) {
                localProductDao.insertOrUpdate(entity)
            }

            Result.success(entities)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }
}

