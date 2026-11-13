package com.example.arioonefactor.ui.screans

import android.content.Context
import android.graphics.Bitmap
import android.widget.Toast
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.requiredWidth
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.wrapContentSize
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.KeyboardReturn
import androidx.compose.material.icons.filled.AccountBalance
import androidx.compose.material.icons.filled.Business
import androidx.compose.material.icons.filled.CreditCard
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.LocationOn
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.Phone
import androidx.compose.material.icons.filled.Print
import androidx.compose.material.icons.filled.SaveAlt
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.Store
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material.icons.rounded.Phone
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ElevatedCard
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.asAndroidBitmap
import androidx.compose.ui.graphics.rememberGraphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextDirection
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.navigation.NavHostController
import com.example.arioonefactor.R
import com.example.arioonefactor.buyManagment.PreferenceManager
import com.example.arioonefactor.data.local.db.entities.Receipt
import com.example.arioonefactor.data.local.db.entities.ReceiptItem
import com.example.arioonefactor.navigation.Screens
import com.example.arioonefactor.utils.DashedDivider
import com.example.arioonefactor.utils.DisplaySignature
import com.example.arioonefactor.utils.PaperWidth
import com.example.arioonefactor.utils.PrintDebugDialog
import com.example.arioonefactor.utils.PrintResult
import com.example.arioonefactor.utils.PurchasePackage
import com.example.arioonefactor.utils.ThermalReceipt
import com.example.arioonefactor.utils.formatDecimalPreserveFraction
import com.example.arioonefactor.utils.groupByFour
import com.example.arioonefactor.utils.hasBluetoothPermission
import com.example.arioonefactor.utils.printBitmapThermal
import com.example.arioonefactor.utils.rememberBluetoothPermissionLauncher
import com.example.arioonefactor.utils.saveBitmap
import com.example.arioonefactor.utils.shareBitmapWithoutSaving
import com.example.arioonefactor.utils.toPriceFormat
import com.example.arioonefactor.utils.toSoftwareBitmap
import com.example.arioonefactor.viewModel.ReceiptItemViewModel
import com.example.arioonefactor.viewModel.ReceiptViewModel
import com.example.arioonefactor.viewModel.SettingsViewModel
import kotlinx.coroutines.launch

/** رنگ ثابت مرجوعی در کل اپ */
private val ReturnAccent = Color(0xFFEF6C00)

/** سبز پرداختی — هم‌رنگ با بقیهٔ صفحات */
private val PaidGreen = Color(0xFF2E7D32)


