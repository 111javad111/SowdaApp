package com.example.arioonefactor.repository

import android.util.Log
import com.example.arioonefactor.base.PersianDate
import com.example.arioonefactor.data.local.db.dao.ReceiptItemDao
import com.example.arioonefactor.data.local.db.entities.ReceiptItem
import java.lang.Exception
import javax.inject.Inject

class ReceiptItemRepo @Inject constructor(
    private val receiptItemDao: ReceiptItemDao,
    private val date: PersianDate
){
    fun getNowDate() =
        "${date.year}/${date.month}/${date.dayOfMonth}"
    fun getNowHour() =
        "${date.hour}:${date.minute}:${date.second}"

    fun getReceiptItems() = receiptItemDao.getReceiptItems()

    suspend fun getReceiptItems(id: Int?) = receiptItemDao.getReceiptItems(id)

    suspend fun getReceiptItems(name: String) = receiptItemDao.getReceiptItems(name)

    suspend fun addReceiptItem(receiptItem: ReceiptItem) =
        try {
            val result = receiptItemDao.insertReceiptItem(receiptItem)
            result > 0
        } catch (e: Exception) {
            Log.i("ROOM_ERROR", e.message.toString())
            false
        }
}