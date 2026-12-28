package com.example.arioonefactor.data.local.db.entities

import androidx.annotation.Keep
import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey

/**
 * Purchase reminder (Stitch: sowda_purchase_reminder).
 * A local heads-up for a future buying task, optionally tied to a customer
 * order. [checklistJson] stores a JSON array of strings (the shopping list);
 * a tiny hand-rolled encoder in the repository keeps this free of any JSON
 * library dependency.
 */
@Keep
@Entity(
    tableName = "PurchaseReminder",
    indices = [Index("epochDay"), Index("done")]
)
data class PurchaseReminder(
    @PrimaryKey(autoGenerate = true)
    val id: Int = 0,
    val title: String,
    val buyerId: Int? = null,
    val buyerName: String = "",
    val note: String = "",
    val checklistJson: String = "[]",
    /** Canonical padded Jalali due date `yyyy/MM/dd` (empty when unset). */
    val dateJalali: String = "",
    val epochDay: Long = 0L,
    val timeHour: Int = 8,
    val done: Boolean = false,
    val createdAt: Long = System.currentTimeMillis()
)
