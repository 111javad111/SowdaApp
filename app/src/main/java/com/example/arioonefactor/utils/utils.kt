package com.example.arioonefactor.utils

import android.content.ContentValues
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.graphics.Bitmap
import android.media.MediaScannerConnection
import android.net.Uri
import android.os.Build
import android.os.Environment
import android.provider.MediaStore
import android.widget.Toast
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandHorizontally
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkHorizontally
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ReceiptLong
import androidx.compose.material.icons.filled.Groups
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Inventory
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.composed
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.draw.scale
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.asAndroidBitmap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.changedToUp
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.FileProvider
import androidx.navigation.NavHostController
import androidx.navigation.compose.currentBackStackEntryAsState
import com.example.arioonefactor.navigation.Screens
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import java.io.File
import java.io.FileOutputStream
import kotlin.math.cos
import kotlin.math.sin

// ⭐ کلیک معمولی + تکرار پیوسته موقع نگه‌داشتن
fun Modifier.repeatableClick(
    initialDelay: Long = 400L,
    repeatInterval: Long = 120L,
    onClick: () -> Unit,
    onRepeat: () -> Unit
): Modifier = composed {

    val scope = rememberCoroutineScope()

    // ⭐ همیشه آخرین نسخه‌ی توابع رو نگه می‌داره (حل مشکل Stale Closure)
    val currentOnClick by rememberUpdatedState(onClick)
    val currentOnRepeat by rememberUpdatedState(onRepeat)

    this.pointerInput(Unit) {
        awaitEachGesture {
            awaitFirstDown(requireUnconsumed = false)

            var hasRepeated = false
            var repeatJob: Job? = null

            // شروع کوروتین تکرار
            repeatJob = scope.launch {
                delay(initialDelay)
                hasRepeated = true
                var currentInterval = 120L  // شروع آرام

                while (isActive) {
                    currentOnRepeat()
                    delay(currentInterval)
                    currentInterval = (currentInterval - 5).coerceAtLeast(40L) // کم‌کم سریع‌تر 🏎️
                }
            }

            // منتظر بمون تا انگشت بلند شه
            while (true) {
                val event = awaitPointerEvent()
                if (event.changes.any { it.changedToUp() }) break
            }

            // انگشت بلند شد → تکرار رو متوقف کن
            repeatJob.cancel()

            // ⭐ فقط اگه تکرار نشده بود، کلیک معمولی محسوب کن
            if (!hasRepeated) {
                currentOnClick()
            }
        }
    }
}
data class BottomNavItemData(
    val icon: ImageVector,
    val route: String,
    val label: String
)

@Composable
fun ModernBottomAppBar(
    navController: NavHostController,
    isProfileCompleted: Boolean = true
) {
    val context = LocalContext.current
    val navBackStackEntry by navController.currentBackStackEntryAsState()
    val currentRoute = navBackStackEntry?.destination?.route

    val menuItems = remember {
        listOf(
            BottomNavItemData(Icons.Default.Inventory, Screens.ProductList.rout, "محصولات"),
            BottomNavItemData(Icons.Default.Groups, Screens.CustomerList.rout, "مشتریان"),
            BottomNavItemData(Icons.Default.Home, Screens.AdminDashboard.rout, "خانه"),
            BottomNavItemData(
                Icons.AutoMirrored.Filled.ReceiptLong,
                Screens.Receipts.rout,
                "فاکتورها"
            ),
            BottomNavItemData(Icons.Default.Settings, Screens.Setting.rout, "تنظیمات")
        )
    }

    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .height(82.dp)
            .padding(vertical = 8.dp),
        color = MaterialTheme.colorScheme.surface,
        shape = RoundedCornerShape(22.dp),
        shadowElevation = 3.dp
    ) {
        Row(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 6.dp),
            horizontalArrangement = Arrangement.SpaceEvenly,
            verticalAlignment = Alignment.CenterVertically
        ) {
            menuItems.forEach { item ->
                val isSelected = currentRoute == item.route
                val enabled = item.route == Screens.Setting.rout ||
                        item.route == Screens.AdminDashboard.rout ||
                        isProfileCompleted

                IslandNavItem(
                    item = item,
                    isSelected = isSelected,
                    enabled = enabled,
                    onClick = {
                        if (enabled) {
                            if (!isSelected) {
                                navigateToTab(navController, item.route)
                            }
                        } else {
                            Toast.makeText(
                                context,
                                "لطفاً ابتدا پروفایل خود را تکمیل کنید",
                                Toast.LENGTH_SHORT
                            ).show()
                            navigateToTab(navController, Screens.Setting.rout)
                        }
                    }
                )
            }
        }
    }
}

