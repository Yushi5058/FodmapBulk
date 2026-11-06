package com.fodmapbulk.app.domain.ocr

import androidx.camera.core.ImageAnalysis
import androidx.camera.core.ImageProxy
import com.fodmapbulk.app.domain.engine.FodmapRuleEngine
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

    // Offline list of high-FODMAP triggers across English, French, German, and Spanish
    private val triggerKeywords = listOf(
        // Strict Red Triggers (EN, FR, DE, ES)
        TriggerDef("garlic", true),
        TriggerDef("ail", true),
        TriggerDef("knoblauch", true),
        TriggerDef("ajo", true),
        TriggerDef("onion", true),
        TriggerDef("onions", true),
        TriggerDef("oignon", true),
        TriggerDef("oignons", true),
        TriggerDef("zwiebel", true),
        TriggerDef("zwiebeln", true),
        TriggerDef("cebolla", true),
        TriggerDef("cebollas", true),
        TriggerDef("shallot", true),
        TriggerDef("echalote", true),
        TriggerDef("schalotte", true),
        TriggerDef("chalote", true),
        TriggerDef("puerro", true),
        TriggerDef("lauch", true),
        TriggerDef("poireau", true),
        TriggerDef("inulin", true),
        TriggerDef("inuline", true),
        TriggerDef("inulina", true),
        TriggerDef("chicory", true),
        TriggerDef("chicorée", true),
        TriggerDef("chicoree", true),
        TriggerDef("zichorie", true),
        TriggerDef("achicoria", true),
        TriggerDef("sirop de glucose-fructose", true),
        TriggerDef("glucose-fructose", true),
        TriggerDef("high fructose corn syrup", true),
        TriggerDef("hfcs", true),
        TriggerDef("fruktosesirup", true),
        TriggerDef("glukose-fruktose-sirup", true),
        TriggerDef("jarabe de glucosa-fructosa", true),
        TriggerDef("sorbitol", true),
        TriggerDef("sorbit", true),
        TriggerDef("e420", true),
        TriggerDef("mannitol", true),
        TriggerDef("mannit", true),
        TriggerDef("manitol", true),
        TriggerDef("e421", true),
        TriggerDef("xylitol", true),
        TriggerDef("xylit", true),
        TriggerDef("xilitol", true),
        TriggerDef("e967", true),
        TriggerDef("maltitol", true),
        TriggerDef("maltit", true),
        TriggerDef("e965", true),
        TriggerDef("isomalt", true),
        TriggerDef("isomaltosa", true),
        TriggerDef("e953", true),
        TriggerDef("lactose", true),
        TriggerDef("laktose", true),
        TriggerDef("lactosa", true),
        TriggerDef("milchpulver", true),
        TriggerDef("leche en polvo", true),
        TriggerDef("honey", true),
        TriggerDef("miel", true),
        TriggerDef("honig", true),

        // Amber / Caution Triggers (EN, FR, DE, ES)
        TriggerDef("wheat", false),
        TriggerDef("wheat flour", false),
        TriggerDef("ble", false),
        TriggerDef("blé", false),
        TriggerDef("farine de ble", false),
        TriggerDef("weizen", false),
        TriggerDef("weizenmehl", false),
        TriggerDef("trigo", false),
        TriggerDef("harina de trigo", false),
        TriggerDef("rye", false),
        TriggerDef("seigle", false),
        TriggerDef("roggen", false),
        TriggerDef("centeno", false),
        TriggerDef("barley", false),
        TriggerDef("orge", false),
        TriggerDef("gerste", false),
        TriggerDef("cebada", false),
        TriggerDef("chickpea", false),
        TriggerDef("chickpeas", false),
        TriggerDef("pois chiche", false),
        TriggerDef("pois chiches", false),
        TriggerDef("kichererbse", false),
        TriggerDef("kichererbsen", false),
        TriggerDef("garbanzo", false),
        TriggerDef("garbanzos", false),
        TriggerDef("lentil", false),
        TriggerDef("lentils", false),
        TriggerDef("lentille", false),
        TriggerDef("lentilles", false),
        TriggerDef("linse", false),
        TriggerDef("linsen", false),
        TriggerDef("lenteja", false),
        TriggerDef("lentejas", false),
        TriggerDef("almond", false),
        TriggerDef("amande", false),
        TriggerDef("mandel", false),
        TriggerDef("almendra", false)
    )

    private data class TriggerDef(val term: String, val isRed: Boolean)

    override fun analyze(image: ImageProxy) {
        image.close()
    }

    /**
     * Complete offline multi-language (EN, FR, DE, ES) text analysis engine.
     * Normalizes accents, calculates word spans, and detects trigger words to highlight on-screen.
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
            foundAmber -> FodmapRisk.AMBER
            clean.isBlank() -> FodmapRisk.AMBER
            else -> FodmapRisk.GREEN
        }

        val notes = when (risk) {
            FodmapRisk.RED -> "⚠️ Trigger Alert: High FODMAP ingredients detected (EN/FR/DE/ES). Avoid during Phase 1 elimination."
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
}
