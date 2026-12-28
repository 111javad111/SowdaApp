package com.example.arioonefactor.repository

import androidx.room.withTransaction
import com.example.arioonefactor.data.local.db.DataBase
import com.example.arioonefactor.data.local.db.entities.Receipt
import com.example.arioonefactor.data.local.db.entities.ReceiptItem
import com.example.arioonefactor.domain.jalali.JalaliCalendar
import com.example.arioonefactor.domain.model.InvoiceTotals
import com.example.arioonefactor.domain.model.PaymentMethod
import java.math.BigDecimal
import javax.inject.Inject
import javax.inject.Singleton

/**
 * The ONE write path for sales invoices.
 *
 * Legacy code inserted the receipt, consumed the Myket credit, inserted each
 * item in its own coroutine and finally updated the buyer balance — four
 * separate steps with no transaction, so a process death mid-save produced
 * partial invoices. Here everything financial happens atomically inside a
 * single Room transaction: number allocation → receipt → items → buyer
 * balance → tracked-stock movements. The credit consumption stays outside
 * (SharedPreferences) and is done by the caller only after this returns
 * successfully (database-first ordering: a credit is never lost to a failed
 * write; worst case an invoice exists without consuming a credit, which is
 * logged by the caller).
 */
@Singleton
class InvoiceRepository @Inject constructor(
    private val db: DataBase
) {

    data class RecordRequest(
        val totals: InvoiceTotals,
        val paymentMethod: PaymentMethod,
        val buyerId: Int,
        val buyerName: String,
        val buyerPhone: String,
        val buyerDebtBefore: Long,
        val sellerName: String = "",
        val sellerNIN: String = "",
        val sellerPhone: String = "",
        val sellerCN: String = "",
        val sellerIBAN: String = "",
        val sellerAddress: String = "",
        val sellerBusiness: String = "",
        val signatureBytes: ByteArray? = null,
        val dateJalali: String,
        /** Jalali day as epoch-day for due-date range queries; null if none. */
        val dueEpochDay: Long? = null,
        val dueDateJalali: String? = null,
        val nowMillis: Long = System.currentTimeMillis()
    )

    sealed interface RecordResult {
        data class Success(val receiptId: Int, val receiptNumber: Int) : RecordResult
        data class InsufficientStock(val productName: String) : RecordResult
        data class Failed(val message: String) : RecordResult
    }

    suspend fun recordInvoice(request: RecordRequest): RecordResult {
        // Pre-validate tracked stock (fail fast, before opening the tx).
        val stockProblems = collectStockProblems(request)
        if (stockProblems != null) return RecordResult.InsufficientStock(stockProblems)

        return try {
            var newId = -1
            var newNumber = -1
            db.withTransaction {
                val receiptDao = db.receiptDao()
                val itemDao = db.receiptItemDao()
                val buyerDao = db.buyerDao()
                val productDao = db.productDao()

                newNumber = (receiptDao.getLastReceiptNumber() ?: 0) + 1
                val year = JalaliCalendar.parse(request.dateJalali)?.year
                    ?: JalaliCalendar.fromEpochMillis(request.nowMillis).year
                val receipt = Receipt(
                    receiptNumber = newNumber,
                    recNum = "INV-$year-${newNumber.toString().padStart(4, '0')}",
                    sellerName = request.sellerName,
                    sellerNIN = request.sellerNIN,
                    sellerPhon = request.sellerPhone,
                    sellerCN = request.sellerCN,
                    sellerIBAN = request.sellerIBAN,
                    sellerAddress = request.sellerAddress,
                    sellerBusiness = request.sellerBusiness,
                    buyerId = request.buyerId,
                    buyerName = request.buyerName,
                    buyerPhon = request.buyerPhone,
                    buyerDebt = request.buyerDebtBefore,
                    totalAmount = request.totals.finalToman,
                    paymentAmount = request.totals.paidToman,
                    finalAmount = request.totals.finalToman,
                    disCount = request.totals.discountToman,
                    tax = request.totals.taxToman,
                    wage = request.totals.wageToman,
                    paymentMethod = request.paymentMethod.legacyLabel,
                    date = request.dateJalali,
                    createdAt = request.nowMillis,
                    signatureBytes = request.signatureBytes,
                    status = "ACTIVE",
                    dueDateJalali = request.dueDateJalali,
                    dueEpochDay = request.dueEpochDay
                )
                newId = receiptDao.insertReceipt(receipt).toInt()
                check(newId > 0) { "receipt insert failed" }

                for (line in request.totals.lines) {
                    itemDao.insertReceiptItem(
                        ReceiptItem(
                            receiptId = newId,
                            productName = line.input.productName,
                            type = line.input.type,
                            quantity = line.input.quantity.toFloat(),
                            unitPrice = line.input.unitPriceToman,
                            totalPrice = line.totalToman,
                            profit = line.profitToman,
                            returned = line.input.returned,
                            date = request.dateJalali,
                            productId = line.input.productId
                        )
                    )
                }

                // Buyer balance (denormalised cache, legacy semantics).
                if (request.buyerId > 0) {
                    buyerDao.getBuyer(request.buyerId)?.let { buyer ->
                        buyerDao.updateBuyer(
                            buyer.copy(buyerDebt = buyer.buyerDebt + request.totals.customerBalanceEffect)
                        )
                    }
                }

                // Tracked-stock movements (untracked products are skipped).
                for (line in request.totals.lines) {
                    val pid = line.input.productId ?: continue
                    val product = productDao.getProduct(pid) ?: continue
                    val stock = product.stockQuantity?.let { runCatching { BigDecimal(it) }.getOrNull() }
                        ?: continue
                    val delta = if (line.input.returned) line.input.quantity else line.input.quantity.negate()
                    val newStock = stock.add(delta)
                    check(newStock.signum() >= 0) { "INSUFFICIENT_STOCK:${product.name}" }
                    productDao.setStockQuantity(pid, newStock.toPlainString())
                }
            }
            RecordResult.Success(newId, newNumber)
        } catch (e: IllegalStateException) {
            val msg = e.message ?: "FAILED"
            if (msg.startsWith("INSUFFICIENT_STOCK:")) {
                RecordResult.InsufficientStock(msg.removePrefix("INSUFFICIENT_STOCK:"))
            } else {
                RecordResult.Failed(msg)
            }
        } catch (e: Exception) {
            RecordResult.Failed(e.message ?: e.javaClass.simpleName)
        }
    }

    private suspend fun collectStockProblems(request: RecordRequest): String? {
        val productDao = db.productDao()
        val needed = mutableMapOf<Int, BigDecimal>()
        for (line in request.totals.lines) {
            val pid = line.input.productId ?: continue
            val delta = if (line.input.returned) line.input.quantity.negate() else line.input.quantity
            needed[pid] = (needed[pid] ?: BigDecimal.ZERO).add(delta)
        }
        for ((pid, qty) in needed) {
            if (qty.signum() <= 0) continue
            val product = productDao.getProduct(pid) ?: continue
            val stock = product.stockQuantity?.let { runCatching { BigDecimal(it) }.getOrNull() } ?: continue
            if (stock < qty) return product.name
        }
        return null
    }

    sealed interface CancelResult {
        data object Success : CancelResult
        data object NotFound : CancelResult
        data object AlreadyCancelled : CancelResult
        data class Failed(val message: String) : CancelResult
    }

    /**
     * Cancels an invoice without deleting history: status flip + buyer-balance
     * reversal + stock reversal, atomically. Reports exclude CANCELLED rows.
     */
    suspend fun cancelInvoice(receiptId: Int, reason: String?): CancelResult {
        return try {
            var outcome: CancelResult = CancelResult.NotFound
            db.withTransaction {
                val receiptDao = db.receiptDao()
                val buyerDao = db.buyerDao()
                val itemDao = db.receiptItemDao()
                val productDao = db.productDao()

                val receipt = receiptDao.getReceiptOnce(receiptId)
                if (receipt == null) {
                    outcome = CancelResult.NotFound
                    return@withTransaction
                }
                if (receipt.status == "CANCELLED") {
                    outcome = CancelResult.AlreadyCancelled
                    return@withTransaction
                }
                receiptDao.cancelReceipt(receiptId, System.currentTimeMillis(), reason)

                val effect = receipt.finalAmount - receipt.paymentAmount
                if (receipt.buyerId > 0) {
                    buyerDao.getBuyer(receipt.buyerId)?.let { buyer ->
                        buyerDao.updateBuyer(buyer.copy(buyerDebt = buyer.buyerDebt - effect))
                    }
                }

                // Reverse tracked-stock movements using the stored items.
                val itemList = itemDao.getItemsOnce(receiptId)
                for (item in itemList) {
                    val pid = item.productId ?: continue
                    val product = productDao.getProduct(pid) ?: continue
                    val stock = product.stockQuantity?.let { runCatching { BigDecimal(it) }.getOrNull() }
                        ?: continue
                    val qty = BigDecimal(item.quantity.toDouble().toString())
                    val delta = if (item.returned) qty.negate() else qty
                    val newStock = stock.add(delta)
                    if (newStock.signum() >= 0) {
                        productDao.setStockQuantity(pid, newStock.toPlainString())
                    }
                }
                outcome = CancelResult.Success
            }
            outcome
        } catch (e: Exception) {
            CancelResult.Failed(e.message ?: e.javaClass.simpleName)
        }
    }
}
