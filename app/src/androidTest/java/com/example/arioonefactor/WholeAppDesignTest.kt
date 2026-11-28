package com.example.arioonefactor

import android.graphics.Bitmap
import android.os.Environment
import androidx.compose.runtime.*
import androidx.compose.ui.graphics.asAndroidBitmap
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.test.*
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.unit.LayoutDirection
import androidx.navigation.NavHostController
import androidx.navigation.compose.rememberNavController
import com.example.arioonefactor.base.PersianDate
import com.example.arioonefactor.data.local.db.entities.*
import com.example.arioonefactor.data.local.store.FontPreferences
import com.example.arioonefactor.data.local.store.ThemePreferences
import com.example.arioonefactor.data.local.store.AppThemeType
import com.example.arioonefactor.navigation.SetupNavigation
import com.example.arioonefactor.repository.ReceiptRepo
import com.example.arioonefactor.ui.theme.AriooneFactorTheme
import com.example.arioonefactor.utils.BackupDatabaseAccess
import com.example.arioonefactor.utils.GuideDataStore
import com.example.arioonefactor.utils.guide.AppGuide
import dagger.hilt.android.EntryPointAccessors
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import java.io.File

/** The actual route graph, not a facsimile or a gallery of components. */
class WholeAppDesignTest {
    @get:Rule val compose = createAndroidComposeRule<DesignTestActivity>()

    private fun review(theme: AppThemeType) {
        val context = compose.activity
        val db = EntryPointAccessors.fromApplication(context.applicationContext, BackupDatabaseAccess::class.java).database()
        runBlocking {
            db.clearAllTables()
            FontPreferences(context.applicationContext).setFontScale(1.2f)
            ThemePreferences(context.applicationContext).setTheme(theme)
            val date = PersianDate().today()
            db.sellerDao().insertSeller(Seller(id = 1, sellerName = "فروشنده نمونه", businessName = "فروشگاه سودا", address = "نشانی آزمایشی فروشگاه", date = date))
            db.buyerDao().insertBuyer(Buyer(id = 1, buyerName = "مشتری با نام طولانی برای بررسی نمایش", buyerDebt = 100, date = date))
            db.productDao().insertProduct(Product(id = 1, name = "محصول با عنوان طولانی برای بررسی خوانایی در فهرست", price = 125000, sellePrice = 100000,
                consumerPrice = 150000, img = null, type = "عدد", date = date))
            ReceiptRepo(db.receiptDao(), PersianDate(), db).addReceipt(
                Receipt(receiptNumber = 1, recNum = "", buyerId = 1, buyerName = "مشتری نمونه", totalAmount = 125000, date = date),
                listOf(ReceiptItem(productName = "محصول نمونه", type = "عدد", quantity = 1f, unitPrice = 125000, totalPrice = 125000)))
            val guides = GuideDataStore(context)
            AppGuide.topics.forEach { guides.setGuideShown(it.key) }
        }
        lateinit var nav: NavHostController
        compose.setContent {
            AriooneFactorTheme(fontScale = 1f, themeType = theme) {
                FixedSizeSp(1.2f) {
                    CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
                        nav = rememberNavController()
                        SetupNavigation(nav, startDestination = "adminDashboard")
                    }
                }
            }
        }
        val routes = listOf("adminDashboard", "customerList", "customerDetails/1", "addCustomer", "updateCustomer/1",
            "productList", "ProductDetails/1", "addProduct", "updateProduct/1", "receipts", "invoicePreview/1",
            "createInvoice", "accountDetails/1", "sellChart", "cashBook", "businessPurchases", "purchaseReminders", "setting", "guide", "login")
        val output = File(context.getExternalFilesDir(Environment.DIRECTORY_PICTURES), "design-review").apply { mkdirs() }
        routes.forEach { route ->
            compose.runOnIdle { nav.navigate(route) { launchSingleTop = true } }
            compose.waitForIdle()
            compose.onRoot().assertExists()
            compose.runOnIdle { assertEquals(route.substringBefore('/').substringBefore('?'), nav.currentDestination!!.route!!.substringBefore('/').substringBefore('?')) }
            val image = compose.onRoot().captureToImage().asAndroidBitmap()
            File(output, "${theme.name}-${route.replace('/', '-')}.png").outputStream().use { image.compress(Bitmap.CompressFormat.PNG, 100, it) }
        }
    }
    @Test fun blueThemeAllRoutesAtLargestAppFont() = review(AppThemeType.BLUE)
    @Test fun grayThemeAllRoutesAtLargestAppFont() = review(AppThemeType.GRAY)
    @Test fun darkThemeAllRoutesAtLargestAppFont() = review(AppThemeType.DARK)
}
