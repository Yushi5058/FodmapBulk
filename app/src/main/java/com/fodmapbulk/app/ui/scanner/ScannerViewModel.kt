package com.fodmapbulk.app.ui.scanner

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.fodmapbulk.app.data.local.LocalProductEntity
import com.fodmapbulk.app.data.remote.VisionAiClient
import com.fodmapbulk.app.data.remote.VisionConfig
import com.fodmapbulk.app.data.remote.VisionIngredientResult
import com.fodmapbulk.app.data.remote.VisionLabelResult
import com.fodmapbulk.app.data.repository.OFFSearchItem
import com.fodmapbulk.app.data.repository.IncompleteNutritionException
import com.fodmapbulk.app.data.repository.ProductNotFoundException
import com.fodmapbulk.app.data.repository.ProductScannerRepository
import com.fodmapbulk.app.domain.engine.FodmapRuleEngine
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
    val isSearchingOff: Boolean = false,
    // Vision AI fallback
    val visionConfigured: Boolean = false,
    val isVisionLoading: Boolean = false,
    val visionLabelResult: VisionLabelResult? = null,
    val visionIngredientResult: IngredientVisionUi? = null,
    val visionError: String? = null
)

data class IngredientVisionUi(
    val ingredientsText: String,
    val triggers: List<String>,
    val risk: FodmapRisk,
    val caloriesPer100g: Float?,
    val proteinPer100g: Float?,
    val carbsPer100g: Float?,
    val fatPer100g: Float?,
    val confidence: String,
    val productName: String?
)

class ScannerViewModel(
    private val repository: ProductScannerRepository,
    private val visionClient: VisionAiClient = VisionAiClient()
) : ViewModel() {
    private val _uiState = MutableStateFlow(
        ScannerUiState(visionConfigured = VisionConfig.fromBuildConfig().isUsable)
    )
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

    fun analyzeVisionLabel(imageJpeg: ByteArray) {
        _uiState.update { it.copy(isVisionLoading = true, visionError = null, visionLabelResult = null) }
        viewModelScope.launch {
            visionClient.analyzeLabel(imageJpeg).fold(
                onSuccess = { result ->
                    _uiState.update { it.copy(isVisionLoading = false, visionLabelResult = result) }
                },
                onFailure = { error ->
                    _uiState.update {
                        it.copy(isVisionLoading = false, visionError = error.message ?: "AI label scan failed")
                    }
                }
            )
        }
    }

    fun analyzeVisionIngredients(imageJpeg: ByteArray) {
        _uiState.update { it.copy(isVisionLoading = true, visionError = null, visionIngredientResult = null) }
        viewModelScope.launch {
            visionClient.analyzeIngredients(imageJpeg).fold(
                onSuccess = { result ->
                    val local = FodmapRuleEngine.analyzePackaged(result.ingredientsText, result.productName)
                    val mergedTriggers = (local.flaggedTriggers + result.aiTriggerWords)
                        .map { it.trim() }
                        .filter { it.isNotBlank() }
                        .distinct()
                    _uiState.update {
                        it.copy(
                            isVisionLoading = false,
                            visionIngredientResult = IngredientVisionUi(
                                ingredientsText = result.ingredientsText,
                                triggers = mergedTriggers,
                                risk = local.risk,
                                caloriesPer100g = result.macros?.calories,
                                proteinPer100g = result.macros?.protein,
                                carbsPer100g = result.macros?.carbs,
                                fatPer100g = result.macros?.fat,
                                confidence = result.confidence,
                                productName = result.productName
                            )
                        )
                    }
                },
                onFailure = { error ->
                    _uiState.update {
                        it.copy(isVisionLoading = false, visionError = error.message ?: "AI ingredient scan failed")
                    }
                }
            )
        }
    }

    fun dismissVisionLabelResult() {
        _uiState.update { it.copy(visionLabelResult = null) }
    }

    fun dismissVisionIngredientResult() {
        _uiState.update { it.copy(visionIngredientResult = null) }
    }

    fun saveVisionLabel(
        name: String,
        brand: String?,
        calories: Float,
        protein: Float,
        carbs: Float,
        fat: Float
    ) {
        viewModelScope.launch {
            val finalName = name.ifBlank { "AI Label Scan" }
            val barcode = "ai_label_${System.currentTimeMillis() % 10000000}"
            repository.saveCustomProduct(
                barcode = barcode,
                name = finalName,
                brand = brand?.ifBlank { "AI Vision" },
                ingredients = null,
                risk = FodmapRisk.GREEN,
                caloriesPer100g = calories,
                proteinPer100g = protein,
                carbsPer100g = carbs,
                fatPer100g = fat,
                notes = "AI-estimated from a nutrition-label photo. Verify before relying on it.",
                source = "AI_VISION_LABEL",
                isEstimated = true
            )
            _uiState.update {
                it.copy(
                    visionLabelResult = null,
                    notificationMessage = "✓ Saved '$finalName' as Estimated. Review it in custom foods."
                )
            }
        }
    }

    fun saveVisionIngredients(
        name: String,
        ingredients: String,
        risk: FodmapRisk,
        calories: Float,
        protein: Float,
        carbs: Float,
        fat: Float
    ) {
        viewModelScope.launch {
            val finalName = name.ifBlank { "AI Ingredient Scan" }
            val barcode = "ai_ing_${System.currentTimeMillis() % 10000000}"
            repository.saveCustomProduct(
                barcode = barcode,
                name = finalName,
                brand = "AI Vision",
                ingredients = ingredients,
                risk = risk,
                caloriesPer100g = calories,
                proteinPer100g = protein,
                carbsPer100g = carbs,
                fatPer100g = fat,
                notes = "AI-estimated from an ingredient-list photo. Confirm label macros when possible.",
                source = "AI_VISION_INGREDIENTS",
                isEstimated = true
            )
            _uiState.update {
                it.copy(
                    visionIngredientResult = null,
                    notificationMessage = "✓ Saved '$finalName' as Estimated. Review it in custom foods."
                )
            }
        }
    }

    fun clearVisionError() {
        _uiState.update { it.copy(visionError = null) }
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
