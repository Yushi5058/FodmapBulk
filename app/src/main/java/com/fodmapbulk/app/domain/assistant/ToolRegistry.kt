package com.fodmapbulk.app.domain.assistant

import com.fodmapbulk.app.data.local.DayPlanDao
import com.fodmapbulk.app.data.local.DayPlanMealEntity
import com.fodmapbulk.app.data.local.FoodDao
import com.fodmapbulk.app.data.local.FoodEntity
import com.fodmapbulk.app.data.local.FridgeItemEntity
import com.fodmapbulk.app.data.local.GroceryDao
import com.fodmapbulk.app.data.local.GroceryItemEntity
import com.fodmapbulk.app.data.local.MealLogDao
import com.fodmapbulk.app.data.local.MealLogEntity
import com.fodmapbulk.app.data.local.UserSettingsDao
import com.fodmapbulk.app.data.local.UserSettingsEntity
import com.fodmapbulk.app.data.remote.OpenFoodFactsApi
import com.fodmapbulk.app.data.repository.GroceryRepository
import com.fodmapbulk.app.data.repository.MealPlanRepository
import com.fodmapbulk.app.domain.engine.FodmapClassifier
import com.fodmapbulk.app.domain.engine.FodmapRuleEngine
import com.fodmapbulk.app.domain.model.FodmapRisk
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.firstOrNull
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale

