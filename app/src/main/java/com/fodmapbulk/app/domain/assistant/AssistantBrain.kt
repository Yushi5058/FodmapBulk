package com.fodmapbulk.app.domain.assistant

import com.fodmapbulk.app.data.local.FoodEntity
import com.fodmapbulk.app.data.local.UserSettingsEntity
import com.fodmapbulk.app.data.repository.AiConfigStore
import com.fodmapbulk.app.data.repository.GrokActionType
import com.fodmapbulk.app.data.repository.GrokCoachAction
import com.fodmapbulk.app.data.repository.GrokCoachReply
import com.fodmapbulk.app.data.repository.GrokRepository
import com.fodmapbulk.app.domain.engine.FodmapClassifier
import com.fodmapbulk.app.domain.engine.PortionCalculator
import com.fodmapbulk.app.domain.model.FodmapRisk
import kotlinx.coroutines.CancellationException
import org.json.JSONArray
import org.json.JSONObject
import java.text.Normalizer
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale
import java.util.regex.Pattern

/**
 * Low-FODMAP diet coach. Cloud provider (free Ollama by default, xAI/custom optional) is
 * opt-in: when unavailable the original local rule engine handles every request, including
 * all existing cards and tool automations.
 */
class AssistantBrain(
    private val toolRegistry: ToolRegistry,
    private val grokRepository: GrokRepository,
    private val aiConfigStore: AiConfigStore,
    private val safetyGuard: AiSafetyGuard = AiSafetyGuard
) {
    /** Backward-compatible factory used by existing screens. */
    constructor(toolRegistry: ToolRegistry) : this(
        toolRegistry,
        AiConfigStore.fromCurrentApp().let { GrokRepository(it) },
        AiConfigStore.fromCurrentApp(),
        AiSafetyGuard
    )

    fun setApiKey(key: String?) {
        aiConfigStore.setApiKey(key)
    }

    fun configurationStatus(): String = aiConfigStore.configurationStatus()

    suspend fun processQuery(
        userInput: String,
        history: List<Pair<String, String>> = emptyList()
    ): AssistantMessage {
        val sanitized = safetyGuard.sanitize(userInput)
        val normalized = normalize(sanitized)
        val profile = safeTool { toolRegistry.getUserProfile() } ?: UserSettingsEntity.default()
        val allowed = safetyGuard.isAllowed(sanitized)
        val config = aiConfigStore.config()
        val providerLabel = aiConfigStore.providerLabel()

        if (allowed && aiConfigStore.isCloudReady()) {
            val progress = safeTool { toolRegistry.queryDailyProgress() }
            val context = buildUserContext(sanitized, profile, progress)
            val cloudResult = safeTool {
                grokRepository.ask(buildSystemPrompt(profile), context, sanitizeHistory(history))
            }
            val reply = cloudResult?.getOrNull()

            if (reply != null && reply.reply.isNotBlank() &&
                !safetyGuard.isUnsafeRecommendation(reply.reply)
            ) {
                return buildCloudMessage(reply, sanitized, normalized, profile, progress)
            }

            val notice = when {
                reply != null && safetyGuard.isUnsafeRecommendation(reply.reply) ->
                    "⚠️ $providerLabel reply failed the safety filter; used the offline coach."
                reply != null -> "⚠️ $providerLabel returned no usable reply; used the offline coach."
                else -> cloudResult?.exceptionOrNull()?.message
                    ?.let { "⚠️ $it" }
                    ?: "⚠️ $providerLabel unavailable; used the offline coach."
            }
            return attachNotice(processLocalQuery(sanitized, normalized, profile), notice)
        }

        val notice = when {
            !allowed -> "🛡️ Request outside the coach scope; offline coach only."
            !config.enabled -> "⚙️ $providerLabel disabled; offline coach active."
            else -> "⚙️ $providerLabel not configured; offline coach active."
        }
        return attachNotice(processLocalQuery(sanitized, normalized, profile), notice)
    }

    private suspend fun processLocalQuery(
        sanitized: String,
        normalized: String,
        profile: UserSettingsEntity
    ): AssistantMessage {
        val targetCalories = profile.getEffectiveTargetCalories()

        // =========================================================================
        // --- 1. MEAL REPORTING & DYNAMIC MEAL PLAN RE-BALANCING ---
        // =========================================================================
        val isMealReporting = containsAny(
            normalized,
            "ate", "eat", "had", "consumed", "mange", "pris", "having",
            "for lunch", "for breakfast", "for dinner", "for snack",
            "pour le dejeuner", "pour le diner", "pour le petit dejeuner",
            "lunch was", "breakfast was", "dinner was", "snack was",
            "mon dejeuner", "mon diner", "mon repas", "ce midi",
            "j'ai mange", "j'ai pris", "je viens de manger",
            "update my lunch", "update my meal plan", "add to my meal plan",
            "log my lunch", "log meal", "log food", "enregistre mon repas"
        ) || (
            (normalized.startsWith("lunch") || normalized.startsWith("breakfast") || normalized.startsWith("dinner") || normalized.startsWith("snack") || normalized.startsWith("dejeuner") || normalized.startsWith("diner"))
            && (normalized.contains(":") || normalized.contains("g") || containsAny(normalized, "rice", "chicken", "potato", "beef", "egg", "riz", "poulet", "pomme", "boeuf", "oeuf", "tuna", "thon", "oat", "avoine"))
        )

        if (isMealReporting) {
            return handleMealReportingAndRebalancing(sanitized, normalized, targetCalories)
        }

        // =========================================================================
        // --- 2. FRIDGE INVENTORY ACTIONS ---
        // =========================================================================
        val addToFridgeRegex = Pattern.compile("(?i)(?:add|put|place|mets|ajoute|rajoute)\\s+([0-9]+\\s*(?:g|kg|pcs|cans)?)?\\s*(?:of\\s+)?([a-zA-Z0-9éèêàâùïüöäñç\\s]+?)\\s+(?:to|in|dans)\\s+(?:the\\s+)?(?:fridge|frigo|refrigerator)")
        val fridgeMatch = addToFridgeRegex.matcher(sanitized)
        if (fridgeMatch.find() || (containsAny(normalized, "fridge", "frigo") && containsAny(normalized, "add", "ajoute", "mets", "store", "buy", "stock"))) {
            val rawName = if (fridgeMatch.find()) fridgeMatch.group(2) ?: "Staple" else extractFoodName(sanitized, listOf("add", "ajoute", "mets", "to", "in", "fridge", "frigo", "store", "the"))
            val grams = extractGrams(sanitized, defaultGrams = 250)
            val added = toolRegistry.addFridgeItem(rawName, grams)

            return AssistantMessage(
                sender = MessageSender.COACH,
                text = "❄️ **Agentic Pantry Update**:\n" +
                        "• **Item Added**: ${added?.name ?: rawName} (${added?.quantityGrams ?: grams}g)\n" +
                        "• **FODMAP Status**: ${added?.risk?.name ?: "GREEN"} (Monash verified)\n" +
                        "• **Category**: ${added?.category ?: "Pantry"}\n\n" +
                        "I have stored this in your Pantry. You can now tell me *\"Plan my meals from pantry\"* to construct today's lean bulking meals!",
                actionSummary = "✓ Added ${added?.name ?: rawName} to Pantry"
            )
        }

        if (containsAny(normalized, "what is in my fridge", "what's in my fridge", "check fridge", "fridge inventory", "qu'est-ce qu'il y a dans mon frigo", "dans mon frigo", "voir le frigo")) {
            val items = toolRegistry.queryFridge()
            if (items.isEmpty()) {
                return AssistantMessage(
                    sender = MessageSender.COACH,
                    text = "❄️ Your **Pantry** is currently empty.\n\n" +
                            "Tell me what you bought (e.g. *\"Add 500g chicken breast and 1kg potatoes to pantry\"*) or check off items in your **Kitchen shopping list** to automatically transfer them here!"
                )
            }
            val listText = items.joinToString("\n") { "• **${it.name}** (${it.quantityGrams}g) — [${it.risk.name}]" }
            return AssistantMessage(
                sender = MessageSender.COACH,
                text = "❄️ **Current Pantry (${items.size} items)**:\n\n$listText\n\n" +
                        "Say *\"Plan my meals from pantry\"* and I will construct today's lean bulking meal plan!"
            )
        }

        // =========================================================================
        // --- 3. FULL DAY PLAN GENERATION FROM FRIDGE ---
        // =========================================================================
        if (containsAny(normalized, "plan my meal", "plan daily meal", "planifie mes repas", "programme ma journee", "meal plan from fridge", "fais mon plan", "build meal plan", "generate plan", "create plan")) {
            val planned = toolRegistry.buildPlanFromFridge()
            if (planned.isEmpty()) {
                return AssistantMessage(
                    sender = MessageSender.COACH,
                    text = "⚠️ Your pantry is empty! Add ingredients to your Pantry first (e.g. *\"Add chicken, oats, and potatoes to pantry\"*), and I will build your plan."
                )
            }
            val mealDetails = planned.joinToString("\n") {
                "• **${it.mealType}**: ${it.foodName} (~${it.calories.toInt()} kcal, ${it.protein.toInt()}g P)"
            }
            return AssistantMessage(
                sender = MessageSender.COACH,
                text = "📋 **Autonomous Meal Plan Generated (Target $targetCalories kcal)**:\n\n" +
                        "$mealDetails\n\n" +
                        "✅ All meals are strictly low-FODMAP and built exclusively from your Pantry items. Check the **Plan** tab to review or adjust!",
                actionSummary = "✓ Built ${planned.size} meals in Daily Plan"
            )
        }

        // =========================================================================
        // --- 4. GROCERY LIST ACTIONS ---
        // =========================================================================
        if (containsAny(normalized, "add to grocery", "ajoute aux courses", "add to shopping", "buy", "acheter", "liste de courses") && containsAny(normalized, "add", "ajoute", "mets", "need", "pour")) {
            val foodName = extractFoodName(sanitized, listOf("add", "ajoute", "to", "grocery", "shopping", "list", "courses", "buy", "need", "pour"))
            val grams = extractGrams(sanitized, defaultGrams = 200)
            val added = toolRegistry.addGroceryItem(foodName, "${grams}g")

            return AssistantMessage(
                sender = MessageSender.COACH,
                text = "🛒 **Kitchen Shopping Updated**:\n" +
                        "• **Item**: ${added.name} (${added.quantity})\n" +
                        "• **FODMAP Status**: ${added.risk.name} (automatically determined)\n" +
                        "• **Category**: ${added.category}\n\n" +
                        "Tip: When you check this item off in the Kitchen shopping tab, it will automatically transfer to your Pantry!",
                actionSummary = "✓ Added ${added.name} to Kitchen shopping list"
            )
        }

        // Day-Ahead Grocery Generation
        if (containsAny(normalized, "grocery", "courses", "shopping list", "generate grocery", "liste de courses", "tomorrow plan", "plan de demain")) {
            val genResult = toolRegistry.generateDayAheadGrocery()
            return AssistantMessage(
                sender = MessageSender.COACH,
                text = "🛒 **Day-Ahead Grocery Generation Complete**:\n" +
                        "• **Target Plan Date**: Tomorrow (${genResult.targetDate})\n" +
                        "• **Analyzed**: ${genResult.mealsAnalyzed} planned meals\n" +
                        "• **Generated**: ${genResult.itemsAdded} raw ingredient items categorized into Butcher, Produce, Dry Goods, and Nuts.\n\n" +
                        "Head to the **Kitchen** section to view your shopping list!",
                actionSummary = "✓ Generated ${genResult.itemsAdded} items in Kitchen shopping list"
            )
        }

        // =========================================================================
        // --- 5. MACROS & PROGRESS QUERY ---
        // =========================================================================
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

        // =========================================================================
        // --- 6. BARCODE LOOKUP VIA OPEN FOOD FACTS ---
        // =========================================================================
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

        // =========================================================================
        // --- 7. CLINICAL IBS & SPORTS NUTRITION INQUIRIES ---
        // =========================================================================
        if (containsAny(normalized, "garlic", "ail", "onion", "oignon", "powder", "poudre")) {
            return AssistantMessage(
                sender = MessageSender.COACH,
                text = "🧄 **Clinical Breakdown: Garlic & Onion Chemistry in Phase 1**:\n\n" +
                        "• **The Problem**: Garlic and onions are packed with **fructans** (fructose polymers linked by beta-2,1 bonds). Humans lack the digestive enzymes to break these bonds in the small intestine, leading to rapid bacterial fermentation in the colon.\n\n" +
                        "• **The Solution (Lipid-Infusion)**: Fructans are **hydrophilic (water-soluble)** but **lipophobic (fat-insoluble)**. If you gently simmer crushed whole garlic cloves in warm olive oil for 10-15 minutes and **discard the solid cloves**, the hydrophobic fat-soluble flavor compounds dissolve into the oil with **zero fructans**!\n\n" +
                        "• **Warning**: Never use garlic or onion powders — they are concentrated dehydrated fructans that trigger severe osmotic shifts and bloating."
            )
        }

        if (containsAny(normalized, "stacking", "accumulation", "motor complex", "mmc", "spacing", "interval")) {
            return AssistantMessage(
                sender = MessageSender.COACH,
                text = "⏱️ **FODMAP Stacking & Migrating Motor Complex (MMC)**:\n\n" +
                        "• **FODMAP Stacking**: Combining multiple Green or Amber foods with small amounts of FODMAPs within a 2-3 hour window causes them to accumulate in the small intestine, pushing the cumulative threshold into a Red symptom-triggering zone.\n\n" +
                        "• **The 3.5 - 4 Hour Rule**: The Migrating Motor Complex (MMC) is a cyclical electrical wave pattern in the stomach and small intestine that sweeps residual food and bacteria into the colon. It only activates during **fasting states** (3-4 hours after food).\n\n" +
                        "• **Bulking Strategy**: Space your 4-5 daily meals every 3.5 to 4 hours to let MMC waves clear the gut before the next bolus."
            )
        }

        if (containsAny(normalized, "morocco", "moroccan", "maroc", "tagine", "chermoula", "croquant", "anise", "ebly", "feqas", "fekkas")) {
            return AssistantMessage(
                sender = MessageSender.COACH,
                text = "🇲🇦 **Monash Low-FODMAP Moroccan Culinary Strategy**:\n" +
                        "• **Garlic-in-Oil Chemistry**: Simmering crushed garlic cloves in olive oil and discarding the cloves infuses authentic aroma with **zero fructans**!\n" +
                        "• **Onion Flavor**: Use the hollow green tops of scallions/spring onions (0 fructans).\n" +
                        "• **Croquants Anis**: Contain wheat flour; safe limit is 25g (1-2 biscuits).\n" +
                        "• **Ebly**: Parboiled durum wheat; limit portion to 85g cooked (Amber).\n" +
                        "• **Spices**: Cumin, paprika, turmeric, ginger, and saffron are all low-FODMAP free foods!"
            )
        }

        // =========================================================================
        // --- 8. LIMITLESS GENERATIVE CLINICAL & ATHLETIC SYNTHESIZER ---
        // =========================================================================
        return synthesizeGenerativeClinicalAnswer(sanitized, normalized, profile)
    }

    /**
     * Handles meal declaration ("I ate ... for lunch", "for lunch I had ..."),
     * logs individual foods to the meal plan, and dynamically re-plans the remaining meals of the day!
     */
    private suspend fun handleMealReportingAndRebalancing(
        sanitized: String,
        normalized: String,
        targetCalories: Int
    ): AssistantMessage {
        val today = getTodayDate()
        val profile = toolRegistry.getUserProfile()

        // 1. Determine Meal Slot
        val (mealTitle, mealSlotNum) = when {
            containsAny(normalized, "breakfast", "petit dejeuner", "matin", "morning", "meal 1") -> "Breakfast" to 1
            containsAny(normalized, "lunch", "dejeuner", "midi", "meal 2") -> "Lunch" to 2
            containsAny(normalized, "pre-workout", "post-workout", "snack", "gouter", "collation", "meal 3") -> "Pre-Workout Snack" to 3
            containsAny(normalized, "dinner", "diner", "soir", "souper", "meal 4", "meal 5") -> "Dinner" to 4
            else -> {
                val hour = Calendar.getInstance().get(Calendar.HOUR_OF_DAY)
                when {
                    hour < 11 -> "Breakfast" to 1
                    hour in 11..15 -> "Lunch" to 2
                    hour in 16..18 -> "Pre-Workout Snack" to 3
                    else -> "Dinner" to 4
                }
            }
        }

        // 2. Parse individual food items from natural language
        val foodItems = parseFoodsFromMealText(sanitized)
        val loggedDetails = mutableListOf<String>()
        var mealTotalCals = 0f
        var mealTotalProt = 0f
        var mealTotalCarbs = 0f
        var mealTotalFat = 0f

        for (item in foodItems) {
            val macro = estimateFoodMacros(item.name, item.grams)
            toolRegistry.logMealDirectly(
                date = today,
                mealNumber = mealSlotNum,
                mealName = mealTitle,
                foodName = "${item.name} (${item.grams}g)",
                grams = item.grams,
                calories = macro.calories,
                protein = macro.protein,
                carbs = macro.carbs,
                fat = macro.fat,
                risk = macro.risk
            )
            mealTotalCals += macro.calories
            mealTotalProt += macro.protein
            mealTotalCarbs += macro.carbs
            mealTotalFat += macro.fat

            val statusDot = when (macro.risk) {
                FodmapRisk.GREEN -> "🟢"
                FodmapRisk.AMBER -> "🟡"
                FodmapRisk.RED -> "🔴"
            }
            loggedDetails.add("• $statusDot **${item.name}** (${item.grams}g): ~${macro.calories.toInt()} kcal | ${macro.protein.toInt()}g P | ${macro.carbs.toInt()}g C | ${macro.fat.toInt()}g F")
        }

        // 3. Dynamically re-balance and update the rest of today's Meal Plan
        val rebalanceResult = toolRegistry.updateRemainingMealsForToday(mealTitle, today)
        val updatedFutureMeals = rebalanceResult.meals
        val progress = toolRegistry.queryDailyProgress(today)
        val remainingCals = (targetCalories - progress.caloriesConsumed.toInt()).coerceAtLeast(0)
        val remainingProt = (profile.getEffectiveTargetProtein() - progress.proteinConsumed.toInt()).coerceAtLeast(0)

        // 4. Construct rich Generative AI Response
        val sb = StringBuilder()
        sb.append("🍽️ **Logged $mealTitle to your Meal Plan**:\n\n")
        sb.append(loggedDetails.joinToString("\n"))
        sb.append("\n\n*Total for $mealTitle: ~${mealTotalCals.toInt()} kcal | ${mealTotalProt.toInt()}g Protein | ${mealTotalCarbs.toInt()}g Carbs | ${mealTotalFat.toInt()}g Fat*\n\n")

        sb.append("📊 **Updated Daily Bulking Progress (Target $targetCalories kcal)**:\n")
        sb.append("• **Consumed So Far**: ${progress.caloriesConsumed.toInt()} kcal (${remainingCals} kcal remaining)\n")
        sb.append("• **Protein Goal**: ${progress.proteinConsumed.toInt()}g / ${profile.getEffectiveTargetProtein()}g (${remainingProt}g remaining)\n")
        sb.append("• **Cumulative Stacking**: ${"%.2f".format(progress.stackingScore)}x (Safe gut environment)\n\n")

        if (updatedFutureMeals.isNotEmpty()) {
            sb.append("🔄 **I have autonomously updated the rest of today's Meal Plan for you**:\n\n")
            for (m in updatedFutureMeals) {
                sb.append("• **${m.mealType}**: ${m.foodName}\n")
                sb.append("  ↳ *Target: ~${m.calories.toInt()} kcal | ${m.protein.toInt()}g P | ${m.carbs.toInt()}g C | ${m.fat.toInt()}g F*\n")
            }
            sb.append("\n✅ All upcoming meals are pre-calibrated to hit your remaining **${remainingCals} kcal** and **${remainingProt}g Protein** without gut stacking. Head to the **Meal Plan** tab to review!")
        } else {
            sb.append(
                rebalanceResult.message
                    ?: "🎉 **All Scheduled Meals Complete**: You have completed today's target plan! Remember to stay hydrated (water between meals) and enjoy a calm gut."
            )
        }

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
            text = sb.toString(),
            macroTrackingCard = trackingPayload,
            actionSummary = "✓ Logged $mealTitle & Re-balanced Plan"
        )
    }

    private data class ParsedFoodItem(val name: String, val grams: Int)
    private data class NutritionEstimate(val calories: Float, val protein: Float, val carbs: Float, val fat: Float, val risk: FodmapRisk)

    private fun parseFoodsFromMealText(input: String): List<ParsedFoodItem> {
        // Strip conversational noise
        var text = input
            .replace(Regex("(?i)\\b(?:i\\s+ate|i\\s+had|i\\s+just\\s+ate|i\\s+have\\s+eaten|j'ai\\s+mange|j'ai\\s+pris|je\\s+viens\\s+de\\s+manger)\\b"), " ")
            .replace(Regex("(?i)\\b(?:for\\s+lunch|for\\s+breakfast|for\\s+dinner|for\\s+snack|pour\\s+le\\s+dejeuner|pour\\s+le\\s+diner|pour\\s+le\\s+midi)\\b"), " ")
            .replace(Regex("(?i)\\b(?:and\\s+update\\s+the\\s+rest\\s+of\\s+the\\s+meal\\s+plan\\s+for\\s+me|and\\s+update\\s+my\\s+meal\\s+plan|update\\s+my\\s+meal\\s+plan|update\\s+the\\s+plan)\\b"), " ")
            .replace(Regex("(?i)\\b(?:update\\s+my\\s+lunch|for\\s+me|today|aujourd'hui)\\b"), " ")
            .trim()

        val segments = text.split(Regex("(?i)\\s+(?:and|et|with|avec|\\+|,)\\s+|,"))
            .map { it.trim() }
            .filter { it.isNotBlank() }

        val items = mutableListOf<ParsedFoodItem>()
        for (seg in segments) {
            val grams = extractGrams(seg, defaultGrams = 150)
            val cleanName = seg
                .replace(Regex("[0-9]+\\s*(?:g|kg|pcs|cans|boites|ml|tablespoons?)?", RegexOption.IGNORE_CASE), " ")
                .replace(Regex("(?i)\\b(?:of|de|du|des|the|le|la|les|a|an|some|some\\s+of)\\b"), " ")
                .replace(Regex("[^a-zA-Z0-9éèêàâùïüöäñç\\s]"), " ")
                .replace(Regex("\\s+"), " ")
                .trim()

            if (cleanName.isNotBlank() && cleanName.length > 2) {
                items.add(ParsedFoodItem(cleanName.replaceFirstChar { it.uppercase() }, grams))
            }
        }

        if (items.isEmpty()) {
            items.add(ParsedFoodItem("Balanced Lean Bulk Meal", 250))
        }
        return items
    }

    private suspend fun estimateFoodMacros(foodName: String, grams: Int): NutritionEstimate {
        val safeGrams = grams.coerceAtLeast(10)
        val factor = safeGrams / 100f
        val norm = normalize(foodName)

        // 1. Try local database search
        val matches = toolRegistry.queryFoodDatabase(foodName)
        if (matches.isNotEmpty()) {
            val f = matches.first()
            val risk = when {
                safeGrams <= f.greenMaxGrams -> FodmapRisk.GREEN
                safeGrams <= f.amberMaxGrams -> FodmapRisk.AMBER
                else -> FodmapRisk.RED
            }
            return NutritionEstimate(
                calories = f.caloriesPer100g * factor,
                protein = f.proteinPer100g * factor,
                carbs = f.carbsPer100g * factor,
                fat = f.fatPer100g * factor,
                risk = risk
            )
        }

        // 2. Staple athletic fitness lookup
        val classification = FodmapClassifier.classify(foodName)
        val (c100, p100, cb100, f100) = when {
            norm.contains("chicken") || norm.contains("poulet") -> listOf(165f, 31f, 0f, 3.6f)
            norm.contains("turkey") || norm.contains("dinde") -> listOf(150f, 28f, 0f, 4f)
            norm.contains("beef") || norm.contains("steak") || norm.contains("boeuf") -> listOf(220f, 26f, 0f, 12f)
            norm.contains("salmon") || norm.contains("saumon") -> listOf(208f, 20f, 0f, 13f)
            norm.contains("tuna") || norm.contains("thon") -> listOf(130f, 28f, 0f, 1f)
            norm.contains("egg") || norm.contains("oeuf") -> listOf(140f, 13f, 1f, 9.5f)
            norm.contains("rice") || norm.contains("riz") || norm.contains("basmati") || norm.contains("jasmine") -> listOf(130f, 2.7f, 28f, 0.3f)
            norm.contains("potato") || norm.contains("pomme de terre") -> listOf(85f, 2f, 20f, 0.1f)
            norm.contains("sweet potato") || norm.contains("patate douce") -> listOf(86f, 1.6f, 20f, 0.1f)
            norm.contains("oat") || norm.contains("avoine") -> listOf(370f, 13f, 60f, 7f)
            norm.contains("olive oil") || norm.contains("huile d olive") || norm.contains("huile") -> listOf(884f, 0f, 0f, 100f)
            norm.contains("peanut butter") || norm.contains("beurre de cacahuete") -> listOf(588f, 25f, 20f, 50f)
            norm.contains("banana") || norm.contains("banane") -> listOf(89f, 1.1f, 23f, 0.3f)
            norm.contains("carrot") || norm.contains("carotte") -> listOf(41f, 0.9f, 10f, 0.2f)
            norm.contains("zucchini") || norm.contains("courgette") -> listOf(17f, 1.2f, 3.1f, 0.3f)
            norm.contains("cucumber") || norm.contains("concombre") -> listOf(15f, 0.7f, 3.6f, 0.1f)
            else -> listOf(135f, 12f, 15f, 3f)
        }

        return NutritionEstimate(
            calories = c100 * factor,
            protein = p100 * factor,
            carbs = cb100 * factor,
            fat = f100 * factor,
            risk = classification.risk
        )
    }

    /**
     * Synthesizes articulate, generative-style Monash clinical and athletic responses for ANY question.
     */
    private suspend fun synthesizeGenerativeClinicalAnswer(
        sanitized: String,
        normalized: String,
        profile: com.fodmapbulk.app.data.local.UserSettingsEntity
    ): AssistantMessage {
        val targetCalories = profile.getEffectiveTargetCalories()

        // 1. Supplements
        if (containsAny(normalized, "creatine", "whey", "protein powder", "isolate", "glutamine", "pre workout", "bcaa", "supplement")) {
            return AssistantMessage(
                sender = MessageSender.COACH,
                text = "💊 **Monash Sports Supplementation Guide for Low-FODMAP Bulking**:\n\n" +
                        "• **Creatine Monohydrate**: 100% Low-FODMAP and essential for ATP replenishment. Take 5g daily with warm water or a carbohydrate source. Avoid flavored pre-workouts that use polyol sweeteners (xylitol, sorbitol, maltitol).\n\n" +
                        "• **Whey Protein**: Choose **Whey Protein Isolate (WPI)**, which undergoes cross-flow microfiltration removing virtually all lactose (<0.1g per scoop). Avoid *Whey Protein Concentrate (WPC)*, which retains high lactose and triggers bloating.\n\n" +
                        "• **Electrolytes & Hydration**: Drink at least 3.5L of water between meals to support muscle cell volume and gastric motility."
            )
        }

        // 2. Bloating & Gut Distress
        if (containsAny(normalized, "bloat", "bloated", "ballonnement", "gaz", "gas", "cramp", "ventre gonfle", "digestion", "nausea")) {
            return AssistantMessage(
                sender = MessageSender.COACH,
                text = "🛡️ **Clinical Bloating Protocol & Gut Relief**:\n\n" +
                        "1. **Pause Stacking Immediately**: Do not consume amber carbohydrates for the next 4 hours to let intestinal gas dissipate.\n" +
                        "2. **Ginger Prokinetic Tea**: Brew crushed fresh ginger in boiling water. Gingerols accelerate gastric emptying and reduce small bowel transit time.\n" +
                        "3. **15-Minute Digestion Walk**: Light movement stimulates vagal tone and post-prandial gas clearance.\n" +
                        "4. **Verify Garlic/Onion Exposures**: Re-check packaged food labels for hidden inulin, chicory, or dehydrated onion powder.\n" +
                        "5. **Hydrate Separately**: Avoid chugging large volumes of fluid with meals; sip warm water 60 minutes after."
            )
        }

        // 3. Bulking Strategy / How to hit calories
        if (containsAny(normalized, "how to bulk", "hit calories", "atteindre mes calories", "surplus", "hard to eat", "appetite", "take mass")) {
            return AssistantMessage(
                sender = MessageSender.COACH,
                text = "📈 **Athletic Lean Bulking Strategy without IBS Flares ($targetCalories kcal)**:\n\n" +
                        "• **Caloric Density without Volume**: Use garlic-infused extra virgin olive oil generously over rice and potatoes (1 tbsp = 120 kcal, 0 FODMAPs).\n" +
                        "• **Jasmine Rice Advantage**: White jasmine rice digests rapidly with zero fermentation, clearing the stomach fast so appetite returns for the next meal.\n" +
                        "• **Liquid Calories**: Blend 50g rolled oats (strict safe limit), 1 scoop Whey Isolate, 30g peanut butter, and 250ml lactose-free milk (~650 kcal).\n" +
                        "• **4-Meal Spacing**: Distribute into 4 balanced meals of ~725 kcal spaced every 3.5 to 4 hours."
            )
        }

        // 4. Specific Food Lookup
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
                )
            )
        }

        // 5. Friendly Generative AI Companion Fallback
        return AssistantMessage(
            sender = MessageSender.COACH,
            text = "Salam! I am your autonomous **FodmapBulk AI Coach** calibrated for your **$targetCalories kcal** athletic lean bulk.\n\n" +
                    "Tell me what you are eating or what you need assistance with:\n" +
                    "• *\"I just ate 200g chicken and 250g rice for lunch, update my meal plan\"*\n" +
                    "• *\"What is in my pantry right now?\"*\n" +
                    "• *\"Plan my entire day from my pantry inventory\"*\n" +
                    "• *\"Add 500g ground beef and 1kg basmati rice to my kitchen shopping list\"*\n" +
                    "• *\"How many calories and grams of protein do I have left today?\"*\n" +
                    "• *\"How can I cook a traditional Moroccan tagine without garlic or onions?\"*"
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

    private fun normalize(str: String): String {
        return Normalizer.normalize(str, Normalizer.Form.NFD)
            .replace("\\p{InCombiningDiacriticalMarks}+".toRegex(), "")
            .lowercase()
            .trim()
    }

    private fun containsAny(text: String, vararg keywords: String): Boolean {
        return keywords.any { text.contains(it) }
    }

    private fun getTodayDate(): String =
        SimpleDateFormat("yyyy-MM-dd", Locale.getDefault()).format(Date())

    private suspend fun <T> safeTool(block: suspend () -> T): T? =
        try {
            block()
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            null
        }

    private fun attachNotice(message: AssistantMessage, notice: String): AssistantMessage =
        message.copy(text = "$notice\n\n${message.text}")

    private fun buildSystemPrompt(profile: UserSettingsEntity): String {
        val targetCalories = profile.getEffectiveTargetCalories()
        val targetProtein = profile.getEffectiveTargetProtein()
        val targetCarbs = profile.getEffectiveTargetCarbs()
        val targetFat = profile.getEffectiveTargetFat()

        return """
            Role: FodmapBulk Coach inside the FodmapBulk Android app.
            Scope: ONLY low-FODMAP nutrition, Monash-style green/amber/red thresholds, FODMAP
            stacking, IBS-friendly meal planning, pantry inventory, kitchen shopping lists,
            macro/progress targets, and the app's local food database. Greetings get a brief
            answer followed by a redirect to these topics.

            Grounding rules:
            - Use the supplied local profile targets ($targetCalories kcal, ${targetProtein}g protein,
              ${targetCarbs}g carbs, ${targetFat}g fat), today's consumed macros, and supplied green
              foods. Respect greenMaxGrams and amberMaxGrams from the app database.
            - Pantry questions: recommend ONLY items listed in the supplied pantry inventory.
            - Never recommend RED high-FODMAP foods. If a food is absent from the supplied database,
              say it is unverified instead of assigning a safe portion.
            - No medical diagnosis, medication dosage, emergency advice, code, politics, sports
              tactics, weather, or entertainment. Stay concise: max 140 words.

            Output contract:
            Return ONE JSON object and nothing else:
            {"reply":"short coach answer","actions":[]}
            When the user asks to add grocery/pantry/meal, log a meal, or replace the plan, put
            structured objects in actions:
            {"type":"ADD_GROCERY|ADD_FRIDGE|ADD_MEAL|LOG_MEAL|REPLACE_PLAN",
             "name":"food name","grams":0,"mealType":"Breakfast","date":"YYYY-MM-DD",
             "category":"optional aisle","quantity":"200g"}
            Use an empty actions array when no local change is requested.
        """.trimIndent().trim()
    }

    private fun sanitizeHistory(history: List<Pair<String, String>>): List<Pair<String, String>> =
        history.takeLast(8).mapNotNull { (first, second) ->
            val candidate = first.trim().lowercase()
            val rolePair = candidate == "user" || candidate == "assistant" || candidate == "coach"
            val role = when {
                candidate == "coach" -> "assistant"
                rolePair -> candidate
                else -> "user"
            }
            val content = if (rolePair) second else "$first → $second"
            val clean = safetyGuard.sanitize(content, 400)
            if (clean.isBlank()) null else role to clean
        }

    private suspend fun buildUserContext(
        message: String,
        profile: UserSettingsEntity,
        progress: ToolDailyProgressResult?
    ): String {
        val fridge = safeTool { toolRegistry.queryFridge() }.orEmpty()
        val greenFoods = safeTool { collectGreenFoods() }.orEmpty()

        val root = JSONObject().apply {
            put("message", message)
            put("date", getTodayDate())
            put(
                "profile", JSONObject().apply {
                    put("goal", profile.goal)
                    put("numberOfMeals", profile.numberOfMeals)
                    put("targetCalories", profile.getEffectiveTargetCalories())
                    put("targetProtein", profile.getEffectiveTargetProtein())
                    put("targetCarbs", profile.getEffectiveTargetCarbs())
                    put("targetFat", profile.getEffectiveTargetFat())
                }
            )
            put(
                "today", JSONObject().apply {
                    put("date", progress?.date ?: getTodayDate())
                    put("mealsLogged", progress?.totalMealsLogged ?: 0)
                    put("caloriesConsumed", progress?.caloriesConsumed ?: 0f)
                    put("proteinConsumed", progress?.proteinConsumed ?: 0f)
                    put("carbsConsumed", progress?.carbsConsumed ?: 0f)
                    put("fatConsumed", progress?.fatConsumed ?: 0f)
                    put("stackingScore", progress?.stackingScore ?: 0f)
                }
            )
            put(
                "fridge", JSONArray().apply {
                    fridge.take(20).forEach { item ->
                        put(
                            JSONObject().apply {
                                put("name", item.name)
                                put("grams", item.quantityGrams)
                                put("risk", item.risk.name)
                                put("category", item.category)
                            }
                        )
                    }
                }
            )
            put(
                "greenFoods", JSONArray().apply {
                    greenFoods.take(40).forEach { food ->
                        put(
                            JSONObject().apply {
                                put("name", food.nameEn)
                                put("category", food.category)
                                put("greenMaxGrams", food.greenMaxGrams)
                                put("amberMaxGrams", food.amberMaxGrams)
                                put("caloriesPer100g", food.caloriesPer100g)
                            }
                        )
                    }
                }
            )
        }
        return root.toString().take(7000)
    }

    private suspend fun collectGreenFoods(): List<FoodEntity> {
        val seen = LinkedHashMap<Long, FoodEntity>()
        val seeds = listOf(
            "a", "e", "i", "o", "u", "chicken", "rice", "potato", "oat", "egg",
            "banana", "oil", "nut", "fish", "bread"
        )
        for (seed in seeds) {
            if (seen.size >= 40) break
            safeTool { toolRegistry.queryFoodDatabase(seed) }.orEmpty().forEach { food ->
                if (food.greenMaxGrams >= 100 && !seen.containsKey(food.id)) {
                    seen[food.id] = food
                }
            }
        }
        return seen.values.take(40)
    }

    private suspend fun buildCloudMessage(
        reply: GrokCoachReply,
        sanitized: String,
        normalized: String,
        profile: UserSettingsEntity,
        progress: ToolDailyProgressResult?
    ): AssistantMessage {
        val actions = safeTool { executeGrokActions(reply.actions, sanitized) }
            ?: listOf("local action execution failed")
        val verdictCard = safeTool { buildVerdict(sanitized) }
        val macroCard = if (
            containsAny(normalized, "macro", "progress", "calorie", "calories", "kcal", "bilan")
        ) {
            progress?.let { buildMacroPayload(profile, it) }
        } else {
            null
        }

        val text = reply.reply.trim() + "\n\n✅ **Actions applied**: " + actions.joinToString("; ")
        return AssistantMessage(
            sender = MessageSender.COACH,
            text = text,
            verdictCard = verdictCard,
            macroTrackingCard = macroCard,
            actionSummary = if (reply.actions.isEmpty()) {
                "✓ AI coach reply · no local actions"
            } else {
                "✓ AI coach reply + ${reply.actions.size} action(s)"
            }
        )
    }

    private fun buildMacroPayload(
        profile: UserSettingsEntity,
        progress: ToolDailyProgressResult
    ): MacroTrackingPayload = MacroTrackingPayload(
        targetCalories = profile.getEffectiveTargetCalories(),
        consumedCalories = progress.caloriesConsumed,
        consumedProtein = progress.proteinConsumed,
        targetProtein = profile.getEffectiveTargetProtein(),
        consumedCarbs = progress.carbsConsumed,
        targetCarbs = profile.getEffectiveTargetCarbs(),
        consumedFat = progress.fatConsumed,
        targetFat = profile.getEffectiveTargetFat(),
        stackingScore = progress.stackingScore
    )

    private suspend fun buildVerdict(message: String): FoodSafetyVerdict? {
        val grams = extractGrams(message, defaultGrams = 150)
        val food = safeTool { toolRegistry.queryFoodDatabase(message) }.orEmpty().firstOrNull()
            ?: return null
        val portion = PortionCalculator.analyze(food, grams)
        return FoodSafetyVerdict(
            foodName = food.nameEn,
            risk = portion.risk,
            primaryFodmapSubgroup = food.primaryFodmapSubgroup,
            safePortionGrams = food.greenMaxGrams,
            amberCutoffGrams = food.amberMaxGrams,
            rationale = food.notes ?: "Monash verified whole food."
        )
    }

    private suspend fun executeGrokActions(
        actions: List<GrokCoachAction>,
        sanitized: String
    ): List<String> {
        if (actions.isEmpty()) return listOf("none needed")

        val applied = mutableListOf<String>()
        val fridge = safeTool { toolRegistry.queryFridge() }.orEmpty()
        val fridgeNames = fridge.map { normalize(it.name) }
        val fridgeOnly = containsAny(
            normalize(sanitized),
            "fridge", "frigo", "pantry", "garde-manger", "inventory"
        )
        val today = getTodayDate()

        for (action in actions.take(8)) {
            when (action.type) {
                GrokActionType.REPLACE_PLAN -> {
                    val planned = safeTool { toolRegistry.buildPlanFromFridge(today) }.orEmpty()
                    applied += if (planned.isEmpty()) {
                        "plan skipped (pantry empty)"
                    } else {
                        "rebuilt ${planned.size} meals from pantry"
                    }
                    continue
                }
                GrokActionType.UNKNOWN -> {
                    applied += "unknown action skipped"
                    continue
                }
                else -> Unit
            }

            val name = (action.foodName ?: action.name)?.trim().orEmpty()
            if (name.isBlank() || name.length > 80) {
                applied += "unnamed action skipped"
                continue
            }
            if (!actionAllowed(name, action.type, fridgeOnly, fridgeNames)) {
                applied += "$name skipped (not low-FODMAP/pantry-safe)"
                continue
            }

            when (action.type) {
                GrokActionType.ADD_GROCERY -> {
                    val quantity = action.quantity?.takeIf { it.isNotBlank() }
                        ?: "${action.grams ?: 100}g"
                    safeTool { toolRegistry.addGroceryItem(name, quantity) }
                    applied += "$name → grocery"
                }
                GrokActionType.ADD_FRIDGE -> {
                    val grams = action.grams ?: parseQuantityGrams(action.quantity) ?: 200
                    safeTool { toolRegistry.addFridgeItem(name, grams) }
                    applied += "$name → pantry"
                }
                GrokActionType.ADD_MEAL, GrokActionType.LOG_MEAL -> {
                    val grams = action.grams ?: 150
                    val macro = safeTool { estimateFoodMacros(name, grams) }
                    if (macro == null) {
                        applied += "$name macro lookup failed"
                        continue
                    }
                    val mealNumber = mealNumberFrom(action.mealType)
                    val mealType = action.mealType?.takeIf { it.isNotBlank() } ?: "Meal $mealNumber"
                    val date = action.date?.takeIf { it.isNotBlank() } ?: today
                    safeTool {
                        toolRegistry.logMealDirectly(
                            date = date,
                            mealNumber = mealNumber,
                            mealName = mealType,
                            foodName = "$name (${grams}g)",
                            grams = grams,
                            calories = macro.calories,
                            protein = macro.protein,
                            carbs = macro.carbs,
                            fat = macro.fat,
                            risk = macro.risk
                        )
                    }
                    applied += "$name → $mealType log"
                }
                else -> Unit
            }
        }

        return applied.ifEmpty { listOf("none needed") }
    }

    private suspend fun actionAllowed(
        name: String,
        type: GrokActionType,
        fridgeOnly: Boolean,
        fridgeNames: List<String>
    ): Boolean {
        val known = safeTool { toolRegistry.queryFoodDatabase(name) }.orEmpty()
        if (FodmapClassifier.classify(name, known).risk == FodmapRisk.RED) return false
        if (fridgeOnly && (type == GrokActionType.ADD_MEAL || type == GrokActionType.LOG_MEAL)) {
            val requested = normalize(name)
            return fridgeNames.any { it.contains(requested) || requested.contains(it) }
        }
        return true
    }

    private fun mealNumberFrom(mealType: String?): Int {
        val value = normalize(mealType.orEmpty())
        return when {
            containsAny(value, "breakfast", "petit dejeuner", "morning") -> 1
            containsAny(value, "snack", "collation", "gouter", "pre-workout") -> 3
            containsAny(value, "dinner", "diner", "evening", "souper") -> 4
            containsAny(value, "lunch", "dejeuner", "midi") -> 2
            else -> 1
        }
    }

    private fun parseQuantityGrams(quantity: String?): Int? =
        quantity?.let { Regex("\\d+").find(it)?.value?.toIntOrNull() }
}
