package com.fodmapbulk.app

import android.app.Application
import com.fodmapbulk.app.data.local.AppDatabase
import com.fodmapbulk.app.data.remote.NetworkModule
import com.fodmapbulk.app.data.repository.FoodRepository
import com.fodmapbulk.app.data.repository.ProductScannerRepository
import com.fodmapbulk.app.data.repository.ProgressRepository
import com.fodmapbulk.app.domain.engine.FodmapRuleEngine

class FodmapBulkApp : Application() {
    lateinit var container: AppContainer
        private set

    override fun onCreate() {
        super.onCreate()
        instance = this
        container = AppContainer(this)
    }

    companion object {
        lateinit var instance: FodmapBulkApp
            private set
        val container: AppContainer
            get() = instance.container
    }
}

class AppContainer(context: android.content.Context) {
    val database = AppDatabase.getDatabase(context)
    val foodRepository = FoodRepository(database.foodDao())
    val mealPlanRepository = com.fodmapbulk.app.data.repository.MealPlanRepository(database.dayPlanDao(), database.mealLogDao())
    val groceryRepository = com.fodmapbulk.app.data.repository.GroceryRepository(database.groceryDao(), database.dayPlanDao())
    val openFoodFactsApi = NetworkModule.provideApi()
    val scannerRepository = ProductScannerRepository(openFoodFactsApi, FodmapRuleEngine, database.localProductDao())
    val groceryDao = database.groceryDao()
    val dayPlanDao = database.dayPlanDao()
    val mealLogDao = database.mealLogDao()
    val budgetDao = database.budgetDao()
    val userSettingsDao = database.userSettingsDao()
    val savedMealDao = database.savedMealDao()
    val challengeStateDao = database.challengeStateDao()
    val dailyMetricsDao = database.dailyMetricsDao()
    val workoutDao = database.workoutDao()
    val workoutTemplateDao = database.workoutTemplateDao()
    val workoutProgressDao = database.workoutProgressDao()
    val workoutRepository = com.fodmapbulk.app.data.repository.WorkoutRepository(
        database.workoutDao(),
        database.workoutTemplateDao(),
        database.workoutProgressDao()
    )
    val foodFavoriteDao = database.foodFavoriteDao()
    val nutritionRepository = com.fodmapbulk.app.data.repository.NutritionRepository(
        database.localProductDao(),
        database.foodFavoriteDao(),
        database.dayPlanDao()
    )
    val reintroTrialDao = database.reintroTrialDao()
    val reintroRepository = com.fodmapbulk.app.data.repository.ReintroRepository(database.reintroTrialDao())
    val openFitnessPalRepository = com.fodmapbulk.app.data.repository.OpenFitnessPalRepository(null, database.localProductDao(), database.foodDao())
    val progressRepository = ProgressRepository(database.mealLogDao(), database.weightDao())
}
