package com.example.arioonefactor.viewModel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.arioonefactor.data.local.db.entities.Product
import com.example.arioonefactor.data.local.db.entities.ReceiptItem
import com.example.arioonefactor.repository.ProductRepo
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
class ProductViewModel @Inject constructor(
    private val repo: ProductRepo,
    private val recIRepo: ReceiptItemRepo
): ViewModel(){

    private val _products = MutableStateFlow<List<Product>>(emptyList())
    val products: StateFlow<List<Product>> = _products

    private val _product = MutableStateFlow<Product?>(null)
    val product: StateFlow<Product?> = _product


    private val receiptItemName = MutableStateFlow<String?>(null)


    private val _massage = MutableSharedFlow<String>()
    val massage: SharedFlow<String> = _massage

    init { getProducts() }

    fun addProduct(
        name: String,
        price: Long?,
        sellePrice: Long?,
        type: String,
        details: String,
        img: String?,
        date: String = repo.getNowDate(),
        consumerPrice: Long? = null
    ) {
        val product = Product(
            name = name,
            price = price,
            sellePrice = sellePrice,
            type = type,
            img = img,
            details = details,
            date = date,
            consumerPrice = consumerPrice
        )
        viewModelScope.launch {
            val result = repo.addProduct(product)
            _massage.emit(
                if (result) "محصول با موفقیت اضافه شد" else "اضافه کردن محصول ناموفق بود"
            )
        }
    }

    fun getProducts(){
        viewModelScope.launch {
            repo.getProducts().collectLatest{
                _products.value = it
            }
        }
    }

    fun getProduct(id: Int, onResult: (product: Product) -> Unit){
        viewModelScope.launch {
            val result = repo.getProduct(id)
            result?.let {
                onResult(it)
            }
        }
    }


    fun getProduct(id: Int) {
        viewModelScope.launch {
            _product.value = repo.getProduct(id)
        }
    }


    @OptIn(ExperimentalCoroutinesApi::class)
    val receiptItemsByName: StateFlow<List<ReceiptItem>> =
        receiptItemName
            .filterNotNull()
            .flatMapLatest { name ->
                recIRepo.getReceiptItems(name)
            }
            .stateIn(
                viewModelScope,
                SharingStarted.WhileSubscribed(5000),
                emptyList()
            )


    fun setReceiptItem(name: String){
        receiptItemName.value = name
    }

    fun updateProduct(product: Product){
        viewModelScope.launch {
            repo.updateProduct(product)
        }
    }

    fun deleteProduct(id: Int){
        viewModelScope.launch {
            repo.deleteProduct(id)
        }
    }

    fun getSize(): Int {
        return products.value.size
    }

    fun setDate(){
        viewModelScope.launch {
            _massage.emit(
                repo.getNowDate()
            )
        }
    }

    fun setHour(){
        viewModelScope.launch {
            _massage.emit(
                repo.getNowHour()
            )
        }
    }
}