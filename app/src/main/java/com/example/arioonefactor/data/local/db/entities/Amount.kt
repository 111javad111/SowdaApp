package com.example.arioonefactor.data.local.db.entities

import androidx.annotation.Keep
import androidx.room.ColumnInfo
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
    // defaultValue matches SowdaMigrations convergence for legacy DBs that
    // were created by the old (broken) MIGRATION_3_4 without this column.
    @ColumnInfo(defaultValue = "0")
    val createdAt: Long = System.currentTimeMillis()
)
