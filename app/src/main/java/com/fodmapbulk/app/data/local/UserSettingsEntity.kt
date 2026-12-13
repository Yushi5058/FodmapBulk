package com.fodmapbulk.app.data.local

import androidx.room.Dao
import androidx.room.Entity
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.PrimaryKey
import androidx.room.Query
import kotlinx.coroutines.flow.Flow
import kotlin.math.roundToInt

@Entity(tableName = "user_settings")
data class UserSettingsEntity(
    @PrimaryKey
    val id: Int = 1,
    val age: Int = 25,
    val gender: String = "male", // "male" or "female"
    val heightCm: Float = 178f,
    val weightKg: Float = 72.8f,
    val activityLevel: String = "moderate", // "sedentary", "light", "moderate", "heavy", "athlete"
    val goal: String = "lean_bulk", // "maintenance", "lean_bulk", "aggressive_bulk", "cut"
    val surplusCalories: Int = 300,
    val numberOfMeals: Int = 5, // 3, 4, 5, or 6
    val themeMode: String = "system", // "system", "dark", "light"
    val currency: String = "MAD", // "MAD", "EUR", "USD"
    val units: String = "metric", // "metric", "imperial"
    val notificationsEnabled: Boolean = true,
    val mealSpacingAlertHours: Int = 3,
    // Manual macro targets. A value of 0 falls back to the TDEE-derived estimate.
    val customTargetCalories: Int = 3000,
    val customTargetProtein: Int = 150,
    val customTargetCarbs: Int = 430,
    val customTargetFat: Int = 80
) {
    fun calculateBmr(): Float {
        // Mifflin-St Jeor formula
        return if (gender.equals("male", ignoreCase = true)) {
            (10f * weightKg) + (6.25f * heightCm) - (5f * age) + 5f
        } else {
            (10f * weightKg) + (6.25f * heightCm) - (5f * age) - 161f
        }
    }

    fun getActivityMultiplier(): Float {
        return when (activityLevel.lowercase()) {
            "sedentary" -> 1.2f
            "light" -> 1.375f
            "moderate" -> 1.55f
            "heavy" -> 1.725f
            "athlete" -> 1.9f
            else -> 1.55f
        }
    }

    fun calculateTdee(): Int {
        return (calculateBmr() * getActivityMultiplier()).roundToInt()
    }

    fun getEffectiveTargetCalories(): Int {
        if (customTargetCalories > 0) return customTargetCalories
        val baseTdee = calculateTdee()
        return when (goal.lowercase()) {
            "maintenance" -> baseTdee
            "lean_bulk" -> baseTdee + surplusCalories
            "aggressive_bulk" -> baseTdee + 500
            "cut" -> (baseTdee - 400).coerceAtLeast(1400)
            else -> baseTdee + surplusCalories
        }
    }

    fun getEffectiveTargetProtein(): Int {
        if (customTargetProtein > 0) return customTargetProtein
        // 2.0g per kg bodyweight for sports lean bulking
        return (weightKg * 2.0f).roundToInt()
    }

    fun getEffectiveTargetFat(): Int {
        if (customTargetFat > 0) return customTargetFat
        // ~0.9g per kg bodyweight
        return (weightKg * 0.95f).roundToInt()
    }

    fun getEffectiveTargetCarbs(): Int {
        if (customTargetCarbs > 0) return customTargetCarbs
        val totalCals = getEffectiveTargetCalories()
        val proteinCals = getEffectiveTargetProtein() * 4
        val fatCals = getEffectiveTargetFat() * 9
        val remainingCals = (totalCals - proteinCals - fatCals).coerceAtLeast(400)
        return (remainingCals / 4f).roundToInt()
    }

    companion object {
        fun default(): UserSettingsEntity = UserSettingsEntity()
    }
}

@Dao
interface UserSettingsDao {
    @Query("SELECT * FROM user_settings WHERE id = 1 LIMIT 1")
    fun getSettingsFlow(): Flow<UserSettingsEntity?>

    @Query("SELECT * FROM user_settings WHERE id = 1 LIMIT 1")
    suspend fun getSettings(): UserSettingsEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertSettings(settings: UserSettingsEntity)
}

