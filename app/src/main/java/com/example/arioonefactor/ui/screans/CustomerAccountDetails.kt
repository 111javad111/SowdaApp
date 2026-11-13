package com.example.arioonefactor.ui.screans

import android.content.Context
import android.widget.Toast
import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.wrapContentSize
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.HelpOutline
import androidx.compose.material.icons.automirrored.filled.ReceiptLong
import androidx.compose.material.icons.filled.EditCalendar
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.Print
import androidx.compose.material.icons.filled.Share
import androidx.compose.material3.BottomAppBar
import androidx.compose.material3.Button
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CenterAlignedTopAppBar
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ColorScheme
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
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.material3.Typography
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asAndroidBitmap
import androidx.compose.ui.graphics.rememberGraphicsLayer
import androidx.compose.ui.layout.layout
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.navigation.NavHostController
import com.example.arioonefactor.R
import com.example.arioonefactor.data.local.db.entities.Amount
import com.example.arioonefactor.data.local.db.entities.Buyer
import com.example.arioonefactor.data.local.db.entities.Receipt
import com.example.arioonefactor.utils.CreditGreen
import com.example.arioonefactor.utils.DebtRed
import com.example.arioonefactor.utils.DebtState
import com.example.arioonefactor.utils.PaperWidth
import com.example.arioonefactor.utils.PersianDatePickerDialog
import com.example.arioonefactor.utils.PersianDateUtils
import com.example.arioonefactor.utils.PrintResult
import com.example.arioonefactor.utils.ThermalLedger
import com.example.arioonefactor.utils.absAmount
import com.example.arioonefactor.utils.debtState
import com.example.arioonefactor.utils.guide.AppGuide
import com.example.arioonefactor.utils.guide.GuideDialog
import com.example.arioonefactor.utils.hasBluetoothPermission
import com.example.arioonefactor.utils.printBitmapThermal
import com.example.arioonefactor.utils.rememberBluetoothPermissionLauncher
import com.example.arioonefactor.utils.shareBitmapWithoutSaving
import com.example.arioonefactor.utils.toPriceFormat
import com.example.arioonefactor.utils.toSoftwareBitmap
import com.example.arioonefactor.viewModel.AmountViewModel
import com.example.arioonefactor.viewModel.BuyerViewModel
import com.example.arioonefactor.viewModel.LedgerRowKind
import com.example.arioonefactor.viewModel.ReceiptViewModel
import com.example.arioonefactor.viewModel.SettingsViewModel
import com.example.arioonefactor.viewModel.TransactionItem
import dev.chrisbanes.haze.materials.ExperimentalHazeMaterialsApi
import kotlinx.coroutines.launch

