package com.example.arioonefactor.viewModel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.arioonefactor.data.local.db.entities.Buyer
import com.example.arioonefactor.repository.BuyerRepo
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.launch
import javax.inject.Inject


@HiltViewModel
class BuyerViewModel @Inject constructor(
    private val repo: BuyerRepo
) : ViewModel() {

    private val _buyers = MutableStateFlow<List<Buyer>>(emptyList())
    val buyers: StateFlow<List<Buyer>> = _buyers

    private val _buyer = MutableStateFlow<Buyer?>(null)
    val buyer: StateFlow<Buyer?> = _buyer

    private val _massage = MutableSharedFlow<String>()
    val massage: SharedFlow<String> = _massage

    init {
        getBuyers()
    }
    fun addBuyer(
        name: String,
        phon: String,
        debt: Long,
        fixDebt: Long,
        address: String,
        type: Boolean,
        date: String = repo.getNowDate()
    ) {
        val buyer = Buyer(
            buyerName = name,
            buyerPhone = phon,
            buyerDebt = debt,
            buyerFixedDebt = fixDebt,
            buyerAddress = address,
            type = type,
            date = date
        )
        viewModelScope.launch {
            val result = repo.addBuyer(buyer)
            _massage.emit(
                if (result) "مشتری با موفقیت اضافه شد" else "اضافه کردن مشتری ناموفق بود"
            )
        }
    }

    fun getBuyers(){
        viewModelScope.launch {
            repo.getBuyers().collectLatest{
                _buyers.value = it
            }
        }
    }

    fun getBuyer(id: Int, onResult: (buyer: Buyer) -> Unit){
        viewModelScope.launch {
            val result = repo.getBuyer(id)
            result?.let {
                onResult(it)
            }
        }
    }

    fun getBuyer(id: Int){
        viewModelScope.launch {
            _buyer.value = repo.getBuyer(id)
        }
    }

    fun getBuyerByList(id: Int) = buyers.map { list ->
        list.firstOrNull { it.id == id }
    }


    fun updateBuyer(buyer: Buyer){
        viewModelScope.launch {
            repo.updateBuyer(buyer)
        }
    }

    fun deleteBuyer(id: Int){
        viewModelScope.launch {
            repo.deleteBuyer(id)
        }
    }

    fun getSize(): Int {
        return buyers.value.size
    }

    fun setDate(): String {
        var date = ""
        viewModelScope.launch {
              date = repo.getNowDate()
        }

        return date
    }

    fun setHour(): String {
        var hour = ""
        viewModelScope.launch {
               hour = repo.getNowHour()
        }
        return hour
    }
}