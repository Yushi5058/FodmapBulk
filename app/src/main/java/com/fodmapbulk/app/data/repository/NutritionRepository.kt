package com.fodmapbulk.app.data.repository

import com.fodmapbulk.app.data.local.DayPlanDao
import com.fodmapbulk.app.data.local.DayPlanMealEntity
import com.fodmapbulk.app.data.local.FoodFavoriteDao
import com.fodmapbulk.app.data.local.FoodFavoriteEntity
import com.fodmapbulk.app.data.local.LocalProductDao
import com.fodmapbulk.app.data.local.LocalProductEntity
import com.fodmapbulk.app.domain.engine.DiarySlot
import com.fodmapbulk.app.domain.engine.FodmapClassifier
import com.fodmapbulk.app.domain.engine.MacroTotals
import com.fodmapbulk.app.domain.engine.NutritionMath
import com.fodmapbulk.app.domain.model.FodmapRisk
import kotlinx.coroutines.flow.Flow
import java.util.UUID

const val FOOD_SOURCE_LOCAL_PRODUCT = "LOCAL_PRODUCT"

/**
 * Owns the nutrition diary's food sources: custom foods, favorites, recents, and
 * conversion of per-100 g product data into logged diary entries.
 */
class NutritionRepository(
    private val localProductDao: LocalProductDao,
    private val favoriteDao: FoodFavoriteDao,
    private val dayPlanDao: DayPlanDao
) {
    val favoriteProducts: Flow<List<LocalProductEntity>> = favoriteDao.observeFavoriteProducts()
    val recentProducts: Flow<List<LocalProductEntity>> = favoriteDao.observeRecentProducts()
    val customProducts: Flow<List<LocalProductEntity>> = localProductDao.observeCustomProducts()

    suspend fun isFavorite(product: LocalProductEntity): Boolean =
        favoriteDao.isFavorite(FOOD_SOURCE_LOCAL_PRODUCT, product.barcode)

    suspend fun toggleFavorite(product: LocalProductEntity) {
        if (isFavorite(product)) {
            favoriteDao.delete(FOOD_SOURCE_LOCAL_PRODUCT, product.barcode)
        } else {
            favoriteDao.upsert(FoodFavoriteEntity(FOOD_SOURCE_LOCAL_PRODUCT, product.barcode))
        }
    }

    suspend fun saveCustomFood(
        name: String,
        brand: String? = null,
        ingredients: String? = null,
        risk: FodmapRisk = FodmapRisk.GREEN,
        caloriesPer100g: Float = 0f,
        proteinPer100g: Float = 0f,
        carbsPer100g: Float = 0f,
        fatPer100g: Float = 0f,
        servingGrams: Float? = null,
        servingLabel: String? = null,
        barcode: String? = null,
        source: String = "CUSTOM",
        isEstimated: Boolean = false,
        notes: String? = null
    ): LocalProductEntity {
        require(name.isNotBlank()) { "Food name cannot be blank" }
        require(caloriesPer100g >= 0f && proteinPer100g >= 0f && carbsPer100g >= 0f && fatPer100g >= 0f) {
            "Macro values cannot be negative"
        }
        val id = barcode?.trim()?.takeIf { it.isNotBlank() } ?: "custom_${UUID.randomUUID().toString().take(8)}"
        val statusTag = FodmapClassifier.classifyStatusTag(name, ingredients)
        val entity = LocalProductEntity(
            barcode = id,
            productName = name.trim(),
            brand = brand?.trim()?.ifBlank { null },
            ingredientsText = ingredients?.trim()?.ifBlank { null },
            risk = risk,
            primaryFodmapSubgroup = if (source == "CUSTOM") "Custom Food" else source,
            caloriesPer100g = caloriesPer100g,
            proteinPer100g = proteinPer100g,
            carbsPer100g = carbsPer100g,
            fatPer100g = fatPer100g,
            fodmapStatusTag = statusTag.name,
            notes = notes?.trim()?.ifBlank { null },
            isCustom = true,
            servingGrams = servingGrams?.takeIf { it > 0f },
            servingLabel = servingLabel?.trim()?.ifBlank { null },
            source = source,
            isEstimated = isEstimated,
            updatedAt = System.currentTimeMillis()
        )
        localProductDao.insertOrUpdate(entity)
        return entity
    }

    suspend fun deleteCustomFood(product: LocalProductEntity) {
        if (!product.isCustom) return
        favoriteDao.delete(FOOD_SOURCE_LOCAL_PRODUCT, product.barcode)
        localProductDao.deleteByBarcode(product.barcode)
    }

    fun portionFor(product: LocalProductEntity, grams: Float): MacroTotals = NutritionMath.portion(
        caloriesPer100g = product.caloriesPer100g ?: 0f,
        proteinPer100g = product.proteinPer100g ?: 0f,
        carbsPer100g = product.carbsPer100g ?: 0f,
        fatPer100g = product.fatPer100g ?: 0f,
        grams = grams
    )

    suspend fun logProduct(
        product: LocalProductEntity,
        grams: Float,
        slot: DiarySlot,
        date: String
    ): DayPlanMealEntity {
        val portion = portionFor(product, grams)
        val statusTag = FodmapClassifier.classifyStatusTag(product.productName, product.ingredientsText)
        val meal = DayPlanMealEntity(
            date = date,
            mealType = slot.label,
            foodName = product.productName,
            grams = grams.toInt().coerceAtLeast(1),
            calories = portion.calories,
            protein = portion.protein,
            carbs = portion.carbs,
            fat = portion.fat,
            stackingLoad = stackingLoadFor(product.risk),
            risk = product.risk,
            fodmapStatusTag = statusTag.name,
            foodSourceType = FOOD_SOURCE_LOCAL_PRODUCT,
            foodSourceId = product.barcode,
            isEstimated = product.isEstimated
        )
        dayPlanDao.insertMeal(meal)
        return meal
    }

    private fun stackingLoadFor(risk: FodmapRisk): Float = when (risk) {
        FodmapRisk.GREEN -> 0.5f
        FodmapRisk.AMBER -> 0.8f
        FodmapRisk.RED -> 1.2f
    }
}
