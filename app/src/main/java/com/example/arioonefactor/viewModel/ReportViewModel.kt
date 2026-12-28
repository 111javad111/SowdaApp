package com.example.arioonefactor.viewModel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.arioonefactor.data.local.db.dao.ProductSalesRow
import com.example.arioonefactor.domain.jalali.JalaliCalendar
import com.example.arioonefactor.repository.ReportRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import javax.inject.Inject

enum class AnalyticsPreset { DAY, WEEK, MONTH, YEAR }

data class SeriesPoint(val label: String, val value: Long)

/**
 * Sales analytics + product report data (Stitch `sowda_sales_analytics`, `_3`).
 * Note Stitch copy: «فقط محاسبه درآمد ناشی از فاکتورهای کالا» — figures come
 * from sales invoices only (cashbook excluded), SQL-aggregated.
 */
@HiltViewModel
class ReportViewModel @Inject constructor(
    private val repo: ReportRepository
) : ViewModel() {

    data class UiState(
        val preset: AnalyticsPreset = AnalyticsPreset.MONTH,
        val anchor: JalaliCalendar.JalaliDate = JalaliCalendar.JalaliDate(1405, 1, 1),
        val summary: ReportRepository.SalesSummary = ReportRepository.SalesSummary(0, 0, 0, 0, 0),
        val series: List<SeriesPoint> = emptyList(),
        val productRows: List<ProductSalesRow> = emptyList(),
        val isLoading: Boolean = true
    )

    private val _uiState = MutableStateFlow(UiState())
    val uiState: StateFlow<UiState> = _uiState.asStateFlow()

    init {
        val today = repo.todayJalali()
        _uiState.value = UiState(anchor = today)
        refresh()
    }

    fun selectPreset(preset: AnalyticsPreset) {
        _uiState.update { it.copy(preset = preset, isLoading = true) }
        refresh()
    }

    /** Moves the anchor by one preset unit (month/year navigation). */
    fun moveAnchor(deltaMonths: Int) {
        _uiState.update { state ->
            val a = state.anchor
            var total = (a.year * 12 + (a.month - 1)) + deltaMonths
            val y = total / 12
            val m = total % 12 + 1
            state.copy(
                anchor = JalaliCalendar.JalaliDate(y, m, 1),
                isLoading = true
            )
        }
        refresh()
    }

    fun todayJalali(): JalaliCalendar.JalaliDate = repo.todayJalali()

    private fun rangeFor(state: UiState): ReportRepository.DayRange = when (state.preset) {
        AnalyticsPreset.DAY -> {
            val day = JalaliCalendar.toEpochDay(state.anchor)
            ReportRepository.DayRange(day, day)
        }
        AnalyticsPreset.WEEK -> repo.lastDaysRange(7)
        AnalyticsPreset.MONTH -> repo.jalaliMonthRange(state.anchor.year, state.anchor.month)
        AnalyticsPreset.YEAR -> repo.jalaliYearRange(state.anchor.year)
    }

    private fun refresh() {
        val state = _uiState.value
        val range = rangeFor(state)
        viewModelScope.launch {
            val summary = repo.salesSummary(range)
            val series = when (state.preset) {
                AnalyticsPreset.DAY -> listOf(
                    SeriesPoint("فروش روز", summary.salesFinal)
                )
                AnalyticsPreset.WEEK, AnalyticsPreset.MONTH -> {
                    // Cap points for very long ranges.
                    val daily = repo.dailySeries(range)
                    daily.takeLast(31).map { (jd, v) ->
                        SeriesPoint("${jd.day} ${JalaliCalendar.monthNameFa(jd.month)}", v)
                    }
                }
                AnalyticsPreset.YEAR -> {
                    val points = mutableListOf<SeriesPoint>()
                    for (m in 1..12) {
                        val monthRange = repo.jalaliMonthRange(state.anchor.year, m)
                        val s = repo.salesSummary(monthRange)
                        points.add(SeriesPoint(JalaliCalendar.monthNameFa(m), s.salesFinal))
                    }
                    points
                }
            }
            val rows = repo.productReport(range)
            _uiState.update {
                it.copy(summary = summary, series = series, productRows = rows, isLoading = false)
            }
        }
    }
}
