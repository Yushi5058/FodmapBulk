package com.fodmapbulk.app.data.local

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.sqlite.db.SupportSQLiteDatabase
import com.fodmapbulk.app.domain.model.FodmapRisk
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch
import org.json.JSONArray

@Database(
    entities = [
        FoodEntity::class,
        LocalProductEntity::class,
        GroceryItemEntity::class,
        GroceryNoteEntity::class,
        FridgeItemEntity::class,
        DayPlanMealEntity::class,
        MealLogEntity::class,
        BudgetExpenseEntity::class,
        UserSettingsEntity::class
    ],
    version = 4,
    exportSchema = false
)
abstract class AppDatabase : RoomDatabase() {
    abstract fun foodDao(): FoodDao
    abstract fun localProductDao(): LocalProductDao
    abstract fun groceryDao(): GroceryDao
    abstract fun dayPlanDao(): DayPlanDao
    abstract fun mealLogDao(): MealLogDao
    abstract fun budgetDao(): BudgetDao
    abstract fun userSettingsDao(): UserSettingsDao

    companion object {
        @Volatile
        private var INSTANCE: AppDatabase? = null

        fun getDatabase(context: Context): AppDatabase {
            return INSTANCE ?: synchronized(this) {
                INSTANCE ?: Room.databaseBuilder(
                    context.applicationContext,
                    AppDatabase::class.java,
                    "fodmap_bulk.db"
                )
                    .fallbackToDestructiveMigration()
                    .addCallback(SeedDatabaseCallback(context.applicationContext))
                    .build().also { INSTANCE = it }
            }
        }
    }
}

private class SeedDatabaseCallback(private val appContext: Context) : RoomDatabase.Callback() {
    override fun onCreate(db: SupportSQLiteDatabase) {
        super.onCreate(db)
        seedAll(appContext)
    }

    override fun onOpen(db: SupportSQLiteDatabase) {
        super.onOpen(db)
        seedAll(appContext)
    }

    private fun seedAll(context: Context) {
        CoroutineScope(SupervisorJob() + Dispatchers.IO).launch {
            val database = AppDatabase.getDatabase(context)

            // Seed / update comprehensive foods database if missing or old version with fewer items
            if (database.foodDao().count() < 80) {
                database.foodDao().insertAll(loadSeedFoods(context))
            }

            // Seed initial Moroccan local fallback products
            if (database.localProductDao().count() == 0) {
                database.localProductDao().insertAll(loadInitialMoroccanProducts())
            }

            // Seed default user settings for TDEE & macro targets
            if (database.userSettingsDao().getSettings() == null) {
                database.userSettingsDao().insertSettings(UserSettingsEntity.default())
            }

            // Seed initial grocery markdown note if missing
            if (database.groceryDao().getNote(1) == null) {
                database.groceryDao().saveNote(
                    GroceryNoteEntity(
                        id = 1,
                        title = "FODMAP Bulk Shopping List",
                        markdownContent = """
                            # Moroccan Lean Bulk Plan
                            - [ ] 2 kg Riz blanc (Jasmin / Basmati) - *Green staple*
                            - [ ] 1.5 kg Blanc de poulet frais
                            - [ ] 1 bouteille Huile d'olive extra vierge (Zit Zitoun)
                            - [ ] 1 kg Flocons d'avoine (max 52g / portion)
                            - [ ] 500g Beurre de cacahuète pur sans mélasse
                            - [ ] 1 kg Bananes fermes (vertes/jaunes claires)
                            - [ ] 12 Oeufs entiers bio
                            
                            > **Tips:**
                            > - Avoid garlic/onion powders in spice mixes (Ras el Hanout).
                            > - Choose cumin, turmeric, sweet paprika, fresh ginger instead.
                        """.trimIndent()
                    )
                )
            }
        }
    }

    private fun loadSeedFoods(context: Context): List<FoodEntity> {
        val json = context.assets.open("initial_foods.json").bufferedReader().use { it.readText() }
        val array = JSONArray(json)
        val result = mutableListOf<FoodEntity>()
        for (i in 0 until array.length()) {
            val item = array.getJSONObject(i)
            result.add(
                FoodEntity(
                    nameEn = item.getString("nameEn"),
                    nameFr = if (item.has("nameFr") && !item.isNull("nameFr")) item.getString("nameFr") else null,
                    category = item.getString("category"),
                    caloriesPer100g = item.getDouble("caloriesPer100g").toFloat(),
                    proteinPer100g = item.getDouble("proteinPer100g").toFloat(),
                    carbsPer100g = item.getDouble("carbsPer100g").toFloat(),
                    fatPer100g = item.getDouble("fatPer100g").toFloat(),
                    greenMaxGrams = item.getInt("greenMaxGrams"),
                    amberMaxGrams = item.getInt("amberMaxGrams"),
                    primaryFodmapSubgroup = item.getString("primaryFodmapSubgroup"),
                    notes = if (item.has("notes") && !item.isNull("notes")) item.getString("notes") else null
                )
            )
        }
        return result
    }

