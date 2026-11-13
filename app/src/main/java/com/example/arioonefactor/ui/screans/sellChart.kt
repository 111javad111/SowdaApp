package com.example.arioonefactor.ui.screans

import android.os.Build
import androidx.annotation.RequiresApi
import androidx.compose.animation.Crossfade
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.automirrored.filled.HelpOutline
import androidx.compose.material.icons.automirrored.rounded.KeyboardReturn
import androidx.compose.material.icons.automirrored.rounded.ReceiptLong
import androidx.compose.material.icons.filled.BarChart
import androidx.compose.material.icons.rounded.AccountBalanceWallet
import androidx.compose.material.icons.rounded.AttachMoney
import androidx.compose.material.icons.rounded.CalendarMonth
import androidx.compose.material.icons.rounded.DateRange
import androidx.compose.material.icons.rounded.Group
import androidx.compose.material.icons.rounded.Inventory2
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.navigation.NavHostController
import com.example.arioonefactor.base.PersianDate
import com.example.arioonefactor.data.local.db.entities.ReceiptItem
import com.example.arioonefactor.utils.DailySalesCollapsibleCard
import com.example.arioonefactor.utils.UnifiedAnnualColumnChart
import com.example.arioonefactor.utils.UnifiedMonthlySalesProfitChart
import com.example.arioonefactor.utils.UnifiedSalesProfitChart
import com.example.arioonefactor.utils.guide.AppGuide
import com.example.arioonefactor.utils.guide.GuideDialog
import com.example.arioonefactor.utils.toPriceFormat
import com.example.arioonefactor.viewModel.BuyerViewModel
import com.example.arioonefactor.viewModel.ProductViewModel
import com.example.arioonefactor.viewModel.ReceiptItemViewModel
import com.example.arioonefactor.viewModel.ReceiptViewModel
import java.util.Calendar
import java.util.GregorianCalendar
import java.util.Locale
import java.util.TimeZone

@RequiresApi(Build.VERSION_CODES.N)
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SellChart(
    navController: NavHostController,
    receiptVM: ReceiptViewModel = hiltViewModel(),
    receiptItemVM: ReceiptItemViewModel = hiltViewModel(),
    productVM: ProductViewModel = hiltViewModel(),
    buyerVM: BuyerViewModel = hiltViewModel(),
    onBack: () -> Unit = { navController.popBackStack() }
) {

    val receiptItems by receiptItemVM.allReceiptItems.collectAsState()

    val yearSell by receiptItemVM.currentYearSalesSum.collectAsState()

    val monthSell by receiptItemVM.currentMonthSalesSum.collectAsState()

    val daySell by receiptItemVM.todaySalesSum.collectAsState()

    val products by productVM.products.collectAsState()
    val buyers by buyerVM.buyers.collectAsState()
    val receipts by receiptVM.receipts.collectAsState()

    val totalDebt = buyers.sumOf { it.buyerDebt }

    val persianDate = PersianDate()
    persianDate.updateToNow() // مطمئن شدن از به‌روز بودن زمان

    val currentMonthName = persianDate.monthName // خروجی: "خرداد"
    val currentYearName = persianDate.year // خروجی: "خرداد"
    val currentDayName = persianDate.dayOfMonth // خروجی: "خرداد"

    var showGuide by remember { mutableStateOf(false) }

    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    Row(
                        Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.Center
                    ) {
                        Text(
                            "مدیریت فروش"
                        )
                    }
                },
                navigationIcon = {
                    IconButton(
                        { onBack() }
                    ) {
                        Icon(
                            Icons.AutoMirrored.Filled.ArrowBack,
                            "ArrowBack",
                            modifier = Modifier.size(30.dp)
                        )
                    }
                },
                actions = {
                    IconButton(onClick = { showGuide = true }) {
                        Icon(
                            Icons.AutoMirrored.Filled.HelpOutline,
                            "راهنما",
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

        if (showGuide) {
            AppGuide.topicOf(AppGuide.CHART)?.let {
                GuideDialog(topic = it, onDismiss = { showGuide = false })
            }
        }

        Column(
            Modifier
                .fillMaxSize()
                .padding(padding)
                .verticalScroll(rememberScrollState())
        ) {
            val returnedItems = receiptItems.filter { it.returned }

            ManagedShape(
                "فروش امروز $currentDayName ماه",
                "فروش $currentMonthName ماه",
                "فروش سال $currentYearName",
                "تعداد مشتریان",
                "تعداد محصولات",
                "تعداد فاکتورها",
                "مانده کل مشتریان",
                daySell,
                monthSell,
                yearSell,
                "نفر",
                "قلم",
                "عدد",
                "${totalDebt.toString().toPriceFormat()} تومان",
                buyers.size,
                products.size,
                receipts.size,
                returnedDay   = returnedItems.filter { isToday(it.date) }.sumOf { it.totalPrice },
                returnedMonth = returnedItems.filter { isThisMonth(it.date) }.sumOf { it.totalPrice },
                returnedYear  = returnedItems.sumOf { it.totalPrice },
                countReturnedItems = returnedItems.size
            )

            Spacer(Modifier.height(8.dp))

            DailySalesCollapsibleCard(receiptItems)

            Spacer(Modifier.height(8.dp))

            Column(
                Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 6.dp)
            ) {

            UnifiedSalesProfitChart(receiptItems)
            }


            SalesDashboard(receiptItems)


        }
    }
}


