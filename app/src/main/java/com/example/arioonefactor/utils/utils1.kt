package com.example.arioonefactor.utils

import android.Manifest
import android.bluetooth.BluetoothAdapter
import android.content.Context
import android.content.pm.PackageManager
import android.graphics.Bitmap
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.core.content.ContextCompat
import androidx.core.graphics.createBitmap
import androidx.core.graphics.scale
import com.dantsu.escposprinter.EscPosPrinterCommands
import com.dantsu.escposprinter.connection.DeviceConnection
import com.dantsu.escposprinter.connection.bluetooth.BluetoothConnection
import com.dantsu.escposprinter.connection.bluetooth.BluetoothPrintersConnections
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.withContext
import java.io.File
import java.io.OutputStream
import java.math.BigDecimal


/* ═══════════════════════════════════════════════════════════════
 *  مجوز بلوتوث
 * ═══════════════════════════════════════════════════════════════ */

/** مجوزهایی که این نسخهٔ اندروید لازم دارد */
val bluetoothPermissions: Array<String>
    get() = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
        arrayOf(
            Manifest.permission.BLUETOOTH_CONNECT,
            Manifest.permission.BLUETOOTH_SCAN
        )
    } else {
        arrayOf(
            Manifest.permission.BLUETOOTH,
            Manifest.permission.BLUETOOTH_ADMIN
        )
    }

/** آیا همهٔ مجوزها داده شده‌اند؟ */
fun Context.hasBluetoothPermission(): Boolean =
    bluetoothPermissions.all {
        ContextCompat.checkSelfPermission(this, it) == PackageManager.PERMISSION_GRANTED
    }


@Composable
fun rememberBluetoothPermissionLauncher(
    onResult: (Boolean) -> Unit
): () -> Unit {
    val launcher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestMultiplePermissions()
    ) { result: Map<String, Boolean> ->
        onResult(result.values.all { it })
    }
    return remember(launcher) {
        { launcher.launch(bluetoothPermissions) }
    }
}


/* ═══════════════════════════════════════════════════════════════
 *  نتیجهٔ چاپ
 * ═══════════════════════════════════════════════════════════════ */

sealed interface PrintResult {
    data object Success : PrintResult
    data class Failure(val message: String, val cause: Throwable? = null) : PrintResult
    /** روی شبیه‌ساز — فایل پیش‌نمایش ذخیره شد */
    data class EmulatorPreview(val path: String) : PrintResult
}


/* ═══════════════════════════════════════════════════════════════
 *  آماده‌سازی تصویر
 * ═══════════════════════════════════════════════════════════════ */

private fun Bitmap.sliceVertically(chunkHeight: Int): List<Bitmap> {
    if (height <= chunkHeight) return listOf(this)

    val slices = mutableListOf<Bitmap>()
    var y = 0
    while (y < height) {
        val h = minOf(chunkHeight, height - y)
        slices += Bitmap.createBitmap(this, 0, y, width, h)
        y += h
    }
    return slices
}


private fun Bitmap.prepareForPrinter(printerWidthPx: Int): Bitmap {
    val safe = this.toSoftwareBitmap()
    if (safe.width == printerWidthPx) return safe

    val ratio = safe.height.toFloat() / safe.width.toFloat()
    val targetHeight = (printerWidthPx * ratio).toInt().coerceAtLeast(1)
    return safe.scale(printerWidthPx, targetHeight).toSoftwareBitmap()
}


private fun Bitmap.flattenOnWhite(): Bitmap {
    if (!hasAlpha()) return this
    val out = createBitmap(width, height)
    android.graphics.Canvas(out).apply {
        drawColor(android.graphics.Color.WHITE)
        drawBitmap(this@flattenOnWhite, 0f, 0f, null)
    }
    return out
}

/** تبدیل به Bitmap نرم‌افزاری — HARDWARE قابل خواندن پیکسل نیست */
fun Bitmap.toSoftwareBitmap(): Bitmap {
    if (isRecycled) throw IllegalStateException("Bitmap is recycled")

    val isHardware = Build.VERSION.SDK_INT >= Build.VERSION_CODES.O &&
            config == Bitmap.Config.HARDWARE

    return if (!isHardware && config == Bitmap.Config.ARGB_8888) this
    else copy(Bitmap.Config.ARGB_8888, false)
}


fun pairedPrinters(): List<BluetoothConnection> =
    BluetoothPrintersConnections().list?.toList() ?: emptyList()

/**
 * همهٔ دستگاه‌های جفت‌شده — وقتی pairedPrinters() خالی برگردد.
 * (مشکل مطرح‌شده در issue #80 کتابخانه)
 */
