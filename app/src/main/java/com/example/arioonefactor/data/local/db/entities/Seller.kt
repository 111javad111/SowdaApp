package com.example.arioonefactor.data.local.db.entities

import androidx.annotation.Keep
import androidx.room.Entity
import androidx.room.PrimaryKey

@Keep
@Entity
data class Seller(
    @PrimaryKey(autoGenerate = true)
    val id: Int = 0,
    val sellerName: String = "بدون نام",
    val businessName: String = "بدون شغل",
    val sellerNIN: String = "بدون شماره",
    val sellerPhone: String = "بدون شماره",
    val sellerCN: String = "بدون شماره",
    val sellerIBAN: String = "بدون شماره",
    val address: String,
    val type: Boolean = true,
    val date: String
)
