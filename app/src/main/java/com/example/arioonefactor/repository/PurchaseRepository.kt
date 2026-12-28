package com.example.arioonefactor.repository

import androidx.room.withTransaction
import com.example.arioonefactor.data.local.db.DataBase
import com.example.arioonefactor.data.local.db.entities.CashbookEntry
import com.example.arioonefactor.data.local.db.entities.PurchaseRecord
import com.example.arioonefactor.domain.jalali.JalaliCalendar
import kotlinx.coroutines.flow.Flow
import javax.inject.Inject
import javax.inject.Singleton

/**
 * Purchase documents (ثبت خرید). Recording a purchase atomically:
 *  1. inserts the [PurchaseRecord];
 *  2. books the paid part as a linked cashbook EXPENSE (category «خرید کالا»),
 * so the cash ledger always explains where purchase money went.
 * The unpaid remainder stays an open supplier payable (see [PurchaseDao.sumOpenPayable]).
 */
@Singleton
class PurchaseRepository @Inject constructor(
    private val db: DataBase
) {

    fun observeAll(): Flow<List<PurchaseRecord>> = db.purchaseDao().getAll()

    fun observeForBuyer(buyerId: Int): Flow<List<PurchaseRecord>> =
        db.purchaseDao().getForBuyer(buyerId)

    suspend fun openPayableTotal(): Long = db.purchaseDao().sumOpenPayable()

    sealed interface PurchaseResult {
        data class Success(val purchaseId: Int) : PurchaseResult
        data class Failed(val message: String) : PurchaseResult
    }

    suspend fun recordPurchase(
        title: String,
        supplierName: String,
        amountToman: Long,
        paidToman: Long,
        paymentMethod: String,
        dateJalali: JalaliCalendar.JalaliDate,
        buyerId: Int? = null,
        note: String = "",
        nowMillis: Long = System.currentTimeMillis()
    ): PurchaseResult {
        require(amountToman >= 0L && paidToman >= 0L && paidToman <= amountToman) {
            "invalid purchase amounts"
        }
        return try {
            var newId = -1
            db.withTransaction {
                val purchaseDao = db.purchaseDao()
                val cashbookDao = db.cashbookDao()
                newId = purchaseDao.insert(
                    PurchaseRecord(
                        title = title.trim(),
                        supplierName = supplierName.trim(),
                        amountToman = amountToman,
                        paidToman = paidToman,
                        paymentMethod = paymentMethod,
                        dateJalali = JalaliCalendar.format(dateJalali),
                        epochDay = JalaliCalendar.toEpochDay(dateJalali),
                        createdAt = nowMillis,
                        buyerId = buyerId,
                        note = note.trim()
                    )
                ).toInt()
                if (paidToman > 0L) {
                    cashbookDao.insert(
                        CashbookEntry(
                            kind = "EXPENSE",
                            title = title.trim().ifBlank { "خرید کالا" },
                            category = "خرید کالا",
                            amountToman = paidToman,
                            paymentMethod = paymentMethod,
                            note = supplierName.trim(),
                            dateJalali = JalaliCalendar.format(dateJalali),
                            epochDay = JalaliCalendar.toEpochDay(dateJalali),
                            createdAt = nowMillis,
                            sourcePurchaseId = newId,
                            buyerId = buyerId
                        )
                    )
                }
            }
            PurchaseResult.Success(newId)
        } catch (e: Exception) {
            PurchaseResult.Failed(e.message ?: e.javaClass.simpleName)
        }
    }

    /** Books a later payment against an open purchase (cashbook-linked). */
    suspend fun payPurchase(purchaseId: Int, amountToman: Long, paymentMethod: String): PurchaseResult {
        require(amountToman > 0L)
        return try {
            var ok = false
            db.withTransaction {
                val purchaseDao = db.purchaseDao()
                val cashbookDao = db.cashbookDao()
                val record = purchaseDao.getById(purchaseId)
                if (record != null) {
                    val newPaid = minOf(record.amountToman, record.paidToman + amountToman)
                    purchaseDao.update(record.copy(paidToman = newPaid))
                    val actual = newPaid - record.paidToman
                    if (actual > 0L) {
                        cashbookDao.insert(
                            CashbookEntry(
                                kind = "EXPENSE",
                                title = record.title,
                                category = "خرید کالا",
                                amountToman = actual,
                                paymentMethod = paymentMethod,
                                note = record.supplierName,
                                dateJalali = record.dateJalali,
                                epochDay = record.epochDay,
                                createdAt = System.currentTimeMillis(),
                                sourcePurchaseId = record.id,
                                buyerId = record.buyerId
                            )
                        )
                    }
                    ok = true
                }
            }
            if (ok) PurchaseResult.Success(purchaseId)
            else PurchaseResult.Failed("PURCHASE_NOT_FOUND")
        } catch (e: Exception) {
            PurchaseResult.Failed(e.message ?: e.javaClass.simpleName)
        }
    }

    suspend fun deletePurchase(id: Int) = db.purchaseDao().deleteById(id)
}
