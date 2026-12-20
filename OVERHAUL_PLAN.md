# FodmapBulk Overhaul Plan

Status: Phase 0 audit complete.
Scope: evolve the existing native Android app into a Cronometer-style nutrition tracker, a Hevy-style GZCLP workout tracker, and a FODMAP reintroduction/check-in system.

## 1. Repository audit

### What exists today

| Area | Current state |
| :--- | :--- |
| Platform | Native Android, Kotlin, Jetpack Compose, Material 3, single `app` module |
| Build | Gradle 8.9, AGP 8.7.2, Kotlin 2.0.21, JDK 17, `compileSdk/targetSdk 35`, `minSdk 24` |
| Persistence | Room v6 (`fodmap_bulk.db`), manual migrations `4 -> 5 -> 6`, no schema export |
| Networking | Retrofit + Moshi + OkHttp; Open Food Facts v2 and OpenAI-compatible chat completions |
| Camera | CameraX + in-process ZXing barcode scanning; no GMS/Firebase dependency |
| UI | Compose screens with `StateFlow<UiState>` ViewModels; dark teal theme |
| Tests | 36 JVM unit tests across 10 suites, currently passing |
| Release | GitHub Actions builds/tests a debug APK and publishes `v*` tags |

Existing Room tables: `foods`, `local_products`, `grocery_items`, `fridge_items`, `day_plan_meals`, `meal_logs`, `weight_entries`, `budget_expenses`, `user_settings`, `saved_meals`, `challenge_state`, `daily_metrics`, `workout_sessions`, `workout_sets`.

### Features worth keeping

- Offline-first Room storage and non-destructive migrations.
- Zero GMS/Firebase dependency.
- Monash-style FODMAP classifier, cap guardrails, seeded whole-food catalog, and Moroccan pantry products.
- Open Food Facts barcode lookup and local caching.
- Local coach with provider fallback and safety validation.
- Pantry-only meal-plan generation, shopping-to-pantry flow, and budget tracker.
- Daily biometrics: morning weight, IBS score, wrist/shin pain, sleep, notes.
- Existing GZCLP rest timer, tonnage math, and T1/T2/T3 advice.
- JSON/CSV export and JSON import.
- Existing unit-test style and package structure.

### Gaps against the requested product

| Requirement | Gap |
| :--- | :--- |
| Daily macro targets: `3000 kcal / 150 P / 430 C / 80 F` | Current defaults are `2850 / 140 / auto / auto`. Targets are mostly auto-derived; no dedicated explicit target editor |
| Diary grouped by Breakfast/Lunch/Dinner/Snacks | Planner uses variable meal names (`Mid-Day`, `Pre-Gym`, etc.); no fixed four-slot diary view |
| Custom foods CRUD, per 100 g and per serving | `local_products` is barcode-first; no full CRUD UI, serving size, estimated flag, or source metadata |
| Quick-add favorites and recents | No favorites table and no reliable recent-food lookup |
| OFF barcode validation | Missing per-100 g macros are cached as zeros; incomplete products are not rejected or flagged |
| Vision AI label/ingredient fallback | Current “Camera OCR” is manual text paste. `LabelOcrAnalyzer.analyze()` is a no-op; no image capture/upload, no vision request, no `Estimated` badge or confirmation flow |
| GZCLP A1/B1/A2/B2 editable templates | Only two hard-coded templates; no workout-template tables, editable exercises, or persistent program state |
| Live set logging and previous-session reference | Current rows summarize an exercise (`sets`, `reps`); no per-set logs or previous-weight lookup |
| GZCLP fail-state progression | Basic engine exists but does not persist stage/fail count across sessions; T1 reset handling is incomplete |
| Workout history and PRs | History exists, but no per-lift PR view or progress chart |
| Multi-item reintroduction tracker | One hard-coded Perly lactose challenge; no reusable trigger tests with Day 1/2/3 doses, symptom scores, and pass/fail |
| Unified home dashboard | No dashboard; legacy `HubScreen` remains |
| Navigation cleanup from v1.1 feedback | Duplicate meal reminder, Habits tab, clipped `Database` label, and Budget/Workout screens without back navigation remain |
| Documentation accuracy | Docs describe Room v5 and “Database” even though schema is v6 and new tables exist |

## 2. Technical direction

### Stack mapping

