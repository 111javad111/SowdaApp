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

    fun logOutAndClearData() {
        // حتما باید تو محیط IO اجرا بشه چون کار سنگین دیتابیسه
        viewModelScope.launch(Dispatchers.IO) {

            // اینجا روی همون db که بالا اینجکت کردیم صداش می‌زنیم (نه روی کلاس DataBase)
            db.clearAllTables()

        }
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
            true
        )

    val wageEnabled = fontPreferences.wageFlow
        .stateIn(
            viewModelScope,
            SharingStarted.WhileSubscribed(5000),
            true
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

    // NOTE (bug fix): these three toggles previously called
    // schedule/cancelDailyMotivation() by copy-paste accident — flipping
    // discount/tax/wage silently started/stopped the daily notification.
    // They now only persist their own preference.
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

    // ── Backup v2 (SowdaBackup) ─────────────────────────────────────────────

    fun createBackupTo(
        context: Context,
        destUri: android.net.Uri,
        password: String,
        onResult: (success: Boolean, message: String) -> Unit
    ) {
        viewModelScope.launch(Dispatchers.IO) {
            val credits = com.example.arioonefactor.buyManagment.PreferenceManager(context).getInvoiceCredits()
            val settingsJson = buildString {
                append('{')
                append("\"font_scale\":").append(fontScale.value)
                append(",\"notification_enabled\":").append(notificationEnabled.value)
                append(",\"discount_enabled\":").append(discountEnabled.value)
                append(",\"tax_enabled\":").append(taxEnabled.value)
                append(",\"wage_enabled\":").append(wageEnabled.value)
                append(",\"paper_width_dots\":").append(paperWidth.value)
                append('}')
            }
            val versionName = runCatching {
                context.packageManager.getPackageInfo(context.packageName, 0).versionName ?: "2.0.0"
            }.getOrDefault("2.0.0")
            val result = com.example.arioonefactor.backup.SowdaBackup.createBackup(
                context = context,
                db = db,
                destUri = destUri,
                password = password,
                invoiceCredits = credits,
                settingsJson = settingsJson,
                appVersionName = versionName
            )
            onResult(
                result is com.example.arioonefactor.backup.SowdaBackup.CreateResult.Success,
                when (result) {
                    is com.example.arioonefactor.backup.SowdaBackup.CreateResult.Success ->
                        "فایل پشتیبان رمزگذاری و آماده شد."
                    is com.example.arioonefactor.backup.SowdaBackup.CreateResult.Failed ->
                        "خطا در ایجاد فایل پشتیبان: ${result.message}"
                }
            )
        }
    }

    fun restoreBackupFrom(
        context: Context,
        sourceUri: android.net.Uri,
        password: String,
        onResult: (result: com.example.arioonefactor.backup.SowdaBackup.RestoreResult) -> Unit
    ) {
        viewModelScope.launch(Dispatchers.IO) {
            val result = com.example.arioonefactor.backup.SowdaBackup.restoreBackup(context, db, sourceUri, password)
            if (result is com.example.arioonefactor.backup.SowdaBackup.RestoreResult.ReadyToRestart) {
                // Commit credits synchronously — the process is about to restart.
                com.example.arioonefactor.buyManagment.PreferenceManager(context)
                    .setCreditsNow(result.invoiceCredits)
            }
            onResult(result)
        }
    }
}
