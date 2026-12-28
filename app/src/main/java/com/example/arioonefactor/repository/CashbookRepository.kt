package com.example.arioonefactor.repository

import com.example.arioonefactor.data.local.db.DataBase
import com.example.arioonefactor.data.local.db.entities.CashbookEntry
import com.example.arioonefactor.domain.jalali.JalaliCalendar
import com.example.arioonefactor.domain.model.CashbookKind
import kotlinx.coroutines.flow.Flow
import javax.inject.Inject
import javax.inject.Singleton

/**
 * Independent shop cash ledger (دفتر نقدی) — income/expense with no customer.
 * Kept strictly separate from invoices and customer payments, per Stitch copy:
 * «این دفتر مستقل از فاکتورها و پرداخت مشتریان است».
 */
@Singleton
class CashbookRepository @Inject constructor(
    private val db: DataBase
) {

    data class Totals(val income: Long, val expense: Long) {
        val net: Long get() = income - expense
    }

    fun observeRange(fromEpochDay: Long, toEpochDay: Long): Flow<List<CashbookEntry>> =
        db.cashbookDao().getInRange(fromEpochDay, toEpochDay)

    fun observeAll(): Flow<List<CashbookEntry>> = db.cashbookDao().getAll()

    fun observeCategories(): Flow<List<String>> = db.cashbookDao().getCategories()

    suspend fun totals(fromEpochDay: Long, toEpochDay: Long): Totals =
        Totals(
            income = db.cashbookDao().sumIncome(fromEpochDay, toEpochDay),
            expense = db.cashbookDao().sumExpense(fromEpochDay, toEpochDay)
        )

    suspend fun addEntry(
        kind: CashbookKind,
        title: String,
        category: String,
        amountToman: Long,
        paymentMethod: String,
        note: String,
        dateJalali: JalaliCalendar.JalaliDate,
        buyerId: Int? = null,
        sourcePurchaseId: Int? = null,
        nowMillis: Long = System.currentTimeMillis()
    ): Long {
        require(amountToman > 0L) { "amount must be positive" }
        return db.cashbookDao().insert(
            CashbookEntry(
                kind = kind.name,
                title = title.trim(),
                category = category.trim(),
                amountToman = amountToman,
                paymentMethod = paymentMethod,
                note = note.trim(),
                dateJalali = JalaliCalendar.format(dateJalali),
                epochDay = JalaliCalendar.toEpochDay(dateJalali),
                createdAt = nowMillis,
                sourcePurchaseId = sourcePurchaseId,
                buyerId = buyerId
            )
        )
    }

    suspend fun updateEntry(entry: CashbookEntry, dateJalali: JalaliCalendar.JalaliDate) {
        db.cashbookDao().update(
            entry.copy(
                dateJalali = JalaliCalendar.format(dateJalali),
                epochDay = JalaliCalendar.toEpochDay(dateJalali)
            )
        )
    }

    suspend fun deleteEntry(id: Int) = db.cashbookDao().deleteById(id)

    suspend fun getEntry(id: Int): CashbookEntry? = db.cashbookDao().getById(id)
}
