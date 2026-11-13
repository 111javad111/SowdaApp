package com.example.arioonefactor.data.local.db.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.Query
import com.example.arioonefactor.data.local.db.entities.Receipt
import kotlinx.coroutines.flow.Flow


@Dao
interface ReceiptDao {
    @Insert
    suspend fun insertReceipt(receipt: Receipt): Long

    @Query("SELECT * FROM Receipt")
    fun getReceipts(): Flow<List<Receipt>>

    @Query("SELECT * FROM Receipt WHERE id = :id")
    fun getReceiptById(id: Int): Flow<Receipt?>

    @Query("SELECT MAX(receiptNumber) FROM Receipt")
    suspend fun getLastReceiptNumber(): Int?

    @Query("SELECT * FROM Receipt WHERE buyerId = :id")
    fun getReceiptCustomer(id: Int): Flow<List<Receipt>>

    @Query("DELETE FROM Receipt WHERE id = :id")
    suspend fun deleteReceiptById(id: Int)
}