# API and Data

## Open Food Facts v2
Endpoint: `https://world.openfoodfacts.org/api/v2/product/{barcode}.json`

The app sends a custom `User-Agent: FodmapBulkApp - Android - Version 1.0` header. Responses are parsed with Moshi into `OFFProductResponse`. If an item is missing or not indexed, the app immediately queries the local Moroccan catalog and offers a one-tap product creation dialog.

## Local Database Schemas

### 1. `foods` (Whole foods reference)
- `id`, `nameEn`, `nameFr`, `category`
- `caloriesPer100g`, `proteinPer100g`, `carbsPer100g`, `fatPer100g`
- `greenMaxGrams`, `amberMaxGrams`, `primaryFodmapSubgroup`, `notes`

### 2. `local_products` (Moroccan & imported catalog)
- `barcode` (Primary Key)
- `productName`, `brand`, `ingredientsText`
- `risk` (GREEN, AMBER, RED), `flaggedTriggers`, `primaryFodmapSubgroup`
- `caloriesPer100g`, `proteinPer100g`, `carbsPer100g`, `fatPer100g`, `notes`, `isCustom`
- Seeded with Moroccan staples: *Croquants anis*, *Café VIP grains*, *Ebly*, *Couscous Dari*, *Zit Zitoun*, *Raibi Jamila*.

### 3. `grocery_items` & `grocery_notes`
- `grocery_items`: Checkable shopping list with low-FODMAP safety badge and estimated prices in MAD.
- `grocery_notes`: Persistent markdown note storage for meal prep instructions and custom lists.

### 4. `fridge_items` & `day_plan_meals`
- `fridge_items`: Ingredients available at home with quantities.
- `day_plan_meals`: Date-based meal plan entries tracking macros and FODMAP stacking loads.

### 5. `budget_expenses`
- Expense tracking records with amounts, categories, currency, and timestamps.
