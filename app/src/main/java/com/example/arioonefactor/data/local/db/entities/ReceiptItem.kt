package com.example.arioonefactor.data.local.db.entities

import androidx.annotation.Keep
import androidx.room.ColumnInfo
import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.ForeignKey.Companion.CASCADE
import androidx.room.PrimaryKey

@Keep
@Entity(
    foreignKeys = [
        ForeignKey(
            entity = Receipt::class,
            parentColumns = ["id"],
            childColumns = ["receiptId"],
            onDelete = CASCADE
        )
    ]
)
data class ReceiptItem(
    @PrimaryKey(autoGenerate = true)
    val id: Long = 0,
    val receiptId: Int? = null,
    val productName: String,
    val type: String,
    val quantity: Float,
    val unitPrice: Long,
    val totalPrice: Long,
    val profit: Long = 0L,
    @ColumnInfo(defaultValue = "0")
    val returned: Boolean = false,
    @ColumnInfo(defaultValue = "''")
    val date: String = "",
    // ── v5 addition: link to catalogue product when known (snapshot fields
    // above remain the historical truth for printing/reporting). ──
    val productId: Int? = null
)