@OptIn(ExperimentalMaterial3Api::class, ExperimentalHazeMaterialsApi::class)
@Composable
fun AccountDetails(
    navController: NavHostController,
    id: Int,
    viewModel: BuyerViewModel = hiltViewModel(),
    recVM: ReceiptViewModel = hiltViewModel(),
    amountVM: AmountViewModel = hiltViewModel(),
    settingVM: SettingsViewModel = hiltViewModel(),
    color: ColorScheme = MaterialTheme.colorScheme,
    onBack: () -> Unit = { navController.popBackStack() }
) {
    val context = LocalContext.current

    val buyer by viewModel.getBuyerByList(id).collectAsState(initial = null)
    val receipts by recVM.receiptCustomer.collectAsState(initial = emptyList())
    val amount by amountVM.amount.collectAsState(initial = emptyList())

    //  هر دو ViewModel الگوی «صدا بزن تا پر شود» دارند
    LaunchedEffect(id) {
        recVM.getReceiptCustomer(id)      // ← این نبود! علت خالی بودن فاکتورها
        amountVM.getAmount(id)
    }

    // تاریخ امروز — فرمت استاندارد "1405/05/20"
    val todayDateStr = remember { normalizeShamsi(viewModel.setDate()) }

    // قدیمی‌ترین تاریخ واقعی این مشتری:
// اگر buyer هنوز لود نشده باشد، نباید مقدار قطعی یادش بماند
    val earliestDate = remember(buyer, receipts, amount) {
        val dates = mutableListOf<String>()

        normalizeShamsi(buyer?.date).let { if (it.isNotBlank()) dates += it }
        receipts.forEach { r -> normalizeShamsi(r.date).let { if (it.isNotBlank()) dates += it } }
        amount.forEach   { a -> normalizeShamsi(a.date).let { if (it.isNotBlank()) dates += it } }

        // ⭐ تا وقتی هیچ داده‌ای نیامده، "" برگردان نه امروز
        dates.minOrNull().orEmpty()
    }

    // چیپ انتخاب‌شده — منبع حقیقت اینجاست، نه پایین توی RepoInterval
    var selectedKey by remember { mutableStateOf("All") }

    // بازهٔ دستی — فقط وقتی کاربر از تقویم انتخاب کند پر می‌شود
    var customFrom by remember { mutableStateOf<String?>(null) }
    var customTo by remember { mutableStateOf<String?>(null) }

    //  بازهٔ نهایی — چون derivedStateOf است، به‌محض لود شدن buyer
    //    خودش دوباره حساب می‌شود
    val interval = remember(selectedKey, todayDateStr, earliestDate) {
        PersianDateUtils.getIntervalDates(selectedKey, todayDateStr, earliestDate)
    }

    val fromDate = customFrom ?: interval.first
    val toDate   = customTo   ?: interval.second

    val a4GraphicsLayer = rememberGraphicsLayer()
    val scope = rememberCoroutineScope()


    val thermalLayer = rememberGraphicsLayer()

    val paperDots by settingVM.paperWidth.collectAsState()
    val paper = remember(paperDots) { PaperWidth.fromDots(paperDots) }

    var isPrinting by remember { mutableStateOf(false) }
    var printProgress by remember { mutableFloatStateOf(0f) }

    val doPrint: () -> Unit = {
        scope.launch {
            isPrinting = true
            printProgress = 0f

            val result = try {
                // ⭐ یک فریم صبر کن تا لایه حتماً record شده باشد
                withFrameNanos { }

                val img = thermalLayer.toImageBitmap()

                if (img.width <= 0 || img.height <= 0) {
                    PrintResult.Failure("گزارش هنوز آماده نیست، یک لحظه صبر کنید")
                } else {
                    printBitmapThermal(
                        context = context,
                        bitmap = img.asAndroidBitmap().toSoftwareBitmap(),
                        paper = paper,
                        feedMm = 15f,
                        onProgress = { printProgress = it }
                    )
                }
            } catch (e: Exception) {
                e.printStackTrace()
                PrintResult.Failure("خطا در آماده‌سازی گزارش: ${e.message}", e)
            }

            when (result) {
                is PrintResult.Success ->
                    ledgerToast(context, "گزارش با موفقیت چاپ شد")
                is PrintResult.EmulatorPreview ->
                    ledgerToast(context, "روی شبیه‌ساز: پیش‌نمایش ذخیره شد", true)
                is PrintResult.Failure ->
                    ledgerToast(context, result.message, true)
            }

            isPrinting = false
        }
    }

    val askBluetooth = rememberBluetoothPermissionLauncher { granted ->
        if (granted) doPrint()
        else ledgerToast(context, "برای چاپ، مجوز بلوتوث لازم است", true)
    }

    val ledgerFont = remember {
        FontFamily(Font(R.font.vazirmatn_fd_bold))
    }

    var showGuide by remember { mutableStateOf(false) }

    Scaffold(
        topBar = {
            CenterAlignedTopAppBar(
                title = {
                    Text(
                        "گزارش معین",
                        style = MaterialTheme.typography.titleMedium
                    )
                },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(
                            Icons.AutoMirrored.Filled.ArrowBack,
                            contentDescription = "بازگشت",
                            modifier = Modifier.size(28.dp)
                        )
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = color.background
                ),
                actions = {
                    IconButton(onClick = { showGuide = true }) {
                        Icon(
                            Icons.AutoMirrored.Filled.HelpOutline,
                            "راهنما",
                            tint = MaterialTheme.colorScheme.primary
                        )
                    }
                }
            )
        },

        bottomBar = {
            BottomAppBar(
                containerColor = MaterialTheme.colorScheme.background,
                tonalElevation = 0.dp
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 8.dp),
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    OutlinedButton(
                        onClick = {
                            scope.launch {
                                try {
                                    val imageBitmap = a4GraphicsLayer.toImageBitmap()
                                    shareBitmapWithoutSaving(
                                        context,
                                        imageBitmap.asAndroidBitmap()
                                    )
                                } catch (e: Exception) {
                                    e.printStackTrace()
                                }
                            }
                        },
                        modifier = Modifier
                            .weight(1f)
                            .height(52.dp),
                        shape = RoundedCornerShape(14.dp)
                    ) {
                        Icon(
                            Icons.Default.Share,
                            null,
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(Modifier.width(6.dp))
                        Text(
                            "اشتراک",
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.primary,
                            maxLines = 1
                        )
                    }

                    Button(
                        onClick = {
                            if (context.hasBluetoothPermission()) doPrint()
                            else askBluetooth()
                        },
                        enabled = !isPrinting,
                        modifier = Modifier
                            .weight(1.4f)
                            .height(52.dp),
                        shape = RoundedCornerShape(14.dp)
                    ) {
                        if (isPrinting) {
                            CircularProgressIndicator(
                                progress = { printProgress },
                                modifier = Modifier.size(18.dp),
                                color = MaterialTheme.colorScheme.onPrimary,
                                strokeWidth = 2.dp
                            )
                            Spacer(Modifier.width(6.dp))
                            Text(
                                // ⭐ وقتی ارسال تمام شد ولی پرینتر هنوز کار می‌کند
                                if (printProgress >= 1f) "در حال چاپ…"
                                else "ارسال ${(printProgress * 100).toInt()}٪",
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onPrimary,
                                maxLines = 1
                            )
                        } else {
                            Icon(
                                Icons.Default.Print,
                                null,
                                tint = MaterialTheme.colorScheme.onPrimary,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(Modifier.width(6.dp))
                            Text(
                                "چاپ گزارش",
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onPrimary,
                                maxLines = 1
                            )
                        }
                    }
                }
            }
        }
    ) { padding ->



        if (showGuide) {
            AppGuide.topicOf(AppGuide.LEDGER)?.let {
                GuideDialog(topic = it, onDismiss = { showGuide = false })
            }
        }

        if (buyer == null) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(padding),
                contentAlignment = Alignment.Center
            ) {
                CircularProgressIndicator()
            }
        } else {
            val displayTransactions = remember(buyer, receipts, amount, fromDate, toDate) {
                processLedgerTransactions(
                    buyer = buyer,
                    receipts = receipts,
                    amounts = amount,
                    fromDate = fromDate,
                    toDate = toDate
                )
            }
            Column(
                Modifier
                    .fillMaxSize()
                    .padding(padding)
                    .padding(horizontal = 8.dp)
                    .background(color.background)
                    .padding(top = 10.dp)
                    .verticalScroll(rememberScrollState())
                    .imePadding()
            ) {
                // کارت مشتری
                buyer?.let {
                    BuyerCard(
                        it.buyerName,
                        it.buyerPhone,
                        it.type,
                        it.buyerDebt,
                        MaterialTheme.colorScheme
                    )
                }
                Spacer(Modifier.height(20.dp))

                // بازه گزارش
                RepoInterval(
                    color = MaterialTheme.colorScheme,
                    typo = MaterialTheme.typography,
                    todayDateStr = todayDateStr,
                    earliestDateStr = earliestDate,
                    selectedKey = selectedKey,
                    fromDateText = fromDate,
                    toDateText = toDate,
                    onPresetSelected = { key ->
                        selectedKey = key
                        customFrom = null      // ← برگشت به حالت خودکار
                        customTo = null
                    },
                    onFromDateChanged = { d ->
                        customFrom = d
                        if (customTo == null) customTo = toDate
                        selectedKey = "Custom"
                    },
                    onToDateChanged = { d ->
                        customTo = d
                        if (customFrom == null) customFrom = fromDate
                        selectedKey = "Custom"
                    }
                )
                Spacer(Modifier.height(20.dp))


// ریز گردش حساب
                MicroAccount(
                    color = MaterialTheme.colorScheme,
                    typo = MaterialTheme.typography,
                    transactions = displayTransactions
                )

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
                    Column(
                        Modifier
                            .fillMaxSize()
                            .padding(padding)
                            .padding(horizontal = 8.dp)
                    ) {
                        buyer?.let {
                            BuyerCard(
                                it.buyerName,
                                it.buyerPhone,
                                it.type,
                                it.buyerDebt,
                                MaterialTheme.colorScheme
                            )
                        }
                        Spacer(Modifier.height(20.dp))
                        SharRepoInterval(
                            color = MaterialTheme.colorScheme,
                            typo = MaterialTheme.typography,
                            todayDateStr = todayDateStr,
                            earliestDateStr = earliestDate,
                            selectedKey = selectedKey,
                            fromDateText = fromDate,
                            toDateText = toDate,
                            onPresetSelected = { key ->
                                selectedKey = key
                                customFrom = null      // ← برگشت به حالت خودکار
                                customTo = null
                            },
                            onFromDateChanged = { d ->
                                customFrom = d
                                if (customTo == null) customTo = toDate
                                selectedKey = "Custom"
                            },
                            onToDateChanged = { d ->
                                customTo = d
                                if (customFrom == null) customFrom = fromDate
                                selectedKey = "Custom"
                            }
                        )
                        Spacer(Modifier.height(20.dp))
                        MicroAccount(
                            color = MaterialTheme.colorScheme,
                            typo = MaterialTheme.typography,
                            transactions = displayTransactions
                        )
                    }
                }
            }
            ShareRenderLayer(graphicsLayer = a4GraphicsLayer) {
                ShareSheet(
                    color = MaterialTheme.colorScheme,
                    typo = MaterialTheme.typography,
                    buyer = buyer,
                    fromDate = fromDate,
                    toDate = toDate,
                    transactions = displayTransactions
                )
            }

            Box(
                Modifier.height(0.dp).alpha(0f)
            ){
                ThermalRenderLayer(
                    graphicsLayer = thermalLayer,
                    widthPx = paper.dots
                ) {
                    ThermalLedger(
                        buyerName = buyer?.buyerName ?: "",
                        buyerPhone = buyer?.buyerPhone ?: "",
                        isFemale = buyer?.type == true,
                        sellerBusiness = null,   // اگر SellerViewModel داری اینجا بده
                        sellerPhone = null,
                        fromDate = fromDate,
                        toDate = toDate,
                        transactions = displayTransactions,
                        paper = paper,
                        font = ledgerFont
                    )
                }
            }
        }
    }
}


