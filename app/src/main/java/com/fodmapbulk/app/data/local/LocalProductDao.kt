package com.fodmapbulk.app.data.local

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import kotlinx.coroutines.flow.Flow

@Dao
interface LocalProductDao {
    @Query("SELECT * FROM local_products WHERE barcode = :barcode LIMIT 1")
    suspend fun getByBarcode(barcode: String): LocalProductEntity?

    @Query("SELECT * FROM local_products WHERE productName LIKE '%' || :query || '%' OR IFNULL(brand,'') LIKE '%' || :query || '%' ORDER BY productName ASC")
    fun searchProducts(query: String): Flow<List<LocalProductEntity>>

    @Query("SELECT * FROM local_products WHERE productName LIKE '%' || :query || '%' OR IFNULL(brand,'') LIKE '%' || :query || '%' ORDER BY productName ASC")
    suspend fun searchDirect(query: String): List<LocalProductEntity>

    @Query("SELECT * FROM local_products ORDER BY productName ASC")
    fun getAllProducts(): Flow<List<LocalProductEntity>>

    @Query("SELECT * FROM local_products ORDER BY productName ASC")
    suspend fun getAllProductsDirect(): List<LocalProductEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertOrUpdate(product: LocalProductEntity)

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insertAll(products: List<LocalProductEntity>)

    @Query("DELETE FROM local_products WHERE barcode = :barcode")
    suspend fun deleteByBarcode(barcode: String)

    @Query("SELECT * FROM local_products WHERE isCustom = 1 ORDER BY updatedAt DESC, productName ASC")
    fun observeCustomProducts(): Flow<List<LocalProductEntity>>

    @Query("SELECT COUNT(*) FROM local_products")
    suspend fun count(): Int
}
