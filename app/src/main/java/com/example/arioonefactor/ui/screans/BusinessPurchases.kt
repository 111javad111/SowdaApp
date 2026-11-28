package com.example.arioonefactor.ui.screans

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.ui.platform.LocalContext
import coil.compose.AsyncImage
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import kotlinx.coroutines.Dispatchers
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
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var existing by remember { mutableStateOf<BusinessPurchase?>(null) }
    var deleting by remember { mutableStateOf<BusinessPurchase?>(null) }
    var attachment by remember { mutableStateOf("") }
    var attachmentError by remember { mutableStateOf<String?>(null) }
    var attachmentBusy by remember { mutableStateOf(false) }
    val imagePicker = rememberLauncherForActivityResult(ActivityResultContracts.GetContent()) { uri ->
        if (uri != null) scope.launch {
            attachmentBusy = true
            runCatching { withContext(Dispatchers.IO) { loadPurchaseAttachment(context, uri) } }
                .onSuccess { attachment = it; attachmentError = null }
                .onFailure { attachmentError = "تصویر خوانده نشد؛ یک تصویر کوچک‌تر انتخاب کنید." }
            attachmentBusy = false
        }
    }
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
            lines.clear(); lines.addAll(checklistToPurchase(reminder.items))
            imported = true
        }
    }
    fun newPurchase() {
        existing = null; title = ""; supplier = ""; customer = ""; date = shamsiToday()
        paid = "0"; payment = "پرداخت‌نشده"; note = ""; attachment = ""
        lines.clear(); lines.add(PurchaseLine()); editing = true; vm.resetError()
    }
    val total = runCatching { lines.fold(0L) { sum, line -> Math.addExact(sum, line.total() ?: 0L) } }.getOrDefault(0L)
    val paidValue = if (payment == "پرداخت‌شده") total.toString() else if (payment == "پرداخت‌نشده") "0" else paid
    Scaffold(topBar = { SowdaTopAppBar(title = { Text(if (editing) "ثبت خرید کاری" else "خریدهای کسب‌وکار") },
        navigationIcon = { SowdaIconButton({ if (editing) { editing = false; vm.resetError() } else onBack() }) { Icon(Icons.AutoMirrored.Filled.ArrowBack, "بازگشت") } },
        actions = { SowdaTextButton({ if (editing) editing = false else newPurchase(); vm.resetError() }) { Text(if (editing) "سوابق" else "خرید جدید") } }) }) { padding ->
        if (!editing) LazyColumn(Modifier.fillMaxSize().padding(padding), contentPadding = PaddingValues(16.dp), verticalArrangement = Arrangement.spacedBy(20.dp)) {
            item { StitchSectionTitle("خریدهای ثبت‌شده", "پرداخت خریدهای جدید به‌صورت هزینه در دفتر نقدی ثبت می‌شود؛ حساب مشتری تغییر نمی‌کند.") }
            if (purchases.isEmpty()) item { StitchWell(Modifier.fillMaxWidth()) { Text("هنوز خریدی ثبت نشده است.") } }
            items(purchases, key = { it.id }) { p ->
                StitchSection(p.title, "${p.supplier} • ${p.date}") {
                    if (p.customer.isNotBlank()) Text("برای سفارش: ${p.customer}")
                    decodeLines(p.items).forEach { line -> Text("${line.name} • ${line.quantity} ${line.unit}", style = MaterialTheme.typography.bodyMedium) }
                    ValueLine("مبلغ خرید", "${p.total.toString().toPriceFormat()} تومان", accent = true)
                    ValueLine("پرداخت‌شده", "${p.paid.toString().toPriceFormat()} تومان")
                    ValueLine("مانده پرداخت به فروشنده", "${(p.total - p.paid).toString().toPriceFormat()} تومان")
                    if (p.note.isNotBlank()) Text(p.note, style = MaterialTheme.typography.bodySmall)
                    if (p.receiptImage.isNotBlank()) AsyncImage(remember(p.receiptImage) { purchaseAttachmentBytes(p.receiptImage) }, "تصویر رسید خرید", Modifier.fillMaxWidth().height(220.dp))
                    SowdaOutlinedButton({
                        existing = p; title = p.title; supplier = p.supplier; customer = p.customer; date = p.date
                        paid = p.paid.toString(); payment = if (p.paid == p.total) "پرداخت‌شده" else if (p.paid == 0L) "پرداخت‌نشده" else "بخشی پرداخت‌شده"
                        note = p.note; attachment = p.receiptImage; lines.clear(); lines.addAll(decodeLines(p.items)); editing = true
                    }, Modifier.fillMaxWidth()) { Text("ویرایش خرید") }
                    SowdaTextButton({ deleting = p }) { Text("حذف خرید", color = MaterialTheme.colorScheme.error) }
                }
            }
        } else Column(Modifier.fillMaxSize().padding(padding).verticalScroll(rememberScrollState()).imePadding().padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(20.dp)) {
            StitchWell(Modifier.fillMaxWidth()) {
                Text("وسایل، ابزار و مواد موردنیاز کسب‌وکارتان را ثبت کنید.")
                Text("قیمت کالا و حساب مشتری تغییر نمی‌کند؛ فقط مبلغ پرداختی در دفتر نقدی به‌عنوان هزینه ثبت می‌شود.", style = MaterialTheme.typography.bodySmall)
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
            StitchSection("تصویر رسید خرید", "نسخهٔ فشرده همراه بکاپ رمزدار ذخیره می‌شود.") {
                if (attachment.isNotBlank()) {
                    AsyncImage(remember(attachment) { purchaseAttachmentBytes(attachment) }, "تصویر رسید", Modifier.fillMaxWidth().height(220.dp))
                    SowdaTextButton({ attachment = "" }) { Text("حذف تصویر") }
                }
                SowdaOutlinedButton({ imagePicker.launch("image/*") }, Modifier.fillMaxWidth(), enabled = !attachmentBusy) { Text(if (attachmentBusy) "در حال آماده‌سازی…" else "انتخاب تصویر رسید") }
                attachmentError?.let { Text(it, color = MaterialTheme.colorScheme.error) }
            }
            if (error != null) Text(error!!, color = MaterialTheme.colorScheme.error)
            SowdaButton({ vm.savePurchase(title, supplier, customer, date, lines.toList(), paidValue, note, existing, attachment) {
                editing = false; existing = null; attachment = ""; title = ""; supplier = ""; customer = ""; lines.clear(); lines.add(PurchaseLine()); note = ""; paid = "0"
            } }, Modifier.fillMaxWidth(), enabled = !busy && !attachmentBusy) { Text(if (busy) "در حال ثبت…" else if (existing == null) "ثبت خرید" else "ذخیره تغییرات خرید") }
            Spacer(Modifier.height(16.dp))
        }
    }
    deleting?.let { purchase ->
        SowdaAlertDialog(onDismissRequest = { deleting = null }, title = { Text("حذف خرید؟") },
            text = { Text("«${purchase.title}»، تصویر رسید و هزینهٔ مرتبط در دفتر نقدی حذف می‌شوند. این کار برگشت‌پذیر نیست.") },
            confirmButton = { SowdaTextButton({ vm.deletePurchase(purchase) { deleting = null } }, enabled = !busy) { Text("حذف خرید") } },
            dismissButton = { SowdaTextButton({ deleting = null }) { Text("انصراف") } })
    }
    if (pickDate) BusinessDatePicker(date, false, { date = it; pickDate = false }, { pickDate = false })
    if (chooseReminder) SowdaAlertDialog(onDismissRequest = { chooseReminder = false }, title = { Text("انتخاب سفارش برای خرید") }, confirmButton = { SowdaTextButton({ chooseReminder = false }) { Text("بستن") } }, text = {
        Column(Modifier.heightIn(max = 360.dp).verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            if (reminders.none { !it.done }) Text("یادآور بازی وجود ندارد.")
            reminders.filter { !it.done }.forEach { reminder ->
                SowdaOutlinedButton({ title = reminder.title; customer = reminder.customer; note = reminder.note
                    lines.clear(); lines.addAll(checklistToPurchase(reminder.items)); chooseReminder = false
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