@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ReceiptPreview(
    navController: NavHostController,
    recVM: ReceiptViewModel = hiltViewModel(),
    recIVM: ReceiptItemViewModel = hiltViewModel(),
    settingVM: SettingsViewModel = hiltViewModel(),
    onBack: () -> Unit = { navController.popBackStack() },
    id: Int
) {

    LaunchedEffect(id) { recVM.setReceiptId(id) }
    val receipt by recVM.receipt.collectAsState()

    LaunchedEffect(receipt?.id) {
        receipt?.id?.let { recIVM.setReceiptItemId(it) }
    }
    val receiptItem by recIVM.receiptItemsById.collectAsState(initial = emptyList())

    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var isPrinting by remember { mutableStateOf(false) }

    val a4GraphicsLayer = rememberGraphicsLayer()
    val thermalPrintGraphicsLayer = rememberGraphicsLayer()

    val prefManager = remember { PreferenceManager(context) }
    var showPurchaseDialog by remember { mutableStateOf(false) }
    var currentCredits by remember { mutableIntStateOf(prefManager.getInvoiceCredits()) }

    val packages = listOf(
        PurchasePackage("بسته ۵۰ عددی", "Receipt50", "۵۰ عدد فاکتور جدید"),
        PurchasePackage("بسته ۱۵۰ عددی", "Receipt150", "۱۵۰ عدد فاکتور جدید"),
        PurchasePackage("بسته ۵۰۰ عددی", "Receipt500", "۵۰۰ عدد فاکتور جدید"),
        PurchasePackage("بسته ۱۰۰۰ عددی", "Receipt1000", "۱۰۰۰ عدد فاکتور جدید")
    )

    val handleAction: (() -> Unit) -> Unit = { action ->
        if (currentCredits > 0) action() else showPurchaseDialog = true
    }

    val hasReturns = receiptItem.any { it.returned }

    val paperDots by settingVM.paperWidth.collectAsState()
    val paper = remember(paperDots) { PaperWidth.fromDots(paperDots) }


    var debugBitmap by remember { mutableStateOf<Bitmap?>(null) }
    var progress by remember { mutableFloatStateOf(0f) }

    val doPrint: () -> Unit = {
        scope.launch {
            isPrinting = true

            val result = try {
                val bmp = thermalPrintGraphicsLayer.toImageBitmap()
                    .asAndroidBitmap()
                    .toSoftwareBitmap()

                printBitmapThermal(
                    context = context,
                    bitmap = bmp,
                    paper = paper,          // ⭐ از تنظیمات، نه عدد ثابت
                    feedMm = 20f,
                    autoCut = false,
                    onProgress = { progress = it }
                )
            } catch (e: Exception) {
                PrintResult.Failure("خطا در آماده‌سازی فاکتور: ${e.message}", e)
            }

            when (result) {
                is PrintResult.Success ->
                    toast(context, "فاکتور با موفقیت چاپ شد")

                is PrintResult.EmulatorPreview ->
                    toast(context, "روی شبیه‌ساز: پیش‌نمایش ذخیره شد", long = true)

                is PrintResult.Failure ->
                    toast(context, result.message, long = true)
            }

            isPrinting = false
        }
    }

    // ⭐ درخواست مجوز — اگر نبود، اول بپرس بعد چاپ کن
    val askBluetooth = rememberBluetoothPermissionLauncher { granted ->
        if (granted) doPrint()
        else toast(context, "برای چاپ، مجوز بلوتوث لازم است", long = true)
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("پیش‌نمایش فاکتور", fontWeight = FontWeight.Bold) },
                navigationIcon = {
                    IconButton(
                        onClick = {
                            onBack()
                        }
                    ) {
                        Icon(
                            Icons.AutoMirrored.Filled.ArrowBack,
                            "Back",
                            modifier = Modifier.size(28.dp)
                        )
                    }
                },
                actions = {
                    IconButton(
                        onClick = {
                            scope.launch {
                                try {
                                    val imageBitmap = a4GraphicsLayer.toImageBitmap()
                                    saveBitmap(context, imageBitmap)
                                    Toast.makeText(
                                        context,
                                        "فاکتور در گالری ذخیره شد",
                                        Toast.LENGTH_SHORT
                                    ).show()
                                } catch (e: Exception) {
                                    Toast.makeText(
                                        context,
                                        "خطا در ذخیره تصویر",
                                        Toast.LENGTH_SHORT
                                    ).show()
                                }
                            }
                        },
                        modifier = Modifier
                            .padding(end = 8.dp)
                            .background(
                                MaterialTheme.colorScheme.primary.copy(alpha = 0.12f),
                                CircleShape
                            )
                    ) {
                        Icon(
                            Icons.Default.SaveAlt,
                            "Save",
                            tint = MaterialTheme.colorScheme.primary
                        )
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.background
                )
            )
        }
    ) { padding ->

// دیالوگ
        debugBitmap?.let { bmp ->
            PrintDebugDialog(
                sourceBitmap = bmp,
                printerWidthPx = 384,
                onDismiss = { debugBitmap = null }
            )
        }

        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 8.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Spacer(modifier = Modifier.height(2.dp))

            // ⭐ نوار مرجوعی — فقط اگر این فاکتور مرجوعی داشته باشد
            if (hasReturns) {
                Surface(
                    color = ReturnAccent.copy(alpha = 0.10f),
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier.padding(12.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            Icons.AutoMirrored.Filled.KeyboardReturn,
                            null,
                            tint = ReturnAccent,
                            modifier = Modifier.size(20.dp)
                        )
                        Spacer(Modifier.width(8.dp))
                        Text(
                            "این فاکتور شامل کالای مرجوعی است. مبلغ آن از جمع کل کسر شده است.",
                            style = MaterialTheme.typography.bodySmall,
                            fontWeight = FontWeight.Medium,
                            color = ReturnAccent
                        )
                    }
                }
            }

            // ================= ۱. نمایش محتوای فاکتور =================
            CustomerCart(
                name = receipt?.buyerName ?: "بدون نام",
                phone = receipt?.buyerPhon ?: "بدون شماره"
            )

            ReceiptBody(
                receiptItem,
                receipt?.recNum ?: "",
                receipt?.date ?: ""
            )

            ResultReceipt(
                items = receiptItem,
                receipt = receipt
            )

            if (!receipt?.paymentMethod.isNullOrBlank()) {
                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = MaterialTheme.colorScheme.primary.copy(alpha = 0.08f),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp, vertical = 12.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "روش پرداخت",
                            style = MaterialTheme.typography.bodyMedium,
                            fontWeight = FontWeight.Medium,
                            color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.7f)
                        )
                        Text(
                            text = receipt?.paymentMethod ?: "",
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.ExtraBold,
                            color = MaterialTheme.colorScheme.primary
                        )
                    }
                }
            }

            Spacer(Modifier.height(8.dp))

            // ================= ۲. لایه‌های مخفی رندر تصویر =================
            Box(
                modifier = Modifier
                    .height(0.dp)
                    .alpha(0F)
                    .wrapContentSize(unbounded = true)
                    .drawWithContent {
                        a4GraphicsLayer.record { this@drawWithContent.drawContent() }
                        drawContent()
                    }
            ) {
                ReceiptA4Layout(receipt = receipt, items = receiptItem)
            }
            Box(
                modifier = Modifier
                    .height(0.dp)
                    .alpha(0F)
                    .wrapContentSize(unbounded = true)
                    .drawWithContent {
                        thermalPrintGraphicsLayer.record { this@drawWithContent.drawContent() }
                        drawContent()
                    }
            ) {
                ThermalReceipt(
                    receipt = receipt,
                    items = receiptItem,
                    paper = paper,
                    font = FontFamily(
                        Font(R.font.vazirmatn_fd_bold)
                    )
                )
            }


            // ================= ۳. دکمه‌های عملیاتی =================
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {

                Button(
                    onClick = {
                        handleAction {
                            if (context.hasBluetoothPermission()) doPrint()
                            else askBluetooth()
                        }
                    },
                    enabled = !isPrinting,
                    modifier = Modifier
                        .weight(1f)
                        .height(56.dp),
                    shape = RoundedCornerShape(16.dp),
                    colors = ButtonDefaults.buttonColors(
                        disabledContentColor = MaterialTheme.colorScheme.primary
                    )
                ) {
                    if (isPrinting) {
                        Text("در حال چاپ… ${(progress * 100).toInt()}٪")
                        Spacer(Modifier.width(8.dp))
                        CircularProgressIndicator(
                            modifier = Modifier.size(20.dp),
                            color = MaterialTheme.colorScheme.primary,
                            strokeCap = StrokeCap.Round
                        )
                    } else {
                        Icon(
                            Icons.Default.Print,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.onPrimary,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(Modifier.width(8.dp))
                        Text(
                            "چاپ فاکتور",
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onPrimary
                        )
                    }
                }

                Button(
                    onClick = {
                        scope.launch {
                            try {
                                val imageBitmap = a4GraphicsLayer.toImageBitmap()
                                shareBitmapWithoutSaving(context, imageBitmap.asAndroidBitmap())
                            } catch (e: Exception) {
                                e.printStackTrace()
                            }
                        }
                    },
                    modifier = Modifier
                        .weight(1f)
                        .height(56.dp),
                    shape = RoundedCornerShape(16.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = MaterialTheme.colorScheme.secondary
                    )
                ) {
                    Icon(
                        Icons.Default.Share,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.onSecondary,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(Modifier.width(8.dp))
                    Text(
                        "ارسال فاکتور",
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSecondary
                    )
                }
            }

            Row(
                Modifier.fillMaxWidth()
            ) {
                OutlinedButton(
                    onClick = {
                        navController.navigate(Screens.AdminDashboard.rout) {
                            popUpTo(Screens.AdminDashboard.rout) { inclusive = true }
                            launchSingleTop = true
                        }
                    },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(56.dp)
                        .weight(0.5f),
                    shape = RoundedCornerShape(16.dp)
                ) {
                    Icon(
                        Icons.Default.Home,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(Modifier.width(8.dp))
                    Text(
                        "بازگشت به داشبورد",
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.primary
                    )
                }
                Spacer(Modifier.height(3.dp))
            }

            OutlinedButton(
                onClick = {
                    scope.launch {
                        debugBitmap = thermalPrintGraphicsLayer.toImageBitmap()
                            .asAndroidBitmap().toSoftwareBitmap()
                    }
                },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(56.dp),
                shape = RoundedCornerShape(16.dp)
            ) { Text("🔍 تست پیش‌نمایش چاپ") }

            debugBitmap?.let {
                PrintDebugDialog(
                    sourceBitmap = it,
                    printerWidthPx = paper.dots,
                    onDismiss = { debugBitmap = null }
                )
            }

            Spacer(Modifier.height(24.dp))
        }

        if (showPurchaseDialog) {
            PurchaseDialog(
                receiptPackages = packages,
                onDismiss = {
                    showPurchaseDialog = false
                    currentCredits = prefManager.getInvoiceCredits()
                }
            )
        }
    }
}

