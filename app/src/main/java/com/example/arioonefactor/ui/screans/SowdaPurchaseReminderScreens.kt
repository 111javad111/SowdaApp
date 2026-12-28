package com.example.arioonefactor.ui.screans

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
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
import androidx.compose.material.icons.automirrored.filled.NoteAlt
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Schedule
import androidx.compose.material.icons.filled.ShoppingCart
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.navigation.NavHostController
import com.example.arioonefactor.data.local.db.entities.PurchaseRecord
import com.example.arioonefactor.data.local.db.entities.PurchaseReminder
import com.example.arioonefactor.domain.jalali.JalaliCalendar
import com.example.arioonefactor.domain.model.fromUserText
import com.example.arioonefactor.pdf.InvoicePdfWriter
import com.example.arioonefactor.repository.LedgerRepository
import com.example.arioonefactor.ui.components.sowda.SowdaCard
import com.example.arioonefactor.ui.components.sowda.SowdaChip
import com.example.arioonefactor.ui.components.sowda.SowdaDatePickerSheet
import com.example.arioonefactor.ui.components.sowda.SowdaDividerGroove
import com.example.arioonefactor.ui.components.sowda.SowdaEmptyState
import com.example.arioonefactor.ui.components.sowda.SowdaMoneyText
import com.example.arioonefactor.ui.components.sowda.SowdaPrimaryButton
import com.example.arioonefactor.ui.components.sowda.SowdaTextField
import com.example.arioonefactor.ui.components.sowda.SowdaTopBar
import com.example.arioonefactor.ui.components.sowda.toFaDigits
import com.example.arioonefactor.ui.components.sowda.toFaPrice
import com.example.arioonefactor.ui.theme.sowda.LocalSowdaSurfaces
import com.example.arioonefactor.ui.theme.sowda.SowdaShapes
import com.example.arioonefactor.ui.theme.sowda.neuPressed
import com.example.arioonefactor.ui.theme.sowda.neuRaised
import com.example.arioonefactor.ui.theme.sowda.sowdaPrimaryBrush
import com.example.arioonefactor.viewModel.AnalyticsPreset
import com.example.arioonefactor.viewModel.PurchaseViewModel
import com.example.arioonefactor.viewModel.ReminderViewModel
import com.example.arioonefactor.viewModel.ReportViewModel
import kotlinx.coroutines.launch
import java.math.BigDecimal

private fun todayEpochDay(): Long = JalaliCalendar.toEpochDay(
    JalaliCalendar.fromEpochMillis(System.currentTimeMillis(), LedgerRepository.TEHRAN_OFFSET_MILLIS)
)

private fun Double.faQty(): String {
    val text = if (this == kotlin.math.floor(this)) toLong().toString()
    else BigDecimal.valueOf(this).stripTrailingZeros().toPlainString()
    return text.toFaDigits()
}

/** Local bottom-sheet form shell (canvas surface, Stitch sheet pattern). */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun SowdaSheet(
    title: String,
    onDismissRequest: () -> Unit,
    content: @Composable () -> Unit
) {
    val surfaces = LocalSowdaSurfaces.current
    ModalBottomSheet(onDismissRequest = onDismissRequest, containerColor = surfaces.canvas) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp, vertical = 8.dp)
                .padding(bottom = 24.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Text(
                title,
                style = MaterialTheme.typography.headlineSmall,
                fontWeight = FontWeight.Bold,
                color = surfaces.textPrimary
            )
            Spacer(Modifier.height(8.dp))
            content()
        }
    }
}

/**
 * Stitch `sowda_purchases` — خریدهای فروشگاه: supplier spend slab, unpaid
 * purchases with باقی‌مانده progress, add-purchase sheet (paid part also
 * enters the cashbook atomically inside PurchaseRepository).
 */
