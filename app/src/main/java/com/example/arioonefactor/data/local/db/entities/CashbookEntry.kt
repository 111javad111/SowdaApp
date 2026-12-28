package com.example.arioonefactor.data.local.db.entities

import androidx.annotation.Keep
import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey

/**
 * Independent cash ledger entry (Stitch: sowda_cashbook / sowda_cashbook_entry).
 * Deliberately separate from invoices and customer payments: this دفتر نقدی
 * tracks shop income/expense that has no customer.
 *
 * [kind] stores `CashbookKind.name` ("INCOME" / "EXPENSE").
 * [epochDay] is the Jalali calendar day as days-from-epoch (see
 * domain.jalali.JalaliCalendar.toEpochDay) for cheap range queries.
 */
@Keep
@Entity(
    tableName = "CashbookEntry",
    indices = [Index("epochDay"), Index("sourcePurchaseId"), Index("buyerId")]
)
data class CashbookEntry(
    @PrimaryKey(autoGenerate = true)
    val id: Int = 0,
    val kind: String,
    val title: String,
    val category: String = "",
    val amountToman: Long,
    val paymentMethod: String = "نقد",
    val note: String = "",
    /** Canonical padded Jalali date `yyyy/MM/dd`. */
    val dateJalali: String,
    val epochDay: Long,
    val createdAt: Long = System.currentTimeMillis(),
    /** Set when this entry was created automatically from a purchase record. */
    val sourcePurchaseId: Int? = null,
    val buyerId: Int? = null
)
