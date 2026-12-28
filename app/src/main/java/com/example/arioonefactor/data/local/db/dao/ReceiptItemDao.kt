package com.example.arioonefactor.data.local.db.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.Query
import com.example.arioonefactor.data.local.db.entities.ReceiptItem
import kotlinx.coroutines.flow.Flow

/** Aggregated per-product sales row for the product report (Stitch `_3`). */
data class ProductSalesRow(
    val productName: String,
    val soldQty: Double,
    val soldAmount: Long,
    val returnedQty: Double,
    val returnedAmount: Long,
    val profit: Long
)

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

    /** One-shot variant for use inside transactions (no Flow collection). */
    @Query("SELECT * FROM ReceiptItem WHERE receiptId = :receiptId")
    suspend fun getItemsOnce(receiptId: Int): List<ReceiptItem>

    // ── v5 additions ────────────────────────────────────────────────────────

    @Query(
        "SELECT productName AS productName, " +
            "COALESCE(SUM(CASE WHEN returned = 0 THEN quantity ELSE 0 END), 0) AS soldQty, " +
            "COALESCE(SUM(CASE WHEN returned = 0 THEN totalPrice ELSE 0 END), 0) AS soldAmount, " +
            "COALESCE(SUM(CASE WHEN returned = 1 THEN quantity ELSE 0 END), 0) AS returnedQty, " +
            "COALESCE(SUM(CASE WHEN returned = 1 THEN totalPrice ELSE 0 END), 0) AS returnedAmount, " +
            "COALESCE(SUM(profit), 0) AS profit " +
            "FROM ReceiptItem INNER JOIN Receipt ON Receipt.id = ReceiptItem.receiptId " +
            "WHERE Receipt.status = 'ACTIVE' AND Receipt.createdAt >= :fromMillis AND Receipt.createdAt < :toMillis " +
            "GROUP BY productName ORDER BY profit DESC"
    )
    suspend fun productSalesReport(fromMillis: Long, toMillis: Long): List<ProductSalesRow>

    @Query(
        "SELECT COALESCE(SUM(ReceiptItem.profit), 0) FROM ReceiptItem " +
            "INNER JOIN Receipt ON Receipt.id = ReceiptItem.receiptId " +
            "WHERE Receipt.status = 'ACTIVE' AND Receipt.createdAt >= :fromMillis AND Receipt.createdAt < :toMillis"
    )
    suspend fun sumProfitInRange(fromMillis: Long, toMillis: Long): Long

    @Query(
        "SELECT COALESCE(SUM(ReceiptItem.totalPrice), 0) FROM ReceiptItem " +
            "INNER JOIN Receipt ON Receipt.id = ReceiptItem.receiptId " +
            "WHERE Receipt.status = 'ACTIVE' AND ReceiptItem.returned = 1 " +
            "AND Receipt.createdAt >= :fromMillis AND Receipt.createdAt < :toMillis"
    )
    suspend fun sumReturnsInRange(fromMillis: Long, toMillis: Long): Long
}
