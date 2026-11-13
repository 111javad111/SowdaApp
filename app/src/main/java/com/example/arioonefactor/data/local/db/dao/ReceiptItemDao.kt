package com.example.arioonefactor.data.local.db.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.Query
import com.example.arioonefactor.data.local.db.entities.ReceiptItem
import kotlinx.coroutines.flow.Flow


@Dao
interface ReceiptItemDao {
    @Insert
    suspend fun insertReceiptItem(receiptItem: ReceiptItem): Long

    @Query("SELECT * FROM ReceiptItem")
    fun getReceiptItems(): Flow<List<ReceiptItem>>

    @Query("SELECT * FROM ReceiptItem WHERE receiptId = :id")
    fun getReceiptItems(id: Int?): Flow<List<ReceiptItem>>

    @Query("SELECT * FROM ReceiptItem WHERE productName = :name")
    fun getReceiptItems(name: String): Flow<List<ReceiptItem>>

    @Query("DELETE FROM ReceiptItem WHERE receiptId = :id")
    suspend fun deleteReceiptItemById(id: Int)
}