@Composable
fun SowdaPurchaseScreen(
    navController: NavHostController,
    viewModel: PurchaseViewModel = hiltViewModel()
) {
    val surfaces = LocalSowdaSurfaces.current
    val purchases by viewModel.purchases.collectAsState()

    var showForm by remember { mutableStateOf(false) }
    var supplier by remember { mutableStateOf("") }
    var item by remember { mutableStateOf("") }
    var totalText by remember { mutableStateOf("") }
    var paidText by remember { mutableStateOf("") }
    var date by remember {
        mutableStateOf(JalaliCalendar.fromEpochMillis(System.currentTimeMillis(), LedgerRepository.TEHRAN_OFFSET_MILLIS))
    }
    var showDatePicker by remember { mutableStateOf(false) }
    var errorText by remember { mutableStateOf<String?>(null) }
    var payingId by remember { mutableStateOf<Int?>(null) }
    var payingAmountText by remember { mutableStateOf("") }

    val totalSpent = purchases.sumOf { it.amountToman }
    val totalRemaining = purchases.sumOf { it.remainingToman }

    Scaffold(
        containerColor = surfaces.canvas,
        topBar = {
            SowdaTopBar(
                title = "خریدهای فروشگاه",
                subtitle = "مدیریت خرید از تأمین‌کنندگان",
                onBack = { navController.popBackStack() },
                actions = {
                    Box(
                        Modifier.size(40.dp).clip(SowdaShapes.Pill)
                            .background(sowdaPrimaryBrush(surfaces), SowdaShapes.Pill)
                            .clickable {
                                supplier = ""; item = ""; totalText = ""; paidText = ""; errorText = null
                                showForm = true
                            },
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(Icons.Filled.Add, contentDescription = "خرید جدید", tint = Color.White, modifier = Modifier.size(22.dp))
                    }
                }
            )
        }
    ) { padding ->
        Column(
            modifier = Modifier.fillMaxSize().padding(padding).padding(horizontal = 16.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            // Spend slab
            SowdaCard(modifier = Modifier.fillMaxWidth()) {
                Row(horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                    Column {
                        Text("کل خریدهای ثبت‌شده", style = MaterialTheme.typography.labelMedium, color = surfaces.textHelper)
                        SowdaMoneyText(totalSpent, big = true)
                    }
                    Box(
                        Modifier.size(34.dp).clip(SowdaShapes.Card).neuPressed(surfaces, SowdaShapes.Card),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(Icons.Filled.ShoppingCart, contentDescription = null, tint = surfaces.textHelper, modifier = Modifier.size(19.dp))
                    }
                }
                Spacer(Modifier.height(12.dp))
                SowdaDividerGroove()
                Spacer(Modifier.height(12.dp))
                Row(horizontalArrangement = Arrangement.SpaceBetween) {
                    Column {
                        Text("پرداخت نشده", style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.error)
                        SowdaMoneyText(totalRemaining, color = MaterialTheme.colorScheme.error)
                    }
                    Column(horizontalAlignment = Alignment.End) {
                        Text("تعداد خرید", style = MaterialTheme.typography.labelMedium, color = surfaces.textHelper)
                        Text(purchases.size.toString().toFaDigits(), style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold, color = surfaces.textPrimary)
                    }
                }
            }

            if (purchases.isEmpty()) {
                SowdaEmptyState(
                    icon = Icons.Filled.ShoppingCart,
                    title = "هنوز خریدی ثبت نشده است",
                    subtitle = "با دکمه + اولین خرید از تأمین‌کننده را ثبت کنید؛ مبلغ پرداخت‌شده به‌صورت خودکار در دفتر دخل و خرج ثبت می‌شود."
                )
            } else {
                LazyColumn(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    items(purchases, key = { it.id }) { purchase ->
                        PurchaseRow(
                            purchase = purchase,
                            onPayClick = { payingId = purchase.id; payingAmountText = "" },
                            onDelete = { viewModel.deletePurchase(purchase.id) }
                        )
                    }
                }
            }
        }
    }

    if (showForm) {
        SowdaSheet(title = "ثبت خرید جدید", onDismissRequest = { showForm = false }) {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                SowdaTextField(value = supplier, onValueChange = { supplier = it }, label = "نام تأمین‌کننده")
                SowdaTextField(value = item, onValueChange = { item = it }, label = "عنوان خرید (مثلاً روغن خوراکی)")
                SowdaTextField(value = totalText, onValueChange = { totalText = it.toFaDigits() }, label = "مبلغ کل خرید (تومان)", keyboardType = KeyboardType.Number)
                SowdaTextField(value = paidText, onValueChange = { paidText = it.toFaDigits() }, label = "مبلغ پرداخت‌شده (تومان، اختیاری)", keyboardType = KeyboardType.Number)
                SowdaCard(modifier = Modifier.fillMaxWidth().clickable { showDatePicker = true }) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Filled.CalendarMonth, contentDescription = null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(20.dp))
                        Spacer(Modifier.width(10.dp))
                        Text(JalaliCalendar.formatLong(date), style = MaterialTheme.typography.bodyLarge, fontWeight = FontWeight.Bold, color = surfaces.textPrimary)
                    }
                }
                errorText?.let { Text(it, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.error) }
                SowdaPrimaryButton(
                    text = "ثبت خرید",
                    onClick = {
                        val total = runCatching { BigDecimal.fromUserText(totalText).toLong() }.getOrNull()
                        val paid = if (paidText.isBlank()) 0L
                        else runCatching { BigDecimal.fromUserText(paidText).toLong() }.getOrNull()
                        if (supplier.isBlank()) { errorText = "نام تأمین‌کننده را وارد کنید."; return@SowdaPrimaryButton }
                        if (total == null || total <= 0L) { errorText = "مبلغ کل خرید را به‌درستی وارد کنید."; return@SowdaPrimaryButton }
                        if (paid == null || paid < 0L || paid > total) { errorText = "مبلغ پرداخت‌شده نامعتبر است."; return@SowdaPrimaryButton }
                        errorText = null
                        viewModel.recordPurchase(
                            title = item.trim().ifBlank { supplier.trim() },
                            supplierName = supplier.trim(),
                            amountToman = total,
                            paidToman = paid,
                            paymentMethod = "نقد",
                            date = date,
                            buyerId = null,
                            note = ""
                        )
                        supplier = ""; item = ""; totalText = ""; paidText = ""
                        showForm = false
                    },
                    modifier = Modifier.fillMaxWidth()
                )
            }
        }
    }

    if (showDatePicker) {
        SowdaDatePickerSheet(
            initial = date,
            title = "تاریخ خرید",
            onDateSelected = { date = it; showDatePicker = false },
            onDismissRequest = { showDatePicker = false }
        )
    }

    if (payingId != null) {
        SowdaSheet(title = "تسویه خرید", onDismissRequest = { payingId = null }) {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Text(
                    "مبلغ پرداخت را وارد کنید؛ در دفتر دخل و خرج به‌عنوان هزینه «خرید کالا» ثبت می‌شود.",
                    style = MaterialTheme.typography.bodySmall, color = surfaces.textHelper
                )
                SowdaTextField(value = payingAmountText, onValueChange = { payingAmountText = it.toFaDigits() }, label = "مبلغ (تومان)", keyboardType = KeyboardType.Number)
                SowdaPrimaryButton(
                    text = "ثبت پرداخت",
                    onClick = {
                        val amount = runCatching { BigDecimal.fromUserText(payingAmountText).toLong() }.getOrNull()
                        if (amount == null || amount <= 0L) { errorText = "مبلغ را به‌درستی وارد کنید."; return@SowdaPrimaryButton }
                        val id = payingId ?: return@SowdaPrimaryButton
                        errorText = null
                        viewModel.payPurchase(id, amount, "نقد")
                        payingId = null
                    },
                    modifier = Modifier.fillMaxWidth()
                )
            }
        }
    }
}

