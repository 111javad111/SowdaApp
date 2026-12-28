package com.example.arioonefactor.viewModel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.arioonefactor.data.local.db.entities.CashbookEntry
import com.example.arioonefactor.domain.jalali.JalaliCalendar
import com.example.arioonefactor.domain.model.CashbookKind
import com.example.arioonefactor.repository.CashbookRepository
import com.example.arioonefactor.repository.ReportRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import javax.inject.Inject
import javax.inject.Singleton

enum class CashbookPreset { TODAY, LAST_7_DAYS, THIS_MONTH, THIS_YEAR, ALL }

data class CashbookRange(val fromDay: Long, val toDay: Long, val label: String)

@Singleton
class CashbookRangeProvider @Inject constructor(
    private val reportRepo: ReportRepository
) {
    fun rangeFor(preset: CashbookPreset, nowMillis: Long = System.currentTimeMillis()): CashbookRange {
        val today = JalaliCalendar.toEpochDay(reportRepo.todayJalali(nowMillis))
        val todayJd = JalaliCalendar.fromEpochDay(today)
        return when (preset) {
            CashbookPreset.TODAY -> CashbookRange(today, today, "امروز")
            CashbookPreset.LAST_7_DAYS -> CashbookRange(today - 6, today, "۷ روز اخیر")
            CashbookPreset.THIS_MONTH -> CashbookRange(
                JalaliCalendar.toEpochDay(JalaliCalendar.JalaliDate(todayJd.year, todayJd.month, 1)),
                today,
                "این ماه"
            )
            CashbookPreset.THIS_YEAR -> CashbookRange(
                JalaliCalendar.toEpochDay(JalaliCalendar.JalaliDate(todayJd.year, 1, 1)),
                today,
                "امسال"
            )
            CashbookPreset.ALL -> CashbookRange(0L, today, "همه")
        }
    }

    fun customRange(from: JalaliCalendar.JalaliDate, to: JalaliCalendar.JalaliDate): CashbookRange =
        CashbookRange(
            JalaliCalendar.toEpochDay(from),
            JalaliCalendar.toEpochDay(to),
            "${JalaliCalendar.format(from)} تا ${JalaliCalendar.format(to)}"
        )
}

@HiltViewModel
class CashbookViewModel @Inject constructor(
    private val repo: CashbookRepository,
    private val rangeProvider: CashbookRangeProvider,
    private val reportRepo: ReportRepository
) : ViewModel() {

    private val _preset = MutableStateFlow(CashbookPreset.THIS_MONTH)
    val preset: StateFlow<CashbookPreset> = _preset

    private val _customRange = MutableStateFlow<CashbookRange?>(null)

    private val _message = MutableSharedFlow<String>()
    val message: SharedFlow<String> = _message

    @OptIn(ExperimentalCoroutinesApi::class)
    val entries: StateFlow<List<CashbookEntry>> = combine(_preset, _customRange) { p, c ->
        c ?: rangeProvider.rangeFor(p)
    }.flatMapLatest { range ->
        repo.observeRange(range.fromDay, range.toDay)
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val range: StateFlow<CashbookRange> = combine(_preset, _customRange) { p, c ->
        c ?: rangeProvider.rangeFor(p)
    }.stateIn(
        viewModelScope, SharingStarted.WhileSubscribed(5000),
        rangeProvider.rangeFor(CashbookPreset.THIS_MONTH)
    )

    val totals: StateFlow<CashbookRepository.Totals> = combine(entries, range) { _, r -> r }
        .flatMapLatest { r -> kotlinx.coroutines.flow.flow { emit(repo.totals(r.fromDay, r.toDay)) } }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), CashbookRepository.Totals(0, 0))

    val categories: StateFlow<List<String>> =
        repo.observeCategories().stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    fun selectPreset(preset: CashbookPreset) {
        _customRange.value = null
        _preset.value = preset
    }

    fun selectCustom(from: JalaliCalendar.JalaliDate, to: JalaliCalendar.JalaliDate) {
        _customRange.value = rangeProvider.customRange(from, to)
    }

    fun addEntry(
        kind: CashbookKind, title: String, category: String, amountToman: Long,
        paymentMethod: String, note: String, date: JalaliCalendar.JalaliDate, buyerId: Int? = null
    ) {
        viewModelScope.launch {
            runCatching {
                repo.addEntry(kind, title, category, amountToman, paymentMethod, note, date, buyerId)
            }.onSuccess { _message.emit("سند نقدی ثبت شد") }
                .onFailure { _message.emit("ثبت سند ناموفق بود") }
        }
    }

    fun updateEntry(entry: CashbookEntry, date: JalaliCalendar.JalaliDate) {
        viewModelScope.launch {
            runCatching { repo.updateEntry(entry, date) }
            _message.emit("سند به‌روزرسانی شد")
        }
    }

    fun deleteEntry(id: Int) {
        viewModelScope.launch {
            repo.deleteEntry(id)
            _message.emit("سند حذف شد")
        }
    }

    fun todayJalali(): JalaliCalendar.JalaliDate = reportRepo.todayJalali()
}
