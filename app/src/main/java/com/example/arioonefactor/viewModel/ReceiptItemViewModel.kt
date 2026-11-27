package com.example.arioonefactor.viewModel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.arioonefactor.data.local.db.entities.ReceiptItem
import com.example.arioonefactor.repository.ReceiptItemRepo
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.flow.filterNotNull
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import javax.inject.Inject


@HiltViewModel
class ReceiptItemViewModel @Inject constructor(
    private val repo: ReceiptItemRepo
) : ViewModel() {


    private val _allReceiptItems = MutableStateFlow<List<ReceiptItem>>(emptyList())
    val allReceiptItems: StateFlow<List<ReceiptItem>> = _allReceiptItems

    // لیست آیتم‌های امروز
    private val _todayReceiptItems = MutableStateFlow<List<ReceiptItem>>(emptyList())
    val todayReceiptItems: StateFlow<List<ReceiptItem>> = _todayReceiptItems

    // لیست آیتم‌های ماه جاری
    private val _currentMonthReceiptItems = MutableStateFlow<List<ReceiptItem>>(emptyList())
    val currentMonthReceiptItems: StateFlow<List<ReceiptItem>> = _currentMonthReceiptItems


    private val _currentYearReceiptItems = MutableStateFlow<List<ReceiptItem>>(emptyList())
    val currentYearReceiptItems: StateFlow<List<ReceiptItem>> = _currentYearReceiptItems

    // وضعیت‌های مربوط به آمار امروز
    private val _todaySalesSum = MutableStateFlow<Long>(0L)
    val todaySalesSum: StateFlow<Long> = _todaySalesSum

    private val _todayProfitSum = MutableStateFlow<Long>(0L)
    val todayProfitSum: StateFlow<Long> = _todayProfitSum

    // وضعیت‌های مربوط به آمار ماه جاری
    private val _currentMonthSalesSum = MutableStateFlow<Long>(0L)
    val currentMonthSalesSum: StateFlow<Long> = _currentMonthSalesSum

    private val _currentMonthProfitSum = MutableStateFlow<Long>(0L)
    val currentMonthProfitSum: StateFlow<Long> = _currentMonthProfitSum


    private val _currentYearSalesSum = MutableStateFlow<Long>(0L)
    val currentYearSalesSum: StateFlow<Long> = _currentYearSalesSum


    private val _currentYearProfitSum = MutableStateFlow<Long>(0L)
    val currentYearProfitSum: StateFlow<Long> = _currentYearProfitSum

    private val receiptItemId = MutableStateFlow<Int?>(null)

    @OptIn(ExperimentalCoroutinesApi::class)
    val receiptItemsById: StateFlow<List<ReceiptItem>> =
        receiptItemId
            .filterNotNull()
            .flatMapLatest { id ->
                repo.getReceiptItems(id)
            }
            .stateIn(
                viewModelScope,
                SharingStarted.WhileSubscribed(5000),
                emptyList()
            )

    fun setReceiptItemId(id: Int) {
        receiptItemId.value = id
    }

    private val _massage = MutableSharedFlow<String>()
    val massage: SharedFlow<String> = _massage


    private var collectionJob: kotlinx.coroutines.Job? = null

    init {
        getReceiptItem()
    }

    fun addReceiptItem(receiptItem: ReceiptItem) {
        val newReceiptItem = ReceiptItem(
            receiptId = receiptItem.receiptId,
            productName = receiptItem.productName,
            type = receiptItem.type,
            quantity = receiptItem.quantity,
            unitPrice = receiptItem.unitPrice,
            totalPrice = receiptItem.totalPrice,
            profit = receiptItem.profit,
            returned = receiptItem.returned,
            date = repo.getNowDate(),
            consumerPrice = receiptItem.consumerPrice
        )
        viewModelScope.launch {
            val result = repo.addReceiptItem(newReceiptItem)
            _massage.emit(
                if (result) "فاکتور با موفقیت اضافه شد" else "اضافه کردن فاکتور ناموفق بود"
            )
        }
    }

    fun getReceiptItem() {
        // Repeated refreshes must not create duplicate database subscriptions.
        collectionJob?.cancel()
        collectionJob = viewModelScope.launch {
            val clock = kotlinx.coroutines.flow.flow {
                while (true) {
                    emit(repo.getNowDate())
                    kotlinx.coroutines.delay(60_000)
                }
            }.distinctUntilChanged()
            kotlinx.coroutines.flow.combine(repo.getReceiptItems(), clock) { items, today -> items to today }
                .flowOn(kotlinx.coroutines.Dispatchers.Default)
                .collectLatest { (allItems, today) ->
                    kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.Default) {
                        _allReceiptItems.value = allItems
                        val todayList = ArrayList<ReceiptItem>()
                        val monthList = ArrayList<ReceiptItem>()
                        val yearList = ArrayList<ReceiptItem>()
                        for (item in allItems) {
                            val date = com.example.arioonefactor.accounting.AccountingRules.normalizeDate(item.date)
                            if (date.take(4) == today.take(4)) {
                                yearList.add(item)
                                if (date.take(7) == today.take(7)) {
                                    monthList.add(item)
                                    if (date == today) todayList.add(item)
                                }
                            }
                        }
                        _todayReceiptItems.value = todayList
                        _currentMonthReceiptItems.value = monthList
                        _currentYearReceiptItems.value = yearList
                        _todaySalesSum.value = todayList.sumOf { com.example.arioonefactor.accounting.AccountingRules.netSale(it.totalPrice, it.returned) }
                        _currentMonthSalesSum.value = monthList.sumOf { com.example.arioonefactor.accounting.AccountingRules.netSale(it.totalPrice, it.returned) }
                        _currentYearSalesSum.value = yearList.sumOf { com.example.arioonefactor.accounting.AccountingRules.netSale(it.totalPrice, it.returned) }
                        // Returned profit is already stored with its negative sign by invoice creation.
                        _todayProfitSum.value = todayList.sumOf { it.profit }
                        _currentMonthProfitSum.value = monthList.sumOf { it.profit }
                        _currentYearProfitSum.value = yearList.sumOf { it.profit }
                    }
                }
        }
    }

    fun setDate() {
        viewModelScope.launch {
            _massage.emit(
                repo.getNowDate()
            )
        }
    }

    fun setHour() {
        viewModelScope.launch {
            _massage.emit(
                repo.getNowHour()
            )
        }
    }
}