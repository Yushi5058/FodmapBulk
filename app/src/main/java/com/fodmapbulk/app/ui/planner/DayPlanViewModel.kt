package com.fodmapbulk.app.ui.planner

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.fodmapbulk.app.FodmapBulkApp
import com.fodmapbulk.app.data.local.ChallengeStateDao
import com.fodmapbulk.app.data.local.ChallengeStateEntity
import com.fodmapbulk.app.data.local.DayPlanDao
import com.fodmapbulk.app.data.local.DayPlanMealEntity
import com.fodmapbulk.app.data.local.FridgeItemEntity
import com.fodmapbulk.app.data.local.LocalProductEntity
import com.fodmapbulk.app.data.local.SavedMealDao
import com.fodmapbulk.app.data.local.SavedMealEntity
import com.fodmapbulk.app.data.local.UserSettingsDao
import com.fodmapbulk.app.data.local.UserSettingsEntity
import com.fodmapbulk.app.data.repository.MealPlanRepository
import com.fodmapbulk.app.data.repository.NutritionRepository
import com.fodmapbulk.app.domain.engine.DiarySlot
import com.fodmapbulk.app.domain.engine.FodmapCapGuardrailEngine
import com.fodmapbulk.app.domain.engine.FodmapClassifier
import com.fodmapbulk.app.domain.engine.GuardrailSummary
import com.fodmapbulk.app.domain.model.FodmapRisk
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale

data class DayPlanUiState(
    val selectedTab: Int = 0, // 0 = Tracker & Meals, 1 = Fridge Inventory, 2 = Daily Habits
    val selectedDate: String = SimpleDateFormat("yyyy-MM-dd", Locale.getDefault()).format(Date()),
    val showAddMealDialog: Boolean = false,
    val showAddFridgeDialog: Boolean = false,
    val showCustomFoodDialog: Boolean = false,
    val editingCustomFood: LocalProductEntity? = null,
    val quickLogProduct: LocalProductEntity? = null,
    val editingMeal: DayPlanMealEntity? = null,
    val isMealReminderActive: Boolean = true,
    val activeCycleDay: Int = 1, // 1, 2, or 3 of 3-Day Cycle
    val planGenerationMessage: String? = null,
    // Habits
    val habitWater: Boolean = false,
    val habitMealSpacing: Boolean = false,
    val habitDigestionWalk: Boolean = false,
    val habitGingerTea: Boolean = false,
    val habitEnzymes: Boolean = false
)

