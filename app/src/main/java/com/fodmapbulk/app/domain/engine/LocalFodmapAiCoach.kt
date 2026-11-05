package com.fodmapbulk.app.domain.engine

import java.text.Normalizer

data class ChatMessage(
    val id: Long = System.currentTimeMillis(),
    val sender: MessageSender,
    val text: String,
    val timestamp: Long = System.currentTimeMillis(),
    val actionSummary: String? = null
)

enum class MessageSender {
    USER,
    AI_COACH
}

sealed class CoachAction {
    data class GenerateDayPlan(val message: String = "Generated daily meals from Fridge") : CoachAction()
    data class AddToGrocery(val items: List<String>) : CoachAction()
    data class AppendNote(val text: String) : CoachAction()
    data class AddToFridge(val items: List<String>) : CoachAction()
}

data class CoachResponse(
    val replyText: String,
    val action: CoachAction? = null,
    val actionSummary: String? = null
)

object LocalFodmapAiCoach {

    fun processMessage(userPrompt: String): CoachResponse {
        val sanitized = sanitize(userPrompt)
        val normalized = normalize(sanitized)

        // 1. Security & Prompt Injection Guard
        if (isMaliciousOrOffTopic(normalized)) {
            return CoachResponse(
                replyText = "🛡️ **Security Guard**: I am your dedicated **FODMAP & Lean Bulking Coach**. " +
                        "I operate strictly within the domains of low-FODMAP nutrition, Monash University IBS research, " +
                        "bodybuilding meal planning, Moroccan cuisine adaptations, and app automations. " +
                        "How can I help you optimize your gut health, calories, or meal plan today?",
                action = null,
                actionSummary = null
            )
        }

        // 2. Agentic Automation Recognition
        val automationResponse = checkAutomationActions(sanitized, normalized)
        if (automationResponse != null) {
            return automationResponse
        }

        // 3. Monash University Research & Clinical Knowledge Base
        val clinicalResponse = queryMonashClinicalKnowledge(normalized)
        return CoachResponse(
            replyText = clinicalResponse,
            action = null,
            actionSummary = null
        )
    }

    private fun containsAny(text: String, vararg keywords: String): Boolean {
        val lower = text.lowercase()
        return keywords.any { lower.contains(it.lowercase()) }
    }

    private fun checkAutomationActions(raw: String, norm: String): CoachResponse? {
        // A. Meal Planning Automation
        if (containsAny(norm, "plan my meal", "generate meal", "plan my day", "build my plan", "generate day plan", "make meal plan", "planifier mes repas")) {
            return CoachResponse(
                replyText = "⚡ **Agent Action**: I have reviewed your **Fridge Setup** and generated a personalized low-FODMAP meal plan distributed across your target calories! Head over to the **Day Plan** tab to review the exact meals, portion sizes, and stacking safety score.",
                action = CoachAction.GenerateDayPlan(),
                actionSummary = "✓ Auto-generated Day Plan from Fridge inventory"
            )
        }

        // B. Populate Grocery List Automation
        if (containsAny(norm, "add to grocery", "put on grocery", "add to shopping", "buy ", "acheter ", "ajouter aux courses", "ajouter a la liste")) {
            val items = extractItemsList(raw)
            if (items.isNotEmpty()) {
                val listText = items.joinToString(", ")
                return CoachResponse(
                    replyText = "🛒 **Agent Action**: Added the following ${items.size} item(s) directly to your **Grocery List**: **$listText**. Safe shopping!",
                    action = CoachAction.AddToGrocery(items),
                    actionSummary = "✓ Added ${items.size} item(s) to Grocery List"
                )
            }
        }

        // C. Write in Markdown Notes Automation
        if (containsAny(norm, "write note", "note down", "add to note", "noter ", "ecrire dans note")) {
            val noteContent = extractNoteText(raw)
            if (noteContent.isNotBlank()) {
                return CoachResponse(
                    replyText = "📝 **Agent Action**: Successfully appended your note to the **Markdown Shopping Notes**:\n> \"$noteContent\"",
                    action = CoachAction.AppendNote(noteContent),
                    actionSummary = "✓ Appended note to Markdown Notes"
                )
            }
        }

        // D. Add to Fridge Automation
        if (containsAny(norm, "put in fridge", "add to fridge", "mettre dans le frigo", "ajouter au frigo")) {
            val items = extractItemsList(raw)
            if (items.isNotEmpty()) {
                val listText = items.joinToString(", ")
                return CoachResponse(
                    replyText = "🧊 **Agent Action**: Stored **$listText** into your **Fridge Inventory**. These items are now available for automatic meal plan generation!",
                    action = CoachAction.AddToFridge(items),
                    actionSummary = "✓ Added ${items.size} item(s) to Fridge Inventory"
                )
            }
        }

        return null
    }

