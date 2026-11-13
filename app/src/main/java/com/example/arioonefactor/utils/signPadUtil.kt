package com.example.arioonefactor.utils


import android.graphics.Bitmap
import android.graphics.BitmapFactory
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.asAndroidPath
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import java.io.ByteArrayOutputStream
import androidx.compose.ui.layout.ContentScale
import android.graphics.Matrix
import android.graphics.RectF
import androidx.compose.foundation.layout.Box
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.input.pointer.positionChange
import androidx.compose.runtime.*
import kotlin.math.hypot

@Composable
fun InvoiceScreen(
    onSaveInvoice: (ByteArray?) -> Unit // کالبک برای ذخیره نهایی شیء فاکتور در روم
) {
    var showSignatureDialog by remember { mutableStateOf(false) }

    Column(
        modifier = Modifier.fillMaxSize().padding(16.dp),
        verticalArrangement = Arrangement.Center,
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Button(
            onClick = { showSignatureDialog = true },
            modifier = Modifier.fillMaxWidth().height(54.dp),
            shape = MaterialTheme.shapes.medium
        ) {
            Text(
                text = "تایید و ثبت نهایی فاکتور",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold
            )
        }
    }

    if (showSignatureDialog) {
        Dialog(onDismissRequest = { showSignatureDialog = false }) {
            Card(
                modifier = Modifier.fillMaxWidth().padding(horizontal = 8.dp),
                shape = MaterialTheme.shapes.large,
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerHigh)
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Text(
                        text = "🖋 دریافت امضای مشتری",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSurface
                    )

                    Spacer(modifier = Modifier.height(12.dp))

                    var currentPath by remember { mutableStateOf<Path?>(null) }
                    var clearTrigger by remember { mutableIntStateOf(0) }

                    SignaturePad(
                        onDraw = { path -> currentPath = path },
                        clearTrigger = clearTrigger,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(220.dp)
                    )

                    Spacer(modifier = Modifier.height(16.dp))

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        OutlinedButton(
                            onClick = { clearTrigger++ },
                            modifier = Modifier.weight(1f),
                            shape = MaterialTheme.shapes.medium
                        ) {
                            Text("پاک کردن")
                        }

                        Button(
                            onClick = {
                                showSignatureDialog = false
                                // تبدیل مسیر به آرایه بایت در صورت رسم امضا
                                val signatureBytes = currentPath?.let { path ->
                                    convertPathToByteArray(path)
                                }
                                // ارسال بایت‌ها برای ذخیره در شیء Receipt دیتابیس
                                onSaveInvoice(signatureBytes)
                            },
                            modifier = Modifier.weight(1.5f),
                            shape = MaterialTheme.shapes.medium
                        ) {
                            Text("تایید و نمایش فاکتور")
                        }
                    }
                }
            }
        }
    }
}




// اصلاح متد تبدیل با پکیج‌های صحیح اندروید
// ابعاد را بزرگتر (مثلاً ۸۰۰ در ۴۰۰) بگذار تا امضا قطع نشود


@Composable
fun SignaturePad(
    onDraw: (Path) -> Unit,
    clearTrigger: Int,
    modifier: Modifier = Modifier
) {
    val signaturePath = remember(clearTrigger) { Path() }
    var changeTracker by remember(clearTrigger) { mutableIntStateOf(0) }

    Canvas(
        modifier = modifier
            .background(Color.White, shape = MaterialTheme.shapes.medium)
            .pointerInput(clearTrigger) {
                awaitPointerEventScope {
                    while (true) {
                        val downEvent = awaitPointerEvent().changes.first()
                        downEvent.consume()

                        // برای نرم کردن، حداقل ۳ نقطه نیاز داریم تا زاویه‌ها شکسته نشن
                        var p0 = downEvent.position
                        var p1 = downEvent.position
                        var p2 = downEvent.position

                        signaturePath.moveTo(p0.x, p0.y)
                        // نقطه گذاری دقیق و پررنگ‌تر
                        signaturePath.lineTo(p0.x + 0.5f, p0.y + 0.5f)

                        onDraw(signaturePath)
                        changeTracker++

                        do {
                            val event = awaitPointerEvent()
                            val change = event.changes.firstOrNull()

                            if (change != null && change.positionChange() != Offset.Zero) {
                                change.consume()

                                val currentPoint = change.position

                                // فیلتر کردن لرزش‌های ریز دست (نویز):
                                // اگر حرکت دست کمتر از 2 پیکسل بود، اصلاً ثبتش نمی‌کنیم
                                val distance = hypot(
                                    (currentPoint.x - p2.x).toDouble(),
                                    (currentPoint.y - p2.y).toDouble()
                                )

                                if (distance >= 2.0) { // حساسیت لرزش‌گیر
                                    p0 = p1
                                    p1 = p2
                                    p2 = currentPoint

                                    // ایجاد نقاط میانی برای ایجاد قوس فوق نرم
                                    val mid1 = Offset((p0.x + p1.x) / 2, (p0.y + p1.y) / 2)
                                    val mid2 = Offset((p1.x + p2.x) / 2, (p1.y + p2.y) / 2)

                                    // استفاده از منحنی بِزیِر برای وصل کردن نقاط میانی
                                    signaturePath.quadraticBezierTo(
                                        p1.x, p1.y,
                                        mid2.x, mid2.y
                                    )

                                    onDraw(signaturePath)
                                    changeTracker++
                                }
                            }
                        } while (event.changes.any { it.pressed })

                        // وصل کردن نقطه آخر
                        signaturePath.lineTo(p2.x, p2.y)
                        onDraw(signaturePath)
                        changeTracker++
                    }
                }
            }
    ) {
        changeTracker.let {
            drawPath(
                path = signaturePath,
                color = Color.Black,
                style = Stroke(
                    width = 7f, // ضخامت ایده‌آل برای امضا
                    cap = StrokeCap.Round,
                    join = StrokeJoin.Round,
                    miter = 0f // جلوگیری از تیز شدن ناگهانی گوشه‌ها
                )
            )
        }
    }
}

