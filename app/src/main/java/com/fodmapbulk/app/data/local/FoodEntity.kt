package com.fodmapbulk.app.data.local

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "foods")
data class FoodEntity(
    @PrimaryKey(autoGenerate = true)
    val id: Long = 0,
    val nameEn: String,
    val nameFr: String? = null,
    val category: String,
    val caloriesPer100g: Float,
    val proteinPer100g: Float,
    val carbsPer100g: Float,
    val fatPer100g: Float,
    val greenMaxGrams: Int,
    val amberMaxGrams: Int,
    val primaryFodmapSubgroup: String,
    val notes: String? = null
)
