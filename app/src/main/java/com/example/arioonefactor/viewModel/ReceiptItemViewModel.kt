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
            date = repo.getNowDate()
        )
        viewModelScope.launch {
            val result = repo.addReceiptItem(newReceiptItem)
            _massage.emit(
                if (result) "فاکتور با موفقیت اضافه شد" else "اضافه کردن فاکتور ناموفق بود"
            )
        }
    }

//    fun getReceiptItem(){
//        viewModelScope.launch {
//            repo.getReceiptItems().collectLatest{
//                _receiptItems.value = it
//            }
//        }
//    }



    // متد اصلی برای دریافت و تفکیک آیتم‌ها
//    fun getReceiptItem() {
//        viewModelScope.launch {
//            // ۱. گرفتن تاریخ امروز از ریپازیتوری
//            val todayDateStr = repo.getNowDate() // خروجی مثلاً: "1405/02/13"
//
//            // ۲. جدا کردن سال و ماه (۷ کاراکتر اول، مثلاً: "1405/02")
//            // استفاده از take(7) امن‌تر است تا اگر طول رشته کمتر بود کرش نکند
//            val currentMonthStr = todayDateStr.take(7)
//
//            // ۳. گوش دادن به جریان داده‌های ریپازیتوری
//            repo.getReceiptItems().collectLatest { allItems ->
//                // ذخیره کل لیست
//                _allReceiptItems.value = allItems
//
//                // فیلتر بر اساس دقیقاً امروز
//                _todayReceiptItems.value = allItems.filter { item ->
//                    item.date == todayDateStr
//                }
//
//                // فیلتر بر اساس ماه جاری
//                _currentMonthReceiptItems.value = allItems.filter { item ->
//                    item.date.startsWith(currentMonthStr)
//                }
//            }
//        }
//    }

    fun getReceiptItem() {
        viewModelScope.launch {
            // BUG FIX: legacy code compared UNPADDED date strings with
            // `take(7)` prefixes ("1405/8/20".take(7) == "1405/8/2"), which
            // silently excluded most days of single-digit months from the
            // monthly sums. Dates are now PARSED to JalaliDate and compared
            // by (year, month, day) components — padded and unpadded legacy
            // strings both work. (New SQL aggregates live in ReportRepository;
            // this in-memory path is kept for the legacy dashboard cards.)
            val today = com.example.arioonefactor.domain.jalali.JalaliCalendar.parse(repo.getNowDate())
                ?: com.example.arioonefactor.domain.jalali.JalaliCalendar.fromEpochMillis(
                    System.currentTimeMillis(),
                    com.example.arioonefactor.repository.LedgerRepository.TEHRAN_OFFSET_MILLIS
                )

            repo.getReceiptItems().collectLatest { allItems ->
                _allReceiptItems.value = allItems

                fun JalaliOf(item: com.example.arioonefactor.data.local.db.entities.ReceiptItem) =
                    com.example.arioonefactor.domain.jalali.JalaliCalendar.parse(item.date)

                val todayList = allItems.filter { JalaliOf(it) == today }
                _todayReceiptItems.value = todayList
                _todaySalesSum.value = todayList.sumOf { it.totalPrice }
                _todayProfitSum.value = todayList.sumOf { it.profit }

                val monthList = allItems.filter {
                    JalaliOf(it)?.let { jd -> jd.year == today.year && jd.month == today.month } == true
                }
                _currentMonthReceiptItems.value = monthList
                _currentMonthSalesSum.value = monthList.sumOf { it.totalPrice }
                _currentMonthProfitSum.value = monthList.sumOf { it.profit }

                val yearList = allItems.filter { JalaliOf(it)?.year == today.year }
                _currentYearReceiptItems.value = yearList
                _currentYearSalesSum.value = yearList.sumOf { it.totalPrice }
                _currentYearProfitSum.value = yearList.sumOf { it.profit }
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