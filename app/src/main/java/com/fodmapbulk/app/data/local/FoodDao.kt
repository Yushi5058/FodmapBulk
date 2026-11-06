package com.fodmapbulk.app.data.local

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import kotlinx.coroutines.flow.Flow

@Dao
interface FoodDao {
    @Query("SELECT * FROM foods ORDER BY nameEn ASC")
    fun getAllFoods(): Flow<List<FoodEntity>>

    @Query("SELECT * FROM foods WHERE nameEn LIKE '%' || :query || '%' OR IFNULL(nameFr,'') LIKE '%' || :query || '%' ORDER BY nameEn ASC")
    fun searchFoods(query: String): Flow<List<FoodEntity>>

    @Query("SELECT * FROM foods WHERE category = :category AND (nameEn LIKE '%' || :query || '%' OR IFNULL(nameFr,'') LIKE '%' || :query || '%') ORDER BY nameEn ASC")
    fun searchFoodsWithCategory(query: String, category: String): Flow<List<FoodEntity>>

    @Query("SELECT DISTINCT category FROM foods ORDER BY category ASC")
    fun getCategories(): Flow<List<String>>

    @Query("SELECT * FROM foods WHERE id = :id")
    suspend fun getById(id: Long): FoodEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(food: FoodEntity): Long

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAll(foods: List<FoodEntity>)

    @Query("SELECT COUNT(*) FROM foods")
    suspend fun count(): Int

    @Query("DELETE FROM foods")
    suspend fun deleteAll()
}
