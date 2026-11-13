package com.example.arioonefactor.utils

import android.graphics.Bitmap
import android.graphics.Color as AndroidColor
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.wrapContentHeight
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.FilterQuality
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.painter.BitmapPainter
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties

/**
 * ═══════════════════════════════════════════════════════════
 *  ابزار تست چاپ حرارتی
 *
 *  دقیقاً همان تصویری که به پرینتر فرستاده می‌شود را نشان می‌دهد:
 *  ۳۸۴ پیکسل عرض، سیاه‌وسفید ۱ بیتی.
 *  اگر اینجا خوانا نباشد، روی کاغذ هم خوانا نخواهد بود.
 * ═══════════════════════════════════════════════════════════
 */

/**
 * تبدیل بیت‌مپ به سیاه‌وسفید خالص — همان کاری که پرینتر می‌کند.
 * @param threshold آستانه: هر پیکسل روشن‌تر از این سفید، تیره‌تر سیاه می‌شود
 */
fun Bitmap.toThermalPreview(threshold: Int = 128): Bitmap {
    val w = width
    val h = height
    val out = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
    val pixels = IntArray(w * h)
    getPixels(pixels, 0, w, 0, 0, w, h)

    for (i in pixels.indices) {
        val p = pixels[i]
        val a = (p ushr 24) and 0xFF
        val r = (p shr 16) and 0xFF
        val g = (p shr 8) and 0xFF
        val b = p and 0xFF

        // پیکسل شفاف = کاغذ سفید
        val lum = if (a < 128) 255
        else ((r * 0.299) + (g * 0.587) + (b * 0.114)).toInt()

        pixels[i] = if (lum < threshold) AndroidColor.BLACK else AndroidColor.WHITE
    }

    out.setPixels(pixels, 0, w, 0, 0, w, h)
    return out
}

/** نسخهٔ دیترشده (Floyd–Steinberg) — شبیه چیزی که با dither = true چاپ می‌شود */
fun Bitmap.toThermalDithered(): Bitmap {
    val w = width
    val h = height
    val out = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
    val pixels = IntArray(w * h)
    getPixels(pixels, 0, w, 0, 0, w, h)

    val gray = FloatArray(w * h)
    for (i in pixels.indices) {
        val p = pixels[i]
        val a = (p ushr 24) and 0xFF
        val r = (p shr 16) and 0xFF
        val g = (p shr 8) and 0xFF
        val b = p and 0xFF
        gray[i] = if (a < 128) 255f
        else ((r * 0.299f) + (g * 0.587f) + (b * 0.114f))
    }

    for (y in 0 until h) {
        for (x in 0 until w) {
            val idx = y * w + x
            val old = gray[idx]
            val new = if (old < 128f) 0f else 255f
            val err = old - new
            gray[idx] = new

            if (x + 1 < w) gray[idx + 1] += err * 7 / 16
            if (y + 1 < h) {
                if (x > 0) gray[idx + w - 1] += err * 3 / 16
                gray[idx + w] += err * 5 / 16
                if (x + 1 < w) gray[idx + w + 1] += err * 1 / 16
            }
        }
    }

    for (i in pixels.indices) {
        pixels[i] = if (gray[i] < 128f) AndroidColor.BLACK else AndroidColor.WHITE
    }

    out.setPixels(pixels, 0, w, 0, 0, w, h)
    return out
}

/**
 * دیالوگ پیش‌نمایش چاپ.
 *
 * @param sourceBitmap بیت‌مپ اصلی که از GraphicsLayer گرفته‌ای (قبل از اسکیل)
 * @param printerWidthPx عرض پرینتر (۳۸۴ برای ۵۸ میلی‌متر، ۵۷۶ برای ۸۰ میلی‌متر)
 */
