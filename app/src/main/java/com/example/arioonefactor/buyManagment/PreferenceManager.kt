package com.example.arioonefactor.buyManagment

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
            DEFAULT_CREDITS
        }
    }

    /**
     * تنظیم مستقیم مقدار شارژ
     */
    /** Synchronous variant for use right before a process restart (backup restore). */
    fun setCreditsNow(amount: Int) {
        try {
            sharedPreferences.edit().putInt(KEY_INVOICE_CREDITS, amount).commit()
        } catch (e: Exception) {
            Log.e(TAG, "Error committing credits", e)
        }
    }

    fun setCredits(amount: Int) {
        try {
            sharedPreferences.edit().putInt(KEY_INVOICE_CREDITS, amount).apply()
        } catch (e: Exception) {
            Log.e(TAG, "Error setting credits", e)
        }
    }

    /**
     * اضافه کردن اعتبار بعد از خرید بسته
     */
    fun addCredits(amount: Int) {
        val current = getInvoiceCredits()
        setCredits(current + amount)
    }

    /**
     * کم کردن یک واحد بعد از ثبت هر فاکتور
     * @return true اگر شارژ کافی بود و کسر شد، false اگر شارژ تمام شده
     */
    fun useOneCredit(): Boolean {
        val current = getInvoiceCredits()
        return if (current > 0) {
            setCredits(current - 1)
            true
        } else {
            false
        }
    }

    /**
     * پاک کردن تمام تنظیمات (موقع خروج از حساب)
     */
    fun clearAllPreferences() {
        try {
            sharedPreferences.edit().clear().apply()
        } catch (e: Exception) {
            Log.e(TAG, "Error clearing prefs", e)
        }
    }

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
