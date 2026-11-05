package com.fodmapbulk.app.domain.engine

import java.text.Normalizer
import java.util.regex.Pattern

data class ParsedNutritionFacts(
    val caloriesPer100g: Float,
    val proteinPer100g: Float,
    val carbsPer100g: Float,
    val fatPer100g: Float,
    val sugarsPer100g: Float = 0f,
    val saturatesPer100g: Float = 0f,
    val rawExtractedLines: List<String> = emptyList()
)

object NutritionTableOcrParser {

    fun parse(ocrText: String): ParsedNutritionFacts {
        val lines = ocrText.lines().map { it.trim() }.filter { it.isNotBlank() }
        val normalizedText = normalize(ocrText)

        var calories = 0f
        var protein = 0f
        var carbs = 0f
        var fat = 0f
        var sugars = 0f
        var saturates = 0f

        // Energy / Calories matching
        val energyMatch = findNumberAfterPattern(
            normalizedText,
            listOf(
                "(?:energie|energy|valeur energetique|calor(?:y|ies)?)[^0-9\\n]*([0-9]+(?:[.,][0-9]+)?)\\s*(?:kcal|cal)",
                "([0-9]+(?:[.,][0-9]+)?)\\s*(?:kcal|cal)",
                "(?:energie|energy)[^0-9\\n]*([0-9]+(?:[.,][0-9]+)?)\\s*kj"
            )
        )
        if (energyMatch != null) {
            calories = energyMatch.first
            // If matched kJ, convert to kcal
            if (energyMatch.second.contains("kj", ignoreCase = true)) {
                calories = (calories / 4.184f).coerceAtLeast(0f)
            }
        }

        // Protein matching
        val proteinMatch = findNumberAfterPattern(
            normalizedText,
            listOf(
                "(?:proteines?|protein|eiweiss)[^0-9\\n]*([0-9]+(?:[.,][0-9]+)?)\\s*g?",
                "prot[^0-9\\n]*([0-9]+(?:[.,][0-9]+)?)\\s*g"
            )
        )
        if (proteinMatch != null) {
            protein = proteinMatch.first
        }

        // Carbohydrates matching
        val carbsMatch = findNumberAfterPattern(
            normalizedText,
            listOf(
                "(?:glucides?|total carbohydrates?|carbohydrates?|kohlenhydrate)[^0-9\\n]*([0-9]+(?:[.,][0-9]+)?)\\s*g?",
                "carbs?[^0-9\\n]*([0-9]+(?:[.,][0-9]+)?)\\s*g"
            )
        )
        if (carbsMatch != null) {
            carbs = carbsMatch.first
        }

        // Sugars matching
        val sugarsMatch = findNumberAfterPattern(
            normalizedText,
            listOf(
                "(?:dont sucres|of which sugars|davon zucker|sucres?|sugars?)[^0-9\\n]*([0-9]+(?:[.,][0-9]+)?)\\s*g?"
            )
        )
        if (sugarsMatch != null) {
            sugars = sugarsMatch.first
        }

        // Total Fat matching
        val fatMatch = findNumberAfterPattern(
            normalizedText,
            listOf(
                "(?:matieres grasses|lipides?|total fat|fett|fat)[^0-9\\n]*([0-9]+(?:[.,][0-9]+)?)\\s*g?"
            )
        )
        if (fatMatch != null) {
            fat = fatMatch.first
        }

        // Saturated Fat matching
        val saturatesMatch = findNumberAfterPattern(
            normalizedText,
            listOf(
                "(?:dont acides gras satures|of which saturates|gesattigte fettsauren|satures)[^0-9\\n]*([0-9]+(?:[.,][0-9]+)?)\\s*g?"
            )
        )
        if (saturatesMatch != null) {
            saturates = saturatesMatch.first
        }

        // Fallback: If calories are still 0 but macros were found, calculate Atwater calories
        if (calories <= 0f && (protein > 0f || carbs > 0f || fat > 0f)) {
            calories = (protein * 4f) + (carbs * 4f) + (fat * 9f)
        }

        return ParsedNutritionFacts(
            caloriesPer100g = calories,
            proteinPer100g = protein,
            carbsPer100g = carbs,
            fatPer100g = fat,
            sugarsPer100g = sugars,
            saturatesPer100g = saturates,
            rawExtractedLines = lines
        )
    }

    private fun findNumberAfterPattern(text: String, patterns: List<String>): Pair<Float, String>? {
        for (pat in patterns) {
            val matcher = Pattern.compile(pat, Pattern.CASE_INSENSITIVE).matcher(text)
            if (matcher.find()) {
                val matchedStr = matcher.group(0) ?: ""
                val numStr = matcher.group(1)?.replace(',', '.') ?: continue
                val parsed = numStr.toFloatOrNull()
                if (parsed != null && parsed >= 0f) {
                    return Pair(parsed, matchedStr)
                }
            }
        }
        return null
    }

    private fun normalize(text: String): String {
        return Normalizer.normalize(text, Normalizer.Form.NFD)
            .replace("\\p{InCombiningDiacriticalMarks}+".toRegex(), "")
            .lowercase()
            .replace("[oO](?=[0-9])".toRegex(), "0") // OCR character fix
    }
}

