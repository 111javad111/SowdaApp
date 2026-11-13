package com.example.arioonefactor.repository

import android.util.Log
import com.example.arioonefactor.base.PersianDate
import com.example.arioonefactor.data.local.db.dao.SellerDao
import com.example.arioonefactor.data.local.db.entities.Product
import com.example.arioonefactor.data.local.db.entities.Seller
import java.lang.Exception
import javax.inject.Inject

class SellerRepo @Inject constructor(
    private val sellerDao: SellerDao,
    private val date: PersianDate
){
    fun getNowDate() =
        "${date.year}/${date.month}/${date.dayOfMonth}"
    fun getNowHour() =
        "${date.hour}:${date.minute}:${date.second}"

    fun getSeller() = sellerDao.getSeller()

    suspend fun deleteSeller(seller: Seller) = sellerDao.deleteSeller(seller)

    suspend fun updateSeller(seller: Seller) = sellerDao.updateSeller(seller)

    suspend fun addSeller(seller: Seller) =
        try {
            val result = sellerDao.insertSeller(seller)
            result > 0
        } catch (e: Exception) {
            Log.i("ROOM_ERROR", e.message.toString())
            false
        }
}