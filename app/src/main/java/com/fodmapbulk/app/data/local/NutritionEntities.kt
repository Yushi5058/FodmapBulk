package com.fodmapbulk.app.data.local

import androidx.room.Dao
import androidx.room.Entity
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import kotlinx.coroutines.flow.Flow

/**
 * Favorites point at a stable food source. Today only local products exist, but the
 * source type keeps the door open for catalog foods without duplicating rows.
 */
@Entity(tableName = "food_favorites", primaryKeys = ["sourceType", "sourceId"])
data class FoodFavoriteEntity(
    val sourceType: String,
    val sourceId: String,
    val createdAt: Long = System.currentTimeMillis()
)

data class RecentFoodRow(
    val foodSourceId: String,
    val lastLoggedAt: Long
)

@Dao
interface FoodFavoriteDao {
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(favorite: FoodFavoriteEntity)

    @Query("DELETE FROM food_favorites WHERE sourceType = :sourceType AND sourceId = :sourceId")
    suspend fun delete(sourceType: String, sourceId: String)

    @Query("SELECT EXISTS(SELECT 1 FROM food_favorites WHERE sourceType = :sourceType AND sourceId = :sourceId)")
    fun observeIsFavorite(sourceType: String, sourceId: String): Flow<Boolean>

    @Query("SELECT EXISTS(SELECT 1 FROM food_favorites WHERE sourceType = :sourceType AND sourceId = :sourceId)")
    suspend fun isFavorite(sourceType: String, sourceId: String): Boolean

    @Query(
        """
        SELECT p.* FROM local_products p
        INNER JOIN food_favorites f
            ON f.sourceId = p.barcode AND f.sourceType = 'LOCAL_PRODUCT'
        ORDER BY f.createdAt DESC
        """
    )
    fun observeFavoriteProducts(): Flow<List<LocalProductEntity>>

    @Query(
        """
        SELECT foodSourceId, MAX(timestamp) AS lastLoggedAt
        FROM day_plan_meals
        WHERE foodSourceType = 'LOCAL_PRODUCT' AND foodSourceId IS NOT NULL
        GROUP BY foodSourceId
        ORDER BY lastLoggedAt DESC
        LIMIT :limit
        """
    )
    fun observeRecentFoodRows(limit: Int = 10): Flow<List<RecentFoodRow>>

    @Query(
        """
        SELECT p.* FROM local_products p
        INNER JOIN (
            SELECT foodSourceId AS sid, MAX(timestamp) AS lastLoggedAt
            FROM day_plan_meals
            WHERE foodSourceType = 'LOCAL_PRODUCT' AND foodSourceId IS NOT NULL
            GROUP BY foodSourceId
            ORDER BY lastLoggedAt DESC
            LIMIT :limit
        ) r ON p.barcode = r.sid
        ORDER BY r.lastLoggedAt DESC
        """
    )
    fun observeRecentProducts(limit: Int = 10): Flow<List<LocalProductEntity>>
}