@Composable
fun PrintDebugDialog(
    sourceBitmap: Bitmap,
    printerWidthPx: Int = 384,
    onDismiss: () -> Unit
) {
    val ratio = sourceBitmap.height.toFloat() / sourceBitmap.width.toFloat()
    val targetHeight = (printerWidthPx * ratio).toInt().coerceAtLeast(1)
    val scaled = Bitmap.createScaledBitmap(
        sourceBitmap, printerWidthPx, targetHeight, true
    )

    val bw = scaled.toThermalPreview()
    val dithered = scaled.toThermalDithered()

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Card(
            modifier = Modifier
                .fillMaxWidth(0.96f)
                .wrapContentHeight(),
            shape = RoundedCornerShape(24.dp),
            colors = CardDefaults.cardColors(
                containerColor = MaterialTheme.colorScheme.surface
            )
        ) {
            Column(
                modifier = Modifier
                    .padding(16.dp)
                    .verticalScroll(rememberScrollState())
            ) {
                Text(
                    "پیش‌نمایش چاپ حرارتی",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onSurface
                )

                Spacer(Modifier.height(4.dp))

                Text(
                    "اندازهٔ واقعی: ${printerWidthPx} × ${targetHeight} پیکسل",
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.6f)
                )

                // ⭐ هشدار ارتفاع بیش از حد
                if (targetHeight > 3000) {
                    Spacer(Modifier.height(8.dp))
                    WarningBox(
                        "ارتفاع تصویر خیلی زیاد است ($targetHeight px). " +
                                "چاپ طولانی می‌شود و ممکن است پرینتر قطع کند."
                    )
                }

                Spacer(Modifier.height(16.dp))

                PreviewBlock(
                    title = "۱. سیاه‌وسفید ساده (بدون دیتر)",
                    hint = "اگر متن اینجا خوانا باشد، روی کاغذ هم خوانا است.",
                    bitmap = bw,
                    printerWidthPx = printerWidthPx
                )

                Spacer(Modifier.height(20.dp))

                PreviewBlock(
                    title = "۲. با دیتر (dither = true)",
                    hint = "خاکستری‌ها به نقطه تبدیل می‌شوند. برای متن معمولاً بدتر است.",
                    bitmap = dithered,
                    printerWidthPx = printerWidthPx
                )

                Spacer(Modifier.height(20.dp))

                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = MaterialTheme.colorScheme.primary.copy(alpha = 0.08f),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(12.dp)) {
                        Text(
                            "راهنما",
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.primary
                        )
                        Spacer(Modifier.height(6.dp))
                        Text(
                            "• متن باید کاملاً سیاه و تیز باشد، نه خاکستری محو\n" +
                                    "• سایه و گرادیان روی کاغذ لکه می‌شوند\n" +
                                    "• اگر متن‌ها ریز و ناخوانا هستند، باید چیدمان چاپ را ساده‌تر کنی",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.75f)
                        )
                    }
                }

                Spacer(Modifier.height(16.dp))

                OutlinedButton(
                    onClick = onDismiss,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp),
                    shape = RoundedCornerShape(14.dp)
                ) {
                    Text("بستن", fontWeight = FontWeight.Bold)
                }
            }
        }
    }
}

@Composable
private fun PreviewBlock(
    title: String,
    hint: String,
    bitmap: Bitmap,
    printerWidthPx: Int
) {
    Column {
        Text(
            title,
            style = MaterialTheme.typography.labelLarge,
            fontWeight = FontWeight.Bold,
            color = MaterialTheme.colorScheme.onSurface
        )
        Text(
            hint,
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.6f)
        )

        Spacer(Modifier.height(8.dp))

        // نمایش در اندازهٔ ۱:۱ پیکسل — بدون بزرگ‌نمایی
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(max = 420.dp)
                .background(Color(0xFFE8E8E8))
                .border(1.dp, MaterialTheme.colorScheme.outline, RoundedCornerShape(4.dp))
                .verticalScroll(rememberScrollState())
                .horizontalScroll(rememberScrollState()),
            contentAlignment = Alignment.TopCenter
        ) {
            Image(
                bitmap = bitmap.asImageBitmap(),
                contentDescription = null,
                modifier = Modifier
                    .width(printerWidthPx.dp / 3)
                    .background(Color.White),
                contentScale = ContentScale.FillWidth,
                filterQuality = FilterQuality.None
            )
        }
    }
}

@Composable
private fun WarningBox(text: String) {
    Surface(
        shape = RoundedCornerShape(10.dp),
        color = MaterialTheme.colorScheme.errorContainer,
        modifier = Modifier.fillMaxWidth()
    ) {
        Text(
            text,
            modifier = Modifier.padding(10.dp),
            style = MaterialTheme.typography.labelMedium,
            color = MaterialTheme.colorScheme.error
        )
    }
}
