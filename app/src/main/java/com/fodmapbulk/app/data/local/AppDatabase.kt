package com.fodmapbulk.app.data.local

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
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
        BudgetExpenseEntity::class
    ],
    version = 2,
    exportSchema = false
)
abstract class AppDatabase : RoomDatabase() {
    abstract fun foodDao(): FoodDao
    abstract fun localProductDao(): LocalProductDao
    abstract fun groceryDao(): GroceryDao
    abstract fun dayPlanDao(): DayPlanDao
    abstract fun budgetDao(): BudgetDao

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
    override fun onCreate(db: androidx.sqlite.db.SupportSQLiteDatabase) {
        super.onCreate(db)
        CoroutineScope(SupervisorJob() + Dispatchers.IO).launch {
            val database = AppDatabase.getDatabase(appContext)
            if (database.foodDao().count() == 0) {
                database.foodDao().insertAll(loadSeedFoods(appContext))
            }
            if (database.localProductDao().count() == 0) {
                database.localProductDao().insertAll(loadInitialMoroccanProducts())
            }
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
                            - [ ] 6 Oeufs entiers bio
                            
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
                barcode = "611100000001",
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
                barcode = "611100000002",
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
                barcode = "3033490004529",
                productName = "Ebly (Blé à poêler / précuit)",
                brand = "Ebly",
                ingredientsText = "100% blé dur précuit de qualité supérieure",
                risk = FodmapRisk.AMBER,
                flaggedTriggers = "Wheat (Blé dur)",
                primaryFodmapSubgroup = "Fructans / GOS",
                caloriesPer100g = 351f,
                proteinPer100g = 12.5f,
                carbsPer100g = 68.0f,
                fatPer100g = 1.8f,
                notes = "Grains de blé dur précuit. Attention au volume : portion verte recommandée ~45g cru (100g cuit). Au-delà, risque de cumul de fructanes.",
                isCustom = false
            ),
            LocalProductEntity(
                barcode = "6111242100010",
                productName = "Couscous Dari Semoule Moyenne",
                brand = "Dari",
                ingredientsText = "100% semoule de blé dur de qualité supérieure",
                risk = FodmapRisk.AMBER,
                flaggedTriggers = "Wheat flour (Farine de ble)",
                primaryFodmapSubgroup = "Fructans",
                caloriesPer100g = 360f,
                proteinPer100g = 12.0f,
                carbsPer100g = 73.0f,
                fatPer100g = 1.5f,
                notes = "Couscous marocain standard. Limiter la portion à 60g cuit ou opter pour du couscous de maïs / riz pour un repas 100% vert.",
                isCustom = false
            ),
            LocalProductEntity(
                barcode = "611100000004",
                productName = "Huile d'olive extra vierge Terroir",
                brand = "Zit Zitoun Maroc",
                ingredientsText = "100% huile d'olive vierge extra pressée à froid",
                risk = FodmapRisk.GREEN,
                flaggedTriggers = "",
                primaryFodmapSubgroup = "None",
                caloriesPer100g = 884f,
                proteinPer100g = 0f,
                carbsPer100g = 0f,
                fatPer100g = 100f,
                notes = "Pure graisse mono-insaturée. Idéale pour infuser avec des gousses d'ail (l'allicine n'est pas soluble dans l'huile, donnant le goût sans les FODMAPs!).",
                isCustom = false
            ),
            LocalProductEntity(
                barcode = "611100000005",
                productName = "Raibi Jamila Grenadine",
                brand = "Centrale Danone",
                ingredientsText = "Lait pasteurisé écrémé, sucre, sirop de grenadine, amidon modifié, ferments lactiques.",
                risk = FodmapRisk.RED,
                flaggedTriggers = "High-lactose milk powder, Sucre/Sirop",
                primaryFodmapSubgroup = "Lactose & Disaccharides",
                caloriesPer100g = 85f,
                proteinPer100g = 2.5f,
                carbsPer100g = 16.0f,
                fatPer100g = 1.5f,
                notes = "Boisson lactée très riche en lactose et sucres rapides. Déconseillée en phase d'élimination sauf prise de lactase.",
                isCustom = false
            )
        )
    }
}
