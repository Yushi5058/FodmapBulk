package com.fodmapbulk.app.ui.grocery

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.fodmapbulk.app.FodmapBulkApp
import com.fodmapbulk.app.data.local.GroceryDao
import com.fodmapbulk.app.data.local.GroceryItemEntity
import com.fodmapbulk.app.data.local.GroceryNoteEntity
import com.fodmapbulk.app.data.repository.GroceryRepository
import com.fodmapbulk.app.data.repository.MealPlanRepository
import com.fodmapbulk.app.domain.model.FodmapRisk
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.firstOrNull
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class GroceryUiState(
    val selectedTab: Int = 0, // 0 = Checklist, 1 = Markdown Notes
    val isEditingNote: Boolean = false,
    val showAddItemDialog: Boolean = false,
    val isGenerating: Boolean = false,
    val generateMessage: String? = null
)

class GroceryViewModel(
    private val groceryRepository: GroceryRepository = FodmapBulkApp.container.groceryRepository,
    private val mealPlanRepository: MealPlanRepository = FodmapBulkApp.container.mealPlanRepository,
    private val dao: GroceryDao = FodmapBulkApp.container.groceryDao
) : ViewModel() {

    private val _uiState = MutableStateFlow(GroceryUiState())
    val uiState: StateFlow<GroceryUiState> = _uiState.asStateFlow()

    val items: StateFlow<List<GroceryItemEntity>> = groceryRepository.allItems
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    val groupedItems: StateFlow<Map<String, List<GroceryItemEntity>>> = groceryRepository.allItems
        .map { list ->
            // Sort categories logically: Butcher, Produce, Dry Goods, Roaster, Dairy, Others
            val categoryOrder = listOf(
                "Butcher / Meat & Protein",
                "Produce (Vegetables & Fruits)",
                "Dry Goods & Grains",
                "Roaster / Nuts, Seeds & Oils",
                "Dairy & Hard Cheeses",
                "Dry Goods & Staples",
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

    val note: StateFlow<GroceryNoteEntity?> = dao.getNoteFlow()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), null)

    fun selectTab(tab: Int) {
        _uiState.update { it.copy(selectedTab = tab) }
    }

    fun setEditingNote(editing: Boolean) {
        _uiState.update { it.copy(isEditingNote = editing) }
    }

    fun openAddItemDialog() {
        _uiState.update { it.copy(showAddItemDialog = true) }
    }

    fun closeAddItemDialog() {
        _uiState.update { it.copy(showAddItemDialog = false) }
    }

    fun dismissMessage() {
        _uiState.update { it.copy(generateMessage = null) }
    }

    fun generateFromTomorrowPlan() {
        viewModelScope.launch {
            _uiState.update { it.copy(isGenerating = true, generateMessage = null) }
            val tomorrowMeals = mealPlanRepository.getTomorrowMeals().firstOrNull() ?: emptyList()
            if (tomorrowMeals.isEmpty()) {
                _uiState.update {
                    it.copy(
                        isGenerating = false,
                        generateMessage = "⚠️ No planned meals found for tomorrow. Plan meals in the Meal Plan tab first!"
                    )
                }
            } else {
                val count = groceryRepository.generateFromTomorrowPlan(tomorrowMeals)
                _uiState.update {
                    it.copy(
                        isGenerating = false,
                        generateMessage = "✅ Generated $count raw grocery items categorized from tomorrow's scheduled meals!"
                    )
                }
            }
        }
    }

    fun addItem(
        name: String,
        quantity: String,
        category: String,
        price: Double?,
        risk: FodmapRisk
    ) {
        viewModelScope.launch {
            val grams = quantity.filter { it.isDigit() }.toIntOrNull() ?: 100
            groceryRepository.insertItem(
                GroceryItemEntity(
                    name = name.trim(),
                    quantity = quantity.trim().ifBlank { "1" },
                    quantityGrams = grams,
                    category = category.trim().ifBlank { "General" },
                    estimatedPrice = price,
                    risk = risk
                )
            )
            _uiState.update { it.copy(showAddItemDialog = false) }
        }
    }

    fun toggleBought(item: GroceryItemEntity) {
        viewModelScope.launch {
            groceryRepository.updateItem(item.copy(isBought = !item.isBought))
        }
    }

    fun deleteItem(item: GroceryItemEntity) {
        viewModelScope.launch {
            groceryRepository.deleteItem(item)
        }
    }

    fun clearBought() {
        viewModelScope.launch {
            groceryRepository.deleteBoughtItems()
        }
    }

    fun saveNote(content: String) {
        viewModelScope.launch {
            val existing = note.value
            dao.saveNote(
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
        private val dao: GroceryDao = FodmapBulkApp.container.groceryDao
    ) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T {
            if (modelClass.isAssignableFrom(GroceryViewModel::class.java)) {
                return GroceryViewModel(groceryRepository, mealPlanRepository, dao) as T
            }
            throw IllegalArgumentException("Unknown ViewModel class: ${modelClass.name}")
        }
    }
}
