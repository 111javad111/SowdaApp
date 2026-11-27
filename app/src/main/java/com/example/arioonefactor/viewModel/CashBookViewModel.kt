package com.example.arioonefactor.viewModel

import android.content.Context
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import androidx.room.withTransaction
import com.example.arioonefactor.accounting.AccountingRules
import com.example.arioonefactor.base.PersianDate
import com.example.arioonefactor.data.local.db.DataBase
import com.example.arioonefactor.data.local.db.entities.CashEntry
import com.example.arioonefactor.data.local.db.entities.CashSummary
import dagger.hilt.android.lifecycle.HiltViewModel
import dagger.hilt.android.qualifiers.ApplicationContext
import java.io.File
import javax.inject.Inject
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.FlowPreview
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

data class CashFilter(val from: String = "0001/01/01", val to: String = "9999/12/30", val kind: Int = -1, val search: String = "") {
    val pattern: String get() = "%" + search.replace("\\", "\\\\").replace("%", "\\%").replace("_", "\\_") + "%"
}

data class CashBookState(val entries: List<CashEntry> = emptyList(), val summary: CashSummary = CashSummary(), val page: Int = 0, val loading: Boolean = true)
sealed interface CashEvent {
    data class Message(val text: String) : CashEvent
    data class Export(val file: File) : CashEvent
}