private val SHARE_WIDTH = 420.dp

@Composable
private fun ShareRenderLayer(
    graphicsLayer: androidx.compose.ui.graphics.layer.GraphicsLayer,
    content: @Composable () -> Unit
) {
    val density = LocalDensity.current
    val widthPx = with(density) { SHARE_WIDTH.roundToPx() }

    Box(
        Modifier
            // ⭐ نود را از صفحه بیرون می‌بریم ولی اندازه‌اش حفظ می‌شود
            .layout { measurable, _ ->
                val placeable = measurable.measure(
                    Constraints.fixedWidth(widthPx)      // عرض ثابت، ارتفاع آزاد
                )
                // ⭐ فضایی در چیدمان اشغال نمی‌کند
                layout(0, 0) {
                    placeable.place(x = -widthPx * 3, y = 0)   // خیلی دور از صفحه
                }
            }
            .drawWithContent {
                graphicsLayer.record { this@drawWithContent.drawContent() }
                drawContent()
            }
    ) {
        content()
    }
}

@Composable
fun ShareSheet(
    color: ColorScheme,
    typo: Typography,
    buyer: Buyer?,
    fromDate: String,
    toDate: String,
    transactions: List<TransactionItem>
) {
    Column(
        Modifier
            .fillMaxWidth()
            .background(color.background)      // ⭐ پس‌زمینه لازم است
            .padding(16.dp)
    ) {
        // ── سربرگ ──
        Text(
            "گزارش معین",
            style = typo.titleLarge.copy(fontWeight = FontWeight.ExtraBold),
            color = color.onSurface
        )
        Spacer(Modifier.height(4.dp))
        Text(
            "از ${PersianDateUtils.prettyDate(fromDate)}" +
                    "  تا  ${PersianDateUtils.prettyDate(toDate)}",
            style = typo.bodySmall,
            color = color.onSurface.copy(alpha = 0.6f)
        )

        Spacer(Modifier.height(16.dp))

        buyer?.let {
            BuyerCard(
                it.buyerName, it.buyerPhone, it.type,
                it.buyerDebt, color
            )
        }

        Spacer(Modifier.height(16.dp))

        MicroAccount(
            color = color,
            typo = typo,
            transactions = transactions
        )
    }
}