fun convertPathToByteArray(path: Path, width: Int = 800, height: Int = 400): ByteArray {
    val bitmap = Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888)
    val canvas = android.graphics.Canvas(bitmap)

    val paint = android.graphics.Paint().apply {
        color = android.graphics.Color.BLACK
        style = android.graphics.Paint.Style.STROKE
        strokeWidth = 8f
        isAntiAlias = true
        strokeCap = android.graphics.Paint.Cap.ROUND
        strokeJoin = android.graphics.Paint.Join.ROUND
    }

    // ۱. تبدیل به امضای نیتیو اندروید
    val androidPath = path.asAndroidPath()

    // ۲. محاسبه محدوده و کادر دقیق امضای رسم شده (Bounds)
    val bounds = RectF()
    androidPath.computeBounds(bounds, true)

    // ۳. ماتریس جادویی برای فیت کردن کل امضا درون ابعاد بیت‌مپ همراه با پدینگ امن
    val matrix = Matrix()
    val padding = 40f // ایجاد یک حاشیه امن ۴۰ پیکسلی دور تا دور تا امضا به لبه‌ها نچسبد
    val dstRect = RectF(padding, padding, width - padding, height - padding)

    // تنظیم ماتریس برای انتقال و اسکیل امضا از کادر فعلی به کادر مقصد (بیت‌مپ)
    matrix.setRectToRect(bounds, dstRect, Matrix.ScaleToFit.CENTER)

    // اعمال ماتریس روی مسیر امضا
    androidPath.transform(matrix)

    // ۴. رسم امضای فیت شده روی کانواس بیت‌مپ
    canvas.drawPath(androidPath, paint)

    // ۵. فشرده‌سازی خروجی
    val outputStream = ByteArrayOutputStream()
    bitmap.compress(Bitmap.CompressFormat.PNG, 100, outputStream)

    return outputStream.toByteArray()
}


@Composable
fun DisplaySignature(
    signatureBytes: ByteArray?,
    modifier: Modifier = Modifier
) {
    signatureBytes?.let { bytes ->
        val bitmap = remember(bytes) {
            BitmapFactory.decodeByteArray(bytes, 0, bytes.size)
        }

        bitmap?.let {
            Column(
                modifier = modifier
                    .fillMaxWidth()
                    .padding(vertical = 8.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Text(
                    text = "مهر و امضای خریدار",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.secondary,
                    fontWeight = FontWeight.Bold
                )
                Spacer(Modifier.height(4.dp))
                Image(
                    bitmap = it.asImageBitmap(),
                    contentDescription = "امضای مشتری",
                    contentScale = ContentScale.Fit, // 👈 کل امضا را در کادر فیت می‌کند
                    modifier = Modifier
                        .width(160.dp)  // عرض کادر نمایش در فاکتور
                        .height(80.dp)  // ارتفاع کادر نمایش در فاکتور
                        .background(MaterialTheme.colorScheme.onPrimary, RoundedCornerShape(8.dp))
                        .padding(6.dp)
                )
            }
        }
    }
}

@Composable
fun DateHeader(date: String) {
    Box(
        modifier = Modifier
            .fillMaxWidth()
            // پس‌زمینه شفاف برای جلوگیری از تداخل با اسکرول
            .background(MaterialTheme.colorScheme.background.copy(alpha = 0.95f))
            .padding(vertical = 8.dp),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = date,
            modifier = Modifier
                .background(
                    color = MaterialTheme.colorScheme.primary,
                    shape = RoundedCornerShape(50)
                )
                .padding(horizontal = 16.dp, vertical = 6.dp),
            style = MaterialTheme.typography.labelLarge,
            fontWeight = FontWeight.Bold,
            color = Color.White
        )
    }
}