@Composable
private fun PurchaseRow(purchase: PurchaseRecord, onPayClick: () -> Unit, onDelete: () -> Unit) {
    val surfaces = LocalSowdaSurfaces.current
    val progress = if (purchase.amountToman > 0) {
        (purchase.paidToman.toFloat() / purchase.amountToman.toFloat()).coerceIn(0f, 1f)
    } else 0f
    SowdaCard(modifier = Modifier.fillMaxWidth(), contentPadding = androidx.compose.foundation.layout.PaddingValues(14.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Box(
                Modifier.size(44.dp).clip(SowdaShapes.Card).neuPressed(surfaces, SowdaShapes.Card),
                contentAlignment = Alignment.Center
            ) {
                Icon(Icons.Filled.ShoppingCart, contentDescription = null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(22.dp))
            }
            Spacer(Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(purchase.title.ifBlank { purchase.supplierName }, style = MaterialTheme.typography.bodyLarge, fontWeight = FontWeight.Bold, color = surfaces.textPrimary)
                Text(
                    "${purchase.supplierName} · ${JalaliCalendar.format(JalaliCalendar.fromEpochDay(purchase.epochDay))}",
                    style = MaterialTheme.typography.bodySmall, color = surfaces.textHelper
                )
                if (purchase.note.isNotBlank()) {
                    Text(purchase.note, style = MaterialTheme.typography.bodySmall, color = surfaces.textHelper)
                }
            }
            Column(horizontalAlignment = Alignment.End) {
                SowdaMoneyText(purchase.amountToman)
                Text(
                    if (purchase.remainingToman > 0L) "مانده: ${purchase.remainingToman.toFaPrice()}" else "تسویه‌شده",
                    style = MaterialTheme.typography.labelSmall,
                    fontWeight = FontWeight.Bold,
                    color = if (purchase.remainingToman > 0L) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.secondary
                )
            }
            IconButton(onClick = onDelete, modifier = Modifier.size(32.dp)) {
                Icon(Icons.Filled.Delete, contentDescription = "حذف خرید", tint = surfaces.textHelper, modifier = Modifier.size(18.dp))
            }
        }
        Spacer(Modifier.height(10.dp))
        Box(
            Modifier.fillMaxWidth().height(10.dp).clip(RoundedCornerShape(50)).neuPressed(surfaces, RoundedCornerShape(50))
        ) {
            if (progress > 0f) {
                Box(
                    Modifier.fillMaxWidth(progress).height(10.dp)
                        .background(sowdaPrimaryBrush(surfaces), RoundedCornerShape(50))
                )
            }
        }
        Spacer(Modifier.height(6.dp))
        Row(horizontalArrangement = Arrangement.SpaceBetween, modifier = Modifier.fillMaxWidth()) {
            Text("${purchase.paidToman.toFaPrice()} پرداخت شده", style = MaterialTheme.typography.labelSmall, color = surfaces.textHelper)
            if (purchase.remainingToman > 0L) {
                Text(
                    "ثبت پرداخت",
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.clickable { onPayClick() }
                )
            } else {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Filled.CheckCircle, contentDescription = null, tint = MaterialTheme.colorScheme.secondary, modifier = Modifier.size(15.dp))
                    Spacer(Modifier.width(4.dp))
                    Text("پرداخت کامل", style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.secondary)
                }
            }
        }
    }
}

