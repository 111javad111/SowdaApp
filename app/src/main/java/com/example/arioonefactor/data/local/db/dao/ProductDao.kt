package com.example.arioonefactor.data.local.db.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.Query
import androidx.room.Update
import com.example.arioonefactor.data.local.db.entities.Buyer
import com.example.arioonefactor.data.local.db.entities.Product
import kotlinx.coroutines.flow.Flow


@Dao
interface ProductDao {
    @Insert
    suspend fun insertProduct(seller: Product): Long

    @Query("SELECT * FROM Product")
    fun getProducts(): Flow<List<Product>>

    @Query("SELECT * FROM Product WHERE id = :id")
    suspend fun getProduct(id: Int): Product?

    @Query("DELETE FROM Product WHERE id = :id")
    suspend fun deleteProductById(id: Int)

    @Update
    suspend fun updateProduct(product: Product)
}