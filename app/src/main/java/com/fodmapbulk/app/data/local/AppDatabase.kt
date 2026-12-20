package com.fodmapbulk.app.data.local

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase
import com.fodmapbulk.app.domain.model.FodmapRisk
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch
import org.json.JSONArray
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@Database(
    entities = [
        FoodEntity::class,
        LocalProductEntity::class,
        GroceryItemEntity::class,
        FridgeItemEntity::class,
        DayPlanMealEntity::class,
        MealLogEntity::class,
        WeightEntryEntity::class,
        BudgetExpenseEntity::class,
        UserSettingsEntity::class,
        SavedMealEntity::class,
        ChallengeStateEntity::class,
        DailyMetricsEntity::class,
        WorkoutSessionEntity::class,
        WorkoutSetEntity::class,
        FoodFavoriteEntity::class,
        WorkoutTemplateEntity::class,
        WorkoutTemplateExerciseEntity::class,
        WorkoutProgressEntity::class,
        ReintroTrialEntity::class
    ],
    version = 9,
    exportSchema = false
)
abstract class AppDatabase : RoomDatabase() {
    abstract fun foodDao(): FoodDao
    abstract fun localProductDao(): LocalProductDao
    abstract fun groceryDao(): GroceryDao
    abstract fun dayPlanDao(): DayPlanDao
    abstract fun mealLogDao(): MealLogDao
    abstract fun weightDao(): WeightDao
    abstract fun budgetDao(): BudgetDao
    abstract fun userSettingsDao(): UserSettingsDao
    abstract fun savedMealDao(): SavedMealDao
    abstract fun challengeStateDao(): ChallengeStateDao
    abstract fun dailyMetricsDao(): DailyMetricsDao
    abstract fun workoutDao(): WorkoutDao
    abstract fun workoutTemplateDao(): WorkoutTemplateDao
    abstract fun workoutProgressDao(): WorkoutProgressDao
    abstract fun reintroTrialDao(): ReintroTrialDao
    abstract fun foodFavoriteDao(): FoodFavoriteDao

