package com.fodmapbulk.app.domain.model

import com.fodmapbulk.app.data.local.FoodEntity

data class PortionAnalysis(
    val food: FoodEntity,
    val grams: Int,
    val calories: Float,
    val protein: Float,
    val carbs: Float,
    val fat: Float,
    val risk: FodmapRisk,
    val stackingLoad: Float
)
