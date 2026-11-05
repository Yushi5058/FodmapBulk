package com.fodmapbulk.app.data.repository

import com.fodmapbulk.app.data.local.FoodDao
import com.fodmapbulk.app.data.local.FoodEntity
import kotlinx.coroutines.flow.Flow

class FoodRepository(private val foodDao: FoodDao) {
    val foods: Flow<List<FoodEntity>> = foodDao.getAllFoods()
    val categories: Flow<List<String>> = foodDao.getCategories()

    fun search(query: String, category: String? = null): Flow<List<FoodEntity>> {
        val cleanQuery = query.trim()
        return if (category != null && category.isNotBlank() && category != "All") {
            foodDao.searchFoodsWithCategory(cleanQuery, category)
        } else if (cleanQuery.isBlank()) {
            foods
        } else {
            foodDao.searchFoods(cleanQuery)
        }
    }

    suspend fun getById(id: Long): FoodEntity? = foodDao.getById(id)
}
