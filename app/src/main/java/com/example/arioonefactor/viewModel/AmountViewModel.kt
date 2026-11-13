package com.example.arioonefactor.viewModel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.arioonefactor.data.local.db.entities.Amount
import com.example.arioonefactor.repository.AmountRepo
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.launchIn
import kotlinx.coroutines.flow.onEach
import kotlinx.coroutines.launch
import javax.inject.Inject

@HiltViewModel
class AmountViewModel @Inject constructor(
    private val repo: AmountRepo
) : ViewModel() {

    private val _amount = MutableStateFlow<List<Amount>>(emptyList())
    val amount: StateFlow<List<Amount>> = _amount.asStateFlow()

    private val _message = MutableSharedFlow<String>()
    val message: SharedFlow<String> = _message

    fun addAmount(amount: Amount) {
        viewModelScope.launch {
            val result = repo.addAmount(amount)
            _message.emit(
                if (result) "پرداخت مشتری با موفقیت انجام شد"
                else "پرداخت مشتری ناموفق بود"
            )
        }
    }

    fun getAmount(id: Int) {
        viewModelScope.launch {
            repo.getAmount(id).collect { amounts ->
                _amount.value = amounts
            }

        }
    }
}