/**
 * ═══════════════════════════════════════════════════════════════
 * نسخه‌ی پرمیوم ManagedShape — طراحی مدرن، واکنش‌گرا و چشم‌نواز
 * تمام رنگ‌ها از توکن‌های تم خوانده می‌شوند (پشتیبانی کامل از دارک مود)
 * ═══════════════════════════════════════════════════════════════
 */

// مدل داده — آیکن هم اضافه شد
//data class CardTabItem(
//    val id: Int,
//    val title: String,
//    val cardText: String,
//    val description: String,
//    val icon: ImageVector,
//    val isCurrency: Boolean = false   // برای فرمت‌بندی تومان
//)

/** رنگ ثابت مرجوعی در کل اپ */
private val ReturnAccent = Color(0xFFEF6C00)

// ═══════════════════════════════════════════════════════════
//  مدل تب
// ═══════════════════════════════════════════════════════════

data class CardTabItem(
    val id: Int,
    val title: String,
    val cardText: String,
    val description: String,
    val icon: ImageVector,
    val isPrice: Boolean = false,

    // ⭐ اطلاعات مرجوعی مرتبط با این تب
    val grossText: String? = null,      // فروش ناخالص
    val returnedText: String? = null,   // مبلغ مرجوعی
    val isReturnTab: Boolean = false
) {
    val hasReturnInfo: Boolean get() = returnedText != null
}

// ═══════════════════════════════════════════════════════════
//  کامپوننت اصلی
// ═══════════════════════════════════════════════════════════

