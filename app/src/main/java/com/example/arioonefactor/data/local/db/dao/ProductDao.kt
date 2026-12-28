package com.example.arioonefactor.data.local.db.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.Query
import androidx.room.Update
import com.example.arioonefactor.data.local.db.entities.Product
import kotlinx.coroutines.flow.Flow

/** Category row for product catalogue chips (Stitch `sowda_products`). */
data class ProductTypeCount(val type: String, val count: Int)

@Dao
interface ProductDao {
    @Insert
    suspend fun insertProduct(seller: Product): Long

    @Query("SELECT * FROM Product ORDER BY id DESC")
    fun getProducts(): Flow<List<Product>>

    @Query("SELECT * FROM Product WHERE id = :id")
    suspend fun getProduct(id: Int): Product?

    @Query("DELETE FROM Product WHERE id = :id")
    suspend fun deleteProductById(id: Int)

    @Update
    suspend fun updateProduct(product: Product)

    // ── v5 additions ────────────────────────────────────────────────────────

    @Query(
        "SELECT * FROM Product WHERE name LIKE '%' || :q || '%' " +
            "OR type LIKE '%' || :q || '%' ORDER BY name ASC"
    )
    fun searchProducts(q: String): Flow<List<Product>>

    @Query("SELECT type AS type, COUNT(*) AS count FROM Product GROUP BY type ORDER BY count DESC")
    fun getTypeCounts(): Flow<List<ProductTypeCount>>

    /** Updates only the tracked-stock text (null clears tracking). */
    @Query("UPDATE Product SET stockQuantity = :stockText WHERE id = :id")
    suspend fun setStockQuantity(id: Int, stockText: String?)
}