@Suppress("MissingPermission", "DEPRECATION")
fun allPairedFallback(): List<BluetoothConnection> {
    val adapter = BluetoothAdapter.getDefaultAdapter() ?: return emptyList()
    return try {
        adapter.bondedDevices?.map { BluetoothConnection(it) } ?: emptyList()
    } catch (_: SecurityException) {
        emptyList()
    }
}

/** اولین پرینتر — اول لیست رسمی، بعد fallback */
fun firstAvailablePrinter(): BluetoothConnection? =
    pairedPrinters().firstOrNull() ?: allPairedFallback().firstOrNull()


private fun DeviceConnection.rawStream(): OutputStream {
    val f = DeviceConnection::class.java.getDeclaredField("outputStream")
    f.isAccessible = true
    return f.get(this) as OutputStream
}



suspend fun printBitmapThermal(
    context: Context,
    bitmap: Bitmap,
    paper: PaperWidth,
    connection: BluetoothConnection? = null,
    feedMm: Float = 20f,
    autoCut: Boolean = false,
    chunkBytes: Int = 2048,
    chunkDelayMs: Long = 30,
    printSpeedMmPerSec: Float = 40f,
    onProgress: ((Float) -> Unit)? = null
): PrintResult = withContext(Dispatchers.IO) {

    /* ─── شبیه‌ساز ─── */
    if (isRunningOnEmulator()) {
        return@withContext try {
            val prepared = bitmap.prepareForPrinter(paper.dots).flattenOnWhite()
            onProgress?.invoke(1f)
            PrintResult.EmulatorPreview(savePrintPreview(context, prepared).absolutePath)
        } catch (e: Exception) {
            PrintResult.Failure("خطا در ذخیرهٔ پیش‌نمایش", e)
        }
    }

    /* ─── بررسی بلوتوث ─── */
    @Suppress("DEPRECATION")
    val adapter = BluetoothAdapter.getDefaultAdapter()
        ?: return@withContext PrintResult.Failure("دستگاه شما بلوتوث ندارد")

    if (!adapter.isEnabled) {
        return@withContext PrintResult.Failure("بلوتوث خاموش است")
    }

    // اگر اسکن در جریان باشد، connect شکست می‌خورد
    try {
        @Suppress("MissingPermission")
        if (adapter.isDiscovering) adapter.cancelDiscovery()
    } catch (_: SecurityException) {
    }

    val conn = connection ?: firstAvailablePrinter()
    ?: return@withContext PrintResult.Failure(
        "پرینتری پیدا نشد. ابتدا پرینتر را از تنظیمات گوشی Pair کنید"
    )

    return@withContext try {
        conn.connect()

        val prepared = bitmap.prepareForPrinter(paper.dots).flattenOnWhite()

        /* ⭐ ارتفاع را قبل از recycle ذخیره کن
         *    بعد از recycle قابل خواندن نیست */
        val imageHeightPx = prepared.height

        val full = EscPosPrinterCommands.bitmapToBytes(prepared, false)

        /* ─── دستورات اولیه ─── */
        conn.write(byteArrayOf(0x1B, 0x40))          // ESC @ — reset
        conn.write(byteArrayOf(0x1B, 0x61, 0x01))    // ESC a 1 — وسط‌چین
        conn.send()

        /* ⭐ هدر GS v 0 — یک بار، با ارتفاع کامل تصویر
         *
         * bitmapToBytes خروجی‌اش:
         *     [0..7]  1D 76 30 00 xL xH yL yH
         *     [8..]   داده
         *
         * چون فقط *یک* هدر می‌فرستیم، پرینتر کل تصویر را
         * یک بلوک پیوسته می‌بیند و هیچ فاصله‌ای نمی‌اندازد.
         */
        conn.write(full.copyOfRange(0, 8))
        conn.send()

        /* ─── داده — تکه‌تکه، بدون دستور جدید ───
         *
         * پرینتر منتظر تعداد بایتی است که در هدر اعلام شده.
         * برایش فرقی ندارد در چند بسته برسد.
         */
        val dataSize = full.size - 8
        var offset = 8
        while (offset < full.size) {
            val end = minOf(offset + chunkBytes, full.size)
            conn.write(full.copyOfRange(offset, end))
            conn.send()                      // صبر داخلی = کنترل جریان
            offset = end

            onProgress?.invoke((offset - 8f) / dataSize)
            if (chunkDelayMs > 0 && offset < full.size) delay(chunkDelayMs)
        }

        /* ─── تغذیهٔ کاغذ ─── */
        conn.feedPaperSafely(feedMm, paper.dpi)

        if (autoCut) {
            conn.write(byteArrayOf(0x1D, 0x56, 0x00))   // GS V 0
            conn.send()
        }

        if (prepared !== bitmap) prepared.recycle()

        /* ⭐ صبر تا پرینتر واقعاً چاپ کند
         *
         * ⚠️ این مهم‌ترین بخش است. برگشتن از send() یعنی
         *    «داده از اندروید رفت»، نه «پرینتر چاپ کرد».
         *    داده در بافر پرینتر صف می‌کشد و اگر همین‌جا
         *    disconnect کنیم، باقی‌ماندهٔ صف دور ریخته می‌شود.
         *
         * فرمول:
         *     ارتفاع(px) ÷ 8 dots-per-mm ÷ سرعت(mm/s)
         *
         * مثال ۴۰۰۰px با ۴۰mm/s:
         *     4000 ÷ 8 ÷ 40 = 12.5 ثانیه
         *
         * + تغذیهٔ کاغذ + حاشیهٔ امن
         */
        val printMs = (imageHeightPx / 8f / printSpeedMmPerSec * 1000f).toLong()
        val feedTimeMs = (feedMm / printSpeedMmPerSec * 1000f).toLong()
        val drainMs = (printMs + feedTimeMs + 700L).coerceIn(800L, 40_000L)

        onProgress?.invoke(1f)
        delay(drainMs)

        PrintResult.Success

    } catch (e: Exception) {
        e.printStackTrace()
        PrintResult.Failure(friendlyError(e), e)
    } finally {
        try {
            delay(200)
            conn.disconnect()
        } catch (_: Exception) {
        }
    }
}