/* ══════════════════════════════════════════════════════════════
 *  منطق چاپ — از داخل onClick بیرون کشیده شد
 * ══════════════════════════════════════════════════════════════ */

private fun toast(context: Context, msg: String, long: Boolean = false) {
    Toast.makeText(
        context, msg,
        if (long) Toast.LENGTH_LONG else Toast.LENGTH_SHORT
    ).show()
}


/* ══════════════════════════════════════════════════════════════
 *  چیدمان A4 (اشتراک‌گذاری / ذخیره)
 * ══════════════════════════════════════════════════════════════ */

@Composable
fun ReceiptA4Layout(
    receipt: Receipt?,
    items: List<ReceiptItem>
) {
    val screenWidth = LocalConfiguration.current.screenWidthDp.dp
    val totalWidth = screenWidth * 2

    Row(
        modifier = Modifier
            .requiredWidth(totalWidth)
            .background(MaterialTheme.colorScheme.background)
            .padding(24.dp)
    ) {
        Column(
            modifier = Modifier
                .weight(1f)
                .padding(8.dp)
        ) {
            SellerInfoCard(
                receipt?.sellerName ?: "",
                receipt?.sellerPhon ?: "",
                receipt?.sellerAddress ?: "",
                receipt?.sellerBusiness ?: ""
            )
            Spacer(Modifier.height(16.dp))
            BankeDetails(receipt)
            Spacer(Modifier.height(16.dp))
            SignatureBlock(receipt, TextAlign.Justify)
        }

        Column(
            modifier = Modifier
                .weight(1f)
                .padding(8.dp)
        ) {
            CustomerCart(receipt?.buyerName ?: "", receipt?.buyerPhon ?: "")
            Spacer(Modifier.height(16.dp))
            ReceiptBody(items, receipt?.recNum ?: "", receipt?.date ?: "")
            Spacer(Modifier.height(16.dp))
            ResultReceipt(items = items, receipt = receipt)
            if (!receipt?.paymentMethod.isNullOrBlank()) {
                Spacer(Modifier.height(12.dp))
                PaymentMethodLine(receipt?.paymentMethod ?: "")
            }
        }
    }
}

