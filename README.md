# FodmapBulk

Offline-first Android app for FODMAP-aware athletic lean bulking. Built for HMS devices (e.g. Huawei Nova 11i) with **zero Google Play Services / Firebase dependencies**.

## Motivation

The creator has IBS. FodmapBulk was built to plan low-FODMAP meals effortlessly, without the constant mental effort of checking ingredients and portions by hand. It combines a Monash-style database, MyFitnessPal-style logging, and MacroFactor-style adaptive tracking in one local-first app.

## Features

1. **Database — Barcode Scanner & Smart OCR**
   - In-process ZXing barcode scanning with orientation awareness; no GMS.
   - Offline Moroccan/imported product catalog (Croquants anis, Ebly, Couscous Dari, Raibi Jamila, Zit Zitoun, etc.).
   - Label OCR trigger detection and nutrition-table extraction; unknown products can be created locally.
2. **Database — 140+ Food Directory & Precision Scale**
   - Monash-style traffic-light limits (Green / Amber / Red) with safe gram cutoffs.
   - Category and risk filters; 0–1000g portion slider with live macros and stacking load.
   - One-tap logging to Plan, Kitchen shopping, or Pantry.
3. **Plan & Progress — Macro / Calorie Tracking**
   - Calories vs target gauge, protein/carbs/fat bars, and daily FODMAP stacking meter.
   - Weight and nutrition charts backed by Room `weight_entries`; Progress owns the full weight history.
4. **Plan — Pantry-Driven Day Planner**
   - Builds meals strictly from pantry inventory; no ghost ingredients.
   - TDEE-based distribution across 3–6 meals, plus meal-spacing and digestion habit tracking.
5. **Profile — Read-Only by Default**
   - Your Profile shows BMR, TDEE, target calories, and macro split without accidental edits.
   - Tap **Edit** to change metrics, goal, theme, currency, units, and alerts; **Save** persists, **Cancel** reverts.
   - Compact weight quick entry; full history and charts stay in Progress.
6. **Coach — Local Assistant & Task Automation**
   - 100% offline low-FODMAP knowledge base and clinical guardrails.
   - On-device actions: generate Plan meals from Pantry, populate Kitchen shopping, add pantry items.
   - Optional AI coach: free Ollama/gpt-oss by default, xAI/custom optional; offline fallback always.
7. **Kitchen — Shopping & Pantry**
   - Shopping checklist with estimated MAD prices and traffic-light FODMAP tags.
   - Checking an item moves it into your Pantry.
8. **Budget** — Daily/weekly/monthly spending in MAD with category tags.
9. **UI — Dark by Default**
   - Minimal radiant palette: teal primary, neutral gray secondary/outline, dark surfaces.
   - Smaller navigation icons for six destinations: Coach, Plan, Kitchen, Database, Progress, Profile.
   - Brand assets in `app/src/main/assets/logo/` (`logo_square.jpg`, `banner.jpg`, `app_icon.jpg`); launcher icon is wired for API 24+.
   - Weight/progress charts and day/week/month summaries on Progress.

## Compatibility & Local-First Guarantees

- Strictly **0** `com.google.android.gms` or Firebase dependencies.
- Room v5: adds `weight_entries`, drops retired `grocery_notes`; data and OCR stay on-device.
- Optional Open Food Facts queries fall back to the local catalog when offline.

## Docs

- `docs/OVERVIEW.md` — what the app does.
- `docs/STRUCTURE.md` — file layout.
- `docs/MOTIVATION.md` — why it exists.
- `docs/ARCHITECTURE.md`, `docs/API_AND_DATA.md`, `docs/FODMAP_RULES.md`, `docs/ASSISTANT_SPEC.md` — implementation detail.
- `docs/GROK_AI.md` — Ollama, xAI, and custom provider setup; guardrails and privacy.
- `docs/LOCAL_AI_LAN.md` — bind Ollama to LAN and connect phone/emulator.

## Building & Testing

```bash
./gradlew :app:assembleDebug
./gradlew :app:testDebugUnitTest
```
Generated debug APK: `app/build/outputs/apk/debug/app-debug.apk`.
