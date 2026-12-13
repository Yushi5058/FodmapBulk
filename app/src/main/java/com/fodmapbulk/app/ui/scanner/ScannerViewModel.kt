package com.fodmapbulk.app.ui.scanner

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.fodmapbulk.app.data.local.LocalProductEntity
import com.fodmapbulk.app.data.repository.OFFSearchItem
import com.fodmapbulk.app.data.repository.IncompleteNutritionException
import com.fodmapbulk.app.data.repository.ProductNotFoundException
import com.fodmapbulk.app.data.repository.ProductScannerRepository
import com.fodmapbulk.app.domain.engine.IngredientOcrParser
import com.fodmapbulk.app.domain.engine.NutritionTableOcrParser
import com.fodmapbulk.app.domain.model.AnalysisResult
import com.fodmapbulk.app.domain.model.FodmapRisk
import com.fodmapbulk.app.domain.ocr.LabelOcrAnalyzer
import com.fodmapbulk.app.domain.ocr.OcrLabelAnalysis
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class ScannerUiState(
    val scannerMode: Int = 0, // 0 = Whole Foods Catalog, 1 = Barcode Scanner, 2 = Smart Camera OCR
    val isLoading: Boolean = false,
    val result: AnalysisResult? = null,
    val error: String? = null,
    val unknownBarcode: String? = null,
    val showAddDialog: Boolean = false,
    val notificationMessage: String? = null,
    // OCR Label Analysis State
    val ocrLabelAnalysis: OcrLabelAnalysis? = null,
    val liveOcrInputText: String = "",
    // Smart OCR fields for adding custom product
    val ocrIngredientsRaw: String = "",
    val ocrNutritionRaw: String = "",
    val ocrParsedCalories: Float = 0f,
    val ocrParsedProtein: Float = 0f,
    val ocrParsedCarbs: Float = 0f,
    val ocrParsedFat: Float = 0f,
    val ocrDetectedRisk: FodmapRisk = FodmapRisk.GREEN,
    val ocrDetectedTriggers: String = "",
    // Live Open Food Facts Search
    val offSearchQuery: String = "",
    val offSearchResults: List<OFFSearchItem> = emptyList(),
    val isSearchingOff: Boolean = false
)

class ScannerViewModel(private val repository: ProductScannerRepository) : ViewModel() {
    private val _uiState = MutableStateFlow(ScannerUiState())
    val uiState: StateFlow<ScannerUiState> = _uiState.asStateFlow()

    private val labelOcrAnalyzer = LabelOcrAnalyzer { analysis ->
        _uiState.update { it.copy(ocrLabelAnalysis = analysis) }
    }

    val localProducts: StateFlow<List<LocalProductEntity>> = repository.allLocalProducts
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    fun setScannerMode(mode: Int) {
        _uiState.update { it.copy(scannerMode = mode, error = null, notificationMessage = null) }
    }

    fun dismissNotification() {
        _uiState.update { it.copy(notificationMessage = null) }
    }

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

    fun analyzeOcrLabelText(text: String) {
        _uiState.update { it.copy(liveOcrInputText = text) }
        val analysis = labelOcrAnalyzer.analyzeText(text)
        val parsedNutrition = NutritionTableOcrParser.parse(text)
        _uiState.update {
            it.copy(
                ocrLabelAnalysis = analysis,
                ocrParsedCalories = parsedNutrition.caloriesPer100g,
                ocrParsedProtein = parsedNutrition.proteinPer100g,
                ocrParsedCarbs = parsedNutrition.carbsPer100g,
                ocrParsedFat = parsedNutrition.fatPer100g
            )
        }
    }

    /**
     * One-Tap Auto-Add scanned product to local Room database!
     */
    fun autoSaveOcrProduct(
        name: String,
        rawText: String,
        risk: FodmapRisk,
        calories: Float,
        protein: Float,
        carbs: Float,
        fat: Float
    ) {
        viewModelScope.launch {
            val barcode = "ocr_${System.currentTimeMillis() % 10000000}"
            val finalName = name.ifBlank { "Scanned Food Product" }
            repository.saveCustomProduct(
                barcode = barcode,
                name = finalName,
                brand = "OCR Scanned",
                ingredients = rawText,
                risk = risk,
                caloriesPer100g = calories,
                proteinPer100g = protein,
                carbsPer100g = carbs,
                fatPer100g = fat,
                notes = "Auto-added via Multi-Language Camera OCR (${risk.name})"
            )
            _uiState.update {
                it.copy(
                    notificationMessage = "✓ Automatically added '$finalName' ($barcode) to Local Database!"
                )
            }
        }
    }

