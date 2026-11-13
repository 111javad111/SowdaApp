package com.example.arioonefactor.data.local.db.entities

import androidx.annotation.Keep
import androidx.room.Entity
import androidx.room.PrimaryKey


@Keep
@Entity
data class Amount(
    @PrimaryKey(autoGenerate = true)
    val id: Int = 0,
    val userId: Int = 0,
    val name: String = "",
    val pasDebt: Long = 0L,
    val amount: Long = 0L,
    val newDebt: Long = 0L,
    val typePayment: String = "",
    val date: String = "",
    val createdAt: Long = System.currentTimeMillis()
)
