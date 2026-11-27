package com.example.arioonefactor

import android.Manifest
import android.bluetooth.BluetoothAdapter
import android.content.Intent
import android.os.Build
import android.os.Bundle
import android.util.Log
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.annotation.RequiresApi
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.LayoutDirection
import androidx.core.app.ActivityCompat
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.arioonefactor.buyManagment.PreferenceManager
import com.example.arioonefactor.navigation.SetupNavigation
import com.example.arioonefactor.ui.theme.AriooneFactorTheme
import com.example.arioonefactor.viewModel.SettingsViewModel
import com.example.arioonefactor.viewModel.ThemeViewModel
import dagger.hilt.android.AndroidEntryPoint
import ir.myket.billingclient.IabHelper
import ir.myket.billingclient.util.Purchase

@AndroidEntryPoint
class MainActivity : ComponentActivity() {

    var isBillingLoading by mutableStateOf(false)
    private val themeViewModel: ThemeViewModel by viewModels()

    // شناسه‌های محصولات مصرفی (مطابق با پنل مایکت)
    private val SKU_COIN_50 = "Receipt50"
    private val SKU_COIN_150 = "Receipt150"
    private val SKU_COIN_500 = "Receipt500"
    private val SKU_COIN_1000 = "Receipt1000"

    private val PAYLOAD = "user_unique_session_id"
    private var mHelper: IabHelper? = null

    @RequiresApi(Build.VERSION_CODES.N)
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        setTheme(R.style.Theme_AriooneFactor)
        setupMyketBilling()
//        enableEdgeToEdge()

