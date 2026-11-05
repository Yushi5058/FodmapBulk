package com.fodmapbulk.app.domain.engine

import com.fodmapbulk.app.domain.model.AnalysisResult
import com.fodmapbulk.app.domain.model.FodmapRisk

object FodmapRuleEngine {

    private data class TriggerRule(
        val display: String,
        val aliases: List<String>,
        val red: Boolean
    )

    private val rules = listOf(
        // Strict red flags
        TriggerRule("Garlic (Ail)", listOf("garlic", "ail"), true),
        TriggerRule("Onion (Oignon)", listOf("onion", "onions", "oignon", "oignons"), true),
        TriggerRule("Shallot (Echalote)", listOf("shallot", "shallots", "echalote", "echalotes", "échalote", "échalotes"), true),
        TriggerRule("Inulin (Inuline)", listOf("inulin", "inuline"), true),
        TriggerRule("Chicory root (Chicoree)", listOf("chicory", "chicory root", "chicoree", "chicorée"), true),
        TriggerRule("FOS / Fructooligosaccharides", listOf("fos", "fructooligosaccharide", "fructooligosaccharides"), true),
        TriggerRule("Oligofructose", listOf("oligofructose"), true),
        TriggerRule("HFCS / Glucose-fructose syrup", listOf("hfcs", "high fructose corn syrup", "glucose fructose syrup", "sirop de glucose fructose", "glucose-fructose"), true),
        TriggerRule("Honey (Miel)", listOf("honey", "miel"), true),
        TriggerRule("Sorbitol (E420)", listOf("sorbitol", "e420", "e 420"), true),
        TriggerRule("Mannitol (E421)", listOf("mannitol", "e421", "e 421"), true),
        TriggerRule("Xylitol (E967)", listOf("xylitol", "e967", "e 967"), true),
        TriggerRule("Maltitol (E965)", listOf("maltitol", "e965", "e 965"), true),
        TriggerRule("Isomalt (E953)", listOf("isomalt", "e953", "e 953"), true),
        TriggerRule("High-lactose milk powder", listOf("milk powder", "powdered milk", "milk solids", "lactose", "whey powder"), true),
        // Caution / portion dependent
        TriggerRule("Wheat flour (Farine de ble)", listOf("wheat flour", "farine de ble", "farine de blé"), false),
        TriggerRule("Rye (Seigle)", listOf("rye", "seigle"), false),
        TriggerRule("Barley (Orge)", listOf("barley", "orge"), false),
        TriggerRule("Almonds (Amandes)", listOf("almond", "almonds", "amande", "amandes"), false),
        TriggerRule("Chickpeas (Pois chiches)", listOf("chickpea", "chickpeas", "pois chiche", "pois chiches"), false),
        TriggerRule("Lentils (Lentilles)", listOf("lentil", "lentils", "lentille", "lentilles"), false)
    )

    fun analyzePackaged(ingredientsText: String?, productName: String? = null): AnalysisResult {
        val raw = ingredientsText?.trim().orEmpty()
        val normalized = normalize(raw)
        val flagged = mutableListOf<String>()
        var red = false
        var caution = false

        for (rule in rules) {
            if (rule.aliases.any { alias -> containsPhrase(normalized, normalize(alias)) }) {
                flagged.add(rule.display)
                if (rule.red) red = true else caution = true
            }
        }

        val risk = when {
            red -> FodmapRisk.RED
            caution -> FodmapRisk.AMBER
            raw.isBlank() -> FodmapRisk.AMBER
            else -> FodmapRisk.GREEN
        }

        val notes = buildNotes(risk, flagged, raw.isBlank())
        return AnalysisResult(
            productName = productName,
            risk = risk,
            flaggedTriggers = flagged.distinct(),
            clinicalNotes = notes,
            rawIngredients = if (raw.isBlank()) null else raw
        )
    }

    private fun buildNotes(risk: FodmapRisk, flagged: List<String>, emptyIngredients: Boolean): String {
        return when {
            emptyIngredients -> "No ingredient list was provided by Open Food Facts. Treat as unknown and verify the label manually."
            risk == FodmapRisk.RED -> "RED: contains high-FODMAP trigger(s): ${flagged.joinToString()}. Avoid or choose a certified low-FODMAP alternative."
            risk == FodmapRisk.AMBER -> "AMBER: contains portion-dependent FODMAP source(s): ${flagged.joinToString()}. Limit portion and avoid stacking with other FODMAP foods."
            else -> "GREEN: no common high-FODMAP triggers matched in the ingredient list. Still check serving size and personal tolerance."
        }
    }

    private fun normalize(input: String): String {
        val decomposed = java.text.Normalizer.normalize(input, java.text.Normalizer.Form.NFD)
        val withoutDiacritics = decomposed.replace("\\p{Mn}+".toRegex(), "")
        return withoutDiacritics
            .lowercase()
            .replace(Regex("[^a-z0-9]+"), " ")
            .replace(Regex("\\s+"), " ")
            .trim()
    }

    private fun containsPhrase(text: String, phrase: String): Boolean {
        if (phrase.isBlank()) return false
        val pattern = Regex("\\b" + Regex.escape(phrase) + "\\b")
        return pattern.containsMatchIn(text)
    }
}