/**
 * جابه‌جایی بین تب‌های اصلی.
 *
 * ⭐ نکتهٔ کلیدی: هیچ saveState/restoreState نداریم.
 * آن دو باعث می‌شدند وقتی از صفحهٔ فرعی (مثلاً جزئیات محصول) روی تب می‌زنی،
 * همان صفحهٔ فرعیِ ذخیره‌شده دوباره برگردد و به نظر برسد دکمه کار نمی‌کند.
 */
private fun navigateToTab(navController: NavHostController, route: String) {
    if (route == Screens.AdminDashboard.rout) {
        navController.popBackStack(Screens.AdminDashboard.rout, inclusive = false)
        if (navController.currentBackStackEntry?.destination?.route
            != Screens.AdminDashboard.rout
        ) {
            navController.navigate(Screens.AdminDashboard.rout) {
                popUpTo(navController.graph.startDestinationId) { inclusive = true }
                launchSingleTop = true
            }
        }
    } else {
        navController.navigate(route) {
            popUpTo(Screens.AdminDashboard.rout) { inclusive = false }
            launchSingleTop = true
        }
    }
}

@Composable
fun IslandNavItem(
    item: BottomNavItemData,
    isSelected: Boolean,
    enabled: Boolean,
    onClick: () -> Unit
) {
    val primary = MaterialTheme.colorScheme.primary

    val contentColor by animateColorAsState(
        targetValue = when {
            !enabled -> MaterialTheme.colorScheme.onSurface.copy(alpha = 0.28f)
            isSelected -> primary
            else -> MaterialTheme.colorScheme.onSurface.copy(alpha = 0.5f)
        },
        animationSpec = tween(280),
        label = "contentColor"
    )

    val containerColor by animateColorAsState(
        targetValue = if (isSelected) primary.copy(alpha = 0.13f) else Color.Transparent,
        animationSpec = tween(280),
        label = "containerColor"
    )

    // پرش نرم آیکون هنگام انتخاب
    val iconScale by animateFloatAsState(
        targetValue = if (isSelected) 1.08f else 1f,
        animationSpec = spring(
            dampingRatio = Spring.DampingRatioMediumBouncy,
            stiffness = Spring.StiffnessLow
        ),
        label = "iconScale"
    )

    // ارتفاع کپسول کمی بیشتر می‌شود تا حس برجستگی بدهد
    val capsuleHeight by animateDpAsState(
        targetValue = if (isSelected) 42.dp else 38.dp,
        animationSpec = spring(
            dampingRatio = Spring.DampingRatioLowBouncy,
            stiffness = Spring.StiffnessMediumLow
        ),
        label = "capsuleHeight"
    )

    Row(
        modifier = Modifier
            .height(capsuleHeight)
            .clip(RoundedCornerShape(50))
            .background(containerColor)
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null,
                onClick = onClick
            )
            .padding(horizontal = if (isSelected) 14.dp else 12.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(
            imageVector = item.icon,
            contentDescription = item.label,
            modifier = Modifier
                .size(23.dp)
                .scale(iconScale),
            tint = contentColor
        )

        // متن فقط برای تب فعال — نرم باز و بسته می‌شود
        AnimatedVisibility(
            visible = isSelected,
            enter = fadeIn(tween(220, delayMillis = 60)) +
                    expandHorizontally(
                        animationSpec = spring(
                            dampingRatio = Spring.DampingRatioNoBouncy,
                            stiffness = Spring.StiffnessMediumLow
                        ),
                        expandFrom = Alignment.Start
                    ),
            exit = fadeOut(tween(120)) +
                    shrinkHorizontally(
                        animationSpec = tween(180),
                        shrinkTowards = Alignment.Start
                    )
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Spacer(Modifier.width(7.dp))
                Text(
                    text = item.label,
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = FontWeight.Bold,
                    color = contentColor,
                    maxLines = 1
                )
            }
        }
    }
}






