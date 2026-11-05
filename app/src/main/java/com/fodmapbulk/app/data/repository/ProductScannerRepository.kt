package com.fodmapbulk.app.data.repository

import com.fodmapbulk.app.data.local.LocalProductDao
import com.fodmapbulk.app.data.local.LocalProductEntity
import com.fodmapbulk.app.data.remote.OpenFoodFactsApi
import com.fodmapbulk.app.domain.engine.FodmapRuleEngine
import com.fodmapbulk.app.domain.model.AnalysisResult
import com.fodmapbulk.app.domain.model.FodmapRisk
import kotlinx.coroutines.flow.Flow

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

                // Extract nutriments if present
                val nutriments = product.nutriments
                val cals = nutriments?.energyKcal100g ?: 0f
                val prot = nutriments?.proteins100g ?: 0f
                val carbs = nutriments?.carbohydrates100g ?: 0f
                val fat = nutriments?.fat100g ?: 0f

                // Cache in local products for offline access
                localProductDao.insertOrUpdate(
                    LocalProductEntity(
                        barcode = barcode,
                        productName = name,
                        ingredientsText = ingredientsText,
                        risk = finalResult.risk,
                        flaggedTriggers = finalResult.flaggedTriggers.joinToString(", "),
                        primaryFodmapSubgroup = "Open Food Facts",
                        caloriesPer100g = cals,
                        proteinPer100g = prot,
                        carbsPer100g = carbs,
                        fatPer100g = fat,
                        notes = finalResult.clinicalNotes,
                        isCustom = false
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
        notes: String? = null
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
            isCustom = true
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
