package com.example.arioonefactor.ui.screans

import com.example.arioonefactor.ui.components.SowdaCard
import com.example.arioonefactor.ui.components.SowdaExtendedFloatingActionButton
import com.example.arioonefactor.ui.components.SowdaIconButton
import com.example.arioonefactor.ui.components.SowdaOutlinedTextField
import com.example.arioonefactor.ui.components.SowdaSurface
import com.example.arioonefactor.ui.components.SowdaTopAppBar

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.ReceiptLong
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Clear
import androidx.compose.material.icons.filled.PostAdd
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ElevatedCard
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExtendedFloatingActionButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.navigation.NavHostController
import com.example.arioonefactor.navigation.Screens
import com.example.arioonefactor.utils.DateHeader
import com.example.arioonefactor.utils.ModernBottomAppBar
import com.example.arioonefactor.utils.toPriceFormat
import com.example.arioonefactor.viewModel.ReceiptViewModel

// رنگ ثابت بستانکار — هماهنگ با بقیهٔ اپ (ProfitGreen)
private val CreditGreen = Color(0xFF2E7D32)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun Receipts(
    navController: NavHostController,
    viewModel: ReceiptViewModel = hiltViewModel(),
    onBake: () -> Unit = { navController.popBackStack() }
) {
    Scaffold(
        topBar = {
            SowdaTopAppBar(
                title = { Text("فاکتورها", fontWeight = FontWeight.Bold) },
                navigationIcon = {
                    SowdaIconButton(onClick = { onBake() }) {
                        Icon(
                            Icons.AutoMirrored.Filled.ArrowBack,
                            "Back",
                            modifier = Modifier.size(28.dp)
                        )
                    }
                },
                actions = {
                    Box(
                        modifier = Modifier
                            .padding(end = 8.dp)
                            .size(36.dp)
                            .clip(RoundedCornerShape(11.dp))
                            .background(MaterialTheme.colorScheme.primary.copy(alpha = 0.12f)),
                        contentAlignment = Alignment.Center
                    ) {
                        SowdaIconButton(
                            onClick = { navController.navigate(Screens.CreateInvoice.rout) }
                        ) {
                            Icon(
                                Icons.Default.PostAdd,
                                "AddReceipt",
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(20.dp)
                            )
                        }
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.background
                )
            )
        }
        // 👈 floatingActionButton از اینجا حذف شد تا در Box اصلی با معماری درست قرار بگیرد
    ) { padding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
        ) {
            // ================= 1. محتوای اصلی صفحه =================
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(horizontal = 16.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                ReceiptScreenContent(viewModel = viewModel, navController = navController)
            }

            // ================= 2. دکمه شناور (FAB) افزودن فاکتور =================
            SowdaExtendedFloatingActionButton(
                onClick = { navController.navigate(Screens.CreateInvoice.rout) },
                modifier = Modifier
                    .align(Alignment.BottomEnd)
                    .padding(bottom = 112.dp, end = 16.dp), // قرارگیری دقیق بالای نوار پایین
                containerColor = MaterialTheme.colorScheme.primary,
                contentColor = MaterialTheme.colorScheme.onPrimary,
                shape = RoundedCornerShape(16.dp),
                icon = { Icon(Icons.Default.Add, "Add") },
                text = { Text("افزودن فاکتور", fontWeight = FontWeight.Bold) }
            )

            // ================= 3. نوار پایین (Bottom Bar) =================
            Box(
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .padding(horizontal = 15.dp)
            ) {
                ModernBottomAppBar(navController = navController)
            }
        }
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
fun ReceiptScreenContent(
    viewModel: ReceiptViewModel,
    navController: NavHostController
) {
    val receipts by viewModel.receipts.collectAsState(initial = emptyList())

    // استیت‌ها
    var isScreenReady by remember { mutableStateOf(false) }
    var search by remember { mutableStateOf("") }
    var select by remember { mutableStateOf("All") }

    LaunchedEffect(Unit) {
        kotlinx.coroutines.delay(100)
        isScreenReady = true
    }

    val days = listOf(
        "All" to "همه", "Saturday" to "شنبه", "Sunday" to "یکشنبه",
        "Monday" to "دوشنبه", "Tuesday" to "سه‌شنبه", "Wednesday" to "چهارشنبه",
        "Thursday" to "پنجشنبه", "Friday" to "جمعه"
    )

    // 🔥 بهینه‌سازی پرفورمنس: یک بار فیلتر، هم برای شمارش هم برای گروه‌بندی
    val groupedReceipts = remember(receipts, search, select) {
        val searchFiltered = if (search.isBlank()) {
            receipts
        } else {
            receipts.filter {
                it.buyerName.contains(search, ignoreCase = true) ||
                        it.recNum.contains(search, ignoreCase = true)
            }
        }

        val dayFiltered = if (select == "All") {
            searchFiltered
        } else {
            searchFiltered.filter { shamsiWeekdayKey(it.date) == select }
        }

        // اول لیست رو معکوس می‌کنیم که جدیدترین‌ها بالا باشن، بعد بر اساس تاریخ گروه‌بندی می‌کنیم
        dayFiltered.reversed().groupBy { it.date }
    }

    // محاسبه تعداد کل فاکتورهای فیلتر شده برای نمایش در هدر
    val totalReceiptsCount = remember(groupedReceipts) {
        groupedReceipts.values.sumOf { it.size }
    }

    Spacer(Modifier.height(2.dp))

    // --- بخش نوار جستجو ---
    SowdaOutlinedTextField(
        value = search,
        onValueChange = { search = it },
        placeholder = {
            Text(
                "جستجو با نام مشتری یا شماره فاکتور...",
                color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.5f)
            )
        },
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(16.dp),
        leadingIcon = {
            Icon(
                Icons.Default.Search,
                "Search",
                tint = MaterialTheme.colorScheme.primary,
                modifier = Modifier.size(20.dp)
            )
        },
        trailingIcon = {
            if (search.isNotEmpty()) {
                SowdaIconButton(onClick = { search = "" }) {
                    Icon(
                        Icons.Default.Clear,
                        "Clear",
                        tint = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.6f),
                        modifier = Modifier.size(20.dp)
                    )
                }
            }
        },
        colors = OutlinedTextFieldDefaults.colors(
            focusedBorderColor = MaterialTheme.colorScheme.primary,
            unfocusedBorderColor = MaterialTheme.colorScheme.primary.copy(alpha = 0.4f)
        ),
        singleLine = true
    )

    // --- بخش فیلتر روزهای هفته ---
    LazyRow(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        items(days) { (id, label) ->
            val isSelected = select == id
            SowdaSurface(
                onClick = { select = id },
                shape = RoundedCornerShape(14.dp),
                color = if (isSelected)
                    MaterialTheme.colorScheme.primary.copy(alpha = 0.12f)
                else Color.Transparent,
                border = BorderStroke(
                    width = 1.dp,
                    color = if (isSelected)
                        MaterialTheme.colorScheme.primary
                    else MaterialTheme.colorScheme.onSurface.copy(alpha = 0.15f)
                )
            ) {
                Text(
                    text = label,
                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 9.dp),
                    textAlign = TextAlign.Center,
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = if (isSelected) FontWeight.ExtraBold else FontWeight.Medium,
                    color = if (isSelected) MaterialTheme.colorScheme.primary
                    else MaterialTheme.colorScheme.onSurface.copy(alpha = 0.7f)
                )
            }
        }
    }

    // --- هدر و تعداد ---
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(start = 6.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Text(
            text = "فاکتورهای اخیر",
            style = MaterialTheme.typography.labelLarge,
            fontWeight = FontWeight.Bold,
            color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.55f)
        )
        Text(
            text = "$totalReceiptsCount",
            style = MaterialTheme.typography.labelLarge,
            fontWeight = FontWeight.Bold,
            color = MaterialTheme.colorScheme.primary,
            modifier = Modifier
                .background(
                    MaterialTheme.colorScheme.primary.copy(alpha = 0.12f),
                    RoundedCornerShape(8.dp)
                )
                .padding(horizontal = 10.dp, vertical = 3.dp)
        )
    }

    // --- لیست فاکتورها ---
    if (!isScreenReady) {
        Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.TopCenter) {
            CircularProgressIndicator(
                modifier = Modifier.padding(top = 50.dp),
                color = MaterialTheme.colorScheme.primary
            )
        }
    } else if (groupedReceipts.isEmpty()) {
        EmptyReceiptsState(isFiltered = search.isNotBlank() || select != "All")
    } else {
        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(bottom = 112.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            // حلقه روی گروه‌های تاریخی
            groupedReceipts.forEach { (date, receiptsForDate) ->

                // 1. هدر تاریخ (Sticky Header)
                stickyHeader {
                    DateHeader(date = date)
                }

                // 2. آیتم‌های مربوط به اون تاریخ
                items(
                    items = receiptsForDate,
                    key = { it.id }
                ) { receipt ->
                    ReceiptCard(
                        navController = navController,
                        id = receipt.id,
                        buyer = receipt.buyerName,
                        count = receipt.recNum,
                        receiptAmount = receipt.finalAmount,
                        date = receipt.date
                    )
                }
            }
        }
    }
}

