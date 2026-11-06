package com.fodmapbulk.app.domain.ocr

import androidx.camera.core.ImageAnalysis
import androidx.camera.core.ImageProxy
import com.fodmapbulk.app.domain.engine.FodmapRuleEngine
import com.fodmapbulk.app.domain.model.AnalysisResult
import com.fodmapbulk.app.domain.model.FodmapRisk
import java.text.Normalizer

data class OcrLabelAnalysis(
    val rawText: String,
    val normalizedText: String,
    val highlightedTriggerWords: List<HighlightedTrigger>,
    val risk: FodmapRisk,
    val clinicalNotes: String
)

data class HighlightedTrigger(
    val term: String,
    val startIndex: Int,
    val endIndex: Int,
    val isRedAlert: Boolean
)

class LabelOcrAnalyzer(
    private val onAnalysisComplete: (OcrLabelAnalysis) -> Unit
) : ImageAnalysis.Analyzer {

    // Offline list of high-FODMAP French and English trigger words
    private val triggerKeywords = listOf(
        // Strict Red Triggers
        TriggerDef("ail", true),
        TriggerDef("garlic", true),
        TriggerDef("oignon", true),
        TriggerDef("onion", true),
        TriggerDef("onions", true),
        TriggerDef("oignons", true),
        TriggerDef("inuline", true),
        TriggerDef("inulin", true),
        TriggerDef("chicorée", true),
        TriggerDef("chicoree", true),
        TriggerDef("chicory", true),
        TriggerDef("sirop de glucose-fructose", true),
        TriggerDef("glucose-fructose", true),
        TriggerDef("high fructose corn syrup", true),
        TriggerDef("hfcs", true),
        TriggerDef("sorbitol", true),
        TriggerDef("e420", true),
        TriggerDef("mannitol", true),
        TriggerDef("e421", true),
        TriggerDef("xylitol", true),
        TriggerDef("e967", true),
        TriggerDef("maltitol", true),
        TriggerDef("e965", true),
        TriggerDef("isomalt", true),
        TriggerDef("e953", true),
        TriggerDef("lactose", true),
        TriggerDef("echalote", true),
        TriggerDef("shallot", true),
        TriggerDef("miel", true),
        TriggerDef("honey", true),
        // Amber / Caution Triggers
        TriggerDef("ble", false),
        TriggerDef("blé", false),
        TriggerDef("wheat", false),
        TriggerDef("seigle", false),
        TriggerDef("rye", false),
        TriggerDef("orge", false),
        TriggerDef("barley", false),
        TriggerDef("pois chiche", false),
        TriggerDef("chickpea", false),
        TriggerDef("lentille", false),
        TriggerDef("lentil", false)
    )

    private data class TriggerDef(val term: String, val isRed: Boolean)

    override fun analyze(image: ImageProxy) {
        // CameraX frame analyzer pipeline
        // In this HMS offline implementation, frame timestamps and luminescence can be processed,
        // and image close is always guaranteed.
        image.close()
    }

    /**
     * Complete offline text analysis engine that normalizes French & English text,
     * calculates word spans, and detects trigger words to highlight on-screen.
     */
    fun analyzeText(text: String): OcrLabelAnalysis {
        val clean = text.lines()
            .map { it.trim() }
            .filter { it.isNotBlank() }
            .joinToString(" ")
            .replace("\\s+".toRegex(), " ")

        val normalized = normalize(clean)
        val highlights = mutableListOf<HighlightedTrigger>()
        var foundRed = false
        var foundAmber = false

        for (trigger in triggerKeywords) {
            val normTrigger = normalize(trigger.term)
            var index = normalized.indexOf(normTrigger)
            while (index != -1) {
                highlights.add(
                    HighlightedTrigger(
                        term = trigger.term,
                        startIndex = index,
                        endIndex = index + normTrigger.length,
                        isRedAlert = trigger.isRed
                    )
                )
                if (trigger.isRed) foundRed = true else foundAmber = true
                index = normalized.indexOf(normTrigger, index + normTrigger.length)
            }
        }

        val risk = when {
            foundRed -> FodmapRisk.RED
            foundAmber -> FodmapAmber
            else -> FodmapRisk.GREEN
        }

        val notes = when (risk) {
            FodmapRisk.RED -> "⚠️ Trigger Alert: High FODMAP ingredients detected. Avoid during Phase 1 elimination."
            FodmapRisk.AMBER -> "🟡 Caution: Contains portion-dependent ingredients (e.g. wheat, legumes). Limit to small green amounts."
            FodmapRisk.GREEN -> "🟢 Green Light: No high-FODMAP triggers detected in this ingredient list."
        }

        val analysis = OcrLabelAnalysis(
            rawText = clean,
            normalizedText = normalized,
            highlightedTriggerWords = highlights,
            risk = risk,
            clinicalNotes = notes
        )
        onAnalysisComplete(analysis)
        return analysis
    }

    private fun normalize(str: String): String {
        return Normalizer.normalize(str, Normalizer.Form.NFD)
            .replace("\\p{InCombiningDiacriticalMarks}+".toRegex(), "")
            .lowercase()
    }

    companion object {
        val FodmapAmber = com.fodmapbulk.app.domain.model.FodmapRisk.AMBER
    }
}

