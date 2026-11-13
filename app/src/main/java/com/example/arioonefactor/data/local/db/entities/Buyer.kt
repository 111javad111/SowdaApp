package com.example.arioonefactor.data.local.db.entities

import androidx.annotation.Keep
import androidx.navigation.NavType
import androidx.room.Entity
import androidx.room.PrimaryKey

@Keep
@Entity
data class Buyer(
    @PrimaryKey(autoGenerate = true)
    val id: Int = 0,
    val buyerName: String = "بدون نام",
    val buyerPhone: String = "بدون شماره",
    val buyerDebt: Long = 0L,
    val buyerFixedDebt: Long = 0L,
    val buyerAddress: String = "بدون آدرس",
    val type: Boolean = false,
    val date: String
)
