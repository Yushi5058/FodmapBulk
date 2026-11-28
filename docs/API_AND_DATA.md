# API and Data

## Local first

Room v5 is the source of truth. Every core screen (Coach, Plan, Kitchen, Database, Progress, Profile) works offline. Remote lookups are optional; failed requests fall back to seeded local data. No GMS or Firebase.

## Open Food Facts v2 (optional)

`GET https://world.openfoodfacts.org/api/v2/product/{barcode}.json` with `User-Agent: FodmapBulkApp - Android - Version 1.0`. Parsed with Moshi; ingredients are classified by the local FODMAP engine. Unknown barcodes open a local product creation dialog.

## AI coach endpoints (optional)

Default provider is free Ollama: `POST http://<host>:11434/v1/chat/completions` with `messages`, `temperature = 0.2`, `max_tokens = 700`, `response_format = {"type":"json_object"}`. No key needed. xAI uses `POST https://api.x.ai/v1/responses` with `Authorization: Bearer <key>`. Custom providers use the chat-completions shape. Base URL/model/provider can be set in `local.properties` or the in-app provider dialog; runtime config stays in app-private `SharedPreferences`.

Only a compact context is sent: sanitized message, last 8 turns, profile targets, today's totals, pantry items, and up to 40 green database foods. Reply is parsed into `reply` + structured `actions`; local guardrails decide whether any action is written. No config, failed request, or unsafe reply → offline coach. Full setup: `docs/GROK_AI.md`.

## Room v5 schema

| Table | Purpose |
| :--- | :--- |
| `foods` | 140+ Monash-calibrated whole foods with green/amber gram limits and macros per 100g. |
| `local_products` | Moroccan/imported barcode catalog plus user-added products. |
| `meal_logs` | Date-based meal entries: macros, stacking load, FODMAP risk, tomorrow-plan flag. |
| `day_plan_meals` | Scheduled meals used by Plan and by Kitchen's tomorrow aggregation. |
| `fridge_items` | Pantry inventory (name, grams, category, risk, optional per-item notes). |
| `grocery_items` | Shopping list: category, grams, estimated MAD price, bought flag, risk tag. |
| `weight_entries` | Date-keyed bodyweight history with optional note; backs Progress charts. |
| `budget_expenses` | Expense amount, category, currency, timestamp. |
| `user_settings` | Profile metrics, TDEE target, meal count, theme, units, currency, alerts. |

`MIGRATION_4_5` creates `weight_entries` and drops `grocery_notes`. There is no markdown notes editor; v1 keeps only per-item pantry notes.

Profile writes use one DAO insert per save to avoid stale-settings races. Compact weight updates reuse the same profile method with current settings values.
