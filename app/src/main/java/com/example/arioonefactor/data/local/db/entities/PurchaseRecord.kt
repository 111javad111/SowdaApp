package com.example.arioonefactor.data.local.db.entities

import androidx.annotation.Keep
import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey

/**
 * Purchase / expense document (Stitch: sowda_record_purchase).
 * A purchase may be linked to a customer order ([buyerId]) and creates a
 * linked [CashbookEntry] for the paid part inside the same transaction.
 */
@Keep
@Entity(
    tableName = "PurchaseRecord",
    indices = [Index("epochDay"), Index("buyerId")]
)
data class PurchaseRecord(
    @PrimaryKey(autoGenerate = true)
    val id: Int = 0,
    val title: String,
    val supplierName: String = "",
    /** Total purchase amount (Toman). */
    val amountToman: Long,
    /** Amount actually paid now (Toman); remainder is open payable. */
    val paidToman: Long = 0L,
    val paymentMethod: String = "نقد",
    val dateJalali: String,
    val epochDay: Long,
    val createdAt: Long = System.currentTimeMillis(),
    val buyerId: Int? = null,
    val note: String = ""
) {
    /** Unpaid remainder (supplier payable contribution). */
    val remainingToman: Long get() = amountToman - paidToman
}