/* ══════════════════════════════════════════════════════════════
 *  چیدمان چاپ حرارتی
 * ══════════════════════════════════════════════════════════════ */

@Composable
fun PrintReceipt(
    receipt: Receipt?,
    items: List<ReceiptItem>,
) {
    Column(modifier = Modifier.padding(8.dp)) {
        SellerInfoCard(
            receipt?.sellerName ?: "",
            receipt?.sellerPhon ?: "",
            receipt?.sellerAddress ?: "",
            receipt?.sellerBusiness ?: ""
        )
        Spacer(Modifier.height(16.dp))
        BankeDetails(receipt)
        Spacer(Modifier.height(16.dp))
        CustomerCard(receipt?.buyerName ?: "", receipt?.buyerPhon ?: "")
        Spacer(Modifier.height(16.dp))
        ReceiptBody(items, receipt?.recNum ?: "", receipt?.date ?: "")
        if (!receipt?.paymentMethod.isNullOrBlank()) {
            Spacer(Modifier.height(12.dp))
            PaymentMethodLine(receipt?.paymentMethod ?: "")
        }
        Spacer(Modifier.height(16.dp))
        ResultReceipt(items = items, receipt = receipt)
        Spacer(Modifier.height(16.dp))
        SignatureBlock(receipt, TextAlign.Start)
    }
}

@Composable
private fun PaymentMethodLine(method: String) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Text(
            "روش پرداخت:",
            fontWeight = FontWeight.Bold,
            style = MaterialTheme.typography.titleMedium,
            color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.7f)
        )
        Text(
            method,
            fontWeight = FontWeight.ExtraBold,
            style = MaterialTheme.typography.titleMedium,
            color = MaterialTheme.colorScheme.primary
        )
    }
}

@Composable
private fun SignatureBlock(receipt: Receipt?, align: TextAlign) {
    Row(
        Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Text(
            "ثبت امضا در این بخش، به معنای تایید نهایی صورتحساب و اقلام دریافتی است.",
            textAlign = align,
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.75f),
            modifier = Modifier.weight(0.5f)
        )
        if (receipt?.signatureBytes != null) {
            DisplaySignature(
                signatureBytes = receipt.signatureBytes,
                modifier = Modifier.weight(0.5f)
            )
        }
    }
}

/* ══════════════════════════════════════════════════════════════
 *  بدنه فاکتور — اقلام فروش + مرجوعی
 * ══════════════════════════════════════════════════════════════ */

