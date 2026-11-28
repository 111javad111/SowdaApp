package com.example.arioonefactor.business

import android.content.Context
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
        lines: List<PurchaseLine>, paidText: String, note: String, onSaved: () -> Unit) {
        val total = runCatching { lines.fold(0L) { sum, line -> Math.addExact(sum, line.total() ?: error("invalid")) } }.getOrNull()
        val paid = AccountingRules.latinDigits(paidText).toLongOrNull()
        if (title.isBlank() || lines.isEmpty() || lines.any { it.name.isBlank() } || total == null || total <= 0 || paid == null || paid !in 0..total || jalaliTimestamp(date, 12, 0) == null) {
            _error.value = "عنوان، تاریخ و اقلام معتبر وارد کنید؛ پرداخت نباید از مبلغ خرید بیشتر باشد."; return
        }
        action { dao.save(BusinessPurchase(title = title.trim(), supplier = supplier.trim(), customer = customer.trim(), date = date,
            items = encodeLines(lines), total = total, paid = paid, note = note.trim())); onSaved() }
    }
    fun saveReminder(existing: ShoppingReminder?, title: String, customer: String, items: String, note: String,
        date: String, hour: Int, minute: Int, days: Set<Int>, onSaved: () -> Unit) {
        val now = System.currentTimeMillis()
        val due = if (days.isEmpty()) jalaliTimestamp(date, hour, minute) else nextShoppingDay(now, days, hour, minute)
        if (title.isBlank() || items.isBlank() || due == null || due <= now) {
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
    fun complete(reminder: ShoppingReminder) = action {
        dao.save(reminder.copy(done = true))
        withContext(Dispatchers.IO) { cancelShoppingReminder(context, reminder.id) }
    }
    fun snooze(reminder: ShoppingReminder) = action {
        val next = reminder.copy(done = false, dueAt = System.currentTimeMillis() + 30 * 60 * 1000L, notifiedAt = 0)
        withContext(Dispatchers.IO) { cancelShoppingReminder(context, reminder.id) }
        dao.save(next)
        withContext(Dispatchers.IO) { scheduleShoppingReminder(context, next) }
    }
    fun delete(reminder: ShoppingReminder) = action {
        dao.deleteReminder(reminder.id)
        withContext(Dispatchers.IO) { cancelShoppingReminder(context, reminder.id) }
    }
}