@Composable
fun BuyerCard(
    name: String,
    phone: String,
    type: Boolean,
    debt: Long,
    color: ColorScheme
) {
    val state = debt.debtState

    ElevatedCard(
        Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(20.dp),
        elevation = CardDefaults.elevatedCardElevation(2.dp),
        colors = CardDefaults.elevatedCardColors(
            containerColor = color.surface
        )
    ) {
        Column(Modifier.fillMaxWidth()) {

            // ── هویت مشتری ──
            Row(
                Modifier
                    .fillMaxWidth()
                    .padding(16.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(
                    Modifier
                        .size(56.dp)
                        .clip(RoundedCornerShape(18.dp))
                        .background(color.primary.copy(alpha = 0.12f)),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        Icons.Default.Person,
                        "مشتری",
                        tint = color.primary,
                        modifier = Modifier.size(28.dp)
                    )
                }

                Spacer(Modifier.width(14.dp))

                Column(Modifier.weight(1f)) {
                    Text(
                        if (type) "خانم" else "آقای",
                        style = MaterialTheme.typography.labelSmall.copy(
                            fontWeight = FontWeight.Bold
                        ),
                        color = color.onSurface.copy(alpha = 0.5f)
                    )
                    Text(
                        name,
                        style = MaterialTheme.typography.titleMedium.copy(
                            fontWeight = FontWeight.ExtraBold
                        ),
                        color = color.onSurface,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Spacer(Modifier.height(3.dp))
                    Text(
                        phone.ifBlank { "شماره‌ای ثبت نشده" },
                        style = MaterialTheme.typography.bodySmall.copy(
                            fontWeight = FontWeight.Bold
                        ),
                        color = color.onSurface.copy(alpha = 0.55f)
                    )
                }
            }

            HorizontalDivider(
                Modifier.padding(horizontal = 16.dp),
                color = color.onSurface.copy(alpha = 0.08f)
            )

            // ── مانده ──
            Row(
                Modifier
                    .fillMaxWidth()
                    .padding(16.dp),
                verticalAlignment = Alignment.Bottom,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Column {
                    Text(
                        "مانده حساب",
                        style = MaterialTheme.typography.bodyMedium.copy(
                            fontWeight = FontWeight.SemiBold
                        ),
                        color = color.onSurface.copy(alpha = 0.62f)
                    )
                    Spacer(Modifier.height(6.dp))
                    Text(
                        state.label,
                        style = MaterialTheme.typography.labelMedium.copy(
                            fontWeight = FontWeight.Bold
                        ),
                        color = state.color,
                        modifier = Modifier
                            .background(state.softColor, RoundedCornerShape(9.dp))
                            .padding(horizontal = 10.dp, vertical = 4.dp)
                    )
                }

                Row(verticalAlignment = Alignment.Bottom) {
                    Text(
                        debt.absAmount.toPriceFormat(),   // ⭐ بدون منفی
                        style = MaterialTheme.typography.headlineSmall.copy(
                            fontWeight = FontWeight.ExtraBold
                        ),
                        color = state.color,
                        maxLines = 1
                    )
                    Text(
                        " تومان",
                        style = MaterialTheme.typography.labelSmall,
                        color = color.onSurface.copy(alpha = 0.5f),
                        modifier = Modifier.padding(bottom = 4.dp)
                    )
                }
            }
        }
    }
}


@Composable
fun RepoInterval(
    color: ColorScheme,
    typo: Typography,
    todayDateStr: String,
    earliestDateStr: String,
    selectedKey: String,
    fromDateText: String,
    toDateText: String,
    onPresetSelected: (String) -> Unit,
    onFromDateChanged: (String) -> Unit,
    onToDateChanged: (String) -> Unit
) {
    var showDatePicker by remember { mutableStateOf(false) }
    var activeDateTarget by remember { mutableStateOf("fromDate") }

    val todayParsed = remember(todayDateStr) {
        PersianDateUtils.parseStandardDate(todayDateStr) ?: Triple(1405, 1, 1)
    }
    val earliestParsed = remember(earliestDateStr) {
        PersianDateUtils.parseStandardDate(earliestDateStr)
    }

    Column(Modifier.fillMaxWidth()) {

        Text(
            "بازهٔ گزارش",
            style = typo.bodyMedium.copy(fontWeight = FontWeight.SemiBold),
            color = color.onSurface.copy(alpha = 0.62f),
            modifier = Modifier.padding(start = 6.dp, bottom = 9.dp)
        )

        // ── چیپ‌ها — اسکرول افقی تا سرریز نکنند ──
        Row(
            Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(7.dp)
        ) {
            val tabs = listOf(
                "All" to "همه",
                "Month" to "این ماه",
                "ThirtyDay" to "۳۰ روزه",
                "ThreeMonth" to "۹۰ روزه",
                "year" to "امسال"
            )

            tabs.forEach { (key, label) ->
                val isSelected = selectedKey == key
                Surface(
                    onClick = { onPresetSelected(key) },
                    shape = RoundedCornerShape(12.dp),
                    color = if (isSelected) color.primary
                    else color.surface,
                    shadowElevation = if (isSelected) 0.dp else 1.dp
                ) {
                    Text(
                        text = label,
                        modifier = Modifier.padding(horizontal = 16.dp, vertical = 10.dp),
                        style = typo.labelLarge.copy(
                            fontWeight = if (isSelected) FontWeight.Bold
                            else FontWeight.Medium
                        ),
                        color = if (isSelected) color.onPrimary
                        else color.onSurface.copy(alpha = 0.7f),
                        maxLines = 1
                    )
                }
            }

            // نشانگر بازهٔ دستی
            if (selectedKey == "Custom") {
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = color.primary
                ) {
                    Text(
                        "دلخواه",
                        modifier = Modifier.padding(horizontal = 16.dp, vertical = 10.dp),
                        style = typo.labelLarge.copy(fontWeight = FontWeight.Bold),
                        color = color.onPrimary
                    )
                }
            }
        }

        Spacer(Modifier.height(12.dp))

        // ── دو کارت تاریخ ──
        Row(
            Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            DateSelect(
                color = color,
                typo = typo,
                date = PersianDateUtils.prettyDate(fromDateText),
                that = "از تاریخ",
                modifier = Modifier.weight(1f),
                onClick = {
                    activeDateTarget = "fromDate"
                    showDatePicker = true
                }
            )
            DateSelect(
                color = color,
                typo = typo,
                date = PersianDateUtils.prettyDate(toDateText),
                that = "تا تاریخ",
                modifier = Modifier.weight(1f),
                onClick = {
                    activeDateTarget = "toDate"
                    showDatePicker = true
                }
            )
        }
    }

    if (showDatePicker) {
        val initial = remember(activeDateTarget, fromDateText, toDateText) {
            PersianDateUtils.parseStandardDate(
                if (activeDateTarget == "fromDate") fromDateText else toDateText
            ) ?: todayParsed
        }

        PersianDatePickerDialog(
            maxYear = todayParsed.first,
            maxMonth = todayParsed.second,
            maxDay = todayParsed.third,
            initialYear = initial.first,
            initialMonth = initial.second,
            initialDay = initial.third,
            minYear = earliestParsed?.first ?: 1395,
            onDateSelected = { year, month, day ->
                val std = PersianDateUtils.toStandard(year, month, day)
                if (activeDateTarget == "fromDate") onFromDateChanged(std)
                else onToDateChanged(std)
            },
            onDismissRequest = { showDatePicker = false }
        )
    }
}