    companion object {
        val MIGRATION_4_5 = object : Migration(4, 5) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS weight_entries (
                        date TEXT NOT NULL PRIMARY KEY,
                        weightKg REAL NOT NULL,
                        note TEXT,
                        createdAt INTEGER NOT NULL
                    )
                    """.trimIndent()
                )
                db.execSQL("CREATE INDEX IF NOT EXISTS index_meal_logs_date ON meal_logs(date)")
                db.execSQL("CREATE INDEX IF NOT EXISTS index_meal_logs_isTomorrowPlan ON meal_logs(isTomorrowPlan)")
                db.execSQL("DROP TABLE IF EXISTS grocery_notes")
            }
        }

        val MIGRATION_5_6 = object : Migration(5, 6) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE local_products ADD COLUMN sugarsPer100g REAL")
                db.execSQL("ALTER TABLE local_products ADD COLUMN fiberPer100g REAL")
                db.execSQL("ALTER TABLE local_products ADD COLUMN sodiumPer100g REAL")
                db.execSQL("ALTER TABLE local_products ADD COLUMN fodmapStatusTag TEXT NOT NULL DEFAULT 'PHASE_1_GREEN'")

                db.execSQL("ALTER TABLE day_plan_meals ADD COLUMN fodmapStatusTag TEXT NOT NULL DEFAULT 'PHASE_1_GREEN'")
                db.execSQL("ALTER TABLE day_plan_meals ADD COLUMN timestamp INTEGER NOT NULL DEFAULT 0")

                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS saved_meals (
                        id INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                        title TEXT NOT NULL,
                        mealType TEXT NOT NULL,
                        foodName TEXT NOT NULL,
                        grams INTEGER NOT NULL,
                        calories REAL NOT NULL,
                        protein REAL NOT NULL,
                        carbs REAL NOT NULL,
                        fat REAL NOT NULL,
                        stackingLoad REAL NOT NULL,
                        risk TEXT NOT NULL,
                        fodmapStatusTag TEXT NOT NULL,
                        createdAt INTEGER NOT NULL
                    )
                    """.trimIndent()
                )

                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS challenge_state (
                        id INTEGER NOT NULL PRIMARY KEY,
                        isActive INTEGER NOT NULL,
                        challengeName TEXT NOT NULL,
                        currentDay INTEGER NOT NULL,
                        startedAtMillis INTEGER NOT NULL,
                        lastDoseAtMillis INTEGER NOT NULL,
                        lastDoseGrams INTEGER NOT NULL,
                        resetWarningMessage TEXT,
                        symptomNotes TEXT NOT NULL
                    )
                    """.trimIndent()
                )

                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS daily_metrics (
                        date TEXT NOT NULL PRIMARY KEY,
                        weightKg REAL,
                        ibsScore INTEGER NOT NULL,
                        leftWristPain INTEGER NOT NULL,
                        shinSoreness INTEGER NOT NULL,
                        sleepHours REAL,
                        bedtime TEXT,
                        wakeTime TEXT,
                        medicationNote TEXT,
                        notes TEXT,
                        updatedAt INTEGER NOT NULL
                    )
                    """.trimIndent()
                )

                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS workout_sessions (
                        id INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                        date TEXT NOT NULL,
                        templateName TEXT NOT NULL,
                        notes TEXT,
                        totalTonnageKg REAL NOT NULL,
                        durationMinutes INTEGER NOT NULL,
                        createdAt INTEGER NOT NULL
                    )
                    """.trimIndent()
                )

                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS workout_sets (
                        id INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                        sessionId INTEGER NOT NULL,
                        exerciseName TEXT NOT NULL,
                        tier TEXT NOT NULL,
                        sets INTEGER NOT NULL,
                        reps INTEGER NOT NULL,
                        amrapReps INTEGER,
                        weightValue REAL NOT NULL,
                        weightUnit TEXT NOT NULL,
                        rpe REAL,
                        completedCleanly INTEGER NOT NULL,
                        progressionHint TEXT,
                        orderIndex INTEGER NOT NULL,
                        FOREIGN KEY(sessionId) REFERENCES workout_sessions(id) ON DELETE CASCADE
                    )
                    """.trimIndent()
                )
                db.execSQL("CREATE INDEX IF NOT EXISTS index_workout_sets_sessionId ON workout_sets(sessionId)")
            }
        }

        /**
         * Nutrition-core schema: servings, food sources/favorites, and editable targets.
         * Additive only so existing diary and workout rows survive the upgrade.
         */
        val MIGRATION_6_7 = object : Migration(6, 7) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE local_products ADD COLUMN servingGrams REAL")
                db.execSQL("ALTER TABLE local_products ADD COLUMN servingLabel TEXT")
                db.execSQL("ALTER TABLE local_products ADD COLUMN source TEXT NOT NULL DEFAULT 'MANUAL'")
                db.execSQL("ALTER TABLE local_products ADD COLUMN isEstimated INTEGER NOT NULL DEFAULT 0")
                db.execSQL("ALTER TABLE local_products ADD COLUMN updatedAt INTEGER NOT NULL DEFAULT 0")

                db.execSQL("ALTER TABLE day_plan_meals ADD COLUMN foodSourceType TEXT")
                db.execSQL("ALTER TABLE day_plan_meals ADD COLUMN foodSourceId TEXT")
                db.execSQL("ALTER TABLE day_plan_meals ADD COLUMN isEstimated INTEGER NOT NULL DEFAULT 0")

                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS food_favorites (
                        sourceType TEXT NOT NULL,
                        sourceId TEXT NOT NULL,
                        createdAt INTEGER NOT NULL,
                        PRIMARY KEY(sourceType, sourceId)
                    )
                    """.trimIndent()
                )

                // Adopt the new default macro targets for untouched legacy profiles only.
                db.execSQL(
                    """
                    UPDATE user_settings
                    SET customTargetCalories = 3000,
                        customTargetProtein = 150,
                        customTargetCarbs = 430,
                        customTargetFat = 80
                    WHERE id = 1
                      AND customTargetCalories = 2850
                      AND customTargetProtein = 140
                      AND customTargetCarbs = 0
                      AND customTargetFat = 0
                    """.trimIndent()
                )
            }
        }

        /**
         * GZCLP template/progression schema. Additive: existing sessions and sets keep
         * working, and new sets remember which progression stage they used.
         */
        val MIGRATION_7_8 = object : Migration(7, 8) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE workout_sets ADD COLUMN stage INTEGER NOT NULL DEFAULT 0")

                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS workout_templates (
                        id TEXT NOT NULL PRIMARY KEY,
                        title TEXT NOT NULL,
                        orderIndex INTEGER NOT NULL,
                        updatedAt INTEGER NOT NULL
                    )
                    """.trimIndent()
                )
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS workout_template_exercises (
                        id INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                        templateId TEXT NOT NULL,
                        exerciseName TEXT NOT NULL,
                        tier TEXT NOT NULL,
                        sets INTEGER NOT NULL,
                        reps INTEGER NOT NULL,
                        amrapReps INTEGER,
                        weightValue REAL NOT NULL,
                        weightUnit TEXT NOT NULL,
                        orderIndex INTEGER NOT NULL,
                        FOREIGN KEY(templateId) REFERENCES workout_templates(id) ON DELETE CASCADE
                    )
                    """.trimIndent()
                )
                db.execSQL(
                    "CREATE INDEX IF NOT EXISTS index_workout_template_exercises_templateId " +
                        "ON workout_template_exercises(templateId)"
                )
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS workout_progress (
                        exerciseName TEXT NOT NULL,
                        tier TEXT NOT NULL,
                        stage INTEGER NOT NULL,
                        weightValue REAL NOT NULL,
                        weightUnit TEXT NOT NULL,
                        amrapBest INTEGER NOT NULL,
                        updatedAt INTEGER NOT NULL,
                        PRIMARY KEY(exerciseName, tier)
                    )
                    """.trimIndent()
                )
            }
        }

        /** FODMAP reintroduction trials (trigger, three escalating doses, three scores). */
        val MIGRATION_8_9 = object : Migration(8, 9) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS reintro_trials (
                        id INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                        triggerName TEXT NOT NULL,
                        fodmapGroup TEXT NOT NULL,
                        startDate TEXT NOT NULL,
                        day1DoseGrams INTEGER NOT NULL,
                        day2DoseGrams INTEGER NOT NULL,
                        day3DoseGrams INTEGER NOT NULL,
                        day1Score INTEGER,
                        day2Score INTEGER,
                        day3Score INTEGER,
                        verdict TEXT NOT NULL,
                        notes TEXT,
                        completedAt INTEGER,
                        createdAt INTEGER NOT NULL
                    )
                    """.trimIndent()
                )
            }
        }

        @Volatile
        private var INSTANCE: AppDatabase? = null

        fun getDatabase(context: Context): AppDatabase {
            INSTANCE?.let { return it }
            return synchronized(this) {
                val existing = INSTANCE
                if (existing != null) {
                    existing
                } else {
                    val built = Room.databaseBuilder(
                        context.applicationContext,
                        AppDatabase::class.java,
                        "fodmap_bulk.db"
                    )
                        .addMigrations(
                            MIGRATION_4_5,
                            MIGRATION_5_6,
                            MIGRATION_6_7,
                            MIGRATION_7_8,
                            MIGRATION_8_9
                        )
                        .addCallback(SeedDatabaseCallback(context.applicationContext))
                        .build()
                    INSTANCE = built
                    built
                }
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
        seedMissingDefaults(appContext)
    }

    private fun seedAll(context: Context) {
        CoroutineScope(SupervisorJob() + Dispatchers.IO).launch {
            val database = AppDatabase.getDatabase(context)

            if (database.foodDao().count() < 80) {
                database.foodDao().insertAll(loadSeedFoods(context))
            }

            if (database.localProductDao().count() == 0) {
                database.localProductDao().insertAll(loadInitialMoroccanProducts())
            }

            if (database.userSettingsDao().getSettings() == null) {
                database.userSettingsDao().insertSettings(UserSettingsEntity.default())
            }

            seedTrackerBaselines(database)
        }
    }

    private fun seedMissingDefaults(context: Context) {
        CoroutineScope(SupervisorJob() + Dispatchers.IO).launch {
            val database = AppDatabase.getDatabase(context)
            // Insert calibrated Moroccan staples without overwriting user edits (OnConflictStrategy.IGNORE)
            database.localProductDao().insertAll(loadInitialMoroccanProducts())
            seedTrackerBaselines(database)
        }
    }

    private suspend fun seedTrackerBaselines(database: AppDatabase) {
        val today = SimpleDateFormat("yyyy-MM-dd", Locale.getDefault()).format(Date())

        if (database.workoutTemplateDao().countTemplates() == 0) {
            val (templates, exercises) = com.fodmapbulk.app.domain.engine.GzclpProgram.defaultTemplates()
            database.workoutTemplateDao().upsertTemplates(templates)
            database.workoutTemplateDao().upsertExercises(exercises)
        }

        if (database.weightDao().count() == 0) {
            database.weightDao().upsert(
                WeightEntryEntity(
                    date = today,
                    weightKg = 72.8f,
                    note = "Seeded baseline morning weight"
                )
            )
        }

        if (database.dailyMetricsDao().getAll().isEmpty()) {
            database.dailyMetricsDao().upsert(
                DailyMetricsEntity(
                    date = today,
                    weightKg = 72.8f,
                    ibsScore = 0,
                    leftWristPain = 0,
                    shinSoreness = 0,
                    sleepHours = 7.5f,
                    notes = "Baseline Phase 1 Elimination check-in"
                )
            )
        }

        if (database.challengeStateDao().getState() == null) {
            database.challengeStateDao().upsert(ChallengeStateEntity())
        }

        if (database.workoutDao().countSessions() == 0) {
            val sets = listOf(
                WorkoutSetEntity(
                    sessionId = 0,
                    exerciseName = "Conventional Barbell Deadlift (Double-Overhand + Straps)",
                    tier = "T1",
                    sets = 5,
                    reps = 3,
                    amrapReps = 3,
                    weightValue = 95f,
                    weightUnit = "kg",
                    rpe = 8.0f,
                    completedCleanly = true,
                    progressionHint = "+2.5–5 kg next session (5x3+ completed)",
                    orderIndex = 0
                ),
                WorkoutSetEntity(
                    sessionId = 0,
                    exerciseName = "Seated Neutral-Grip Dumbbell Shoulder Press",
                    tier = "T2",
                    sets = 3,
                    reps = 10,
                    weightValue = 20f,
                    weightUnit = "kg",
                    rpe = 8.0f,
                    completedCleanly = true,
                    progressionHint = "+2.5 kg next session (3x10 completed)",
                    orderIndex = 1
                ),
                WorkoutSetEntity(
                    sessionId = 0,
                    exerciseName = "Chest-Supported Row Machine (Neutral Grip)",
                    tier = "T3",
                    sets = 3,
                    reps = 15,
                    amrapReps = 18,
                    weightValue = 50f,
                    weightUnit = "kg",
                    completedCleanly = true,
                    progressionHint = "Target >= 25 reps on Set 3 AMRAP to increase load",
                    orderIndex = 2
                ),
                WorkoutSetEntity(
                    sessionId = 0,
                    exerciseName = "V-Grip Lat Pulldown",
                    tier = "T3",
                    sets = 3,
                    reps = 15,
                    amrapReps = 18,
                    weightValue = 120f,
                    weightUnit = "lbs",
                    completedCleanly = true,
                    progressionHint = "Target >= 25 reps on Set 3 AMRAP to increase load",
                    orderIndex = 3
                ),
                WorkoutSetEntity(
                    sessionId = 0,
                    exerciseName = "Dumbbell Hammer Curls (Superset)",
                    tier = "T3",
                    sets = 3,
                    reps = 15,
                    amrapReps = 16,
                    weightValue = 14f,
                    weightUnit = "kg",
                    completedCleanly = true,
                    progressionHint = "Neutral grip — wrist-safe",
                    orderIndex = 4
                ),
                WorkoutSetEntity(
                    sessionId = 0,
                    exerciseName = "Triceps Rope Pushdowns (Superset)",
                    tier = "T3",
                    sets = 3,
                    reps = 15,
                    amrapReps = 18,
                    weightValue = 42.5f,
                    weightUnit = "kg",
                    completedCleanly = true,
                    progressionHint = "Target >= 25 reps on Set 3 AMRAP to increase load",
                    orderIndex = 5
                )
            )
            val totalTonnage = sets.sumOf { it.volumeKg().toDouble() }.toFloat()
            val sessionId = database.workoutDao().insertSession(
                WorkoutSessionEntity(
                    date = today,
                    templateName = "B1",
                    notes = "Seeded latest wrist-safe GZCLP session",
                    totalTonnageKg = totalTonnage,
                    durationMinutes = 65
                )
            )
            database.workoutDao().insertSets(sets.map { it.copy(sessionId = sessionId) })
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
                barcode = "8906068764903",
                productName = "Nutberry Peanut Butter (Green-Lid 400g)",
                brand = "Nutberry",
                ingredientsText = "Roasted peanuts",
                risk = FodmapRisk.GREEN,
                flaggedTriggers = "",
                primaryFodmapSubgroup = "None (Capped <= 32g/day)",
                caloriesPer100g = 626f,
                proteinPer100g = 25.0f,
                carbsPer100g = 19.0f,
                fatPer100g = 50.0f,
                fodmapStatusTag = "CAPPED_GREEN",
                notes = "Capped Green (<= 32 g/day). Calibrated Moroccan pantry staple.",
                isCustom = true
            ),
            LocalProductEntity(
                barcode = "6111240000450",
                productName = "Chergui Sport Protein Yogurt (450g Bottle)",
                brand = "Chergui",
                ingredientsText = "Lactose-free skimmed milk, milk proteins, ferments",
                risk = FodmapRisk.GREEN,
                flaggedTriggers = "",
                primaryFodmapSubgroup = "Lactose-Free",
                caloriesPer100g = 60f,
                proteinPer100g = 8.0f,
                carbsPer100g = 5.29f,
                fatPer100g = 0.71f,
                fodmapStatusTag = "PHASE_1_GREEN",
                notes = "Phase 1 Green (Lactose-Free). 450g bottle = 270 kcal | 36.0g P | 23.8g C | 3.2g F.",
                isCustom = true
            ),
            LocalProductEntity(
                barcode = "6111000000550",
                productName = "Pan-Cooking EVOO (2 Household Tbsp = 6ml / 5.5g)",
                brand = "Moroccan Terroir",
                ingredientsText = "100% extra virgin olive oil",
                risk = FodmapRisk.GREEN,
                flaggedTriggers = "",
                primaryFodmapSubgroup = "None",
                caloriesPer100g = 884f,
                proteinPer100g = 0f,
                carbsPer100g = 0f,
                fatPer100g = 100f,
                fodmapStatusTag = "PHASE_1_GREEN",
                notes = "Phase 1 Green. Default 5.5g serving (2 household tbsp) = 49 kcal | 5.5g F.",
                isCustom = true
            ),
            LocalProductEntity(
                barcode = "6111000000260",
                productName = "Gezzar Grilled Kefta Nature (30 DH / ~260g)",
                brand = "Butcher / Gezzar",
                ingredientsText = "Ground beef, salt, cumin (bla bsla, bla touma, bla chermoula)",
                risk = FodmapRisk.GREEN,
                flaggedTriggers = "",
                primaryFodmapSubgroup = "None",
                caloriesPer100g = 250f,
                proteinPer100g = 19.0f,
                carbsPer100g = 0f,
                fatPer100g = 19.0f,
                fodmapStatusTag = "PHASE_1_GREEN",
                notes = "Phase 1 Green (bla bsla, bla touma, bla chermoula). 260g portion = 650 kcal | 49.4g P | 0g C | 49.4g F.",
                isCustom = true
            ),
            LocalProductEntity(
                barcode = "6111000000300",
                productName = "Plain Rolled Oats (Dry)",
                brand = "Pantry Staple",
                ingredientsText = "100% whole grain rolled oats",
                risk = FodmapRisk.GREEN,
                flaggedTriggers = "",
                primaryFodmapSubgroup = "Fructans / GOS (Capped <= 30g/day)",
                caloriesPer100g = 389f,
                proteinPer100g = 13.2f,
                carbsPer100g = 67.7f,
                fatPer100g = 6.9f,
                fodmapStatusTag = "CAPPED_GREEN",
                notes = "Capped Green (<= 30 g/day dry).",
                isCustom = true
            ),
            LocalProductEntity(
                barcode = "6111000000360",
                productName = "White / Basmati Rice (Dry)",
                brand = "Pantry Staple",
                ingredientsText = "100% white basmati rice",
                risk = FodmapRisk.GREEN,
                flaggedTriggers = "",
                primaryFodmapSubgroup = "None",
                caloriesPer100g = 360f,
                proteinPer100g = 7.0f,
                carbsPer100g = 80.0f,
                fatPer100g = 0.6f,
                fodmapStatusTag = "PHASE_1_GREEN",
                notes = "Phase 1 Green. Zero FODMAP primary bulking carb.",
                isCustom = true
            ),
            LocalProductEntity(
                barcode = "6111000000072",
                productName = "Whole Egg (1 Large ~55g)",
                brand = "Pantry Staple",
                ingredientsText = "Whole chicken egg",
                risk = FodmapRisk.GREEN,
                flaggedTriggers = "",
                primaryFodmapSubgroup = "Sulfur / Portion Capped (<= 4 eggs/day)",
                caloriesPer100g = 131f,
                proteinPer100g = 11.45f,
                carbsPer100g = 0.73f,
                fatPer100g = 8.73f,
                fodmapStatusTag = "CAPPED_GREEN",
                notes = "Capped Green (<= 4/day). 1 large egg (~55g) = 72 kcal | 6.3g P | 0.4g C | 4.8g F.",
                isCustom = true
            ),
            LocalProductEntity(
                barcode = "6111035000100",
                productName = "Perly (Jaouda Nature Sucré / Fromage Frais Sucré 100g)",
                brand = "Jaouda",
                ingredientsText = "Pasteurized milk, cream, sugar, lactic ferments",
                risk = FodmapRisk.AMBER,
                flaggedTriggers = "Lactose",
                primaryFodmapSubgroup = "Lactose",
                caloriesPer100g = 98f,
                proteinPer100g = 7.4f,
                carbsPer100g = 10.8f,
                fatPer100g = 1.8f,
                fodmapStatusTag = "LACTOSE_CHALLENGE",
                notes = "Lactose Challenge food. Use during Perly Lactose Step-Up: Day 1 80g, Day 2 160g, Day 3 240-250g.",
                isCustom = true
            ),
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
                fodmapStatusTag = "HIGH_FODMAP_AVOID",
                notes = "Biscuits croquants marocains à l'anis. Contient de la farine de blé et de l'anis (fructanes). Éviter en Phase 1 ou limiter à 25-30g.",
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
                fodmapStatusTag = "PHASE_1_GREEN",
                notes = "Café pur en grains. Naturellement sans FODMAP.",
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
                fodmapStatusTag = "HIGH_FODMAP_AVOID",
                notes = "Blé dur précuit. Riche en fructanes.",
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
                fodmapStatusTag = "PHASE_1_GREEN",
                notes = "Huile d'olive pure du Maroc. 0 FODMAP.",
                isCustom = false
            )
        )
    }
}