/* ══════════════════════════════════════════════════════════════
 *  حالت خالی
 * ══════════════════════════════════════════════════════════════ */

@Composable
private fun EmptyReceiptsState(isFiltered: Boolean) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(top = 50.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Box(
            modifier = Modifier
                .size(56.dp)
                .clip(RoundedCornerShape(18.dp))
                .background(MaterialTheme.colorScheme.primary.copy(alpha = 0.12f)),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                if (isFiltered) Icons.Default.Search
                else Icons.AutoMirrored.Filled.ReceiptLong,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.primary,
                modifier = Modifier.size(28.dp)
            )
        }
        Spacer(Modifier.height(16.dp))
        Text(
            if (isFiltered) "فاکتوری پیدا نشد" else "هنوز فاکتوری ثبت نشده",
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.Bold,
            color = MaterialTheme.colorScheme.onSurface
        )
        Spacer(Modifier.height(8.dp))
        Text(
            if (isFiltered) "فیلتر روز یا عبارت جستجو را تغییر دهید"
            else "با دکمهٔ پایین اولین فاکتور را صادر کنید",
            style = MaterialTheme.typography.bodyMedium,
            textAlign = TextAlign.Center,
            color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.7f)
        )
    }
}

/* ══════════════════════════════════════════════════════════════
 *  کارت فاکتور
 * ══════════════════════════════════════════════════════════════ */

