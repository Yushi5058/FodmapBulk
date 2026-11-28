# FodmapBulk — Structure

## Top level

- `app/src/main/java/com/fodmapbulk/app/` — application source.
- `app/src/main/assets/initial_foods.json` — seed food database.
- `app/src/main/assets/logo/` — `logo_square.jpg`, `banner.jpg`, `app_icon.jpg`, extracted from the generated composite; launcher art is under `app/src/main/res/`.
- `docs/` — architecture, data, rules, coach spec, overview, motivation, AI provider and LAN setup guides.
- `README.md` — concise user-facing overview.

## Source map

```text
app/
├── data/
│   ├── local/      Room v5 entities, DAOs, migrations (weight_entries added, grocery_notes dropped)
│   ├── remote/     Open Food Facts + Ollama/Grok/custom chat clients
│   └── repository/ Local-first coordinators for plans, groceries, products, foods, progress, AI config
├── domain/
│   ├── assistant/  Coach messages, verdict/card payloads
│   ├── engine/     FODMAP rules, portions, OCR parsers, local coach logic
│   └── model/      Risk enums and analysis results
└── ui/
    ├── chat/       Coach conversation
    ├── planner/    Plan
    ├── grocery/    Kitchen (Shopping / Pantry tabs)
    ├── scanner/    Database (barcode + OCR)
    ├── progress/   Weight and nutrition charts
    ├── settings/   Profile (read-only + Edit mode)
    ├── budget/     Budget shortcut screen
    ├── hub/        Legacy Coach / Budget / Profile tabs
    ├── navigation/ Screen route + title definitions
    ├── components/ Shared UI (markdown renderer, etc.)
    └── theme/      Dark-by-default teal/gray Material 3 theme
```

## Conventions

- ViewModels expose `StateFlow`; screens collect with `collectAsState()`.
- Sections are named by what the user sees: Coach, Plan, Kitchen, Database, Progress, Profile.
- No new dependencies, GMS, or Firebase. Room remains local-first.