private suspend fun BluetoothConnection.feedPaperSafely(mm: Float, dpi: Int) {
    var remaining = (mm * dpi / 25.4f).toInt().coerceAtLeast(0)
    while (remaining > 0) {
        val step = minOf(remaining, 100)
        write(byteArrayOf(0x1B, 0x4A, step.toByte()))   // ESC J n
        send(step)                                      // صبر متناسب
        remaining -= step
        if (remaining > 0) delay(30)
    }
}


/** ترجمهٔ خطاهای کتابخانه به فارسی قابل فهم */
private fun friendlyError(e: Exception): String {
    val m = e.message.orEmpty()
    return when {
        m.contains("Unable to connect", true) ||
                m.contains("socket", true) ->
            "اتصال به پرینتر برقرار نشد. پرینتر روشن است؟ نزدیک گوشی است؟"

        m.contains("Broken pipe", true) ->
            "ارتباط با پرینتر قطع شد. دوباره تلاش کنید"

        m.contains("permission", true) ->
            "مجوز بلوتوث داده نشده است"

        m.contains("out of paper", true) ->
            "کاغذ پرینتر تمام شده است"

        else -> "خطا در چاپ: ${e.message ?: "نامشخص"}"
    }
}


/* ═══════════════════════════════════════════════════════════════
 *  ابزارهای جانبی
 * ═══════════════════════════════════════════════════════════════ */

/** ذخیرهٔ پیش‌نمایش چاپ روی دیسک — برای شبیه‌ساز و دیباگ */
fun savePrintPreview(context: Context, bitmap: Bitmap): File {
    val dir = File(context.filesDir, "print_debug")
    if (!dir.exists()) dir.mkdirs()

    File(dir, "invoice_preview.png").outputStream().use {
        bitmap.compress(Bitmap.CompressFormat.PNG, 100, it)
    }
    return dir
}

fun isRunningOnEmulator(): Boolean {
    return Build.FINGERPRINT.startsWith("generic") ||
            Build.FINGERPRINT.lowercase().contains("vbox") ||
            Build.FINGERPRINT.lowercase().contains("test-keys") ||
            Build.MODEL.contains("google_sdk", ignoreCase = true) ||
            Build.MODEL.contains("Emulator", ignoreCase = true) ||
            Build.MODEL.contains("Android SDK built for x86", ignoreCase = true) ||
            Build.MANUFACTURER.contains("Genymotion", ignoreCase = true) ||
            Build.BRAND.startsWith("generic") && Build.DEVICE.startsWith("generic") ||
            Build.PRODUCT == "google_sdk"
}

/** نمایش تمیز عدد اعشاری: ۳ به‌جای ۳.۰ ولی ۲.۵ دست‌نخورده */
fun formatDecimalPreserveFraction(number: Float): String {
    val bigDec = BigDecimal(number.toString())
    return if (bigDec.stripTrailingZeros().scale() <= 0) {
        bigDec.toBigInteger().toString()
    } else {
        bigDec.toPlainString()
    }
}



