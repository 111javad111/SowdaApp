package com.example.arioonefactor.data.local.db.entities

import androidx.annotation.Keep
import androidx.room.ColumnInfo
import androidx.room.Entity
import androidx.room.PrimaryKey
import java.util.UUID

@Keep
@Entity
data class Receipt(
    @PrimaryKey(autoGenerate = true)
    val id: Int = 0,

    val receiptNumber: Int,
    val recNum: String,

    val sellerName: String = "",
    val sellerNIN: String = "",
    val sellerPhon: String = "",
    val sellerCN: String = "",
    val sellerIBAN: String = "",
    val sellerAddress: String = "",
    val sellerBusiness: String = "",

    val buyerId: Int = 0,
    val buyerName: String = "",
    val buyerPhon: String = "",
    val buyerDebt: Long = 0L,

    val totalAmount: Long = 0L,
    val paymentAmount: Long = 0L,
    val finalAmount: Long = 0L,
    val disCount: Long = 0L,
    @ColumnInfo(defaultValue = "0")
    val tax: Long = 0L,
    @ColumnInfo(defaultValue = "0")
    val wage: Long = 0L,

    val paymentMethod: String = "",

    val date: String,
    val createdAt: Long = System.currentTimeMillis(),

    val signatureBytes: ByteArray? = null,

    // ── v5 additions (converged by SowdaMigrations, see docs/PHASE3) ──
    /** `InvoiceStatus.name` — "ACTIVE" (default) or "CANCELLED". */
    @ColumnInfo(defaultValue = "'ACTIVE'")
    val status: String = "ACTIVE",
    /** Epoch millis when cancelled; 0 = not cancelled. */
    @ColumnInfo(defaultValue = "0")
    val cancelledAt: Long = 0L,
    val cancelReason: String? = null,
    /** Optional due date (Stitch date_picker): canonical Jalali `yyyy/MM/dd`. */
    val dueDateJalali: String? = null,
    /** Due date as days-from-epoch for range queries; null when unset. */
    val dueEpochDay: Long? = null
){
    // به خاطر وجود ByteArray، نوشتن equals و hashCode به صورت دستی برای دیتابیس Room پیشنهاد می‌شود
    override fun equals(other: Any?): Boolean {
        if (this === other) return true
        if (javaClass != other?.javaClass) return false
        other as Receipt
        if (id != other.id) return false
        return true
    }

    override fun hashCode(): Int {
        return id
    }
}