@Composable
fun ReceiptBody(
    receiptItem: List<ReceiptItem>,
    receiptNumber: String,
    date: String
) {
    val soldItems = receiptItem.filter { !it.returned }
    val returnedItems = receiptItem.filter { it.returned }

    ElevatedCard(
        Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        shape = RoundedCornerShape(24.dp),
        elevation = CardDefaults.elevatedCardElevation(2.dp)
    ) {
        Column(Modifier.fillMaxWidth()) {

            // ─── هدر: شماره و تاریخ ───
            Column(
                Modifier
                    .fillMaxWidth()
                    .background(MaterialTheme.colorScheme.primary.copy(alpha = 0.08f))
                    .padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Row(
                    Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(
                        "شماره فاکتور",
                        fontWeight = FontWeight.Bold,
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.7f)
                    )
                    Text(
                        receiptNumber,
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.ExtraBold,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                }

                Row(
                    Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(
                        "تاریخ",
                        fontWeight = FontWeight.Bold,
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.7f)
                    )
                    Text(
                        date,
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.primary
                    )
                }
            }

            // ─── اقلام فروش ───
            soldItems.forEach { item ->
                DashedDivider()
                ReceiptItemRow(item = item, isReturned = false)
            }

            // ─── اقلام مرجوعی ───
            if (returnedItems.isNotEmpty()) {
                DashedDivider()

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(ReturnAccent.copy(alpha = 0.12f))
                        .padding(horizontal = 15.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        Icons.AutoMirrored.Filled.KeyboardReturn,
                        contentDescription = null,
                        tint = ReturnAccent,
                        modifier = Modifier.size(20.dp)
                    )
                    Spacer(Modifier.width(8.dp))
                    Text(
                        "اقلام مرجوعی (${returnedItems.size})",
                        fontWeight = FontWeight.ExtraBold,
                        style = MaterialTheme.typography.titleMedium,
                        color = ReturnAccent
                    )
                    Spacer(Modifier.weight(1f))
                    Text(
                        "کسر از فاکتور",
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.Bold,
                        color = ReturnAccent
                    )
                }

                returnedItems.forEach { item ->
                    DashedDivider()
                    ReceiptItemRow(item = item, isReturned = true)
                }
            }
        }
    }
}

@Composable
private fun ReceiptItemRow(item: ReceiptItem, isReturned: Boolean) {
    val accent = if (isReturned) ReturnAccent else MaterialTheme.colorScheme.primary

    Row(
        Modifier
            .fillMaxWidth()
            .background(
                if (isReturned) ReturnAccent.copy(alpha = 0.05f) else Color.Transparent
            )
            .padding(15.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                if (isReturned) {
                    Text(
                        "مرجوعی",
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.ExtraBold,
                        color = ReturnAccent,
                        modifier = Modifier
                            .border(1.dp, ReturnAccent, RoundedCornerShape(6.dp))
                            .padding(horizontal = 6.dp, vertical = 1.dp)
                    )
                    Spacer(Modifier.width(6.dp))
                }
                Text(
                    item.productName,
                    fontWeight = FontWeight.Bold,
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.onSurface,
                    textDecoration = if (isReturned) TextDecoration.LineThrough
                    else TextDecoration.None
                )
            }

            Spacer(Modifier.height(8.dp))

            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    item.type,
                    fontWeight = FontWeight.Bold,
                    style = MaterialTheme.typography.labelMedium,
                    color = accent,
                    modifier = Modifier
                        .background(accent.copy(alpha = 0.12f), RoundedCornerShape(8.dp))
                        .padding(horizontal = 6.dp, vertical = 2.dp)
                )
                Spacer(Modifier.width(6.dp))
                Text(
                    "${formatDecimalPreserveFraction(item.quantity)} × ${
                        item.unitPrice.toString().toPriceFormat()
                    }",
                    fontWeight = FontWeight.Bold,
                    style = MaterialTheme.typography.bodyMedium,
                    color = accent
                )
            }
        }

        Spacer(Modifier.width(8.dp))

        Row(verticalAlignment = Alignment.Bottom) {
            Text(
                (if (isReturned) "- " else "") + item.totalPrice.toString().toPriceFormat(),
                fontWeight = FontWeight.ExtraBold,
                style = MaterialTheme.typography.titleMedium,
                color = if (isReturned) ReturnAccent else MaterialTheme.colorScheme.onSurface
            )
            Spacer(Modifier.width(3.dp))
            Text(
                "تومان",
                fontWeight = FontWeight.Bold,
                style = MaterialTheme.typography.labelSmall,
                color = (if (isReturned) ReturnAccent
                else MaterialTheme.colorScheme.onSurface).copy(alpha = 0.7f),
                modifier = Modifier.padding(bottom = 2.dp)
            )
        }
    }
}