        setContent {
            CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
                val settingsViewModel: SettingsViewModel = viewModel()
                val fontScale by settingsViewModel.fontScale.collectAsState()
                val theme by themeViewModel.currentTheme.collectAsState()

                LaunchedEffect(Unit) {
                    checkAndRequestPermissions()
                    checkAndEnableBluetooth()
                }

                AriooneFactorTheme(fontScale = fontScale, themeType = theme) {
                    FixedSizeSp(fontScale) {
                        SetupNavigation()
                    }
                }
            }
        }
    }

    private fun setupMyketBilling() {
        // ایجاد هلپر
        mHelper = IabHelper(this, BuildConfig.IAB_PUBLIC_KEY)
        mHelper?.enableDebugLogging(BuildConfig.DEBUG)

        mHelper?.startSetup { result ->
            if (!result.isSuccess) {
                Log.e("MyketBilling", "خطا در اتصال به مایکت: ${result.message}")
                return@startSetup
            }
            if (mHelper == null) return@startSetup

            Log.d("MyketBilling", "اتصال موفق. در حال استعلام خریدهای مصرف نشده...")

            // لیست تمام محصولات برای چک کردن خریدهای قبلی
            val itemSkus = listOf(SKU_COIN_50, SKU_COIN_150, SKU_COIN_500, SKU_COIN_1000)

            // استعلام محصولات (فقط ۳ پارامتر: querySkuDetails, moreSkus, listener)
            mHelper?.queryInventoryAsync(true, itemSkus) { queryResult, inventory ->
                if (queryResult.isSuccess && inventory != null) {
                    for (sku in itemSkus) {
                        val purchase = inventory.getPurchase(sku)
                        if (purchase != null) {
                            // اگر خریدی پیدا شد که هنوز مصرف نشده، مصرفش کن
                            consumeProduct(purchase)
                        }
                    }
                }
            }
        }
    }

    // متد اصلی برای شروع خرید (از UI صدا بزنید)
    fun buyProduct(sku: String) {
        if (mHelper == null) return

        isBillingLoading = true // ⏳ لودینگ شروع می‌شود

        try {
            mHelper?.launchPurchaseFlow(this, sku, { result, purchase ->
                if (mHelper == null) {
                    isBillingLoading = false // ❌ متوقف کردن لودینگ
                    return@launchPurchaseFlow
                }

                if (result.isSuccess && purchase != null) {
                    // ✅ مسیر موفقیت: کاربر پول رو داده
                    Log.d("MyketBilling", "خرید موفق: ${purchase.sku}. در حال مصرف...")
                    consumeProduct(purchase) // اینجا میره تو تابع مصرف، و اونجا لودینگ false میشه
                } else {
                    // ❌ مسیر لغو یا خطا: کاربر دکمه بک رو زده، یا انصراف داده، یا نت قطع شده
                    isBillingLoading = false // 🔴 این خط مشکل شما رو حل می‌کنه!

                    Log.e("MyketBilling", "خطا یا لغو خرید: ${result.message}")

                    // (اختیاری) به کاربر پیام بده که خرید لغو شد
                    runOnUiThread {
                        Toast.makeText(this, "خرید لغو شد یا خطایی رخ داد", Toast.LENGTH_SHORT).show()
                    }
                }
            }, PAYLOAD)
        } catch (e: Exception) {
            // ❌ مسیر خطای سیستمی
            isBillingLoading = false // 🔴 اینجا هم باید لودینگ خاموش بشه
            Log.e("MyketBilling", "خطای غیرمنتظره در شروع خرید: ${e.message}")
        }
    }

    private fun consumeProduct(purchase: Purchase) {
        mHelper?.consumeAsync(purchase) { p, result ->

            // 🔴 لودینگ رو همین اول کار خاموش کن، چه موفق باشه چه ناموفق
            isBillingLoading = false

            if (mHelper == null) return@consumeAsync

            if (result.isSuccess) {
                val prefManager = PreferenceManager(this)

                val amountToAdd = when(purchase.sku) {
                    "Receipt50" -> 50
                    "Receipt150" -> 150
                    "Receipt500" -> 500
                    "Receipt1000" -> 1000
                    else -> 0
                }

                prefManager.addCredits(amountToAdd)

                runOnUiThread {
                    Toast.makeText(
                        this,
                        "✅ خرید با موفقیت انجام شد! $amountToAdd اعتبار به حساب شما اضافه شد.",
                        Toast.LENGTH_LONG
                    ).show()
                }

                Log.d("MyketBilling", "خرید نهایی شد. مجموع اعتبار: ${prefManager.getInvoiceCredits()}")
            } else {
                // مصرف ناموفق بود
                Log.e("MyketBilling", "خطا در تایید نهایی خرید: ${result.message}")
                runOnUiThread {
                    Toast.makeText(this, "خطا در ثبت نهایی فاکتور. با پشتیبانی تماس بگیرید.", Toast.LENGTH_LONG).show()
                }
            }
        }
    }

    // در نسخه ۱.۶ این بخش معمولاً توسط کتابخانه مدیریت می‌شود و handleActivityResult حذف شده است.
    // اگر متد onActivityResult را نیاز ندارید، می‌توانید کلاً پاکش کنید.

    private fun checkAndRequestPermissions() {
        val permissionsNeeded = mutableListOf<String>()
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            permissionsNeeded.add(Manifest.permission.POST_NOTIFICATIONS)
        }
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.Q) {
            permissionsNeeded.add(Manifest.permission.READ_EXTERNAL_STORAGE)
        }
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            permissionsNeeded.add(Manifest.permission.BLUETOOTH_SCAN)
            permissionsNeeded.add(Manifest.permission.BLUETOOTH_CONNECT)
        } else {
            permissionsNeeded.add(Manifest.permission.ACCESS_FINE_LOCATION)
        }
        if (permissionsNeeded.isNotEmpty()) {
            ActivityCompat.requestPermissions(this, permissionsNeeded.toTypedArray(), 1001)
        }
    }

    private fun checkAndEnableBluetooth() {
        val bluetoothAdapter = BluetoothAdapter.getDefaultAdapter()
        if (bluetoothAdapter != null && !bluetoothAdapter.isEnabled) {
            val enableBtIntent = Intent(BluetoothAdapter.ACTION_REQUEST_ENABLE)
            // startActivity(enableBtIntent)
        }
    }

    override fun onDestroy() {
        super.onDestroy()
        mHelper?.dispose()
        mHelper = null
    }
}

@Composable
fun FixedSizeSp(fontScale: Float, content: @Composable () -> Unit) {
    val d = LocalDensity.current
    CompositionLocalProvider(LocalDensity provides Density(d.density, fontScale)) {
        content()
    }
}