package com.example.arioonefactor

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.graphics.asAndroidBitmap
import com.example.arioonefactor.ui.components.sowdaRelief
import org.junit.Assert.assertTrue
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.test.*
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.unit.dp
import com.example.arioonefactor.data.local.store.AppThemeType
import com.example.arioonefactor.ui.screans.ProductCard
import com.example.arioonefactor.ui.screans.PurchaseDialog
import com.example.arioonefactor.ui.theme.AriooneFactorTheme
import com.example.arioonefactor.utils.PurchasePackage
import org.junit.Rule
import org.junit.Test

class SharedOverlaysDesignTest {
    @get:Rule val compose = createComposeRule()

    @Test fun purchaseDialogCanBeScrolledAndDismissedInEveryTheme() {
        var theme by mutableStateOf(AppThemeType.BLUE)
        var open by mutableStateOf(true)
        compose.setContent {
            AriooneFactorTheme(fontScale = 1f, themeType = theme) {
                FixedSizeSp(1.2f) {
                    if (open) PurchaseDialog(
                        listOf(50, 150, 500, 1000).map { PurchasePackage("بسته $it فاکتور", "Receipt$it", "توضیحات بسته برای بررسی متن درشت") },
                        onDismiss = { open = false }
                    ) else Text("بسته شد")
                }
            }
        }
        AppThemeType.entries.forEach { next ->
            compose.runOnIdle { theme = next; open = true }
            compose.onNodeWithText("فعلاً نه، ممنون").performScrollTo().assertIsDisplayed().performClick()
            compose.onNodeWithText("بسته شد").assertIsDisplayed()
        }
    }

    @Test fun longProductNameCanBeSelectedWithoutAFixedHeightBox() {
        val name = "محصول با عنوان خیلی طولانی برای اطمینان از نمایش کامل نام هنگام انتخاب کالا برای فاکتور"
        compose.setContent {
            var selected by remember { mutableStateOf(false) }
            AriooneFactorTheme(fontScale = 1f, themeType = AppThemeType.DARK) {
                FixedSizeSp(1.2f) {
                    Column(Modifier.width(320.dp).verticalScroll(rememberScrollState())) {
                        ProductCard(name, 123_456_789_000L, null, 1, selected) { selected = true }
                    }
                }
            }
        }
        compose.onNodeWithText(name).performScrollTo().assertIsDisplayed().performClick()
        compose.onNodeWithText("انتخاب شده").performScrollTo().assertIsDisplayed()
    }

    @Test fun raisedSurfaceHasNoInsetShadingOrWhiteBloom() {
        compose.setContent {
            AriooneFactorTheme(themeType = AppThemeType.BLUE) {
                val shape = RoundedCornerShape(12.dp)
                Box(Modifier.size(160.dp, 96.dp).testTag("well")
                    .sowdaRelief(shape, pressed = true).background(MaterialTheme.colorScheme.surface, shape))
            }
        }
        val image = compose.onNodeWithTag("well").captureToImage().asAndroidBitmap()
        val center = android.graphics.Color.luminance(image.getPixel(image.width / 2, image.height / 2))
        val top = android.graphics.Color.luminance(image.getPixel(image.width / 2, (image.height * .04f).toInt()))
        val bottom = android.graphics.Color.luminance(image.getPixel(image.width / 2, (image.height * .96f).toInt()))
        assertTrue("Opaque interior must remain flat, not recessed", kotlin.math.abs(top - center) < .005f)
        assertTrue("No bright inset highlight may wash out the bottom edge", kotlin.math.abs(bottom - center) < .005f)
    }

}
