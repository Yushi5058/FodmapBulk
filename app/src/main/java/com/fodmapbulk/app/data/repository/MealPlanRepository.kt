package com.fodmapbulk.app.data.repository

import com.fodmapbulk.app.data.local.DayPlanDao
import com.fodmapbulk.app.data.local.DayPlanMealEntity
import com.fodmapbulk.app.data.local.FridgeItemEntity
import com.fodmapbulk.app.data.local.MealLogDao
import com.fodmapbulk.app.data.local.MealLogEntity
import com.fodmapbulk.app.domain.model.FodmapRisk
import kotlinx.coroutines.flow.Flow
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale

class MealPlanRepository(
    private val dayPlanDao: DayPlanDao,
    private val mealLogDao: MealLogDao
) {
    fun getMealsForDate(date: String): Flow<List<DayPlanMealEntity>> =
        dayPlanDao.getMealsForDate(date)

    fun getMealLogsForDate(date: String): Flow<List<MealLogEntity>> =
        mealLogDao.getMealsForDate(date)

    fun getTomorrowMeals(): Flow<List<MealLogEntity>> {
        val sdf = SimpleDateFormat("yyyy-MM-dd", Locale.getDefault())
        val cal = Calendar.getInstance().apply { add(Calendar.DAY_OF_YEAR, 1) }
        val tomorrow = sdf.format(cal.time)
        return mealLogDao.getTomorrowMeals(tomorrow)
    }

    fun getAllFridgeItems(): Flow<List<FridgeItemEntity>> =
        dayPlanDao.getAllFridgeItems()

    suspend fun insertMeal(meal: DayPlanMealEntity): Long {
        val res = dayPlanDao.insertMeal(meal)
        // Sync with meal_logs for assistant & grocery integration
        mealLogDao.insertMeal(
            MealLogEntity(
                date = meal.date,
                mealNumber = when {
                    meal.mealType.contains("1") || meal.mealType.contains("Breakfast", ignoreCase = true) -> 1
                    meal.mealType.contains("2") || meal.mealType.contains("Morning", ignoreCase = true) -> 2
                    meal.mealType.contains("3") || meal.mealType.contains("Lunch", ignoreCase = true) -> 3
                    meal.mealType.contains("4") || meal.mealType.contains("Pre-Workout", ignoreCase = true) -> 4
                    meal.mealType.contains("5") || meal.mealType.contains("Dinner", ignoreCase = true) -> 5
                    else -> 6
                },
                mealName = meal.mealType,
                foodName = meal.foodName,
                grams = meal.grams,
                calories = meal.calories,
                protein = meal.protein,
                carbs = meal.carbs,
                fat = meal.fat,
                stackingLoad = meal.stackingLoad,
                risk = meal.risk
            )
        )
        return res
    }

    suspend fun logMealDirectly(
        date: String,
        mealNumber: Int,
        mealName: String,
        foodName: String,
        grams: Int,
        calories: Float,
        protein: Float,
        carbs: Float,
        fat: Float,
        risk: FodmapRisk = FodmapRisk.GREEN
    ): Long {
        val entity = MealLogEntity(
            date = date,
            mealNumber = mealNumber,
            mealName = mealName,
            foodName = foodName,
            grams = grams,
            calories = calories,
            protein = protein,
            carbs = carbs,
            fat = fat,
            stackingLoad = if (risk == FodmapRisk.GREEN) 0.5f else 1.0f,
            risk = risk
        )
        val id = mealLogDao.insertMeal(entity)
        dayPlanDao.insertMeal(
            DayPlanMealEntity(
                date = date,
                mealType = mealName,
                foodName = foodName,
                grams = grams,
                calories = calories,
                protein = protein,
                carbs = carbs,
                fat = fat,
                stackingLoad = entity.stackingLoad,
                risk = risk
            )
        )
        return id
    }

    suspend fun deleteMeal(meal: DayPlanMealEntity) {
        dayPlanDao.deleteMeal(meal)
    }

    suspend fun clearMealsForDate(date: String) {
        dayPlanDao.clearMealsForDate(date)
        mealLogDao.clearMealsForDate(date)
    }

    suspend fun insertFridgeItem(item: FridgeItemEntity): Long =
        dayPlanDao.insertFridgeItem(item)

    suspend fun deleteFridgeItem(item: FridgeItemEntity) =
        dayPlanDao.deleteFridgeItem(item)
}