@Composable
fun ManagedShape(
    titleSD: String,
    titleSM: String,
    titleSY: String,
    titleB: String,
    titleP: String,
    titleR: String,
    titleT: String,
    desSD: Long,
    desSM: Long,
    desY: Long,
    desB: String,
    desP: String,
    desR: String,
    desT: String,
    countB: Int,
    countP: Int,
    countR: Int,

    // ⭐ پارامترهای مرجوعی — همه اختیاری، کد فعلی نمی‌شکند
    returnedDay: Long = 0L,
    returnedMonth: Long = 0L,
    returnedYear: Long = 0L,
    countReturnedItems: Int = 0
) {
    val hasReturns = returnedDay != 0L || returnedMonth != 0L ||
            returnedYear != 0L || countReturnedItems > 0

    // ⭐ مقادیر خالص = ناخالص منهای مرجوعی
    val netDay = desSD - returnedDay
    val netMonth = desSM - returnedMonth
    val netYear = desY - returnedYear

    val allTabs = remember(
        titleSD, titleSM, titleSY, titleB, titleP, titleR, titleT,
        desSD, desSM, desY, desB, desP, desR, desT, countB, countP, countR,
        returnedDay, returnedMonth, returnedYear, countReturnedItems
    ) {
        buildList {
            add(
                CardTabItem(
                    id = 0,
                    title = titleSD,
                    cardText = "روزانه",
                    description = "${netDay.toString().toPriceFormat()} ت",
                    icon = Icons.Rounded.AttachMoney,
                    isPrice = true,
                    grossText = if (returnedDay != 0L)
                        "${desSD.toString().toPriceFormat()} ت" else null,
                    returnedText = if (returnedDay != 0L)
                        "${returnedDay.toString().toPriceFormat()} ت" else null
                )
            )
            add(
                CardTabItem(
                    id = 1,
                    title = titleSM,
                    cardText = "ماهانه",
                    description = "${netMonth.toString().toPriceFormat()} ت",
                    icon = Icons.Rounded.CalendarMonth,
                    isPrice = true,
                    grossText = if (returnedMonth != 0L)
                        "${desSM.toString().toPriceFormat()} ت" else null,
                    returnedText = if (returnedMonth != 0L)
                        "${returnedMonth.toString().toPriceFormat()} ت" else null
                )
            )
            add(
                CardTabItem(
                    id = 2,
                    title = titleSY,
                    cardText = "سالانه",
                    description = "${netYear.toString().toPriceFormat()} ت",
                    icon = Icons.Rounded.DateRange,
                    isPrice = true,
                    grossText = if (returnedYear != 0L)
                        "${desY.toString().toPriceFormat()} ت" else null,
                    returnedText = if (returnedYear != 0L)
                        "${returnedYear.toString().toPriceFormat()} ت" else null
                )
            )
            add(CardTabItem(3, titleP, "محصولات", "$countP", Icons.Rounded.Inventory2))
            add(CardTabItem(4, titleB, "مشتریان", "$countB", Icons.Rounded.Group))
            add(
                CardTabItem(
                    5, titleR, "فاکتورها", "$countR",
                    Icons.AutoMirrored.Rounded.ReceiptLong
                )
            )

            // ⭐ تب مرجوعی — فقط وقتی مرجوعی وجود دارد
            if (hasReturns) {
                add(
                    CardTabItem(
                        id = 6,
                        title = "مرجوعی این ماه",
                        cardText = "مرجوعی",
                        description = "${returnedMonth.toString().toPriceFormat()} ت",
                        icon = Icons.AutoMirrored.Rounded.KeyboardReturn,
                        isPrice = true,
                        isReturnTab = true
                    )
                )
            }

            add(
                CardTabItem(
                    if (hasReturns) 7 else 6, titleT, "مانده", desT,
                    Icons.Rounded.AccountBalanceWallet, true
                )
            )
        }
    }

    val topTabs = remember(allTabs) { allTabs.take(3) }
    val sideTabs = remember(allTabs) { allTabs.drop(3) }
    var selectedIndex by remember { mutableIntStateOf(0) }

    val colorScheme = MaterialTheme.colorScheme

    val selectedGradient = Brush.horizontalGradient(
        colors = listOf(
            colorScheme.primary,
            colorScheme.primary.copy(alpha = 0.85f)
        )
    )
    // ⭐ گرادیان نارنجی برای تب مرجوعی
    val returnGradient = Brush.horizontalGradient(
        colors = listOf(ReturnAccent, ReturnAccent.copy(alpha = 0.85f))
    )

    Card(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 8.dp, vertical = 8.dp),
        colors = CardDefaults.cardColors(containerColor = colorScheme.surface),
        elevation = CardDefaults.elevatedCardElevation(2.dp),
        shape = RoundedCornerShape(16.dp)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(IntrinsicSize.Min)
                .clip(MaterialTheme.shapes.large)
                .padding(horizontal = 6.dp, vertical = 6.dp)
        ) {
            // ═════════ تب‌های عمودی کناری ═════════
            Column(
                modifier = Modifier
                    .weight(0.32f)
                    .fillMaxHeight(),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                sideTabs.forEach { item ->
                    val isSelected = selectedIndex == item.id
                    val accent = if (item.isReturnTab) ReturnAccent else colorScheme.primary

                    Card(
                        onClick = { selectedIndex = item.id },
                        modifier = Modifier
                            .fillMaxWidth()
                            .weight(1f),
                        shape = RoundedCornerShape(12.dp),
                        colors = CardDefaults.cardColors(
                            containerColor = if (isSelected) Color.Transparent
                            else colorScheme.surface.copy(alpha = 0.4f)
                        ),
                        elevation = CardDefaults.cardElevation(defaultElevation = 0.dp),
                        border = BorderStroke(1.dp, accent)
                    ) {
                        Box(
                            modifier = Modifier
                                .fillMaxSize()
                                .clip(RoundedCornerShape(12.dp))
                                .then(
                                    if (isSelected) Modifier.background(
                                        if (item.isReturnTab) returnGradient else selectedGradient
                                    )
                                    else Modifier
                                )
                                .padding(horizontal = 8.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Icon(
                                    imageVector = item.icon,
                                    contentDescription = null,
                                    modifier = Modifier.size(18.dp),
                                    tint = if (isSelected) colorScheme.onPrimary
                                    else if (item.isReturnTab) ReturnAccent
                                    else colorScheme.onSurface.copy(alpha = 0.7f)
                                )
                                Text(
                                    text = item.cardText,
                                    style = MaterialTheme.typography.labelMedium,
                                    fontWeight = if (isSelected) FontWeight.ExtraBold
                                    else FontWeight.Medium,
                                    color = if (isSelected) colorScheme.onPrimary
                                    else if (item.isReturnTab) ReturnAccent
                                    else colorScheme.onSurface,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.width(6.dp))

            // ═════════ تب‌های بالایی + محتوا ═════════
            Column(
                modifier = Modifier
                    .weight(0.68f)
                    .fillMaxHeight()
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    topTabs.forEach { item ->
                        val isSelected = selectedIndex == item.id

                        Card(
                            onClick = { selectedIndex = item.id },
                            modifier = Modifier
                                .height(45.dp)
                                .weight(1f),
                            shape = RoundedCornerShape(12.dp),
                            colors = CardDefaults.cardColors(containerColor = Color.Transparent),
                            elevation = CardDefaults.cardElevation(defaultElevation = 0.dp),
                            border = BorderStroke(1.dp, colorScheme.primary)
                        ) {
                            Box(
                                modifier = Modifier
                                    .fillMaxSize()
                                    .clip(RoundedCornerShape(12.dp))
                                    .then(
                                        if (isSelected) Modifier.background(selectedGradient)
                                        else Modifier.background(
                                            colorScheme.surface.copy(alpha = 0.4f)
                                        )
                                    )
                                    .padding(horizontal = 8.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    Icon(
                                        imageVector = item.icon,
                                        contentDescription = null,
                                        modifier = Modifier.size(18.dp),
                                        tint = if (isSelected) colorScheme.onPrimary
                                        else colorScheme.onSurface.copy(alpha = 0.7f)
                                    )
                                    Text(
                                        text = item.cardText,
                                        style = MaterialTheme.typography.labelMedium,
                                        fontWeight = if (isSelected) FontWeight.Bold
                                        else FontWeight.Medium,
                                        color = if (isSelected) colorScheme.onPrimary
                                        else colorScheme.onSurface,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }

                                // ⭐ نقطه نارنجی: این دوره مرجوعی داشته
                                if (item.hasReturnInfo) {
                                    Box(
                                        modifier = Modifier
                                            .align(Alignment.TopEnd)
                                            .padding(4.dp)
                                            .size(7.dp)
                                            .clip(CircleShape)
                                            .background(ReturnAccent)
                                    )
                                }
                            }
                        }
                    }
                }

                Spacer(Modifier.height(6.dp))

                // ── کارت محتوای اصلی ──
                Card(
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f),
                    shape = RoundedCornerShape(18.dp),
                    colors = CardDefaults.cardColors(
                        containerColor = colorScheme.surface.copy(alpha = 0.5f)
                    ),
                    elevation = CardDefaults.cardElevation(defaultElevation = 0.dp),
                    border = BorderStroke(
                        1.dp,
                        if (allTabs.firstOrNull { it.id == selectedIndex }?.isReturnTab == true)
                            ReturnAccent else colorScheme.primary
                    )
                ) {
                    Crossfade(
                        targetState = selectedIndex,
                        animationSpec = spring(
                            dampingRatio = Spring.DampingRatioMediumBouncy,
                            stiffness = Spring.StiffnessLow
                        ),
                        label = "TabContent"
                    ) { targetIndex ->
                        val currentItem = allTabs.firstOrNull { it.id == targetIndex }
                        if (currentItem != null) {
                            val accent =
                                if (currentItem.isReturnTab) ReturnAccent else colorScheme.primary

                            Box(
                                modifier = Modifier
                                    .fillMaxSize()
                                    .padding(10.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                Column(
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                    verticalArrangement = Arrangement.spacedBy(3.dp)
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .size(38.dp)
                                            .clip(CircleShape)
                                            .background(accent.copy(alpha = 0.12f)),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Icon(
                                            imageVector = currentItem.icon,
                                            contentDescription = null,
                                            modifier = Modifier.size(21.dp),
                                            tint = accent
                                        )
                                    }

                                    Text(
                                        text = currentItem.title,
                                        style = MaterialTheme.typography.labelMedium,
                                        color = colorScheme.onSurface.copy(alpha = 0.7f),
                                        fontWeight = FontWeight.Medium,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )

                                    // مقدار اصلی
                                    Text(
                                        text = if (currentItem.isReturnTab)
                                            "- ${currentItem.description}"
                                        else currentItem.description,
                                        style = MaterialTheme.typography.headlineSmall,
                                        fontWeight = FontWeight.Black,
                                        color = accent,
                                        maxLines = 1,
                                        overflow = TextOverflow.Visible
                                    )

                                    // ⭐ تفکیک ناخالص / مرجوعی برای تب‌های فروش
                                    if (currentItem.hasReturnInfo) {
                                        Spacer(Modifier.height(3.dp))
                                        Row(
                                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            BreakdownChip(
                                                label = "ناخالص",
                                                value = currentItem.grossText ?: "-",
                                                color = colorScheme.onSurface.copy(alpha = 0.55f)
                                            )
                                            BreakdownChip(
                                                label = "مرجوعی",
                                                value = "-${currentItem.returnedText}",
                                                color = ReturnAccent
                                            )
                                        }
                                    }

                                    // ⭐ توضیح تب مرجوعی
                                    if (currentItem.isReturnTab) {
                                        Spacer(Modifier.height(3.dp))
                                        Text(
                                            text = if (countReturnedItems > 0)
                                                "$countReturnedItems قلم برگشت خورده"
                                            else "کالای برگشتی",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = ReturnAccent.copy(alpha = 0.8f),
                                            fontWeight = FontWeight.Bold
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

// ═══════════════════════════════════════════════════════════
//  چیپ تفکیک
// ═══════════════════════════════════════════════════════════

@Composable
private fun BreakdownChip(label: String, value: String, color: Color) {
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            fontSize = 9.sp,
            color = color.copy(alpha = 0.7f)
        )
        Text(
            text = value,
            style = MaterialTheme.typography.labelSmall,
            fontSize = 10.sp,
            fontWeight = FontWeight.Bold,
            color = color,
            maxLines = 1
        )
    }
}




//@Composable
//fun ManagedShape(
//    titleSD: String,
//    titleSM: String,
//    titleSY: String,
//    titleB: String,
//    titleP: String,
//    titleR: String,
//    titleT: String,
//    desSD: Long,
//    desSM: Long,
//    desY: Long,
//    desB: String,
//    desP: String,
//    desR: String,
//    desT: String,
//    countB: Int,
//    countP: Int,
//    countR: Int,
//    modifier: Modifier = Modifier
//) {
//    // 🔒 منطق کامپوننت و کلیدهای ریممبر دقیقاً دست‌نخورده حفظ شده‌اند
//    val allTabs = remember(
//        titleSD, titleSM, titleSY, titleB, titleP, titleR, titleT,
//        desSD, desSM, desY, desB, desP, desR, desT, countB, countP, countR
//    ) {
//        listOf(
//            CardTabItem(0, titleSD, "روزانه", "${desSD.toString().toPriceFormat()} تومان"),
//            CardTabItem(1, titleSM, "ماهانه", "${desSM.toString().toPriceFormat()} تومان"),
//            CardTabItem(2, titleSY, "سالانه", "${desY.toString().toPriceFormat()} تومان"),
//            CardTabItem(3, titleP, "محصولات", "$desP $countP"),
//            CardTabItem(4, titleB, "مشتریان", "$desB $countB"),
//            CardTabItem(5, titleR, "فاکتورها", "$desR $countR"),
//            CardTabItem(6, titleT, "مانده", desT),
//        )
//    }
//
//    val topTabs = remember(allTabs) { allTabs.subList(0, 3) }
//    val sideTabs = remember(allTabs) { allTabs.subList(3, 7) }
//
//    var selectedIndex by remember { mutableIntStateOf(0) }
//
//    // استفاده از IntrinsicSize.Min ارتفاع کل ردیف را هم‌قدِ بلندترین فرزند (کارت اصلی) می‌کند
//    Row(
//        modifier = modifier
//            .fillMaxWidth()
//            .height(IntrinsicSize.Min)
//            .padding(horizontal = 8.dp, vertical = 8.dp)
//    ) {
//        // 🔹 بخش اول: تب‌های عمودی کناری
//        Column(
//            modifier = Modifier
//                .weight(0.3f)
//                .fillMaxHeight(),
//            verticalArrangement = Arrangement.SpaceBetween// هماهنگ با توکن‌های فاصله‌گذاری
//        ) {
//            sideTabs.forEach { item ->
//                val isSelected = selectedIndex == item.id
//
//                Card(
//                    onClick = { selectedIndex = item.id },
//                    modifier = Modifier
//                        .fillMaxWidth()
//                        .weight(1f)
//                        .padding(vertical = 5.dp),
//                    shape = MaterialTheme.shapes.medium, // استفاده از توکن اَشکال متریال ۳
//                    colors = CardDefaults.cardColors(
//                        containerColor = if (isSelected) MaterialTheme.colorScheme.primaryContainer
//                        else Color.White
//                    ),
//                    elevation = CardDefaults.cardElevation(
//                        defaultElevation = if (isSelected) 5.dp else 3.dp
//                    )
//                ) {
//                    Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
//                        Text(
//                            text = item.cardText,
//                            style = MaterialTheme.typography.labelLarge, // سایز داینامیک متریال
//                            fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Normal,
//                            color = if (isSelected) MaterialTheme.colorScheme.primary
//                            else MaterialTheme.colorScheme.onSurfaceVariant
//                        )
//                    }
//                }
//            }
//        }
//
//        // یک فاصله مینی‌مال ساختاری بین دو بخش اصلی
//        Spacer(modifier = Modifier.weight(0.02f))
//
//        // 🔹 بخش دوم: تب‌های بالایی افقی + باکس محتوای داینامیک
//        Column(
//            modifier = Modifier
//                .weight(0.68f)
//                .fillMaxSize()
//        ) {
//            // ردیف تب‌های افقی (روزانه، ماهانه، سالانه)
//            Row(
//                modifier = Modifier
//                    .fillMaxWidth(),
//                horizontalArrangement = Arrangement.SpaceBetween
//            ) {
//                topTabs.forEach { item ->
//                    val isSelected = selectedIndex == item.id
//                    Card(
//                        onClick = { selectedIndex = item.id },
//                        modifier = Modifier
//                            .weight(1f)
//                            .padding(5.dp),
//                        shape = MaterialTheme.shapes.medium,
//                        colors = CardDefaults.cardColors(
//                            containerColor = if (isSelected) MaterialTheme.colorScheme.primaryContainer
//                            else Color.White
//                        ),
//                        elevation = CardDefaults.cardElevation(
//                            defaultElevation = if (isSelected) 5.dp else 3.dp
//                        )                    ) {
//                        Box(
//                            Modifier
//                                .fillMaxWidth()
//                                .padding(5.dp),
//                            contentAlignment = Alignment.Center
//                        ) {
//                            Text(
//                                text = item.cardText,
//                                style = MaterialTheme.typography.labelLarge,
//                                fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Normal,
//                                color = if (isSelected) MaterialTheme.colorScheme.primary
//                                else MaterialTheme.colorScheme.onSurfaceVariant
//                            )
//                        }
//                    }
//                }
//            }
//
//            Spacer(Modifier.padding(5.dp))
//
//            // باکس لایه‌بندی شده و اصلی نمایش داده‌ها (تغییر به لایه پرمیوم SurfaceContainerHigh)
//            Card(
//                modifier = Modifier
//                    .fillMaxWidth()
//                    .weight(1f),
//                shape = MaterialTheme.shapes.large,
//                colors = CardDefaults.cardColors(
//                    containerColor = Color.White
//                ),
//                elevation = CardDefaults.elevatedCardElevation(4.dp)
//            ) {
//                Crossfade(
//                    targetState = selectedIndex,
//                    animationSpec = tween(durationMillis = 200),
//                    label = "TabContentTransition"
//                ) { targetIndex ->
//                    val currentItem = allTabs.firstOrNull { it.id == targetIndex }
//                    if (currentItem != null) {
//                        Column(
//                            modifier = Modifier
//                                .fillMaxSize()
//                                .padding(10.dp),
//                            verticalArrangement = Arrangement.Center,
//                            horizontalAlignment = Alignment.CenterHorizontally
//                        ) {
//                            // عنوان داده (کم‌رنگ‌تر و مینی‌مال)
//                            Text(
//                                text = currentItem.title,
//                                style = MaterialTheme.typography.titleMedium,
//                                color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.8f),
//                                fontWeight = FontWeight.Medium
//                            )
//
//                            Spacer(Modifier.padding(5.dp))
//
//                            // مقدار اصلی عددی/متنی (کاملاً بولد، بزرگ و با رنگ برند اصلی)
//                            Text(
//                                text = currentItem.description,
//                                style = MaterialTheme.typography.titleMedium, // نمایش خیره‌کننده مقاصد مالی و آمار
//                                fontWeight = FontWeight.Black,
//                                color = MaterialTheme.colorScheme.primary
//                            )
//                        }
//                    }
//                }
//            }
//        }
//    }
//}


@Composable
fun SalesDashboard(allReceiptItems: List<ReceiptItem>) {
    var selectedDate by remember { mutableStateOf(Calendar.getInstance()) }
    val (currentJy, currentJm) = getJalaliYearMonth(selectedDate)

    // ۱. 🔹 فیلتر دیتای کل سال جاری (مخصوص چارت سالانه شما)
    val yearlyItems = remember(currentJy, allReceiptItems) {
        val yearlyPattern = "$currentJy/"
        allReceiptItems.filter { it.date.startsWith(yearlyPattern) }
    }

    // ۲. فیلتر دیتای ماه جاری (مخصوص چارت‌های ماهانه خودت)
    val filteredMonthlyItems = remember(selectedDate, allReceiptItems) {
        val monthPattern = "$currentJy/$currentJm/"
        allReceiptItems.filter { it.date.startsWith(monthPattern) }
    }

    Column(
        modifier = Modifier
            .fillMaxWidth() // برای جلوگیری از اسکرول نخوردن چارت‌ها روی صفحه‌های کوچک
    ) {
        // هدر جابه‌جایی بین ماه‌ها و سال‌ها
        MonthNavigationHeader(
            currentDate = selectedDate,
            onPrevious = {
                selectedDate = (selectedDate.clone() as Calendar).apply { add(Calendar.MONTH, -1) }
            },
            onNext = {
                selectedDate = (selectedDate.clone() as Calendar).apply { add(Calendar.MONTH, 1) }
            }
        )


        Text(
            text = "وضعیت فروش ماه جاری ($currentJm / $currentJy)",
            modifier = Modifier.padding(horizontal = 16.dp),
            style = MaterialTheme.typography.titleSmall,
            fontWeight = FontWeight.Bold
        )

        if (filteredMonthlyItems.isEmpty()) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(200.dp),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    "در این ماه فروشی ثبت نشده است.",
                    color = MaterialTheme.colorScheme.onSurface,
                    style = MaterialTheme.typography.bodyMedium
                )
            }
        } else {
            UnifiedMonthlySalesProfitChart(filteredMonthlyItems)
        }


        Spacer(modifier = Modifier.height(16.dp))
        HorizontalDivider(color = Color.LightGray.copy(alpha = 0.3f), thickness = 1.dp)
        Spacer(modifier = Modifier.height(16.dp))
        // -----------------------------------------------------------------
        // بخش اول: چارت سالانه (دیتای کل سال جاری را بدون وابستگی به ماه نشان می‌دهد)
        // -----------------------------------------------------------------
        UnifiedAnnualColumnChart(yearlyItems)
        // -----------------------------------------------------------------
        // بخش دوم: دیتای ماهانه (بر اساس ماه انتخاب شده تغییر می‌کند)
        // -----------------------------------------------------------------

    }
}



@Composable
fun MonthNavigationHeader(
    currentDate: Calendar,
    onPrevious: () -> Unit,
    onNext: () -> Unit
) {
    val (jy, jm) = getJalaliYearMonth(currentDate)
    val monthName = getJalaliMonthName(jm)

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(16.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        IconButton(onClick = onPrevious) { Icon(Icons.AutoMirrored.Filled.ArrowBack, "ماه قبل") }

        Text(
            text = "$monthName $jy",
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.Bold
        )

        IconButton(onClick = onNext) { Icon(Icons.AutoMirrored.Filled.ArrowForward, "ماه بعد") }
    }
}

// تبدیل ایندکس ماه به نام فارسی
fun getJalaliMonthName(monthIndex: Int): String {
    val names = listOf(
        "فروردین",
        "اردیبهشت",
        "خرداد",
        "تیر",
        "مرداد",
        "شهریور",
        "مهر",
        "آبان",
        "آذر",
        "دی",
        "بهمن",
        "اسفند"
    )
    return names.getOrNull(monthIndex - 1) ?: ""
}

// محاسبه سال و ماه شمسی از یک شیء Calendar
fun getJalaliYearMonth(cal: Calendar): Pair<Int, Int> {
    val (jy, jm, _) = gregorianToJalali(
        cal.get(Calendar.YEAR),
        cal.get(Calendar.MONTH) + 1,
        cal.get(Calendar.DAY_OF_MONTH)
    )
    return Pair(jy, jm)
}

// تابع هسته تبدیل (بدون هیچ تغییری)
fun gregorianToJalali(gy: Int, gm: Int, gd: Int): Triple<Int, Int, Int> {
    var gDayNo = 365 * (gy - 1600) + (gy - 1597) / 4 - (gy - 1501) / 100 + (gy - 1301) / 400
    val gDaysInMonth = intArrayOf(31, 28, 31, 30, 31, 30, 31, 31, 30, 31, 30, 31)
    if (gy % 4 == 0 && (gy % 100 != 0 || gy % 400 == 0)) gDaysInMonth[1] = 29
    for (i in 0 until gm - 1) gDayNo += gDaysInMonth[i]
    gDayNo += gd - 1

    var jDayNo = gDayNo - 79
    val jNp = jDayNo / 12053
    jDayNo %= 12053
    var jy = 979 + 33 * jNp + 4 * (jDayNo / 1461)
    jDayNo %= 1461
    if (jDayNo >= 366) {
        jy += (jDayNo - 1) / 365; jDayNo = (jDayNo - 1) % 365
    }

    var jm = 0
    for (i in 0..11) {
        val days = if (i < 6) 31 else if (i < 11) 30 else 29
        if (jDayNo < days) {
            jm = i + 1; break
        }
        jDayNo -= days
    }
    val jd = jDayNo + 1
    return Triple(jy, jm, jd)
}






/**
 * ابزار تاریخ شمسی — بدون وابستگی به java.time
 * روی minSdk 24 (و حتی پایین‌تر) کار می‌کند و نیازی به @RequiresApi ندارد.
 *
 * الگوریتم تبدیل: Jalaali (بر پایه محاسبات خیامی) — بدون کتابخانه خارجی.
 */

// ═══════════════════════════════════════════════════════════
//  هستهٔ تبدیل تقویم (پیاده‌سازی خالص)
// ═══════════════════════════════════════════════════════════

private val JALALI_BREAKS = intArrayOf(
    -61, 9, 38, 199, 426, 686, 756, 818, 1111, 1181, 1210,
    1635, 2060, 2097, 2192, 2262, 2324, 2394, 2456, 3178
)

/** تقسیم صحیح با گرد شدن به سمت صفر (رفتار C/Kotlin) */
private fun divi(a: Int, b: Int): Int = a / b

private fun modi(a: Int, b: Int): Int = a % b

private data class JalaliCal(val leap: Int, val gy: Int, val march: Int)

private fun jalaliCal(jy: Int): JalaliCal {
    val bl = JALALI_BREAKS.size
    val gy = jy + 621
    var leapJ = -14
    var jp = JALALI_BREAKS[0]
    var jump = 0

    for (i in 1 until bl) {
        val jm = JALALI_BREAKS[i]
        jump = jm - jp
        if (jy < jm) break
        leapJ += divi(jump, 33) * 8 + divi(modi(jump, 33), 4)
        jp = jm
    }

    var n = jy - jp
    leapJ += divi(n, 33) * 8 + divi(modi(n, 33) + 3, 4)
    if (modi(jump, 33) == 4 && jump - n == 4) leapJ += 1

    val leapG = divi(gy, 4) - divi((divi(gy, 100) + 1) * 3, 4) - 150
    val march = 20 + leapJ - leapG

    if (jump - n < 6) n = n - jump + divi(jump + 4, 33) * 33
    var leap = modi(modi(n + 1, 33) - 1, 4)
    if (leap == -1) leap = 4

    return JalaliCal(leap, gy, march)
}

/** میلادی → شماره روز مطلق (JDN) */
private fun gregorianToJdn(gy: Int, gm: Int, gd: Int): Int {
    var d = divi((gy + divi(gm - 8, 6) + 100100) * 1461, 4) +
            divi(153 * modi(gm + 9, 12) + 2, 5) + gd - 34840408
    d -= divi(divi(gy + 100100 + divi(gm - 8, 6), 100) * 3, 4) - 752
    return d
}

/** JDN → میلادی */
private fun jdnToGregorian(jdn: Int): Triple<Int, Int, Int> {
    var j = 4 * jdn + 139361631
    j += divi(divi(4 * jdn + 183187720, 146097) * 3, 4) * 4 - 3908
    val i = divi(modi(j, 1461), 4) * 5 + 308
    val gd = divi(modi(i, 153), 5) + 1
    val gm = modi(divi(i, 153), 12) + 1
    val gy = divi(j, 1461) - 100100 + divi(8 - gm, 6)
    return Triple(gy, gm, gd)
}

/** JDN → شمسی */
private fun jdnToJalali(jdn: Int): Triple<Int, Int, Int> {
    val gy = jdnToGregorian(jdn).first
    var jy = gy - 621
    val cal = jalaliCal(jy)
    val jdn1f = gregorianToJdn(gy, 3, cal.march)
    var k = jdn - jdn1f

    if (k >= 0) {
        if (k <= 185) return Triple(jy, 1 + divi(k, 31), modi(k, 31) + 1)
        k -= 186
    } else {
        jy -= 1
        k += 179
        if (cal.leap == 1) k += 1
    }
    return Triple(jy, 7 + divi(k, 30), modi(k, 30) + 1)
}

/** شمسی → JDN */
private fun jalaliToJdn(jy: Int, jm: Int, jd: Int): Int {
    val cal = jalaliCal(jy)
    return gregorianToJdn(cal.gy, 3, cal.march) +
            (jm - 1) * 31 - divi(jm, 7) * (jm - 7) + jd - 1
}

// ═══════════════════════════════════════════════════════════
//  API عمومی
// ═══════════════════════════════════════════════════════════

private fun tehranCalendar(): Calendar =
    GregorianCalendar(TimeZone.getTimeZone("Asia/Tehran"))

/** تاریخ امروز به شمسی — "1405/05/04" */
fun shamsiToday(): String {
    val c = tehranCalendar()
    val jdn = gregorianToJdn(
        c.get(Calendar.YEAR),
        c.get(Calendar.MONTH) + 1,
        c.get(Calendar.DAY_OF_MONTH)
    )
    val (jy, jm, jd) = jdnToJalali(jdn)
    return String.format(Locale.US, "%04d/%02d/%02d", jy, jm, jd)
}

/** سال جاری شمسی — "1405" */
fun shamsiCurrentYear(): String = shamsiToday().substringBefore('/')

/** ماه جاری شمسی — "1405/05" */
fun shamsiCurrentMonth(): String = shamsiToday().substringBeforeLast('/')

/**
 * نرمال‌سازی تاریخ دیتابیس به فرمت یکدست yyyy/MM/dd
 * "1405/2/1" یا "1405-2-1" یا "1405/02/01 14:30:00"  →  "1405/02/01"
 */
fun normalizeShamsi(raw: String?): String {
    if (raw.isNullOrBlank()) return ""
    val dateOnly = raw.trim().substringBefore(' ')
    val parts = dateOnly.split('/', '-', '.')
    if (parts.size < 3) return dateOnly
    val y = parts[0].trim().padStart(4, '0')
    val m = parts[1].trim().padStart(2, '0')
    val d = parts[2].trim().padStart(2, '0')
    return "$y/$m/$d"
}

// ─────────── توابع بررسی بازه ───────────

/** آیا این تاریخ مربوط به امروز است؟ */
fun isToday(date: String?): Boolean =
    normalizeShamsi(date) == shamsiToday()

/** آیا این تاریخ در ماه جاری است؟ */
fun isThisMonth(date: String?): Boolean {
    val d = normalizeShamsi(date)
    if (d.length < 7) return false
    return d.substring(0, 7) == shamsiCurrentMonth()
}

/** آیا این تاریخ در سال جاری است؟ */
fun isThisYear(date: String?): Boolean {
    val d = normalizeShamsi(date)
    if (d.length < 4) return false
    return d.substring(0, 4) == shamsiCurrentYear()
}

// ─────────── کمکی‌های تقویمی برای چارت‌ها ───────────

/** ایندکس روز هفته: شنبه=0 ... جمعه=6 */
fun shamsiWeekdayIndex(shamsiDate: String): Int {
    val p = normalizeShamsi(shamsiDate).split('/')
    if (p.size < 3) return 0
    val jy = p[0].toIntOrNull() ?: return 0
    val jm = p[1].toIntOrNull() ?: return 0
    val jd = p[2].toIntOrNull() ?: return 0
    return modi(jalaliToJdn(jy, jm, jd) + 2, 7)
}

/** ایندکس روز هفتهٔ امروز (شنبه=0) */
fun shamsiTodayWeekdayIndex(): Int = shamsiWeekdayIndex(shamsiToday())

/** جابه‌جایی روز روی تاریخ شمسی — offset می‌تواند منفی باشد */
fun shamsiAddDays(shamsiDate: String, offset: Int): String {
    val p = normalizeShamsi(shamsiDate).split('/')
    if (p.size < 3) return shamsiDate
    val jy = p[0].toIntOrNull() ?: return shamsiDate
    val jm = p[1].toIntOrNull() ?: return shamsiDate
    val jd = p[2].toIntOrNull() ?: return shamsiDate
    val (ny, nm, nd) = jdnToJalali(jalaliToJdn(jy, jm, jd) + offset)
    return String.format(Locale.US, "%04d/%02d/%02d", ny, nm, nd)
}

/** آیا سال شمسی کبیسه است؟ */
fun isShamsiLeapYear(jy: Int): Boolean = jalaliCal(jy).leap == 1

/** شمارهٔ هفته در سال شمسی (۱ تا ۵۳) */
fun shamsiWeekOfYear(shamsiDate: String): Int {
    val p = normalizeShamsi(shamsiDate).split('/')
    if (p.size < 3) return 1
    val jy = p[0].toIntOrNull() ?: return 1
    val jm = p[1].toIntOrNull() ?: return 1
    val jd = p[2].toIntOrNull() ?: return 1

    val daysInMonths = intArrayOf(31, 31, 31, 31, 31, 31, 30, 30, 30, 30, 30, 29)
    var dayOfYear = jd
    for (i in 0 until (jm - 1)) dayOfYear += daysInMonths[i]

    val firstWeekday = modi(jalaliToJdn(jy, 1, 1) + 2, 7)
    return (((dayOfYear + firstWeekday - 1) / 7) + 1).coerceIn(1, 53)
}

// ─────────── نام روز هفته ───────────

/** نام انگلیسی روزهای هفته — ایندکس شنبه=0 */
private val WEEKDAY_KEYS = arrayOf(
    "Saturday", "Sunday", "Monday", "Tuesday", "Wednesday", "Thursday", "Friday"
)

/** نام فارسی روزهای هفته — ایندکس شنبه=0 */
private val WEEKDAY_FA = arrayOf(
    "شنبه", "یکشنبه", "دوشنبه", "سه‌شنبه", "چهارشنبه", "پنجشنبه", "جمعه"
)

/**
 * نام انگلیسی روز هفته از تاریخ شمسی — جایگزین getDayOfWeekFromPersian
 * بدون java.time، پس نیازی به @RequiresApi ندارد.
 */
fun shamsiWeekdayKey(shamsiDate: String?): String {
    val d = normalizeShamsi(shamsiDate)
    if (d.length < 10) return ""
    return WEEKDAY_KEYS[shamsiWeekdayIndex(d)]
}

/** نام فارسی روز هفته از تاریخ شمسی */
fun shamsiWeekdayNameFa(shamsiDate: String?): String {
    val d = normalizeShamsi(shamsiDate)
    if (d.length < 10) return ""
    return WEEKDAY_FA[shamsiWeekdayIndex(d)]
}

// ═══════════════════════════════════════════════════════════
//  ⭐ آمار آمادهٔ مرجوعی — یک پاس روی لیست
// ═══════════════════════════════════════════════════════════

data class ReturnStats(
    val returnedDay: Long,
    val returnedMonth: Long,
    val returnedYear: Long,
    val countReturnedItems: Int,

    /** ناخالص (فروش + مرجوعی) — همان چیزی که ManagedShape می‌خواهد */
    val grossDay: Long,
    val grossMonth: Long,
    val grossYear: Long
)

/**
 * همهٔ اعداد لازم برای ManagedShape را در یک پیمایش حساب می‌کند.
 */
fun buildReturnStats(items: List<ReceiptItem>): ReturnStats {
    val today = shamsiToday()
    val thisMonth = today.substring(0, 7)
    val thisYear = today.substring(0, 4)

    var rDay = 0L; var rMonth = 0L; var rYear = 0L; var rCount = 0
    var gDay = 0L; var gMonth = 0L; var gYear = 0L

    items.forEach { item ->
        val d = normalizeShamsi(item.date)
        if (d.length < 7 || !d.startsWith(thisYear)) return@forEach

        val inMonth = d.startsWith(thisMonth)
        val inDay = d == today

        if (item.returned) {
            rYear += item.totalPrice
            rCount++
            if (inMonth) rMonth += item.totalPrice
            if (inDay) rDay += item.totalPrice
        } else {
            gYear += item.totalPrice
            if (inMonth) gMonth += item.totalPrice
            if (inDay) gDay += item.totalPrice
        }
    }

    return ReturnStats(
        returnedDay = rDay,
        returnedMonth = rMonth,
        returnedYear = rYear,
        countReturnedItems = rCount,
        grossDay = gDay + rDay,
        grossMonth = gMonth + rMonth,
        grossYear = gYear + rYear
    )
}
