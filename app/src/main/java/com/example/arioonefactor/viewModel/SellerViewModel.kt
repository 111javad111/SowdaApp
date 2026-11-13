package com.example.arioonefactor.viewModel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.arioonefactor.data.local.db.entities.Seller
import com.example.arioonefactor.repository.SellerRepo
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.launch
import okhttp3.Address
import javax.inject.Inject

@HiltViewModel
class SellerViewModel @Inject constructor(
    private val repo: SellerRepo
) : ViewModel() {



    private val _seller = MutableStateFlow<Seller?>(null)
    val seller = _seller.asStateFlow()

    private val _massage = MutableSharedFlow<String>()
    val massage: SharedFlow<String> = _massage


    val isProfileCompleted: Flow<Boolean> =
        seller.map { s ->
            s != null &&
                    s.sellerName.isNotBlank()
        }


    init {
        getSeller()
    }

    fun addSeller(
        sellerName: String,
        businessName: String,
        sellerNIN: String,
        sellerPhone: String,
        sellerCN: String,
        sellerIBAN: String,
        sellerGender: Boolean,
        address: String,
        date: String = repo.getNowDate()
    ) {
        val seller = Seller(
            sellerName = sellerName,
            businessName = businessName,
            sellerNIN = sellerNIN,
            sellerPhone = sellerPhone,
            sellerCN = sellerCN,
            sellerIBAN = sellerIBAN,
            address = address,
            type = sellerGender,
            date = date
        )
        viewModelScope.launch {
            val result = repo.addSeller(seller)
            _massage.emit(
                if (result) "مشتری با موفقیت اضافه شد" else "اضافه کردن مشتری ناموفق بود"
            )
        }
    }

    fun getSeller() {
        viewModelScope.launch {
            repo.getSeller().collectLatest {
                _seller.value = it
            }
        }
    }

    fun deleteSeller(seller: Seller){
        viewModelScope.launch {
            repo.deleteSeller(seller)
        }
    }

    fun updateSeller(seller: Seller){
        viewModelScope.launch {
            repo.updateSeller(seller)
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