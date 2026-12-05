<p align="center">
  <img src="app/src/main/assets/logo/banner.jpg" alt="FodmapBulk Banner" width="100%" />
</p>

# FodmapBulk

<p align="center">
  <img src="app/src/main/assets/logo/logo_square.jpg" alt="FodmapBulk Logo" width="110" />
</p>

Offline-first Android app for **FODMAP-aware athletic lean bulking**, **biometrics/IBS tracking**, and **wrist-safe GZCLP progression**. Built for HMS devices (e.g. Huawei Nova 11i) with **zero Google Play Services / Firebase dependencies**.

---

## Install & Auto-Update with Obtainium

[![Get it on Obtainium](https://img.shields.io/badge/Obtainium-Install%20%2F%20Track%20Releases-purple?style=for-the-badge)](https://apps.obtainium.imranr.dev/redirect?r=obtainium://app/%7B%22id%22%3A%22com.fodmapbulk.app%22%2C%22url%22%3A%22https%3A%2F%2Fgithub.com%2FYushi5058%2FFodmapBulk%22%2C%22author%22%3A%22Yushi5058%22%2C%22name%22%3A%22FodmapBulk%22%2C%22preferredApkIndex%22%3A0%2C%22additionalSettings%22%3A%22%7B%5C%22includePrereleases%5C%22%3Afalse%2C%5C%22fallbackToOlderReleases%5C%22%3Atrue%2C%5C%22filterReleaseTitlesByRegEx%5C%22%3A%5C%22%5C%22%2C%5C%22filterReleaseNotesByRegEx%5C%22%3A%5C%22%5C%22%2C%5C%22verifyLatestTag%5C%22%3Afalse%2C%5C%22dontSortReleasesList%5C%22%3Afalse%2C%5C%22useLatestAssetDateAsReleaseDate%5C%22%3Afalse%2C%5C%22trackOnly%5C%22%3Afalse%2C%5C%22versionExtractionRegEx%5C%22%3A%5C%22%5C%22%2C%5C%22matchGroupToUse%5C%22%3A%5C%22%5C%22%2C%5C%22versionDetection%5C%22%3Atrue%2C%5C%22releaseDateAsVersion%5C%22%3Afalse%2C%5C%22useVersionCodeAsOSVersion%5C%22%3Afalse%2C%5C%22apkFilterRegEx%5C%22%3A%5C%22FodmapBulk.%2A%5C%5C%5C%5C.apk%5C%22%2C%5C%22invertAPKFilter%5C%22%3Afalse%2C%5C%22autoApkFilterByArch%5C%22%3Afalse%2C%5C%22appName%5C%22%3A%5C%22%5C%22%2C%5C%22shizukuPretendToBeGooglePlay%5C%22%3Afalse%2C%5C%22allowInsecure%5C%22%3Afalse%2C%5C%22exemptFromBackgroundUpdates%5C%22%3Afalse%2C%5C%22skipUpdateNotifications%5C%22%3Afalse%2C%5C%22about%5C%22%3A%5C%22Offline-first%20Low-FODMAP%20lean-bulk%20nutrition%2C%20biometrics%2C%20and%20GZCLP%20workout%20tracker%5C%22%7D%22%7D)

1. Tap the **Obtainium** badge above (or open Obtainium → **Add App** → paste `https://github.com/Yushi5058/FodmapBulk` or import [`obtainium.json`](obtainium.json)).
2. Releases are automatically built and published via [`.github/workflows/release.yml`](.github/workflows/release.yml) whenever a `v*` tag is pushed.
3. Mirror repository on Codeberg: `https://codeberg.org/yushi_61/FodmapBulk`.

---

## Motivation

I have IBS, and trying to lean-bulk while sticking to a strict Low-FODMAP Phase 1 diet meant constantly checking ingredients, weighing portions, and guessing whether I was stacking triggers across meals. I built **FodmapBulk** so I wouldn't have to juggle spreadsheets or multiple third-party apps anymore—combining a Monash-style Phase 1 guardrail engine, Open Food Facts lookup with calibrated Moroccan pantry staples, daily biometrics/symptom tracking, and a wrist-safe GZCLP workout logger in one offline-first Android app.

## What's New in v1.1.0

- **Monash Phase 1 Cap Guardrails & Lactose Challenge**: Live daily caps (Oats, Nutberry PB, Banana, Whole Eggs, Canned Fish), `Copy Previous Day`, reusable saved meals, and the **Perly Lactose Step-Up** 24-hour readout timer.
- **Live Open Food Facts Search & Moroccan Staples**: Search OFF directly, save products locally in one tap, edit/contribute missing data on OFF, and start with 8 pre-seeded calibrated staples.
- **Biometrics & Morning Check-In**: Weight trend with 7-day rolling average (`72.8 kg` baseline), IBS flare-up (`0–10`), Left Wrist TFCC & Shin soreness (`0–10`), sleep, and medication notes.
- **GZCLP Workout Logger**: Wrist-safe Deadlift/OHP & Squat/Bench templates, `T1`/`T2`/`T3` auto-progression, `kg`/`lbs` tonnage conversion, built-in rest timer, and an active wrist-safety banner.
- **Full JSON & CSV Portability**: One-click export and JSON backup restore in Profile & Settings.

## Features

1. **Daily Nutrition Ledger & Monash Phase 1 FODMAP Guardrails**
   - Default lean-bulk targets: `2,850 kcal/day` and `>= 140 g/day` protein (progress bar turns green once `>= 140 g`).
   - Timestamped meal slots (`Breakfast`, `Mid-Day`, `Lunch`, `Pre-Gym`, `Dinner`, `Snacks`), **Copy Previous Day**, and **Save as Reusable Meal**.
   - Real-time **Monash Phase 1 Cap Guardrails** for Oats (`<= 30 g/day`), Nutberry Peanut Butter (`<= 32 g/day`), Firm Yellow-Green Banana (`<= 100 g/serving`), Whole Eggs (`<= 4/day`), and Canned Fish (`<= 1 can/day`).
   - Food status tagging (`Phase 1 Green`, `Capped Green`, `Lactose Challenge`, `High-FODMAP / Avoid`) with warnings on wheat, garlic, onion, dates, Gullón biscuits, Bimo Ben Laban, and unverified cream/BBQ sauces.
   - **Perly Lactose Step-Up Challenge Mode** (`Day 1: 80g`, `Day 2: 160g`, `Day 3: 240–250g`) with a **24-hour symptom readout timer** and automatic **Reset / Postpone Test** warning on high-FODMAP exposure.
2. **Open Food Facts API + Calibrated Moroccan Staples**
   - Live Open Food Facts barcode lookup (`api/v2/product/{barcode}.json`) and product search (`cgi/search.pl`) with `User-Agent: FodmapBulk/1.0`.
   - One-click **Save to Local Custom Foods** and direct **Edit / Contribute on Open Food Facts** links.
   - Pre-seeded offline catalog: Nutberry Peanut Butter (`8906068764903`), Chergui Sport Protein Yogurt (`450g`), Pan-Cooking EVOO (`5.5g`), Gezzar Grilled Kefta Nature (`260g`), Plain Rolled Oats, White/Basmati Rice, Whole Egg, Perly (`100g`), Croquants anis, Café VIP grains, Ebly, and Zit Zitoun.
   - In-process ZXing barcode scanning and multi-language OCR label scanning (EN/FR/DE/ES); zero GMS.
3. **Biometrics, IBS Symptom & Joint Pain Tracker**
   - Morning Scale Weight (`kg`) with 7-day rolling average (seeded baseline: `72.8 kg`).
   - IBS Gut Flare-Up Score (`0–10`), Left Wrist TFCC / Rotational Pain (`0–10`), Shin Soreness (`0–10`), Sleep Duration / Bedtime & Wake Time, and medication/trigger notes (Kalmacol/Calmagas).
4. **GZCLP Workout Logger (Wrist-Safe)**
   - Tiered `T1` / `T2` / `T3` session logging with `kg`/`lbs` auto-conversion, total tonnage math, built-in rest timer, and auto-progression rules (`5x3+ -> 6x2+ -> 10x1+`, `3x10 -> 3x8 -> 3x6`, `T3 >= 25 AMRAP`).
   - Active **Joint Safety Guardrail Banner** when Left Wrist Pain `> 0`.
   - Pre-seeded **Deadlift / OHP Day** and **Squat / Bench Day** wrist-safe templates.
5. **AI Coach, Kitchen & Budget**
   - Local-first low-FODMAP coach with agentic meal logging and plan balancing, plus Kitchen shopping-to-pantry flow and MAD budget tracking.
6. **Data Portability**
   - One-click **Export JSON**, **Export CSV**, and **Import JSON Backup** in Profile & Settings.

## Compatibility & Local-First Guarantees

- Strictly **0** `com.google.android.gms` or Firebase dependencies.
- Room v6 (`fodmap_bulk.db`) with non-destructive migrations (`4->5->6`).
- VS Code / Antigravity Java Language Server pinned to JDK 17 in [`.vscode/settings.json`](.vscode/settings.json) for Gradle 8.9 compatibility.

## Building & Testing

```bash
./gradlew :app:assembleDebug
./gradlew :app:testDebugUnitTest
```
Generated debug APK: `app/build/outputs/apk/debug/app-debug.apk`.
