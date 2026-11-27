package com.example.arioonefactor.data.local.db.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.Query
import androidx.room.Update
import com.example.arioonefactor.data.local.db.entities.CashEntry
import com.example.arioonefactor.data.local.db.entities.CashSummary
import kotlinx.coroutines.flow.Flow

@Dao
interface CashEntryDao {
    @Insert suspend fun insert(entry: CashEntry): Long
    @Update suspend fun update(entry: CashEntry): Int
    @Query("DELETE FROM CashEntry WHERE id = :id") suspend fun delete(id: Long): Int

    @Query("""SELECT * FROM CashEntry
        WHERE date BETWEEN :from AND :to AND (:kind = -1 OR income = :kind)
        AND (title LIKE :search ESCAPE '\' OR category LIKE :search ESCAPE '\' OR note LIKE :search ESCAPE '\')
        ORDER BY date DESC, id DESC LIMIT :limit OFFSET :offset""")
    fun observe(from: String, to: String, kind: Int, search: String, limit: Int, offset: Int): Flow<List<CashEntry>>

    @Query("""SELECT COALESCE(SUM(CASE WHEN income = 1 THEN amount ELSE 0 END), 0) AS income,
        COALESCE(SUM(CASE WHEN income = 0 THEN amount ELSE 0 END), 0) AS expense, COUNT(*) AS count
        FROM CashEntry WHERE date BETWEEN :from AND :to AND (:kind = -1 OR income = :kind)
        AND (title LIKE :search ESCAPE '\' OR category LIKE :search ESCAPE '\' OR note LIKE :search ESCAPE '\')""")
    fun summary(from: String, to: String, kind: Int, search: String): Flow<CashSummary>

    // Keyset pagination makes a large export bounded in memory and stable against new inserts.
    @Query("SELECT COALESCE(MAX(id), 0) FROM CashEntry") suspend fun lastId(): Long
    @Query("""SELECT * FROM CashEntry WHERE id > :after AND id <= :last
        AND date BETWEEN :from AND :to AND (:kind = -1 OR income = :kind)
        AND (title LIKE :search ESCAPE '\' OR category LIKE :search ESCAPE '\' OR note LIKE :search ESCAPE '\')
        ORDER BY id LIMIT 500""")
    suspend fun exportPage(from: String, to: String, kind: Int, search: String, after: Long, last: Long): List<CashEntry>
}
