package com.fodmapbulk.app.domain.engine

import com.fodmapbulk.app.data.local.FoodEntity
import com.fodmapbulk.app.domain.model.FodmapRisk
import com.fodmapbulk.app.domain.model.FodmapStatusTag
import java.text.Normalizer

data class FodmapClassificationResult(
    val risk: FodmapRisk,
    val category: String,
    val clinicalReason: String
)

object FodmapClassifier {

    fun classify(
        foodName: String,
        knownFoods: List<FoodEntity> = emptyList()
    ): FodmapClassificationResult {
        val clean = foodName.trim()
        if (clean.isBlank()) {
            return FodmapClassificationResult(
                risk = FodmapRisk.GREEN,
                category = "General",
                clinicalReason = "Default green for blank input."
            )
        }

        val norm = normalize(clean)

        // 1. Direct match with Monash whole foods database
        val matchedFood = knownFoods.firstOrNull {
            val en = normalize(it.nameEn)
            val fr = it.nameFr?.let { f -> normalize(f) }.orEmpty()
            norm == en || (en.length > 3 && (norm.contains(en) || en.contains(norm))) ||
                (fr.isNotEmpty() && (norm == fr || (fr.length > 3 && (norm.contains(fr) || fr.contains(norm)))))
        }

        if (matchedFood != null) {
            val risk = when {
                matchedFood.greenMaxGrams == 0 -> FodmapRisk.RED
                matchedFood.greenMaxGrams >= 100 -> FodmapRisk.GREEN
                else -> FodmapRisk.AMBER
            }
            val category = mapCategory(matchedFood.category, clean)
            return FodmapClassificationResult(
                risk = risk,
                category = category,
                clinicalReason = "Matched Monash whole food '${matchedFood.nameEn}': safe limit ${matchedFood.greenMaxGrams}g (${matchedFood.primaryFodmapSubgroup})."
            )
        }

        // 2. Multi-language Trigger analysis (EN, FR, DE, ES)
        val analysis = FodmapRuleEngine.analyzePackaged(clean)
        val category = guessCategory(norm)

        val reason = when (analysis.risk) {
            FodmapRisk.RED -> "Automatically flagged RED: Contains high-FODMAP trigger (${analysis.flaggedTriggers.joinToString(", ")})."
            FodmapRisk.AMBER -> "Automatically flagged AMBER: Contains portion-dependent ingredient (${analysis.flaggedTriggers.joinToString(", ")})."
            FodmapRisk.GREEN -> "Automatically classified GREEN: No high-FODMAP triggers detected in English, French, German, or Spanish."
        }

        return FodmapClassificationResult(
            risk = analysis.risk,
            category = category,
            clinicalReason = reason
        )
    }

    fun classifyStatusTag(foodName: String, ingredientsText: String? = null): FodmapStatusTag {
        val norm = normalize("$foodName ${ingredientsText.orEmpty()}")
        if (containsAny(norm, "perly", "jaouda", "fromage frais", "raibi", "lactose challenge")) {
            return FodmapStatusTag.LACTOSE_CHALLENGE
        }
        if (containsAny(norm, "oats", "avoine", "nutberry", "peanut butter", "beurre de cacahuete", "banana", "banane", "egg", "oeuf", "tuna", "thon", "sardine")) {
            return FodmapStatusTag.CAPPED_GREEN
        }
        val analysis = FodmapRuleEngine.analyzePackaged(ingredientsText ?: foodName, foodName)
        return when (analysis.risk) {
            FodmapRisk.RED -> FodmapStatusTag.HIGH_FODMAP_AVOID
            FodmapRisk.AMBER -> {
                if (containsAny(norm, "wheat", "ble", "garlic", "ail", "onion", "oignon", "gullon", "bimo", "ben laban", "bbq", "cream sauce", "date", "datte")) {
                    FodmapStatusTag.HIGH_FODMAP_AVOID
                } else {
                    FodmapStatusTag.CAPPED_GREEN
                }
            }
            FodmapRisk.GREEN -> FodmapStatusTag.PHASE_1_GREEN
        }
    }

    private fun mapCategory(cat: String, name: String): String {
        return when {
            cat.contains("Protein", ignoreCase = true) || cat.contains("Meat", ignoreCase = true) -> "Butcher / Meat & Protein"
            cat.contains("Fruit", ignoreCase = true) || cat.contains("Vegetable", ignoreCase = true) -> "Produce (Vegetables & Fruits)"
            cat.contains("Grain", ignoreCase = true) -> "Dry Goods & Grains"
            cat.contains("Nut", ignoreCase = true) || cat.contains("Seed", ignoreCase = true) || cat.contains("Fat", ignoreCase = true) -> "Roaster / Nuts, Seeds & Oils"
            cat.contains("Dairy", ignoreCase = true) -> "Dairy & Hard Cheeses"
            else -> guessCategory(normalize(name))
        }
    }

    private fun guessCategory(norm: String): String {
        return when {
            containsAny(norm, "poulet", "chicken", "huhn", "pollo", "dinde", "turkey", "boeuf", "beef", "rind", "carne", "oeuf", "egg", "ei", "huevo", "thon", "tuna", "thunfisch", "atun", "saumon", "salmon", "lachs", "viande", "fleisch", "kefta", "steak") ->
                "Butcher / Meat & Protein"
            containsAny(norm, "pomme", "potato", "kartoffel", "patata", "carotte", "carrot", "karotte", "zanahoria", "courgette", "zucchini", "calabacin", "concombre", "cucumber", "gurke", "pepino", "tomate", "tomato", "banane", "banana", "fraise", "strawberry", "erdbeere", "fresa", "orange", "clementine") ->
                "Produce (Vegetables & Fruits)"
            containsAny(norm, "riz", "rice", "reis", "arroz", "avoine", "oat", "hafer", "avena", "quinoa", "galette", "ebly", "polenta", "flocken", "harina", "farine", "mehl") ->
                "Dry Goods & Grains"
            containsAny(norm, "cacahuete", "peanut", "erdnuss", "cacahuete", "amande", "almond", "mandel", "almendra", "noix", "walnut", "walnuss", "nuez", "graine", "seed", "samen", "semilla", "chia", "huile", "oil", "ol", "aceite", "zit") ->
                "Roaster / Nuts, Seeds & Oils"
            containsAny(norm, "fromage", "cheese", "kase", "queso", "lait", "milk", "milch", "leche", "parmesan", "cheddar", "gouda", "edam", "yaourt", "yogurt", "joghurt") ->
                "Dairy & Hard Cheeses"
            else -> "General"
        }
    }

    private fun containsAny(text: String, vararg keywords: String): Boolean {
        return keywords.any { text.contains(it) }
    }

    private fun normalize(str: String): String {
        return Normalizer.normalize(str, Normalizer.Form.NFD)
            .replace("\\p{InCombiningDiacriticalMarks}+".toRegex(), "")
            .lowercase()
            .trim()
    }
}

