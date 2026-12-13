package com.fodmapbulk.app.data.local

import androidx.room.Dao
import androidx.room.Delete
import androidx.room.Entity
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.PrimaryKey
import androidx.room.Query
import androidx.room.Update
import com.fodmapbulk.app.domain.model.FodmapRisk
import kotlinx.coroutines.flow.Flow

@Entity(tableName = "fridge_items")
data class FridgeItemEntity(
    @PrimaryKey(autoGenerate = true)
    val id: Long = 0,
    val name: String,
    val quantityGrams: Int = 100,
    val category: String = "Pantry",
    val risk: FodmapRisk = FodmapRisk.GREEN,
    val notes: String? = null
)

@Entity(tableName = "day_plan_meals")
data class DayPlanMealEntity(
    @PrimaryKey(autoGenerate = true)
    val id: Long = 0,
    val date: String, // e.g. YYYY-MM-DD
    val mealType: String, // "Breakfast", "Mid-Day", "Lunch", "Pre-Gym", "Dinner", "Snacks"
    val foodName: String,
    val grams: Int,
    val calories: Float,
    val protein: Float,
    val carbs: Float,
    val fat: Float,
    val stackingLoad: Float,
    val risk: FodmapRisk,
    val fodmapStatusTag: String = "PHASE_1_GREEN",
    val timestamp: Long = System.currentTimeMillis(),
    val foodSourceType: String? = null,
    val foodSourceId: String? = null,
    val isEstimated: Boolean = false
)

@Dao
interface DayPlanDao {
    @Query("SELECT * FROM fridge_items ORDER BY name ASC")
    fun getAllFridgeItems(): Flow<List<FridgeItemEntity>>

    @Query("SELECT * FROM fridge_items WHERE lower(name) = lower(:name) LIMIT 1")
    suspend fun findFridgeItem(name: String): FridgeItemEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertFridgeItem(item: FridgeItemEntity): Long

    @Update
    suspend fun updateFridgeItem(item: FridgeItemEntity)

    @Delete
    suspend fun deleteFridgeItem(item: FridgeItemEntity)

    @Query("SELECT * FROM day_plan_meals WHERE date = :date ORDER BY id ASC")
    fun getMealsForDate(date: String): Flow<List<DayPlanMealEntity>>

    @Query("SELECT * FROM day_plan_meals WHERE date = :date ORDER BY id ASC")
    suspend fun getMealsForDateDirect(date: String): List<DayPlanMealEntity>

    @Query("SELECT * FROM day_plan_meals ORDER BY date DESC, id ASC")
    suspend fun getAllMealsDirect(): List<DayPlanMealEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertMeal(meal: DayPlanMealEntity): Long

    @Delete
    suspend fun deleteMeal(meal: DayPlanMealEntity)

    @Query("DELETE FROM day_plan_meals WHERE date = :date")
    suspend fun clearMealsForDate(date: String)
}
