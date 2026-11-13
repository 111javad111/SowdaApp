package com.example.arioonefactor.viewModel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.arioonefactor.data.local.store.AppThemeType
import com.example.arioonefactor.data.local.store.ThemePreferences
import com.example.arioonefactor.ui.theme.AppColors
import com.example.arioonefactor.ui.theme.ThemePalette
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first // 🌟 حتماً این ایمپورت اضافه شود
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import javax.inject.Inject

@HiltViewModel
class ThemeViewModel @Inject constructor(
    private val preferences: ThemePreferences
) : ViewModel() {

    private val _isLoading = MutableStateFlow(true)
    val isLoading: StateFlow<Boolean> = _isLoading.asStateFlow()

    val currentTheme = preferences.themeFlow
        .stateIn(
            viewModelScope,
            SharingStarted.WhileSubscribed(5000),
            AppThemeType.BLUE
        )

    init {
        viewModelScope.launch {
            // 🌟 اصلاح اصلی اینجاست:
            // به جای لیسن کردن روی currentTheme، مستقیم منتظر اولین امیت واقعی از دیسک می‌مانیم.
            // متد first() اجرای کوروتین را تا زمان خوانده شدن کامل دیتا از حافظه معلق (Suspend) نگه می‌دارد.
            preferences.themeFlow.first()

            // حالا که مطمئن هستیم دیتای واقعی لود شده و در کامپوز اعمال می‌شود، اسپلش اسکرین را برمی‌داریم
            _isLoading.value = false
        }
    }

    fun changeTheme(theme: AppThemeType) {
        viewModelScope.launch {
            preferences.setTheme(theme)
        }
    }

    fun getThemeColors(type: AppThemeType): AppColors {
        return when (type) {
            AppThemeType.BLUE -> ThemePalette.blueTheme()
            AppThemeType.GRAY -> ThemePalette.grayTheme()
            AppThemeType.DARK -> ThemePalette.darkTheme()
//            AppThemeType.CARAMEL -> ThemePalette.caramelTheme()
//            AppThemeType.PURPLE -> ThemePalette.purpleLightTheme()
//            AppThemeType.GREEN -> ThemePalette.greenTheme()

        }
    }
}