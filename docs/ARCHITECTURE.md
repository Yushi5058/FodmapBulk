# FodmapBulk AI — Architecture & Design

## Overview
**FodmapBulk AI** is an offline-first, clinically-aware nutrition coach and macro tracker for athletes executing a ~2,900 kcal lean bulk during **Low-FODMAP Phase 1 Elimination**. The application is engineered for zero-compromise autonomy on devices running Huawei Mobile Services (HMS / Huawei Nova 11i).

---

## 1. Strict HMS & Offline-First Constraints
* **Zero Google Play Services (`com.google.android.gms`)**: No Play Services, no Firebase, and no bundled GMS ML Kit models.
* **In-Process Barcode Scanning**: Uses `com.journeyapps:zxing-android-embedded` (ZXing 4.3.0) and `CustomCaptureActivity` configured with dynamic orientation sensing (portrait-first with system auto-rotate awareness).
* **Self-Contained CameraX & OCR Pipeline**:
  - `androidx.camera:camera-core:1.4.1` and `androidx.camera:camera-view:1.4.1` for hardware camera lifecycle bindings.
  - `LabelOcrAnalyzer`: 100% offline text recognition and regex-normalized keyword detection with character-level span highlighting.
* **Network Independence**: The app functions completely without internet. Network connectivity is solely utilized for optional Open Food Facts v2 queries (using header `User-Agent: FodmapBulkApp - Android - Version 1.0`) and optional BYOK (Bring Your Own Key) Gemini endpoint calls.

---

## 2. System Architecture

```text
com.fodmapbulk.app/
├── data/
│   ├── local/
│   │   ├── AppDatabase.kt (Room v4)
│   │   ├── FoodDao.kt & FoodEntity.kt
│   │   ├── LocalProductDao.kt & LocalProductEntity.kt
│   │   ├── MealLogDao.kt & MealLogEntity.kt
│   │   ├── DayPlanDao.kt & DayPlanMealEntity.kt & FridgeItemEntity.kt
│   │   ├── GroceryDao.kt & GroceryItemEntity.kt & GroceryNoteEntity.kt
│   │   ├── BudgetDao.kt & BudgetEntity.kt
│   │   └── UserSettingsDao.kt & UserSettingsEntity.kt
│   ├── remote/
│   │   ├── OpenFoodFactsApi.kt
│   │   └── OFFProductResponse.kt
│   └── repository/
│       ├── FoodRepository.kt
│       ├── ProductScannerRepository.kt
│       ├── MealPlanRepository.kt (Bridges DayPlanDao & MealLogDao)
│       └── GroceryRepository.kt (Day-Ahead raw weight aggregator)
├── domain/
│   ├── assistant/
│   │   ├── AssistantBrain.kt (Clinical state machine + BYOK Gemini)
│   │   ├── AssistantMessage.kt (Card payloads & UDF message models)
│   │   └── ToolRegistry.kt (Room, OFF API, Meal Progress, Grocery generator)
│   ├── engine/
│   │   ├── FodmapRuleEngine.kt (Accent stripping & trigger detection)
│   │   ├── PortionCalculator.kt (Macros & stacking load arithmetic)
│   │   ├── IngredientOcrParser.kt
│   │   └── NutritionTableOcrParser.kt
│   └── ocr/
│       └── LabelOcrAnalyzer.kt (On-device span highlighting)
└── ui/
    ├── chat/ (Conversational Assistant Screen with Interactive Cards)
    ├── scanner/ (Dual-Mode Barcode & CameraX OCR Screen)
    ├── planner/ (Daily Meal Plan, Habits & Fridge Inventory)
    ├── grocery/ (Day-Ahead Grocery Aggregator & Markdown Notes)
    ├── lookup/ (Whole Foods & Precision Gram Scale Calculator)
    ├── settings/ (TDEE Calculator & App Preferences)
    ├── budget/ (Weekly/Monthly Expense Tracking)
    └── theme/ (Material 3 Theme & Traffic Light Colors)
```

---

## 3. Data Persistence Layer (Room Database v4)
* **`FoodEntity`**: 140+ Monash-calibrated whole foods seeded from `app/src/main/assets/initial_foods.json` on initial database creation.
* **`LocalProductEntity`**: Moroccan grocery catalog (Croquants anis, Ebly, Café VIP, etc.) and user-added custom foods.
* **`MealLogEntity`**: Date-based log for meal numbers 1-4+, calories, protein, carbs, fat, stacking load, and FODMAP risk.
* **`DayPlanMealEntity`**: Synchronized with `MealLogEntity` through `MealPlanRepository` to supply meal plan views and grocery generation.
* **`GroceryItemEntity`**: Category-based shopping items with net raw grams, estimated MAD pricing, and bought status.
* **`GroceryNoteEntity`**: Persistent Markdown grocery notes with live rendering.
* **`UserSettingsEntity`**: TDEE parameters (height, weight, body fat %, activity multiplier, goal calories, macro distribution).

---

## 4. UI Layer & State Management (UDF)
* Jetpack Compose (Material 3) with unidirectional data flow.
* ViewModels expose immutable `StateFlow<UiState>` collected via `collectAsState()` in composables.
* Bottom navigation offers 5 primary operational tabs:
  1. **AI Coach** (`Screen.Chat`): Clinical conversation, card interactions, BYOK options.
  2. **Scanner** (`Screen.Scanner`): Barcode lookup & live CameraX OCR label trigger scanner.
  3. **Meal Plan** (`Screen.DayPlan`): Fridge-constrained meal planning and macro progress.
  4. **Grocery** (`Screen.Grocery`): Day-ahead shopping aggregator and Markdown checklist.
  5. **Foods** (`Screen.Lookup`): Whole foods catalog and precision portion scale.
* Top bar provides instant one-tap access to **Budget Tracker** and **Settings & TDEE**.
