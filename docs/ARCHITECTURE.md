# Architecture & Design

## Offline-First Design
FodmapBulk is built around an offline-first Room SQLite persistence layer.
Whole foods, Moroccan product catalogs, grocery lists, markdown notes, fridge inventory, meal plans, and budget records all reside in Room and function without internet access. Network is solely utilized for optional Open Food Facts v2 queries.

## HMS / Huawei Nova 11i Compatibility
- No Google Play Services (`com.google.android.gms`), Firebase, or ML Kit dependencies.
- Barcode scanning runs in-process via `com.journeyapps:zxing-android-embedded`.
- `CustomCaptureActivity` provides device-aware sensor orientation so scanning operates in portrait by default and rotates only when system auto-rotate is active.

## Data Layer Architecture
- `FoodDao`: Monash-calibrated whole foods and portion thresholds.
- `LocalProductDao`: Moroccan and custom imported packaged products (Croquants anis, Café VIP, Ebly, etc.) as primary local fallback.
- `GroceryDao`: Checkable grocery shopping list and markdown notes.
- `DayPlanDao`: Fridge inventory and date-based meal planning records.
- `BudgetDao`: Expense tracking by day, week, and month.
- `ProductScannerRepository`: Multi-tiered lookup (Local catalog -> Open Food Facts v2 -> User creation flow).

## Domain Layer
- `FodmapRuleEngine`: Normalization, diacritic stripping, and word-boundary red/amber trigger matcher.
- `PortionCalculator`: Linear macro scaling and FODMAP stacking factor calculation (`grams / greenMaxGrams`).
- `LocalFodmapAiCoach`: Offline NLP intelligence engine tailored for Moroccan foods and lean bulking.
- `FodmapAtoZSyncManager`: Bi-directional synchronization and JSON/CSV importer for the FODMAP A To Z format.

## UI Layer (Compose Material 3 + UDF)
- `ScannerScreen`: ZXing scanner, Moroccan food cards, and custom product creation.
- `LookupScreen`: Interactive whole foods catalog, gram slider, and direct grocery/fridge dispatch.
- `DayPlanScreen`: Macro progress gauge, stacking monitor, habit tracker, and fridge inventory.
- `GroceryScreen`: Grocery checklist and Markdown note editor.
- `HubScreen`: Local AI Coach chat, Budget Tracker, and FODMAP A to Z Sync tools.
