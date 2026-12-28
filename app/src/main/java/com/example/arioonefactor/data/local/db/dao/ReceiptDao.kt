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

    @Query("SELECT * FROM Receipt ORDER BY id DESC")
    fun getReceipts(): Flow<List<Receipt>>

    @Query("SELECT * FROM Receipt WHERE id = :id")
    fun getReceiptById(id: Int): Flow<Receipt?>

    /** Must only be called inside the recording transaction (InvoiceRepository). */
    @Query("SELECT MAX(receiptNumber) FROM Receipt")
    suspend fun getLastReceiptNumber(): Int?

    @Query("SELECT * FROM Receipt WHERE buyerId = :id ORDER BY id ASC")
    fun getReceiptCustomer(id: Int): Flow<List<Receipt>>

    @Query("DELETE FROM Receipt WHERE id = :id")
    suspend fun deleteReceiptById(id: Int)

    // ── v5 additions ────────────────────────────────────────────────────────

    @Query(
        "SELECT * FROM Receipt WHERE status = 'ACTIVE' AND " +
            "(buyerName LIKE '%' || :q || '%' OR recNum LIKE '%' || :q || '%') " +
            "ORDER BY id DESC"
    )
    fun searchActiveReceipts(q: String): Flow<List<Receipt>>

    @Query("SELECT * FROM Receipt WHERE buyerId = :id AND status = 'ACTIVE' ORDER BY id ASC")
    fun getActiveReceiptsForCustomer(id: Int): Flow<List<Receipt>>

    /** Σ(final − paid) over active receipts = balance contributed by invoices. */
    @Query(
        "SELECT COALESCE(SUM(finalAmount - paymentAmount), 0) FROM Receipt " +
            "WHERE buyerId = :id AND status = 'ACTIVE'"
    )
    suspend fun sumInvoiceBalanceForCustomer(id: Int): Long

    @Query(
        "SELECT COALESCE(SUM(finalAmount), 0) FROM Receipt " +
            "WHERE status = 'ACTIVE' AND createdAt >= :fromMillis AND createdAt < :toMillis"
    )
    suspend fun sumFinalInRange(fromMillis: Long, toMillis: Long): Long

    @Query(
        "SELECT COALESCE(SUM(paymentAmount), 0) FROM Receipt " +
            "WHERE status = 'ACTIVE' AND createdAt >= :fromMillis AND createdAt < :toMillis"
    )
    suspend fun sumPaidInRange(fromMillis: Long, toMillis: Long): Long

    @Query(
        "SELECT COUNT(*) FROM Receipt " +
            "WHERE status = 'ACTIVE' AND createdAt >= :fromMillis AND createdAt < :toMillis"
    )
    suspend fun countInRange(fromMillis: Long, toMillis: Long): Int

    @Query(
        "SELECT * FROM Receipt WHERE id = :id"
    )
    suspend fun getReceiptOnce(id: Int): Receipt?

    @Query("UPDATE Receipt SET status = 'CANCELLED', cancelledAt = :atMillis, cancelReason = :reason WHERE id = :id")
    suspend fun cancelReceipt(id: Int, atMillis: Long, reason: String?)
}
