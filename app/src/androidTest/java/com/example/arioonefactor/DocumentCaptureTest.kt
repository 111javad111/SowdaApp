package com.example.arioonefactor

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.MaterialTheme
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.asAndroidBitmap
import androidx.compose.ui.graphics.layer.GraphicsLayer
import androidx.compose.ui.graphics.rememberGraphicsLayer
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.unit.dp
import com.example.arioonefactor.data.local.db.entities.Receipt
import com.example.arioonefactor.data.local.db.entities.ReceiptItem
import com.example.arioonefactor.data.local.store.AppThemeType
import com.example.arioonefactor.ui.components.CaptureDocument
import com.example.arioonefactor.ui.screans.ReceiptA4Layout
import com.example.arioonefactor.ui.theme.AriooneFactorTheme
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.withContext
import org.junit.Assert.*
import org.junit.Rule
import org.junit.Test

class DocumentCaptureTest {
    @get:Rule val compose = createComposeRule()
    @Test fun sharedImageHasFullDocumentAndNonemptyPixels() {
        lateinit var layer: GraphicsLayer
        compose.setContent {
            AriooneFactorTheme(fontScale = 1.2f, themeType = AppThemeType.BLUE) {
                layer = rememberGraphicsLayer()
                Box(Modifier.fillMaxSize()) {
                    CaptureDocument(layer, 640.dp) {
                        ReceiptA4Layout(
                            Receipt(receiptNumber = 1, recNum = "INV-1405-0001", date = "1405/08/22", buyerName = "مشتری نمونه"),
                            listOf(ReceiptItem(productName = "محصول نمونه", type = "عدد", quantity = 1f, unitPrice = 100, totalPrice = 100))
                        )
                    }
                }
            }
        }
        compose.waitForIdle()
        val bitmap = runBlocking { withContext(Dispatchers.Main) { layer.toImageBitmap().asAndroidBitmap().copy(android.graphics.Bitmap.Config.ARGB_8888, false) } }
        assertTrue(bitmap.width >= 640)
        assertTrue(bitmap.height > 400)
        val colors = mutableSetOf<Int>()
        for (y in 0 until bitmap.height step 8) for (x in 0 until bitmap.width step 8) colors.add(bitmap.getPixel(x,y))
        assertTrue("The export should contain real document content, not an empty layer", colors.size > 3)
    }
}
