package com.example.arioonefactor.ui.screans

import android.content.ClipData
import android.content.Intent
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Share
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.core.content.FileProvider
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.navigation.NavHostController
import com.example.arioonefactor.data.local.db.entities.CashEntry
import com.example.arioonefactor.utils.toPriceFormat
import com.example.arioonefactor.viewModel.CashBookViewModel
import com.example.arioonefactor.viewModel.CashEvent

/** Uses the existing MaterialTheme: no independent palette, font, or print changes. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CashBook(navController: NavHostController, vm: CashBookViewModel = hiltViewModel()) {
    val state by vm.state.collectAsState()
    val busy by vm.busy.collectAsState()
    val formError by vm.formError.collectAsState()
    val snackbar = remember { SnackbarHostState() }
    val context = LocalContext.current
    var query by rememberSaveable { mutableStateOf("") }
    var from by rememberSaveable { mutableStateOf("") }
    var to by rememberSaveable { mutableStateOf("") }
    var kind by rememberSaveable { mutableIntStateOf(-1) }
    var editing by remember { mutableStateOf<CashEntry?>(null) }
    var editorOpen by remember { mutableStateOf(false) }
    var deleting by remember { mutableStateOf<CashEntry?>(null) }

    LaunchedEffect(vm) {
        vm.events.collect { event ->
            when (event) {
                is CashEvent.Message -> snackbar.showSnackbar(event.text)
                is CashEvent.Export -> {
                    try {
                        val uri = FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", event.file)
                        val intent = Intent(Intent.ACTION_SEND).apply {
                            type = "text/csv"
                            putExtra(Intent.EXTRA_STREAM, uri)
                            clipData = ClipData.newRawUri("گزارش مالی", uri)
                            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                        }
                        context.startActivity(Intent.createChooser(intent, "ارسال گزارش مالی"))
                    } catch (_: Exception) { snackbar.showSnackbar("برنامه‌ای برای اشتراک‌گذاری گزارش پیدا نشد") }
                }
            }
        }
    }

    if (editorOpen) CashEntryDialog(
        entry = editing,
        today = vm.today,
        error = formError,
        busy = busy,
        onDismiss = { if (!busy) editorOpen = false },
        onSave = { title, category, amount, income, date, note ->
            vm.save(editing, title, category, amount, income, date, note) { editorOpen = false }
        }
    )
    deleting?.let { entry ->
        AlertDialog(
            onDismissRequest = { deleting = null },
            title = { Text("حذف سند؟") },
            text = { Text("سند «${entry.title}» حذف می‌شود. این کار قابل بازگشت نیست.") },
            confirmButton = { TextButton(enabled = !busy, onClick = { vm.delete(entry); deleting = null }) { Text("حذف") } },
            dismissButton = { TextButton(onClick = { deleting = null }) { Text("انصراف") } }
        )
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("دفتر درآمد و هزینه") },
                navigationIcon = { IconButton(onClick = { navController.popBackStack() }) { Icon(Icons.AutoMirrored.Filled.ArrowBack, "بازگشت") } },
                actions = { IconButton(enabled = !busy, onClick = vm::export) { Icon(Icons.Default.Share, "خروجی CSV از تمام نتایج فیلترشده") } }
            )
        },
        snackbarHost = { SnackbarHost(snackbar) },
        floatingActionButton = {
            FloatingActionButton(onClick = { if (!busy) { vm.resetFormError(); editing = null; editorOpen = true } }) { Icon(Icons.Default.Add, "ثبت درآمد یا هزینه") }
        }
    ) { padding ->
        LazyColumn(
            modifier = Modifier.fillMaxSize().padding(padding),
            contentPadding = PaddingValues(start = 12.dp, end = 12.dp, bottom = 96.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            item(key = "notice") {
                Text("درآمد و هزینه‌های مستقل از فاکتورها؛ پرداخت مشتری را دوباره اینجا ثبت نکنید. همهٔ مبالغ به تومان است.", style = MaterialTheme.typography.bodySmall)
            }
            item(key = "filters") {
                Card(shape = RoundedCornerShape(16.dp)) {
                    Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedTextField(query, { query = it.take(120); vm.search(query) }, Modifier.fillMaxWidth(), label = { Text("جستجوی عنوان، دسته یا یادداشت") }, singleLine = true)
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            CashDateField(from, { from = it }, "از تاریخ", vm.today, Modifier.weight(1f))
                            CashDateField(to, { to = it }, "تا تاریخ", vm.today, Modifier.weight(1f))
                        }
                        TextButton(onClick = { vm.setDates(from, to) }) { Text("اعمال بازه (خالی = همهٔ تاریخ‌ها)") }
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            listOf(-1 to "همه", 1 to "درآمد", 0 to "هزینه").forEach { (value, title) ->
                                FilterChip(selected = kind == value, onClick = { kind = value; vm.setKind(value) }, label = { Text(title) })
                            }
                        }
                    }
                }
            }
            item(key = "summary") {
                Card(shape = RoundedCornerShape(16.dp), colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primaryContainer)) {
                    Column(Modifier.fillMaxWidth().padding(16.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Text("جمع نتایج فیلترشده", style = MaterialTheme.typography.titleMedium)
                        Text("درآمد: ${state.summary.income.toString().toPriceFormat()} تومان")
                        Text("هزینه: ${state.summary.expense.toString().toPriceFormat()} تومان")
                        Text("ماندهٔ این دفتر: ${(state.summary.income - state.summary.expense).toString().toPriceFormat()} تومان")
                        Text("${state.summary.count} سند — مستقل از سود فروش", style = MaterialTheme.typography.bodySmall)
                    }
                }
            }
            if (busy || state.loading) item(key = "loading") { LinearProgressIndicator(Modifier.fillMaxWidth()) }
            if (state.entries.isEmpty() && !state.loading) item(key = "empty") { Text("سندی در این بازه نیست. برای ثبت از دکمهٔ + استفاده کنید.", Modifier.padding(16.dp)) }
            items(state.entries, key = { it.id }) { entry ->
                Card(shape = RoundedCornerShape(16.dp), modifier = Modifier.fillMaxWidth().clickable(enabled = !busy) { vm.resetFormError(); editing = entry; editorOpen = true }) {
                    Row(Modifier.padding(12.dp)) {
                        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            Text(entry.title, style = MaterialTheme.typography.titleMedium)
                            Text("${if (entry.income) "درآمد" else "هزینه"} · ${entry.category} · ${entry.date}", style = MaterialTheme.typography.bodySmall)
                            Text("${entry.amount.toString().toPriceFormat()} تومان", color = MaterialTheme.colorScheme.primary)
                            if (entry.note.isNotBlank()) Text(entry.note, maxLines = 2, style = MaterialTheme.typography.bodySmall)
                        }
                        IconButton(enabled = !busy, onClick = { deleting = entry }) { Icon(Icons.Default.Delete, "حذف ${entry.title}") }
                    }
                }
            }
            if (state.summary.count > 100) item(key = "pages") {
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                    TextButton(enabled = state.page > 0 && !state.loading, onClick = { vm.movePage(-1) }) { Text("قبلی") }
                    Text("صفحهٔ ${state.page + 1}", Modifier.padding(top = 12.dp))
                    TextButton(enabled = (state.page + 1L) * 100 < state.summary.count && !state.loading, onClick = { vm.movePage(1) }) { Text("بعدی") }
                }
            }
        }
    }
}

@Composable
private fun CashEntryDialog(entry: CashEntry?, today: String, error: String?, busy: Boolean, onDismiss: () -> Unit, onSave: (String, String, String, Boolean, String, String) -> Unit) {
    var title by rememberSaveable { mutableStateOf(entry?.title.orEmpty()) }
    var category by rememberSaveable { mutableStateOf(entry?.category ?: "عمومی") }
    var amount by rememberSaveable { mutableStateOf(entry?.amount?.toString().orEmpty()) }
    var income by rememberSaveable { mutableStateOf(entry?.income ?: false) }
    var date by rememberSaveable { mutableStateOf(entry?.date ?: today) }
    var note by rememberSaveable { mutableStateOf(entry?.note.orEmpty()) }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(if (entry == null) "ثبت سند مالی" else "ویرایش سند مالی") },
        text = {
            Column(Modifier.verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    FilterChip(income, { income = true }, label = { Text("درآمد") }, enabled = !busy)
                    FilterChip(!income, { income = false }, label = { Text("هزینه") }, enabled = !busy)
                }
                OutlinedTextField(title, { title = it.take(120) }, label = { Text("عنوان *") }, singleLine = true, enabled = !busy)
                OutlinedTextField(category, { category = it.take(60) }, label = { Text("دسته (اجاره، حقوق، حمل و...) *") }, singleLine = true, enabled = !busy)
                OutlinedTextField(amount, { amount = it.take(16) }, label = { Text("مبلغ به تومان *") }, singleLine = true, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number), enabled = !busy)
                CashDateField(date, { date = it }, "تاریخ شمسی *", today, enabled = !busy)
                OutlinedTextField(note, { note = it.take(1000) }, label = { Text("یادداشت") }, minLines = 2, maxLines = 4, enabled = !busy)
                error?.let { Text(it, color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodySmall) }
                Text("ثبت این سند، ماندهٔ مشتری و اعتبار فاکتورها را تغییر نمی‌دهد.", style = MaterialTheme.typography.bodySmall)
            }
        },
        confirmButton = { TextButton(enabled = !busy, onClick = { onSave(title, category, amount, income, date, note) }) { Text(if (busy) "در حال ذخیره…" else "ذخیره") } },
        dismissButton = { TextButton(enabled = !busy, onClick = onDismiss) { Text("انصراف") } }
    )
}

@Composable
private fun CashDateField(value: String, onChange: (String) -> Unit, label: String, today: String, modifier: Modifier = Modifier, enabled: Boolean = true) {
    var pickerOpen by remember { mutableStateOf(false) }
    if (pickerOpen) {
        val current = today.split('/').map { it.toInt() }
        val selected = com.example.arioonefactor.accounting.AccountingRules.normalizeDate(value)
            .ifBlank { today }.split('/').map { it.toInt() }
        com.example.arioonefactor.utils.PersianDatePickerDialog(
            maxYear = current[0] + 10, maxMonth = 12, maxDay = 30,
            initialYear = selected[0].coerceIn(1300, current[0] + 10),
            initialMonth = selected[1], initialDay = selected[2], minYear = 1300,
            onDateSelected = { year, month, day ->
                onChange(com.example.arioonefactor.accounting.AccountingRules.normalizeDate("$year/$month/$day"))
                pickerOpen = false
            },
            onDismissRequest = { pickerOpen = false }
        )
    }
    OutlinedTextField(
        value, { onChange(it.take(10)) }, modifier,
        label = { Text(label) }, placeholder = { Text("۱۴۰۵/۰۱/۰۱") }, singleLine = true, enabled = enabled,
        trailingIcon = { IconButton(enabled = enabled, onClick = { pickerOpen = true }) { Icon(Icons.Default.CalendarMonth, "انتخاب $label") } }
    )
}