/** علامت راست‌به‌چپ — مانع پرتاب شدن منفی به ابتدای عدد در متن فارسی */
private const val RLM = '\u200F'

/**
 * فرمت‌کنندهٔ قیمت با پشتیبانی از اعداد منفی.
 *
 * "500000"   → "500,000"
 * "-500000"  → "500,000-"     (منفی پشت عدد)
 * "۱۲۳۴۵"    → "12,345"
 * ""         → ""
 *
 * @param minusAtEnd اگر true باشد علامت منفی بعد از عدد می‌آید، در غیر این صورت قبل از آن.
 */
fun String.toPriceFormat(minusAtEnd: Boolean = true): String {
    val persianDigits = "۰۱۲۳۴۵۶۷۸۹"
    val arabicDigits = "٠١٢٣٤٥٦٧٨٩"
    val englishDigits = "0123456789"

    // نرمال‌سازی ارقام فارسی/عربی به انگلیسی
    val normalized = map { char ->
        val pIndex = persianDigits.indexOf(char)
        val aIndex = arabicDigits.indexOf(char)
        when {
            pIndex >= 0 -> englishDigits[pIndex]
            aIndex >= 0 -> englishDigits[aIndex]
            else -> char
        }
    }.joinToString("")

    val trimmed = normalized.trim()

    // ⭐ تشخیص علامت منفی قبل از فیلتر کردن
    val isNegative = trimmed.startsWith("-") ||
            trimmed.startsWith("−") ||   // منفی یونیکد
            trimmed.startsWith("–")      // en-dash

    val cleanValue = trimmed
        .replace(",", "")
        .filter { it.isDigit() }

    if (cleanValue.isBlank()) return ""

    // حذف صفرهای ابتدایی اضافی (ولی حداقل یک رقم بماند)
    val withoutLeadingZeros = cleanValue.trimStart('0').ifEmpty { "0" }

    val grouped = withoutLeadingZeros
        .reversed()
        .chunked(3)
        .joinToString(",")
        .reversed()

    // صفر هیچ‌وقت منفی نمایش داده نمی‌شود
    return when {
        !isNegative || withoutLeadingZeros == "0" -> grouped
        minusAtEnd -> "$grouped$RLM-"
        else -> "-$grouped"
    }
}

/** نسخهٔ راحت برای Long — نیازی به .toString() نیست */
fun Long.toPriceFormat(minusAtEnd: Boolean = true): String =
    this.toString().toPriceFormat(minusAtEnd)

/** نسخهٔ راحت برای Int */
fun Int.toPriceFormat(minusAtEnd: Boolean = true): String =
    this.toString().toPriceFormat(minusAtEnd)



fun getPaymentMethod(
    cash: Boolean,
    card: Boolean,
    debt: Boolean
): String {

    return when {
        debt -> "مانده"

        cash && card -> "نقدی و چک"

        cash -> "نقدی"

        card -> "چک"

        else -> ""
    }
}



@Composable
fun DashedDivider(
    color: Color = MaterialTheme.colorScheme.onSurface.copy(0.7f),
    thickness: Dp = 1.dp,
    dashLength: Dp = 10.dp,
    gapLength: Dp = 3.dp // فاصله خیلی کم تا تقریباً پیوسته دیده شود
) {
    Canvas(
        modifier = Modifier
            .fillMaxWidth()
            .height(thickness)
    ) {

        drawLine(
            color = color,
            start = Offset(0f, 0f),
            end = Offset(size.width, 0f),
            strokeWidth = thickness.toPx(),
            pathEffect = PathEffect.dashPathEffect(
                floatArrayOf(
                    dashLength.toPx(),
                    gapLength.toPx()
                ),
                0f
            )
        )
    }
}


fun String.groupByFour(): String {
    return this.chunked(4).joinToString(" ")
}



fun saveImageToInternalStorage(context: Context, uri: Uri): String {
    val inputStream = context.contentResolver.openInputStream(uri)
    val fileName = "img_${System.currentTimeMillis()}.jpg"
    val file = File(context.filesDir, fileName)

    val outputStream = FileOutputStream(file)
    inputStream?.use { input ->
        outputStream.use { output ->
            input.copyTo(output)
        }
    }
    return file.absolutePath
}




