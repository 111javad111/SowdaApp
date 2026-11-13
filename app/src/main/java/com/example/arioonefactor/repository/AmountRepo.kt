package com.example.arioonefactor.repository

import android.util.Log
import com.example.arioonefactor.data.local.db.dao.AmountDao
import com.example.arioonefactor.data.local.db.entities.Amount
import javax.inject.Inject

class AmountRepo @Inject constructor(
    private val amountDao: AmountDao
) {
    suspend fun getAmount(id: Int) = amountDao.getAmount(id)

    suspend fun addAmount(amount: Amount) =
        try {
            val result = amountDao.insertAmount(amount)
            result > 0
        } catch (e: Exception) {
            Log.i("ROOM_ERROR", e.message.toString())
            false
        }

}