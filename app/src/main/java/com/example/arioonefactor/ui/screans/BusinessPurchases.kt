package com.example.arioonefactor.ui.screans

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import com.example.arioonefactor.business.*
import com.example.arioonefactor.ui.components.*
import com.example.arioonefactor.utils.PersianDatePickerDialog
import com.example.arioonefactor.utils.toPriceFormat

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun BusinessPurchases(onBack: () -> Unit, fromReminder: String? = null, vm: BusinessWorkViewModel = hiltViewModel()) {
    val purchases by vm.purchases.collectAsState()
    val reminders by vm.reminders.collectAsState()
    val buyers by vm.buyers.collectAsState(initial = emptyList())
    val error by vm.error.collectAsState()
    val busy by vm.busy.collectAsState()
    var editing by remember { mutableStateOf(true) }
    var title by remember { mutableStateOf("") }
    var supplier by remember { mutableStateOf("") }
    var customer by remember { mutableStateOf("") }
    var date by remember { mutableStateOf(shamsiToday()) }
    var paid by remember { mutableStateOf("0") }
    var payment by remember { mutableStateOf("پرداخت‌نشده") }
    var note by remember { mutableStateOf("") }
    var pickDate by remember { mutableStateOf(false) }
    var chooseReminder by remember { mutableStateOf(false) }
    val lines = remember { mutableStateListOf(PurchaseLine()) }
    var imported by remember { mutableStateOf(false) }
    LaunchedEffect(fromReminder, reminders) {
        if (!imported && fromReminder != null) reminders.firstOrNull { it.id == fromReminder }?.let { reminder ->
            title = reminder.title; customer = reminder.customer; note = reminder.note
            lines.clear(); lines.addAll(reminder.items.lines().filter { it.isNotBlank() }.map { PurchaseLine(name = it) })
            imported = true
        }
    }
    val total = runCatching { lines.fold(0L) { sum, line -> Math.addExact(sum, line.total() ?: 0L) } }.getOrDefault(0L)
    val paidValue = if (payment == "پرداخت‌شده") total.toString() else if (payment == "پرداخت‌نشده") "0" else paid
    Scaffold(topBar = { SowdaTopAppBar(title = { Text(if (editing) "ثبت خرید کاری" else "خریدهای کسب‌وکار") },
        navigationIcon = { SowdaIconButton({ if (editing) { editing = false; vm.resetError() } else onBack() }) { Icon(Icons.AutoMirrored.Filled.ArrowBack, "بازگشت") } },
        actions = { SowdaTextButton({ editing = !editing; vm.resetError() }) { Text(if (editing) "سوابق" else "خرید جدید") } }) }) { padding ->
        if (!editing) LazyColumn(Modifier.fillMaxSize().padding(padding), contentPadding = PaddingValues(16.dp), verticalArrangement = Arrangement.spacedBy(20.dp)) {
            item { StitchSectionTitle("خریدهای ثبت‌شده", "این خریدها مستقل از فروش، مانده مشتری و دفتر دخل و خرج هستند.") }
            if (purchases.isEmpty()) item { StitchWell(Modifier.fillMaxWidth()) { Text("هنوز خریدی ثبت نشده است.") } }
            items(purchases, key = { it.id }) { p ->
                StitchSection(p.title, "${p.supplier} • ${p.date}") {
                    if (p.customer.isNotBlank()) Text("برای سفارش: ${p.customer}")
                    decodeLines(p.items).forEach { line -> Text("${line.name} • ${line.quantity} ${line.unit}", style = MaterialTheme.typography.bodyMedium) }
                    ValueLine("مبلغ خرید", "${p.total.toString().toPriceFormat()} تومان", accent = true)
                    ValueLine("پرداخت‌شده", "${p.paid.toString().toPriceFormat()} تومان")
                    ValueLine("مانده پرداخت به فروشنده", "${(p.total - p.paid).toString().toPriceFormat()} تومان")
                    if (p.note.isNotBlank()) Text(p.note, style = MaterialTheme.typography.bodySmall)
                }
            }
        } else Column(Modifier.fillMaxSize().padding(padding).verticalScroll(rememberScrollState()).imePadding().padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(20.dp)) {
            StitchWell(Modifier.fillMaxWidth()) {
                Text("وسایل، ابزار و مواد موردنیاز کسب‌وکارتان را ثبت کنید.")
                Text("ثبت خرید، قیمت کالا و حساب مشتری را تغییر نمی‌دهد و خودکار در دخل و خرج ثبت نمی‌شود.", style = MaterialTheme.typography.bodySmall)
            }
            StitchSection("اطلاعات خرید") {
                SowdaOutlinedTextField(title, { title = it }, Modifier.fillMaxWidth(), label = { Text("عنوان خرید *") })
                SowdaOutlinedTextField(supplier, { supplier = it }, Modifier.fillMaxWidth(), label = { Text("فروشگاه یا تأمین‌کننده — اختیاری") })
                BusinessCustomerField(customer, { customer = it }, buyers.map { it.buyerName })
                SowdaOutlinedButton({ pickDate = true }, Modifier.fillMaxWidth()) { Text("تاریخ خرید: $date") }
                SowdaOutlinedButton({ chooseReminder = true }, Modifier.fillMaxWidth()) { Text("انتخاب از یادآورهای خرید") }
            }
            StitchSection("اقلام خرید", "مبالغ به تومان") {
                lines.forEachIndexed { index, line ->
                    key(index) {
                        StitchWell(Modifier.fillMaxWidth()) {
                            SowdaOutlinedTextField(line.name, { lines[index] = line.copy(name = it) }, Modifier.fillMaxWidth(), label = { Text("نام قلم ${index + 1} *") })
                            SowdaOutlinedTextField(line.quantity, { lines[index] = line.copy(quantity = it) }, Modifier.fillMaxWidth(), label = { Text("تعداد / مقدار *") }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal), singleLine = true)
                            SowdaOutlinedTextField(line.unit, { lines[index] = line.copy(unit = it) }, Modifier.fillMaxWidth(), label = { Text("واحد") }, singleLine = true)
                            SowdaOutlinedTextField(line.price, { lines[index] = line.copy(price = it) }, Modifier.fillMaxWidth(), label = { Text("قیمت واحد *") }, suffix = { Text("تومان") }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number), singleLine = true)
                            Text("جمع: ${(line.total() ?: 0).toString().toPriceFormat()} تومان", fontWeight = FontWeight.Bold)
                            if (lines.size > 1) SowdaTextButton({ lines.removeAt(index) }) { Icon(Icons.Default.Delete, null); Text("حذف قلم") }
                        }
                    }
                }
                SowdaOutlinedButton({ lines.add(PurchaseLine()) }, Modifier.fillMaxWidth()) { Icon(Icons.Default.Add, null); Text("افزودن قلم خرید") }
            }
            StitchSection("وضعیت پرداخت") {
                listOf("پرداخت‌شده", "بخشی پرداخت‌شده", "پرداخت‌نشده").forEach { label ->
                    StitchPill(label, payment == label, { payment = label }, Modifier.fillMaxWidth())
                }
                if (payment == "بخشی پرداخت‌شده") SowdaOutlinedTextField(paid, { paid = it }, Modifier.fillMaxWidth(), label = { Text("مبلغ پرداختی") }, suffix = { Text("تومان") }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number))
                ValueLine("جمع خرید", "${total.toString().toPriceFormat()} تومان", accent = true)
                ValueLine("مانده پرداخت", "${(total - (com.example.arioonefactor.accounting.AccountingRules.latinDigits(paidValue).toLongOrNull() ?: 0)).toString().toPriceFormat()} تومان")
            }
            SowdaOutlinedTextField(note, { note = it }, Modifier.fillMaxWidth(), label = { Text("یادداشت — اختیاری") }, minLines = 3)
            if (error != null) Text(error!!, color = MaterialTheme.colorScheme.error)
            SowdaButton({ vm.savePurchase(title, supplier, customer, date, lines.toList(), paidValue, note) {
                editing = false; title = ""; supplier = ""; customer = ""; lines.clear(); lines.add(PurchaseLine()); note = ""; paid = "0"
            } }, Modifier.fillMaxWidth(), enabled = !busy) { Text(if (busy) "در حال ثبت…" else "ثبت خرید") }
            Spacer(Modifier.height(16.dp))
        }
    }
    if (pickDate) BusinessDatePicker(date, false, { date = it; pickDate = false }, { pickDate = false })
    if (chooseReminder) SowdaAlertDialog(onDismissRequest = { chooseReminder = false }, title = { Text("انتخاب سفارش برای خرید") }, confirmButton = { SowdaTextButton({ chooseReminder = false }) { Text("بستن") } }, text = {
        Column(Modifier.heightIn(max = 360.dp).verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            if (reminders.none { !it.done }) Text("یادآور بازی وجود ندارد.")
            reminders.filter { !it.done }.forEach { reminder ->
                SowdaOutlinedButton({ title = reminder.title; customer = reminder.customer; note = reminder.note
                    lines.clear(); lines.addAll(reminder.items.lines().filter { it.isNotBlank() }.map { PurchaseLine(name = it) }); chooseReminder = false
                }, Modifier.fillMaxWidth()) { Text(reminder.title) }
            }
        }
    })
}