    private fun loadInitialMoroccanProducts(): List<LocalProductEntity> {
        return listOf(
            LocalProductEntity(
                barcode = "6111000000010",
                productName = "Croquants anis (Fekkas anis)",
                brand = "Pâtisserie Artisanale",
                ingredientsText = "Farine de blé, sucre, oeufs, graines d'anis, huile végétale, levure chimique.",
                risk = FodmapRisk.AMBER,
                flaggedTriggers = "Wheat flour (Farine de ble), Anis",
                primaryFodmapSubgroup = "Fructans (portion dependent: wheat & aniseed)",
                caloriesPer100g = 430f,
                proteinPer100g = 7.5f,
                carbsPer100g = 72.0f,
                fatPer100g = 12.0f,
                notes = "Biscuits croquants marocains à l'anis. Contient de la farine de blé et de l'anis (fructanes). Limiter à 25-30g pour rester en portion verte.",
                isCustom = false
            ),
            LocalProductEntity(
                barcode = "6111000000027",
                productName = "Café VIP grains",
                brand = "VIP",
                ingredientsText = "100% grains de café torréfié arabica et robusta",
                risk = FodmapRisk.GREEN,
                flaggedTriggers = "",
                primaryFodmapSubgroup = "None",
                caloriesPer100g = 2f,
                proteinPer100g = 0.1f,
                carbsPer100g = 0f,
                fatPer100g = 0f,
                notes = "Café pur en grains. Naturellement sans FODMAP. Excellent stimulant pré-entraînement pour le lean bulk.",
                isCustom = false
            ),
            LocalProductEntity(
                barcode = "3033490004543",
                productName = "Ebly (Blé à poêler / précuit)",
                brand = "Ebly",
                ingredientsText = "100% blé dur précuit de qualité supérieure",
                risk = FodmapRisk.AMBER,
                flaggedTriggers = "Durum wheat (Ble dur)",
                primaryFodmapSubgroup = "Fructans (portion dependent: wheat)",
                caloriesPer100g = 350f,
                proteinPer100g = 12.5f,
                carbsPer100g = 70.0f,
                fatPer100g = 2.0f,
                notes = "Blé dur précuit. Riche en fructanes. Portion verte max: 45g cru (approx 85-90g cuit). Au-delà, risque de ballonnement chez les personnes sensibles aux fructanes.",
                isCustom = false
            ),
            LocalProductEntity(
                barcode = "6111122233344",
                productName = "Couscous Dari Moyen",
                brand = "Dari",
                ingredientsText = "Semoule de blé dur de qualité supérieure",
                risk = FodmapRisk.AMBER,
                flaggedTriggers = "Wheat semolina (Semoule de ble)",
                primaryFodmapSubgroup = "Fructans (wheat)",
                caloriesPer100g = 355f,
                proteinPer100g = 12.0f,
                carbsPer100g = 72.0f,
                fatPer100g = 1.5f,
                notes = "Couscous marocain traditionnel au blé dur. Limiter à 60g cuit ou remplacer par du couscous de maïs pour un plat 100% vert.",
                isCustom = false
            ),
            LocalProductEntity(
                barcode = "6111122233351",
                productName = "Huile d'olive Zit Zitoun",
                brand = "Terroir Marocain",
                ingredientsText = "100% huile d'olive vierge extra de première pression à froid",
                risk = FodmapRisk.GREEN,
                flaggedTriggers = "",
                primaryFodmapSubgroup = "None",
                caloriesPer100g = 884f,
                proteinPer100g = 0f,
                carbsPer100g = 0f,
                fatPer100g = 100f,
                notes = "Huile d'olive pure du Maroc. 0 FODMAP. Source idéale de lipides mono-insaturés pour augmenter facilement les calories en prise de masse.",
                isCustom = false
            ),
            LocalProductEntity(
                barcode = "6111122233368",
                productName = "Raibi Jamila",
                brand = "Centrale Danone",
                ingredientsText = "Lait fermenté, sucre, eau, arôme grenadine, colorants naturels.",
                risk = FodmapRisk.AMBER,
                flaggedTriggers = "Fermented milk (Lait fermente / Lactose)",
                primaryFodmapSubgroup = "Lactose",
                caloriesPer100g = 82f,
                proteinPer100g = 2.8f,
                carbsPer100g = 14.0f,
                fatPer100g = 1.6f,
                notes = "Lait fermenté à la grenadine très populaire au Maroc. Contient du lactose non filtré. Portion tolérée: 20-30ml ou prendre avec enzyme lactase.",
                isCustom = false
            )
        )
    }
}
