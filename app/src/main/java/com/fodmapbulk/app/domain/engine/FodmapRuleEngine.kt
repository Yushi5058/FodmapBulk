package com.fodmapbulk.app.domain.engine

import com.fodmapbulk.app.domain.model.AnalysisResult
import com.fodmapbulk.app.domain.model.FodmapRisk

object FodmapRuleEngine {

    data class TriggerRule(
        val display: String,
        val aliases: List<String>,
        val red: Boolean
    )

    val rules = listOf(
        // Strict Red Flags (EN, FR, DE, ES)
        TriggerRule(
            "Garlic (Ail / Knoblauch / Ajo)",
            listOf("garlic", "ail", "knoblauch", "ajo", "knoblauchpulver", "poudre d ail", "garlic powder", "ajo en polvo"),
            true
        ),
        TriggerRule(
            "Onion (Oignon / Zwiebel / Cebolla)",
            listOf("onion", "onions", "oignon", "oignons", "zwiebel", "zwiebeln", "cebolla", "cebollas", "zwiebelpulver", "cebolla en polvo"),
            true
        ),
        TriggerRule(
            "Shallot (Échalote / Schalotte / Chalote)",
            listOf("shallot", "shallots", "echalote", "echalotes", "échalote", "échalotes", "schalotte", "schalotten", "chalote", "chalotes"),
            true
        ),
        TriggerRule(
            "Leek bulb (Poireau blanc / Lauch / Puerro)",
            listOf("leek", "poireau", "lauch", "porree", "puerro"),
            true
        ),
        TriggerRule(
            "Inulin (Inuline / Inulina)",
            listOf("inulin", "inuline", "inulina"),
            true
        ),
        TriggerRule(
            "Chicory root (Chicorée / Zichorie / Achicoria)",
            listOf("chicory", "chicory root", "chicoree", "chicorée", "zichorie", "zichorienwurzel", "achicoria"),
            true
        ),
        TriggerRule(
            "FOS / Fructooligosaccharides",
            listOf("fos", "fructooligosaccharide", "fructooligosaccharides", "fructo-oligosaccharides", "fructooligosacaridos"),
            true
        ),
        TriggerRule(
            "Oligofructose",
            listOf("oligofructose", "oligofructosa"),
            true
        ),
        TriggerRule(
            "HFCS / Glucose-fructose syrup (Sirop glucose-fructose / Fruktosesirup / Jarabe de glucosa-fructosa)",
            listOf(
                "hfcs", "high fructose corn syrup", "glucose fructose syrup", "sirop de glucose fructose",
                "sirop de glucose-fructose", "glucose-fructose", "fruktosesirup", "glukose-fruktose-sirup",
                "fruktose-glukose-sirup", "jarabe de glucosa-fructosa", "jarabe de maiz alto en fructosa"
            ),
            true
        ),
        TriggerRule(
            "Honey (Miel / Honig)",
            listOf("honey", "miel", "honig"),
            true
        ),
        TriggerRule(
            "Sorbitol (E420 / Sorbit)",
            listOf("sorbitol", "sorbit", "e420", "e 420"),
            true
        ),
        TriggerRule(
            "Mannitol (E421 / Mannit / Manitol)",
            listOf("mannitol", "mannit", "manitol", "e421", "e 421"),
            true
        ),
        TriggerRule(
            "Xylitol (E967 / Xylit / Xilitol)",
            listOf("xylitol", "xylit", "xilitol", "e967", "e 967"),
            true
        ),
        TriggerRule(
            "Maltitol (E965 / Maltit)",
            listOf("maltitol", "maltit", "e965", "e 965"),
            true
        ),
        TriggerRule(
            "Isomalt (E953 / Isomaltosa)",
            listOf("isomalt", "isomaltitol", "isomaltosa", "e953", "e 953"),
            true
        ),
        TriggerRule(
            "High-lactose dairy (Lactose / Laktose / Lactosa)",
            listOf(
                "lactose", "laktose", "lactosa", "milk powder", "powdered milk", "lait en poudre",
                "milchpulver", "leche en polvo", "whey powder", "lactoserum en poudre", "suero de leche en polvo"
            ),
            true
        ),

        // Caution / Portion Dependent Amber Flags (EN, FR, DE, ES)
        TriggerRule(
            "Wheat flour (Farine de blé / Weizenmehl / Harina de trigo)",
            listOf(
                "wheat flour", "wheat", "farine de ble", "farine de blé", "ble", "blé",
                "weizen", "weizenmehl", "trigo", "harina de trigo"
            ),
            false
        ),
        TriggerRule(
            "Rye (Seigle / Roggen / Centeno)",
            listOf("rye", "seigle", "roggen", "roggenmehl", "centeno"),
            false
        ),
        TriggerRule(
            "Barley (Orge / Gerste / Cebada)",
            listOf("barley", "orge", "gerste", "cebada"),
            false
        ),
        TriggerRule(
            "Almonds (Amandes / Mandeln / Almendras)",
            listOf("almond", "almonds", "amande", "amandes", "mandel", "mandeln", "almendra", "almendras"),
            false
        ),
        TriggerRule(
            "Chickpeas (Pois chiches / Kichererbsen / Garbanzos)",
            listOf("chickpea", "chickpeas", "pois chiche", "pois chiches", "kichererbse", "kichererbsen", "garbanzo", "garbanzos"),
            false
        ),
        TriggerRule(
            "Lentils (Lentilles / Linsen / Lentejas)",
            listOf("lentil", "lentils", "lentille", "lentilles", "linse", "linsen", "lenteja", "lentejas"),
            false
        ),
        TriggerRule(
            "Dates (Dattes / Tmar)",
            listOf("date", "dates", "datte", "dattes", "tmar"),
            true
        ),
        TriggerRule(
            "Gullon Biscuits (Wheat / Polyols)",
            listOf("gullon", "gullon digestive", "gullon zero"),
            true
        ),
        TriggerRule(
            "Bimo Ben Laban (Wheat / Lactose)",
            listOf("bimo", "ben laban"),
            true
        ),
        TriggerRule(
            "Unverified Cream / BBQ Sauce (Garlic / Onion / Lactose)",
            listOf("bbq sauce", "barbecue sauce", "sauce barbecue", "cream sauce", "sauce creme", "sauce blanche"),
            true
        )
    )

    fun analyzePackaged(ingredientsText: String?, productName: String? = null): AnalysisResult {
        val raw = ingredientsText?.trim().orEmpty()
        val combined = listOfNotNull(productName?.trim(), raw).joinToString(" ").trim()
        val normalized = normalize(raw)
        val normalizedCombined = normalize(combined)
        val flagged = mutableListOf<String>()
        var red = false
        var caution = false

        for (rule in rules) {
            val targetText = if (rule.aliases.any { it.contains("gullon") || it.contains("bimo") || it.contains("bbq") || it.contains("cream") }) {
                normalizedCombined
            } else {
                normalized
            }
            if (rule.aliases.any { alias -> containsPhrase(targetText, normalize(alias)) }) {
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
            emptyIngredients -> "No ingredient list provided. Verify label manually."
            risk == FodmapRisk.RED -> "RED: Contains high-FODMAP trigger(s): ${flagged.joinToString()}. Avoid during Phase 1 Elimination."
            risk == FodmapRisk.AMBER -> "AMBER: Contains portion-dependent trigger(s): ${flagged.joinToString()}. Limit portion and avoid stacking."
            else -> "GREEN: No common high-FODMAP triggers matched (EN/FR/DE/ES). Verify individual portion tolerance."
        }
    }

    fun normalize(input: String): String {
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