/**
 * Stitch `sowda_reminders` — یادآورها: due-today list drives the daily
 * WorkManager notification; add sheet with checklist editor. The whole
 * reminder toggles done via the check box (entity-level `done` flag).
 */
@Composable
fun SowdaReminderScreen(
    navController: NavHostController,
    viewModel: ReminderViewModel = hiltViewModel()
) {
    val surfaces = LocalSowdaSurfaces.current
    val reminders by viewModel.reminders.collectAsState()

    var showForm by remember { mutableStateOf(false) }
    var title by remember { mutableStateOf("") }
    var buyerName by remember { mutableStateOf("") }
    var note by remember { mutableStateOf("") }
    var checklistText by remember { mutableStateOf("") }
    var date by remember {
        mutableStateOf(JalaliCalendar.fromEpochMillis(System.currentTimeMillis(), LedgerRepository.TEHRAN_OFFSET_MILLIS))
    }
    var showDatePicker by remember { mutableStateOf(false) }
    var errorText by remember { mutableStateOf<String?>(null) }

    Scaffold(
        containerColor = surfaces.canvas,
        topBar = {
            SowdaTopBar(
                title = "یادآورها",
                subtitle = "یادآوری خرید و کارهای روزانه",
                onBack = { navController.popBackStack() },
                actions = {
                    Box(
                        Modifier.size(40.dp).clip(SowdaShapes.Pill)
                            .background(sowdaPrimaryBrush(surfaces), SowdaShapes.Pill)
                            .clickable {
                                title = ""; buyerName = ""; note = ""; checklistText = ""; errorText = null
                                showForm = true
                            },
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(Icons.Filled.Add, contentDescription = "یادآور جدید", tint = Color.White, modifier = Modifier.size(22.dp))
                    }
                }
            )
        }
    ) { padding ->
        Column(
            modifier = Modifier.fillMaxSize().padding(padding).padding(horizontal = 16.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            if (reminders.isEmpty()) {
                SowdaEmptyState(
                    icon = Icons.AutoMirrored.Filled.NoteAlt,
                    title = "یادآوری ثبت نشده است",
                    subtitle = "با دکمه + برای خریدهای آینده یادآور بسازید؛ صبح روز سررسید اعلان دریافت می‌کنید."
                )
            } else {
                val todayDay = todayEpochDay()
                LazyColumn(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    items(reminders, key = { it.id }) { reminder ->
                        ReminderRow(
                            reminder = reminder,
                            checklist = viewModel.checklistOf(reminder),
                            isDueToday = reminder.epochDay == todayDay,
                            onToggleDone = { viewModel.toggleDone(reminder) },
                            onDelete = { viewModel.delete(reminder) }
                        )
                    }
                }
            }
        }
    }

    if (showForm) {
        SowdaSheet(title = "یادآور جدید", onDismissRequest = { showForm = false }) {
            Column(
                verticalArrangement = Arrangement.spacedBy(12.dp),
                modifier = Modifier.verticalScroll(rememberScrollState())
            ) {
                SowdaTextField(value = title, onValueChange = { title = it }, label = "عنوان (مثلاً خرید روغن از آفتاب)")
                SowdaTextField(value = buyerName, onValueChange = { buyerName = it }, label = "نام مشتری/تأمین‌کننده (اختیاری)")
                SowdaCard(modifier = Modifier.fillMaxWidth().clickable { showDatePicker = true }) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Filled.CalendarMonth, contentDescription = null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(20.dp))
                        Spacer(Modifier.width(10.dp))
                        Text(JalaliCalendar.formatLong(date), style = MaterialTheme.typography.bodyLarge, fontWeight = FontWeight.Bold, color = surfaces.textPrimary)
                    }
                }
                SowdaTextField(value = note, onValueChange = { note = it }, label = "توضیح (اختیاری)")
                SowdaTextField(value = checklistText, onValueChange = { checklistText = it }, label = "آیتم‌های چک‌لیست — هر خط یک آیتم (اختیاری)")
                errorText?.let { Text(it, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.error) }
                SowdaPrimaryButton(
                    text = "ثبت یادآور",
                    onClick = {
                        if (title.isBlank()) { errorText = "عنوان یادآور را وارد کنید."; return@SowdaPrimaryButton }
                        errorText = null
                        viewModel.addReminder(
                            title = title.trim(),
                            buyerId = null,
                            buyerName = buyerName.trim(),
                            note = note.trim(),
                            checklist = checklistText.lines().map { it.trim() }.filter { it.isNotEmpty() },
                            due = date
                        )
                        title = ""; buyerName = ""; note = ""; checklistText = ""
                        showForm = false
                    },
                    modifier = Modifier.fillMaxWidth()
                )
            }
        }
    }

    if (showDatePicker) {
        SowdaDatePickerSheet(
            initial = date,
            title = "تاریخ یادآور",
            onDateSelected = { date = it; showDatePicker = false },
            onDismissRequest = { showDatePicker = false }
        )
    }
}

