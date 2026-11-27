package com.example.arioonefactor.buyManagment

import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.distinctUntilChanged
import android.content.Context
import android.content.SharedPreferences
import android.util.Log
import androidx.security.crypto.EncryptedSharedPreferences
import androidx.security.crypto.MasterKey

/**
 * ═══════════════════════════════════════════════════════════════
 * نسخه‌ی امن و رمزنگاری‌شده‌ی PreferenceManager
 * - مقادیر با AES-256 رمزگذاری می‌شوند
 * - هکرها نمی‌توانند فایل XML را مستقیماً ویرایش کنند
 * - تمام متدهای قبلی حفظ شده‌اند (تغییری در سایر بخش‌های پروژه نیاز نیست)
 * ═══════════════════════════════════════════════════════════════
 */
class PreferenceManager(private val context: Context) {

    companion object {
        private const val TAG = "SecurePrefs"
        private const val PREFS_FILE_NAME = "SevdaPrefs" // همان اسم قبلی
        private const val KEY_INVOICE_CREDITS = "invoice_credits"
        private val creditLock = Any()
        private const val DEFAULT_CREDITS = 10 // هدیه اول نصب
    }

    // ⭐ ساخت MasterKey (کلید اصلی رمزنگاری)
    private val masterKey: MasterKey by lazy {
        MasterKey.Builder(context)
            .setKeyScheme(MasterKey.KeyScheme.AES256_GCM)
            .build()
    }

    // ⭐ ساخت SharedPreferences رمزنگاری‌شده با مدیریت خطا
    private val sharedPreferences: SharedPreferences by lazy {
        try {
            EncryptedSharedPreferences.create(
                context,
                PREFS_FILE_NAME,
                masterKey,
                EncryptedSharedPreferences.PrefKeyEncryptionScheme.AES256_SIV,
                EncryptedSharedPreferences.PrefValueEncryptionScheme.AES256_GCM
            )
        } catch (e: Exception) {
            // ⚠️ در موارد بسیار نادر (مثل خرابی Keystore)، به فایل عادی برگرد
            Log.e(TAG, "Encryption failed, falling back to plain prefs", e)
            context.getSharedPreferences("${PREFS_FILE_NAME}_fallback", Context.MODE_PRIVATE)
        }
    }

    // ═══════════════════════════════════════════════════════════
    //  متدهای مدیریت شارژ (مثل قبلی، فقط امن‌تر)
    // ═══════════════════════════════════════════════════════════

    /**
     * دریافت تعداد فاکتورهای باقی‌مانده
     * پیش‌فرض: ۱۰ فاکتور هدیه اول نصب
     */
    fun getInvoiceCredits(): Int {
        return try {
            sharedPreferences.getInt(KEY_INVOICE_CREDITS, DEFAULT_CREDITS)
        } catch (e: Exception) {
            Log.e(TAG, "Error reading credits", e)
            0 // Never grant new credits when storage cannot be read.
        }
    }

    /**
     * تنظیم مستقیم مقدار شارژ
     */
    fun setCredits(amount: Int) = synchronized(creditLock) {
        require(amount >= 0) { "Credit balance cannot be negative" }
        check(sharedPreferences.edit().putInt(KEY_INVOICE_CREDITS, amount).commit()) {
            "Could not persist credit balance"
        }
    }

    fun addCredits(amount: Int) = synchronized(creditLock) {
        require(amount > 0) { "Purchased credit amount must be positive" }
        val balance = getInvoiceCredits().toLong() + amount
        require(balance <= Int.MAX_VALUE) { "Credit balance overflow" }
        setCredits(balance.toInt())
    }

    fun useOneCredit(): Boolean = synchronized(creditLock) {
        val current = getInvoiceCredits()
        if (current <= 0) false else {
            setCredits(current - 1)
            true
        }
    }

    /** Clear business preferences, preserving purchased balance and one-time entitlements. */
    fun clearAllPreferences() = synchronized(creditLock) {
        val balance = getInvoiceCredits()
        val giftClaimed = sharedPreferences.getBoolean("gift_claimed", false)
        check(sharedPreferences.edit().clear()
            .putInt(KEY_INVOICE_CREDITS, balance)
            .putBoolean("gift_claimed", giftClaimed).commit())
    }

    val creditsFlow: kotlinx.coroutines.flow.Flow<Int> = kotlinx.coroutines.flow.callbackFlow {
        val listener = SharedPreferences.OnSharedPreferenceChangeListener { _, key ->
            if (key == KEY_INVOICE_CREDITS || key == null) trySend(getInvoiceCredits())
        }
        sharedPreferences.registerOnSharedPreferenceChangeListener(listener)
        trySend(getInvoiceCredits())
        awaitClose { sharedPreferences.unregisterOnSharedPreferenceChangeListener(listener) }
    }.distinctUntilChanged()

    // ═══════════════════════════════════════════════════════════
    //  اختیاری: متدهای عمومی برای ذخیره مقادیر امن دیگر
    // ═══════════════════════════════════════════════════════════

    fun putSecureString(key: String, value: String) {
        try {
            sharedPreferences.edit().putString(key, value).apply()
        } catch (e: Exception) {
            Log.e(TAG, "Error saving string", e)
        }
    }

    fun getSecureString(key: String, default: String = ""): String {
        return try {
            sharedPreferences.getString(key, default) ?: default
        } catch (e: Exception) {
            default
        }
    }

    fun putSecureBoolean(key: String, value: Boolean) {
        try {
            sharedPreferences.edit().putBoolean(key, value).apply()
        } catch (e: Exception) {
            Log.e(TAG, "Error saving boolean", e)
        }
    }

    fun getSecureBoolean(key: String, default: Boolean = false): Boolean {
        return try {
            sharedPreferences.getBoolean(key, default)
        } catch (e: Exception) {
            default
        }
    }
}
