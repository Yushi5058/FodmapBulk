package com.fodmapbulk.app.ui.lookup

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.fodmapbulk.app.data.local.FoodEntity
import com.fodmapbulk.app.data.repository.FoodRepository
import com.fodmapbulk.app.domain.engine.PortionCalculator
import com.fodmapbulk.app.domain.model.FodmapRisk
import com.fodmapbulk.app.domain.model.PortionAnalysis
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update

@OptIn(ExperimentalCoroutinesApi::class)
class LookupViewModel(private val repository: FoodRepository) : ViewModel() {
    private val _query = MutableStateFlow("")
    val query: StateFlow<String> = _query.asStateFlow()

    private val _selectedCategory = MutableStateFlow("All")
    val selectedCategory: StateFlow<String> = _selectedCategory.asStateFlow()

    private val _selectedRisk = MutableStateFlow<FodmapRisk?>(null)
    val selectedRisk: StateFlow<FodmapRisk?> = _selectedRisk.asStateFlow()

    private val _selectedFood = MutableStateFlow<FoodEntity?>(null)
    val selectedFood: StateFlow<FoodEntity?> = _selectedFood.asStateFlow()

    private val _grams = MutableStateFlow(100)
    val grams: StateFlow<Int> = _grams.asStateFlow()

    val categories: StateFlow<List<String>> = repository.categories
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    val foods: StateFlow<List<FoodEntity>> = combine(_query, _selectedCategory, _selectedRisk) { q, cat, risk ->
        Triple(q, cat, risk)
    }.flatMapLatest { (q, cat, risk) ->
        combine(repository.search(q, if (cat == "All") null else cat)) { foodsListArray ->
            val list = foodsListArray[0]
            if (risk == null) {
                list
            } else {
                list.filter { food ->
                    when (risk) {
                        FodmapRisk.GREEN -> food.greenMaxGrams >= 100
                        FodmapRisk.AMBER -> food.greenMaxGrams in 21..99
                        FodmapRisk.RED -> food.greenMaxGrams <= 20
                    }
                }
            }
        }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    val analysis: StateFlow<PortionAnalysis?> = combine(_selectedFood, _grams) { food, grams ->
        food?.let { PortionCalculator.analyze(it, grams) }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), null)

    fun setQuery(value: String) {
        _query.update { value }
    }

    fun selectCategory(category: String) {
        _selectedCategory.update { category }
    }

    fun selectRisk(risk: FodmapRisk?) {
        _selectedRisk.update { risk }
    }

    fun selectFood(food: FoodEntity) {
        _selectedFood.update { food }
        _grams.update { food.greenMaxGrams.coerceAtLeast(1) }
    }

    fun clearSelection() {
        _selectedFood.update { null }
    }

    fun setGrams(value: Int) {
        _grams.update { value.coerceIn(0, 2000) }
    }

    class Factory(private val repository: FoodRepository) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T {
            if (modelClass.isAssignableFrom(LookupViewModel::class.java)) {
                return LookupViewModel(repository) as T
            }
            throw IllegalArgumentException("Unknown ViewModel class: ${modelClass.name}")
        }
    }
}
