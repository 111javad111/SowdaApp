package com.example.arioonefactor.ui.screans

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowDownward
import androidx.compose.material.icons.filled.ArrowUpward
import androidx.compose.material.icons.filled.Balance
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material.icons.filled.MenuBook
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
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
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.navigation.NavHostController
import com.example.arioonefactor.data.local.db.entities.CashbookEntry
import com.example.arioonefactor.domain.jalali.JalaliCalendar
import com.example.arioonefactor.domain.model.CashbookKind
import com.example.arioonefactor.domain.model.bigDecimalFromUserText
import com.example.arioonefactor.navigation.Screens
import com.example.arioonefactor.repository.LedgerRepository
import com.example.arioonefactor.ui.components.sowda.SowdaBottomDock
import com.example.arioonefactor.ui.components.sowda.SowdaCard
import com.example.arioonefactor.ui.components.sowda.SowdaChip
import com.example.arioonefactor.ui.components.sowda.SowdaDatePickerSheet
import com.example.arioonefactor.ui.components.sowda.SowdaDividerGroove
import com.example.arioonefactor.ui.components.sowda.SowdaEmptyState
import com.example.arioonefactor.ui.components.sowda.SowdaMoneyText
import com.example.arioonefactor.ui.components.sowda.SowdaNeuButton
import com.example.arioonefactor.ui.components.sowda.SowdaPrimaryButton
import com.example.arioonefactor.ui.components.sowda.SowdaTextField
import com.example.arioonefactor.ui.components.sowda.SowdaTopBar
import com.example.arioonefactor.ui.components.sowda.toFaDigits
import com.example.arioonefactor.ui.theme.sowda.LocalSowdaSurfaces
import com.example.arioonefactor.ui.theme.sowda.SowdaShapes
import com.example.arioonefactor.ui.theme.sowda.neuPressed
import com.example.arioonefactor.ui.theme.sowda.neuRaised
import com.example.arioonefactor.ui.theme.sowda.sowdaPrimaryBrush
import com.example.arioonefactor.viewModel.CashbookPreset
import com.example.arioonefactor.viewModel.CashbookViewModel
import com.example.arioonefactor.viewModel.SellerViewModel
import java.math.BigDecimal

private val CASHBOOK_DEFAULT_INCOME = listOf("فروش نقدی", "دریافت از مشتری", "سایر درآمدها")
private val CASHBOOK_DEFAULT_EXPENSE = listOf("خرید کالا", "اجاره", "هزینه‌ها", "سایر هزینه‌ها")

