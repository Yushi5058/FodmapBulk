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

        // Energy / Calories matching (EN, FR, DE, ES)
        val energyMatch = findNumberAfterPattern(
            normalizedText,
            listOf(
                "(?:brennwert|energie|energy|valeur energetique|valor energetico|calor(?:y|ies|ias)?)[^0-9\\n]*([0-9]+(?:[.,][0-9]+)?)\\s*(?:kcal|cal)",
                "([0-9]+(?:[.,][0-9]+)?)\\s*(?:kcal|cal)",
                "(?:brennwert|energie|energy|valor energetico)[^0-9\\n]*([0-9]+(?:[.,][0-9]+)?)\\s*kj"
            )
        )
        if (energyMatch != null) {
            calories = energyMatch.first
            if (energyMatch.second.contains("kj", ignoreCase = true)) {
                calories = (calories / 4.184f).coerceAtLeast(0f)
            }
        }

        // Protein matching (EN, FR, DE, ES)
        val proteinMatch = findNumberAfterPattern(
            normalizedText,
            listOf(
                "(?:proteines?|protein|eiweiss|eiweis|proteinas?)[^0-9\\n]*([0-9]+(?:[.,][0-9]+)?)\\s*g?",
                "prot[^0-9\\n]*([0-9]+(?:[.,][0-9]+)?)\\s*g"
            )
        )
        if (proteinMatch != null) {
            protein = proteinMatch.first
        }

        // Carbohydrates matching (EN, FR, DE, ES)
        val carbsMatch = findNumberAfterPattern(
            normalizedText,
            listOf(
                "(?:glucides?|total carbohydrates?|carbohydrates?|kohlenhydrate|carbohidratos|hidratos de carbono)[^0-9\\n]*([0-9]+(?:[.,][0-9]+)?)\\s*g?",
                "carbs?[^0-9\\n]*([0-9]+(?:[.,][0-9]+)?)\\s*g"
            )
        )
        if (carbsMatch != null) {
            carbs = carbsMatch.first
        }

        // Sugars matching (EN, FR, DE, ES)
        val sugarsMatch = findNumberAfterPattern(
            normalizedText,
            listOf(
                "(?:dont sucres|of which sugars|davon zucker|de los cuales azucares|sucres?|sugars?|zucker|azucares?)[^0-9\\n]*([0-9]+(?:[.,][0-9]+)?)\\s*g?"
            )
        )
        if (sugarsMatch != null) {
            sugars = sugarsMatch.first
        }

        // Total Fat matching (EN, FR, DE, ES)
        val fatMatch = findNumberAfterPattern(
            normalizedText,
            listOf(
                "(?:matieres grasses|lipides?|total fat|fett|grasas? totales?|grasas?|fat)[^0-9\\n]*([0-9]+(?:[.,][0-9]+)?)\\s*g?"
            )
        )
        if (fatMatch != null) {
            fat = fatMatch.first
        }

        // Saturated Fat matching (EN, FR, DE, ES)
        val saturatesMatch = findNumberAfterPattern(
            normalizedText,
            listOf(
                "(?:dont acides gras satures|of which saturates|davon gesattigte fettsauren|de las cuales saturadas|satures|saturadas)[^0-9\\n]*([0-9]+(?:[.,][0-9]+)?)\\s*g?"
            )
        )
        if (saturatesMatch != null) {
            saturates = saturatesMatch.first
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
        for (patternStr in patterns) {
            val pattern = Pattern.compile(patternStr, Pattern.CASE_INSENSITIVE)
            val matcher = pattern.matcher(text)
            if (matcher.find()) {
                val numStr = matcher.group(1)?.replace(",", ".")
                val num = numStr?.toFloatOrNull()
                if (num != null) {
                    return Pair(num, matcher.group(0) ?: "")
                }
            }
        }
        return null
    }

    private fun normalize(str: String): String {
        return Normalizer.normalize(str, Normalizer.Form.NFD)
            .replace("\\p{InCombiningDiacriticalMarks}+".toRegex(), "")
            .lowercase()
    }
}
