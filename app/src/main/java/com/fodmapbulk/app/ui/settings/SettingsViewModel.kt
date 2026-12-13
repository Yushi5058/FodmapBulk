package com.fodmapbulk.app.ui.settings

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.fodmapbulk.app.data.local.UserSettingsDao
import com.fodmapbulk.app.data.local.UserSettingsEntity
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

class SettingsViewModel(private val dao: UserSettingsDao) : ViewModel() {

    val settings: StateFlow<UserSettingsEntity> = dao.getSettingsFlow()
        .map { it ?: UserSettingsEntity.default() }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), UserSettingsEntity.default())

    private val _saveMessage = MutableStateFlow<String?>(null)
    val saveMessage: StateFlow<String?> = _saveMessage.asStateFlow()

    /**
     * Single-write profile save. Optional settings args let Profile save everything
     * atomically instead of racing multiple DAO writes from separate coroutines.
     */
    fun updateProfileAndTdee(
        age: Int,
        gender: String,
        heightCm: Float,
        weightKg: Float,
        activityLevel: String,
        goal: String,
        surplusCalories: Int,
        numberOfMeals: Int,
        themeMode: String? = null,
        currency: String? = null,
        units: String? = null,
        notificationsEnabled: Boolean? = null,
        mealSpacingAlertHours: Int? = null,
        targetCalories: Int? = null,
        targetProtein: Int? = null,
        targetCarbs: Int? = null,
        targetFat: Int? = null
    ) {
        viewModelScope.launch {
            val current = settings.value
            val updated = current.copy(
                age = age.coerceIn(15, 100),
                gender = gender,
                heightCm = heightCm.coerceIn(100f, 250f),
                weightKg = weightKg.coerceIn(30f, 250f),
                activityLevel = activityLevel,
                goal = goal,
                surplusCalories = surplusCalories.coerceIn(0, 1000),
                numberOfMeals = numberOfMeals.coerceIn(3, 6),
                themeMode = themeMode ?: current.themeMode,
                currency = currency ?: current.currency,
                units = units ?: current.units,
                notificationsEnabled = notificationsEnabled ?: current.notificationsEnabled,
                mealSpacingAlertHours = mealSpacingAlertHours ?: current.mealSpacingAlertHours,
                customTargetCalories = (targetCalories ?: current.customTargetCalories).coerceIn(0, 10000),
                customTargetProtein = (targetProtein ?: current.customTargetProtein).coerceIn(0, 1000),
                customTargetCarbs = (targetCarbs ?: current.customTargetCarbs).coerceIn(0, 1500),
                customTargetFat = (targetFat ?: current.customTargetFat).coerceIn(0, 500)
            )
            dao.insertSettings(updated)
            _saveMessage.update { "✓ Profile saved! Plan adjusted to ${updated.getEffectiveTargetCalories()} kcal across ${updated.numberOfMeals} meals." }
        }
    }

    fun updateAppearance(themeMode: String) {
        viewModelScope.launch {
            val current = settings.value
            dao.insertSettings(current.copy(themeMode = themeMode))
            _saveMessage.update { "✓ Appearance saved" }
        }
    }

    fun updateGeneral(currency: String, units: String) {
        viewModelScope.launch {
            val current = settings.value
            dao.insertSettings(current.copy(currency = currency, units = units))
            _saveMessage.update { "✓ General preferences updated" }
        }
    }

    fun updateNotifications(enabled: Boolean, spacingHours: Int) {
        viewModelScope.launch {
            val current = settings.value
            dao.insertSettings(current.copy(notificationsEnabled = enabled, mealSpacingAlertHours = spacingHours))
            _saveMessage.update { "✓ Notification settings saved" }
        }
    }

    fun clearMessage() {
        _saveMessage.update { null }
    }

    class Factory(private val dao: UserSettingsDao) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T {
            if (modelClass.isAssignableFrom(SettingsViewModel::class.java)) {
                return SettingsViewModel(dao) as T
            }
            throw IllegalArgumentException("Unknown ViewModel class: ${modelClass.name}")
        }
    }
}