@Composable
internal fun BusinessCustomerField(value: String, onChange: (String) -> Unit, names: List<String>) {
    var choose by remember { mutableStateOf(false) }
    SowdaOutlinedTextField(value, onChange, Modifier.fillMaxWidth(), label = { Text("برای سفارش مشتری — اختیاری") },
        trailingIcon = { SowdaTextButton({ choose = true }) { Text("انتخاب") } })
    if (choose) SowdaAlertDialog(onDismissRequest = { choose = false }, title = { Text("انتخاب مشتری") },
        confirmButton = { SowdaTextButton({ choose = false }) { Text("بستن") } }, text = {
            Column(Modifier.heightIn(max = 320.dp).verticalScroll(rememberScrollState())) {
                names.forEach { name -> SowdaTextButton({ onChange(name); choose = false }, Modifier.fillMaxWidth()) { Text(name) } }
                if (names.isEmpty()) Text("مشتری ثبت‌شده‌ای وجود ندارد؛ می‌توانید نام را دستی بنویسید.")
            }
        })
}

@Composable
internal fun BusinessDatePicker(date: String, allowFuture: Boolean, onSelected: (String) -> Unit, onDismiss: () -> Unit) {
    val parts = date.split('/').mapNotNull { it.toIntOrNull() }
    val today = shamsiToday().split('/').map { it.toInt() }
    PersianDatePickerDialog(maxYear = today[0] + if (allowFuture) 10 else 0, maxMonth = if (allowFuture) 12 else today[1],
        maxDay = if (allowFuture) 29 else today[2], initialYear = parts.getOrElse(0) { today[0] },
        initialMonth = parts.getOrElse(1) { today[1] }, initialDay = parts.getOrElse(2) { today[2] },
        minYear = 1300, onDateSelected = { y, m, d -> onSelected(String.format(java.util.Locale.US, "%04d/%02d/%02d", y, m, d)) }, onDismissRequest = onDismiss)
}
