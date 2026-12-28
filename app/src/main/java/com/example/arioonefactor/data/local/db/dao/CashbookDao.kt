package com.example.arioonefactor.data.local.db.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.Query
import androidx.room.Update
import com.example.arioonefactor.data.local.db.entities.CashbookEntry
import kotlinx.coroutines.flow.Flow

@Dao
interface CashbookDao {

    @Insert
    suspend fun insert(entry: CashbookEntry): Long

    @Update
    suspend fun update(entry: CashbookEntry)

    @Query("DELETE FROM CashbookEntry WHERE id = :id")
    suspend fun deleteById(id: Int)

    @Query("SELECT * FROM CashbookEntry WHERE id = :id")
    suspend fun getById(id: Int): CashbookEntry?

    @Query("SELECT * FROM CashbookEntry ORDER BY epochDay DESC, id DESC")
    fun getAll(): Flow<List<CashbookEntry>>

    @Query(
        "SELECT * FROM CashbookEntry WHERE epochDay >= :fromDay AND epochDay <= :toDay " +
            "ORDER BY epochDay DESC, id DESC"
    )
    fun getInRange(fromDay: Long, toDay: Long): Flow<List<CashbookEntry>>

    @Query(
        "SELECT COALESCE(SUM(amountToman), 0) FROM CashbookEntry " +
            "WHERE kind = 'INCOME' AND epochDay >= :fromDay AND epochDay <= :toDay"
    )
    suspend fun sumIncome(fromDay: Long, toDay: Long): Long

    @Query(
        "SELECT COALESCE(SUM(amountToman), 0) FROM CashbookEntry " +
            "WHERE kind = 'EXPENSE' AND epochDay >= :fromDay AND epochDay <= :toDay"
    )
    suspend fun sumExpense(fromDay: Long, toDay: Long): Long

    @Query("SELECT DISTINCT category FROM CashbookEntry WHERE category != '' ORDER BY category")
    fun getCategories(): Flow<List<String>>
}
