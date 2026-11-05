package com.fodmapbulk.app

import android.app.Application
import com.fodmapbulk.app.data.local.AppDatabase
import com.fodmapbulk.app.data.remote.NetworkModule
import com.fodmapbulk.app.data.repository.FoodRepository
import com.fodmapbulk.app.data.repository.ProductScannerRepository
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
    val openFoodFactsApi = NetworkModule.provideApi()
    val scannerRepository = ProductScannerRepository(openFoodFactsApi, FodmapRuleEngine, database.localProductDao())
    val groceryDao = database.groceryDao()
    val dayPlanDao = database.dayPlanDao()
    val budgetDao = database.budgetDao()
    val userSettingsDao = database.userSettingsDao()
}
