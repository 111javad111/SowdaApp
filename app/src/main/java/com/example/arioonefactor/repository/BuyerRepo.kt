package com.example.arioonefactor.repository

import android.util.Log
import com.example.arioonefactor.base.PersianDate
import com.example.arioonefactor.data.local.db.dao.BuyerDao
import com.example.arioonefactor.data.local.db.entities.Buyer
import java.lang.Exception
import javax.inject.Inject

class BuyerRepo @Inject constructor(
    private val buyerDao: BuyerDao,
    private val date: PersianDate
) {

    fun getBuyers() = buyerDao.getBuyers()

    suspend fun getBuyer(id: Int) = buyerDao.getBuyer(id)

    fun getNowDate(): String {
        return "${date.year}/${date.month}/${date.dayOfMonth}"
    }

    fun getNowHour(): String {
        return "${date.hour}:${date.minute}:${date.second}"
    }


    suspend fun addBuyer(buyer: Buyer) =
        try {
            val result = buyerDao.insertBuyer(buyer)
            result > 0
        } catch (e: Exception) {
            Log.i("ROOM_ERROR", e.message.toString())
            false
        }

    suspend fun updateBuyer(buyer: Buyer) = buyerDao.updateBuyer(buyer)

    suspend fun deleteBuyer(id: Int) = buyerDao.deleteBuyerById(id)
}