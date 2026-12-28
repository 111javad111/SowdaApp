package com.example.arioonefactor.viewModel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.arioonefactor.data.local.db.DataBase
import com.example.arioonefactor.data.local.db.entities.Receipt
import com.example.arioonefactor.repository.ReceiptRepo
import com.example.arioonefactor.repository.ReportRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import javax.inject.Inject

/**
 * dashboard_1 data: today's register/financial slab + latest invoices.
 * All figures are SQL aggregates over ACTIVE receipts (cancelled excluded),
 * replacing the legacy in-memory filtering of every receipt item.
 */
@HiltViewModel
class DashboardViewModel @Inject constructor(
    private val db: DataBase,
    private val receiptRepo: ReceiptRepo,
    private val reportRepo: ReportRepository
) : ViewModel() {

    data class UiState(
        val isLoading: Boolean = true,
        val todaySales: Long = 0L,
        val todayCollected: Long = 0L,
        val todayReturns: Long = 0L,
        val todayProfit: Long = 0L,
        val todayInvoiceCount: Int = 0,
        val totalReceivables: Long = 0L,
        val debtorCount: Int = 0,
        val latestReceipts: List<Receipt> = emptyList()
    ) {
        val outstandingToday: Long get() = todaySales - todayCollected
    }

    private val _uiState = MutableStateFlow(UiState())
    val uiState: StateFlow<UiState> = _uiState.asStateFlow()

    init {
        viewModelScope.launch {
            receiptRepo.getReceipts().collect { receipts ->
                refresh(receipts)
            }
        }
    }

    private suspend fun refresh(allReceipts: List<Receipt>) {
        val summary = reportRepo.salesSummary(reportRepo.todayRange())
        val receivables = db.buyerDao().sumReceivables()
        val debtors = db.buyerDao().countDebtors()
        _uiState.update {
            it.copy(
                isLoading = false,
                todaySales = summary.salesFinal,
                todayCollected = summary.collected,
                todayReturns = summary.returns,
                todayProfit = summary.profit,
                todayInvoiceCount = summary.invoiceCount,
                totalReceivables = receivables,
                debtorCount = debtors,
                latestReceipts = allReceipts.filter { r -> r.status == "ACTIVE" }.take(5)
            )
        }
    }
}
