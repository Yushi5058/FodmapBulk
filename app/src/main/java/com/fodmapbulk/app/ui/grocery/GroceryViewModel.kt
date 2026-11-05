package com.fodmapbulk.app.ui.grocery

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.fodmapbulk.app.data.local.GroceryDao
import com.fodmapbulk.app.data.local.GroceryItemEntity
import com.fodmapbulk.app.data.local.GroceryNoteEntity
import com.fodmapbulk.app.domain.model.FodmapRisk
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class GroceryUiState(
    val selectedTab: Int = 0, // 0 = Checklist, 1 = Markdown Notes
    val isEditingNote: Boolean = false,
    val showAddItemDialog: Boolean = false
)

class GroceryViewModel(private val dao: GroceryDao) : ViewModel() {
    private val _uiState = MutableStateFlow(GroceryUiState())
    val uiState: StateFlow<GroceryUiState> = _uiState.asStateFlow()

    val items: StateFlow<List<GroceryItemEntity>> = dao.getAllItems()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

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

    fun addItem(
        name: String,
        quantity: String,
        category: String,
        price: Double?,
        risk: FodmapRisk
    ) {
        viewModelScope.launch {
            dao.insertItem(
                GroceryItemEntity(
                    name = name.trim(),
                    quantity = quantity.trim().ifBlank { "1" },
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
            dao.updateItem(item.copy(isBought = !item.isBought))
        }
    }

    fun deleteItem(item: GroceryItemEntity) {
        viewModelScope.launch {
            dao.deleteItem(item)
        }
    }

    fun clearBought() {
        viewModelScope.launch {
            dao.clearBoughtItems()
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

    class Factory(private val dao: GroceryDao) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T {
            if (modelClass.isAssignableFrom(GroceryViewModel::class.java)) {
                return GroceryViewModel(dao) as T
            }
            throw IllegalArgumentException("Unknown ViewModel class: ${modelClass.name}")
        }
    }
}
