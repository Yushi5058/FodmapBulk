package com.fodmapbulk.app.domain.assistant

import com.fodmapbulk.app.data.local.FoodDao
import com.fodmapbulk.app.data.local.FoodEntity
import com.fodmapbulk.app.data.local.MealLogDao
import com.fodmapbulk.app.data.local.MealLogEntity
import com.fodmapbulk.app.data.remote.OpenFoodFactsApi
import com.fodmapbulk.app.data.repository.GroceryRepository
import com.fodmapbulk.app.domain.engine.FodmapRuleEngine
import com.fodmapbulk.app.domain.model.FodmapRisk
import kotlinx.coroutines.flow.first
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale

class ToolRegistry(
    private val foodDao: FoodDao,
    private val openFoodFactsApi: OpenFoodFactsApi,
    private val mealLogDao: MealLogDao,
    private val groceryRepository: GroceryRepository
) {

    /**
     * Tool 1: Query Local Room Food Database
     */
    suspend fun queryFoodDatabase(query: String): List<FoodEntity> {
        val clean = query.trim()
        if (clean.isBlank()) return emptyList()
        return foodDao.searchFoods(clean).first()
    }

    /**
     * Tool 2: Query Open Food Facts API Client
     */
    suspend fun queryOpenFoodFacts(barcode: String): Result<ToolOFFProductResult> {
        return try {
            val response = openFoodFactsApi.getProduct(barcode.trim())
            if (response.status == 1 && response.product != null) {
                val p = response.product
                val name = p.productName ?: p.productNameFr ?: "Product ($barcode)"
                val ing = p.ingredientsText ?: p.ingredientsTextFr ?: ""
                val analysis = FodmapRuleEngine.analyzePackaged(ing, name)
                Result.success(
                    ToolOFFProductResult(
                        barcode = barcode,
                        productName = name,
                        ingredients = ing,
                        risk = analysis.risk,
                        flaggedTriggers = analysis.flaggedTriggers,
                        notes = analysis.clinicalNotes
                    )
                )
            } else {
                Result.failure(Exception("Product not found on Open Food Facts for barcode $barcode"))
            }
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    /**
     * Tool 3: Query Active Day Meal Plan & Calorie/Macro Progress
     */
    suspend fun queryDailyProgress(date: String = getTodayDate()): ToolDailyProgressResult {
        val meals = mealLogDao.getMealsForDate(date).first()
        val cals = meals.sumOf { it.calories.toDouble() }.toFloat()
        val prot = meals.sumOf { it.protein.toDouble() }.toFloat()
        val carbs = meals.sumOf { it.carbs.toDouble() }.toFloat()
        val fat = meals.sumOf { it.fat.toDouble() }.toFloat()
        val stacking = meals.sumOf { it.stackingLoad.toDouble() }.toFloat()

        return ToolDailyProgressResult(
            date = date,
            totalMealsLogged = meals.size,
            caloriesConsumed = cals,
            proteinConsumed = prot,
            carbsConsumed = carbs,
            fatConsumed = fat,
            stackingScore = stacking,
            meals = meals
        )
    }

    /**
     * Tool 4: Query and Execute Automated Day-Ahead Grocery List Generator
     */
    suspend fun generateDayAheadGrocery(tomorrowDate: String = getTomorrowDate()): ToolGroceryGenerationResult {
        val tomorrowMeals = mealLogDao.getTomorrowMeals(tomorrowDate).first()
        val addedCount = groceryRepository.generateFromTomorrowPlan(tomorrowMeals)
        return ToolGroceryGenerationResult(
            targetDate = tomorrowDate,
            mealsAnalyzed = tomorrowMeals.size,
            itemsAdded = addedCount
        )
    }

    private fun getTodayDate(): String =
        SimpleDateFormat("yyyy-MM-dd", Locale.getDefault()).format(Date())

    private fun getTomorrowDate(): String {
        val cal = Calendar.getInstance().apply { add(Calendar.DAY_OF_YEAR, 1) }
        return SimpleDateFormat("yyyy-MM-dd", Locale.getDefault()).format(cal.time)
    }
}

data class ToolOFFProductResult(
    val barcode: String,
    val productName: String,
    val ingredients: String,
    val risk: FodmapRisk,
    val flaggedTriggers: List<String>,
    val notes: String
)

data class ToolDailyProgressResult(
    val date: String,
    val totalMealsLogged: Int,
    val caloriesConsumed: Float,
    val proteinConsumed: Float,
    val carbsConsumed: Float,
    val fatConsumed: Float,
    val stackingScore: Float,
    val meals: List<MealLogEntity>
)

data class ToolGroceryGenerationResult(
    val targetDate: String,
    val mealsAnalyzed: Int,
    val itemsAdded: Int
)