class ToolRegistry(
    private val foodDao: FoodDao,
    private val openFoodFactsApi: OpenFoodFactsApi,
    private val mealLogDao: MealLogDao,
    private val groceryRepository: GroceryRepository,
    private val dayPlanDao: DayPlanDao? = null,
    private val mealPlanRepository: MealPlanRepository? = null,
    private val userSettingsDao: UserSettingsDao? = null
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
     * Tool 4: Generate Day-Ahead Grocery List from Tomorrow's Plan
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

    /**
     * Tool 5: Agentic Action - Add Item to Grocery List
     */
    suspend fun addGroceryItem(
        name: String,
        quantity: String = "100g",
        price: Double? = null
    ): GroceryItemEntity {
        val known = foodDao.getAllFoods().first()
        val classification = FodmapClassifier.classify(name, known)
        val grams = quantity.filter { it.isDigit() }.toIntOrNull() ?: 100

        val entity = GroceryItemEntity(
            name = name.trim(),
            quantity = quantity,
            quantityGrams = grams,
            category = classification.category,
            estimatedPrice = price,
            risk = classification.risk,
            isBought = false
        )
        groceryRepository.insertItem(entity)
        return entity
    }

    /**
     * Tool 6: Agentic Action - Add Item to Fridge Inventory
     */
    suspend fun addFridgeItem(
        name: String,
        grams: Int = 200,
        notes: String? = null
    ): FridgeItemEntity? {
        val known = foodDao.getAllFoods().first()
        val classification = FodmapClassifier.classify(name, known)

        val entity = FridgeItemEntity(
            name = name.trim(),
            quantityGrams = grams.coerceAtLeast(10),
            category = classification.category,
            risk = classification.risk,
            notes = notes
        )
        dayPlanDao?.insertFridgeItem(entity)
        return entity
    }

    /**
     * Tool 7: Agentic Action - Query Fridge Inventory
     */
    suspend fun queryFridge(): List<FridgeItemEntity> {
        return dayPlanDao?.getAllFridgeItems()?.firstOrNull() ?: emptyList()
    }

    /**
     * Tool 8: Agentic Action - Log Meal to Plan
     */
    suspend fun logMealDirectly(
        date: String = getTodayDate(),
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
        return mealPlanRepository?.logMealDirectly(
            date = date,
            mealNumber = mealNumber,
            mealName = mealName,
            foodName = foodName,
            grams = grams,
            calories = calories,
            protein = protein,
            carbs = carbs,
            fat = fat,
            risk = risk
        ) ?: run {
            mealLogDao.insertMeal(
                MealLogEntity(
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
            )
        }
    }

    /**
     * Tool 9: Agentic Action - Build Plan from Fridge
     */
    suspend fun buildPlanFromFridge(date: String = getTodayDate()): List<DayPlanMealEntity> {
        val fridge = queryFridge()
        if (fridge.isEmpty()) return emptyList()

        val settings = userSettingsDao?.getSettingsFlow()?.firstOrNull() ?: UserSettingsEntity.default()
        val targetCalories = settings.getEffectiveTargetCalories()
        val numMeals = settings.numberOfMeals.coerceIn(3, 6)
        val calsPerMeal = targetCalories.toFloat() / numMeals

        mealPlanRepository?.clearMealsForDate(date)

        val mealNames = when (numMeals) {
            3 -> listOf("Breakfast", "Lunch", "Dinner")
            4 -> listOf("Breakfast", "Lunch", "Pre-Workout Snack", "Dinner")
            5 -> listOf("Breakfast", "Lunch", "Pre-Workout Snack", "Dinner", "Evening Meal")
            else -> listOf("Breakfast", "Morning Snack", "Lunch", "Pre-Workout", "Dinner", "Evening Snack")
        }

        val generated = mutableListOf<DayPlanMealEntity>()
        for (i in 0 until numMeals) {
            val item = fridge.getOrNull(i % fridge.size) ?: fridge.first()
            val meal = DayPlanMealEntity(
                date = date,
                mealType = mealNames[i],
                foodName = "${item.name} (${item.quantityGrams}g)",
                grams = item.quantityGrams,
                calories = calsPerMeal,
                protein = (settings.getEffectiveTargetProtein().toFloat() / numMeals),
                carbs = (settings.getEffectiveTargetCarbs().toFloat() / numMeals),
                fat = (settings.getEffectiveTargetFat().toFloat() / numMeals),
                stackingLoad = 0.60f,
                risk = item.risk
            )
            mealPlanRepository?.insertMeal(meal)
            generated.add(meal)
        }
        return generated
    }

    suspend fun getUserProfile(): UserSettingsEntity {
        return userSettingsDao?.getSettingsFlow()?.firstOrNull() ?: UserSettingsEntity.default()
    }

    /**
     * Tool 10: Dynamic Re-balancing - Update Remaining Meals for Today.
     * Rebuilds future slots using fridge inventory ONLY. When the fridge is empty it leaves the
     * existing plan untouched and returns a clear message instead of inventing non-fridge staples.
     */
    suspend fun updateRemainingMealsForToday(
        justLoggedMealType: String,
        date: String = getTodayDate()
    ): ToolRemainingMealsResult {
        val currentMeals = dayPlanDao?.getMealsForDate(date)?.firstOrNull() ?: emptyList()
        val settings = userSettingsDao?.getSettingsFlow()?.firstOrNull() ?: UserSettingsEntity.default()

        val targetCalories = settings.getEffectiveTargetCalories().toFloat()
        val targetProtein = settings.getEffectiveTargetProtein().toFloat()
        val targetCarbs = settings.getEffectiveTargetCarbs().toFloat()
        val targetFat = settings.getEffectiveTargetFat().toFloat()

        val consumedCalories = currentMeals.sumOf { it.calories.toDouble() }.toFloat()
        val consumedProtein = currentMeals.sumOf { it.protein.toDouble() }.toFloat()
        val consumedCarbs = currentMeals.sumOf { it.carbs.toDouble() }.toFloat()
        val consumedFat = currentMeals.sumOf { it.fat.toDouble() }.toFloat()

        val remainingCalories = (targetCalories - consumedCalories).coerceAtLeast(0f)
        val remainingProtein = (targetProtein - consumedProtein).coerceAtLeast(0f)
        val remainingCarbs = (targetCarbs - consumedCarbs).coerceAtLeast(0f)
        val remainingFat = (targetFat - consumedFat).coerceAtLeast(0f)

        val normType = justLoggedMealType.lowercase()
        val remainingSlots = when {
            normType.contains("breakfast") || (normType.contains("dejeuner") && normType.contains("petit")) -> {
                listOf("Lunch", "Pre-Workout Snack", "Dinner")
            }
            normType.contains("lunch") || normType.contains("midi") || normType.contains("dejeuner") -> {
                listOf("Pre-Workout Snack", "Dinner")
            }
            normType.contains("snack") || normType.contains("gouter") || normType.contains("collation") || normType.contains("pre-workout") -> {
                listOf("Dinner")
            }
            normType.contains("dinner") || normType.contains("diner") || normType.contains("soir") -> {
                emptyList()
            }
            else -> listOf("Pre-Workout Snack", "Dinner")
        }

        if (remainingSlots.isEmpty() || remainingCalories < 150f) {
            return ToolRemainingMealsResult(
                emptyList(),
                "🎉 No future meals needed — today's target plan is already covered."
            )
        }

        val fridge = queryFridge()
        if (fridge.isEmpty()) {
            return ToolRemainingMealsResult(
                emptyList(),
                "⚠️ Your Pantry is empty — I can't rebuild remaining meals from non-pantry foods. " +
                    "Add ingredients to the Pantry first, then ask me to rebalance again."
            )
        }

        for (meal in currentMeals) {
            if (remainingSlots.any { it.equals(meal.mealType, ignoreCase = true) }) {
                dayPlanDao?.deleteMeal(meal)
            }
        }

        val numRemaining = remainingSlots.size
        val caloriesPerSlot = remainingCalories / numRemaining
        val proteinPerSlot = remainingProtein / numRemaining
        val carbsPerSlot = remainingCarbs / numRemaining
        val fatPerSlot = remainingFat / numRemaining

        val updatedMeals = mutableListOf<DayPlanMealEntity>()
        for ((index, slot) in remainingSlots.withIndex()) {
            val item = fridge[index % fridge.size]
            val grams = item.quantityGrams.coerceAtLeast(10)
            val newMeal = DayPlanMealEntity(
                date = date,
                mealType = slot,
                foodName = "${item.name} (${grams}g)",
                grams = grams,
                calories = caloriesPerSlot,
                protein = proteinPerSlot,
                carbs = carbsPerSlot,
                fat = fatPerSlot,
                stackingLoad = 0.55f,
                risk = item.risk
            )
            dayPlanDao?.insertMeal(newMeal)
            updatedMeals.add(newMeal)
        }

        return ToolRemainingMealsResult(
            updatedMeals,
            "✅ Rebalanced ${updatedMeals.size} remaining meals using only your Pantry inventory."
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

data class ToolRemainingMealsResult(
    val meals: List<DayPlanMealEntity>,
    val message: String? = null
)