//@Composable
//private fun BottomSummaryBar(
//    navController: NavHostController,
//    buyer: Buyer?,
//    seller: Seller?,
//    buyerVM: BuyerViewModel,
//    receiptItem: SnapshotStateList<ReceiptItem>,
//    recVM: ReceiptViewModel,
//    recIVM: ReceiptItemViewModel
//) {
//    Surface(
//        shape = RoundedCornerShape(24.dp),
//        shadowElevation = 3.dp,
//        modifier = Modifier.fillMaxWidth()
//    ) {
//
//        var isSubmitting by remember { mutableStateOf(false) }
//        val scope = rememberCoroutineScope()
//
//        var amount by remember { mutableStateOf("") }
//        val cash = remember {
//            mutableStateListOf(false, false, false)
//        }
//
//        val paymentMethod =
//            if (cash[2]) {
//                "بصورت ${getPaymentMethod(cash[0], cash[1], cash[2])} حساب شد!"
//            } else {
//                "بصورت ${getPaymentMethod(cash[0], cash[1], cash[2])} پرداخت شد!"
//            }
//
//
//        val totalPrice by remember {
//            derivedStateOf {
//                receiptItem.sumOf { it.totalPrice }
//            }
//        }
//
//        val paid = amount.take(18).toLongOrNull() ?: 0L
//
//        val amountLeft = totalPrice + (buyer?.buyerDebt ?: 0L) - paid
//
//        var id by remember { mutableIntStateOf(0) }
//
//
//        val upBuyer = buyer?.copy(buyerDebt = amountLeft)
//
//        Column(
//            modifier = Modifier.padding(horizontal = 24.dp, vertical = 16.dp)
//        ) {
//            Column {
//                Row(
//                    Modifier.fillMaxWidth(),
//                    horizontalArrangement = Arrangement.Start,
//                    verticalAlignment = Alignment.CenterVertically
//                ) {
//                    Text(
//                        "مبلغ پرداختی :",
//                        fontWeight = FontWeight.Bold
//                    )
//                }
//                OutlinedTextField(
//                    value = amount,
//                    onValueChange = {
//                        amount = it.filter { char -> char.isDigit() }
//                    },
//                    visualTransformation = PriceVisualTransformation(),
//                    textStyle = MaterialTheme.typography.titleMedium,
//                    keyboardOptions = KeyboardOptions(
//                        keyboardType = KeyboardType.Number
//                    ),
//                    placeholder = {
//                        Text(
//                            "0",
//                            color = MaterialTheme.colorScheme.secondary,
//                            modifier = Modifier.padding(top = 8.dp)
//                        )
//                    },
//                    modifier = Modifier
//                        .fillMaxWidth()
//                        .padding(bottom = 25.dp, top = 7.dp)
//                        .clip(RoundedCornerShape(20.dp)),
//                    shape = RoundedCornerShape(20.dp),
//                    trailingIcon = {
//                        Text(
//                            "تومان",
//                            fontWeight = FontWeight.Bold,
//                            color = MaterialTheme.colorScheme.primary,
//                            modifier = Modifier
//                                .padding(20.dp)
//                        )
//                    },
//                    colors = OutlinedTextFieldDefaults.colors(
//                        focusedContainerColor = MaterialTheme.colorScheme.onPrimary,
//                        unfocusedContainerColor = MaterialTheme.colorScheme.onPrimary,
//                        focusedBorderColor = MaterialTheme.colorScheme.primary,
//                        unfocusedBorderColor = MaterialTheme.colorScheme.primary
//                    )
//
//
//                )
//                Row(
//                    Modifier.fillMaxWidth(),
//                    verticalAlignment = Alignment.CenterVertically,
//                    horizontalArrangement = Arrangement.SpaceBetween
//                ) {
//
//                    Row(
//                        verticalAlignment = Alignment.CenterVertically
//                    ) {
//                        Checkbox(
//                            checked = cash[0],
//                            onCheckedChange = {
//                                cash[0] = it
//                                cash[2] = false
//                            }
//                        )
//
//                        Text(
//                            "نقد",
//                            fontWeight = FontWeight.Bold,
//                            color = MaterialTheme.colorScheme.primary
//                        )
//                    }
//
//                    Row(
//                        verticalAlignment = Alignment.CenterVertically
//                    ) {
//                        Checkbox(
//                            checked = cash[1],
//                            onCheckedChange = {
//                                cash[1] = it
//                                cash[2] = false
//                            }
//                        )
//
//                        Text(
//                            "چک",
//                            fontWeight = FontWeight.Bold,
//                            color = MaterialTheme.colorScheme.primary
//                        )
//                    }
//
//                    Row(
//                        verticalAlignment = Alignment.CenterVertically
//                    ) {
//                        Checkbox(
//                            checked = cash[2],
//                            onCheckedChange = {
//                                cash[2] = it
//                                cash[0] = false
//                                cash[1] = false
//                            }
//                        )
//
//                        Text(
//                            "مانده",
//                            fontWeight = FontWeight.Bold,
//                            color = MaterialTheme.colorScheme.primary
//                        )
//                    }
//                }
//
//            }
//
//            // Summaries
//            SummaryRow("جمع اقلام : ${receiptItem.size}", totalPrice.toString().toPriceFormat())
//            SummaryRow(
//                if (buyer?.buyerDebt == 0L) "تسویه شده"
//                else if ((buyer?.buyerDebt ?: 0L) > 0L) "بدهی پیشین" else "بستانکاری",
//                buyer?.buyerDebt.toString().toPriceFormat(),
//                if (buyer?.buyerDebt == 0L) MaterialTheme.colorScheme.primary
//                else if ((buyer?.buyerDebt ?: 0L) > 0L) Color.Red else Color(0xFF097219)
//            )
//
//            HorizontalDivider(
//                color = MaterialTheme.colorScheme.primary.copy(alpha = 0.1f),
//                modifier = Modifier.padding(vertical = 8.dp)
//            )
//
//            // Final Balance
//            Row(
//                modifier = Modifier.fillMaxWidth(),
//                horizontalArrangement = Arrangement.SpaceBetween,
//                verticalAlignment = Alignment.Bottom
//            ) {
//                Text(
//                    "مانده نهایی",
//
//                    fontWeight = FontWeight.Bold,
//                )
//                Row(
//                    verticalAlignment = Alignment.Bottom
//                ) {
//                    Text(
//                        amountLeft.toString().toPriceFormat(),
//                        style = MaterialTheme.typography.titleLarge,
//                        fontWeight = FontWeight.ExtraBold,
//                        color = MaterialTheme.colorScheme.primary
//                    )
//                    Spacer(modifier = Modifier.width(4.dp))
//                    Text(
//                        "تومان",
//                        fontWeight = FontWeight.Bold,
//                        style = MaterialTheme.typography.bodyLarge,
//                        color = MaterialTheme.colorScheme.primary.copy(alpha = 0.6f),
//                        modifier = Modifier.padding(bottom = 6.dp)
//                    )
//                }
//            }
//
//            Spacer(modifier = Modifier.height(16.dp))
//
//            // Action Button
//            Button(
//                enabled = !isSubmitting,
//                onClick = {
//
//                    if (isSubmitting) return@Button
//
//                    isSubmitting = true
//
//                    scope.launch {
//
//                        val receipt = recVM.addReceipt(
//                            seller?.sellerName ?: "",
//                            seller?.sellerNIN ?: "",
//                            seller?.sellerPhone ?: "",
//                            seller?.sellerCN ?: "",
//                            seller?.sellerIBAN ?: "",
//                            seller?.address ?: "",
//                            seller?.businessName ?: "",
//                            buyer?.buyerName ?: "",
//                            buyer?.buyerPhone ?: "",
//                            buyer?.buyerDebt ?: 0L,
//                            totalPrice,
//                            amountLeft,
//                            paid,
//                            paymentMethod
//                        )
//
//                        receiptItem.forEach { rec ->
//                            recIVM.addReceiptItem(
//                                rec.copy(receiptId = receipt.toInt())
//                            )
//                        }
//
//                        upBuyer?.let {
//                            buyerVM.updateBuyer(upBuyer)
//                        }
//
//                        id = receipt.toInt()
//                        isSubmitting = false
//                        navController.navigate("${Screens.ReceiptPreview.rout}/$id")
//                    }
//                },
//                colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.primary),
//                shape = RoundedCornerShape(16.dp),
//                modifier = Modifier
//                    .fillMaxWidth()
//                    .height(56.dp)
//            ) {
//                Icon(Icons.Default.Check, contentDescription = null, tint = Color.White)
//                Spacer(modifier = Modifier.width(8.dp))
//                Text(
//                    "ثبت نهایی فاکتور",
//                    style = MaterialTheme.typography.bodyLarge,
//                    fontWeight = FontWeight.Bold,
//                    color = Color.White
//                )
//            }
//        }
//    }
//}