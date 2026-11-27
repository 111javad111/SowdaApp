package com.example.arioonefactor

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.test.*
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.unit.dp
import com.example.arioonefactor.data.local.db.entities.ReceiptItem
import com.example.arioonefactor.data.local.store.AppThemeType
import com.example.arioonefactor.ui.screans.ProductItem
import com.example.arioonefactor.ui.theme.AriooneFactorTheme
import org.junit.Assert.*
import org.junit.Rule
import org.junit.Test

class InvoiceQuantityTest {
    @get:Rule val compose = createComposeRule()
    @Test fun directQuantityAndSteppersRemainUsableAtLargestAppFont() {
        var amount = -1L
        compose.setContent {
            var quantity by remember { mutableStateOf("1") }
            val items = remember { mutableStateListOf<ReceiptItem>() }
            AriooneFactorTheme(fontScale = 1.2f, themeType = AppThemeType.BLUE) {
                Column(Modifier.width(320.dp).verticalScroll(rememberScrollState())) {
                    ProductItem("محصول با نام بلند برای بررسی ایجاد فاکتور", 125_000, 100_000, "کیلوگرم",
                        1, null, items, false, quantity, { quantity = it },
                        { _, _, _, _, total, _ -> amount = total }, {})
                }
            }
        }
        compose.onNode(hasSetTextAction()).performScrollTo().performTextReplacement("۲٫۵")
        compose.waitForIdle()
        compose.runOnIdle { assertEquals(312_500L, amount) }
        compose.onNodeWithText("+").performScrollTo().performClick()
        compose.waitForIdle()
        compose.runOnIdle { assertEquals(437_500L, amount) }
        compose.onNodeWithText("−").performScrollTo().performClick()
        compose.waitForIdle()
        compose.runOnIdle { assertEquals(312_500L, amount) }
    }
}
