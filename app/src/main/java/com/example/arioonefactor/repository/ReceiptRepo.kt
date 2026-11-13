package com.example.arioonefactor.repository

import android.util.Log
import com.example.arioonefactor.base.PersianDate
import com.example.arioonefactor.data.local.db.dao.ReceiptDao
import com.example.arioonefactor.data.local.db.entities.Receipt
import com.example.arioonefactor.data.local.db.entities.Seller
import java.lang.Exception
import java.time.LocalDate
import javax.inject.Inject

class ReceiptRepo @Inject constructor(
    private val receiptDao: ReceiptDao,
    private val date: PersianDate
) {
    fun getNowDate() =
        "${date.year}/${date.month}/${date.dayOfMonth}"

    fun getNowYear() =
        "${date.year}"

    fun getNowHour() =
        "${date.hour}:${date.minute}:${date.second}"


    fun getReceipts() = receiptDao.getReceipts()

    suspend fun addReceipt(receipt: Receipt): Long {
        return receiptDao.insertReceipt(receipt)
    }


    suspend fun getLastReceiptNumber(): Int {
        return receiptDao.getLastReceiptNumber() ?: 0
    }

    fun getReceiptCustomer(id: Int) = receiptDao.getReceiptCustomer(id)

    suspend fun getReceptById(id: Int) = receiptDao.getReceiptById(id)


    suspend fun deleteReceiptById(id: Int) = receiptDao.deleteReceiptById(id)


    suspend fun generateNextInvoiceNumber(): Int {

        val lastNumber = receiptDao.getLastReceiptNumber() ?: 0

        return lastNumber + 1
    }



}
