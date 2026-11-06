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

/**
 * Autonomous Agentic Diet Coach modeled after the Qwen 2.5 instruction architecture
 * and deeply grounded in Monash University clinical research and sports bulking protocols.
 */
class AssistantBrain(
    private val toolRegistry: ToolRegistry
) {
    private var customApiKey: String? = null

    fun setApiKey(key: String?) {
        customApiKey = key?.trim()?.ifBlank { null }
    }

    /**
     * Formats prompt following Qwen ChatML standard:
     * <|im_start|>system\n...\n<|im_end|>\n<|im_start|>user\n...\n<|im_end|>\n<|im_start|>assistant\n
     */
    fun buildQwenChatPrompt(userQuery: String, profileInfo: String): String {
        val systemPrompt = """
            You are FodmapBulk AI, an autonomous clinical diet coach and athletic lean bulking agent grounded in Monash University low-FODMAP research.
            Athlete Profile: $profileInfo
            Guiding Principles:
            1. Strict Phase 1 Elimination: Zero tolerance for fructans (garlic, onion, inulin, chicory), excess fructose, polyols, or high lactose.
            2. Garlic/Onion Oil Chemistry: Fructans are water-soluble but fat-insoluble; oil-infusion is safe.
            3. FODMAP Stacking: Stacking factor must not exceed 1.0 per 3-4 hour window.
            4. Lean Bulking: Maintain caloric surplus with safe staples (jasmine/basmati rice, potatoes, oats, chicken, beef, eggs, peanut butter, olive oil).
            5. Agentic execution: You can autonomously add items to the fridge, populate grocery lists, and schedule meals.
        """.trimIndent()

        return "<|im_start|>system\n$systemPrompt\n<|im_end|>\n<|im_start|>user\n$userQuery\n<|im_end|>\n<|im_start|>assistant\n"
    }

    suspend fun processQuery(userInput: String): AssistantMessage {
        val sanitized = sanitize(userInput)
        val normalized = normalize(sanitized)
        val profile = toolRegistry.getUserProfile()
        val targetCalories = profile.getEffectiveTargetCalories()

        // If BYOK Gemini key is configured, query cloud LLM with local tools fallback
        if (!customApiKey.isNullOrBlank()) {
            try {
                val cloudResponse = queryGeminiWithTools(sanitized, customApiKey!!)
                if (cloudResponse != null) {
                    return cloudResponse
                }
            } catch (_: Exception) {
                // Fallback seamlessly to local autonomous engine
            }
        }

        // =========================================================================
        // --- AUTONOMOUS AGENTIC DIRECTIVES & MONASH CLINICAL LOGIC ---
        // =========================================================================

        // Directive 1: Agentic Action - Add to Fridge
        val addToFridgeRegex = Pattern.compile("(?i)(?:add|put|place|mets|ajoute|rajoute)\\s+([0-9]+\\s*(?:g|kg|pcs|cans)?)?\\s*(?:of\\s+)?([a-zA-Z0-9éèêàâùïüöäñç\\s]+?)\\s+(?:to|in|dans)\\s+(?:the\\s+)?(?:fridge|frigo|refrigerator)")
        val fridgeMatch = addToFridgeRegex.matcher(sanitized)
        if (fridgeMatch.find() || (containsAny(normalized, "fridge", "frigo") && containsAny(normalized, "add", "ajoute", "mets", "store"))) {
            val rawName = if (fridgeMatch.find()) fridgeMatch.group(2) ?: "Staple" else extractFoodName(sanitized, listOf("add", "ajoute", "mets", "to", "in", "fridge", "frigo"))
            val grams = extractGrams(sanitized, defaultGrams = 250)
            val added = toolRegistry.addFridgeItem(rawName, grams)

            return AssistantMessage(
                sender = MessageSender.COACH,
                text = "❄️ **Agentic Fridge Update**:\n" +
                        "• **Item Added**: ${added?.name ?: rawName} (${added?.quantityGrams ?: grams}g)\n" +
                        "• **FODMAP Status**: ${added?.risk?.name ?: "GREEN"}\n" +
                        "• **Category**: ${added?.category ?: "Pantry"}\n\n" +
                        "I have safely stored this in your Fridge Inventory. You can now generate meals with it!",
                actionSummary = "✓ Added ${added?.name ?: rawName} to Fridge"
            )
        }

        // Directive 2: Agentic Action - Query Fridge Inventory
        if (containsAny(normalized, "what is in my fridge", "what's in my fridge", "check fridge", "fridge inventory", "qu'est-ce qu'il y a dans mon frigo", "dans mon frigo", "voir le frigo")) {
            val items = toolRegistry.queryFridge()
            if (items.isEmpty()) {
                return AssistantMessage(
                    sender = MessageSender.COACH,
                    text = "❄️ Your **Fridge Inventory** is currently empty.\n\n" +
                            "Tell me what you bought (e.g. *\"Add 500g chicken and 1kg potatoes to fridge\"*) or check off items in your **Grocery List** to automatically transfer them here!"
                )
            }
            val listText = items.joinToString("\n") { "• **${it.name}** (${it.quantityGrams}g) — [${it.risk.name}]" }
            return AssistantMessage(
                sender = MessageSender.COACH,
                text = "❄️ **Current Fridge Inventory (${items.size} items)**:\n\n$listText\n\n" +
                        "Say *\"Plan my meals from fridge\"* and I will construct today's lean bulking meal plan!"
            )
        }

        // Directive 3: Agentic Action - Plan Daily Meals from Fridge
        if (containsAny(normalized, "plan my meal", "plan daily meal", "planifie mes repas", "programme ma journee", "meal plan from fridge", "fais mon plan", "build meal plan", "generate plan")) {
            val planned = toolRegistry.buildPlanFromFridge()
            if (planned.isEmpty()) {
                return AssistantMessage(
                    sender = MessageSender.COACH,
                    text = "⚠️ Your fridge is empty! Add ingredients to your Fridge first (e.g. *\"Add chicken, oats, and potatoes to fridge\"*), and I will build your plan."
                )
            }
            val mealDetails = planned.joinToString("\n") {
                "• **${it.mealType}**: ${it.foodName} (~${it.calories.toInt()} kcal, ${it.protein.toInt()}g P)"
            }
            return AssistantMessage(
                sender = MessageSender.COACH,
                text = "📋 **Autonomous Meal Plan Generated (Target $targetCalories kcal)**:\n\n" +
                        "$mealDetails\n\n" +
                        "✅ All meals are strictly low-FODMAP and built exclusively from your Fridge items. Check the **Meal Plan** tab to review or adjust!",
                actionSummary = "✓ Built ${planned.size} meals in Daily Plan"
            )
        }

        // Directive 4: Agentic Action - Add to Grocery List
        if (containsAny(normalized, "add to grocery", "ajoute aux courses", "add to shopping", "buy", "acheter", "liste de courses") && containsAny(normalized, "add", "ajoute", "mets", "buy", "need")) {
            val foodName = extractFoodName(sanitized, listOf("add", "ajoute", "to", "grocery", "shopping", "list", "courses", "buy", "need", "pour"))
            val grams = extractGrams(sanitized, defaultGrams = 200)
            val added = toolRegistry.addGroceryItem(foodName, "${grams}g")

            return AssistantMessage(
                sender = MessageSender.COACH,
                text = "🛒 **Grocery List Updated**:\n" +
                        "• **Item**: ${added.name} (${added.quantity})\n" +
                        "• **FODMAP Status**: ${added.risk.name} (automatically determined)\n" +
                        "• **Category**: ${added.category}\n\n" +
                        "Tip: When you check this item off in the Grocery tab, it will automatically transfer to your Fridge!",
                actionSummary = "✓ Added ${added.name} to Grocery List"
            )
        }

        // Directive 5: Agentic Action - Log Meal Directly
        val logMealRegex = Pattern.compile("(?i)(?:log|record|enregistre|ajoute au repas)\\s+([0-9]+[gG]?)\\s*(?:of\\s+)?([a-zA-Z0-9éèêàâùïüöäñç\\s]+?)\\s+(?:for|to|in|dans|au)\\s+(?:meal|repas)?\\s*([1-4]|breakfast|lunch|dinner|dejeuner|diner)")
        val logMatch = logMealRegex.matcher(sanitized)
        if (logMatch.find()) {
            val grams = extractGrams(sanitized, defaultGrams = 150)
            val foodName = logMatch.group(2)?.trim() ?: "Whole Food"
            val rawMeal = logMatch.group(3)?.lowercase() ?: "1"
            val mealNum = when {
                rawMeal.contains("1") || rawMeal.contains("breakfast") || rawMeal.contains("dejeuner") -> 1
                rawMeal.contains("2") || rawMeal.contains("lunch") -> 2
                rawMeal.contains("3") || rawMeal.contains("snack") || rawMeal.contains("gouter") -> 3
                rawMeal.contains("4") || rawMeal.contains("dinner") || rawMeal.contains("diner") -> 4
                else -> 1
            }
            val mealTitle = "Meal $mealNum"
            val classification = FodmapRuleEngine.analyzePackaged(foodName)
            val cals = (grams * 1.5f)
            val prot = (grams * 0.15f)
            val carbs = (grams * 0.20f)
            val fat = (grams * 0.02f)

            toolRegistry.logMealDirectly(
                mealNumber = mealNum,
                mealName = mealTitle,
                foodName = "$foodName (${grams}g)",
                grams = grams,
                calories = cals,
                protein = prot,
                carbs = carbs,
                fat = fat,
                risk = classification.risk
            )

            return AssistantMessage(
                sender = MessageSender.COACH,
                text = "📝 **Meal Logged Successfully**:\n" +
                        "• **Meal Slot**: $mealTitle\n" +
                        "• **Food**: $foodName (${grams}g)\n" +
                        "• **Est. Macros**: ~${cals.toInt()} kcal | ${prot.toInt()}g P | ${carbs.toInt()}g C | ${fat.toInt()}g F\n" +
                        "• **FODMAP Status**: ${classification.risk.name}",
                actionSummary = "✓ Logged $foodName to $mealTitle"
            )
        }

        // Directive 6: Check Daily Macros & Bulking Progress
        if (containsAny(normalized, "macro", "progress", "how many calories", "calorie left", "today progress", "combien de calories", "mes macros", "mon bilan")) {
            val progress = toolRegistry.queryDailyProgress()
            val remaining = (targetCalories - progress.caloriesConsumed.toInt()).coerceAtLeast(0)
            val trackingPayload = MacroTrackingPayload(
                targetCalories = targetCalories,
                consumedCalories = progress.caloriesConsumed,
                consumedProtein = progress.proteinConsumed,
                targetProtein = profile.getEffectiveTargetProtein(),
                consumedCarbs = progress.carbsConsumed,
                targetCarbs = profile.getEffectiveTargetCarbs(),
                consumedFat = progress.fatConsumed,
                targetFat = profile.getEffectiveTargetFat(),
                stackingScore = progress.stackingScore
            )

            return AssistantMessage(
                sender = MessageSender.COACH,
                text = "📊 **Daily Lean Bulk Progress (Target $targetCalories kcal)**:\n" +
                        "• **Calories Consumed**: ${progress.caloriesConsumed.toInt()} kcal (${remaining} kcal remaining)\n" +
                        "• **Protein**: ${progress.proteinConsumed.toInt()}g / ${profile.getEffectiveTargetProtein()}g\n" +
                        "• **Carbs**: ${progress.carbsConsumed.toInt()}g / ${profile.getEffectiveTargetCarbs()}g\n" +
                        "• **Fat**: ${progress.fatConsumed.toInt()}g / ${profile.getEffectiveTargetFat()}g\n" +
                        "• **Cumulative Stacking Load**: ${"%.2f".format(progress.stackingScore)}x\n\n" +
                        if (progress.stackingScore <= 2.0f) "✅ Gut environment calm; safe to eat your next scheduled meal." else "⚠️ High stacking factor: wait 3.5 to 4 hours before the next carbohydrate meal.",
                macroTrackingCard = trackingPayload
            )
        }

        // Directive 7: Day-Ahead Grocery Generation
        if (containsAny(normalized, "grocery", "courses", "shopping list", "generate grocery", "liste de courses", "tomorrow plan", "plan de demain")) {
            val genResult = toolRegistry.generateDayAheadGrocery()
            return AssistantMessage(
                sender = MessageSender.COACH,
                text = "🛒 **Day-Ahead Grocery Generation Complete**:\n" +
                        "• **Target Plan Date**: Tomorrow (${genResult.targetDate})\n" +
                        "• **Analyzed**: ${genResult.mealsAnalyzed} planned meals\n" +
                        "• **Generated**: ${genResult.itemsAdded} raw ingredient items categorized into Butcher, Produce, Dry Goods, and Nuts.\n\n" +
                        "Head to the **Grocery & Fridge** section to view your checklist!",
                actionSummary = "✓ Generated ${genResult.itemsAdded} items in Grocery List"
            )
        }

        // Directive 8: Barcode Lookup via Open Food Facts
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
                        primaryFodmapSubgroup = if (p.flaggedTriggers.isNotEmpty()) p.flaggedTriggers.first() else "None",
                        safePortionGrams = if (p.risk == FodmapRisk.GREEN) 150 else 50,
                        amberCutoffGrams = if (p.risk == FodmapRisk.GREEN) 200 else 80,
                        rationale = p.notes
                    )
                )
            } else {
                AssistantMessage(
                    sender = MessageSender.COACH,
                    text = "⚠️ Barcode **$code** was not found in Open Food Facts. Use the **Camera OCR Scanner** to scan the ingredients label directly!"
                )
            }
        }

        // Directive 9: Sourdough / Fermentation Science
        if (containsAny(normalized, "sourdough", "levain", "spelt", "ferment")) {
            return AssistantMessage(
                sender = MessageSender.COACH,
                text = "🍞 **Monash Science: Why Traditional Sourdough is Low-FODMAP**:\n" +
                        "• **Wild Lactobacillus Action**: In traditional 24-hour slow sourdough fermentation, lactic acid bacteria digest the fructan oligosaccharides in wheat or spelt flour.\n" +
                        "• **Safe Portion**: 2 slices (approx 52g) of authentic spelt sourdough or white wheat sourdough are certified **GREEN**.\n" +
                        "• **Caution**: Supermarket 'sourdough' made with rapid baker's yeast and added vinegar still contains high fructans. Ensure true long fermentation."
            )
        }

        // Directive 10: Moroccan Culinary & Garlic-in-Oil Chemistry
        if (containsAny(normalized, "morocco", "moroccan", "maroc", "tagine", "chermoula", "croquant", "anise", "ebly", "feqas", "fekkas")) {
            return AssistantMessage(
                sender = MessageSender.COACH,
                text = "🇲🇦 **Monash Low-FODMAP Moroccan Culinary Strategy**:\n" +
                        "• **Garlic-in-Oil Chemistry**: Fructans in garlic and onions are **water-soluble** but completely **insoluble in lipids (oil)**. Simmering crushed garlic cloves in olive oil and discarding the cloves infuses authentic aroma with **zero fructans**!\n" +
                        "• **Onion Flavor**: Use the hollow green tops of scallions/spring onions (0 fructans).\n" +
                        "• **Croquants Anis**: Contain wheat flour; safe limit is 25g (1-2 biscuits).\n" +
                        "• **Ebly**: Parboiled durum wheat; limit portion to 85g cooked (Amber).\n" +
                        "• **Spices**: Cumin, paprika, turmeric, ginger, and saffron are all low-FODMAP free foods!"
            )
        }

        // Directive 11: Specific Food Lookup & Portion Calculator
        val grams = extractGrams(sanitized, defaultGrams = 150)
        val candidateFoods = toolRegistry.queryFoodDatabase(sanitized)

        if (candidateFoods.isNotEmpty()) {
            val bestFood = candidateFoods.first()
            val portion = PortionCalculator.analyze(bestFood, grams)

            val explanation = when (portion.risk) {
                FodmapRisk.GREEN -> "🟢 **Safe Low-FODMAP Choice**: ${bestFood.nameEn} (${grams}g) is well within the Monash green boundary (${bestFood.greenMaxGrams}g). Stacking load is low (${"%.2f".format(portion.stackingLoad)}x)."
                FodmapRisk.AMBER -> "🟡 **Portion Caution**: ${bestFood.nameEn} (${grams}g) exceeds the strict green cutoff (${bestFood.greenMaxGrams}g). Stacking load is elevated (${"%.2f".format(portion.stackingLoad)}x). Do not combine with other moderate FODMAPs in this meal."
                FodmapRisk.RED -> "🔴 **High FODMAP Alert**: ${bestFood.nameEn} contains high levels of ${bestFood.primaryFodmapSubgroup}. At ${grams}g it triggers symptoms during Phase 1 Elimination. Avoid or swap for a green alternative."
                else -> "FODMAP analysis complete."
            }

            return AssistantMessage(
                sender = MessageSender.COACH,
                text = "$explanation\n\n${bestFood.notes}",
                verdictCard = FoodSafetyVerdict(
                    foodName = bestFood.nameEn,
                    risk = portion.risk,
                    primaryFodmapSubgroup = bestFood.primaryFodmapSubgroup,
                    safePortionGrams = bestFood.greenMaxGrams,
                    amberCutoffGrams = bestFood.amberMaxGrams,
                    rationale = bestFood.notes ?: "Monash verified whole food."
                ),
                mealLoggingCard = MealLoggingPayload(
                    foodName = bestFood.nameEn,
                    grams = grams,
                    calories = portion.calories,
                    protein = portion.protein,
                    carbs = portion.carbs,
                    fat = portion.fat,
                    risk = portion.risk
                )
            )
        }

        // Fallback: General Guidance
        return AssistantMessage(
            sender = MessageSender.COACH,
            text = "Salam! I am your **FodmapBulk AI Agent** for an athletic lean bulk ($targetCalories kcal) in Phase 1 Elimination.\n\n" +
                    "Try these agentic directives:\n" +
                    "• *\"Add 500g chicken breast and 1kg rice to grocery list\"*\n" +
                    "• *\"Put 6 eggs and 200g oats in the fridge\"*\n" +
                    "• *\"Plan my meals for today from my fridge\"*\n" +
                    "• *\"Log 200g boiled potatoes for Meal 2\"*\n" +
                    "• *\"How many calories do I have left today?\"*\n" +
                    "• *\"Why is garlic oil safe but garlic powder high-FODMAP?\"*"
        )
    }

    private fun extractGrams(input: String, defaultGrams: Int): Int {
        val pattern = Pattern.compile("([0-9]{1,4})\\s*(?:g|grams?|grammes?)", Pattern.CASE_INSENSITIVE)
        val matcher = pattern.matcher(input)
        if (matcher.find()) {
            return matcher.group(1)?.toIntOrNull() ?: defaultGrams
        }
        val kgPattern = Pattern.compile("([0-9]+(?:\\.[0-9]+)?)\\s*(?:kg|kilos?)", Pattern.CASE_INSENSITIVE)
        val kgMatcher = kgPattern.matcher(input)
        if (kgMatcher.find()) {
            val kg = kgMatcher.group(1)?.toFloatOrNull() ?: 1f
            return (kg * 1000).toInt()
        }
        return defaultGrams
    }

    private fun extractFoodName(input: String, stopWords: List<String>): String {
        var clean = input
        for (w in stopWords) {
            clean = clean.replace(Regex("(?i)\\b$w\\b"), " ")
        }
        clean = clean.replace(Regex("[0-9]+\\s*(?:g|kg|pcs|cans|boites)?"), " ")
            .replace(Regex("[^a-zA-Z0-9éèêàâùïüöäñç\\s]"), " ")
            .replace(Regex("\\s+"), " ")
            .trim()
        return clean.ifBlank { "Staple Food" }
    }

    private fun sanitize(input: String): String {
        return input.replace("<", "").replace(">", "").trim().take(400)
    }

    private fun normalize(str: String): String {
        return Normalizer.normalize(str, Normalizer.Form.NFD)
            .replace("\\p{InCombiningDiacriticalMarks}+".toRegex(), "")
            .lowercase()
            .trim()
    }

    private fun containsAny(text: String, vararg keywords: String): Boolean {
        return keywords.any { text.contains(it) }
    }

    private suspend fun queryGeminiWithTools(prompt: String, apiKey: String): AssistantMessage? = withContext(Dispatchers.IO) {
        val endpoint = "https://generativelanguage.googleapis.com/v1beta/models/gemini-1.5-flash:generateContent?key=$apiKey"
        val url = URL(endpoint)
        val conn = url.openConnection() as HttpURLConnection
        conn.requestMethod = "POST"
        conn.setRequestProperty("Content-Type", "application/json")
        conn.doOutput = true

        val systemPrompt = "You are FodmapBulk AI, an elite clinical diet coach and athletic sports nutritionist specializing in lean bulking (~2,900 kcal) during strict Low-FODMAP Phase 1 Elimination. Ground all replies in Monash University research. Explain fructans, GOS, polyols, and stacking limits concisely."
        val jsonBody = JSONObject().apply {
            put("contents", org.json.JSONArray().put(
                JSONObject().put("parts", org.json.JSONArray().put(
                    JSONObject().put("text", "$systemPrompt\n\nUser Question: $prompt")
                ))
            ))
        }

        conn.outputStream.use { os ->
            os.write(jsonBody.toString().toByteArray())
        }

        if (conn.responseCode == 200) {
            val responseStr = conn.inputStream.bufferedReader().use { it.readText() }
            val root = JSONObject(responseStr)
            val candidates = root.optJSONArray("candidates")
            val firstCandidate = candidates?.optJSONObject(0)
            val content = firstCandidate?.optJSONObject("content")
            val parts = content?.optJSONArray("parts")
            val text = parts?.optJSONObject(0)?.optString("text")

            if (!text.isNullOrBlank()) {
                return@withContext AssistantMessage(
                    sender = MessageSender.COACH,
                    text = text.trim()
                )
            }
        }
        return@withContext null
    }
}