    fun clearScanResult() {
        _uiState.update { it.copy(result = null, error = null) }
    }

    fun clearOcrAnalysis() {
        _uiState.update { it.copy(ocrLabelAnalysis = null, liveOcrInputText = "") }
    }

    fun selectLocalProduct(product: LocalProductEntity) {
        onBarcodeScanned(product.barcode)
    }

    fun openAddProductDialog(barcode: String? = null) {
        _uiState.update {
            it.copy(
                showAddDialog = true,
                unknownBarcode = barcode ?: it.unknownBarcode ?: "",
                ocrIngredientsRaw = "",
                ocrNutritionRaw = "",
                ocrParsedCalories = 0f,
                ocrParsedProtein = 0f,
                ocrParsedCarbs = 0f,
                ocrParsedFat = 0f,
                ocrDetectedRisk = FodmapRisk.GREEN,
                ocrDetectedTriggers = ""
            )
        }
    }

    fun closeAddProductDialog() {
        _uiState.update { it.copy(showAddDialog = false) }
    }

    fun onIngredientsOcrTextExtracted(text: String) {
        val parsed = IngredientOcrParser.parse(text)
        _uiState.update {
            it.copy(
                ocrIngredientsRaw = parsed.cleanedIngredientsText,
                ocrDetectedRisk = parsed.analysisResult.risk,
                ocrDetectedTriggers = parsed.extractedTriggersSummary
            )
        }
    }

    fun onNutritionOcrTextExtracted(text: String) {
        val parsed = NutritionTableOcrParser.parse(text)
        _uiState.update {
            it.copy(
                ocrNutritionRaw = text,
                ocrParsedCalories = parsed.caloriesPer100g,
                ocrParsedProtein = parsed.proteinPer100g,
                ocrParsedCarbs = parsed.carbsPer100g,
                ocrParsedFat = parsed.fatPer100g
            )
        }
    }

    fun saveOcrProduct(
        barcode: String,
        name: String,
        brand: String?,
        ingredients: String?,
        risk: FodmapRisk,
        calories: Float,
        protein: Float,
        carbs: Float,
        fat: Float,
        notes: String?
    ) {
        viewModelScope.launch {
            val result = repository.saveCustomProduct(
                barcode = barcode,
                name = name,
                brand = brand,
                ingredients = ingredients,
                risk = risk,
                caloriesPer100g = calories,
                proteinPer100g = protein,
                carbsPer100g = carbs,
                fatPer100g = fat,
                notes = notes
            )
            _uiState.update {
                it.copy(
                    result = result,
                    error = null,
                    unknownBarcode = null,
                    showAddDialog = false,
                    notificationMessage = "✓ Saved '$name' to Local Database!"
                )
            }
        }
    }

    fun updateOffSearchQuery(query: String) {
        _uiState.update { it.copy(offSearchQuery = query) }
    }

    fun searchOpenFoodFacts() {
        val q = _uiState.value.offSearchQuery.trim()
        if (q.isBlank()) return
        _uiState.update { it.copy(isSearchingOff = true, error = null) }
        viewModelScope.launch {
            repository.searchRemoteProducts(q).fold(
                onSuccess = { items ->
                    _uiState.update {
                        it.copy(
                            isSearchingOff = false,
                            offSearchResults = items,
                            notificationMessage = if (items.isEmpty()) "No Open Food Facts matches for '$q'." else null
                        )
                    }
                },
                onFailure = { e ->
                    _uiState.update {
                        it.copy(
                            isSearchingOff = false,
                            error = "OFF search failed: ${e.message ?: "Network error"}"
                        )
                    }
                }
            )
        }
    }

    fun saveOffItemToLocal(item: OFFSearchItem) {
        viewModelScope.launch {
            try {
                repository.saveOffProductToLocal(item)
                _uiState.update {
                    it.copy(notificationMessage = "✓ Saved '${item.productName}' to Local Custom Foods!")
                }
            } catch (e: IncompleteNutritionException) {
                _uiState.update {
                    it.copy(
                        error = e.message,
                        notificationMessage = null
                    )
                }
            }
        }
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
