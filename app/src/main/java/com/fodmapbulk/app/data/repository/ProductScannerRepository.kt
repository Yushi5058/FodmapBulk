package com.fodmapbulk.app.data.repository

import com.fodmapbulk.app.data.local.LocalProductDao
import com.fodmapbulk.app.data.local.LocalProductEntity
import com.fodmapbulk.app.data.remote.OpenFoodFactsApi
import com.fodmapbulk.app.data.remote.OFFNutriments
import com.fodmapbulk.app.domain.engine.FodmapClassifier
import com.fodmapbulk.app.domain.engine.FodmapRuleEngine
import com.fodmapbulk.app.domain.model.AnalysisResult
import com.fodmapbulk.app.domain.model.FodmapRisk
import kotlinx.coroutines.flow.Flow

data class OFFSearchItem(
    val barcode: String,
    val productName: String,
    val brands: String?,
    val ingredientsText: String?,
    val caloriesPer100g: Float,
    val proteinPer100g: Float,
    val carbsPer100g: Float,
    val fatPer100g: Float,
    val sugarsPer100g: Float?,
    val fiberPer100g: Float?,
    val sodiumPer100g: Float?,
    val risk: FodmapRisk,
    val statusTagLabel: String,
    val clinicalNotes: String,
    val nutritionComplete: Boolean = true
)

