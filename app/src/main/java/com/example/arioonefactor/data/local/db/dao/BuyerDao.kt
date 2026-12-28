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

    @Query("SELECT * FROM Buyer ORDER BY id DESC")
    fun getBuyers(): Flow<List<Buyer>>

    @Query("SELECT * FROM Buyer WHERE id = :id")
    suspend fun getBuyer(id: Int): Buyer?

    @Query("SELECT * FROM Buyer WHERE id = :id")
    fun getBuyerFlow(id: Int): Flow<Buyer?>

    @Query("DELETE FROM Buyer WHERE id = :id")
    suspend fun deleteBuyerById(id: Int)

    @Update
    suspend fun updateBuyer(buyer: Buyer)

    // ── v5 additions ────────────────────────────────────────────────────────

    @Query(
        "SELECT * FROM Buyer WHERE buyerName LIKE '%' || :q || '%' " +
            "OR buyerPhone LIKE '%' || :q || '%' ORDER BY buyerName ASC"
    )
    fun searchBuyers(q: String): Flow<List<Buyer>>

    /** Total receivable across customers (denormalised cache, kept in sync transactionally). */
    @Query("SELECT COALESCE(SUM(buyerDebt), 0) FROM Buyer WHERE buyerDebt > 0")
    suspend fun sumReceivables(): Long

    /** Total payable to customers (overpayments) as a positive number. */
    @Query("SELECT COALESCE(SUM(-buyerDebt), 0) FROM Buyer WHERE buyerDebt < 0")
    suspend fun sumPayablesToCustomers(): Long

    @Query("SELECT COUNT(*) FROM Buyer WHERE buyerDebt > 0")
    suspend fun countDebtors(): Int
}