@Composable
fun GoogleWavyLoading(
    modifier: Modifier = Modifier,
    color: Color = MaterialTheme.colorScheme.primary, // رنگ اصلی
    strokeWidth: Float = 12f, // ضخامت خط
    waveCount: Int = 10, // تعداد موج‌ها (گوگل پلی معمولا 8 یا 6 تاست)
    waveAmplitude: Float = 5f // بلندی موج‌ها
) {
    // انیمیشن چرخش بی‌نهایت
    val infiniteTransition = rememberInfiniteTransition(label = "spin")
    val rotation by infiniteTransition.animateFloat(
        initialValue = 0f,
        targetValue = 360f,
        animationSpec = infiniteRepeatable(
            animation = tween(2000, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ), label = "rotation"
    )

    Canvas(
        modifier = modifier
            .size(64.dp) // سایز پیش‌فرض
            .padding(8.dp) // پدینگ برای اینکه موج‌ها از کادر بیرون نزنن
            .rotate(rotation) // چرخش کل موج
    ) {
        val radius = size.minDimension / 2
        val path = Path()

        // رسم دایره با استفاده از زوایا و ترکیب سینوس برای ایجاد موج
        for (angle in 0..360) {
            val rad = Math.toRadians(angle.toDouble())

            // فرمول جادویی موج: شعاع ثابت + (موج سینوسی * بلندی موج)
            val currentRadius = radius + waveAmplitude * sin(waveCount * rad)

            val x = center.x + currentRadius * cos(rad)
            val y = center.y + currentRadius * sin(rad)

            if (angle == 0) {
                path.moveTo(x.toFloat(), y.toFloat())
            } else {
                path.lineTo(x.toFloat(), y.toFloat())
            }
        }

        path.close() // بستن دایره

        // کشیدن خط روی مسیری که ساختیم
        drawPath(
            path = path,
            color = color,
            style = Stroke(
                width = strokeWidth,
                cap = StrokeCap.Round, // لبه‌های نرم
            )
        )
    }
}



//fun saveBitmap(context: Context, imageBitmap: ImageBitmap): Uri? {
//    val bitmap = imageBitmap.asAndroidBitmap()
//    val filename = "receipt_${System.currentTimeMillis()}.png"
//    val resolver = context.contentResolver
//    var imageUri: Uri? = null
//
//    try {
//        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
//            // برای اندروید ۱۰ (API 29) و بالاتر
//            val contentValues = ContentValues().apply {
//                put(MediaStore.Images.Media.DISPLAY_NAME, filename)
//                put(MediaStore.Images.Media.MIME_TYPE, "image/png")
//                put(MediaStore.Images.Media.RELATIVE_PATH, Environment.DIRECTORY_PICTURES + "/Receipts")
//            }
//
//            imageUri = resolver.insert(MediaStore.Images.Media.EXTERNAL_CONTENT_URI, contentValues)
//
//            imageUri?.let { uri ->
//                resolver.openOutputStream(uri)?.use { stream ->
//                    bitmap.compress(Bitmap.CompressFormat.PNG, 100, stream)
//                }
//            }
//        } else {
//            // برای اندروید ۹ (API 28) و پایین‌تر
//            val imagesDir = Environment.getExternalStoragePublicDirectory(Environment.DIRECTORY_PICTURES)
//            val receiptDir = File(imagesDir, "Receipts")
//
//            // ساخت پوشه در صورت عدم وجود
//            if (!receiptDir.exists()) {
//                receiptDir.mkdirs()
//            }
//
//            val imageFile = File(receiptDir, filename)
//
//            // ذخیره فایل
//            FileOutputStream(imageFile).use { stream ->
//                bitmap.compress(Bitmap.CompressFormat.PNG, 100, stream)
//            }
//
//            // اضافه کردن به MediaStore تا در گالری گوشی دیده شود و Uri آن دریافت شود
//            val contentValues = ContentValues().apply {
//                put(MediaStore.Images.Media.TITLE, filename)
//                put(MediaStore.Images.Media.DISPLAY_NAME, filename)
//                put(MediaStore.Images.Media.MIME_TYPE, "image/png")
//                put(MediaStore.Images.Media.DATA, imageFile.absolutePath)
//            }
//            imageUri = resolver.insert(MediaStore.Images.Media.EXTERNAL_CONTENT_URI, contentValues)
//        }
//    } catch (e: Exception) {
//        e.printStackTrace()
//    }
//
//    return imageUri
//}


fun saveBitmap(context: Context, imageBitmap: ImageBitmap): Uri? {
    val bitmap = imageBitmap.asAndroidBitmap()
    val filename = "receipt_${System.currentTimeMillis()}.png"
    val resolver = context.contentResolver
    var imageUri: Uri? = null

    try {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            // اندروید 10 و بالاتر
            val contentValues = ContentValues().apply {
                put(MediaStore.Images.Media.DISPLAY_NAME, filename)
                put(MediaStore.Images.Media.MIME_TYPE, "image/png")
                put(MediaStore.Images.Media.RELATIVE_PATH, "${Environment.DIRECTORY_PICTURES}/Receipts")
            }
            imageUri = resolver.insert(MediaStore.Images.Media.EXTERNAL_CONTENT_URI, contentValues)
            imageUri?.let { uri ->
                resolver.openOutputStream(uri)?.use { stream ->
                    bitmap.compress(Bitmap.CompressFormat.PNG, 100, stream)
                }
            }
        } else {
            // اندروید 9 و پایین‌تر - نیاز به مجوز WRITE_EXTERNAL_STORAGE
            val picturesDir = Environment.getExternalStoragePublicDirectory(Environment.DIRECTORY_PICTURES)
            val receiptDir = File(picturesDir, "Receipts")
            if (!receiptDir.exists()) receiptDir.mkdirs()

            val imageFile = File(receiptDir, filename)
            FileOutputStream(imageFile).use { stream ->
                bitmap.compress(Bitmap.CompressFormat.PNG, 100, stream)
            }

            // فقط اطلاع‌رسانی به گالری (بدون کد اضافی)
            MediaScannerConnection.scanFile(
                context,
                arrayOf(imageFile.absolutePath),
                arrayOf("image/png"),
                null
            )
            imageUri = Uri.fromFile(imageFile)
        }
    } catch (e: Exception) {
        e.printStackTrace()
    }
    return imageUri
}