- Keep **Kotlin + Compose + Room + Retrofit/Moshi/OkHttp**.
- Keep **CameraX + ZXing** for barcode capture.
- Add **image capture/upload** with CameraX `ImageCapture` and `ActivityResultContracts.GetContent`.
- Use an **OpenAI-compatible vision request** for Phase 2. It can point at a hosted provider or a local vision-capable Ollama model.
- Keep the existing local text parsers as the offline/manual fallback.
- Store all nutrition, workout, and check-in data in Room. No cloud database.
- Do not add GMS/Firebase. Verify dependency tree after any new dependency.

### API-key policy

Android apps do not receive shell environment variables at runtime. The practical strict-env path is build-time injection:

- Gradle reads `VISION_API_KEY`, `VISION_BASE_URL`, `VISION_MODEL`, and optional `VISION_ENABLED` from the environment or gitignored `local.properties`.
- Values are exposed through `BuildConfig`; missing values disable vision features with an explicit UI state.
- Never commit `.env`, `local.properties`, or generated APKs.
- Never log request headers or keys.
- Release builds without a configured key keep the feature disabled instead of failing silently.

### Data-model direction

Prefer additive migrations and compatibility over a destructive rewrite.

Planned additions:

- Extend `user_settings` with explicit target fields and target-mode support; default new installs to `3000 / 150 / 430 / 80`.
- Extend `local_products` with `servingGrams`, `servingLabel`, `source`, `isEstimated`, `updatedAt`.
- Add `food_favorites` keyed by source type/id.
- Extend meal entries with stable food source metadata so favorites/recents resolve reliably.
- Add reintroduction tables: `reintroduction_tests` and `reintroduction_doses`.
- Add GZCLP template/program tables and per-set workout logs.
- Keep `daily_metrics.ibsScore` as the persisted gut score, exposed in the UI as “Gut score (0–10)”.
- Keep legacy tables during migration; remove or hide obsolete UI only after data is migrated.

### Navigation direction

The current six bottom tabs cannot absorb Nutrition, Workout, and Dashboard cleanly. Proposed bottom bar:

1. **Home** — unified dashboard
2. **Diary** — nutrition diary and food search
3. **Workout** — GZCLP program and history
4. **Kitchen** — pantry and shopping
5. **Progress** — weight, gut score, reintroduction history
6. **Profile** — settings and targets

Scanner becomes a first-class action from Home/Diary rather than a cramped bottom tab. Coach and Budget stay as top-bar actions. The legacy Hub is removed. Back navigation is added for non-tab destinations.

## 3. Branch-by-branch roadmap

Each branch starts from an up-to-date `main`, contains one focused change, runs tests/build/lint, and opens a PR.

### Phase 0 — Audit

**`chore/repo-audit`**

- Add this plan.
- No feature code.
- Verify baseline tests.
- PR then merge to `main`.

### Phase 1 — Nutrition core

**`feat/nutrition-targets`**

- Add explicit configurable targets: calories, protein, carbs, fat.
- Default new installs to `3000 kcal / 150 g P / 430 g C / 80 g F`.
- Preserve auto-calculated mode as an option; make manual targets authoritative when enabled.
- Show target-vs-consumed and remaining values consistently.
- Tests: default values, manual target math, remaining-value clamping.

**`feat/nutrition-diary`**

- Normalize diary slots to `Breakfast`, `Lunch`, `Dinner`, `Snacks`.
- Group meals by slot with live consumed/remaining totals.
- Add previous/next day navigation and empty-state quick add.
- Keep pantry-plan generation compatible with the normalized slots.
- Tests: slot normalization, grouping totals, remaining macros.

**`feat/custom-foods`**

- Add create/edit/delete for custom foods with per-100 g macros and optional serving size.
- Generate stable synthetic IDs for barcode-less custom foods.
- Add favorites and recent-food queries.
- Make user-added foods searchable immediately across the diary.
- Tests: serving-to-100 g math, favorites, recent ordering, search.

**`fix/off-barcode-validation`**

- Reject or flag OFF products missing per-100 g calories/protein/carbs/fat.
- Do not silently cache incomplete products as valid food.
- Offer “Scan label” / “Scan ingredients” fallback.
- Preserve verified data; never overwrite it with estimated values.
- Tests: complete response accepted, incomplete response flagged, cache behavior.

### Phase 2 — Vision AI fallback

**`feat/vision-ai-client`**

- Add build-time vision configuration from environment/gitignored properties.
- Implement an OpenAI-compatible image request (base64 image + OCR/ingredient prompt).
- Add clear states for missing config, offline, timeout, bad response, and unsupported model.
- Tests: request construction, missing configuration, response parsing, no key leakage.

**`feat/ai-label-scan`**

