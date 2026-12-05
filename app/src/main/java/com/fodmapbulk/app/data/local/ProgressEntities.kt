package com.fodmapbulk.app.data.local

import androidx.room.Dao
import androidx.room.Entity
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.PrimaryKey
import androidx.room.Query
import kotlinx.coroutines.flow.Flow

@Entity(tableName = "weight_entries")
data class WeightEntryEntity(
    @PrimaryKey
    val date: String, // YYYY-MM-DD
    val weightKg: Float,
    val note: String? = null,
    val createdAt: Long = System.currentTimeMillis()
)

data class DailyNutritionAggregate(
    val date: String,
    val calories: Float,
    val protein: Float,
    val carbs: Float,
    val fat: Float,
    val stackingLoad: Float,
    val mealCount: Int
)

@Dao
interface WeightDao {
    @Query("SELECT * FROM weight_entries ORDER BY date ASC")
    fun observeWeights(): Flow<List<WeightEntryEntity>>

    @Query("SELECT * FROM weight_entries ORDER BY date ASC")
    suspend fun getAllWeights(): List<WeightEntryEntity>

    @Query("SELECT COUNT(*) FROM weight_entries")
    suspend fun count(): Int

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(entry: WeightEntryEntity)

    @Query("DELETE FROM weight_entries WHERE date = :date")
    suspend fun delete(date: String)

    @Query("SELECT * FROM weight_entries WHERE date BETWEEN :fromDate AND :toDate ORDER BY date ASC")
    suspend fun getBetween(fromDate: String, toDate: String): List<WeightEntryEntity>
}
