package com.example.arioonefactor.data.local.db.entities

import androidx.annotation.Keep
import androidx.room.Index
import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.ForeignKey.Companion.CASCADE
import androidx.room.PrimaryKey

@Keep
@Entity(
    indices = [Index(value = ["receiptId"]), Index(value = ["productName"])],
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
    val returned: Boolean = false,
    val date: String = "",
    val consumerPrice: Long? = null
)