@Composable
fun SharRepoInterval(
    color: ColorScheme,
    typo: Typography,
    todayDateStr: String,
    earliestDateStr: String,
    selectedKey: String,
    fromDateText: String,
    toDateText: String,
    onPresetSelected: (String) -> Unit,
    onFromDateChanged: (String) -> Unit,
    onToDateChanged: (String) -> Unit
) {
    var showDatePicker by remember { mutableStateOf(false) }
    var activeDateTarget by remember { mutableStateOf("fromDate") }

    val todayParsed = remember(todayDateStr) {
        PersianDateUtils.parseStandardDate(todayDateStr) ?: Triple(1405, 1, 1)
    }
    val earliestParsed = remember(earliestDateStr) {
        PersianDateUtils.parseStandardDate(earliestDateStr)
    }

    Column(Modifier.fillMaxWidth()) {

        Text(
            "بازهٔ گزارش",
            style = typo.bodyMedium.copy(fontWeight = FontWeight.SemiBold),
            color = color.onSurface.copy(alpha = 0.62f),
            modifier = Modifier.padding(start = 6.dp, bottom = 9.dp)
        )
        // ── دو کارت تاریخ ──
        Row(
            Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            DateSelect(
                color = color,
                typo = typo,
                date = PersianDateUtils.prettyDate(fromDateText),
                that = "از تاریخ",
                modifier = Modifier.weight(1f),
                onClick = {
                    activeDateTarget = "fromDate"
                    showDatePicker = true
                }
            )
            DateSelect(
                color = color,
                typo = typo,
                date = PersianDateUtils.prettyDate(toDateText),
                that = "تا تاریخ",
                modifier = Modifier.weight(1f),
                onClick = {
                    activeDateTarget = "toDate"
                    showDatePicker = true
                }
            )
        }
    }

    if (showDatePicker) {
        val initial = remember(activeDateTarget, fromDateText, toDateText) {
            PersianDateUtils.parseStandardDate(
                if (activeDateTarget == "fromDate") fromDateText else toDateText
            ) ?: todayParsed
        }

        PersianDatePickerDialog(
            maxYear = todayParsed.first,
            maxMonth = todayParsed.second,
            maxDay = todayParsed.third,
            initialYear = initial.first,
            initialMonth = initial.second,
            initialDay = initial.third,
            minYear = earliestParsed?.first ?: 1395,
            onDateSelected = { year, month, day ->
                val std = PersianDateUtils.toStandard(year, month, day)
                if (activeDateTarget == "fromDate") onFromDateChanged(std)
                else onToDateChanged(std)
            },
            onDismissRequest = { showDatePicker = false }
        )
    }
}


