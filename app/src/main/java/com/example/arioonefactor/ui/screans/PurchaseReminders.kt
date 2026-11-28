package com.example.arioonefactor.ui.screans

import android.Manifest
import android.content.Intent
import android.os.Build
import android.provider.Settings
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import com.example.arioonefactor.business.*
import com.example.arioonefactor.ui.components.*
import java.util.Calendar

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PurchaseReminders(onBack: () -> Unit, openId: String? = null, onPurchase: (String) -> Unit,
    vm: BusinessWorkViewModel = hiltViewModel()) {
    val reminders by vm.reminders.collectAsState()
    var editor by remember { mutableStateOf(openId == null) }
    var selected by remember { mutableStateOf<ShoppingReminder?>(null) }
    var opened by remember { mutableStateOf(false) }
    LaunchedEffect(openId, reminders) {
        if (!opened && openId != null) reminders.firstOrNull { it.id == openId }?.let { selected = it; editor = true; opened = true }
    }
    Scaffold(topBar = { SowdaTopAppBar(title = { Text(if (editor) "یادآور خرید" else "یادآورهای خرید") },
        navigationIcon = { SowdaIconButton({ if (editor) { editor = false; vm.resetError() } else onBack() }) { Icon(Icons.AutoMirrored.Filled.ArrowBack, "بازگشت") } },
        actions = { SowdaTextButton({ selected = null; editor = !editor; vm.resetError() }) { Text(if (editor) "فهرست" else "یادآور جدید") } }) }) { padding ->
        if (editor) key(selected?.id) {
            ShoppingReminderEditor(selected, vm, Modifier.padding(padding)) { editor = false }
        } else LazyColumn(Modifier.fillMaxSize().padding(padding), contentPadding = PaddingValues(16.dp), verticalArrangement = Arrangement.spacedBy(20.dp)) {
            item { StitchSectionTitle("خریدهای پیش رو", "سفارش مشتری را در روز خرید فراموش نکنید.") }
            if (reminders.isEmpty()) item { StitchWell(Modifier.fillMaxWidth()) { Text("هنوز یادآوری ثبت نشده است.") } }
            items(reminders, key = { it.id }) { reminder ->
                StitchSection(reminder.title, if (reminder.done) "✓ خرید انجام شد" else jalaliDisplay(reminder.dueAt)) {
                    if (reminder.customer.isNotBlank()) Text("مشتری: ${reminder.customer}")
                    decodeChecklist(reminder.items).forEachIndexed { index, line ->
                        Row(Modifier.fillMaxWidth(), verticalAlignment = androidx.compose.ui.Alignment.CenterVertically) {
                            SowdaCheckbox(line.checked, { vm.checkItem(reminder, index, it) })
                            Column(Modifier.weight(1f)) {
                                Text("${line.name} • ${line.quantity} ${line.unit}")
                                if (line.note.isNotBlank()) Text(line.note, style = MaterialTheme.typography.bodySmall)
                            }
                        }
                    }
                    if (reminder.note.isNotBlank()) Text(reminder.note, style = MaterialTheme.typography.bodySmall)
                    if (!reminder.done) {
                        SowdaButton({ vm.complete(reminder) }, Modifier.fillMaxWidth()) { Text("خرید انجام شد") }
                        SowdaOutlinedButton({ onPurchase(reminder.id) }, Modifier.fillMaxWidth()) { Text("ثبت خرید برای این سفارش") }
                        SowdaTextButton({ vm.snooze(reminder) }) { Text("تعویق ۱۰ دقیقه") }
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                        SowdaTextButton({ selected = reminder; editor = true; vm.resetError() }) { Text("ویرایش") }
                        SowdaTextButton({ vm.delete(reminder) }) { Text("حذف", color = MaterialTheme.colorScheme.error) }
                    }
                }
            }
        }
    }
}

