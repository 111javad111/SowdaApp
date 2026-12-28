package com.example.arioonefactor.viewModel

import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateMapOf
import androidx.lifecycle.ViewModel
import com.example.arioonefactor.data.local.db.entities.Product
import com.example.arioonefactor.repository.InvoiceRepository
import com.example.arioonefactor.repository.ReceiptItemRepo
import com.example.arioonefactor.repository.ReceiptRepo
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject

@HiltViewModel
class InvoiceViewModel @Inject constructor(
    private val receiptRepo: ReceiptRepo,
    private val receiptItemRepo: ReceiptItemRepo,
    private val invoiceRepository: InvoiceRepository,
) : ViewModel() {

    /** Atomic invoice recording (single Room transaction — see InvoiceRepository). */
    suspend fun recordInvoice(request: InvoiceRepository.RecordRequest): InvoiceRepository.RecordResult =
        invoiceRepository.recordInvoice(request)

    /** Status-flip cancellation with balance/stock reversal (never a hard delete). */
    suspend fun cancelInvoice(receiptId: Int, reason: String?): InvoiceRepository.CancelResult =
        invoiceRepository.cancelInvoice(receiptId, reason)

    // ═══════════ محصولات فروش ═══════════
    val selectedIds = mutableStateListOf<Int>()
    val selectedProducts = mutableStateListOf<Product>()

    // ═══════════ محصولات مرجوعی ═══════════
    val selectedReturnedIds = mutableStateListOf<Int>()
    val selectedReturnedProducts = mutableStateListOf<Product>()

    /**
     * ⭐ تعداد وارد‌شده برای هر محصول — کلید: productId
     * چون در ViewModel است، با جابه‌جایی بین مراحل (Crossfade) از بین نمی‌رود.
     */
    val quantities = mutableStateMapOf<Int, String>()
    val returnedQuantities = mutableStateMapOf<Int, String>()

    // ---------- فروش ----------
    fun addProduct(product: Product) {
        if (!selectedIds.contains(product.id)) selectedIds.add(product.id)
        if (selectedProducts.none { it.id == product.id }) selectedProducts.add(product)
        // مقدار قبلی حفظ می‌شود؛ فقط اگر تازه است صفر بگذار
        quantities.putIfAbsent(product.id, "0")
    }

    fun removeProduct(id: Int) {
        selectedIds.remove(id)
        selectedProducts.removeAll { it.id == id }
        quantities.remove(id)
    }

    fun setQuantity(id: Int, value: String) {
        quantities[id] = value
    }

    fun getQuantity(id: Int): String = quantities[id] ?: "0"

    // ---------- مرجوعی ----------
    fun addReturnedProduct(product: Product) {
        if (!selectedReturnedIds.contains(product.id)) selectedReturnedIds.add(product.id)
        if (selectedReturnedProducts.none { it.id == product.id }) {
            selectedReturnedProducts.add(product)
        }
        returnedQuantities.putIfAbsent(product.id, "0")
    }

    fun removeReturnedProduct(id: Int) {
        selectedReturnedIds.remove(id)
        selectedReturnedProducts.removeAll { it.id == id }
        returnedQuantities.remove(id)
    }

    fun setReturnedQuantity(id: Int, value: String) {
        returnedQuantities[id] = value
    }

    fun getReturnedQuantity(id: Int): String = returnedQuantities[id] ?: "0"

    /** بعد از ثبت فاکتور حتماً صدا بزن */
    fun clearAll() {
        selectedIds.clear()
        selectedProducts.clear()
        selectedReturnedIds.clear()
        selectedReturnedProducts.clear()
        quantities.clear()
        returnedQuantities.clear()
    }
}
