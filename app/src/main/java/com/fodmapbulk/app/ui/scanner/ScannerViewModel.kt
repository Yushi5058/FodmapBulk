package com.fodmapbulk.app.ui.scanner

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.fodmapbulk.app.data.local.LocalProductEntity
import com.fodmapbulk.app.data.repository.ProductNotFoundException
import com.fodmapbulk.app.data.repository.ProductScannerRepository
import com.fodmapbulk.app.domain.model.AnalysisResult
import com.fodmapbulk.app.domain.model.FodmapRisk
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class ScannerUiState(
    val isLoading: Boolean = false,
    val result: AnalysisResult? = null,
    val error: String? = null,
    val unknownBarcode: String? = null,
    val showAddDialog: Boolean = false
)

class ScannerViewModel(private val repository: ProductScannerRepository) : ViewModel() {
    private val _uiState = MutableStateFlow(ScannerUiState())
    val uiState: StateFlow<ScannerUiState> = _uiState.asStateFlow()

    val localProducts: StateFlow<List<LocalProductEntity>> = repository.allLocalProducts
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    fun onBarcodeScanned(barcode: String) {
        if (barcode.isBlank()) return
        _uiState.update { it.copy(isLoading = true, error = null, unknownBarcode = null, showAddDialog = false) }
        viewModelScope.launch {
            repository.scan(barcode).fold(
                onSuccess = { result ->
                    _uiState.update { it.copy(isLoading = false, result = result, error = null, unknownBarcode = null) }
                },
                onFailure = { throwable ->
                    if (throwable is ProductNotFoundException) {
                        _uiState.update {
                            it.copy(
                                isLoading = false,
                                error = throwable.message,
                                unknownBarcode = throwable.barcode,
                                showAddDialog = true
                            )
                        }
                    } else {
                        _uiState.update {
                            it.copy(
                                isLoading = false,
                                error = throwable.message ?: "Unable to scan product",
                                unknownBarcode = barcode,
                                showAddDialog = true
                            )
                        }
                    }
                }
            )
        }
    }

    fun selectLocalProduct(product: LocalProductEntity) {
        onBarcodeScanned(product.barcode)
    }

    fun openAddProductDialog(barcode: String? = null) {
        _uiState.update { it.copy(showAddDialog = true, unknownBarcode = barcode ?: it.unknownBarcode ?: "") }
    }

    fun closeAddProductDialog() {
        _uiState.update { it.copy(showAddDialog = false) }
    }

    fun saveCustomProduct(
        barcode: String,
        name: String,
        brand: String?,
        ingredients: String?,
        risk: FodmapRisk,
        notes: String?
    ) {
        viewModelScope.launch {
            val result = repository.saveCustomProduct(
                barcode = barcode,
                name = name,
                brand = brand,
                ingredients = ingredients,
                risk = risk,
                notes = notes
            )
            _uiState.update {
                it.copy(
                    result = result,
                    error = null,
                    unknownBarcode = null,
                    showAddDialog = false
                )
            }
        }
    }

    fun clearResult() {
        _uiState.update { it.copy(result = null, error = null, unknownBarcode = null, showAddDialog = false) }
    }

    class Factory(private val repository: ProductScannerRepository) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T {
            if (modelClass.isAssignableFrom(ScannerViewModel::class.java)) {
                return ScannerViewModel(repository) as T
            }
            throw IllegalArgumentException("Unknown ViewModel class: ${modelClass.name}")
        }
    }
}