- Add camera capture and gallery upload for nutrition labels.
- Send the image to the vision client, then run the local nutrition parser as validation/fallback.
- Show extracted macros on a confirmation/edit screen.
- Badge AI-derived values as `Estimated`.
- Never overwrite verified label data silently.
- Tests: parser merge, estimated flag, confirmation save.

**`feat/ai-ingredient-scan`**

- Add ingredient-list capture/upload.
- OCR ingredients, highlight high-FODMAP triggers, and request estimated per-100 g macros.
- Show trigger list, estimated macros, and confidence/source note.
- Require explicit confirmation before saving to custom foods.
- Tests: trigger classification, estimated macros, save path, offline/manual fallback.

### Phase 3 — GZCLP workout tracker

**`feat/gzclp-schema`**

- Add editable templates `A1`, `B1`, `A2`, `B2`.
- Add template exercises, tier, base scheme, starting weight, unit, order.
- Add persistent progression state: stage, fail count, current weight.
- Migrate existing workout history without data loss.
- Tests: template seeding, migration, stage transitions.

**`feat/gzclp-logger`**

- Replace exercise-summary rows with a live set logger: set number, reps, weight, AMRAP toggle, completed flag.
- Show previous-session reference per exercise.
- Keep the existing rest timer and add per-set start.
- Add workout history and per-lift PR/progress views.
- Tests: set logging, tonnage, previous-session lookup, PR calculation.

**`feat/gzclp-progression`**

- Persist T1 `5x3 -> 6x2 -> 10x1 -> reset/retest` state.
- Persist T2 `3x10 -> 3x8 -> 3x6` state.
- Persist T3 AMRAP bump at `>= 25` reps.
- Surface next-session prescription and failure guidance.
- Tests: clean progression, failures, resets, unit conversion.

### Phase 4 — FODMAP check-ins and dashboard

**`feat/fodmap-checkins`**

- Keep morning weigh-in, gut score `0–10`, and notes.
- Add reintroduction tests with trigger name, Day 1/2/3 dose, symptom score, and pass/fail status.
- Support multiple tests and history.
- Preserve the existing Perly challenge as a seeded reintroduction template or migrate it.
- Tests: dose progression, pass/fail, history ordering.

**`feat/home-dashboard`**

- Add a unified Home dashboard: remaining macros, morning weight, gut score, and next GZCLP workout.
- Replace the legacy Hub.
- Clean up v1.1 navigation issues: remove duplicate 4-hour reminder, remove Habits, give Budget/Workout back navigation, and rename the cramped `Database` tab.
- Tests: dashboard aggregation, next-workout selection, empty states.

**`docs/overhaul-v2`**

- Refresh README, architecture, data, structure, API, and user setup docs.
- Document vision-key setup and offline behavior.
- Document GZCLP templates and FODMAP reintroduction workflow.
- Document Room schema version and migrations.

## 4. Reported backlog

Hands-on issues and planned reworks (plan engine, shopping/pantry workflow,
workout, budget, progress, navigation, on-device coach) live in
[`docs/BACKLOG.md`](docs/BACKLOG.md) with stable IDs (`B-01` … `B-26`), priority,
current-code references, delivery order, and acceptance criteria.

## 5. Verification standard

Every implementation branch must pass:

```bash
./gradlew :app:testDebugUnitTest :app:assembleDebug --console=plain
./gradlew :app:lintDebug --console=plain
git diff --check
```

Additional checks:

- `rg "com.google.android.gms|firebase|play-services" app build.gradle.kts` returns no new production dependency.
- `rg "VISION_API_KEY|API_KEY|TOKEN|SECRET" . --glob '!**/build/**'` shows no committed secrets.
- Room migrations preserve existing rows.
- Offline states are tested by disabling network/config in unit tests where possible.

## 6. Risks and decisions to confirm during implementation

- **Six-tab limit:** Dashboard, Diary, Workout, Kitchen, Progress, and Profile all need visibility. Scanner and Coach move behind actions. This is a deliberate navigation change.
- **Legacy duplication:** `day_plan_meals` and `meal_logs` currently mirror each other. The diary should use one source of truth while keeping compatibility until migration is complete.
- **Android key handling:** build-time env injection is the only strict env path on Android. Runtime in-app keys are a separate security tradeoff and should not be introduced without an explicit decision.
- **Local OCR vs vision API:** Phase 2 uses a vision API for image understanding. Manual text paste and local parsers remain the offline fallback. If fully on-device camera OCR is required later, evaluate Tesseract4Android in a separate spike.
- **Existing user data:** all schema changes must be additive and migration-tested. No destructive fallback.
