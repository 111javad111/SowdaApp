package com.example.arioonefactor

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.semantics.getOrNull
import androidx.compose.ui.test.*
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.text.TextLayoutResult
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import com.example.arioonefactor.data.local.db.entities.Receipt
import com.example.arioonefactor.data.local.db.entities.ReceiptItem
import com.example.arioonefactor.data.local.store.AppThemeType
import com.example.arioonefactor.ui.components.InvoiceDocument
import com.example.arioonefactor.ui.theme.AriooneFactorTheme
import org.junit.Assert.assertFalse
import org.junit.Rule
import org.junit.Test

/** 320dp viewport + the app's largest selectable font, in every shipped theme. */
class InvoiceLargeFontTest {
    @get:Rule val compose = createComposeRule()

    private fun verify(theme: AppThemeType) {
        val name = "محصول با نام بسیار طولانی برای بررسی شکستن صحیح خطوط و نمایش کامل جزئیات"
        compose.setContent {
            AriooneFactorTheme(fontScale = 1.2f, themeType = theme) {
                CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
                    Column(Modifier.width(320.dp).verticalScroll(rememberScrollState())) {
                        InvoiceDocument(
                            Receipt(receiptNumber = 100, recNum = "INV-1405-0100", date = "1405/08/22",
                                sellerBusiness = "فروشگاه با عنوان طولانی نمونه", buyerName = "مشتری با نام طولانی برای آزمایش",
                                totalAmount = 999_999_999_999, paymentAmount = 0, finalAmount = 999_999_999_999),
                            listOf(ReceiptItem(productName = name, type = "کیلوگرم", quantity = 1234.5f,
                                unitPrice = 123_456_789, totalPrice = 999_999_999_999, consumerPrice = 987_654_321))
                        )
                    }
                }
            }
        }
        compose.onNodeWithText(name, substring = true).performScrollTo().assertIsDisplayed()
        compose.onNodeWithText("قیمت مصرف‌کنندهٔ هر واحد:", substring = true).performScrollTo().assertIsDisplayed()
        compose.onNodeWithText("ماندهٔ قابل پرداخت مشتری").performScrollTo().assertIsDisplayed()
        compose.onAllNodes(SemanticsMatcher.keyIsDefined(SemanticsProperties.Text), useUnmergedTree = true)
            .fetchSemanticsNodes().forEach { node ->
                val layouts = mutableListOf<TextLayoutResult>()
                node.config.getOrNull(SemanticsActions.GetTextLayoutResult)?.action?.invoke(layouts)
                layouts.forEach { result ->
                    assertFalse("Clipped text: ${result.layoutInput.text}; size=${result.size}, paragraph=${result.multiParagraph.width}x${result.multiParagraph.height}, widthOverflow=${result.didOverflowWidth}, heightOverflow=${result.didOverflowHeight}, lines=${result.lineCount}", result.hasVisualOverflow)
                }
            }
    }

    @Test fun blueThemeDoesNotClipAtMaximumFont() = verify(AppThemeType.BLUE)
    @Test fun grayThemeDoesNotClipAtMaximumFont() = verify(AppThemeType.GRAY)
    @Test fun darkThemeDoesNotClipAtMaximumFont() = verify(AppThemeType.DARK)
}
