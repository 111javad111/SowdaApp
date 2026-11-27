package com.example.arioonefactor.viewModel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.arioonefactor.data.local.db.entities.ReceiptItem
import com.example.arioonefactor.data.local.db.entities.Buyer
import com.example.arioonefactor.data.local.db.entities.Receipt
import com.example.arioonefactor.repository.ReceiptRepo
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
class ReceiptViewModel @Inject constructor(
    private val repo: ReceiptRepo
) : ViewModel() {

    private val _receipts = MutableStateFlow<List<Receipt>>(emptyList())
    val receipts: StateFlow<List<Receipt>> = _receipts

    private val receiptId = MutableStateFlow<Int?>(null)

    @OptIn(ExperimentalCoroutinesApi::class)
    val receipt: StateFlow<Receipt?> =
        receiptId
            .filterNotNull()
            .flatMapLatest { id ->
                repo.getReceptById(id)
            }
            .stateIn(
                viewModelScope,
                SharingStarted.WhileSubscribed(5000),
                null
            )

    fun setReceiptId(id: Int) {
        receiptId.value = id
    }


    private val _receiptsCustomer = MutableStateFlow<List<Receipt>>(emptyList())
    val receiptCustomer: StateFlow<List<Receipt>> = _receiptsCustomer

    private val _massage = MutableSharedFlow<String>()
    val massage: SharedFlow<String> = _massage


    init {
        getReceipts()

        viewModelScope.launch {
            val newNumber: Int = repo.generateNextInvoiceNumber()
        }
    }


    suspend fun addReceipt(
        sellerName: String,
        sellerNIN: String,
        sellerPhon: String,
        sellerCN: String,
        sellerIBAN: String,
        sellerAddress: String,
        sellerBusiness: String,
        buyerId: Int,
        buyerName: String,
        buyerPhon: String,
        buyerDebt: Long,
        totalAmount: Long,
        finalAmount: Long,
        disCount: Long,
        tax: Long,
        wage: Long,
        paid: Long,
        paymentMethod: String,
        signatureBytes: ByteArray? = null, // 👈 اضافه شدن فیلد امضا با مقدار پیش‌فرض نال
        date: String = repo.getNowDate(),
        items: List<ReceiptItem>
    ): Long {

        val newNumber: Int = repo.generateNextInvoiceNumber()
        val receipt = Receipt(
            receiptNumber = newNumber,
            recNum = "INV-${repo.getNowYear()}-${newNumber.toString().padStart(4, '0')}",
            sellerName = sellerName,
            sellerNIN = sellerNIN,
            sellerPhon = sellerPhon,
            sellerCN = sellerCN,
            sellerIBAN = sellerIBAN,
            sellerAddress = sellerAddress,
            sellerBusiness = sellerBusiness,
            buyerId = buyerId,
            buyerName = buyerName,
            buyerPhon = buyerPhon,
            buyerDebt = buyerDebt,
            totalAmount = totalAmount,
            finalAmount = finalAmount,
            disCount = disCount,
            tax = tax,
            wage = wage,
            paymentAmount = paid,
            paymentMethod = paymentMethod,
            date = date,
            signatureBytes = signatureBytes // 👈 نشاندن بایت‌های امضا روی مدل دیتابیس
        )

        val result = repo.addReceipt(receipt, items)
        return result
    }

    fun getReceipts() {
        viewModelScope.launch {
            repo.getReceipts().collectLatest {
                _receipts.value = it
            }
        }
    }

    fun getReceiptCustomer(id: Int){
        viewModelScope.launch {
            repo.getReceiptCustomer(id).collectLatest {
                _receiptsCustomer.value = it
            }
        }
    }

    fun getSize(): Int {
        return receipts.value.size
    }

    suspend fun deleteReceiptById(id: Int){
            repo.deleteReceiptById(id)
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