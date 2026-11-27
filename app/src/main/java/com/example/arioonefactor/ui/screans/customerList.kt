package com.example.arioonefactor.ui.screans

import com.example.arioonefactor.ui.components.SowdaCard
import com.example.arioonefactor.ui.components.SowdaExtendedFloatingActionButton
import com.example.arioonefactor.ui.components.SowdaIconButton
import com.example.arioonefactor.ui.components.SowdaOutlinedTextField
import com.example.arioonefactor.ui.components.SowdaSurface
import com.example.arioonefactor.ui.components.SowdaTopAppBar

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
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Clear
import androidx.compose.material.icons.filled.Group
import androidx.compose.material.icons.filled.LocationOn
import androidx.compose.material.icons.filled.PersonAdd
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExtendedFloatingActionButton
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
import com.example.arioonefactor.utils.ModernBottomAppBar
import com.example.arioonefactor.utils.toPriceFormat
import com.example.arioonefactor.viewModel.BuyerViewModel

// رنگ‌های ثابت وضعیت مالی — هماهنگ با بقیهٔ اپ
private val DebtRed = Color(0xFFC62828)
private val CreditGreen = Color(0xFF2E7D32)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CustomerList(
    viewModel: BuyerViewModel = hiltViewModel(),
    navController: NavHostController,
    onBake: () -> Unit = { navController.popBackStack() }
) {
    val buyers by viewModel.buyers.collectAsState(initial = emptyList())

    var isScreenReady by remember { mutableStateOf(false) }
    var search by remember { mutableStateOf("") }
    var select by remember { mutableStateOf("All") }

    LaunchedEffect(Unit) {
        kotlinx.coroutines.delay(100)
        isScreenReady = true
    }

    // 🔥 جادوی پرفورمنس: فیلتر کردن هوشمند لیست فقط در صورت تغییر داده‌ها
    val displayedBuyers = remember(buyers, search, select) {
        val searchFiltered = if (search.isBlank()) {
            buyers
        } else {
            buyers.filter { it.buyerName.contains(search, ignoreCase = true) }
        }

        when (select) {
            "Debtors" -> searchFiltered.filter { it.buyerDebt > 0 }
            "Creditors" -> searchFiltered.filter { it.buyerDebt < 0 }
            "Settled" -> searchFiltered.filter { it.buyerDebt == 0L }
            else -> searchFiltered
        }
    }

    Scaffold(
        topBar = {
            SowdaTopAppBar(
                title = { Text("لیست مشتری‌ها", fontWeight = FontWeight.Bold) },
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
                            onClick = { navController.navigate(Screens.AddCustomer.rout) }
                        ) {
                            Icon(
                                Icons.Default.PersonAdd,
                                "Add",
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
    ) { padding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
        ) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(horizontal = 8.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Spacer(Modifier.height(2.dp))

                // =============== 1. سرچ بار ===============
                SowdaOutlinedTextField(
                    value = search,
                    onValueChange = { search = it },
                    placeholder = {
                        Text(
                            "جستجوی مشتری...",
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
                        if (search.isNotEmpty()) { // فقط وقتی متنی هست دکمه ضربدر رو نشون بده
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

                // =============== 2. فیلترها ===============
                Row(
                    Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    val tabs = listOf(
                        "All" to "همه",
                        "Debtors" to "بدهکاران",
                        "Creditors" to "بستانکاران",
                        "Settled" to "تسویه"
                    )

                    tabs.forEach { (key, label) ->
                        val isSelected = select == key
                        SowdaSurface(
                            onClick = { select = key },
                            modifier = Modifier.weight(1f),
                            shape = RoundedCornerShape(14.dp),
                            color = if (isSelected)
                                MaterialTheme.colorScheme.primary.copy(alpha = 0.12f)
                            else Color.Transparent,
                            border = androidx.compose.foundation.BorderStroke(
                                width = 1.dp,
                                color = if (isSelected)
                                    MaterialTheme.colorScheme.primary
                                else MaterialTheme.colorScheme.onSurface.copy(alpha = 0.15f)
                            )
                        ) {
                            Text(
                                text = label,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(vertical = 9.dp),
                                textAlign = TextAlign.Center,
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = if (isSelected) FontWeight.ExtraBold
                                else FontWeight.Medium,
                                color = if (isSelected) MaterialTheme.colorScheme.primary
                                else MaterialTheme.colorScheme.onSurface.copy(alpha = 0.7f)
                            )
                        }
                    }
                }

                // =============== 3. تعداد نتایج ===============
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(start = 6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(
                        text = "مشتریان",
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.55f)
                    )
                    Text(
                        text = "${displayedBuyers.size} نفر",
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

                // =============== 4. لیست مشتریان ===============
                if (!isScreenReady) {
                    Box(
                        modifier = Modifier.fillMaxSize(),
                        contentAlignment = Alignment.Center
                    ) {
                        CircularProgressIndicator(color = MaterialTheme.colorScheme.primary)
                    }
                } else if (displayedBuyers.isEmpty()) {
                    EmptyCustomersState(
                        isFiltered = search.isNotBlank() || select != "All"
                    )
                } else {
                    LazyColumn(
                        modifier = Modifier.fillMaxSize(),
                        // 🔥 پدینگ پایین برای اینکه آیتم‌های آخر زیر باتم‌بار و دکمه افزودن نروند!
                        contentPadding = PaddingValues(bottom = 112.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        items(items = displayedBuyers, key = { it.id }) { buyer ->
                            CustomerCard(
                                navController = navController,
                                name = buyer.buyerName,
                                type = buyer.type,
                                address = buyer.buyerAddress,
                                debit = buyer.buyerDebt,
                                id = buyer.id
                            )
                        }
                    }
                }
            }

            // =============== 5. دکمه افزودن شناور (FAB) ===============
            SowdaExtendedFloatingActionButton(
                onClick = { navController.navigate(Screens.AddCustomer.rout) },
                modifier = Modifier
                    .align(Alignment.BottomEnd) // گوشه پایین سمت راست
                    .padding(bottom = 112.dp, end = 16.dp), // بالاتر از نوار پایین
                containerColor = MaterialTheme.colorScheme.primary,
                contentColor = MaterialTheme.colorScheme.onPrimary,
                shape = RoundedCornerShape(16.dp),
                icon = { Icon(Icons.Default.Add, "Add") },
                text = { Text("افزودن مشتری", fontWeight = FontWeight.Bold) }
            )

            // =============== 6. نوار پایین (Bottom Bar) ===============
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

/* ══════════════════════════════════════════════════════════════
 *  حالت خالی
 * ══════════════════════════════════════════════════════════════ */

@Composable
fun EmptyCustomersState(isFiltered: Boolean) {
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
                if (isFiltered) Icons.Default.Search else Icons.Default.Group,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.primary,
                modifier = Modifier.size(28.dp)
            )
        }
        Spacer(Modifier.height(16.dp))
        Text(
            if (isFiltered) "مشتری‌ای پیدا نشد" else "هنوز مشتری‌ای ثبت نشده",
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.Bold,
            color = MaterialTheme.colorScheme.onSurface
        )
        Spacer(Modifier.height(8.dp))
        Text(
            if (isFiltered) "فیلتر یا عبارت جستجو را تغییر دهید"
            else "با دکمهٔ پایین اولین مشتری را اضافه کنید",
            style = MaterialTheme.typography.bodyMedium,
            textAlign = TextAlign.Center,
            color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.7f)
        )
    }
}

/* ══════════════════════════════════════════════════════════════
 *  کارت مشتری
 * ══════════════════════════════════════════════════════════════ */

@Composable
fun CustomerCard(
    navController: NavHostController,
    name: String,
    type: Boolean,
    address: String,
    debit: Long,
    id: Int
) {
    // منطق تشخیص رنگ و وضعیت فقط یک‌بار
    val isSettled = debit == 0L
    val isDebtor = debit > 0L

    val statusColor = when {
        isSettled -> MaterialTheme.colorScheme.primary
        isDebtor -> DebtRed
        else -> CreditGreen
    }

    SowdaCard(
        onClick = {
            navController.navigate("${Screens.CustomerDetails.rout}/$id")
        },
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(20.dp),
        elevation = CardDefaults.elevatedCardElevation(2.dp),
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surface
        )
    ) {
        Row(
            Modifier
                .fillMaxWidth()
                .padding(16.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            // بخش نام و آدرس
            Column(
                modifier = Modifier.weight(1f), // 👈 جایگزین عرض ثابت 200dp برای جلوگیری از باگ
                horizontalAlignment = Alignment.Start
            ) {
                Text(
                    text = if (type) "خانم" else "آقای",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.5f)
                )
                Text(
                    text = name,
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.ExtraBold,
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )

                Spacer(modifier = Modifier.height(6.dp))

                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        imageVector = Icons.Default.LocationOn,
                        contentDescription = "Location",
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(16.dp)
                    )
                    Spacer(modifier = Modifier.width(4.dp))
                    Text(
                        text = address.ifBlank { "آدرس ثبت نشده" },
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.Medium,
                        color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.6f),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis // اگر آدرس طولانی بود ... می‌گذارد
                    )
                }
            }

            Spacer(modifier = Modifier.width(10.dp))

            // بخش مالی
            Column(
                horizontalAlignment = Alignment.End // راست چین کردن محتوای مالی
            ) {
                Row(verticalAlignment = Alignment.Bottom) {
                    Text(
                        // 👈 استفاده از abs برای حذف علامت منفی
                        text = kotlin.math.abs(debit).toString().toPriceFormat(),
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

                Spacer(Modifier.height(6.dp))

                // بج وضعیت
                Text(
                    text = when {
                        isSettled -> "تسویه شده"
                        isDebtor -> "بدهکار"
                        else -> "بستانکار"
                    },
                    style = MaterialTheme.typography.labelSmall,
                    fontWeight = FontWeight.Bold,
                    color = if (isSettled) MaterialTheme.colorScheme.primary else statusColor,
                    modifier = Modifier
                        .clip(RoundedCornerShape(8.dp))
                        .background(
                            if (isSettled)
                                MaterialTheme.colorScheme.primary.copy(alpha = 0.12f)
                            else statusColor.copy(alpha = 0.12f)
                        )
                        .padding(horizontal = 8.dp, vertical = 3.dp)
                )
            }
        }
    }
}

@Composable
fun CustomerCard(
    navController: NavHostController,
    route: String,
    name: String,
    type: Boolean,
    address: String,
    debit: Long,
    id: Int
) {
    // منطق تشخیص رنگ و وضعیت فقط یک‌بار
    val isSettled = debit == 0L
    val isDebtor = debit > 0L

    val statusColor = when {
        isSettled -> MaterialTheme.colorScheme.primary
        isDebtor -> DebtRed
        else -> CreditGreen
    }
    SowdaCard(
        onClick = {
            navController.navigate("${route}/$id")
        },
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(20.dp),
        elevation = CardDefaults.elevatedCardElevation(2.dp),
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surface
        )
    ) {
        Row(
            Modifier
                .fillMaxWidth()
                .padding(16.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            // بخش نام و آدرس
            Column(
                modifier = Modifier.weight(1f), // 👈 جایگزین عرض ثابت 200dp برای جلوگیری از باگ
                horizontalAlignment = Alignment.Start
            ) {
                Text(
                    text = if (type) "خانم" else "آقای",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.5f)
                )
                Text(
                    text = name,
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.ExtraBold,
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )

                Spacer(modifier = Modifier.height(6.dp))

                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        imageVector = Icons.Default.LocationOn,
                        contentDescription = "Location",
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(16.dp)
                    )
                    Spacer(modifier = Modifier.width(4.dp))
                    Text(
                        text = address.ifBlank { "آدرس ثبت نشده" },
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.Medium,
                        color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.6f),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis // اگر آدرس طولانی بود ... می‌گذارد
                    )
                }
            }

            Spacer(modifier = Modifier.width(10.dp))

            // بخش مالی
            Column(
                horizontalAlignment = Alignment.End // راست چین کردن محتوای مالی
            ) {
                Row(verticalAlignment = Alignment.Bottom) {
                    Text(
                        // 👈 استفاده از abs برای حذف علامت منفی
                        text = kotlin.math.abs(debit).toString().toPriceFormat(),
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

                Spacer(Modifier.height(6.dp))

                // بج وضعیت
                Text(
                    text = when {
                        isSettled -> "تسویه شده"
                        isDebtor -> "بدهکار"
                        else -> "بستانکار"
                    },
                    style = MaterialTheme.typography.labelSmall,
                    fontWeight = FontWeight.Bold,
                    color = if (isSettled) MaterialTheme.colorScheme.primary else statusColor,
                    modifier = Modifier
                        .clip(RoundedCornerShape(8.dp))
                        .background(
                            if (isSettled)
                                MaterialTheme.colorScheme.primary.copy(alpha = 0.12f)
                            else statusColor.copy(alpha = 0.12f)
                        )
                        .padding(horizontal = 8.dp, vertical = 3.dp)
                )
            }
        }
    }
}