fun shareBitmapWithoutSaving(context: Context, bitmap: Bitmap) {
    try {
        // ۱. ساخت پوشه موقت در مسیر Cache اپلیکیشن
        val cachePath = File(context.cacheDir, "images")
        cachePath.mkdirs() // ایجاد پوشه در صورت عدم وجود

        // ۲. ایجاد فایل موقت
        val file = File(cachePath, "receipt_shared.png")
        val fileOutputStream = FileOutputStream(file)
        bitmap.compress(Bitmap.CompressFormat.PNG, 100, fileOutputStream)
        fileOutputStream.close()

        // ۳. دریافت Uri امن با استفاده از FileProvider
        val uri = FileProvider.getUriForFile(
            context,
            "${context.packageName}.fileprovider", // باید با authorities در Manifest برابر باشد
            file
        )

        // ۴. ساخت Intent برای اشتراک‌گذاری
        val shareIntent = Intent(Intent.ACTION_SEND).apply {
            type = "image/png"
            putExtra(Intent.EXTRA_STREAM, uri)
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }

        // ۵. راه حل برای اندرویدهای قدیمی (اندروید ۶ تا ۸)
        // جستجوی تمام اپلیکیشن‌هایی که می‌توانند این Intent را دریافت کنند و دادن دسترسی مستقیم به آن‌ها
        val resInfoList = context.packageManager.queryIntentActivities(
            shareIntent,
            PackageManager.MATCH_DEFAULT_ONLY
        )
        for (resolveInfo in resInfoList) {
            val packageName = resolveInfo.activityInfo.packageName
            context.grantUriPermission(
                packageName,
                uri,
                Intent.FLAG_GRANT_WRITE_URI_PERMISSION or Intent.FLAG_GRANT_READ_URI_PERMISSION
            )
        }

        // ۶. باز کردن منوی اشتراک‌گذاری
        val chooserIntent = Intent.createChooser(shareIntent, "اشتراک‌گذاری فاکتور از طریق...")

        // جلوگیری از کرش کردن احتمالی بخاطر Context در کامپوز
        chooserIntent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)

        context.startActivity(chooserIntent)

    } catch (e: Exception) {
        e.printStackTrace()
    }
}