/**
 * Stitch `sowda_cashbook` — دفتر دخل و خرج: range chips + custom Jalali
 * range, income/expense/net slab, entries list, add buttons.
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun SowdaCashbookScreen(
    navController: NavHostController,
    viewModel: CashbookViewModel = hiltViewModel(),
    sellerViewModel: SellerViewModel = hiltViewModel()
) {
    val surfaces = LocalSowdaSurfaces.current
    val entries by viewModel.entries.collectAsState()
    val totals by viewModel.totals.collectAsState()
    val range by viewModel.range.collectAsState()
    val preset by viewModel.preset.collectAsState()
    val profileCompleted by sellerViewModel.isProfileCompleted.collectAsState(initial = false)

    var isCustom by remember { mutableStateOf(false) }
    var customFrom by remember {
        mutableStateOf(
            JalaliCalendar.fromEpochMillis(System.currentTimeMillis(), LedgerRepository.TEHRAN_OFFSET_MILLIS)
        )
    }
    var customTo by remember {
        mutableStateOf(
            JalaliCalendar.fromEpochMillis(System.currentTimeMillis(), LedgerRepository.TEHRAN_OFFSET_MILLIS)
        )
    }
    var showFromPicker by remember { mutableStateOf(false) }
    var showToPicker by remember { mutableStateOf(false) }

    Scaffold(
        containerColor = surfaces.canvas,
        topBar = {
            SowdaTopBar(
                title = "دفتر دخل و خرج",
                subtitle = "گردش نقدی فروشگاه",
                actions = {
                    Icon(
                        Icons.Filled.MenuBook, contentDescription = null,
                        tint = surfaces.textPrimary, modifier = Modifier.size(26.dp)
                    )
                }
            )
        },
        bottomBar = { SowdaBottomDock(navController, isProfileCompleted = profileCompleted) }
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .padding(horizontal = 16.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            // Range chips + custom range
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                val presets = listOf(
                    CashbookPreset.TODAY to "امروز",
                    CashbookPreset.LAST_7_DAYS to "۷ روز اخیر",
                    CashbookPreset.THIS_MONTH to "این ماه",
                    CashbookPreset.THIS_YEAR to "امسال",
                    CashbookPreset.ALL to "همه"
                )
                presets.forEach { (value, label) ->
                    SowdaChip(
                        label = label,
                        selected = !isCustom && preset == value,
                        onClick = {
                            isCustom = false
                            viewModel.selectPreset(value)
                        },
                        modifier = Modifier.weight(1f)
                    )
                }
            }
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                SowdaNeuButton(
                    text = "از ${JalaliCalendar.format(customFrom)}",
                    onClick = { showFromPicker = true },
                    modifier = Modifier.weight(1f)
                )
                SowdaNeuButton(
                    text = "تا ${JalaliCalendar.format(customTo)}",
                    onClick = { showToPicker = true },
                    modifier = Modifier.weight(1f)
                )
            }
            Text(
                "بازه فعال: ${range.label}",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.primary
            )

            // Totals slab
            SowdaCard(modifier = Modifier.fillMaxWidth()) {
                Row(horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                    Column {
                        Text("مانده نقدی بازه", style = MaterialTheme.typography.labelMedium, color = surfaces.textHelper)
                        SowdaMoneyText(
                            totals.net, big = true,
                            color = if (totals.net < 0) MaterialTheme.colorScheme.error else surfaces.textPrimary
                        )
                    }
                    Box(
                        Modifier.size(34.dp).clip(SowdaShapes.Card).neuPressed(surfaces, SowdaShapes.Card),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(Icons.Filled.Balance, contentDescription = null, tint = surfaces.textHelper, modifier = Modifier.size(19.dp))
                    }
                }
                Spacer(Modifier.height(12.dp))
                SowdaDividerGroove()
                Spacer(Modifier.height(12.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    Column(modifier = Modifier.weight(1f)) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Filled.ArrowDownward, contentDescription = null, tint = MaterialTheme.colorScheme.secondary, modifier = Modifier.size(15.dp))
                            Spacer(Modifier.width(4.dp))
                            Text("مجموع دریافتی", style = MaterialTheme.typography.labelMedium, color = surfaces.textHelper)
                        }
                        Spacer(Modifier.height(4.dp))
                        SowdaMoneyText(totals.income, color = MaterialTheme.colorScheme.secondary)
                    }
                    Column(modifier = Modifier.weight(1f)) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Filled.ArrowUpward, contentDescription = null, tint = MaterialTheme.colorScheme.error, modifier = Modifier.size(15.dp))
                            Spacer(Modifier.width(4.dp))
                            Text("مجموع پرداختی", style = MaterialTheme.typography.labelMedium, color = surfaces.textHelper)
                        }
                        Spacer(Modifier.height(4.dp))
                        SowdaMoneyText(totals.expense, color = MaterialTheme.colorScheme.error)
                    }
                }
            }

            // Add buttons
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                Box(
                    modifier = Modifier.weight(1f).clip(SowdaShapes.Card)
                        .background(sowdaPrimaryBrush(surfaces), SowdaShapes.Card)
                        .clickable { navController.navigate("${Screens.CashbookEntry.rout}/INCOME") }
                        .padding(vertical = 14.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Text("افزودن درآمد", style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Bold, color = Color.White)
                }
                Box(
                    modifier = Modifier.weight(1f).clip(SowdaShapes.Card)
                        .neuRaised(surfaces, SowdaShapes.Card, elevation = 5f)
                        .clickable { navController.navigate("${Screens.CashbookEntry.rout}/EXPENSE") }
                        .padding(vertical = 14.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Text("افزودن هزینه", style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.error)
                }
            }

            // Entries
            if (entries.isEmpty()) {
                SowdaEmptyState(
                    icon = Icons.Filled.MenuBook,
                    title = "هنوز رکوردی در این بازه ثبت نشده است",
                    subtitle = "درآمد یا هزینه‌ای برای بازه انتخاب‌شده پیدا نشد."
                )
            } else {
                LazyColumn(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    items(entries, key = { "cb-${it.id}-${it.createdAt}" }) { entry ->
                        CashbookRow(entry)
                    }
                }
            }
        }
    }

    if (showFromPicker) {
        SowdaDatePickerSheet(
            initial = customFrom,
            title = "از تاریخ",
            onDateSelected = { date ->
                customFrom = date
                if (JalaliCalendar.toEpochDay(date) > JalaliCalendar.toEpochDay(customTo)) customTo = date
                isCustom = true
                viewModel.selectCustom(customFrom, customTo)
                showFromPicker = false
            },
            onDismissRequest = { showFromPicker = false }
        )
    }
    if (showToPicker) {
        SowdaDatePickerSheet(
            initial = customTo,
            title = "تا تاریخ",
            onDateSelected = { date ->
                customTo = date
                if (JalaliCalendar.toEpochDay(date) < JalaliCalendar.toEpochDay(customFrom)) customFrom = date
                isCustom = true
                viewModel.selectCustom(customFrom, customTo)
                showToPicker = false
            },
            onDismissRequest = { showToPicker = false }
        )
    }
}

@Composable
private fun CashbookRow(entry: CashbookEntry) {
    val surfaces = LocalSowdaSurfaces.current
    val isIncome = entry.kind == CashbookKind.INCOME.name
    SowdaCard(
        modifier = Modifier.fillMaxWidth(),
        contentPadding = androidx.compose.foundation.layout.PaddingValues(14.dp)
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Box(
                Modifier.size(44.dp).clip(SowdaShapes.Card).neuPressed(surfaces, SowdaShapes.Card),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    if (isIncome) Icons.Filled.ArrowDownward else Icons.Filled.ArrowUpward,
                    contentDescription = null,
                    tint = if (isIncome) MaterialTheme.colorScheme.secondary else MaterialTheme.colorScheme.error,
                    modifier = Modifier.size(22.dp)
                )
            }
            Spacer(Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    entry.title.ifBlank { entry.category },
                    style = MaterialTheme.typography.bodyLarge,
                    fontWeight = FontWeight.Bold,
                    color = surfaces.textPrimary
                )
                Text(
                    "${entry.category} · ${JalaliCalendar.format(JalaliCalendar.fromEpochDay(entry.epochDay))}",
                    style = MaterialTheme.typography.bodySmall,
                    color = surfaces.textHelper
                )
                if (entry.note.isNotBlank()) {
                    Text(entry.note, style = MaterialTheme.typography.bodySmall, color = surfaces.textHelper)
                }
            }
            Column(horizontalAlignment = Alignment.End) {
                SowdaMoneyText(
                    if (isIncome) entry.amountToman else -entry.amountToman,
                    color = if (isIncome) MaterialTheme.colorScheme.secondary else MaterialTheme.colorScheme.error
                )
                Text(
                    if (entry.sourcePurchaseId != null) "مرتبط با خرید" else "دستی",
                    style = MaterialTheme.typography.labelSmall,
                    color = surfaces.textHelper
                )
            }
        }
    }
}

/**
 * Stitch `sowda_cash_entry` — ثبت سریع دریافت و پرداخت: دریافت/پرداخت
 * toggle, big amount field, category chips, Jalali date, note, payment
 * method. Saves via CashbookViewModel.addEntry (append-only ledger).
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun SowdaCashbookEntryScreen(
    navController: NavHostController,
    initialKind: CashbookKind,
    viewModel: CashbookViewModel = hiltViewModel()
) {
    val surfaces = LocalSowdaSurfaces.current
    val savedCategories by viewModel.categories.collectAsState()

    var kind by remember { mutableStateOf(initialKind) }
    var amountText by remember { mutableStateOf("") }
    var title by remember { mutableStateOf("") }
    var customCategory by remember { mutableStateOf("") }
    var selectedCategory by remember { mutableStateOf<String?>(null) }
    var paymentMethod by remember { mutableStateOf("نقد") }
    var note by remember { mutableStateOf("") }
    var date by remember {
        mutableStateOf(
            JalaliCalendar.fromEpochMillis(System.currentTimeMillis(), LedgerRepository.TEHRAN_OFFSET_MILLIS)
        )
    }
    var showDatePicker by remember { mutableStateOf(false) }
    var errorText by remember { mutableStateOf<String?>(null) }

    val defaultCategories = if (kind == CashbookKind.INCOME) CASHBOOK_DEFAULT_INCOME else CASHBOOK_DEFAULT_EXPENSE
    val categories = (savedCategories + defaultCategories).distinct()

    Scaffold(
        containerColor = surfaces.canvas,
        topBar = {
            SowdaTopBar(
                title = "ثبت دریافت و پرداخت",
                subtitle = "دخل و خرج نقدی فروشگاه",
                onBack = { navController.popBackStack() }
            )
        },
        bottomBar = {
            Box(Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 10.dp)) {
                SowdaPrimaryButton(
                    text = if (kind == CashbookKind.INCOME) "ثبت دریافت" else "ثبت پرداخت",
                    onClick = {
                        val amount = runCatching { bigDecimalFromUserText(amountText).toLong() }.getOrNull()
                        val category = (selectedCategory ?: customCategory).trim()
                        if (amount == null || amount <= 0L) {
                            errorText = "مبلغ را به‌درستی وارد کنید."
                            return@SowdaPrimaryButton
                        }
                        if (category.isBlank()) {
                            errorText = "دسته را انتخاب کنید یا بنویسید."
                            return@SowdaPrimaryButton
                        }
                        errorText = null
                        viewModel.addEntry(
                            kind = kind,
                            title = title.trim().ifBlank { category },
                            category = category,
                            amountToman = amount,
                            paymentMethod = paymentMethod,
                            note = note.trim(),
                            date = date
                        )
                        navController.popBackStack()
                    },
                    modifier = Modifier.fillMaxWidth()
                )
            }
        }
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 16.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            // دریافت / پرداخت toggle
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                Box(
                    modifier = Modifier.weight(1f).clip(SowdaShapes.Card)
                        .then(
                            if (kind == CashbookKind.INCOME) Modifier.background(sowdaPrimaryBrush(surfaces), SowdaShapes.Card)
                            else Modifier.neuRaised(surfaces, SowdaShapes.Card, elevation = 4f)
                        )
                        .clickable { kind = CashbookKind.INCOME; selectedCategory = null }
                        .padding(vertical = 14.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Filled.ArrowDownward, contentDescription = null, tint = if (kind == CashbookKind.INCOME) Color.White else MaterialTheme.colorScheme.secondary, modifier = Modifier.size(19.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("دریافت", style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Bold, color = if (kind == CashbookKind.INCOME) Color.White else surfaces.textPrimary)
                    }
                }
                Box(
                    modifier = Modifier.weight(1f).clip(SowdaShapes.Card)
                        .then(
                            if (kind == CashbookKind.EXPENSE) Modifier.background(sowdaPrimaryBrush(surfaces), SowdaShapes.Card)
                            else Modifier.neuRaised(surfaces, SowdaShapes.Card, elevation = 4f)
                        )
                        .clickable { kind = CashbookKind.EXPENSE; selectedCategory = null }
                        .padding(vertical = 14.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Filled.ArrowUpward, contentDescription = null, tint = if (kind == CashbookKind.EXPENSE) Color.White else MaterialTheme.colorScheme.error, modifier = Modifier.size(19.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("پرداخت", style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Bold, color = if (kind == CashbookKind.EXPENSE) Color.White else surfaces.textPrimary)
                    }
                }
            }

            // Amount
            Column {
                Text("مبلغ (تومان)", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold, color = surfaces.textPrimary)
                Spacer(Modifier.height(8.dp))
                SowdaTextField(
                    value = amountText,
                    onValueChange = { amountText = it.toFaDigits() },
                    label = "۰",
                    keyboardType = KeyboardType.Number
                )
                Spacer(Modifier.height(6.dp))
                Text(
                    "مبلغ واردشده: ${amountText.ifBlank { "۰" }} تومان",
                    style = MaterialTheme.typography.bodySmall, color = surfaces.textHelper
                )
            }

            // Title
            Column {
                Text("عنوان", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold, color = surfaces.textPrimary)
                Spacer(Modifier.height(8.dp))
                SowdaTextField(value = title, onValueChange = { title = it }, label = "مثلاً اجاره مغازه")
            }

            // Category chips + custom
            Column {
                Text("دسته‌بندی", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold, color = surfaces.textPrimary)
                Spacer(Modifier.height(8.dp))
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    categories.forEach { cat ->
                        SowdaChip(label = cat, selected = selectedCategory == cat, onClick = { selectedCategory = cat })
                    }
                }
                Spacer(Modifier.height(8.dp))
                SowdaTextField(value = customCategory, onValueChange = { customCategory = it }, label = "دسته دلخواه (اختیاری)")
            }

            // Payment method
            Column {
                Text("روش پرداخت", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold, color = surfaces.textPrimary)
                Spacer(Modifier.height(8.dp))
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    listOf("نقد", "کارت بانکی", "چک").forEach { method ->
                        SowdaChip(label = method, selected = paymentMethod == method, onClick = { paymentMethod = method })
                    }
                }
            }

            // Date
            Column {
                Text("تاریخ", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold, color = surfaces.textPrimary)
                Spacer(Modifier.height(8.dp))
                SowdaCard(modifier = Modifier.fillMaxWidth().clickable { showDatePicker = true }) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Filled.CalendarMonth, contentDescription = null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(20.dp))
                        Spacer(Modifier.width(10.dp))
                        Text(JalaliCalendar.formatLong(date), style = MaterialTheme.typography.bodyLarge, fontWeight = FontWeight.Bold, color = surfaces.textPrimary, modifier = Modifier.weight(1f))
                        Text(JalaliCalendar.format(date), style = MaterialTheme.typography.labelSmall, color = surfaces.textHelper)
                    }
                }
            }

            // Note
            SowdaTextField(value = note, onValueChange = { note = it }, label = "توضیحات (اختیاری)")

            errorText?.let {
                Text(it, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.error)
            }
        }
    }

    if (showDatePicker) {
        SowdaDatePickerSheet(
            initial = date,
            title = "تاریخ ثبت",
            onDateSelected = { date = it; showDatePicker = false },
            onDismissRequest = { showDatePicker = false }
        )
    }
}