@Composable
private fun ReminderRow(
    reminder: PurchaseReminder,
    checklist: List<String>,
    isDueToday: Boolean,
    onToggleDone: () -> Unit,
    onDelete: () -> Unit
) {
    val surfaces = LocalSowdaSurfaces.current
    SowdaCard(modifier = Modifier.fillMaxWidth(), contentPadding = androidx.compose.foundation.layout.PaddingValues(14.dp)) {
        Row(verticalAlignment = Alignment.Top) {
            Box(
                Modifier.size(44.dp).clip(SowdaShapes.Card).neuPressed(surfaces, SowdaShapes.Card),
                contentAlignment = Alignment.Center
            ) {
                Icon(Icons.Filled.Schedule, contentDescription = null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(22.dp))
            }
            Spacer(Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Box(
                        Modifier.size(26.dp).clip(RoundedCornerShape(8.dp))
                            .then(
                                if (reminder.done) Modifier.background(sowdaPrimaryBrush(surfaces), RoundedCornerShape(8.dp))
                                else Modifier.neuPressed(surfaces, RoundedCornerShape(8.dp))
                            )
                            .clickable { onToggleDone() },
                        contentAlignment = Alignment.Center
                    ) {
                        if (reminder.done) {
                            Icon(Icons.Filled.Check, contentDescription = "انجام شد", tint = Color.White, modifier = Modifier.size(16.dp))
                        }
                    }
                    Spacer(Modifier.width(8.dp))
                    Text(
                        reminder.title,
                        style = MaterialTheme.typography.bodyLarge,
                        fontWeight = FontWeight.Bold,
                        color = if (reminder.done) surfaces.textHelper else surfaces.textPrimary,
                        modifier = Modifier.weight(1f)
                    )
                    IconButton(onClick = onDelete, modifier = Modifier.size(32.dp)) {
                        Icon(Icons.Filled.Delete, contentDescription = "حذف یادآور", tint = surfaces.textHelper, modifier = Modifier.size(18.dp))
                    }
                }
                Text(
                    (reminder.dateJalali.ifBlank { JalaliCalendar.format(JalaliCalendar.fromEpochDay(reminder.epochDay)) }) +
                        if (reminder.buyerName.isNotBlank()) " · ${reminder.buyerName}" else "",
                    style = MaterialTheme.typography.bodySmall, color = surfaces.textHelper
                )
                if (isDueToday && !reminder.done) {
                    Spacer(Modifier.height(4.dp))
                    Text(
                        "سررسید امروز — اعلان صبحگاهی ارسال می‌شود",
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.primary
                    )
                }
                if (reminder.note.isNotBlank()) {
                    Text(reminder.note, style = MaterialTheme.typography.bodySmall, color = surfaces.textHelper)
                }
                if (checklist.isNotEmpty()) {
                    Spacer(Modifier.height(8.dp))
                    checklist.forEach { line ->
                        Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.padding(vertical = 2.dp)) {
                            Box(
                                Modifier.size(7.dp).clip(RoundedCornerShape(50))
                                    .background(surfaces.textHelper, RoundedCornerShape(50))
                            )
                            Spacer(Modifier.width(8.dp))
                            Text(line, style = MaterialTheme.typography.bodyMedium, color = surfaces.textPrimary)
                        }
                    }
                }
                if (reminder.done) {
                    Spacer(Modifier.height(4.dp))
                    Text(
                        "انجام شده",
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.secondary
                    )
                }
            }
        }
    }
}

