package com.fodmapbulk.app.data.local

import androidx.room.Entity
import androidx.room.PrimaryKey
import com.fodmapbulk.app.domain.model.FodmapRisk

@Entity(tableName = "local_products")
data class LocalProductEntity(
    @PrimaryKey
    val barcode: String,
    val productName: String,
    val brand: String? = null,
    val ingredientsText: String? = null,
    val risk: FodmapRisk,
    val flaggedTriggers: String = "",
    val primaryFodmapSubgroup: String = "None",
    val caloriesPer100g: Float? = null,
    val proteinPer100g: Float? = null,
    val carbsPer100g: Float? = null,
    val fatPer100g: Float? = null,
    val sugarsPer100g: Float? = null,
    val fiberPer100g: Float? = null,
    val sodiumPer100g: Float? = null,
    val fodmapStatusTag: String = "PHASE_1_GREEN",
    val notes: String? = null,
    val isCustom: Boolean = false,
    val servingGrams: Float? = null,
    val servingLabel: String? = null,
    val source: String = "MANUAL",
    val isEstimated: Boolean = false,
    val updatedAt: Long = 0L
)
