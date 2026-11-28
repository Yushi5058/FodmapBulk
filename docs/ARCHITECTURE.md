# FodmapBulk — Architecture

Local-first Android app (Kotlin + Jetpack Compose) for low-FODMAP lean bulking. All core features work offline; no GMS or Firebase dependencies.

## Navigation

Bottom bar: **Coach** (chat), **Plan** (day planner), **Kitchen** (shopping + pantry), **Database** (scanner), **Progress** (weight & nutrition charts), **Profile** (read-only summary with Edit). Budget is a top-bar shortcut. Hub's legacy tabs are Coach / Budget / Profile.

## Layers

- `data/local` — Room v5 database (`AppDatabase`) + DAOs for foods, products, plans, meals, groceries, weight, budget, settings.
- `data/repository` — meal planning, grocery generation, product lookup, progress stats, AI provider config and reply parsing.
- `data/remote` — optional Open Food Facts v2 lookup and Ollama/Grok/custom chat clients; failures fall back to local data/coach.
- `domain/engine` — FODMAP classification, portion/stacking math, OCR parsers, local coach logic.
- `ui/*` — Compose screens + ViewModels exposing `StateFlow<UiState>` collected with `collectAsState()`.
- `ui/theme` — dark-by-default teal/gray Material 3 palette; dynamic colors disabled.

## Room v5

Tables: `foods`, `local_products`, `meal_logs`, `day_plan_meals`, `fridge_items`, `grocery_items`, `weight_entries`, `budget_expenses`, `user_settings`.

Migration `4 → 5` creates `weight_entries` and drops the retired `grocery_notes` table. Notes UI/DAO references are gone; pantry items keep their optional per-item `notes` field.

## Local-first behavior

- `foods` and Moroccan staples seed from bundled assets on first open; settings seed once.
- Barcode/OCR recognition runs on-device. Network is optional enhancement only, never required.
- Profile writes are single Room transactions; Progress owns weight history, Profile offers only a compact weight update.

## Branding

Extracted brand assets: `logo_square.jpg`, `banner.jpg`, `app_icon.jpg` in `app/src/main/assets/logo/`. Launcher icons are in `res/mipmap-*/` and `res/drawable-nodpi/ic_launcher_foreground.png`. See `docs/STRUCTURE.md` for file layout and `docs/MOTIVATION.md` for the personal story behind the app. AI provider setup is in `docs/GROK_AI.md`.