@Composable
fun ReceiptCard(
    navController: NavHostController,
    id: Int,
    buyer: String,
    count: String,
    receiptAmount: Long,
    date: String
) {
    // تعیین منطق وضعیت مالی
    val isSettled = receiptAmount == 0L
    val isDebtor = receiptAmount > 0L

    val statusColor = when {
        isSettled -> MaterialTheme.colorScheme.primary
        isDebtor -> MaterialTheme.colorScheme.error // قرمز استاندارد متریال
        else -> CreditGreen // سبز استاندارد
    }

    SowdaCard(
        onClick = { navController.navigate("${Screens.ReceiptPreview.rout}/$id") },
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(20.dp),
        elevation = CardDefaults.elevatedCardElevation(defaultElevation = 2.dp),
        colors = CardDefaults.elevatedCardColors(
            containerColor = MaterialTheme.colorScheme.surface
        )
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp)
        ) {
            // بخش بالایی کارت (آیکون، نام، تاریخ و شماره فاکتور)
            Row(
                verticalAlignment = Alignment.CenterVertically
            ) {
                // آیکون فاکتور
                Box(
                    modifier = Modifier
                        .size(56.dp)
                        .clip(RoundedCornerShape(18.dp))
                        .background(MaterialTheme.colorScheme.primary.copy(alpha = 0.12f)),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.ReceiptLong,
                        contentDescription = "Receipt",
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(28.dp)
                    )
                }

                Spacer(modifier = Modifier.width(14.dp))

                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.Top
                    ) {
                        Text(
                            text = buyer,
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.ExtraBold,
                            color = MaterialTheme.colorScheme.onSurface,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f)
                        )
                        Text(
                            text = date,
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.5f)
                        )
                    }

                    Spacer(modifier = Modifier.height(4.dp))

                    Text(
                        text = "شماره فاکتور: $count",
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.Medium,
                        color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.6f)
                    )
                }
            }

            Spacer(modifier = Modifier.height(14.dp))
            HorizontalDivider(
                color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.07f),
                thickness = 1.dp
            )
            Spacer(modifier = Modifier.height(12.dp))

            // بخش پایینی کارت (وضعیت و مبلغ)
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                // بج (برچسب) وضعیت
                Text(
                    text = when {
                        isSettled -> "تسویه شده"
                        isDebtor -> "بدهکار"
                        else -> "بستانکار"
                    },
                    style = MaterialTheme.typography.labelSmall,
                    fontWeight = FontWeight.Bold,
                    color = statusColor,
                    modifier = Modifier
                        .clip(RoundedCornerShape(8.dp))
                        .background(statusColor.copy(alpha = 0.12f))
                        .padding(horizontal = 10.dp, vertical = 4.dp)
                )

                // مبلغ
                Row(verticalAlignment = Alignment.Bottom) {
                    Text(
                        text = kotlin.math.abs(receiptAmount).toString()
                            .toPriceFormat(), // abs برای حذف منفی
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.ExtraBold,
                        color = if (isSettled) MaterialTheme.colorScheme.onSurface
                        else statusColor
                    )
                    Spacer(Modifier.width(4.dp))
                    Text(
                        text = "تومان",
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.Medium,
                        color = if (isSettled)
                            MaterialTheme.colorScheme.onSurface.copy(alpha = 0.55f)
                        else statusColor.copy(alpha = 0.8f),
                        modifier = Modifier.padding(bottom = 2.dp)
                    )
                }
            }
        }
    }
}
