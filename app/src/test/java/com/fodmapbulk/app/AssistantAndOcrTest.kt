package com.fodmapbulk.app

import com.fodmapbulk.app.domain.model.FodmapRisk
import com.fodmapbulk.app.domain.ocr.LabelOcrAnalyzer
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class AssistantAndOcrTest {

    @Test
    fun testLabelOcrAnalyzerDetectsFrenchAndEnglishTriggers() {
        val analyzer = LabelOcrAnalyzer {}

        val redLabel = "Ingrédients: Sauce tomate, viande hachée, oignon, ail, inuline, sirop de glucose-fructose."
        val analysis = analyzer.analyzeText(redLabel)

        assertEquals(FodmapRisk.RED, analysis.risk)
        assertTrue(analysis.highlightedTriggerWords.any { it.term.equals("ail", ignoreCase = true) })
        assertTrue(analysis.highlightedTriggerWords.any { it.term.equals("oignon", ignoreCase = true) })
        assertTrue(analysis.highlightedTriggerWords.any { it.term.equals("inuline", ignoreCase = true) })
        assertTrue(analysis.clinicalNotes.contains("Trigger Alert", ignoreCase = true))
    }

    @Test
    fun testLabelOcrAnalyzerGreenProduct() {
        val analyzer = LabelOcrAnalyzer {}

        val greenLabel = "Composition: Riz basmati blanc 100%, sel de mer."
        val analysis = analyzer.analyzeText(greenLabel)

        assertEquals(FodmapRisk.GREEN, analysis.risk)
        assertTrue(analysis.highlightedTriggerWords.isEmpty())
        assertTrue(analysis.clinicalNotes.contains("Green Light", ignoreCase = true))
    }

    @Test
    fun testLabelOcrAnalyzerAmberPortionWarning() {
        val analyzer = LabelOcrAnalyzer {}

        val amberLabel = "Ingrédients: Farine de blé complet, eau, levure, sel."
        val analysis = analyzer.analyzeText(amberLabel)

        assertEquals(FodmapRisk.AMBER, analysis.risk)
        assertTrue(analysis.highlightedTriggerWords.any { it.term.contains("blé", ignoreCase = true) || it.term.contains("ble", ignoreCase = true) })
        assertTrue(analysis.clinicalNotes.contains("Caution", ignoreCase = true))
    }
}

