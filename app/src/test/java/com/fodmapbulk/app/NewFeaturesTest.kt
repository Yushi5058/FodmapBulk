package com.fodmapbulk.app

import com.fodmapbulk.app.domain.engine.IngredientOcrParser
import com.fodmapbulk.app.domain.engine.LocalFodmapAiCoach
import com.fodmapbulk.app.domain.engine.NutritionTableOcrParser
import com.fodmapbulk.app.domain.model.FodmapRisk
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test

class NewFeaturesTest {

    @Test
    fun testLocalAiCoachAnswersMoroccanAndMonashQueries() {
        val anisResponse = LocalFodmapAiCoach.processMessage("Can I eat Croquants anis for my bulk?")
        assertTrue(anisResponse.replyText.contains("Croquants", ignoreCase = true))

        val eblyResponse = LocalFodmapAiCoach.processMessage("Is Ebly blé à poêler safe?")
        assertTrue(eblyResponse.replyText.contains("Ebly", ignoreCase = true))

        val tagineResponse = LocalFodmapAiCoach.processMessage("How to make a Moroccan tagine low-FODMAP?")
        assertTrue(tagineResponse.replyText.contains("Garlic", ignoreCase = true) || tagineResponse.replyText.contains("oil", ignoreCase = true))

        val monashResponse = LocalFodmapAiCoach.processMessage("Explain the Monash 3-phase protocol")
        assertTrue(monashResponse.replyText.contains("Phase 1", ignoreCase = true))
        assertTrue(monashResponse.replyText.contains("Reintroduction", ignoreCase = true))
    }

    @Test
    fun testNutritionTableOcrParsing() {
        val sampleTable = """
            VALEURS NUTRITIONNELLES MOYENNES POUR 100g:
            Energie: 1540 kJ / 365 kcal
            Matieres grasses: 3.5 g
            dont acides gras satures: 0.8 g
            Glucides: 72.0 g
            dont sucres: 1.2 g
            Proteines: 12.5 g
            Sel: 0.02 g
        """.trimIndent()

        val parsed = NutritionTableOcrParser.parse(sampleTable)
        assertEquals(365f, parsed.caloriesPer100g, 1.0f)
        assertEquals(12.5f, parsed.proteinPer100g, 0.1f)
        assertEquals(72.0f, parsed.carbsPer100g, 0.1f)
        assertEquals(3.5f, parsed.fatPer100g, 0.1f)
    }

    @Test
    fun testIngredientOcrParsing() {
        val sampleIngredients = "INGREDIENTS: Farine de ble, sucre, oignons deshydrates, ail en poudre, huile de tournesol."
        val result = IngredientOcrParser.parse(sampleIngredients)

        assertEquals(FodmapRisk.RED, result.analysisResult.risk)
        assertTrue(result.extractedTriggersSummary.contains("Wheat") || result.extractedTriggersSummary.contains("Farine de ble"))
        assertTrue(result.extractedTriggersSummary.contains("ail") || result.extractedTriggersSummary.contains("Garlic") || result.extractedTriggersSummary.contains("oignon"))
    }
}