class DayPlanViewModel(
    private val dao: DayPlanDao,
    private val settingsDao: UserSettingsDao,
    private val mealPlanRepository: MealPlanRepository = FodmapBulkApp.container.mealPlanRepository,
    private val savedMealDao: SavedMealDao = FodmapBulkApp.container.savedMealDao,
    private val challengeStateDao: ChallengeStateDao = FodmapBulkApp.container.challengeStateDao,
    private val nutritionRepository: NutritionRepository = FodmapBulkApp.container.nutritionRepository
) : ViewModel() {
    private val _uiState = MutableStateFlow(DayPlanUiState())
    val uiState: StateFlow<DayPlanUiState> = _uiState.asStateFlow()

    val settings: StateFlow<UserSettingsEntity> = settingsDao.getSettingsFlow()
        .combine(MutableStateFlow(UserSettingsEntity.default())) { current, default ->
            current ?: default
        }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), UserSettingsEntity.default())

    val fridgeItems: StateFlow<List<FridgeItemEntity>> = dao.getAllFridgeItems()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    @OptIn(kotlinx.coroutines.ExperimentalCoroutinesApi::class)
    val meals: StateFlow<List<DayPlanMealEntity>> = _uiState.flatMapLatest { state ->
        dao.getMealsForDate(state.selectedDate)
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    val savedMeals: StateFlow<List<SavedMealEntity>> = savedMealDao.observeAll()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    val favoriteProducts: StateFlow<List<LocalProductEntity>> = nutritionRepository.favoriteProducts
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    val recentProducts: StateFlow<List<LocalProductEntity>> = nutritionRepository.recentProducts
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    val challengeState: StateFlow<ChallengeStateEntity> = challengeStateDao.observeState()
        .combine(MutableStateFlow(ChallengeStateEntity())) { current, default -> current ?: default }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), ChallengeStateEntity())

    val guardrailSummary: StateFlow<GuardrailSummary> = combine(meals, challengeState) { m, c ->
        FodmapCapGuardrailEngine.evaluate(m, c)
    }.stateIn(
        viewModelScope,
        SharingStarted.WhileSubscribed(5_000),
        FodmapCapGuardrailEngine.evaluate(emptyList(), null)
    )

    fun selectTab(tab: Int) {
        _uiState.update { it.copy(selectedTab = tab) }
    }

    fun openAddMealDialog() = _uiState.update { it.copy(showAddMealDialog = true) }
    fun closeAddMealDialog() = _uiState.update { it.copy(showAddMealDialog = false) }

    fun openEditMealDialog(meal: DayPlanMealEntity) = _uiState.update { it.copy(editingMeal = meal) }
    fun closeEditMealDialog() = _uiState.update { it.copy(editingMeal = null) }

    fun updateMeal(meal: DayPlanMealEntity, newGrams: Int, newCalories: Float, newProtein: Float, newCarbs: Float, newFat: Float) {
        viewModelScope.launch {
            val updated = meal.copy(
                grams = newGrams,
                calories = newCalories,
                protein = newProtein,
                carbs = newCarbs,
                fat = newFat
            )
            mealPlanRepository.insertMeal(updated)
            _uiState.update { it.copy(editingMeal = null) }
        }
    }

    fun toggleMealReminder() {
        _uiState.update {
            val next = !it.isMealReminderActive
            it.copy(
                isMealReminderActive = next,
                planGenerationMessage = if (next) "⏰ 4-Hour Meal Reminders Active (08:00, 12:00, 16:00, 20:00) for 3-Day Cycle" else "Reminders disabled"
            )
        }
    }

    fun selectCycleDay(day: Int) {
        val currentDay = _uiState.value.activeCycleDay
        _uiState.update { it.copy(activeCycleDay = day) }
        changeDate(day - currentDay)
    }

    fun dismissMessage() {
        _uiState.update { it.copy(planGenerationMessage = null) }
    }

    fun openAddFridgeDialog() = _uiState.update { it.copy(showAddFridgeDialog = true) }
    fun closeAddFridgeDialog() = _uiState.update { it.copy(showAddFridgeDialog = false) }

    fun openCustomFoodDialog(product: LocalProductEntity? = null) =
        _uiState.update { it.copy(showCustomFoodDialog = true, editingCustomFood = product) }

    fun closeCustomFoodDialog() =
        _uiState.update { it.copy(showCustomFoodDialog = false, editingCustomFood = null) }

    fun openQuickLogDialog(product: LocalProductEntity) =
        _uiState.update { it.copy(quickLogProduct = product) }

    fun closeQuickLogDialog() = _uiState.update { it.copy(quickLogProduct = null) }

    fun saveCustomFood(
        name: String,
        brand: String?,
        calories: Float,
        protein: Float,
        carbs: Float,
        fat: Float,
        servingGrams: Float?,
        servingLabel: String?,
        editing: LocalProductEntity?
    ) {
        viewModelScope.launch {
            nutritionRepository.saveCustomFood(
                name = name,
                brand = brand,
                caloriesPer100g = calories,
                proteinPer100g = protein,
                carbsPer100g = carbs,
                fatPer100g = fat,
                servingGrams = servingGrams,
                servingLabel = servingLabel,
                barcode = editing?.barcode,
                source = editing?.source ?: "CUSTOM",
                isEstimated = editing?.isEstimated ?: false
            )
            _uiState.update {
                it.copy(
                    showCustomFoodDialog = false,
                    editingCustomFood = null,
                    planGenerationMessage = "✓ Saved '${name.trim()}' to custom foods."
                )
            }
        }
    }

    fun deleteCustomFood(product: LocalProductEntity) {
        viewModelScope.launch {
            nutritionRepository.deleteCustomFood(product)
            _uiState.update { it.copy(planGenerationMessage = "Deleted '${product.productName}'.") }
        }
    }

    fun toggleFavorite(product: LocalProductEntity) {
        viewModelScope.launch { nutritionRepository.toggleFavorite(product) }
    }

    fun logProduct(product: LocalProductEntity, grams: Float, slot: DiarySlot) {
        viewModelScope.launch {
            nutritionRepository.logProduct(product, grams, slot, _uiState.value.selectedDate)
            _uiState.update {
                it.copy(
                    quickLogProduct = null,
                    planGenerationMessage = "✓ Logged ${grams.toInt()} g of ${product.productName} to ${slot.label}."
                )
            }
        }
    }

    fun toggleHabit(habitKey: String) {
        _uiState.update {
            when (habitKey) {
                "water" -> it.copy(habitWater = !it.habitWater)
                "spacing" -> it.copy(habitMealSpacing = !it.habitMealSpacing)
                "walk" -> it.copy(habitDigestionWalk = !it.habitDigestionWalk)
                "ginger" -> it.copy(habitGingerTea = !it.habitGingerTea)
                "enzymes" -> it.copy(habitEnzymes = !it.habitEnzymes)
                else -> it
            }
        }
    }

    fun changeDate(offsetDays: Int) {
        val sdf = SimpleDateFormat("yyyy-MM-dd", Locale.getDefault())
        try {
            val date = sdf.parse(_uiState.value.selectedDate) ?: Date()
            val cal = Calendar.getInstance().apply {
                time = date
                add(Calendar.DAY_OF_YEAR, offsetDays)
            }
            _uiState.update { it.copy(selectedDate = sdf.format(cal.time), planGenerationMessage = null) }
        } catch (_: Exception) {
            _uiState.update { it.copy(selectedDate = sdf.format(Date()), planGenerationMessage = null) }
        }
    }

    fun setToday() {
        val today = SimpleDateFormat("yyyy-MM-dd", Locale.getDefault()).format(Date())
        _uiState.update { it.copy(selectedDate = today, planGenerationMessage = null) }
    }

    fun addFridgeItem(name: String, grams: Int, category: String, risk: FodmapRisk, notes: String?) {
        viewModelScope.launch {
            dao.insertFridgeItem(
                FridgeItemEntity(
                    name = name.trim(),
                    quantityGrams = grams.coerceAtLeast(1),
                    category = category.trim().ifBlank { "Pantry" },
                    risk = risk,
                    notes = notes
                )
            )
            _uiState.update { it.copy(showAddFridgeDialog = false) }
        }
    }

    fun deleteFridgeItem(item: FridgeItemEntity) {
        viewModelScope.launch {
            dao.deleteFridgeItem(item)
        }
    }

    fun addMeal(
        mealType: String,
        foodName: String,
        grams: Int,
        calories: Float,
        protein: Float,
        carbs: Float,
        fat: Float,
        stackingLoad: Float = 0.5f,
        risk: FodmapRisk = FodmapRisk.GREEN
    ) {
        viewModelScope.launch {
            val statusTag = FodmapClassifier.classifyStatusTag(foodName)
            val newMeal = DayPlanMealEntity(
                date = _uiState.value.selectedDate,
                mealType = DiarySlot.normalize(mealType),
                foodName = foodName.trim(),
                grams = grams,
                calories = calories,
                protein = protein,
                carbs = carbs,
                fat = fat,
                stackingLoad = stackingLoad,
                risk = risk,
                fodmapStatusTag = statusTag.name
            )
            mealPlanRepository.insertMeal(newMeal)

            // Check if an active 24h challenge window was violated by high-FODMAP / unverified dairy
            val currentChallenge = challengeStateDao.getState()
            if (currentChallenge != null && currentChallenge.isActive && currentChallenge.lastDoseAtMillis > 0L) {
                val updatedMeals = meals.value + newMeal
                val eval = FodmapCapGuardrailEngine.evaluate(updatedMeals, currentChallenge)
                if (eval.challengeResetWarning != null) {
                    challengeStateDao.upsert(
                        currentChallenge.copy(resetWarningMessage = eval.challengeResetWarning)
                    )
                }
            }

            _uiState.update { it.copy(showAddMealDialog = false) }
        }
    }

    fun copyPreviousDay() {
        viewModelScope.launch {
            val sdf = SimpleDateFormat("yyyy-MM-dd", Locale.getDefault())
            val selected = _uiState.value.selectedDate
            val prevDate = try {
                val d = sdf.parse(selected) ?: Date()
                val cal = Calendar.getInstance().apply {
                    time = d
                    add(Calendar.DAY_OF_YEAR, -1)
                }
                sdf.format(cal.time)
            } catch (_: Exception) {
                return@launch
            }
            val prevMeals = dao.getMealsForDateDirect(prevDate)
            if (prevMeals.isEmpty()) {
                _uiState.update { it.copy(planGenerationMessage = "No meals found on $prevDate to copy.") }
                return@launch
            }
            for (m in prevMeals) {
                mealPlanRepository.insertMeal(m.copy(id = 0, date = selected, timestamp = System.currentTimeMillis()))
            }
            _uiState.update { it.copy(planGenerationMessage = "✓ Copied ${prevMeals.size} meals from $prevDate!") }
        }
    }

    fun saveMealAsReusable(meal: DayPlanMealEntity) {
        viewModelScope.launch {
            savedMealDao.insert(
                SavedMealEntity(
                    title = "${meal.foodName} (${meal.grams}g)",
                    mealType = meal.mealType,
                    foodName = meal.foodName,
                    grams = meal.grams,
                    calories = meal.calories,
                    protein = meal.protein,
                    carbs = meal.carbs,
                    fat = meal.fat,
                    stackingLoad = meal.stackingLoad,
                    risk = meal.risk,
                    fodmapStatusTag = meal.fodmapStatusTag
                )
            )
            _uiState.update { it.copy(planGenerationMessage = "✓ Saved '${meal.foodName}' as a reusable meal!") }
        }
    }

    fun logSavedMeal(saved: SavedMealEntity, mealTypeOverride: String? = null) {
        addMeal(
            mealType = mealTypeOverride ?: saved.mealType,
            foodName = saved.foodName,
            grams = saved.grams,
            calories = saved.calories,
            protein = saved.protein,
            carbs = saved.carbs,
            fat = saved.fat,
            stackingLoad = saved.stackingLoad,
            risk = saved.risk
        )
    }

    fun deleteSavedMeal(saved: SavedMealEntity) {
        viewModelScope.launch { savedMealDao.delete(saved) }
    }

    fun toggleLactoseChallenge(active: Boolean) {
        viewModelScope.launch {
            val current = challengeStateDao.getState() ?: ChallengeStateEntity()
            challengeStateDao.upsert(
                current.copy(
                    isActive = active,
                    startedAtMillis = if (active && current.startedAtMillis == 0L) System.currentTimeMillis() else current.startedAtMillis,
                    resetWarningMessage = if (!active) null else current.resetWarningMessage
                )
            )
        }
    }

    fun logChallengeDose(day: Int, grams: Int) {
        viewModelScope.launch {
            val now = System.currentTimeMillis()
            val current = challengeStateDao.getState() ?: ChallengeStateEntity()
            challengeStateDao.upsert(
                current.copy(
                    isActive = true,
                    currentDay = day,
                    startedAtMillis = if (current.startedAtMillis == 0L) now else current.startedAtMillis,
                    lastDoseAtMillis = now,
                    lastDoseGrams = grams,
                    resetWarningMessage = null
                )
            )
            // Also log Perly into Lunch/Snack for accurate daily nutrition tracking
            val factor = grams / 100f
            addMeal(
                mealType = "Snacks",
                foodName = "Perly Lactose Challenge (Day $day)",
                grams = grams,
                calories = 98f * factor,
                protein = 7.4f * factor,
                carbs = 10.8f * factor,
                fat = 1.8f * factor,
                stackingLoad = 0.8f,
                risk = FodmapRisk.AMBER
            )
            _uiState.update {
                it.copy(planGenerationMessage = "⏱️ Perly Day $day ($grams g) logged! 24-hour symptom readout timer started.")
            }
        }
    }

    fun resetChallenge() {
        viewModelScope.launch {
            challengeStateDao.upsert(ChallengeStateEntity())
            _uiState.update { it.copy(planGenerationMessage = "Challenge reset. Return to strict Phase 1 Green baseline.") }
        }
    }

    fun updateChallengeNotes(notes: String) {
        viewModelScope.launch {
            val current = challengeStateDao.getState() ?: ChallengeStateEntity()
            challengeStateDao.upsert(current.copy(symptomNotes = notes))
        }
    }

    fun deleteMeal(meal: DayPlanMealEntity) {
        viewModelScope.launch {
            mealPlanRepository.deleteMeal(meal)
        }
    }

    fun clearMealsToday() {
        viewModelScope.launch {
            mealPlanRepository.clearMealsForDate(_uiState.value.selectedDate)
        }
    }

    /**
     * Builds a comprehensive day plan STRICTLY from items present in the user's fridge.
     * Respects user's configured number of meals (3-6) and target calories/macros from TDEE.
     * Absolutely NO supplements (Whey, Creatine) unless they are physically in the fridge!
     */
    fun generatePlanFromFridge() {
        val available = fridgeItems.value
        val date = _uiState.value.selectedDate
        val userSettings = settings.value

        if (available.isEmpty()) {
            _uiState.update {
                it.copy(planGenerationMessage = "⚠️ Your pantry is empty! Add ingredients to your Pantry before generating a meal plan.")
            }
            return
        }

        viewModelScope.launch {
            mealPlanRepository.clearMealsForDate(date)

            val targetCalories = userSettings.getEffectiveTargetCalories()
            val numMeals = userSettings.numberOfMeals.coerceIn(3, 6)
            val calsPerMeal = (targetCalories.toFloat() / numMeals)

            // Categorize items currently in the fridge
            val proteinItems = available.filter {
                it.category.contains("Protein", ignoreCase = true) ||
                containsAny(it.name, "poulet", "chicken", "dinde", "turkey", "boeuf", "beef", "oeuf", "egg", "thon", "tuna", "saumon", "salmon", "tofu")
            }
            val carbItems = available.filter {
                it.category.contains("Grain", ignoreCase = true) || it.category.contains("Vegetable", ignoreCase = true) ||
                containsAny(it.name, "riz", "rice", "pomme de terre", "potato", "avoine", "oat", "quinoa", "ebly", "couscous")
            }
            val fatItems = available.filter {
                it.category.contains("Fat", ignoreCase = true) || it.category.contains("Nut", ignoreCase = true) ||
                containsAny(it.name, "huile", "oil", "zit", "beurre", "butter", "cacahuete", "peanut", "amande")
            }
            val fruitItems = available.filter {
                it.category.contains("Fruit", ignoreCase = true) ||
                containsAny(it.name, "banane", "banana", "fraise", "strawberry", "orange", "kiwi", "myrtille")
            }

            // Supplements: ONLY IF IN FRIDGE
            val hasWheyInFridge = available.any { containsAny(it.name, "whey", "isolat", "protein powder") }
            val hasCreatineInFridge = available.any { containsAny(it.name, "creatine") }

            val mealNames = when (numMeals) {
                3 -> listOf("Breakfast", "Lunch", "Dinner")
                4 -> listOf("Breakfast", "Lunch", "Pre-Workout Snack", "Dinner")
                5 -> listOf("Breakfast", "Lunch", "Pre-Workout Snack", "Dinner", "Post-Workout / Evening")
                else -> listOf("Breakfast", "Morning Snack", "Lunch", "Pre-Workout", "Dinner", "Evening Meal")
            }

            for (i in 0 until numMeals) {
                val mealType = mealNames[i]

                when {
                    // Breakfast
                    mealType.contains("Breakfast", ignoreCase = true) -> {
                        val breakfastCarb = carbItems.find { containsAny(it.name, "avoine", "oat") } ?: carbItems.firstOrNull()
                        val breakfastProtein = proteinItems.find { containsAny(it.name, "oeuf", "egg") }
                            ?: if (hasWheyInFridge) available.find { containsAny(it.name, "whey", "isolat") } else proteinItems.firstOrNull()
                        val breakfastFruit = fruitItems.firstOrNull()

                        val nameBuilder = StringBuilder()
                        if (breakfastCarb != null) nameBuilder.append("${breakfastCarb.name} (50g) ")
                        if (breakfastProtein != null) nameBuilder.append("+ ${breakfastProtein.name} ")
                        if (breakfastFruit != null) nameBuilder.append("+ ${breakfastFruit.name} ")
                        if (hasCreatineInFridge && i == 0) nameBuilder.append("+ 5g Creatine ")

                        val mealDescription = nameBuilder.toString().ifBlank {
                            "Pantry Meal: ${available.take(2).joinToString(" + ") { it.name }}"
                        }

                        mealPlanRepository.insertMeal(
                            DayPlanMealEntity(
                                date = date,
                                mealType = DiarySlot.normalize(mealType),
                                foodName = mealDescription.trim(),
                                grams = 250,
                                calories = calsPerMeal,
                                protein = (userSettings.getEffectiveTargetProtein().toFloat() / numMeals),
                                carbs = (userSettings.getEffectiveTargetCarbs().toFloat() / numMeals),
                                fat = (userSettings.getEffectiveTargetFat().toFloat() / numMeals),
                                stackingLoad = 0.65f,
                                risk = FodmapRisk.GREEN
                            )
                        )
                    }

                    // Lunch / Dinner (Hearty meal: Protein + Carb + Healthy Fat + Veggie from fridge)
                    mealType.contains("Lunch", ignoreCase = true) || mealType.contains("Dinner", ignoreCase = true) -> {
                        val meat = proteinItems.getOrNull(i % proteinItems.size.coerceAtLeast(1))
                            ?: available.firstOrNull()
                        val carb = carbItems.getOrNull((i + 1) % carbItems.size.coerceAtLeast(1))
                            ?: available.firstOrNull()
                        val fat = fatItems.firstOrNull()

                        val nameBuilder = StringBuilder()
                        if (meat != null) nameBuilder.append("${meat.name} (180g) ")
                        if (carb != null) nameBuilder.append("+ ${carb.name} (180g) ")
                        if (fat != null) nameBuilder.append("+ ${fat.name} (15ml)")

                        val mealDescription = nameBuilder.toString().ifBlank {
                            "Pantry Meal: ${available.take(2).joinToString(" + ") { it.name }}"
                        }

                        mealPlanRepository.insertMeal(
                            DayPlanMealEntity(
                                date = date,
                                mealType = DiarySlot.normalize(mealType),
                                foodName = mealDescription.trim(),
                                grams = 380,
                                calories = calsPerMeal,
                                protein = (userSettings.getEffectiveTargetProtein().toFloat() / numMeals),
                                carbs = (userSettings.getEffectiveTargetCarbs().toFloat() / numMeals),
                                fat = (userSettings.getEffectiveTargetFat().toFloat() / numMeals),
                                stackingLoad = 0.70f,
                                risk = FodmapRisk.GREEN
                            )
                        )
                    }

                    // Snack / Pre-Workout / Post-Workout
                    else -> {
                        val snackItem = fruitItems.firstOrNull()
                            ?: fatItems.firstOrNull()
                            ?: carbItems.firstOrNull()
                            ?: available.firstOrNull()

                        val snackName = if (snackItem != null) {
                            "${snackItem.name} + ${fatItems.firstOrNull()?.name ?: "Pantry staple"}"
                        } else {
                            "Pantry Snack: ${available.first().name}"
                        }

                        mealPlanRepository.insertMeal(
                            DayPlanMealEntity(
                                date = date,
                                mealType = DiarySlot.normalize(mealType),
                                foodName = snackName,
                                grams = 150,
                                calories = calsPerMeal,
                                protein = (userSettings.getEffectiveTargetProtein().toFloat() / numMeals),
                                carbs = (userSettings.getEffectiveTargetCarbs().toFloat() / numMeals),
                                fat = (userSettings.getEffectiveTargetFat().toFloat() / numMeals),
                                stackingLoad = 0.50f,
                                risk = FodmapRisk.GREEN
                            )
                        )
                    }
                }
            }

            _uiState.update {
                it.copy(
                    planGenerationMessage = "✓ Built $numMeals meals targeting $targetCalories kcal using ONLY your Pantry inventory!"
                )
            }
        }
    }

    private fun containsAny(text: String, vararg keywords: String): Boolean {
        val lower = text.lowercase()
        return keywords.any { lower.contains(it.lowercase()) }
    }

    class Factory(
        private val dao: DayPlanDao = FodmapBulkApp.container.database.dayPlanDao(),
        private val settingsDao: UserSettingsDao = FodmapBulkApp.container.database.userSettingsDao(),
        private val mealPlanRepository: MealPlanRepository = FodmapBulkApp.container.mealPlanRepository,
        private val savedMealDao: SavedMealDao = FodmapBulkApp.container.savedMealDao,
        private val challengeStateDao: ChallengeStateDao = FodmapBulkApp.container.challengeStateDao,
        private val nutritionRepository: NutritionRepository = FodmapBulkApp.container.nutritionRepository
    ) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T {
            if (modelClass.isAssignableFrom(DayPlanViewModel::class.java)) {
                return DayPlanViewModel(dao, settingsDao, mealPlanRepository, savedMealDao, challengeStateDao, nutritionRepository) as T
            }
            throw IllegalArgumentException("Unknown ViewModel class: ${modelClass.name}")
        }
    }
}
