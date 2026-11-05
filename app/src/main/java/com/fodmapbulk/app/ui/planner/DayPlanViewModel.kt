package com.fodmapbulk.app.ui.planner

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.fodmapbulk.app.data.local.DayPlanDao
import com.fodmapbulk.app.data.local.DayPlanMealEntity
import com.fodmapbulk.app.data.local.FridgeItemEntity
import com.fodmapbulk.app.domain.model.FodmapRisk
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

data class DayPlanUiState(
    val selectedTab: Int = 0, // 0 = Meals, 1 = Fridge
    val selectedDate: String = SimpleDateFormat("yyyy-MM-dd", Locale.getDefault()).format(Date()),
    val showAddMealDialog: Boolean = false,
    val showAddFridgeDialog: Boolean = false,
    // Habits
    val habitWater: Boolean = false,
    val habitMealSpacing: Boolean = false,
    val habitCreatine: Boolean = false,
    val habitDigestion: Boolean = false
)

class DayPlanViewModel(private val dao: DayPlanDao) : ViewModel() {
    private val _uiState = MutableStateFlow(DayPlanUiState())
    val uiState: StateFlow<DayPlanUiState> = _uiState.asStateFlow()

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

    fun openAddFridgeDialog() = _uiState.update { it.copy(showAddFridgeDialog = true) }
    fun closeAddFridgeDialog() = _uiState.update { it.copy(showAddFridgeDialog = false) }

    fun toggleHabit(habitKey: String) {
        _uiState.update {
            when (habitKey) {
                "water" -> it.copy(habitWater = !it.habitWater)
                "spacing" -> it.copy(habitMealSpacing = !it.habitMealSpacing)
                "creatine" -> it.copy(habitCreatine = !it.habitCreatine)
                "digestion" -> it.copy(habitDigestion = !it.habitDigestion)
                else -> it
            }
        }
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
            dao.insertMeal(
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
            dao.deleteMeal(meal)
        }
    }

    fun generatePlanFromFridge() {
        val available = fridgeItems.value
        val date = _uiState.value.selectedDate

        viewModelScope.launch {
            dao.clearMealsForDate(date)

            // Breakfast
            dao.insertMeal(
                DayPlanMealEntity(
                    date = date,
                    mealType = "Breakfast",
                    foodName = "Rolled Oats (50g) + Whey Isolate + Banana",
                    grams = 200,
                    calories = 620f,
                    protein = 38f,
                    carbs = 78f,
                    fat = 12f,
                    stackingLoad = 0.85f,
                    risk = FodmapRisk.GREEN
                )
            )

            // Lunch
            val lunchMeat = available.find { it.category.contains("Protein", ignoreCase = true) }?.name ?: "Blanc de Poulet"
            dao.insertMeal(
                DayPlanMealEntity(
                    date = date,
                    mealType = "Lunch",
                    foodName = "Riz Jasmin (150g dry) + $lunchMeat (180g) + Huile d'olive",
                    grams = 400,
                    calories = 880f,
                    protein = 58f,
                    carbs = 110f,
                    fat = 22f,
                    stackingLoad = 0.2f,
                    risk = FodmapRisk.GREEN
                )
            )

            // Pre-workout Snack
            dao.insertMeal(
                DayPlanMealEntity(
                    date = date,
                    mealType = "Pre-workout",
                    foodName = "Rice Cakes + Café VIP grains + Peanut Butter",
                    grams = 100,
                    calories = 420f,
                    protein = 15f,
                    carbs = 50f,
                    fat = 18f,
                    stackingLoad = 0.45f,
                    risk = FodmapRisk.GREEN
                )
            )

            // Dinner
            dao.insertMeal(
                DayPlanMealEntity(
                    date = date,
                    mealType = "Dinner",
                    foodName = "Pommes de terre vapeur (300g) + Oeufs entiers (3) + Salade concombre",
                    grams = 450,
                    calories = 780f,
                    protein = 42f,
                    carbs = 75f,
                    fat = 26f,
                    stackingLoad = 0.3f,
                    risk = FodmapRisk.GREEN
                )
            )
        }
    }

    class Factory(private val dao: DayPlanDao) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T {
            if (modelClass.isAssignableFrom(DayPlanViewModel::class.java)) {
                return DayPlanViewModel(dao) as T
            }
            throw IllegalArgumentException("Unknown ViewModel class: ${modelClass.name}")
        }
    }
}