@Composable
private fun ShoppingReminderEditor(existing: ShoppingReminder?, vm: BusinessWorkViewModel, modifier: Modifier, onSaved: () -> Unit) {
    val context = LocalContext.current
    val buyers by vm.buyers.collectAsState(initial = emptyList())
    val busy by vm.busy.collectAsState()
    val error by vm.error.collectAsState()
    var title by remember { mutableStateOf(existing?.title ?: "") }
    var customer by remember { mutableStateOf(existing?.customer ?: "") }
    val shopping = remember { mutableStateListOf<ShoppingLine>().apply {
        addAll(existing?.let { decodeChecklist(it.items) }?.takeIf { it.isNotEmpty() } ?: listOf(ShoppingLine()))
    } }
    var note by remember { mutableStateOf(existing?.note ?: "") }
    var date by remember { mutableStateOf(existing?.let { jalaliDisplay(it.dueAt).substringBefore(" • ").let(com.example.arioonefactor.accounting.AccountingRules::latinDigits) } ?: shamsiToday()) }
    var hour by remember { mutableStateOf(existing?.hour ?: 9) }
    var minute by remember { mutableStateOf(existing?.minute ?: 0) }
    var repeat by remember { mutableStateOf(!existing?.weekdays.isNullOrBlank()) }
    var days by remember { mutableStateOf(existing?.weekdays.orEmpty().split(',').mapNotNull { it.toIntOrNull() }.toSet()) }
    var datePicker by remember { mutableStateOf(false) }
    var timePicker by remember { mutableStateOf(false) }
    var notifications by remember { mutableStateOf(canShowShoppingNotifications(context)) }
    var exact by remember { mutableStateOf(canScheduleExactShoppingAlarms(context)) }
    var batteryRestricted by remember { mutableStateOf(false) }
    val permission = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { notifications = canShowShoppingNotifications(context) }
    val lifecycle = androidx.lifecycle.compose.LocalLifecycleOwner.current
    DisposableEffect(lifecycle) {
        val observer = androidx.lifecycle.LifecycleEventObserver { _, event ->
            if (event == androidx.lifecycle.Lifecycle.Event.ON_RESUME) {
                notifications = canShowShoppingNotifications(context)
                exact = canScheduleExactShoppingAlarms(context)
                batteryRestricted = (context.getSystemService(android.content.Context.POWER_SERVICE) as android.os.PowerManager).isIgnoringBatteryOptimizations(context.packageName).not()
                if (notifications) vm.reschedule()
            }
        }
        lifecycle.lifecycle.addObserver(observer)
        onDispose { lifecycle.lifecycle.removeObserver(observer) }
    }
    Column(modifier.fillMaxSize().verticalScroll(rememberScrollState()).imePadding().padding(16.dp), verticalArrangement = Arrangement.spacedBy(20.dp)) {
        StitchWell(Modifier.fillMaxWidth()) { Text("روز خرید، وسایل سفارش مشتری را فراموش نکنید.") }
        StitchSection("جزئیات خرید موردنیاز") {
            SowdaOutlinedTextField(title, { title = it }, Modifier.fillMaxWidth(), label = { Text("عنوان یادآور *") }, placeholder = { Text("مثلاً خرید لوازم سفارش مشتری") })
            BusinessCustomerField(customer, { customer = it }, buyers.map { it.buyerName })
            StitchSectionTitle("اقلام خرید و چک‌لیست کالا", "${shopping.size} قلم • نام، مقدار، واحد و توضیح هر قلم")
            shopping.forEachIndexed { index, line ->
                StitchWell(Modifier.fillMaxWidth()) {
                    Row(verticalAlignment = androidx.compose.ui.Alignment.CenterVertically) {
                        SowdaCheckbox(line.checked, { shopping[index] = line.copy(checked = it) })
                        Text("قلم ${index + 1}${if (line.checked) " • تهیه شد" else ""}")
                    }
                    SowdaOutlinedTextField(line.name, { shopping[index] = line.copy(name = it) }, Modifier.fillMaxWidth(), label = { Text("نام کالا *") })
                    SowdaOutlinedTextField(line.quantity, { shopping[index] = line.copy(quantity = it) }, Modifier.fillMaxWidth(), label = { Text("تعداد / مقدار") }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal))
                    SowdaOutlinedTextField(line.unit, { shopping[index] = line.copy(unit = it) }, Modifier.fillMaxWidth(), label = { Text("واحد") })
                    SowdaOutlinedTextField(line.note, { shopping[index] = line.copy(note = it) }, Modifier.fillMaxWidth(), label = { Text("توضیح قلم — اختیاری") })
                    if (shopping.size > 1) SowdaTextButton({ shopping.removeAt(index) }) { Text("حذف قلم") }
                }
            }
            SowdaOutlinedButton({ shopping.add(ShoppingLine()) }, Modifier.fillMaxWidth()) { Text("افزودن مورد به لیست خرید") }
            SowdaOutlinedTextField(note, { note = it }, Modifier.fillMaxWidth(), label = { Text("توضیح سفارش — اختیاری") }, minLines = 2)
        }
        StitchSection("تاریخ و ساعت یادآوری") {
            StitchPill("فقط یک‌بار", !repeat, { repeat = false }, Modifier.fillMaxWidth())
            StitchPill("روزهای مشخص هفته", repeat, { repeat = true }, Modifier.fillMaxWidth())
            if (repeat) {
                val weekdays = listOf(Calendar.SATURDAY to "شنبه", Calendar.SUNDAY to "یکشنبه", Calendar.MONDAY to "دوشنبه", Calendar.TUESDAY to "سه‌شنبه", Calendar.WEDNESDAY to "چهارشنبه", Calendar.THURSDAY to "پنجشنبه", Calendar.FRIDAY to "جمعه")
                weekdays.forEach { (day, label) -> StitchPill(label, day in days, { days = if (day in days) days - day else days + day }, Modifier.fillMaxWidth()) }
                Text("تا زمانی که «خرید انجام شد» را بزنید، در روزهای انتخاب‌شده تکرار می‌شود.", style = MaterialTheme.typography.bodySmall)
            } else SowdaOutlinedButton({ datePicker = true }, Modifier.fillMaxWidth()) { Text("تاریخ یادآوری: $date") }
            SowdaOutlinedButton({ timePicker = true }, Modifier.fillMaxWidth()) { Text(String.format(java.util.Locale.US, "ساعت یادآوری: %02d:%02d", hour, minute)) }
            val next = if (repeat) nextShoppingDay(System.currentTimeMillis(), days, hour, minute) else jalaliTimestamp(date, hour, minute)
            if (next != null) Text("یادآوری بعدی: ${jalaliDisplay(next)}", color = MaterialTheme.colorScheme.primary)
        }
        if (!notifications) StitchSection("اعلان‌ها فعال نیستند") {
            Text("یادآور ذخیره می‌شود، اما برای دریافت هشدار باید اجازهٔ اعلان‌ها را فعال کنید.", style = MaterialTheme.typography.bodySmall)
            SowdaOutlinedButton({
                if (Build.VERSION.SDK_INT >= 33 && androidx.core.content.ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) != android.content.pm.PackageManager.PERMISSION_GRANTED) permission.launch(Manifest.permission.POST_NOTIFICATIONS)
                else context.startActivity(Intent(Settings.ACTION_APP_NOTIFICATION_SETTINGS).putExtra(Settings.EXTRA_APP_PACKAGE, context.packageName))
            }) { Text("فعال‌سازی اعلان‌ها") }
        }
        StitchSection("پیش‌نمایش اعلان روی گوشی", "سودا • یادآور خرید") {
            Text("وقت خرید سفارش مشتری است", fontWeight = androidx.compose.ui.text.font.FontWeight.Bold)
            Text(title.ifBlank { "عنوان سفارش شما" })
            if (customer.isNotBlank()) Text(customer)
            Text(reminderChecklistText(encodeChecklist(shopping)))
            Text("مشاهده لیست • تعویق ۱۰ دقیقه • خرید انجام شد", style = MaterialTheme.typography.bodySmall)
        }
        StitchSection("وضعیت یادآوری سیستم") {
            Text(if (notifications) "✓ اعلان‌ها فعال‌اند" else "⚠ اجازهٔ اعلان لازم است")
            Text(if (exact) "✓ زمان‌بندی دقیق فعال است" else "⚠ اجازهٔ هشدار دقیق غیرفعال است؛ ارسال ممکن است دیر شود")
            if (!exact && Build.VERSION.SDK_INT >= 31) SowdaOutlinedButton({
                runCatching { context.startActivity(Intent(Settings.ACTION_REQUEST_SCHEDULE_EXACT_ALARM, android.net.Uri.parse("package:${context.packageName}"))) }
            }, Modifier.fillMaxWidth()) { Text("اجازهٔ هشدار دقیق") }
            if (batteryRestricted) {
                Text("برای گوشی‌هایی که فعالیت پس‌زمینه را می‌بندند، در تنظیمات باتری حالت بدون محدودیت را انتخاب کنید.", style = MaterialTheme.typography.bodySmall)
                SowdaOutlinedButton({
                    runCatching { context.startActivity(Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS, android.net.Uri.parse("package:${context.packageName}"))) }
                }, Modifier.fillMaxWidth()) { Text("تنظیمات باتری برنامه") }
            }
            Text("بستن عادی برنامه مانع هشدار نیست. توقف اجباری (Force stop)، خاموش بودن گوشی و محدودیت سازنده می‌توانند مانع شوند. پس از توقف اجباری برنامه را دوباره باز کنید.", style = MaterialTheme.typography.bodySmall)
        }
        if (error != null) Text(error!!, color = MaterialTheme.colorScheme.error)
        SowdaButton({
            if (repeat && days.isEmpty()) { /* validation below remains visible */ }
            else vm.saveReminder(existing, title, customer, encodeChecklist(shopping), note, date, hour, minute, if (repeat) days else emptySet(), onSaved)
        }, Modifier.fillMaxWidth(), enabled = !busy && (!repeat || days.isNotEmpty())) { Text(if (busy) "در حال ذخیره…" else "ذخیره یادآور") }
        if (repeat && days.isEmpty()) Text("حداقل یک روز هفته انتخاب کنید.", color = MaterialTheme.colorScheme.error)
        Spacer(Modifier.height(16.dp))
    }
    if (datePicker) BusinessDatePicker(date, true, { date = it; datePicker = false }, { datePicker = false })
    if (timePicker) {
        var h by remember { mutableStateOf(hour.toString()) }; var m by remember { mutableStateOf(minute.toString()) }
        val hh = com.example.arioonefactor.accounting.AccountingRules.latinDigits(h).toIntOrNull()
        val mm = com.example.arioonefactor.accounting.AccountingRules.latinDigits(m).toIntOrNull()
        val valid = hh != null && hh in 0..23 && mm != null && mm in 0..59
        SowdaAlertDialog(onDismissRequest = { timePicker = false }, title = { Text("انتخاب ساعت — ۲۴ ساعته") },
            confirmButton = { SowdaButton({ hour = hh!!; minute = mm!!; timePicker = false }, enabled = valid) { Text("تأیید ساعت") } },
            dismissButton = { SowdaTextButton({ timePicker = false }) { Text("انصراف") } }, text = {
                Column(verticalArrangement = Arrangement.spacedBy(16.dp)) {
                    SowdaOutlinedTextField(h, { h = it.take(2) }, label = { Text("ساعت — ۰ تا ۲۳") }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number), singleLine = true, isError = hh == null || hh !in 0..23)
                    SowdaOutlinedTextField(m, { m = it.take(2) }, label = { Text("دقیقه — ۰ تا ۵۹") }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number), singleLine = true, isError = mm == null || mm !in 0..59)
                }
            })
    }
}
