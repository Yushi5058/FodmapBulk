package com.fodmapbulk.app.ui.budget

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.fodmapbulk.app.data.local.BudgetDao
import com.fodmapbulk.app.data.local.BudgetExpenseEntity
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class BudgetUiState(
    val monthlyBudgetGoal: Double = 2000.0,
    val currency: String = "MAD",
    val showAddDialog: Boolean = false
)

class BudgetViewModel(private val dao: BudgetDao) : ViewModel() {
    private val _uiState = MutableStateFlow(BudgetUiState())
    val uiState: StateFlow<BudgetUiState> = _uiState.asStateFlow()

    val expenses: StateFlow<List<BudgetExpenseEntity>> = dao.getAllExpenses()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    fun openAddDialog() = _uiState.update { it.copy(showAddDialog = true) }
    fun closeAddDialog() = _uiState.update { it.copy(showAddDialog = false) }

    fun setMonthlyGoal(goal: Double) {
        _uiState.update { it.copy(monthlyBudgetGoal = goal.coerceAtLeast(100.0)) }
    }

    fun setCurrency(currency: String) {
        _uiState.update { it.copy(currency = currency) }
    }

    fun addExpense(amount: Double, category: String, note: String?) {
        viewModelScope.launch {
            dao.insertExpense(
                BudgetExpenseEntity(
                    amount = amount,
                    currency = _uiState.value.currency,
                    category = category.trim().ifBlank { "Groceries" },
                    note = note
                )
            )
            _uiState.update { it.copy(showAddDialog = false) }
        }
    }

    fun deleteExpense(expense: BudgetExpenseEntity) {
        viewModelScope.launch {
            dao.deleteExpense(expense)
        }
    }

    class Factory(private val dao: BudgetDao) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T {
            if (modelClass.isAssignableFrom(BudgetViewModel::class.java)) {
                return BudgetViewModel(dao) as T
            }
            throw IllegalArgumentException("Unknown ViewModel class: ${modelClass.name}")
        }
    }
}
