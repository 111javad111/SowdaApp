package com.example.arioonefactor.data.local.db.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.Query
import androidx.room.Update
import com.example.arioonefactor.data.local.db.entities.PurchaseRecord
import kotlinx.coroutines.flow.Flow

@Dao
interface PurchaseDao {

    @Insert
    suspend fun insert(record: PurchaseRecord): Long

    @Update
    suspend fun update(record: PurchaseRecord)

    @Query("DELETE FROM PurchaseRecord WHERE id = :id")
    suspend fun deleteById(id: Int)

    @Query("SELECT * FROM PurchaseRecord WHERE id = :id")
    suspend fun getById(id: Int): PurchaseRecord?

    @Query("SELECT * FROM PurchaseRecord ORDER BY epochDay DESC, id DESC")
    fun getAll(): Flow<List<PurchaseRecord>>

    @Query("SELECT * FROM PurchaseRecord WHERE buyerId = :buyerId ORDER BY epochDay DESC, id DESC")
    fun getForBuyer(buyerId: Int): Flow<List<PurchaseRecord>>

    /** Open supplier payables = Σ(amount − paid). */
    @Query("SELECT COALESCE(SUM(amountToman - paidToman), 0) FROM PurchaseRecord")
    suspend fun sumOpenPayable(): Long

    @Query(
        "SELECT COALESCE(SUM(amountToman), 0) FROM PurchaseRecord " +
            "WHERE epochDay >= :fromDay AND epochDay <= :toDay"
    )
    suspend fun sumPurchasesInRange(fromDay: Long, toDay: Long): Long
}
