package com.example.arioonefactor.data.local.db.dao

import androidx.room.Dao
import androidx.room.Delete
import androidx.room.Insert
import androidx.room.Query
import androidx.room.Update
import com.example.arioonefactor.data.local.db.entities.Seller
import kotlinx.coroutines.flow.Flow


@Dao
interface SellerDao {

    @Insert
    suspend fun insertSeller(seller: Seller): Long

    @Query("SELECT * FROM Seller LIMIT 1")
    fun getSeller(): Flow<Seller?>

    @Delete
    suspend fun deleteSeller(seller: Seller)

    @Update
    suspend fun updateSeller(seller: Seller)
}