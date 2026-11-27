package com.example.arioonefactor.data.local.db.entities

import androidx.annotation.Keep
import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey

/** Standalone operating income/expense, deliberately separate from invoice/customer payments. */
@Keep
@Entity(indices = [Index(value = ["date"])])
data class CashEntry(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val title: String,
    val category: String,
    val amount: Long,
    val income: Boolean,
    val date: String,
    val note: String = "",
    val createdAt: Long = System.currentTimeMillis()
)

data class CashSummary(val income: Long = 0, val expense: Long = 0, val count: Long = 0)
