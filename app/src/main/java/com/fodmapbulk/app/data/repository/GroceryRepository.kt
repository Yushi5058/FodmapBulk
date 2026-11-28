package com.fodmapbulk.app.data.repository

import com.fodmapbulk.app.data.local.DayPlanDao
import com.fodmapbulk.app.data.local.FridgeItemEntity
import com.fodmapbulk.app.data.local.GroceryDao
import com.fodmapbulk.app.data.local.GroceryItemEntity
import com.fodmapbulk.app.data.local.MealLogEntity
import com.fodmapbulk.app.domain.engine.FodmapClassifier
import com.fodmapbulk.app.domain.model.FodmapRisk
import kotlinx.coroutines.flow.Flow

class GroceryRepository(
    private val groceryDao: GroceryDao,
    private val dayPlanDao: DayPlanDao? = null
) {

    val allItems: Flow<List<GroceryItemEntity>> = groceryDao.getAllItems()

    suspend fun insertItem(item: GroceryItemEntity): Long =
        groceryDao.insertItem(item)

    suspend fun updateItem(item: GroceryItemEntity) =
        groceryDao.updateItem(item)

    suspend fun deleteItem(item: GroceryItemEntity) =
        groceryDao.deleteItem(item)

    suspend fun deleteBoughtItems() =
        groceryDao.deleteBoughtItems()

    suspend fun clearAll() =
        groceryDao.clearAll()

    /**
     * Toggles bought state. When marked as bought, automatically transfers/adds the food
     * to the Fridge Inventory!
     * Returns true if transferred to fridge.
     */
    suspend fun toggleBought(item: GroceryItemEntity): Boolean {
        val nextBought = !item.isBought
        groceryDao.updateItem(item.copy(isBought = nextBought))

        if (nextBought && dayPlanDao != null) {
            val grams = item.quantityGrams.coerceAtLeast(100)
            val existing = dayPlanDao.findFridgeItem(item.name)
            if (existing != null) {
                dayPlanDao.updateFridgeItem(existing.copy(quantityGrams = existing.quantityGrams + grams))
            } else {
                dayPlanDao.insertFridgeItem(
                    FridgeItemEntity(
                        name = item.name,
                        quantityGrams = grams,
                        category = item.category,
                        risk = item.risk,
                        notes = null
                    )
                )
            }
            return true
        }
        return false
    }

    /**
     * Reads tomorrow's active meal plan, extracts exact net raw weights,
     * aggregates duplicate items, categorizes them into Butcher, Produce, Dry Goods,
     * Roaster / Nuts, and saves to grocery database.
     */
    suspend fun generateFromTomorrowPlan(meals: List<MealLogEntity>): Int {
        if (meals.isEmpty()) return 0

        val aggregated = mutableMapOf<String, Pair<Int, String>>() // Name -> (Grams, Category)

        for (meal in meals) {
            val subItems = meal.foodName.split("+", "&", "avec")
            for (rawSub in subItems) {
                val clean = rawSub.replace("\\([0-9]+g\\)".toRegex(), "").trim()
                if (clean.isBlank()) continue

                val classification = FodmapClassifier.classify(clean)
                val estimatedGrams = meal.grams / subItems.size.coerceAtLeast(1)
                val existing = aggregated[clean]
                val newGrams = (existing?.first ?: 0) + estimatedGrams
                aggregated[clean] = Pair(newGrams, classification.category)
            }
        }

        var insertedCount = 0
        for ((name, data) in aggregated) {
            val (grams, category) = data
            val classification = FodmapClassifier.classify(name)
            val entity = GroceryItemEntity(
                name = name,
                quantity = "${grams}g",
                quantityGrams = grams,
                category = category,
                estimatedPrice = estimatePrice(name, grams),
                risk = classification.risk,
                isBought = false
            )
            groceryDao.insertItem(entity)
            insertedCount++
        }
        return insertedCount
    }

    private fun estimatePrice(name: String, grams: Int): Double {
        val lower = name.lowercase()
        val kg = grams / 1000.0
        return when {
            containsAny(lower, "poulet", "dinde", "chicken", "turkey", "pollo") -> (65.0 * kg).coerceAtLeast(10.0)
            containsAny(lower, "boeuf", "beef", "kefta", "steak", "carne") -> (110.0 * kg).coerceAtLeast(15.0)
            containsAny(lower, "oeuf", "egg", "ei", "huevo") -> 18.0
            containsAny(lower, "thon", "sardine", "tuna", "atun") -> 12.0
            containsAny(lower, "riz", "rice", "reis", "arroz") -> (18.0 * kg).coerceAtLeast(5.0)
            containsAny(lower, "pomme de terre", "potato", "kartoffel", "patata") -> (8.0 * kg).coerceAtLeast(4.0)
            containsAny(lower, "avoine", "oat", "hafer", "avena") -> (22.0 * kg).coerceAtLeast(6.0)
            containsAny(lower, "cacahuete", "peanut butter", "erdnuss") -> 35.0
            containsAny(lower, "huile", "oil", "ol", "aceite", "zit") -> 75.0
            else -> (25.0 * kg).coerceAtLeast(5.0)
        }
    }

    private fun containsAny(text: String, vararg keywords: String): Boolean {
        return keywords.any { text.contains(it) }
    }
}
