# FodmapBulk

Offline-first Android app for FODMAP-aware athletic lean bulking. Designed specifically for HMS devices (such as Huawei Nova 11i) with **zero Google Play Services / Firebase dependencies**.

## Features

1. **Barcode Scanner & Smart OCR Product Addition**:
   - In-process barcode scanning via `ZXing Android Embedded` with flexible sensor orientation (respects portrait and system auto-rotate settings).
   - Local fallback repository for Moroccan & imported products (e.g. *Croquants anis*, *Café VIP grains*, *Ebly*, *Couscous Dari*, *Raibi Jamila*, *Zit Zitoun*).
   - **Smart OCR Flow**: Add unknown products by recognizing ingredients list text/photos (automatic trigger detection & traffic light assignment) and nutrition table photos (automatic extraction of calories, protein, carbs, fat).
2. **Comprehensive FODMAP Food Directory & Scale (140+ Foods)**:
   - Extensive scientifically verified Monash database across Fruits, Vegetables, Grains, Meats, Dairy, Nuts, Seeds, Legumes, and Spices.
   - Traffic light system (Green, Amber, Red) for each food item with exact safe green serving limits (e.g. `Safe: ≤ 52g`).
   - Category filter chips and risk filter chips for rapid browsing.
   - Interactive portion slider (0 to 1000g) with live macro breakdown and stacking load calculations.
   - 1-tap logging directly to Meal Plan Tracker, Fridge Inventory, or Grocery Checklist.
3. **MacroFactor & Cronometer Style Macro / Calorie Tracker**:
   - Seamless daily tracking integrated directly into the meal planner.
   - Target Calories vs Consumed Calories with remaining calories gauge.
   - Protein (2.0g/kg), Carbs, and Fat breakdown bars (consumed vs target grams).
   - Daily FODMAP Stacking Load meter to ensure caloric surplus without gut distension.
4. **Fridge-Driven Day Planner**:
   - **Strict Fridge Rule**: Daily meal plans are constructed strictly from items currently stocked in your fridge. No ghost ingredients or supplements (e.g. Whey, Creatine) unless they are in your fridge setup.
   - Automatic meal generator distributes proteins, carbs, and fats across your configured meals to match your TDEE target calories.
   - Daily gut habits tracker: 3.5h meal spacing, 3.5L hydration, 15-min digestion walk, ginger tea, enzymes.
5. **TDEE Calculator & App Settings**:
   - Mifflin-St Jeor metabolic calculator (Age, Gender, Height, Weight, Activity Level, Surplus/Goal).
   - Configurable number of daily meals (3, 4, 5, or 6 meals).
   - Appearance settings (System, Dark, Light mode) and general settings (Currency: MAD/EUR/USD, Units: Metric/Imperial).
   - Digestion notifications and 3.5-hour meal spacing alerts.
6. **Local AI Coach & Task Automation Agent**:
   - 100% offline Monash University research knowledge base (3-phase protocol, sourdough fermentation, legume water leaching, garlic oil lipid solubility, SIBO vs IBS).
   - **Prompt Injection & Security Guard**: Input sanitization and strict boundary defenses against instruction hijacking or off-topic prompts.
   - **Agentic Automations**: Executes user tasks automatically (plans daily meals from fridge, populates grocery checklist, appends shopping notes, adds fridge items).
7. **Grocery List with Markdown Support**:
   - Checkable grocery shopping list with estimated prices (MAD) and traffic-light FODMAP safety tags.
   - Full Markdown notes viewer & editor with quick buttons for `# Heading`, `- [ ] Task`, `- Bullet`, and `**Bold**`.
8. **Low-FODMAP Budget Tracker**:
   - Daily, weekly, and monthly spending vs budget caps in Moroccan Dirhams (MAD).
   - Category expense tagging (Groceries, Meats/Proteins, Supplements, Dining out).
9. **UI & Native Design**:
   - Bespoke athletic wheat & shield brand icon with FODMAP traffic light rings.
   - Native Material 3 Expressive styling with emerald forest green theme, tonal elevation containers, and clear typography.

## Compatibility & HMS Guarantees
- Strictly **0** `com.google.android.gms` or Firebase dependencies.
- Native in-process barcode scanning compatible with Huawei EMUI 13 / HarmonyOS.
- Offline-first Room database for whole foods, local catalog, fridge inventory, and notes.

## Building & Testing
```bash
./gradlew :app:assembleDebug
./gradlew :app:testDebugUnitTest
```
Generated debug APK: `app/build/outputs/apk/debug/app-debug.apk` (19 MB).
