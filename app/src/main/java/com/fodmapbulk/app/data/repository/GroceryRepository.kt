package com.fodmapbulk.app.data.repository

import com.fodmapbulk.app.data.local.GroceryDao
import com.fodmapbulk.app.data.local.GroceryItemEntity
import com.fodmapbulk.app.data.local.MealLogEntity
import com.fodmapbulk.app.domain.model.FodmapRisk
import kotlinx.coroutines.flow.Flow

class GroceryRepository(private val groceryDao: GroceryDao) {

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
     * Reads tomorrow's active meal plan, extracts exact net raw weights,
     * aggregates duplicate items, categorizes them into Butcher, Produce, Dry Goods,
     * Roaster / Nuts, and saves to grocery database.
     */
    suspend fun generateFromTomorrowPlan(meals: List<MealLogEntity>): Int {
        if (meals.isEmpty()) return 0

        val aggregated = mutableMapOf<String, Pair<Int, String>>() // Name -> (Grams, Category)

        for (meal in meals) {
            // Split if food contains combinations (e.g. "Oats (50g) + Peanut Butter")
            val subItems = meal.foodName.split("+", "&", "avec")
            for (rawSub in subItems) {
                val clean = rawSub.replace("\\([0-9]+g\\)".toRegex(), "").trim()
                if (clean.isBlank()) continue

                val category = categorizeFood(clean)
                val estimatedGrams = meal.grams / subItems.size.coerceAtLeast(1)
                val existing = aggregated[clean]
                val newGrams = (existing?.first ?: 0) + estimatedGrams
                aggregated[clean] = Pair(newGrams, category)
            }
        }

        var insertedCount = 0
        for ((name, data) in aggregated) {
            val (grams, category) = data
            val entity = GroceryItemEntity(
                name = name,
                quantity = "${grams}g",
                quantityGrams = grams,
                category = category,
                estimatedPrice = estimatePrice(name, grams),
                risk = FodmapRisk.GREEN,
                isBought = false
            )
            groceryDao.insertItem(entity)
            insertedCount++
        }
        return insertedCount
    }

    private fun categorizeFood(name: String): String {
        val lower = name.lowercase()
        return when {
            containsAny(lower, "poulet", "chicken", "dinde", "turkey", "boeuf", "beef", "kefta", "viande", "oeuf", "egg", "thon", "tuna", "sardine", "saumon", "salmon") ->
                "Butcher / Meat & Protein"
            containsAny(lower, "pomme de terre", "potato", "carotte", "carrot", "courgette", "zucchini", "concombre", "cucumber", "tomate", "tomato", "banane", "banana", "clementine", "orange", "fraise") ->
                "Produce (Vegetables & Fruits)"
            containsAny(lower, "riz", "rice", "avoine", "oat", "galette", "rice cake", "quinoa", "cornflakes", "ebly") ->
                "Dry Goods & Grains"
            containsAny(lower, "cacahuete", "peanut", "amande", "almond", "noix", "walnut", "graine", "seed", "chia", "huile", "oil", "zit") ->
                "Roaster / Nuts, Seeds & Oils"
            containsAny(lower, "fromage", "cheese", "lait", "milk", "edam", "gouda", "cheddar", "parmesan") ->
                "Dairy & Hard Cheeses"
            else -> "Dry Goods & Staples"
        }
    }

    private fun estimatePrice(name: String, grams: Int): Double {
        val lower = name.lowercase()
        val kg = grams / 1000.0
        return when {
            containsAny(lower, "poulet", "dinde", "chicken", "turkey") -> (65.0 * kg).coerceAtLeast(10.0)
            containsAny(lower, "boeuf", "beef", "kefta") -> (110.0 * kg).coerceAtLeast(15.0)
            containsAny(lower, "oeuf", "egg") -> 18.0
            containsAny(lower, "thon", "sardine") -> 12.0
            containsAny(lower, "riz", "rice") -> (18.0 * kg).coerceAtLeast(5.0)
            containsAny(lower, "pomme de terre", "potato") -> (8.0 * kg).coerceAtLeast(4.0)
            containsAny(lower, "avoine", "oat") -> (22.0 * kg).coerceAtLeast(6.0)
            containsAny(lower, "cacahuete", "peanut butter") -> 35.0
            containsAny(lower, "huile", "oil", "zit") -> 75.0
            else -> 15.0
        }
    }

    private fun containsAny(text: String, vararg keywords: String): Boolean =
        keywords.any { text.contains(it) }
}

