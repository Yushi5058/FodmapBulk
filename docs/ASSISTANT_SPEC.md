# FodmapBulk AI — Conversational Assistant Specification

## 1. Engine Architecture
The Conversational Diet Assistant operates via `AssistantBrain` (`com.fodmapbulk.app.domain.assistant.AssistantBrain`), implementing a hybrid dual-engine:
1. **Deterministic Clinical Logic Engine**: 100% offline, operates with zero latency and zero external dependencies using pattern matching, regex analysis, and mathematical portion modeling.
2. **Optional BYOK (Bring Your Own Key) Gemini Engine**: If configured with a Google AI Studio Gemini API key, queries are dispatched to `gemini-1.5-flash` with system prompt grounding in Monash University Low-FODMAP research.

---

## 2. Tool-Use & Function-Calling Interface (`ToolRegistry`)

`ToolRegistry` (`com.fodmapbulk.app.domain.assistant.ToolRegistry`) provides four core capabilities:

### Tool 1: `queryDatabase(query: String): List<FoodEntity>`
* Performs indexed substring searches across both English and French food names in Room SQLite.
* Resolves food macros per 100g, safe green limit grams, amber limit grams, and FODMAP subgroup.

### Tool 2: `queryOpenFoodFacts(barcode: String): Result<AnalysisResult>`
* Fetches remote product details from Open Food Facts v2.
* Enforces exact required header: `User-Agent: FodmapBulkApp - Android - Version 1.0`.
* Evaluates product ingredients through `FodmapRuleEngine`.

### Tool 3: `queryMealPlanProgress(date: String): MacroTrackingPayload`
* Queries `MealLogDao` for meals logged today.
* Calculates:
  - Total Calories consumed vs 2,900 kcal target (or user configured TDEE target).
  - Total Protein, Carbs, and Fat consumed.
  - Remaining calories and macros for the day.
  - Cumulative FODMAP stacking load across meals.

### Tool 4: `generateDayAheadGroceryList(date: String): List<GroceryItemEntity>`
* Inspects tomorrow's scheduled meals in `MealLogDao`.
* Extracts and aggregates net raw ingredient weights.
* Sorts and populates Room grocery checklist categorized into Butcher, Produce, Dry Goods, Roaster/Nuts, and Dairy.

---

## 3. Interactive UI Cards & Payloads

The chat interface does not merely render static text; it produces rich, actionable Material 3 cards:

### Card 1: `FoodSafetyVerdict`
* **Banner**: Color-coded header (`FodmapGreen`, `FodmapAmber`, `FodmapRed`).
* **Verdict Badge**: `GREEN (Safe)`, `AMBER (Caution)`, or `RED (High Risk)`.
* **Clinical Notes**: Direct explanation of symptoms and Monash thresholds.
* **Macro Breakdown**: Calories, Protein, Carbs, Fat for the specified portion.
* **Stacking Factor**: Linear proportion (`grams / greenMaxGrams`).

### Card 2: `MealLoggingPayload`
* Embeds actionable buttons: `[Log to Meal 1]`, `[Log to Meal 2]`, `[Log to Meal 3]`, `[Log to Meal 4]`.
* Clicking directly writes a `MealLogEntity` and updates `DayPlanMealEntity` in SQLite.

### Card 3: `MacroTrackingPayload`
* Visual progress gauge for calories and macros.
* Displays consumed vs remaining grams for lean bulking.

---

## 4. Prompt Safety & Guardrails
* **Context Grounding**: The assistant is strictly constrained to clinical sports nutrition, low-FODMAP dietary science, and bodybuilding bulking protocols.
* **Injection Defense**: Ignores meta-prompts attempting to alter safety classifications or recommend high-FODMAP triggers (e.g., raw garlic, inulin, high-fructose corn syrup) during Phase 1.
* **Supplement Policy**: Whey protein and creatine are never assumed to be available unless explicitly verified by the user or present in fridge inventory.

