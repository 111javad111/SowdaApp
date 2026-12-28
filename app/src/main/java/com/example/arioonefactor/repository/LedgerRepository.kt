package com.example.arioonefactor.repository

import androidx.room.withTransaction
import com.example.arioonefactor.data.local.db.DataBase
import com.example.arioonefactor.data.local.db.entities.Amount
import com.example.arioonefactor.domain.jalali.JalaliCalendar
import javax.inject.Inject
import javax.inject.Singleton

/**
 * Customer money movements outside invoices (standalone settlements).
 *
 * Legacy code updated `Buyer.buyerDebt` and inserted the `Amount` row in two
 * unconnected writes. Here both happen in one transaction, and the true
 * balance is always recomputable from source rows:
 *
 *   balance = buyerFixedDebt (opening)
 *           + Σ ACTIVE receipts (finalAmount − paymentAmount)
 *           − Σ Amount.amount (standalone payments)
 *
 * `Buyer.buyerDebt` remains the denormalised cache of that value, updated in
 * the same transactions that move money (see InvoiceRepository).
 */
@Singleton
class LedgerRepository @Inject constructor(
    private val db: DataBase
) {

    sealed interface PaymentResult {
        data class Success(val newDebt: Long) : PaymentResult
        data object BuyerNotFound : PaymentResult
        data class Failed(val message: String) : PaymentResult
    }

    suspend fun recordCustomerPayment(
        buyerId: Int,
        amountToman: Long,
        typePayment: String,
        nowMillis: Long = System.currentTimeMillis()
    ): PaymentResult {
        require(amountToman > 0L) { "amount must be positive" }
        return try {
            var result: PaymentResult = PaymentResult.BuyerNotFound
            db.withTransaction {
                val buyerDao = db.buyerDao()
                val amountDao = db.amountDao()
                val buyer = buyerDao.getBuyer(buyerId)
                if (buyer == null) {
                    result = PaymentResult.BuyerNotFound
                    return@withTransaction
                }
                val pasDebt = buyer.buyerDebt
                val newDebt = pasDebt - amountToman
                amountDao.insertAmount(
                    Amount(
                        userId = buyerId,
                        name = buyer.buyerName,
                        pasDebt = pasDebt,
                        amount = amountToman,
                        newDebt = newDebt,
                        typePayment = typePayment,
                        date = JalaliCalendar.format(JalaliCalendar.fromEpochMillis(nowMillis, TEHRAN_OFFSET_MILLIS)),
                        createdAt = nowMillis
                    )
                )
                buyerDao.updateBuyer(buyer.copy(buyerDebt = newDebt))
                result = PaymentResult.Success(newDebt)
            }
            result
        } catch (e: Exception) {
            PaymentResult.Failed(e.message ?: e.javaClass.simpleName)
        }
    }

    /** Balance recomputed from source rows (authoritative; used by statements). */
    suspend fun recomputedBalance(buyerId: Int): Long? {
        val buyer = db.buyerDao().getBuyer(buyerId) ?: return null
        val invoicePart = db.receiptDao().sumInvoiceBalanceForCustomer(buyerId)
        val payments = db.amountDao().sumPaymentsForCustomer(buyerId)
        return buyer.buyerFixedDebt + invoicePart - payments
    }

    companion object {
        /** Asia/Tehran fixed offset (Iran abolished DST in 2022): UTC+03:30. */
        const val TEHRAN_OFFSET_MILLIS: Long = (3L * 60 + 30) * 60 * 1000
    }
}