@OptIn(ExperimentalCoroutinesApi::class, FlowPreview::class)
@HiltViewModel
class CashBookViewModel @Inject constructor(
    private val db: DataBase,
    @ApplicationContext private val context: Context
) : ViewModel() {
    private val dao = db.cashEntryDao()
    val today: String get() = PersianDate().today()
    private val filters = MutableStateFlow(CashFilter())
    private val page = MutableStateFlow(0)
    private val query = MutableStateFlow("")
    private val busyState = MutableStateFlow(false)
    val busy = busyState.asStateFlow()
    private val formErrorState = MutableStateFlow<String?>(null)
    val formError = formErrorState.asStateFlow()
    fun resetFormError() { formErrorState.value = null }
    private val eventFlow = MutableSharedFlow<CashEvent>()
    val events = eventFlow.asSharedFlow()
    private val effectiveFilter = combine(filters, query.debounce(250)) { filter, text -> filter.copy(search = text.trim()) }
        .distinctUntilChanged()
    val state = effectiveFilter.flatMapLatest { filter ->
        // Reset page for each new query; old records are never displayed under a new filter.
        page.value = 0
        page.flatMapLatest { number ->
            combine(
                dao.observe(filter.from, filter.to, filter.kind, filter.pattern, 100, number * 100),
                dao.summary(filter.from, filter.to, filter.kind, filter.pattern)
            ) { entries, summary -> CashBookState(entries, summary, number, false) }
                .onStart { emit(CashBookState(page = number)) }
        }
    }.catch { emit(CashBookState(loading = false)); eventFlow.emit(CashEvent.Message("خطا در خواندن دفتر مالی")) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), CashBookState())

    fun search(text: String) { query.value = text.take(120) }
    fun setKind(kind: Int) { if (kind in -1..1) filters.value = filters.value.copy(kind = kind) }
    fun movePage(delta: Int) {
        val lastPage = ((state.value.summary.count - 1).coerceAtLeast(0) / 100).toInt()
        page.value = (page.value + delta).coerceIn(0, lastPage)
    }

    fun setDates(from: String, to: String): Boolean {
        val start = if (from.isBlank()) "0001/01/01" else validDate(from)
        val end = if (to.isBlank()) "9999/12/30" else validDate(to)
        if (start == null || end == null || start > end) {
            message("بازهٔ تاریخ معتبر نیست؛ مانند ۱۴۰۵/۰۱/۰۱ وارد کنید")
            return false
        }
        filters.value = filters.value.copy(from = start, to = end)
        return true
    }

    private fun validDate(raw: String): String? {
        val normalized = AccountingRules.normalizeDate(raw).takeIf { it.isNotEmpty() } ?: return null
        return try {
            val parts = normalized.split('/').map { it.toInt() }
            val calendar = android.icu.util.Calendar.getInstance(android.icu.util.ULocale("fa_IR@calendar=persian"))
            calendar.isLenient = false
            calendar.clear()
            calendar.set(parts[0], parts[1] - 1, parts[2])
            calendar.timeInMillis // Validate leap years too, using Android's Persian calendar.
            normalized
        } catch (_: IllegalArgumentException) { null }
    }

    fun save(original: CashEntry?, title: String, category: String, amount: String, income: Boolean, date: String, note: String, onSaved: () -> Unit) {
        val money = AccountingRules.positiveMoney(amount)
        val validDate = validDate(date)
        if (title.isBlank() || category.isBlank() || title.length > 120 || category.length > 60 || note.length > 1000 || money == null || validDate == null) {
            formErrorState.value = "عنوان، دسته، تاریخ معتبر و مبلغ صحیحِ مثبت (حداکثر یک تریلیون تومان) لازم است"
            return
        }
        formErrorState.value = null
        perform {
            val entry = CashEntry(original?.id ?: 0, title.trim(), category.trim(), money, income, validDate, note.trim(), original?.createdAt ?: System.currentTimeMillis())
            withContext(Dispatchers.IO) {
                if (original == null) dao.insert(entry) else check(dao.update(entry) == 1)
            }
            onSaved()
            eventFlow.emit(CashEvent.Message("سند ذخیره شد"))
        }
    }

    fun delete(entry: CashEntry) = perform {
        withContext(Dispatchers.IO) { check(dao.delete(entry.id) == 1) }
        // If the final record on this page was deleted, return to the preceding page.
        if (state.value.entries.size == 1 && page.value > 0) page.value -= 1
        eventFlow.emit(CashEvent.Message("سند حذف شد"))
    }

    fun export() = perform {
        // Snapshot filters at click time, not the last debounced query.
        val filter = filters.value.copy(search = query.value.trim())
        val file = withContext(Dispatchers.IO) {
            val directory = File(context.cacheDir, "reports").apply { mkdirs() }
            directory.listFiles()?.filter { System.currentTimeMillis() - it.lastModified() > 86_400_000 }?.forEach { it.delete() }
            val output = File.createTempFile("Sowda_CashBook_", ".csv", directory)
            try {
                db.withTransaction {
                    output.bufferedWriter(Charsets.UTF_8).use { writer ->
                        writer.write("\uFEFFشناسه,تاریخ,نوع,عنوان,دسته,مبلغ (تومان),یادداشت\r\n")
                        val last = dao.lastId()
                        var after = 0L
                        while (true) {
                            val entries = dao.exportPage(filter.from, filter.to, filter.kind, filter.pattern, after, last)
                            if (entries.isEmpty()) break
                            entries.forEach { entry ->
                                writer.write(listOf(entry.id.toString(), entry.date, if (entry.income) "درآمد" else "هزینه", entry.title, entry.category, entry.amount.toString(), entry.note).joinToString(",") { AccountingRules.csvCell(it) })
                                writer.write("\r\n")
                            }
                            after = entries.last().id
                        }
                    }
                }
                output
            } catch (e: Exception) { output.delete(); throw e }
        }
        eventFlow.emit(CashEvent.Export(file))
    }

    private fun message(text: String) { viewModelScope.launch { eventFlow.emit(CashEvent.Message(text)) } }
    private fun perform(block: suspend () -> Unit) {
        if (busyState.value) return
        busyState.value = true
        viewModelScope.launch {
            try { block() }
            catch (e: CancellationException) { throw e }
            catch (_: Exception) { eventFlow.emit(CashEvent.Message("عملیات انجام نشد؛ دوباره تلاش کنید")) }
            finally { busyState.value = false }
        }
    }
}
