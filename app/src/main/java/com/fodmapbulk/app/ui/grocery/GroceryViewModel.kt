package com.fodmapbulk.app.ui.grocery

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.fodmapbulk.app.FodmapBulkApp
import com.fodmapbulk.app.data.local.DayPlanDao
import com.fodmapbulk.app.data.local.FoodDao
import com.fodmapbulk.app.data.local.FridgeItemEntity
import com.fodmapbulk.app.data.local.GroceryDao
import com.fodmapbulk.app.data.local.GroceryItemEntity
import com.fodmapbulk.app.data.local.GroceryNoteEntity
import com.fodmapbulk.app.data.repository.GroceryRepository
import com.fodmapbulk.app.data.repository.MealPlanRepository
import com.fodmapbulk.app.domain.engine.FodmapClassifier
import com.fodmapbulk.app.domain.model.FodmapRisk
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.firstOrNull
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class GroceryUiState(
    val selectedTab: Int = 0, // 0 = Grocery Checklist, 1 = Fridge Inventory, 2 = Markdown Notes
    val isEditingNote: Boolean = false,
    val showAddGroceryDialog: Boolean = false,
    val showAddFridgeDialog: Boolean = false,
    val isGenerating: Boolean = false,
    val notificationMessage: String? = null
)

class GroceryViewModel(
    private val groceryRepository: GroceryRepository = FodmapBulkApp.container.groceryRepository,
    private val mealPlanRepository: MealPlanRepository = FodmapBulkApp.container.mealPlanRepository,
    private val dayPlanDao: DayPlanDao = FodmapBulkApp.container.dayPlanDao,
    private val groceryDao: GroceryDao = FodmapBulkApp.container.groceryDao,
    private val foodDao: FoodDao = FodmapBulkApp.container.database.foodDao()
) : ViewModel() {

    private val _uiState = MutableStateFlow(GroceryUiState())
    val uiState: StateFlow<GroceryUiState> = _uiState.asStateFlow()

    val items: StateFlow<List<GroceryItemEntity>> = groceryRepository.allItems
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    val fridgeItems: StateFlow<List<FridgeItemEntity>> = dayPlanDao.getAllFridgeItems()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    val groupedItems: StateFlow<Map<String, List<GroceryItemEntity>>> = groceryRepository.allItems
        .map { list ->
            val categoryOrder = listOf(
                "Butcher / Meat & Protein",
                "Produce (Vegetables & Fruits)",
                "Dry Goods & Grains",
                "Roaster / Nuts, Seeds & Oils",
                "Dairy & Hard Cheeses",
                "General"
            )
            list.groupBy { it.category }
                .toList()
                .sortedBy { (category, _) ->
                    val idx = categoryOrder.indexOf(category)
                    if (idx != -1) idx else categoryOrder.size
                }
                .toMap()
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyMap())

    val note: StateFlow<GroceryNoteEntity?> = groceryDao.getNoteFlow()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), null)

    fun selectTab(tab: Int) {
        _uiState.update { it.copy(selectedTab = tab) }
    }

    fun setEditingNote(editing: Boolean) {
        _uiState.update { it.copy(isEditingNote = editing) }
    }

    fun openAddGroceryDialog() = _uiState.update { it.copy(showAddGroceryDialog = true) }
    fun closeAddGroceryDialog() = _uiState.update { it.copy(showAddGroceryDialog = false) }

    fun openAddFridgeDialog() = _uiState.update { it.copy(showAddFridgeDialog = true) }
    fun closeAddFridgeDialog() = _uiState.update { it.copy(showAddFridgeDialog = false) }

    fun dismissNotification() = _uiState.update { it.copy(notificationMessage = null) }

    /**
     * Add grocery item with AUTOMATIC FODMAP level determination!
     */
    fun addGroceryItem(name: String, quantity: String, price: Double?) {
        viewModelScope.launch {
            val known = foodDao.getAllFoods().first()
            val classification = FodmapClassifier.classify(name, known)
            val grams = quantity.filter { it.isDigit() }.toIntOrNull() ?: 100

            groceryRepository.insertItem(
                GroceryItemEntity(
                    name = name.trim(),
                    quantity = quantity.trim().ifBlank { "100g" },
                    quantityGrams = grams,
                    category = classification.category,
                    estimatedPrice = price,
                    risk = classification.risk
                )
            )
            _uiState.update {
                it.copy(
                    showAddGroceryDialog = false,
                    notificationMessage = "✓ Added '${name.trim()}' (Auto-classified as ${classification.risk.name})"
                )
            }
        }
    }

    /**
     * Checking an item off in the Grocery List automatically moves it to the Fridge!
     */
    fun toggleBought(item: GroceryItemEntity) {
        viewModelScope.launch {
            val moved = groceryRepository.toggleBought(item)
            if (moved) {
                _uiState.update {
                    it.copy(notificationMessage = "✓ '${item.name}' bought and auto-transferred to your Fridge!")
                }
            }
        }
    }

    fun deleteGroceryItem(item: GroceryItemEntity) {
        viewModelScope.launch {
            groceryRepository.deleteItem(item)
        }
    }

    fun clearBoughtGroceries() {
        viewModelScope.launch {
            groceryRepository.deleteBoughtItems()
        }
    }

    /**
     * Add fridge item with AUTOMATIC FODMAP level determination!
     */
    fun addFridgeItem(name: String, grams: Int, notes: String?) {
        viewModelScope.launch {
            val known = foodDao.getAllFoods().first()
            val classification = FodmapClassifier.classify(name, known)

            dayPlanDao.insertFridgeItem(
                FridgeItemEntity(
                    name = name.trim(),
                    quantityGrams = grams.coerceAtLeast(10),
                    category = classification.category,
                    risk = classification.risk,
                    notes = notes
                )
            )
            _uiState.update {
                it.copy(
                    showAddFridgeDialog = false,
                    notificationMessage = "✓ Added '${name.trim()}' to Fridge (${classification.risk.name})"
                )
            }
        }
    }

    fun updateFridgeItemQuantity(item: FridgeItemEntity, newGrams: Int) {
        viewModelScope.launch {
            dayPlanDao.insertFridgeItem(item.copy(quantityGrams = newGrams.coerceAtLeast(1)))
        }
    }

    fun deleteFridgeItem(item: FridgeItemEntity) {
        viewModelScope.launch {
            dayPlanDao.deleteFridgeItem(item)
        }
    }

    fun generateFromTomorrowPlan() {
        viewModelScope.launch {
            _uiState.update { it.copy(isGenerating = true, notificationMessage = null) }
            val tomorrowMeals = mealPlanRepository.getTomorrowMeals().firstOrNull() ?: emptyList()
            if (tomorrowMeals.isEmpty()) {
                _uiState.update {
                    it.copy(
                        isGenerating = false,
                        notificationMessage = "⚠️ No planned meals found for tomorrow. Plan meals in the Meal Plan tab first!"
                    )
                }
            } else {
                val count = groceryRepository.generateFromTomorrowPlan(tomorrowMeals)
                _uiState.update {
                    it.copy(
                        isGenerating = false,
                        notificationMessage = "✅ Generated $count raw grocery items categorized from tomorrow's scheduled meals!"
                    )
                }
            }
        }
    }

    fun saveNote(content: String) {
        viewModelScope.launch {
            val existing = note.value
            groceryDao.saveNote(
                GroceryNoteEntity(
                    id = 1,
                    title = existing?.title ?: "Quick Grocery Notes",
                    markdownContent = content,
                    updatedAt = System.currentTimeMillis()
                )
            )
            _uiState.update { it.copy(isEditingNote = false) }
        }
    }

    class Factory(
        private val groceryRepository: GroceryRepository = FodmapBulkApp.container.groceryRepository,
        private val mealPlanRepository: MealPlanRepository = FodmapBulkApp.container.mealPlanRepository,
        private val dayPlanDao: DayPlanDao = FodmapBulkApp.container.dayPlanDao,
        private val groceryDao: GroceryDao = FodmapBulkApp.container.groceryDao,
        private val foodDao: FoodDao = FodmapBulkApp.container.database.foodDao()
    ) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T {
            if (modelClass.isAssignableFrom(GroceryViewModel::class.java)) {
                return GroceryViewModel(groceryRepository, mealPlanRepository, dayPlanDao, groceryDao, foodDao) as T
            }
            throw IllegalArgumentException("Unknown ViewModel class: ${modelClass.name}")
        }
    }
}
