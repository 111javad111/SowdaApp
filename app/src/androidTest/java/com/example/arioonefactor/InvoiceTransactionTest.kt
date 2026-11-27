package com.example.arioonefactor

import androidx.room.Room
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import com.example.arioonefactor.base.PersianDate
import com.example.arioonefactor.data.local.db.DataBase
import com.example.arioonefactor.data.local.db.entities.Buyer
import com.example.arioonefactor.data.local.db.entities.Receipt
import com.example.arioonefactor.data.local.db.entities.ReceiptItem
import com.example.arioonefactor.repository.ReceiptRepo
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.async
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.Assert.*
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class InvoiceTransactionTest {
    private val date = "1405/02/05"
    private fun invoice(buyerId: Int) = Receipt(
        receiptNumber = 0, recNum = "", buyerId = buyerId, buyerDebt = 100,
        totalAmount = 50, paymentAmount = 0, finalAmount = 150, date = date
    )
    private fun item(name: String, amount: Long = 50) = ReceiptItem(
        productName = name, type = "عدد", quantity = 1f, unitPrice = amount, totalPrice = amount
    )
    private suspend fun withDatabase(block: suspend (DataBase, ReceiptRepo, Int) -> Unit) {
        val context = InstrumentationRegistry.getInstrumentation().targetContext
        val db = Room.inMemoryDatabaseBuilder(context, DataBase::class.java).build()
        try {
            val buyerId = db.buyerDao().insertBuyer(Buyer(buyerName = "customer", buyerDebt = 100, date = date)).toInt()
            block(db, ReceiptRepo(db.receiptDao(), PersianDate(), db), buyerId)
        } finally { db.close() }
    }

    @Test fun failureAfterFirstLineRollsBackEverything() = runBlocking {
        withDatabase { db, repo, id ->
            db.openHelper.writableDatabase.execSQL("""
                CREATE TRIGGER reject_test_line BEFORE INSERT ON ReceiptItem
                WHEN NEW.productName = 'reject'
                BEGIN SELECT RAISE(ABORT, 'simulated disk write failure'); END
            """)
            val result = runCatching { repo.addReceipt(invoice(id), listOf(item("first", 25), item("reject", 25))) }
            assertTrue(result.isFailure)
            assertTrue(db.receiptDao().getReceipts().first().isEmpty())
            assertTrue(db.receiptItemDao().getReceiptItems().first().isEmpty())
            assertEquals(100L, db.buyerDao().getBuyer(id)?.buyerDebt)
        }
    }

    @Test fun concurrentInvoicesUseFreshBalancesAndDistinctNumbers() = runBlocking {
        withDatabase { db, repo, id ->
            coroutineScope {
                val first = async(Dispatchers.IO) { repo.addReceipt(invoice(id), listOf(item("first"))) }
                val second = async(Dispatchers.IO) { repo.addReceipt(invoice(id), listOf(item("second"))) }
                first.await()
                second.await()
            }
            val receipts = db.receiptDao().getReceipts().first()
            assertEquals(listOf(1, 2), receipts.map { it.receiptNumber }.sorted())
            assertEquals(listOf(100L, 150L), receipts.map { it.buyerDebt }.sorted())
            assertEquals(200L, db.buyerDao().getBuyer(id)?.buyerDebt)
            assertEquals(2, db.receiptItemDao().getReceiptItems().first().size)
        }
    }
    @Test fun productEditsDoNotChangeInvoicePriceSnapshots() = runBlocking {
        withDatabase { db, repo, buyerId ->
            val product = com.example.arioonefactor.data.local.db.entities.Product(
                name = "product", price = 50, sellePrice = 30, consumerPrice = 75, date = date)
            val productId = db.productDao().insertProduct(product).toInt()
            repo.addReceipt(invoice(buyerId), listOf(item("product").copy(consumerPrice = 75)))
            db.productDao().updateProduct(product.copy(id = productId, price = 90, consumerPrice = 120))
            val historical = db.receiptItemDao().getReceiptItems().first().single()
            assertEquals(50L, historical.unitPrice)
            assertEquals(75L, historical.consumerPrice)
        }
    }

}