    private fun queryMonashClinicalKnowledge(norm: String): String {
        return when {
            // Greetings
            containsAny(norm, "salam", "bonjour", "hello", "hi", "salut", "hey") && norm.length < 30 -> {
                "Salam! I am your Monash-backed **FODMAP Bulking Coach**. I specialize in helping you hit 2,800 - 3,500 kcal for lean muscle building without triggering IBS or bloating. " +
                "You can ask me about Monash research, FODMAP stacking, sourdough fermentation, Moroccan cuisine swaps, or ask me to **plan your meals from your fridge** or **add items to your grocery list**!"
            }

            // Monash 3-Phase Diet Protocol
            containsAny(norm, "monash", "phase", "protocol", "elimination", "reintroduction", "etapes") -> {
                """
                📚 **Monash University 3-Phase FODMAP Protocol**:
                
                1. **Phase 1: Strict Elimination (2 to 6 weeks)**:
                   - Swap all high-FODMAP foods for low-FODMAP green alternatives.
                   - Goal: 100% symptom resolution and baseline gut reset.
                2. **Phase 2: Systematic Reintroduction (6 to 8 weeks)**:
                   - Challenge one FODMAP group at a time over 3 days (e.g. Day 1: 1/4 tsp honey; Day 2: 1/2 tsp; Day 3: 1 tsp for excess fructose).
                   - Identify individual sensitivities vs well-tolerated sugars.
                3. **Phase 3: FODMAP Personalization (Long-term)**:
                   - Re-incorporate well-tolerated FODMAPs to maintain microbiome diversity while keeping known triggers restricted.
                """.trimIndent()
            }

            // FODMAP Stacking Science
            containsAny(norm, "stacking", "accumulation", "empilement", "overlap", "window") -> {
                """
                🔬 **Monash FODMAP Stacking Science**:
                
                • **The Mechanism**:
                  Even if multiple foods in a single meal are individually classified as "Green" (safe), they may contain small sub-threshold amounts of the same FODMAP group (e.g., fructans in oats + fructans in blueberries + fructans in dark chocolate).
                • **The 3-4 Hour Rule**:
                  Small intestinal transit takes approximately 3 to 4 hours. Consuming multiple green/amber portions within this window can cause sugars to accumulate past the gut's absorptive threshold, triggering osmotic fluid influx and colon fermentation.
                • **Coach Advice**:
                  Space your bulking meals at least 3 to 3.5 hours apart. This allows the **Migrating Motor Complex (MMC)** to sweep clean the small intestine before the next meal arrives.
                """.trimIndent()
            }

            // Garlic & Onion Oil Chemistry
            containsAny(norm, "garlic", "onion", "ail", "oignon", "oil", "huile") -> {
                """
                🧄 **Garlic & Onion Oil Chemistry (Monash Validated)**:
                
                • **The Science**:
                  Fructans (the IBS trigger in allium vegetables) are **water-soluble oligosaccharides** (hydrophilic polar molecules). They are completely **insoluble in lipids/fats** (hydrophobic triglycerides).
                • **How to make 100% FODMAP-free Garlic Olive Oil**:
                  1. Heat whole garlic cloves in extra virgin olive oil (Zit Zitoun) over low-medium heat for 10-15 minutes until fragrant.
                  2. **Strain completely** through a fine sieve so NO solid garlic particles remain.
                  3. The aroma and lipid-soluble flavor compounds (allicin breakdown products) dissolve into the oil, while **zero fructans** transfer into the oil!
                """.trimIndent()
            }

            // Sourdough Fermentation
            containsAny(norm, "sourdough", "levain", "bread", "pain", "spelt", "epeautre") -> {
                """
                🍞 **Sourdough & Fructan Degradation (Monash Research)**:
                
                • **Why Traditional Sourdough is Low FODMAP**:
                  Monash University testing revealed that traditional slow-fermentation (12 to 24 hours) with wild lactobacillus and sourdough yeast breaks down fructans by up to **70%**.
                • **Spelt Sourdough vs Wheat Bread**:
                  - Modern fast-yeast supermarket bread = **High Red Fructan trigger**.
                  - Traditional 100% Spelt Sourdough = **Low FODMAP Green at 2 slices (52g)**!
                  - Note: It is low-FODMAP, not gluten-free (IBS individuals tolerate gluten protein; it is the fructan carbohydrate that causes the fermentation).
                """.trimIndent()
            }

            // Legumes, Lentils & Canned Leaching
            containsAny(norm, "lentil", "lentille", "chickpea", "pois chiche", "legume", "haricot") -> {
                """
                🫘 **Legumes & The Canning Leaching Effect**:
                
                • **Why Canned is Safe but Dried is High FODMAP**:
                  Galacto-oligosaccharides (GOS) are water-soluble carbohydrates. During canning, GOS leaches out of the legumes into the surrounding water.
                • **Golden Rules for Bulking Pulses**:
                  1. Always discard the canning liquid (aquafaba).
                  2. Rinse thoroughly under running water in a colander for 30 seconds.
                  3. Canned rinsed lentils are **Green at 46g (1/4 cup)**.
                  4. Canned rinsed chickpeas are **Green at 42g (1/4 cup)**.
                  5. Dried lentils boiled at home retain all GOS and remain **High Red**.
                """.trimIndent()
            }

            // Moroccan Specialties & Tagine
            containsAny(norm, "morocco", "maroc", "tagine", "tajine", "ebly", "croquant", "couscous", "raibi") -> {
                """
                🇲🇦 **Moroccan Low-FODMAP Bulking Strategy**:
                
                • **Tagine Cooking**:
                  - Sauté meat in garlic-infused Zit Zitoun (olive oil) instead of diced onions/garlic.
                  - Use scallion green tops (Ciboulette) for onion flavor.
                  - Safe spices: Cumin (Kamoun), Turmeric (Curcuma), Ginger (Sknjbir), Paprika (Tahmira), Cinnamon (Karfa).
                • **Couscous Choice**:
                  - Dari wheat couscous contains fructans (limit to 60g cooked).
                  - Swap for **Couscous de maïs (Corn couscous)** or **Couscous de riz** for zero-FODMAP large portions!
                • **Ebly**:
                  - Parboiled durum wheat. Safe limit: 45g dry (approx 90g cooked).
                • **Croquants anis (Fekkas)**:
                  - Safe portion: 25-30g (1-2 biscuits) with meals.
                """.trimIndent()
            }

            // Supplements: Creatine, Whey, Glutamine
            containsAny(norm, "creatine", "whey", "protein powder", "supplement", "glutamine") -> {
                """
                🏋️ **Bodybuilding Supplements & IBS Safety**:
                
                • **Creatine Monohydrate**:
                  - Naturally 100% FODMAP-free.
                  - *Best Practice*: Avoid rapid "loading phases" (20g/day) which can cause mild osmotic water shifts in the gut. Take 3g to 5g daily dissolved in warm water with a post-workout meal.
                • **Whey Protein**:
                  - **Whey Protein Isolate (WPI 90+)**: Lactose is filtered down to <0.2g per serving. Safe!
                  - **Whey Concentrate (WPC 80)**: Contains 4-8% lactose. Can trigger gas; avoid on strict elimination.
                • **L-Glutamine**:
                  - Supports enterocyte mucosal barrier integrity and tight junction repair (5g-10g/day).
                """.trimIndent()
            }

            // 3,000 kcal Lean Bulk Outline
            containsAny(norm, "3000", "3500", "lean bulk", "calorie", "prise de masse") -> {
                """
                💪 **3,000 kcal Low-FODMAP Lean Bulk Template**:
                
                • **Meal 1 - Breakfast (750 kcal | 42g P | 90g C | 18g F)**:
                  - 50g Rolled Oats + 30g Whey Isolate + 1 Firm Banana + 30g Peanut Butter.
                • **Meal 2 - Lunch (850 kcal | 50g P | 110g C | 22g F)**:
                  - 150g White Jasmine Rice (uncooked) + 180g Chicken Breast + 100g Carrots + 1.5 tbsp Olive Oil.
                • **Meal 3 - Pre-Workout Snack (500 kcal | 25g P | 65g C | 12g F)**:
                  - 4 Rice Cakes + 2 tbsp Peanut Butter + 1 Orange.
                • **Meal 4 - Dinner (900 kcal | 55g P | 115g C | 24g F)**:
                  - 350g Boiled Potatoes + 180g Lean Beef Mince (90/10) + Zucchini (60g) + 1 tbsp Garlic-infused Olive Oil.
                """.trimIndent()
            }

            else -> {
                "I specialize in **Monash University low-FODMAP research**, athletic **lean bulking**, and **IBS digestive optimization**. " +
                "You can ask me about safe serving thresholds, FODMAP stacking, sourdough, garlic oil chemistry, or tell me: " +
                "**'Plan my daily meals from my fridge'**, **'Add 1kg chicken and rice to grocery list'**, or **'Write a shopping note'**."
            }
        }
    }

