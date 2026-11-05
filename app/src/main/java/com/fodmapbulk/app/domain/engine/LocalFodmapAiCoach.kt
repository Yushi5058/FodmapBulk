package com.fodmapbulk.app.domain.engine

import java.text.Normalizer

data class ChatMessage(
    val id: Long = System.currentTimeMillis(),
    val sender: MessageSender,
    val text: String,
    val timestamp: Long = System.currentTimeMillis()
)

enum class MessageSender {
    USER,
    AI_COACH
}

object LocalFodmapAiCoach {

    fun ask(userPrompt: String): String {
        val prompt = normalize(userPrompt)

        return when {
            // Greetings
            containsAny(prompt, "salam", "bonjour", "hello", "hi", "salut", "hey") && prompt.length < 25 -> {
                "Salam! I am your offline Low-FODMAP Bulking Coach. I specialize in helping you hit 2,800 - 3,500 kcal for lean muscle building without triggering IBS or bloating. Ask me about Moroccan foods, meal plans, Ebly, spices, or bulking swaps!"
            }

            // Croquants anis / Moroccan sweets
            containsAny(prompt, "croquant", "anis", "anise", "fekkas", "kaab") -> {
                """
                **Croquants aux graines d'anis (Fekkas)**:
                • **FODMAP Status**: AMBER / Caution (Portion-dependent).
                • **Key Triggers**:
                  1. Farine de blé (wheat flour): high in Fructans / GOS in standard portions.
                  2. Graines d'anis (aniseed): contains fructans at doses above 1 tablespoon.
                • **Bulking Recommendation**:
                  Keep your portion to **25g - 30g max** (about 1-2 small croquants) with a meal. 
                  Do not combine with other amber foods (like oats or Ebly) in the same 3-hour window to avoid stacking.
                """.trimIndent()
            }

            // Ebly / Blé à poêler
            containsAny(prompt, "ebly", "ble dur", "durum wheat") -> {
                """
                **Ebly (Blé dur précuit à poêler)**:
                • **FODMAP Status**: AMBER (Portion-dependent).
                • **Safe Serving**:
                  - Green limit: **40g - 45g dry** (approx. 90g - 100g cooked).
                  - High risk: > 120g cooked (fructan overload).
                • **Lean Bulking Strategy**:
                  If you need 150g+ of carbs in a meal, pair a small portion of Ebly (45g) with an unlimited green carb like **White Jasmine or Basmati rice** or **Potatoes**.
                """.trimIndent()
            }

            // Coffee / Café VIP
            containsAny(prompt, "cafe", "coffee", "vip", "grains") -> {
                """
                **Café VIP en grains / Pure Coffee**:
                • **FODMAP Status**: GREEN (Naturally FODMAP-free).
                • **Notes**:
                  Black coffee contains 0 FODMAPs. It is an excellent pre-workout energy booster for bulking.
                  *Caution*: Excess caffeine can speed up gut motility in sensitive IBS individuals. Stick to 1-2 cups per day and avoid drinking on an empty stomach.
                """.trimIndent()
            }

            // Moroccan Tagine / Cooking tips
            containsAny(prompt, "tagine", "tajine", "maroc", "morocc", "chermoula", "harira", "couscous") -> {
                """
                **Low-FODMAP Moroccan Cooking Guide**:
                1. **Garlic & Onion Replacement**:
                   - Use **Garlic-infused olive oil** (Zit Zitoun infused with garlic cloves, then strained). Allicin and fructans are water-soluble, NOT oil-soluble! You get the aroma with 0 FODMAPs.
                   - Use the **dark green tops of spring onions** (Ciboule/Ciboulette).
                2. **Safe Moroccan Spices**:
                   - Cumin (Kamoun), Curcuma (Turmeric), Ginger (Sknjbir), Paprika (Tahmira), Cinnamon (Karfa), Saffron (Zaafrane beldi).
                3. **Couscous Swap**:
                   - Standard wheat couscous is high in fructans. Swap with **Couscous de maïs (Corn couscous)** or **Couscous de riz**, or limit standard couscous to 60g cooked.
                4. **Harira Adjustment**:
                   - Replace wheat flour thickener (Tadwira) with rice flour or cornstarch. Limit rinsed canned chickpeas to 40g and omit lentils.
                """.trimIndent()
            }

            // 3000 kcal lean bulk plan
            containsAny(prompt, "3000", "3500", "bulk", "plan", "lean bulk", "regime", "calorie", "prise de masse") -> {
                """
                **Sample 3,000 kcal Low-FODMAP Lean Bulk Day**:

                • **Meal 1 - Breakfast (750 kcal, 40g P)**:
                  - 50g Rolled Oats (cooked in water or lactose-free milk)
                  - 30g Whey Protein Isolate (WPI 90+)
                  - 1 Firm Banana (semi-ripe)
                  - 30g Pure Peanut Butter + 1 tbsp Chia seeds

                • **Meal 2 - Lunch (850 kcal, 55g P)**:
                  - 150g White Jasmine Rice (dry weight ~ 350g cooked)
                  - 180g Chicken Breast (seasoned with cumin, paprika, olive oil)
                  - 100g Steamed Carrots & Cucumber slices
                  - 1.5 tbsp Extra Virgin Olive Oil

                • **Meal 3 - Pre-Workout Snack (450 kcal, 25g P)**:
                  - 200g Lactose-free Greek Yogurt
                  - 30g Rice cakes with 1 tsp honey or maple syrup
                  - 1 Espresso (Café VIP grains)

                • **Meal 4 - Post-Workout Dinner (950 kcal, 60g P)**:
                  - 300g Boiled Potatoes or 130g Jasmine Rice
                  - 200g Lean Ground Beef or Salmon Fillet
                  - 75g Broccoli florets (safe green portion)
                  - 2 tbsp Extra Virgin Olive Oil (drizzled post-cooking)

                *Total: ~3,000 kcal | 180g Protein | 380g Carbs | 85g Fat | FODMAP Stacking Score: < 1.0!*
                """.trimIndent()
            }

            // Stacking
            containsAny(prompt, "stack", "stacking", "cumul", "overlap") -> {
                """
                **Understanding FODMAP Stacking**:
                • Stacking happens when multiple **AMBER (caution)** foods from the same subgroup (e.g. Fructans or GOS) are consumed together within 3-4 hours.
                • **Example of a Stacking Trap**:
                  - 50g Oats (Amber fructan limit) +
                  - 1 cup Almond milk (Amber GOS limit) +
                  - 1 ripe banana (Amber fructan)
                  *Result: Your digestive system experiences a RED load!*
                • **Golden Rule for Bulking**:
                  Combine **1 Amber food max** with **Unlimited Green foods** (white rice, chicken, eggs, potatoes, olive oil, cucumbers, carrots).
                """.trimIndent()
            }

            // Protein & Supplements
            containsAny(prompt, "protein", "whey", "isolate", "creatine", "supplement") -> {
                """
                **Safe Bulking Supplements for IBS**:
                1. **Whey Protein Isolate (WPI)**:
                   - Look for 90%+ purity. Lactose is filtered out during microfiltration.
                   - Avoid Whey Concentrate (WPC) which retains lactose.
                2. **Creatine Monohydrate**:
                   - 100% Low-FODMAP. Take 3-5g daily. Dissolve in warm water to avoid osmotic diarrhea.
                3. **Peanut Butter**:
                   - Check ingredients: only roasted peanuts and salt. Avoid brands with molasses or high-fructose corn syrup. Max 32g (2 tbsp) per meal.
                """.trimIndent()
            }

            // Garlic / Onion
            containsAny(prompt, "garlic", "ail", "onion", "oignon", "shallot", "echalote") -> {
                """
                **Garlic & Onion Alert**:
                • Garlic and onion contain concentrated **Fructans**. They are among the most potent IBS triggers even in micro-doses.
                • **Crucial Trick**:
                  Fructans are soluble in water, but **insoluble in oil**.
                  Heat olive oil in a pan, toss in crushed garlic cloves for 3-5 minutes, then **discard the cloves**. The oil keeps the authentic garlic flavor without the fructan sugars!
                """.trimIndent()
            }

            // General / Default fallback
            else -> {
                """
                **Low-FODMAP Bulking Advice**:
                For a successful lean bulk without gut distress:
                1. Build meals around **unlimited green carbs**: White rice, potatoes, quinoa.
                2. Base your proteins on **pure meats & eggs**: Chicken breast, beef, canned tuna in water, eggs, and whey isolate.
                3. Use **olive oil & peanut butter** (<=32g) to hit high calorie targets without bloating.
                4. Space meals by 3 to 4 hours to let your small intestine clear previous FODMAP loads.
                
                You can ask me specifically:
                - *"Is Ebly safe for bulking?"*
                - *"Can I eat Croquants anis?"*
                - *"3000 kcal day plan"*
                - *"Moroccan Low-FODMAP Tagine recipe"*
                """.trimIndent()
            }
        }
    }

    private fun containsAny(text: String, vararg keywords: String): Boolean {
        return keywords.any { text.contains(it) }
    }

    private fun normalize(input: String): String {
        val decomposed = Normalizer.normalize(input, Normalizer.Form.NFD)
        return decomposed.replace("\\p{Mn}+".toRegex(), "")
            .lowercase()
            .trim()
    }
}
