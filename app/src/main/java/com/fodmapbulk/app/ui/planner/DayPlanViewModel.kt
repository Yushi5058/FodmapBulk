package com.fodmapbulk.app.ui.planner

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.fodmapbulk.app.FodmapBulkApp
import com.fodmapbulk.app.data.local.DayPlanDao
import com.fodmapbulk.app.data.local.DayPlanMealEntity
import com.fodmapbulk.app.data.local.FridgeItemEntity
import com.fodmapbulk.app.data.local.UserSettingsDao
import com.fodmapbulk.app.data.local.UserSettingsEntity
import com.fodmapbulk.app.data.repository.MealPlanRepository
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
    private val mealPlanRepository: MealPlanRepository = FodmapBulkApp.container.mealPlanRepository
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
            mealPlanRepository.insertMeal(
                DayPlanMealEntity(
                    date = _uiState.value.selectedDate,
                    mealType = mealType,
                    foodName = foodName.trim(),
                    grams = grams,
                    calories = calories,
                    protein = protein,
                    carbs = carbs,
                    fat = fat,
                    stackingLoad = stackingLoad,
                    risk = risk
                )
            )
            _uiState.update { it.copy(showAddMealDialog = false) }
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
                it.copy(planGenerationMessage = "⚠️ Your fridge is empty! Add ingredients to your Fridge before generating a meal plan.")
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
                            "Fridge Meal: ${available.take(2).joinToString(" + ") { it.name }}"
                        }

                        mealPlanRepository.insertMeal(
                            DayPlanMealEntity(
                                date = date,
                                mealType = mealType,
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
                            "Fridge Meal: ${available.take(2).joinToString(" + ") { it.name }}"
                        }

                        mealPlanRepository.insertMeal(
                            DayPlanMealEntity(
                                date = date,
                                mealType = mealType,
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
                            "${snackItem.name} + ${fatItems.firstOrNull()?.name ?: "Fridge staple"}"
                        } else {
                            "Fridge Snack: ${available.first().name}"
                        }

                        mealPlanRepository.insertMeal(
                            DayPlanMealEntity(
                                date = date,
                                mealType = mealType,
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
                    planGenerationMessage = "✓ Built $numMeals meals targeting $targetCalories kcal using ONLY your Fridge inventory!"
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
        private val mealPlanRepository: MealPlanRepository = FodmapBulkApp.container.mealPlanRepository
    ) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T {
            if (modelClass.isAssignableFrom(DayPlanViewModel::class.java)) {
                return DayPlanViewModel(dao, settingsDao, mealPlanRepository) as T
            }
            throw IllegalArgumentException("Unknown ViewModel class: ${modelClass.name}")
        }
    }
}
