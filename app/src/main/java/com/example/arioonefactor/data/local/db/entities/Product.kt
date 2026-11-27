package com.example.arioonefactor.data.local.db.entities


import androidx.annotation.Keep
import androidx.room.Entity
import androidx.room.PrimaryKey

@Keep
@Entity
data class Product(
    @PrimaryKey(autoGenerate = true)
    val id: Int = 0,
    val name: String = "بدون نام",
    val price: Long? = 0L,
    val sellePrice: Long? = 0L,
    val profit: Long = 0L,
    val sellWeight: Long = 0L,
    val type: String = "بدون نوع",
    val img: String? = "",
    val details: String = "",
    val consumerPrice: Long? = null,
    val date: String
)