/* ══════════════════════════════════════════════════════════════
 *  خلاصه حساب
 * ══════════════════════════════════════════════════════════════ */

@Composable
fun ResultReceipt(
    items: List<ReceiptItem>,
    receipt: Receipt?
) {
    val soldItems = items.filter { !it.returned }
    val returnedItems = items.filter { it.returned }

    val soldTotal = soldItems.sumOf { it.totalPrice }
    val returnedTotal = returnedItems.sumOf { it.totalPrice }
    val netItemsTotal = soldTotal - returnedTotal

    val discount = receipt?.disCount ?: 0L
    val tax = receipt?.tax ?: 0L
    val wage = receipt?.wage ?: 0L

    val invoiceFinal = receipt?.totalAmount
        ?: (netItemsTotal - discount + tax + wage)

    ElevatedCard(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.elevatedCardColors(containerColor = MaterialTheme.colorScheme.surface),
        elevation = CardDefaults.elevatedCardElevation(2.dp)
    ) {
        Column(modifier = Modifier.padding(16.dp)) {

            ReceiptTotalRow(
                title = "جمع کل اقلام (${soldItems.size})",
                amount = soldTotal,
                color = MaterialTheme.colorScheme.onSurface
            )

            if (returnedItems.isNotEmpty()) {
                ReceiptTotalRow(
                    title = "مرجوعی (${returnedItems.size})",
                    amount = returnedTotal,
                    color = ReturnAccent,
                    isNegative = true
                )
                ReceiptTotalRow(
                    title = "جمع پس از کسر مرجوعی",
                    amount = netItemsTotal,
                    color = MaterialTheme.colorScheme.primary
                )
                Spacer(Modifier.height(4.dp))
            }

            if (discount > 0L) {
                ReceiptTotalRow(
                    title = "تخفیف فاکتور",
                    amount = discount,
                    color = MaterialTheme.colorScheme.error,
                    isNegative = true
                )
            }

            if (tax > 0L) {
                ReceiptTotalRow(
                    title = "مالیات فاکتور",
                    amount = tax,
                    color = MaterialTheme.colorScheme.onSurface
                )
            }

            if (wage > 0L) {
                ReceiptTotalRow(
                    title = "کارمزد (دستمزد)",
                    amount = wage,
                    color = MaterialTheme.colorScheme.onSurface
                )
            }

            if (returnedItems.isNotEmpty() || discount > 0L || tax > 0L || wage > 0L) {
                ReceiptTotalRow(
                    title = if (invoiceFinal < 0) "مبلغ برگشتی به مشتری"
                    else "مبلغ نهایی فاکتور",
                    amount = kotlin.math.abs(invoiceFinal),
                    color = if (invoiceFinal < 0) ReturnAccent
                    else MaterialTheme.colorScheme.primary
                )
            }

            HorizontalDivider(
                modifier = Modifier.padding(vertical = 10.dp),
                color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.08f)
            )

            val debt = receipt?.buyerDebt ?: 0L
            val debtTitle = when {
                debt == 0L -> "بدهی قبلی (تسویه)"
                debt > 0L -> "بدهی قبلی"
                else -> "بستانکاری قبلی"
            }
            ReceiptTotalRow(
                title = debtTitle,
                amount = kotlin.math.abs(debt),
                color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.8f)
            )

            ReceiptTotalRow(
                title = "پرداختی فعلی",
                amount = receipt?.paymentAmount ?: 0L,
                color = PaidGreen
            )

            HorizontalDivider(
                modifier = Modifier.padding(vertical = 10.dp),
                color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.08f)
            )

            val finalAmount = receipt?.finalAmount ?: 0L
            val finalTitle = when {
                finalAmount == 0L -> "تسویه شد"
                finalAmount > 0L -> "مانده قابل پرداخت"
                else -> "بستانکاری نهایی"
            }
            val finalColor = when {
                finalAmount == 0L -> MaterialTheme.colorScheme.primary
                finalAmount > 0L -> MaterialTheme.colorScheme.error
                else -> PaidGreen
            }

            ReceiptTotalRow(
                title = finalTitle,
                amount = kotlin.math.abs(finalAmount),
                color = finalColor,
                isBold = true
            )
        }
    }
}

