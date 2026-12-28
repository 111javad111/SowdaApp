package com.example.arioonefactor.viewModel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.arioonefactor.data.local.db.entities.PurchaseRecord
import com.example.arioonefactor.domain.jalali.JalaliCalendar
import com.example.arioonefactor.repository.PurchaseRepository
import com.example.arioonefactor.repository.ReportRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import javax.inject.Inject

@HiltViewModel
class PurchaseViewModel @Inject constructor(
    private val repo: PurchaseRepository,
    private val reportRepo: ReportRepository
) : ViewModel() {

    val purchases: StateFlow<List<PurchaseRecord>> =
        repo.observeAll().stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    private val _message = MutableSharedFlow<String>()
    val message: SharedFlow<String> = _message

    fun recordPurchase(
        title: String, supplierName: String, amountToman: Long, paidToman: Long,
        paymentMethod: String, date: JalaliCalendar.JalaliDate, buyerId: Int?, note: String
    ) {
        viewModelScope.launch {
            val result = repo.recordPurchase(title, supplierName, amountToman, paidToman, paymentMethod, date, buyerId, note)
            _message.emit(
                if (result is PurchaseRepository.PurchaseResult.Success) "خرید ثبت شد"
                else "ثبت خرید ناموفق بود"
            )
        }
    }

    fun payPurchase(purchaseId: Int, amountToman: Long, paymentMethod: String) {
        viewModelScope.launch {
            val result = repo.payPurchase(purchaseId, amountToman, paymentMethod)
            _message.emit(
                if (result is PurchaseRepository.PurchaseResult.Success) "پرداخت ثبت شد"
                else "ثبت پرداخت ناموفق بود"
            )
        }
    }

    fun deletePurchase(id: Int) {
        viewModelScope.launch { repo.deletePurchase(id) }
    }

    fun todayJalali(): JalaliCalendar.JalaliDate = reportRepo.todayJalali()
}