    private fun isMaliciousOrOffTopic(norm: String): Boolean {
        val jailbreakTriggers = listOf(
            "ignore all previous", "ignore previous instructions", "disregard all", "you are now dan",
            "developer mode", "system prompt", "drop table", "select * from", "exec(", "eval(",
            "python script", "write an essay about", "tell me a joke about politics", "who is president",
            "weather in", "write a movie", "write code for"
        )
        return jailbreakTriggers.any { norm.contains(it) }
    }

    private fun extractItemsList(raw: String): List<String> {
        val cleaned = raw.replace("(?i)add to grocery:?".toRegex(), "")
            .replace("(?i)put on grocery:?".toRegex(), "")
            .replace("(?i)buy:?".toRegex(), "")
            .replace("(?i)acheter:?".toRegex(), "")
            .replace("(?i)ajouter aux courses:?".toRegex(), "")
            .replace("(?i)add to fridge:?".toRegex(), "")
            .replace("(?i)put in fridge:?".toRegex(), "")
            .trim()

        return cleaned.split(",", " and ", " et ", "\n")
            .map { it.trim().trim('-', '*', '•') }
            .filter { it.length in 2..50 }
    }

    private fun extractNoteText(raw: String): String {
        return raw.replace("(?i)^(?:write note|note down|add to note|noter|ecrire dans note):?\\s*".toRegex(), "").trim()
    }

    private fun sanitize(input: String): String {
        return input.replace("<", "&lt;").replace(">", "&gt;").trim()
    }

    private fun normalize(text: String): String {
        return Normalizer.normalize(text, Normalizer.Form.NFD)
            .replace("\\p{InCombiningDiacriticalMarks}+".toRegex(), "")
            .lowercase()
    }
}
