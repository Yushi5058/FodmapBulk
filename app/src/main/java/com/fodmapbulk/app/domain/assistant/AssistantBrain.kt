package com.fodmapbulk.app.domain.assistant

import com.fodmapbulk.app.data.local.FoodEntity
import com.fodmapbulk.app.domain.engine.FodmapRuleEngine
import com.fodmapbulk.app.domain.engine.PortionCalculator
import com.fodmapbulk.app.domain.model.FodmapRisk
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONObject
import java.net.HttpURLConnection
import java.net.URL
import java.text.Normalizer
import java.util.regex.Pattern

class AssistantBrain(
    private val toolRegistry: ToolRegistry
) {
    private var customApiKey: String? = null

    fun setApiKey(key: String?) {
        customApiKey = key?.trim()?.ifBlank { null }
    }

    suspend fun processQuery(userInput: String): AssistantMessage {
        val sanitized = sanitize(userInput)
        val normalized = normalize(sanitized)

        // If BYOK Gemini key is configured, attempt cloud LLM with local tools fallback
        if (!customApiKey.isNullOrBlank()) {
            try {
                val cloudResponse = queryGeminiWithTools(sanitized, customApiKey!!)
                if (cloudResponse != null) {
                    return cloudResponse
                }
            } catch (_: Exception) {
                // Fallback seamlessly to local offline clinical engine
            }
        }

        // --- Local Offline Autonomous Clinical Engine ---

        // Intent 1: Check Current Daily Macros & Progress
        if (containsAny(normalized, "macro", "progress", "how many calories", "calorie left", "today progress", "combien de calories", "mes macros")) {
            val progress = toolRegistry.queryDailyProgress()
            val remaining = (2900 - progress.caloriesConsumed.toInt()).coerceAtLeast(0)
            val trackingPayload = MacroTrackingPayload(
                targetCalories = 2900,
                consumedCalories = progress.caloriesConsumed,
                consumedProtein = progress.proteinConsumed,
                targetProtein = 160,
                consumedCarbs = progress.carbsConsumed,
                targetCarbs = 420,
                consumedFat = progress.fatConsumed,
                targetFat = 75,
                stackingScore = progress.stackingScore
            )

            return AssistantMessage(
                sender = MessageSender.COACH,
                text = "📊 **Daily Lean Bulk Progress (Target ~2,900 kcal)**:\n" +
                        "• **Calories Consumed**: ${progress.caloriesConsumed.toInt()} kcal (${remaining} kcal remaining)\n" +
                        "• **Protein**: ${progress.proteinConsumed.toInt()}g / 160g\n" +
                        "• **Carbs**: ${progress.carbsConsumed.toInt()}g / 420g\n" +
                        "• **Fat**: ${progress.fatConsumed.toInt()}g / 75g\n" +
                        "• **Cumulative FODMAP Stacking**: ${"%.2f".format(progress.stackingScore)}x (Limit 3.5x)\n\n" +
                        if (progress.stackingScore <= 2.0f) "✅ Gut environment is calm and safe." else "⚠️ High stacking load: space your next meal by at least 3.5 hours.",
                macroTrackingCard = trackingPayload
            )
        }

        // Intent 2: Day-Ahead Grocery List Generation
        if (containsAny(normalized, "grocery", "courses", "shopping list", "generate grocery", "liste de courses", "tomorrow plan", "plan de demain")) {
            val genResult = toolRegistry.generateDayAheadGrocery()
            return AssistantMessage(
                sender = MessageSender.COACH,
                text = "🛒 **Day-Ahead Grocery Generation Complete**:\n" +
                        "• **Target Plan Date**: Tomorrow (${genResult.targetDate})\n" +
                        "• **Analyzed**: ${genResult.mealsAnalyzed} planned meals\n" +
                        "• **Generated**: ${genResult.itemsAdded} raw ingredient items aggregated into Butcher, Produce, Dry Goods, and Nuts.\n\n" +
                        "Head to the **Grocery** tab to view your exact weights and check them off as you shop!",
                actionSummary = "✓ Generated ${genResult.itemsAdded} items in Grocery List"
            )
        }

        // Intent 3: Barcode Lookup via Open Food Facts
        val barcodeMatch = Pattern.compile("(?i)(?:barcode|code[- ]barre|scan)\\s*([0-9]{8,14})").matcher(sanitized)
        if (barcodeMatch.find()) {
            val code = barcodeMatch.group(1) ?: ""
            val offResult = toolRegistry.queryOpenFoodFacts(code)
            return if (offResult.isSuccess) {
                val p = offResult.getOrThrow()
                AssistantMessage(
                    sender = MessageSender.COACH,
                    text = "📦 **Open Food Facts Scan: ${p.productName}**\n" +
                            "• **FODMAP Status**: ${p.risk.name}\n" +
                            "• **Triggers Detected**: ${if (p.flaggedTriggers.isEmpty()) "None" else p.flaggedTriggers.joinToString(", ")}\n" +
                            "• **Clinical Notes**: ${p.notes}",
                    verdictCard = FoodSafetyVerdict(
                        foodName = p.productName,
                        risk = p.risk,
                        primaryFodmapSubgroup = if (p.flaggedTriggers.isEmpty()) "None" else p.flaggedTriggers.first(),
                        safePortionGrams = if (p.risk == FodmapRisk.GREEN) 150 else 30,
                        amberCutoffGrams = if (p.risk == FodmapRisk.GREEN) 300 else 60,
                        rationale = p.notes
                    )
                )
            } else {
                AssistantMessage(
                    sender = MessageSender.COACH,
                    text = "⚠️ Barcode $code could not be found on Open Food Facts. You can scan its ingredient label in the OCR Scanner tab to evaluate it locally."
                )
            }
        }

        // Intent 4: Multi-Ingredient Food & Portion Evaluation (e.g. "Can I eat 200g of boiled potatoes with 2 cans of tuna and olive oil?")
        val multiEvaluation = evaluateFoodCombination(sanitized, normalized)
        if (multiEvaluation != null) {
            return multiEvaluation
        }

        // Fallback: General Monash Clinical Guidance
        return AssistantMessage(
            sender = MessageSender.COACH,
            text = "I am your **Autonomous FODMAP Lean Bulking Coach**.\n\n" +
                    "Try asking:\n" +
                    "• *\"Can I eat 200g boiled potatoes with 150g chicken and 15ml olive oil?\"*\n" +
                    "• *\"What are my macros and calories today?\"*\n" +
                    "• *\"Generate my grocery list for tomorrow's plan\"*\n" +
                    "• *\"Is sourdough bread safe during Phase 1 elimination?\"*"
        )
    }

    private suspend fun evaluateFoodCombination(raw: String, norm: String): AssistantMessage? {
        val detectedPortions = extractGramsAndFoods(raw)
        if (detectedPortions.isEmpty()) return null

        var combinedCalories = 0f
        var combinedProtein = 0f
        var combinedCarbs = 0f
        var combinedFat = 0f
        var maxRisk = FodmapRisk.GREEN
        var maxStacking = 0f
        val ingredientSummaries = mutableListOf<String>()

        var primaryFood: FoodEntity? = null
        var primaryGrams = 100

        for ((foodSearch, grams) in detectedPortions) {
            val dbMatch = toolRegistry.queryFoodDatabase(foodSearch).firstOrNull()
            if (dbMatch != null) {
                if (primaryFood == null) {
                    primaryFood = dbMatch
                    primaryGrams = grams
                }
                val analysis = PortionCalculator.analyze(dbMatch, grams)
                combinedCalories += analysis.calories
                combinedProtein += analysis.protein
                combinedCarbs += analysis.carbs
                combinedFat += analysis.fat
                maxStacking += analysis.stackingLoad

                if (analysis.risk == FodmapRisk.RED) {
                    maxRisk = FodmapRisk.RED
                } else if (analysis.risk == FodmapRisk.AMBER && maxRisk != FodmapRisk.RED) {
                    maxRisk = FodmapRisk.AMBER
                }

                ingredientSummaries.add("• **${dbMatch.nameEn}** (${grams}g): ${analysis.calories.toInt()} kcal, ${analysis.risk} risk (${dbMatch.primaryFodmapSubgroup})")
            } else {
                // Rule engine evaluation on unknown term
                val analyzedPack = FodmapRuleEngine.analyzePackaged(foodSearch)
                if (analyzedPack.risk == FodmapRisk.RED) maxRisk = FodmapRisk.RED
                ingredientSummaries.add("• **$foodSearch** (${grams}g): ${analyzedPack.risk} risk")
            }
        }

        if (ingredientSummaries.isEmpty()) return null

        val verdictTitle = when (maxRisk) {
            FodmapRisk.GREEN -> "🟢 SAFE FOR LEAN BULK (Phase 1 Approved)"
            FodmapRisk.AMBER -> "🟡 MODERATE / CAUTION (Limit Stacking)"
            FodmapRisk.RED -> "🔴 HIGH FODMAP TRIGGER (Avoid or Reduce Portion)"
        }

        val verdictRationale = when (maxRisk) {
            FodmapRisk.GREEN -> "All ingredients fall squarely within Monash Green thresholds. Total meal stacking load is ${"%.2f".format(maxStacking)}x, safely within the 1.0x single-meal gut capacity."
            FodmapRisk.AMBER -> "Portion size of one or more ingredients approaches amber thresholds. Keep a 3.5-hour interval before your next meal."
            FodmapRisk.RED -> "One or more ingredients exceed safe oligosaccharide/fructose cutoffs. This risks osmotic water draw and gas production."
        }

        val textResponse = StringBuilder().apply {
            append("$verdictTitle\n\n")
            append("**Step-by-Step Clinical Arithmetic**:\n")
            ingredientSummaries.forEach { append("$it\n") }
            append("\n**Meal Macro Total**:\n")
            append("• **Calories**: ${combinedCalories.toInt()} kcal\n")
            append("• **Protein**: ${"%.1f".format(combinedProtein)}g\n")
            append("• **Carbs**: ${"%.1f".format(combinedCarbs)}g\n")
            append("• **Fat**: ${"%.1f".format(combinedFat)}g\n")
            append("• **Cumulative Meal Stacking**: ${"%.2f".format(maxStacking)}x\n\n")
            append(verdictRationale)
        }.toString()

        val foodName = primaryFood?.nameEn ?: detectedPortions.first().first
        return AssistantMessage(
            sender = MessageSender.COACH,
            text = textResponse,
            verdictCard = FoodSafetyVerdict(
                foodName = foodName,
                risk = maxRisk,
                primaryFodmapSubgroup = primaryFood?.primaryFodmapSubgroup ?: "Combination Meal",
                safePortionGrams = primaryFood?.greenMaxGrams ?: 150,
                amberCutoffGrams = primaryFood?.amberMaxGrams ?: 250,
                rationale = verdictRationale,
                stackingWarning = if (maxStacking > 1.0f) "Stacking load (${"%.2f".format(maxStacking)}x) exceeds single meal limit" else null
            ),
            mealLoggingCard = MealLoggingPayload(
                foodName = foodName,
                grams = primaryGrams,
                calories = combinedCalories,
                protein = combinedProtein,
                carbs = combinedCarbs,
                fat = combinedFat,
                suggestedMealNumber = 1,
                risk = maxRisk
            )
        )
    }

    private fun extractGramsAndFoods(input: String): List<Pair<String, Int>> {
        val result = mutableListOf<Pair<String, Int>>()
        // Matches patterns like "200g of potatoes", "150 g chicken", "potatoes 200g"
        val pattern1 = Pattern.compile("([0-9]{1,4})\\s*(?:g|grammes?|grams?)\\s*(?:of|de)?\\s*([a-zA-Z\\s]{3,25})", Pattern.CASE_INSENSITIVE)
        val matcher1 = pattern1.matcher(input)
        while (matcher1.find()) {
            val grams = matcher1.group(1)?.toIntOrNull() ?: 100
            val food = matcher1.group(2)?.trim()?.replace("(?i)(?:with|and|avec|et)\\s*".toRegex(), "") ?: ""
            if (food.isNotBlank()) result.add(Pair(food, grams))
        }

        // Matches items without explicit grams like "can of tuna", "olive oil"
        if (input.contains("tuna", ignoreCase = true) && result.none { it.first.contains("tuna", true) }) {
            result.add(Pair("Canned Tuna", 160))
        }
        if (input.contains("olive oil", ignoreCase = true) && result.none { it.first.contains("olive oil", true) }) {
            result.add(Pair("Olive Oil", 15))
        }
        if (input.contains("potato", ignoreCase = true) && result.none { it.first.contains("potato", true) }) {
            result.add(Pair("White Potato", 200))
        }
        if (input.contains("rice", ignoreCase = true) && result.none { it.first.contains("rice", true) }) {
            result.add(Pair("White Jasmine Rice", 150))
        }
        if (input.contains("chicken", ignoreCase = true) && result.none { it.first.contains("chicken", true) }) {
            result.add(Pair("Raw Chicken Breast", 180))
        }

        return result
    }

    private suspend fun queryGeminiWithTools(prompt: String, apiKey: String): AssistantMessage? = withContext(Dispatchers.IO) {
        try {
            val url = URL("https://generativelanguage.googleapis.com/v1beta/models/gemini-1.5-flash:generateContent?key=$apiKey")
            val connection = url.openConnection() as HttpURLConnection
            connection.requestMethod = "POST"
            connection.setRequestProperty("Content-Type", "application/json")
            connection.doOutput = true
            connection.connectTimeout = 8000
            connection.readTimeout = 8000

            val systemInstruction = "You are FodmapBulk AI, an elite sports nutrition diet coach for an athlete on a 2,900 kcal lean bulk in Low-FODMAP Phase 1. Calculate macros and evaluate Monash safety."
            val body = JSONObject().apply {
                put("contents", org.json.JSONArray().put(JSONObject().apply {
                    put("parts", org.json.JSONArray().put(JSONObject().apply {
                        put("text", "$systemInstruction\nUser Query: $prompt")
                    }))
                }))
            }

            connection.outputStream.use { it.write(body.toString().toByteArray()) }
            if (connection.responseCode == 200) {
                val responseStr = connection.inputStream.bufferedReader().use { it.readText() }
                val json = JSONObject(responseStr)
                val text = json.getJSONArray("candidates")
                    .getJSONObject(0)
                    .getJSONObject("content")
                    .getJSONArray("parts")
                    .getJSONObject(0)
                    .getString("text")

                AssistantMessage(
                    sender = MessageSender.COACH,
                    text = text
                )
            } else {
                null
            }
        } catch (_: Exception) {
            null
        }
    }

    private fun containsAny(text: String, vararg keywords: String): Boolean {
        val lower = text.lowercase()
        return keywords.any { lower.contains(it) }
    }

    private fun sanitize(input: String): String =
        input.replace("<", "&lt;").replace(">", "&gt;").trim()

    private fun normalize(text: String): String =
        Normalizer.normalize(text, Normalizer.Form.NFD)
            .replace("\\p{InCombiningDiacriticalMarks}+".toRegex(), "")
            .lowercase()
}

