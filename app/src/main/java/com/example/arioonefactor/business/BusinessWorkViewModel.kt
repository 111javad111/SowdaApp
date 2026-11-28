package com.example.arioonefactor.business

import android.content.Context
import androidx.room.withTransaction
import com.example.arioonefactor.data.local.db.entities.CashEntry
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.arioonefactor.accounting.AccountingRules
import com.example.arioonefactor.data.local.db.DataBase
import dagger.hilt.android.lifecycle.HiltViewModel
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.*
import kotlinx.coroutines.flow.*
import javax.inject.Inject

@HiltViewModel
class BusinessWorkViewModel @Inject constructor(private val db: DataBase, @ApplicationContext private val context: Context) : ViewModel() {
    private val dao = db.businessWorkDao()
    val purchases = dao.purchases().stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())
    val reminders = dao.reminders().stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())
    val buyers = db.buyerDao().getBuyers()
    private val _error = MutableStateFlow<String?>(null)
    val error = _error.asStateFlow()
    private val _busy = MutableStateFlow(false)
    val busy = _busy.asStateFlow()
    fun reschedule() {
        viewModelScope.launch(Dispatchers.IO) {
            runCatching { dao.reminders().first().filter { !it.done }.forEach { scheduleShoppingReminder(context, it) } }
        }
    }
    fun resetError() { _error.value = null }
    private fun action(block: suspend () -> Unit) {
        if (_busy.value) return
        _busy.value = true; _error.value = null
        viewModelScope.launch {
            try { block() }
            catch (e: CancellationException) { throw e }
            catch (_: Exception) { _error.value = "ذخیره انجام نشد؛ اطلاعات را بررسی و دوباره تلاش کنید." }
            finally { _busy.value = false }
        }
    }
    fun savePurchase(title: String, supplier: String, customer: String, date: String,
        lines: List<PurchaseLine>, paidText: String, note: String, existing: BusinessPurchase? = null, receiptImage: String = "", onSaved: () -> Unit) {
        val total = runCatching { lines.fold(0L) { sum, line -> Math.addExact(sum, line.total() ?: error("invalid")) } }.getOrNull()
        val paid = AccountingRules.latinDigits(paidText).toLongOrNull()
        if (title.isBlank() || lines.isEmpty() || lines.any { it.name.isBlank() } || total == null || total <= 0 || paid == null || paid !in 0..total || jalaliTimestamp(date, 12, 0) == null) {
            _error.value = "عنوان، تاریخ و اقلام معتبر وارد کنید؛ پرداخت نباید از مبلغ خرید بیشتر باشد."; return
        }
        action {
            db.withTransaction {
                var linkedId = existing?.cashEntryId ?: 0L
                val cash = CashEntry(id = linkedId, title = "خرید: ${title.trim()}", category = "خرید کالا و لوازم",
                    amount = paid, income = false, date = date, note = "${supplier.trim()} • ${customer.trim()}\n${note.trim()}",
                    createdAt = existing?.createdAt ?: System.currentTimeMillis())
                if (paid > 0) {
                    if (linkedId == 0L || db.cashEntryDao().update(cash) == 0) linkedId = db.cashEntryDao().insert(cash.copy(id = 0))
                } else if (linkedId != 0L) {
                    db.cashEntryDao().delete(linkedId); linkedId = 0
                }
                dao.save(BusinessPurchase(id = existing?.id ?: java.util.UUID.randomUUID().toString(),
                    createdAt = existing?.createdAt ?: System.currentTimeMillis(), receiptImage = receiptImage, cashEntryId = linkedId,
                    title = title.trim(), supplier = supplier.trim(), customer = customer.trim(), date = date,
                    items = encodeLines(lines), total = total, paid = paid, note = note.trim()))
            }
            onSaved()
        }
    }

    fun saveReminder(existing: ShoppingReminder?, title: String, customer: String, items: String, note: String,
        date: String, hour: Int, minute: Int, days: Set<Int>, onSaved: () -> Unit) {
        val now = System.currentTimeMillis()
        val due = if (days.isEmpty()) jalaliTimestamp(date, hour, minute) else nextShoppingDay(now, days, hour, minute)
        if (title.isBlank() || decodeChecklist(items).isEmpty() || decodeChecklist(items).any { it.name.isBlank() || (AccountingRules.latinDigits(it.quantity).toDoubleOrNull() ?: 0.0) <= 0 } || due == null || due <= now) {
            _error.value = "عنوان، فهرست خرید و تاریخ و ساعت آینده را مشخص کنید."; return
        }
        action {
            val next = ShoppingReminder(id = existing?.id ?: java.util.UUID.randomUUID().toString(), title = title.trim(),
                customer = customer.trim(), items = items.trim(), note = note.trim(), dueAt = due,
                weekdays = days.sorted().joinToString(","), hour = hour, minute = minute)
            withContext(Dispatchers.IO) { cancelShoppingReminder(context, next.id) }
            dao.save(next)
            withContext(Dispatchers.IO) { scheduleShoppingReminder(context, next) }
            onSaved()
        }
    }
    fun deletePurchase(purchase: BusinessPurchase, onDeleted: () -> Unit) = action {
        db.withTransaction {
            if (purchase.cashEntryId != 0L) db.cashEntryDao().delete(purchase.cashEntryId)
            dao.deletePurchase(purchase.id)
        }
        onDeleted()
    }
    fun checkItem(reminder: ShoppingReminder, index: Int, checked: Boolean) = action {
        val current = dao.reminder(reminder.id) ?: return@action
        val lines = decodeChecklist(current.items).toMutableList()
        if (index in lines.indices) {
            lines[index] = lines[index].copy(checked = checked)
            dao.save(current.copy(items = encodeChecklist(lines)))
        }
    }
    fun complete(reminder: ShoppingReminder) = action {
        dao.save(reminder.copy(done = true))
        withContext(Dispatchers.IO) { cancelShoppingReminder(context, reminder.id) }
    }
    fun snooze(reminder: ShoppingReminder) = action {
        val next = reminder.copy(done = false, dueAt = System.currentTimeMillis() + 10 * 60 * 1000L, notifiedAt = 0)
        withContext(Dispatchers.IO) { cancelShoppingReminder(context, reminder.id) }
        dao.save(next)
        withContext(Dispatchers.IO) { scheduleShoppingReminder(context, next) }
    }
    fun delete(reminder: ShoppingReminder) = action {
        dao.deleteReminder(reminder.id)
        withContext(Dispatchers.IO) { cancelShoppingReminder(context, reminder.id) }
    }
}
