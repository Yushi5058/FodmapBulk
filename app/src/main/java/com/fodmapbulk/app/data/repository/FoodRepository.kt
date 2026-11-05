package com.fodmapbulk.app.data.repository

import com.fodmapbulk.app.data.local.FoodDao
import com.fodmapbulk.app.data.local.FoodEntity
import kotlinx.coroutines.flow.Flow

class FoodRepository(private val foodDao: FoodDao) {
    val foods: Flow<List<FoodEntity>> = foodDao.getAllFoods()

    fun search(query: String): Flow<List<FoodEntity>> {
        return if (query.isBlank()) foods else foodDao.searchFoods(query.trim())
    }

    suspend fun getById(id: Long): FoodEntity? = foodDao.getById(id)
}