@Composable
fun ReceiptTotalRow(
    title: String,
    amount: Long,
    color: Color,
    isBold: Boolean = false,
    isNegative: Boolean = false
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 5.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = title,
            style = if (isBold) MaterialTheme.typography.titleMedium
            else MaterialTheme.typography.bodyMedium,
            fontWeight = if (isBold) FontWeight.ExtraBold else FontWeight.Medium,
            color = if (isBold) color else color.copy(alpha = 0.75f)
        )
        Row(verticalAlignment = Alignment.Bottom) {
            Text(
                text = (if (isNegative && amount != 0L) "- " else "") +
                        amount.toString().toPriceFormat(),
                style = if (isBold) MaterialTheme.typography.titleLarge
                else MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.ExtraBold,
                color = color
            )
            Spacer(Modifier.width(4.dp))
            Text(
                text = "تومان",
                style = MaterialTheme.typography.labelSmall,
                fontWeight = FontWeight.Bold,
                color = color.copy(alpha = 0.7f),
                modifier = Modifier.padding(bottom = 2.dp)
            )
        }
    }
}

/* ══════════════════════════════════════════════════════════════
 *  کارت‌های اطلاعاتی
 * ══════════════════════════════════════════════════════════════ */

@Composable
fun CustomerCard(
    name: String = "جواد زمانی",
    phone: String = "09337812898"
) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surface
        ),
        elevation = CardDefaults.elevatedCardElevation(2.dp),
        shape = RoundedCornerShape(20.dp)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .size(52.dp)
                    .clip(CircleShape)
                    .background(MaterialTheme.colorScheme.primary.copy(alpha = 0.12f)),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Default.Person,
                    contentDescription = "Customer",
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(28.dp)
                )
            }

            Spacer(Modifier.width(14.dp))

            Column(Modifier.weight(1f)) {
                Text(
                    text = "مشتری (آقا / خانم)",
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.primary
                )

                Spacer(Modifier.height(4.dp))

                Text(
                    text = name,
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.ExtraBold,
                    color = MaterialTheme.colorScheme.onSurface
                )

                Spacer(Modifier.height(6.dp))

                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        imageVector = Icons.Default.Phone,
                        contentDescription = "Phone",
                        tint = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.6f),
                        modifier = Modifier.size(15.dp)
                    )
                    Spacer(Modifier.width(6.dp))
                    Text(
                        text = phone,
                        style = MaterialTheme.typography.bodyMedium,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.8f),
                        letterSpacing = 0.5.sp
                    )
                }
            }
        }
    }
}

@Composable
fun CustomerCart(
    name: String = "جواد زمانی",
    phone: String = "09337812898"
) {
    CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
        Card(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(24.dp),
            colors = CardDefaults.cardColors(
                containerColor = MaterialTheme.colorScheme.primary
            ),
            elevation = CardDefaults.elevatedCardElevation(3.dp)
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(18.dp)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Box(
                        modifier = Modifier
                            .size(54.dp)
                            .clip(CircleShape)
                            .background(
                                MaterialTheme.colorScheme.onPrimary.copy(alpha = 0.18f)
                            ),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Person,
                            contentDescription = "Customer",
                            tint = MaterialTheme.colorScheme.onPrimary,
                            modifier = Modifier.size(28.dp)
                        )
                    }

                    Spacer(Modifier.width(14.dp))

                    Column(Modifier.weight(1f)) {
                        Text(
                            text = "مشتری (آقا / خانم)",
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onPrimary.copy(alpha = 0.75f)
                        )

                        Spacer(Modifier.height(3.dp))

                        Text(
                            text = name,
                            style = MaterialTheme.typography.headlineSmall,
                            fontWeight = FontWeight.ExtraBold,
                            color = MaterialTheme.colorScheme.onPrimary
                        )
                    }
                }

                Spacer(Modifier.height(12.dp))

                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(1.dp)
                        .background(
                            brush = Brush.horizontalGradient(
                                colors = listOf(
                                    MaterialTheme.colorScheme.onPrimary.copy(alpha = 0f),
                                    MaterialTheme.colorScheme.onPrimary.copy(alpha = 0.3f),
                                    MaterialTheme.colorScheme.onPrimary.copy(alpha = 0f),
                                )
                            )
                        )
                )

                Spacer(Modifier.height(12.dp))

                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.Center,
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(
                            color = MaterialTheme.colorScheme.onPrimary.copy(alpha = 0.12f),
                            shape = RoundedCornerShape(14.dp)
                        )
                        .padding(horizontal = 14.dp, vertical = 10.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Phone,
                        contentDescription = "Phone",
                        tint = MaterialTheme.colorScheme.onPrimary,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(Modifier.width(10.dp))
                    Text(
                        text = phone,
                        style = MaterialTheme.typography.bodyLarge,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onPrimary,
                        letterSpacing = 1.5.sp
                    )
                }
            }
        }
    }
}

