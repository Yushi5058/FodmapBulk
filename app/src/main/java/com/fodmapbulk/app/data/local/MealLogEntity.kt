package com.fodmapbulk.app.data.local

import androidx.room.Dao
import androidx.room.Delete
import androidx.room.Entity
import androidx.room.Index
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.PrimaryKey
import androidx.room.Query
import androidx.room.Update
import com.fodmapbulk.app.domain.model.FodmapRisk
import kotlinx.coroutines.flow.Flow

@Entity(
    tableName = "meal_logs",
    indices = [Index("date"), Index("isTomorrowPlan")]
)
data class MealLogEntity(
    @PrimaryKey(autoGenerate = true)
    val id: Long = 0,
    val date: String, // YYYY-MM-DD
    val mealNumber: Int, // 1, 2, 3, 4, etc.
    val mealName: String, // "Breakfast", "Lunch", "Pre-workout", "Dinner", "Snack"
    val foodName: String,
    val grams: Int,
    val calories: Float,
    val protein: Float,
    val carbs: Float,
    val fat: Float,
    val stackingLoad: Float = 0.5f,
    val risk: FodmapRisk = FodmapRisk.GREEN,
    val isTomorrowPlan: Boolean = false,
    val timestamp: Long = System.currentTimeMillis()
)

@Dao
interface MealLogDao {
    @Query("SELECT * FROM meal_logs WHERE date = :date ORDER BY mealNumber ASC, id ASC")
    fun getMealsForDate(date: String): Flow<List<MealLogEntity>>

    @Query("SELECT * FROM meal_logs WHERE isTomorrowPlan = 1 OR date = :tomorrowDate ORDER BY mealNumber ASC")
    fun getTomorrowMeals(tomorrowDate: String): Flow<List<MealLogEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertMeal(meal: MealLogEntity): Long

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAll(meals: List<MealLogEntity>)

    @Update
    suspend fun updateMeal(meal: MealLogEntity)

    @Delete
    suspend fun deleteMeal(meal: MealLogEntity)

    @Query("DELETE FROM meal_logs WHERE date = :date")
    suspend fun clearMealsForDate(date: String)

    @Query("SELECT SUM(calories) FROM meal_logs WHERE date = :date")
    suspend fun getTotalCaloriesForDate(date: String): Float?

    @Query(
        """
        SELECT date,
               SUM(calories) AS calories,
               SUM(protein) AS protein,
               SUM(carbs) AS carbs,
               SUM(fat) AS fat,
               SUM(stackingLoad) AS stackingLoad,
               COUNT(id) AS mealCount
        FROM meal_logs
        WHERE isTomorrowPlan = 0
        GROUP BY date
        ORDER BY date ASC
        """
    )
    fun observeDailyTotals(): Flow<List<DailyNutritionAggregate>>
}

