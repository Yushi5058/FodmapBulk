package com.fodmapbulk.app.data.local

import androidx.room.Dao
import androidx.room.Delete
import androidx.room.Entity
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.PrimaryKey
import androidx.room.Query
import androidx.room.Update
import kotlinx.coroutines.flow.Flow

/**
 * A FODMAP reintroduction trial: one trigger food tested over three escalating
 * doses (day 1 -> day 2 -> day 3), each followed by a 0-10 symptom score.
 */
@Entity(tableName = "reintro_trials")
data class ReintroTrialEntity(
    @PrimaryKey(autoGenerate = true)
    val id: Long = 0,
    val triggerName: String,
    val fodmapGroup: String,
    val startDate: String, // YYYY-MM-DD
    val day1DoseGrams: Int,
    val day2DoseGrams: Int,
    val day3DoseGrams: Int,
    val day1Score: Int? = null,
    val day2Score: Int? = null,
    val day3Score: Int? = null,
    val verdict: String = "PENDING", // PENDING | PASS | FAIL | INCONCLUSIVE
    val notes: String? = null,
    val completedAt: Long? = null,
    val createdAt: Long = System.currentTimeMillis()
)

@Dao
interface ReintroTrialDao {
    @Query("SELECT * FROM reintro_trials ORDER BY createdAt DESC")
    fun observeAll(): Flow<List<ReintroTrialEntity>>

    @Query("SELECT * FROM reintro_trials ORDER BY createdAt DESC")
    suspend fun getAll(): List<ReintroTrialEntity>

    @Query("SELECT * FROM reintro_trials WHERE verdict = 'PENDING' ORDER BY createdAt DESC LIMIT 1")
    fun observeActive(): Flow<ReintroTrialEntity?>

    @Query("SELECT * FROM reintro_trials WHERE id = :id LIMIT 1")
    suspend fun getById(id: Long): ReintroTrialEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(trial: ReintroTrialEntity): Long

    @Update
    suspend fun update(trial: ReintroTrialEntity)

    @Delete
    suspend fun delete(trial: ReintroTrialEntity)
}
