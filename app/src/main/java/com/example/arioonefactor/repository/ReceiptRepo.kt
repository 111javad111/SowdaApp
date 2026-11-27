package com.example.arioonefactor.repository

import androidx.room.withTransaction
import com.example.arioonefactor.data.local.db.DataBase
import com.example.arioonefactor.data.local.db.entities.ReceiptItem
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
    private val date: PersianDate,
    private val db: DataBase
) {
    fun getNowDate() =
        date.today()

    fun getNowYear() =
        date.today().take(4)

    fun getNowHour() =
        date.nowTime()


    fun getReceipts() = receiptDao.getReceipts()

    /** Header, lines and customer balance commit together, or none of them do. */
    suspend fun addReceipt(receipt: Receipt, items: List<ReceiptItem>): Long = db.withTransaction {
        val lines = items.filter { it.quantity > 0f }
        require(lines.isNotEmpty()) { "حداقل یک قلم با تعداد مثبت لازم است" }
        require(lines.all { it.quantity.isFinite() && it.unitPrice >= 0 && it.totalPrice >= 0 }) {
            "تعداد یا قیمت کالا معتبر نیست"
        }
        require(lines.all { it.totalPrice == com.example.arioonefactor.accounting.AccountingRules.lineTotal(it.unitPrice, it.quantity) }) {
            "جمع قلم کالا معتبر نیست"
        }
        val base = lines.fold(0L) { total, line ->
            Math.addExact(total, com.example.arioonefactor.accounting.AccountingRules.netSale(line.totalPrice, line.returned))
        }
        val invoiceTotal = Math.addExact(Math.addExact(Math.subtractExact(base, receipt.disCount), receipt.tax), receipt.wage)
        require(invoiceTotal == receipt.totalAmount) { "جمع فاکتور با اقلام آن مطابقت ندارد" }
        val currentBuyer = db.buyerDao().getBuyer(receipt.buyerId)
            ?: error("مشتری انتخاب‌شده وجود ندارد")
        val newBalance = Math.addExact(currentBuyer.buyerDebt, Math.subtractExact(receipt.totalAmount, receipt.paymentAmount))
        val number = (receiptDao.getLastReceiptNumber() ?: 0) + 1
        val saved = receipt.copy(
            receiptNumber = number,
            recNum = "INV-${receipt.date.take(4)}-${number.toString().padStart(4, '0')}",
            buyerDebt = currentBuyer.buyerDebt,
            finalAmount = newBalance
        )
        val id = receiptDao.insertReceipt(saved)
        check(id in 1..Int.MAX_VALUE.toLong())
        lines.forEach { line ->
            db.receiptItemDao().insertReceiptItem(line.copy(id = 0, receiptId = id.toInt(), date = receipt.date))
        }
        db.buyerDao().updateBuyer(currentBuyer.copy(buyerDebt = newBalance))
        id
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