@Composable
fun BankeDetails(receipt: Receipt?) {
    if (receipt?.sellerIBAN.isNullOrBlank() && receipt?.sellerCN.isNullOrBlank()) return

    ElevatedCard(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.elevatedCardColors(
            containerColor = MaterialTheme.colorScheme.surface
        ),
        elevation = CardDefaults.elevatedCardElevation(2.dp)
    ) {
        Column(modifier = Modifier.padding(16.dp)) {

            InfoCardHeader("اطلاعات حساب فروشنده", Icons.Default.AccountBalance)

            if (!receipt?.sellerIBAN.isNullOrBlank()) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        Icons.Default.AccountBalance,
                        null,
                        tint = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.5f),
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(Modifier.width(8.dp))
                    Text(
                        "شبا:",
                        color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.6f),
                        style = MaterialTheme.typography.bodyMedium
                    )
                    Spacer(Modifier.weight(1f))
                    Text(
                        text = "IR${receipt?.sellerIBAN?.groupByFour()}",
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSurface,
                        style = MaterialTheme.typography.bodyMedium.copy(
                            textDirection = TextDirection.Ltr
                        )
                    )
                }
            }

            if (!receipt?.sellerCN.isNullOrBlank()) {
                Spacer(modifier = Modifier.height(12.dp))
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        Icons.Default.CreditCard,
                        null,
                        tint = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.5f),
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(Modifier.width(8.dp))
                    Text(
                        "کارت:",
                        color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.6f),
                        style = MaterialTheme.typography.bodyMedium
                    )
                    Spacer(Modifier.weight(1f))
                    Text(
                        text = "${receipt?.sellerCN?.groupByFour()}",
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSurface,
                        style = MaterialTheme.typography.titleMedium.copy(
                            textDirection = TextDirection.Ltr
                        )
                    )
                }
            }
        }
    }
}

@Composable
fun FixedText(
    text: String,
    size: TextUnit,
    color: Color = MaterialTheme.colorScheme.onSurface,
    style: TextStyle = MaterialTheme.typography.bodyMedium,
    modifier: Modifier = Modifier
) {
    CompositionLocalProvider(
        LocalDensity provides Density(
            density = LocalDensity.current.density,
            fontScale = 1f
        )
    ) {
        Text(
            text = text,
            fontSize = size,
            fontWeight = FontWeight.Bold,
            color = color,
            style = style,
            modifier = modifier
        )
    }
}

@Composable
fun SellerInfoCard(
    storeName: String = "بدون نام",
    phone: String = "09121111111",
    address: String = "بدون آدرس",
    business: String = "بدون شغل"
) {
    ElevatedCard(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.elevatedCardColors(
            containerColor = MaterialTheme.colorScheme.surface
        ),
        elevation = CardDefaults.elevatedCardElevation(2.dp)
    ) {
        Column(modifier = Modifier.padding(16.dp)) {

            InfoCardHeader("مشخصات فروشنده", Icons.Default.Store)

            SellerInfoItem(
                icon = Icons.Default.Business,
                label = "نام تجاری",
                value = business
            )
            SellerDivider()
            SellerInfoItem(
                icon = Icons.Default.Person,
                label = "نام فروشنده",
                value = storeName
            )
            SellerDivider()
            SellerInfoItem(
                icon = Icons.Default.Phone,
                label = "شماره تماس",
                value = phone
            )
            SellerDivider()
            SellerInfoItem(
                icon = Icons.Default.LocationOn,
                label = "آدرس",
                value = address
            )
        }
    }
}

@Composable
private fun InfoCardHeader(title: String, icon: ImageVector) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier.padding(bottom = 14.dp)
    ) {
        Box(
            modifier = Modifier
                .size(36.dp)
                .clip(RoundedCornerShape(11.dp))
                .background(MaterialTheme.colorScheme.primary.copy(alpha = 0.12f)),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                icon,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.primary,
                modifier = Modifier.size(20.dp)
            )
        }
        Spacer(Modifier.width(10.dp))
        Text(
            title,
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.Bold,
            color = MaterialTheme.colorScheme.primary
        )
    }
}

@Composable
private fun SellerDivider() {
    HorizontalDivider(
        modifier = Modifier.padding(vertical = 10.dp),
        color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.08f)
    )
}

@Composable
fun SellerInfoItem(
    icon: ImageVector,
    label: String,
    value: String
) {
    Row(verticalAlignment = Alignment.Top) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.primary.copy(alpha = 0.7f),
            modifier = Modifier.size(18.dp)
        )

        Spacer(Modifier.width(10.dp))

        Column {
            Text(
                text = label,
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.6f),
                fontWeight = FontWeight.Medium
            )
            Text(
                text = value,
                style = MaterialTheme.typography.bodyLarge,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onSurface
            )
        }
    }
}
