package com.fodmapbulk.app.data.local

import androidx.room.Dao
import androidx.room.Delete
import androidx.room.Entity
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.PrimaryKey
import androidx.room.Query
import androidx.room.Update
import com.fodmapbulk.app.domain.model.FodmapRisk
import kotlinx.coroutines.flow.Flow

@Entity(tableName = "grocery_items")
data class GroceryItemEntity(
    @PrimaryKey(autoGenerate = true)
    val id: Long = 0,
    val name: String,
    val quantity: String = "1",
    val category: String = "General",
    val estimatedPrice: Double? = null,
    val risk: FodmapRisk = FodmapRisk.GREEN,
    val isBought: Boolean = false,
    val notes: String? = null,
    val createdAt: Long = System.currentTimeMillis()
)

@Entity(tableName = "grocery_notes")
data class GroceryNoteEntity(
    @PrimaryKey
    val id: Long = 1,
    val title: String = "Quick Grocery Notes",
    val markdownContent: String = "",
    val updatedAt: Long = System.currentTimeMillis()
)

@Dao
interface GroceryDao {
    @Query("SELECT * FROM grocery_items ORDER BY isBought ASC, createdAt DESC")
    fun getAllItems(): Flow<List<GroceryItemEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertItem(item: GroceryItemEntity): Long

    @Update
    suspend fun updateItem(item: GroceryItemEntity)

    @Delete
    suspend fun deleteItem(item: GroceryItemEntity)

    @Query("DELETE FROM grocery_items WHERE isBought = 1")
    suspend fun clearBoughtItems()

    @Query("SELECT * FROM grocery_notes WHERE id = :id LIMIT 1")
    suspend fun getNote(id: Long = 1): GroceryNoteEntity?

    @Query("SELECT * FROM grocery_notes WHERE id = :id LIMIT 1")
    fun getNoteFlow(id: Long = 1): Flow<GroceryNoteEntity?>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun saveNote(note: GroceryNoteEntity)
}
