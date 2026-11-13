package com.example.arioonefactor.data.local.db.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.Query
import androidx.room.Update
import com.example.arioonefactor.data.local.db.entities.Buyer
import kotlinx.coroutines.flow.Flow


@Dao
interface BuyerDao {

    @Insert
    suspend fun insertBuyer(buyer: Buyer): Long

    @Query("SELECT * FROM Buyer")
    fun getBuyers(): Flow<List<Buyer>>

    @Query("SELECT * FROM Buyer WHERE id = :id")
    suspend fun getBuyer(id: Int): Buyer?

    @Query("DELETE FROM Buyer WHERE id = :id")
    suspend fun deleteBuyerById(id: Int)

    @Update
    suspend fun updateBuyer(buyer: Buyer)
}