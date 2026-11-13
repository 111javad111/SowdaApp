package com.example.arioonefactor.data.local.db.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.Query
import com.example.arioonefactor.data.local.db.entities.Amount
import kotlinx.coroutines.flow.Flow

@Dao
interface AmountDao {
    @Insert
    suspend fun insertAmount(amount: Amount): Long

    @Query("SELECT * FROM Amount WHERE userId = :id")
    fun getAmount(id: Int): Flow<List<Amount>>
}