package com.example.arioonefactor.data.local.db.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.Query
import androidx.room.Update
import com.example.arioonefactor.data.local.db.entities.PurchaseReminder
import kotlinx.coroutines.flow.Flow

@Dao
interface ReminderDao {

    @Insert
    suspend fun insert(reminder: PurchaseReminder): Long

    @Update
    suspend fun update(reminder: PurchaseReminder)

    @Query("DELETE FROM PurchaseReminder WHERE id = :id")
    suspend fun deleteById(id: Int)

    @Query("SELECT * FROM PurchaseReminder WHERE id = :id")
    suspend fun getById(id: Int): PurchaseReminder?

    @Query("SELECT * FROM PurchaseReminder ORDER BY done ASC, epochDay ASC, id DESC")
    fun getAll(): Flow<List<PurchaseReminder>>

    @Query(
        "SELECT * FROM PurchaseReminder WHERE done = 0 AND epochDay >= :fromDay AND epochDay <= :toDay " +
            "ORDER BY epochDay ASC"
    )
    suspend fun getPendingBetween(fromDay: Long, toDay: Long): List<PurchaseReminder>

    @Query("UPDATE PurchaseReminder SET done = :done WHERE id = :id")
    suspend fun setDone(id: Int, done: Boolean)
}