class ProductScannerRepository(
    private val api: OpenFoodFactsApi,
    private val engine: FodmapRuleEngine,
    private val localProductDao: LocalProductDao
) {
    val allLocalProducts: Flow<List<LocalProductEntity>> = localProductDao.getAllProducts()

    fun searchLocalProducts(query: String): Flow<List<LocalProductEntity>> =
        localProductDao.searchProducts(query.trim())

    suspend fun scan(barcodeRaw: String): Result<AnalysisResult> {
        val barcode = barcodeRaw.trim()
        if (barcode.isBlank()) {
            return Result.failure(IllegalArgumentException("Barcode cannot be blank"))
        }

        // 1. Check local catalog first (Moroccan items, user additions, previous scans)
        val local = localProductDao.getByBarcode(barcode)
        if (local != null) {
            val flags = if (local.flaggedTriggers.isNotBlank()) {
                local.flaggedTriggers.split(", ").filter { it.isNotBlank() }
            } else emptyList()

            return Result.success(
                AnalysisResult(
                    productName = local.productName + if (!local.brand.isNullOrBlank()) " (${local.brand})" else "",
                    risk = local.risk,
                    flaggedTriggers = flags,
                    clinicalNotes = local.notes ?: "From local Moroccan / custom database catalog.",
                    rawIngredients = local.ingredientsText,
                    barcode = local.barcode
                )
            )
        }

        // 2. Query Open Food Facts v2 API
        return try {
            val response = api.getProduct(barcode)
            if (response.status == 1 && response.product != null) {
                val product = response.product
                val ingredientsText = product.ingredientsText
                    ?: product.ingredientsTextFr
                    ?: product.ingredients?.mapNotNull { it.text ?: it.id }?.joinToString(", ")

                val name = product.productName ?: product.productNameFr ?: "Product ($barcode)"
                val analysis = engine.analyzePackaged(ingredientsText, name)
                val finalResult = analysis.copy(barcode = barcode)

                // Extract nutriments if present. A product without per-100 g macros is
                // unusable for the diary: reject it instead of caching fake zeros.
                val nutriments = product.nutriments
                val missingFields = missingNutritionFields(nutriments)
                if (missingFields.isNotEmpty()) {
                    return Result.failure(IncompleteNutritionException(barcode, missingFields))
                }
                val cals = nutriments!!.energyKcal100g!!
                val prot = nutriments.proteins100g!!
                val carbs = nutriments.carbohydrates100g!!
                val fat = nutriments.fat100g!!
                val sugars = nutriments.sugars100g
                val fiber = nutriments.fiber100g
                val sodium = nutriments.sodium100g
                val statusTag = FodmapClassifier.classifyStatusTag(name, ingredientsText)

                // Cache in local products for offline access
                localProductDao.insertOrUpdate(
                    LocalProductEntity(
                        barcode = barcode,
                        productName = name,
                        brand = product.brands,
                        ingredientsText = ingredientsText,
                        risk = finalResult.risk,
                        flaggedTriggers = finalResult.flaggedTriggers.joinToString(", "),
                        primaryFodmapSubgroup = "Open Food Facts",
                        caloriesPer100g = cals,
                        proteinPer100g = prot,
                        carbsPer100g = carbs,
                        fatPer100g = fat,
                        sugarsPer100g = sugars,
                        fiberPer100g = fiber,
                        sodiumPer100g = sodium,
                        fodmapStatusTag = statusTag.name,
                        notes = finalResult.clinicalNotes,
                        isCustom = false,
                        source = "OPEN_FOOD_FACTS",
                        updatedAt = System.currentTimeMillis()
                    )
                )

                Result.success(finalResult)
            } else {
                Result.failure(ProductNotFoundException(barcode))
            }
        } catch (e: Exception) {
            Result.failure(if (e is retrofit2.HttpException && e.code() == 404) ProductNotFoundException(barcode) else e)
        }
    }

    suspend fun searchRemoteProducts(query: String): Result<List<OFFSearchItem>> {
        val clean = query.trim()
        if (clean.isBlank()) return Result.success(emptyList())
        return try {
            val response = api.searchProducts(clean)
            val items = response.products.orEmpty().mapNotNull { product ->
                val code = product.code?.takeIf { it.isNotBlank() } ?: return@mapNotNull null
                val name = product.productName ?: product.productNameFr ?: return@mapNotNull null
                val ing = product.ingredientsText ?: product.ingredientsTextFr
                val analysis = engine.analyzePackaged(ing, name)
                val statusTag = FodmapClassifier.classifyStatusTag(name, ing)
                val n = product.nutriments
                val missing = missingNutritionFields(n)
                OFFSearchItem(
                    barcode = code,
                    productName = name,
                    brands = product.brands,
                    ingredientsText = ing,
                    caloriesPer100g = n?.energyKcal100g ?: 0f,
                    proteinPer100g = n?.proteins100g ?: 0f,
                    carbsPer100g = n?.carbohydrates100g ?: 0f,
                    fatPer100g = n?.fat100g ?: 0f,
                    sugarsPer100g = n?.sugars100g,
                    fiberPer100g = n?.fiber100g,
                    sodiumPer100g = n?.sodium100g,
                    risk = analysis.risk,
                    statusTagLabel = statusTag.label,
                    clinicalNotes = analysis.clinicalNotes,
                    nutritionComplete = missing.isEmpty()
                )
            }
            Result.success(items)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend fun saveOffProductToLocal(item: OFFSearchItem) {
        if (!item.nutritionComplete) {
            throw IncompleteNutritionException(item.barcode, listOf("calories", "protein", "carbs", "fat"))
        }
        val analysis = engine.analyzePackaged(item.ingredientsText, item.productName)
        val statusTag = FodmapClassifier.classifyStatusTag(item.productName, item.ingredientsText)
        localProductDao.insertOrUpdate(
            LocalProductEntity(
                barcode = item.barcode,
                productName = item.productName,
                brand = item.brands,
                ingredientsText = item.ingredientsText,
                risk = item.risk,
                flaggedTriggers = analysis.flaggedTriggers.joinToString(", "),
                primaryFodmapSubgroup = statusTag.label,
                caloriesPer100g = item.caloriesPer100g,
                proteinPer100g = item.proteinPer100g,
                carbsPer100g = item.carbsPer100g,
                fatPer100g = item.fatPer100g,
                sugarsPer100g = item.sugarsPer100g,
                fiberPer100g = item.fiberPer100g,
                sodiumPer100g = item.sodiumPer100g,
                fodmapStatusTag = statusTag.name,
                notes = item.clinicalNotes,
                isCustom = true,
                source = "OPEN_FOOD_FACTS",
                updatedAt = System.currentTimeMillis()
            )
        )
    }

    suspend fun saveCustomProduct(
        barcode: String,
        name: String,
        brand: String? = null,
        ingredients: String? = null,
        risk: FodmapRisk,
        caloriesPer100g: Float = 0f,
        proteinPer100g: Float = 0f,
        carbsPer100g: Float = 0f,
        fatPer100g: Float = 0f,
        notes: String? = null,
        servingGrams: Float? = null,
        servingLabel: String? = null,
        source: String = "OCR",
        isEstimated: Boolean = false
    ): AnalysisResult {
        val analysis = engine.analyzePackaged(ingredients, name)
        val finalRisk = if (risk != FodmapRisk.GREEN && analysis.risk == FodmapRisk.GREEN) risk else analysis.risk

        val entity = LocalProductEntity(
            barcode = barcode.trim(),
            productName = name.trim(),
            brand = brand?.trim()?.ifBlank { null },
            ingredientsText = ingredients?.trim()?.ifBlank { null },
            risk = finalRisk,
            flaggedTriggers = analysis.flaggedTriggers.joinToString(", "),
            primaryFodmapSubgroup = "Custom / OCR Addition",
            caloriesPer100g = caloriesPer100g,
            proteinPer100g = proteinPer100g,
            carbsPer100g = carbsPer100g,
            fatPer100g = fatPer100g,
            notes = notes?.trim()?.ifBlank { null } ?: analysis.clinicalNotes,
            isCustom = true,
            servingGrams = servingGrams?.takeIf { it > 0f },
            servingLabel = servingLabel?.trim()?.ifBlank { null },
            source = source,
            isEstimated = isEstimated,
            updatedAt = System.currentTimeMillis()
        )
        localProductDao.insertOrUpdate(entity)

        return AnalysisResult(
            productName = entity.productName,
            risk = entity.risk,
            flaggedTriggers = analysis.flaggedTriggers,
            clinicalNotes = entity.notes ?: analysis.clinicalNotes,
            rawIngredients = entity.ingredientsText,
            barcode = entity.barcode
        )
    }
}

class ProductNotFoundException(val barcode: String) :
    Exception("Product not found in Open Food Facts ($barcode). You can add it to your local catalog using OCR below.")

class IncompleteNutritionException(val barcode: String, val missingFields: List<String>) :
    Exception(
        "Open Food Facts has incomplete nutrition for $barcode (missing: ${missingFields.joinToString(", ")}). " +
            "Scan the nutrition label instead; the product was not saved."
    )

internal fun missingNutritionFields(nutriments: OFFNutriments?): List<String> {
    if (nutriments == null) return listOf("calories", "protein", "carbs", "fat")
    val missing = mutableListOf<String>()
    if (nutriments.energyKcal100g == null || nutriments.energyKcal100g < 0f) missing += "calories"
    if (nutriments.proteins100g == null || nutriments.proteins100g < 0f) missing += "protein"
    if (nutriments.carbohydrates100g == null || nutriments.carbohydrates100g < 0f) missing += "carbs"
    if (nutriments.fat100g == null || nutriments.fat100g < 0f) missing += "fat"
    return missing
}
