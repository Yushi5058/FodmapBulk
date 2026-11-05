package com.fodmapbulk.app.domain.model

data class AnalysisResult(
    val productName: String?,
    val risk: FodmapRisk,
    val flaggedTriggers: List<String>,
    val clinicalNotes: String,
    val rawIngredients: String?,
    val barcode: String? = null
)
