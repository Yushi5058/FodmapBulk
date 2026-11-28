# FodmapBulk — Coach Specification

Coach is the conversation surface in the **Coach** tab. Core answers are deterministic and 100% local. Optional cloud replies (free Ollama by default, xAI/custom available) pass through the same guardrails and can only propose actions the app validates and executes locally. Setup: `docs/GROK_AI.md`.

## 1. Engine

- Pattern matching + regex trigger detection over the bundled Monash-style dictionary.
- Portion math and FODMAP stacking computed by `PortionCalculator` / `FodmapRuleEngine`.
- `AiSafetyGuard` rejects prompt injection, off-topic requests, medical diagnosis/dosage, and emergency advice before any network call and again after a cloud reply.
- When the provider is unconfigured, unavailable, rate-limited, or unsafe, `AssistantBrain` falls back to the local rule engine with a short notice.
- Legacy local assistant (`ui/assistant`) remains non-active; its old note action is a safe no-op now that `grocery_notes` is dropped in Room v5.

## 2. Tool registry

- `queryFoodDatabase` — searches `foods` (English/French names) for limits and macros.
- `queryOpenFoodFacts` — optional barcode enrichment; falls back to `local_products` offline.
- `queryDailyProgress` — reads `meal_logs` and `user_settings` for calories/macros and stacking load.
- `generateDayAheadGrocery` — aggregates tomorrow's `day_plan_meals` into categorized `grocery_items` shown in **Kitchen**.
- `addGroceryItem` / `addFridgeItem` — write to Shopping / Pantry with dedupe and FODMAP risk tags.
- `queryFridge` / `buildPlanFromFridge` — pantry-only planning; no ghost ingredients.
- `logMealDirectly` / `updateRemainingMealsForToday` — write logs and rebalance remaining Plan slots.

## 3. Cloud action contract

Reply JSON: `{"reply":"...","actions":[...]}`. Accepted action types: `ADD_GROCERY`, `ADD_FRIDGE`, `ADD_MEAL`, `LOG_MEAL`, `REPLACE_PLAN`. Fields: `name`/`foodName`, `grams`, `mealType`, `date`, `category`, `quantity`. App-side validation rejects unknown foods, high-FODMAP items, non-pantry ingredients for pantry requests, and malformed fields before any Room write.

## 4. Interactive cards

- `FoodSafetyVerdict`: risk badge (green/amber/red), trigger subgroup, safe grams, rationale, stacking warning.
- `MealLoggingPayload`: one-tap logging into `meal_logs` / `day_plan_meals`.
- `MacroTrackingPayload`: calories and macros consumed vs Profile target.

## 5. Guardrails

- No support for raw garlic/onion, inulin, HFCS, polyols, or lactose during Phase 1 elimination.
- Supplements are never assumed available unless present in pantry inventory or explicitly confirmed.
- Local context sent to any provider is capped and sanitized; no full DB dump, no weight history, no secrets.
- All persistence stays on-device via Room/SharedPreferences; no GMS or Firebase dependency.