/**
 * Stitch `sowda_product_report` — گزارش فروش کالا: period tabs, totals
 * slab, product rows with profit bars, PDF share/print.
 */
@Composable
fun SowdaProductReportScreen(
    navController: NavHostController,
    viewModel: ReportViewModel = hiltViewModel()
) {
    val surfaces = LocalSowdaSurfaces.current
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val state by viewModel.uiState.collectAsState()
    val products = state.productRows
    val preset = state.preset
    val summary = state.summary
    var isWorking by remember { mutableStateOf(false) }

    val rangeLabel = when (preset) {
        AnalyticsPreset.DAY -> "امروز"
        AnalyticsPreset.WEEK -> "۷ روز اخیر"
        AnalyticsPreset.MONTH -> "این ماه"
        AnalyticsPreset.YEAR -> "امسال"
    }

    Scaffold(
        containerColor = surfaces.canvas,
        topBar = {
            SowdaTopBar(
                title = "گزارش فروش کالا",
                subtitle = "فروش و سود هر کالا در بازه انتخابی",
                onBack = { navController.popBackStack() },
                actions = {
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
                        Box(
                            Modifier.clip(SowdaShapes.Card).neuRaised(surfaces, SowdaShapes.Card, elevation = 4f)
                                .clickable(enabled = !isWorking) {
                                    isWorking = true
                                    scope.launch {
                                        runCatching {
                                            val file = InvoicePdfWriter.createProductReportPdf(
                                                context = context,
                                                rows = products,
                                                rangeLabel = rangeLabel
                                            )
                                            InvoicePdfWriter.sharePdf(context, file, "گزارش فروش کالا")
                                        }
                                        isWorking = false
                                    }
                                }
                                .padding(horizontal = 12.dp, vertical = 8.dp)
                        ) {
                            Text("اشتراک PDF", style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.primary)
                        }
                        Box(
                            Modifier.clip(SowdaShapes.Card).background(sowdaPrimaryBrush(surfaces), SowdaShapes.Card)
                                .clickable(enabled = !isWorking) {
                                    isWorking = true
                                    scope.launch {
                                        runCatching {
                                            val file = InvoicePdfWriter.createProductReportPdf(
                                                context = context,
                                                rows = products,
                                                rangeLabel = rangeLabel
                                            )
                                            InvoicePdfWriter.printPdf(context, file, "گزارش فروش کالا")
                                        }
                                        isWorking = false
                                    }
                                }
                                .padding(horizontal = 12.dp, vertical = 8.dp)
                        ) {
                            Text("چاپ PDF", style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold, color = Color.White)
                        }
                    }
                }
            )
        }
    ) { padding ->
        Column(
            Modifier.fillMaxSize().padding(padding).padding(horizontal = 16.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                listOf(
                    AnalyticsPreset.DAY to "روز",
                    AnalyticsPreset.WEEK to "هفته",
                    AnalyticsPreset.MONTH to "ماه",
                    AnalyticsPreset.YEAR to "سال"
                ).forEach { (value, label) ->
                    SowdaChip(
                        label = label,
                        selected = preset == value,
                        onClick = { viewModel.selectPreset(value) },
                        modifier = Modifier.weight(1f)
                    )
                }
            }

            // Totals slab (sales-invoice aggregates from ReportRepository)
            SowdaCard(modifier = Modifier.fillMaxWidth()) {
                Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    Column(modifier = Modifier.weight(1f), horizontalAlignment = Alignment.CenterHorizontally) {
                        Text("فروش کل", style = MaterialTheme.typography.labelMedium, color = surfaces.textHelper)
                        SowdaMoneyText(summary.salesFinal, big = true)
                    }
                    Column(modifier = Modifier.weight(1f), horizontalAlignment = Alignment.CenterHorizontally) {
                        Text("سود کل", style = MaterialTheme.typography.labelMedium, color = surfaces.textHelper)
                        SowdaMoneyText(summary.profit, big = true, color = MaterialTheme.colorScheme.secondary)
                    }
                    Column(modifier = Modifier.weight(1f), horizontalAlignment = Alignment.CenterHorizontally) {
                        Text("تعداد فاکتور", style = MaterialTheme.typography.labelMedium, color = surfaces.textHelper)
                        Text(summary.invoiceCount.toString().toFaDigits(), style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold, color = surfaces.textPrimary)
                    }
                }
                Spacer(Modifier.height(12.dp))
                SowdaDividerGroove()
                Spacer(Modifier.height(10.dp))
                Text(
                    "فروش بر اساس فاکتورهای فعال این بازه؛ مرجوعی‌ها با علامت منفی در سود لحاظ شده‌اند.",
                    style = MaterialTheme.typography.bodySmall, color = surfaces.textHelper
                )
            }

            if (isWorking || state.isLoading) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    CircularProgressIndicator(Modifier.size(18.dp), strokeWidth = 2.dp)
                    Spacer(Modifier.width(8.dp))
                    Text(if (isWorking) "در حال ساخت PDF…" else "در حال بارگذاری…", style = MaterialTheme.typography.bodySmall, color = surfaces.textHelper)
                }
            }

            if (products.isEmpty() && !state.isLoading) {
                SowdaEmptyState(
                    icon = Icons.Filled.ShoppingCart,
                    title = "در این بازه فروشی ثبت نشده است",
                    subtitle = "با تغییر بازه یا ثبت فاکتور جدید، گزارش کالا به‌روز می‌شود."
                )
            } else {
                val maxProfit = products.maxOfOrNull { kotlin.math.abs(it.profit) }?.coerceAtLeast(1L) ?: 1L
                LazyColumn(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    items(products, key = { it.productName }) { row ->
                        SowdaCard(modifier = Modifier.fillMaxWidth(), contentPadding = androidx.compose.foundation.layout.PaddingValues(14.dp)) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(row.productName, style = MaterialTheme.typography.bodyLarge, fontWeight = FontWeight.Bold, color = surfaces.textPrimary)
                                    var subtitle = "فروش: ${row.soldQty.faQty()} · درآمد: ${row.soldAmount.toFaPrice()}"
                                    if (row.returnedQty > 0.0) {
                                        subtitle += " · مرجوعی: ${row.returnedQty.faQty()}"
                                    }
                                    Text(subtitle, style = MaterialTheme.typography.bodySmall, color = surfaces.textHelper)
                                }
                                Column(horizontalAlignment = Alignment.End) {
                                    Text("سود", style = MaterialTheme.typography.labelSmall, color = surfaces.textHelper)
                                    SowdaMoneyText(row.profit, color = if (row.profit < 0) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.secondary)
                                }
                            }
                            Spacer(Modifier.height(10.dp))
                            Box(
                                Modifier.fillMaxWidth().height(8.dp).clip(RoundedCornerShape(50)).neuPressed(surfaces, RoundedCornerShape(50))
                            ) {
                                val fraction = (kotlin.math.abs(row.profit).toFloat() / maxProfit.toFloat()).coerceIn(0f, 1f)
                                if (fraction > 0f) {
                                    Box(
                                        Modifier.fillMaxWidth(fraction).height(8.dp)
                                            .background(
                                                if (row.profit < 0) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.secondary,
                                                RoundedCornerShape(50)
                                            )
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
