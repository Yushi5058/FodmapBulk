package com.fodmapbulk.app.data.local

import androidx.room.Dao
import androidx.room.Delete
import androidx.room.Entity
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.PrimaryKey
import androidx.room.Query
import kotlinx.coroutines.flow.Flow

@Entity(tableName = "budget_expenses")
data class BudgetExpenseEntity(
    @PrimaryKey(autoGenerate = true)
    val id: Long = 0,
    val date: Long = System.currentTimeMillis(),
    val amount: Double,
    val currency: String = "MAD",
    val category: String = "Groceries", // "Groceries", "High-Protein", "Supplements", "Other"
    val note: String? = null
)

@Dao
interface BudgetDao {
    @Query("SELECT * FROM budget_expenses ORDER BY date DESC")
    fun getAllExpenses(): Flow<List<BudgetExpenseEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertExpense(expense: BudgetExpenseEntity): Long

    @Delete
    suspend fun deleteExpense(expense: BudgetExpenseEntity)

    @Query("SELECT SUM(amount) FROM budget_expenses WHERE date >= :sinceTimestamp")
    suspend fun getTotalSince(sinceTimestamp: Long): Double?

    @Query("DELETE FROM budget_expenses")
    suspend fun clearAll()
}
