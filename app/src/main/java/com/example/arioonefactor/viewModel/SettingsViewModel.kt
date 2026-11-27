package com.example.arioonefactor.viewModel

import android.content.Context
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.arioonefactor.data.local.db.DataBase
import com.example.arioonefactor.data.local.store.FontPreferences
import com.example.arioonefactor.notification.cancelDailyMotivation
import com.example.arioonefactor.notification.scheduleDailyMotivation
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import javax.inject.Inject


@HiltViewModel
class SettingsViewModel @Inject constructor(
    private val fontPreferences: FontPreferences,
    private val db: DataBase
) : ViewModel() {

    suspend fun logOutAndClearData() = kotlinx.coroutines.withContext(Dispatchers.IO) {
        db.clearAllTables()
    }

    val fontScale = fontPreferences.fontScale
        .stateIn(
            viewModelScope,
            SharingStarted.WhileSubscribed(5000),
            1f
        )

    val notificationEnabled = fontPreferences.notificationFlow
        .stateIn(
            viewModelScope,
            SharingStarted.WhileSubscribed(5000),
            true
        )

    val discountEnabled = fontPreferences.discountFlow
        .stateIn(
            viewModelScope,
            SharingStarted.WhileSubscribed(5000),
            true
        )

    val taxEnabled = fontPreferences.taxFlow
        .stateIn(
            viewModelScope,
            SharingStarted.WhileSubscribed(5000),
            false
        )

    val wageEnabled = fontPreferences.wageFlow
        .stateIn(
            viewModelScope,
            SharingStarted.WhileSubscribed(5000),
            false
        )

    val paperWidth = fontPreferences.paperWidthFlow
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), 384)

    fun setPaperWidth(dots: Int) = viewModelScope.launch {
        fontPreferences.setPaperWidth(dots)
    }

    fun updateFontScale(scale: Float) {
        viewModelScope.launch {
            fontPreferences.setFontScale(scale)
        }
    }

    fun toggleNotification(context: Context, enabled: Boolean) {
        viewModelScope.launch {

            fontPreferences.setNotificationEnabled(enabled)

            if (enabled) {
                scheduleDailyMotivation(context)
            } else {
                cancelDailyMotivation(context)
            }
        }
    }

    fun toggleDiscount(context: Context, enabled: Boolean) {
        viewModelScope.launch {
            fontPreferences.setDiscountEnabled(enabled)
        }
    }

    fun toggleTax(context: Context, enabled: Boolean) {
        viewModelScope.launch {
            fontPreferences.setTaxEnabled(enabled)
        }
    }

    fun toggleWage(context: Context, enabled: Boolean) {
        viewModelScope.launch {
            fontPreferences.setWageEnabled(enabled)
        }
    }
}
