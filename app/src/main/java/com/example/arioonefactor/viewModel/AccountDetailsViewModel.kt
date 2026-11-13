package com.example.arioonefactor.viewModel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.arioonefactor.repository.AmountRepo
import com.example.arioonefactor.repository.BuyerRepo
import com.example.arioonefactor.repository.ReceiptRepo
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.launch
import javax.inject.Inject

data class TransactionItem(
    val id: Int = 0,
    val title: String,
    val date: String,
    val debit: Long = 0L,
    val credit: Long = 0L,
    /** مانده تجمعی — مثبت = بدهکار، منفی = بستانکار */
    val balance: Long = 0L,
    val isBuyerFixedDebt: Boolean = false,
    /** نوع ردیف — برای رنگ و آیکن */
    val kind: LedgerRowKind = LedgerRowKind.INVOICE,
    /** ردیف پرداختِ چسبیده به فاکتور بالایی است */
    val isSubRow: Boolean = false,

    /* ── ⭐ کلیدهای مرتب‌سازی ── */

    /** زمان واقعی ثبت — میلی‌ثانیه */
    val createdAt: Long = 0L,
    /** ۰ = خود فاکتور، ۱ = پرداختِ همان فاکتور */
    val sortSub: Int = 0
)

enum class LedgerRowKind {
    OPENING,
    INVOICE,
    INVOICE_PAYMENT,
    PAYMENT
}

data class LedgerItem(
    val id: Int = 0,
    val title: String,          // عنوان (بدهی اولیه، فاکتور، دریافتی)
    val date: String,           // تاریخ
    val debit: Long = 0L,       // بدهکار (مبلغ فاکتور یا اضافه شدن بدهی)
    val credit: Long = 0L,      // بستانکار (پرداختی مشتری)
    val balance: Long = 0L      // مانده لحظه‌ای
)

data class LedgerUiState(
    val isLoading: Boolean = true,
    val buyerName: String = "",
    val items: List<LedgerItem> = emptyList(),
    val finalBalance: Long = 0L,
    val errorMessage: String? = null
)

@HiltViewModel
class AccountDetailsViewModel @Inject constructor(
    private val buyerRepo: BuyerRepo,
    private val receiptRepo: ReceiptRepo,
    private val amountRepo: AmountRepo
) : ViewModel() {

    private val _uiState = MutableStateFlow(LedgerUiState())
    val uiState: StateFlow<LedgerUiState> = _uiState.asStateFlow()

    fun loadAccountLedger(buyerId: Int) {
        viewModelScope.launch {
            _uiState.value = _uiState.value.copy(isLoading = true)

            val buyer = buyerRepo.getBuyer(buyerId)
            if (buyer == null) {
                _uiState.value = LedgerUiState(
                    isLoading = false,
                    errorMessage = "خریدار یافت نشد"
                )
                return@launch
            }

            receiptRepo.getReceiptCustomer(buyerId)
                .catch { e ->
                    _uiState.value = LedgerUiState(
                        isLoading = false,
                        errorMessage = e.message ?: "خطا در دریافت اطلاعات"
                    )
                }
                .collect { receipts ->
                    val ledgerList = mutableListOf<LedgerItem>()
                    var runningBalance = buyer.buyerFixedDebt

                    // ۱. سطر اول: ثبت بدهی اولیه خریدار
                    if (buyer.buyerFixedDebt != 0L) {
                        ledgerList.add(
                            LedgerItem(
                                title = "مانده قبل",
                                date = buyer.date,
                                debit = buyer.buyerFixedDebt,
                                credit = 0L,
                                balance = runningBalance
                            )
                        )
                    }

                    // ۲. مرتب‌سازی بر اساس شناسه فاکتور
                    val sortedReceipts = receipts.sortedBy { it.id }

                    // ۳. محاسبه سطر به سطر بدهی و بستانکاری
                    sortedReceipts.forEach { receipt ->
                        val invoiceAmount = receipt.finalAmount  // مبلغ فاکتور
                        val paidAmount = receipt.paymentAmount   // دریافتی مربوط به فاکتور

                        runningBalance += (invoiceAmount - paidAmount)

                        ledgerList.add(
                            LedgerItem(
                                id = receipt.id,
                                title = "فاکتور شماره ${receipt.recNum}",
                                date = receipt.date,
                                debit = invoiceAmount,
                                credit = paidAmount,
                                balance = runningBalance
                            )
                        )
                    }

                    _uiState.value = LedgerUiState(
                        isLoading = false,
                        buyerName = buyer.buyerName,
                        items = ledgerList,
                        finalBalance = runningBalance
                    )
                }
        }
    }
}