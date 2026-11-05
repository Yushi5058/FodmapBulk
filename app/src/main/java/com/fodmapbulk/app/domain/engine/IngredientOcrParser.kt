package com.fodmapbulk.app.domain.engine

import com.fodmapbulk.app.domain.model.AnalysisResult
import com.fodmapbulk.app.domain.model.FodmapRisk

data class ParsedIngredientsResult(
    val cleanedIngredientsText: String,
    val analysisResult: AnalysisResult,
    val extractedTriggersSummary: String
)

object IngredientOcrParser {

    fun parse(rawOcrText: String): ParsedIngredientsResult {
        // Clean OCR noise: replace broken line wraps, normalize spaces, strip prefixes
        var text = rawOcrText.lines()
            .map { it.trim() }
            .filter { it.isNotBlank() }
            .joinToString(" ")
            .replace("\\s+".toRegex(), " ")

        // Strip leading prefix keywords
        val prefixRegex = "(?i)^(?:ingr[eé]dients?\\s*:?|composition\\s*:?|contains\\s*:?)\\s*".toRegex()
        text = text.replace(prefixRegex, "").trim()

        // Analyze using the app's established FodmapRuleEngine
        val analysis = FodmapRuleEngine.analyzePackaged(text)

        val triggersSummary = if (analysis.flaggedTriggers.isEmpty()) {
            "No known high-FODMAP ingredients detected."
        } else {
            analysis.flaggedTriggers.joinToString(", ")
        }

        return ParsedIngredientsResult(
            cleanedIngredientsText = text,
            analysisResult = analysis,
            extractedTriggersSummary = triggersSummary
        )
    }
}
