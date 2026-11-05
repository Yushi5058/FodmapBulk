# FodmapBulk

Offline-first Android app for FODMAP-aware lean bulking. Designed specifically for HMS devices (such as Huawei Nova 11i) with **zero Google Play Services / Firebase dependencies**.

## Features

1. **Barcode Scanner & Moroccan / Imported Catalog**:
   - In-process barcode scanning via `ZXing Android Embedded` with flexible sensor orientation (respects portrait and system auto-rotate settings).
   - Local fallback repository for Moroccan & imported products (e.g. *Croquants anis*, *Café VIP grains*, *Ebly*, *Couscous Dari*, *Raibi Jamila*).
   - Instant "Add to Local Catalog" prompt when Open Food Facts does not have an entry.
2. **Whole Foods & Precision Scale**:
   - Monash-calibrated whole-food database with live gram slider and number input.
   - Live macro calculations (Calories, Protein, Carbs, Fat) and FODMAP stacking factor badge.
   - Quick "To Grocery" and "To Fridge" transfer buttons.
3. **Day Plan & Fridge Inventory**:
   - Daily meal planning (Breakfast, Lunch, Pre-workout, Dinner, Snacks) calibrated for 2,900+ kcal lean bulk.
   - Built-in Fridge & Pantry inventory manager.
   - One-tap "Auto Plan 2,900 kcal" from current fridge inventory.
   - Habit tracker: 3L water hydration, 3-4h meal spacing, creatine monohydrate, digestive support.
4. **Grocery List with Markdown Support**:
   - Checkable grocery shopping list with estimated prices (MAD) and traffic-light FODMAP safety tags.
   - Full Markdown notes viewer & editor with quick buttons for `# Heading`, `- [ ] Task`, `- Bullet`, and `**Bold**`.
5. **Local AI FODMAP Coach**:
   - 100% offline, on-device AI assistant with domain knowledge on Moroccan cuisine, Monash thresholds, lean bulking caloric strategies, garlic/onion oil swaps, and IBS tips.
6. **Low-FODMAP Budget Tracker**:
   - Monthly budget cap progress bar, last 7 days total, today's spend, and daily average.
   - Category expense tagging (Groceries, Meats/Proteins, Supplements, Dining out).
7. **FODMAP A To Z Synchronization**:
   - 1-click database synchronization with verified FODMAP A To Z items.
   - JSON and CSV import & export tools to backup and transfer data.

## Compatibility & HMS Guarantees
- Strictly **0** `com.google.android.gms` or Firebase dependencies.
- Native in-process barcode scanning compatible with Huawei EMUI 13 / HarmonyOS.
- Offline-first Room database for whole foods, Moroccan items, fridge inventory, and notes.

## Building
```bash
./gradlew :app:assembleDebug
./gradlew :app:testDebugUnitTest
```
Generated debug APK: `app/build/outputs/apk/debug/app-debug.apk`