@Composable
fun DateSelect(
    color: ColorScheme,
    typo: Typography,
    date: String,
    that: String,
    modifier: Modifier = Modifier,
    onClick: () -> Unit
) {
    ElevatedCard(
        onClick = onClick,
        modifier = modifier,
        shape = RoundedCornerShape(16.dp),
        elevation = CardDefaults.elevatedCardElevation(2.dp),
        colors = CardDefaults.elevatedCardColors(
            containerColor = color.surface
        )
    ) {
        Row(
            Modifier.padding(12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                Modifier
                    .size(38.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .background(color.primary.copy(alpha = 0.12f)),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    Icons.Default.EditCalendar,
                    "انتخاب تاریخ",
                    tint = color.primary,
                    modifier = Modifier.size(20.dp)
                )
            }

            Spacer(Modifier.width(10.dp))

            Column(Modifier.weight(1f)) {
                Text(
                    that,
                    style = typo.labelSmall.copy(fontSize = 10.5.sp),
                    color = color.onSurface.copy(alpha = 0.45f)
                )
                Spacer(Modifier.height(2.dp))
                Text(
                    date,
                    style = typo.bodyMedium.copy(fontWeight = FontWeight.Bold),
                    color = color.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}


@Composable
fun MicroAccount(
    color: ColorScheme,
    typo: Typography,
    transactions: List<TransactionItem>
) {
    val docCount = transactions.count { it.kind != LedgerRowKind.OPENING }


    val finalBalance = transactions.lastOrNull()?.balance ?: 0L

    // ── عنوان بخش ──
    Row(
        Modifier
            .fillMaxWidth()
            .padding(horizontal = 6.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Text(
            "ریز گردش حساب",
            style = typo.bodyMedium.copy(fontWeight = FontWeight.SemiBold),
            color = color.onSurface.copy(alpha = 0.62f)
        )
        Text(
            "$docCount سند",
            style = typo.labelMedium.copy(fontWeight = FontWeight.Bold),
            color = color.primary,
            modifier = Modifier
                .background(color.primaryContainer, RoundedCornerShape(8.dp))
                .padding(horizontal = 9.dp, vertical = 4.dp)
        )
    }

    Spacer(Modifier.height(9.dp))

    ElevatedCard(
        Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(20.dp),
        elevation = CardDefaults.elevatedCardElevation(2.dp),
        colors = CardDefaults.elevatedCardColors(
            containerColor = color.surface
        )
    ) {
        /* ── سرستون ──
         * ⭐ weight ها: 0.34 + 0.22 + 0.22 + 0.22 = 1.00
         *    قبلاً 0.38 + 0.22×3 = 1.04 بود که Compose
         *    مجبور می‌شد همه را کوچک کند.
         */
        Row(
            Modifier
                .fillMaxWidth()
                .background(color.primaryContainer)
                .padding(horizontal = 10.dp, vertical = 11.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                "شرح",
                style = typo.labelMedium.copy(fontWeight = FontWeight.Bold),
                color = color.primary,
                modifier = Modifier.weight(0.34f)
            )
            Text(
                "بدهکار",
                style = typo.labelMedium.copy(fontWeight = FontWeight.Bold),
                color = color.primary,
                textAlign = TextAlign.Center,
                modifier = Modifier.weight(0.22f)
            )
            Text(
                "بستانکار",
                style = typo.labelMedium.copy(fontWeight = FontWeight.Bold),
                color = color.primary,
                textAlign = TextAlign.Center,
                modifier = Modifier.weight(0.22f)
            )
            Text(
                "مانده",
                style = typo.labelMedium.copy(fontWeight = FontWeight.Bold),
                color = color.primary,
                textAlign = TextAlign.End,
                modifier = Modifier.weight(0.22f)
            )
        }

        if (transactions.isEmpty()) {
            Column(
                Modifier
                    .fillMaxWidth()
                    .padding(vertical = 40.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Icon(
                    Icons.AutoMirrored.Filled.ReceiptLong,
                    null,
                    tint = color.onSurface.copy(alpha = 0.2f),
                    modifier = Modifier.size(44.dp)
                )
                Spacer(Modifier.height(10.dp))
                Text(
                    "در این بازه سندی ثبت نشده",
                    style = typo.bodyMedium,
                    color = color.onSurface.copy(alpha = 0.45f)
                )
                Spacer(Modifier.height(3.dp))
                Text(
                    "بازهٔ دیگری انتخاب کنید",
                    style = typo.labelSmall,
                    color = color.onSurface.copy(alpha = 0.32f)
                )
            }
        } else {
            transactions.forEachIndexed { index, item ->
                if (index > 0) {
                    HorizontalDivider(color = color.onSurface.copy(alpha = 0.07f))
                }
                DesDocRow(color = color, typo = typo, item = item)
            }
        }
    }

    Spacer(Modifier.height(14.dp))

    LedgerSummaryCard(
        color = color,
        typo = typo,
        finalBalance = finalBalance
    )

    Spacer(Modifier.height(24.dp))
}


@Composable
fun DesDocRow(
    color: ColorScheme,
    typo: Typography,
    item: TransactionItem
) {
    val isOpening = item.kind == LedgerRowKind.OPENING
    val isCredit = item.credit > 0L

    val dotColor = when (item.kind) {
        LedgerRowKind.OPENING -> color.onSurface.copy(alpha = 0.32f)
        LedgerRowKind.INVOICE -> DebtRed
        LedgerRowKind.INVOICE_PAYMENT,
        LedgerRowKind.PAYMENT -> CreditGreen
    }

    // ⭐ بدون هیچ Variant — پس‌زمینه از primary و CreditGreen ساخته می‌شود
    val rowBg = when {
        isOpening -> color.primary.copy(alpha = 0.05f)
        item.isSubRow -> CreditGreen.copy(alpha = 0.035f)
        else -> Color.Transparent
    }

    val balanceColor = when (item.balance.debtState) {
        DebtState.DEBTOR -> DebtRed
        DebtState.CREDITOR -> CreditGreen
        DebtState.SETTLED -> color.onSurface.copy(alpha = 0.55f)
    }

    Row(
        Modifier
            .fillMaxWidth()
            .background(rowBg)
            .padding(
                start = 10.dp,
                end = 10.dp,
                top = 11.dp,
                bottom = 11.dp
            ),
        verticalAlignment = Alignment.CenterVertically
    ) {

        /* ── ستون ۱: شرح ── */
        Row(
            Modifier.weight(0.34f),
            verticalAlignment = Alignment.CenterVertically
        ) {
            // زیرردیف کمی تورفته
            if (item.isSubRow) Spacer(Modifier.width(8.dp))

            Box(
                Modifier
                    .size(7.dp)
                    .background(dotColor, CircleShape)
            )

            Spacer(Modifier.width(7.dp))

            Column(Modifier.weight(1f)) {
                Text(
                    text = item.title,
                    style = typo.bodySmall.copy(
                        fontSize = if (item.isSubRow) 12.sp else 12.5.sp,
                        fontWeight = if (item.isSubRow) FontWeight.Medium
                        else FontWeight.SemiBold
                    ),
                    color = if (item.isSubRow) color.onSurface.copy(alpha = 0.72f)
                    else color.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Spacer(Modifier.height(1.dp))
                Text(
                    text = PersianDateUtils.prettyDate(item.date),
                    style = typo.labelSmall.copy(fontSize = 10.sp),
                    color = color.onSurface.copy(alpha = 0.38f),
                    maxLines = 1
                )
            }
        }

        /* ── ستون ۲: بدهکار ── */
        Text(
            text = if (item.debit == 0L) "—" else item.debit.toPriceFormat(),
            style = typo.labelMedium.copy(
                fontSize = 11.sp,                                   // ⭐ ۱۲ → ۱۱
                fontWeight = if (item.debit > 0L) FontWeight.Bold
                else FontWeight.Normal
            ),
            color = if (item.debit > 0L) DebtRed
            else color.onSurface.copy(alpha = 0.25f),
            textAlign = TextAlign.Center,
            maxLines = 1,
            modifier = Modifier.weight(0.22f)
        )

        /* ── ستون ۳: بستانکار ── */
        Text(
            text = if (item.credit == 0L) "—" else item.credit.toPriceFormat(),
            style = typo.labelMedium.copy(
                fontSize = 11.sp,
                fontWeight = if (isCredit) FontWeight.Bold
                else FontWeight.Normal
            ),
            color = if (isCredit) CreditGreen
            else color.onSurface.copy(alpha = 0.25f),
            textAlign = TextAlign.Center,
            maxLines = 1,
            modifier = Modifier.weight(0.22f)
        )

        /* ── ستون ۴: مانده ── */
        Text(
            // ⭐ قدرمطلق — علامت منفی نشان داده نمی‌شود، رنگ می‌گوید
            text = item.balance.absAmount.toPriceFormat(),
            style = typo.labelMedium.copy(
                fontSize = 11.sp,
                fontWeight = FontWeight.Bold
            ),
            color = balanceColor,
            textAlign = TextAlign.End,
            maxLines = 1,
            modifier = Modifier.weight(0.22f)
        )
    }
}

@Composable
fun LedgerSummaryCard(
    color: ColorScheme,
    typo: Typography,
    finalBalance: Long
) {
    val state = finalBalance.debtState

    ElevatedCard(
        Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(20.dp),
        elevation = CardDefaults.elevatedCardElevation(2.dp),
        colors = CardDefaults.elevatedCardColors(
            containerColor = color.surface
        )
    ) {
        Column(
            Modifier
                .fillMaxWidth()
                .padding(16.dp)
        ) {
            Row(
                Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.Bottom,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Column {
                    Text(
                        "مانده حساب",
                        style = typo.bodyMedium.copy(fontWeight = FontWeight.SemiBold),
                        color = color.onSurface.copy(alpha = 0.62f)
                    )
                    Spacer(Modifier.height(6.dp))
                    Text(
                        state.label,
                        style = typo.labelMedium.copy(fontWeight = FontWeight.Bold),
                        color = state.color,
                        modifier = Modifier
                            .background(state.softColor, RoundedCornerShape(9.dp))
                            .padding(horizontal = 10.dp, vertical = 4.dp)
                    )
                }

                Row(verticalAlignment = Alignment.Bottom) {
                    Text(
                        finalBalance.absAmount.toPriceFormat(),
                        style = typo.headlineSmall.copy(
                            fontWeight = FontWeight.ExtraBold
                        ),
                        color = state.color,
                        maxLines = 1
                    )
                    Text(
                        " تومان",
                        style = typo.labelSmall,
                        color = color.onSurface.copy(alpha = 0.5f),
                        modifier = Modifier.padding(bottom = 4.dp)
                    )
                }
            }
        }
    }
}


fun processLedgerTransactions(
    buyer: Buyer?,
    receipts: List<Receipt>,
    amounts: List<Amount>,
    fromDate: String,
    toDate: String
): List<TransactionItem> {
    if (buyer == null) return emptyList()

    val from = normalizeShamsi(fromDate)
    val to = normalizeShamsi(toDate)

    val all = mutableListOf<TransactionItem>()

    /* ⭐ بدهی اولیه = یک سند واقعی با تاریخ ثبت مشتری
     *
     * قبلاً یک ردیف محاسبه‌شده بود که تاریخش = ابتدای بازه می‌شد،
     * پس هیچ‌وقت از فیلتر بیرون نمی‌افتاد. حالا مثل بقیهٔ اسناد
     * تاریخ ثابت خودش را دارد.
     *
     * createdAt = 0 و sortSub = -1 تا اگر همان روز سند دیگری هم
     * ثبت شده باشد، این همیشه اول بیاید.
     */
    val openingDate = normalizeShamsi(buyer.date)
    if (buyer.buyerFixedDebt != 0L && openingDate.isNotBlank()) {
        all += TransactionItem(
            id = -1,
            title = "مانده اولیه",
            date = openingDate,
            debit  = if (buyer.buyerFixedDebt > 0L)  buyer.buyerFixedDebt else 0L,
            credit = if (buyer.buyerFixedDebt < 0L) -buyer.buyerFixedDebt else 0L,
            kind = LedgerRowKind.OPENING,
            isBuyerFixedDebt = true,
            createdAt = 0L,
            sortSub = -1
        )
    }

    receipts.forEach { r ->
        val d = normalizeShamsi(r.date)
        if (d.isBlank()) return@forEach
        val docNo = r.shortNumber()

        all += TransactionItem(
            id = r.id,
            title = "فاکتور $docNo",
            date = d,
            debit = r.totalAmount,
            credit = 0L,
            kind = LedgerRowKind.INVOICE,
            createdAt = r.createdAt,
            sortSub = 0
        )

        if (r.paymentAmount > 0L) {
            all += TransactionItem(
                id = r.id,
                title = "پرداخت فاکتور $docNo",
                date = d,
                debit = 0L,
                credit = r.paymentAmount,
                kind = LedgerRowKind.INVOICE_PAYMENT,
                isSubRow = true,
                createdAt = r.createdAt,
                sortSub = 1
            )
        }
    }

    amounts.forEach { a ->
        val d = normalizeShamsi(a.date)
        if (d.isBlank()) return@forEach
        all += TransactionItem(
            id = a.id,
            title = paymentTitleOf(a.typePayment),
            date = d,
            debit = 0L,
            credit = a.amount,
            kind = LedgerRowKind.PAYMENT,
            createdAt = a.createdAt,
            sortSub = 0
        )
    }

    val sorted = all.sortedWith(
        compareBy<TransactionItem> { it.date }
            .thenBy { it.createdAt }
            .thenBy { it.sortSub }
            .thenBy { it.id }
    )

    /* ⭐ مانده تجمعی روی *همهٔ* اسناد حساب می‌شود، از ابتدای تاریخ.
     *
     * چرا: ستون «مانده» باید مانده واقعی حساب باشد، نه مانده
     * داخل بازه. اگر مشتری قبل از این بازه ۵ میلیون بدهکار بوده،
     * اولین ردیف بازه هم باید همان ۵ میلیون + مبلغ خودش را
     * نشان دهد، نه فقط مبلغ خودش.
     *
     * فرق مهم با قبل: فیلتر *بعد* از محاسبه اعمال می‌شود،
     * نه قبلش. پس هیچ ردیف ساختگی لازم نیست.
     */
    var running = 0L
    val withBalance = sorted.map { item ->
        running += (item.debit - item.credit)
        item.copy(balance = running)
    }

    // ⭐ فیلتر ساده — «مانده اولیه» هم مثل بقیه فیلتر می‌شود
    return withBalance.filter { it.date in from..to }
}


private fun paymentTitleOf(method: String): String {
    val m = method.trim()
    return when {
        m.isBlank() -> "دریافت وجه"
        m.contains("چک") -> "دریافت با چک"
        m.contains("نقد") -> "دریافت نقدی"
        m.contains("کارت") -> "کارت به کارت"
        m.contains("حواله") || m.contains("انتقال") || m.contains("شبا") -> "دریافت حواله‌ای"
        else -> "دریافت — $m"
    }
}


/** شمارهٔ کوتاه فاکتور — فقط بخش ترتیبی، بدون پیشوند و سال */
/** شمارهٔ کوتاه فاکتور — "INV-1405-0023" → "23" */
private fun Receipt.shortNumber(): String {
    val raw = recNum.trim()
    if (raw.isBlank()) {
        return if (receiptNumber > 0) receiptNumber.toString() else id.toString()
    }
    val last = raw.substringAfterLast('-')
    return last.ifBlank { raw }
}




@Composable
private fun ThermalRenderLayer(
    graphicsLayer: androidx.compose.ui.graphics.layer.GraphicsLayer,
    widthPx: Int,
    content: @Composable () -> Unit
) {
    Box(
        Modifier
            .height(0.dp)               // در چیدمان جا نمی‌گیرد
            .alpha(0f)                  // دیده نمی‌شود
            .wrapContentSize(unbounded = true, align = Alignment.TopStart)
            .layout { measurable, _ ->
                val placeable = measurable.measure(Constraints.fixedWidth(widthPx))
                // ⭐ اندازهٔ واقعی گزارش می‌شود تا رسم skip نشود
                layout(placeable.width, placeable.height) {
                    placeable.place(0, 0)
                }
            }
            .drawWithContent {
                graphicsLayer.record { this@drawWithContent.drawContent() }
                drawContent()
            }
    ) {
        content()
    }
}

private fun ledgerToast(context: Context, msg: String, long: Boolean = false) {
    Toast.makeText(
        context, msg,
        if (long) Toast.LENGTH_LONG else Toast.LENGTH_SHORT
    ).show()
}