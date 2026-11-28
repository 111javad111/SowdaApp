package com.example.arioonefactor.ui.screans

import com.example.arioonefactor.ui.components.SowdaAlertDialog
import com.example.arioonefactor.ui.components.SowdaFilterChip
import com.example.arioonefactor.ui.components.SowdaFloatingActionButton
import com.example.arioonefactor.ui.components.SowdaIconButton
import com.example.arioonefactor.ui.components.SowdaOutlinedTextField
import com.example.arioonefactor.ui.components.SowdaTextButton
import com.example.arioonefactor.ui.components.SowdaTopAppBar

import com.example.arioonefactor.ui.components.*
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
    var filtersExpanded by rememberSaveable { mutableStateOf(false) }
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
        SowdaAlertDialog(
            onDismissRequest = { deleting = null },
            containerColor = MaterialTheme.colorScheme.surface,
            title = { Text("حذف سند؟") },
            text = { Text("سند «${entry.title}» حذف می‌شود. این کار قابل بازگشت نیست.") },
            confirmButton = { SowdaTextButton(enabled = !busy, onClick = { vm.delete(entry); deleting = null }) { Text("حذف") } },
            dismissButton = { SowdaTextButton(onClick = { deleting = null }) { Text("انصراف") } }
        )
    }

    Scaffold(
        topBar = {
            SowdaTopAppBar(
                title = { Text("درآمد و هزینه", style = MaterialTheme.typography.titleMedium) },
                colors = TopAppBarDefaults.topAppBarColors(containerColor = MaterialTheme.colorScheme.background),
                navigationIcon = { SowdaIconButton(onClick = { navController.popBackStack() }) { Icon(Icons.AutoMirrored.Filled.ArrowBack, "بازگشت") } },
                actions = { SowdaIconButton(enabled = !busy, onClick = vm::export) { Icon(Icons.Default.Share, "خروجی CSV از تمام نتایج فیلترشده") } }
            )
        },
        containerColor = MaterialTheme.colorScheme.background,
        snackbarHost = { SnackbarHost(snackbar) },
        floatingActionButton = {
            SowdaFloatingActionButton(containerColor = MaterialTheme.colorScheme.primary, contentColor = MaterialTheme.colorScheme.onPrimary, onClick = { if (!busy) { vm.resetFormError(); editing = null; editorOpen = true } }) { Icon(Icons.Default.Add, "ثبت درآمد یا هزینه") }
        }
    ) { padding ->
        LazyColumn(
            modifier = Modifier.fillMaxSize().padding(padding),
            contentPadding = PaddingValues(start = 12.dp, end = 12.dp, bottom = 96.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            item(key = "notice") {
                Text("درآمد و هزینه‌های مستقل از فاکتورها؛ پرداخت مشتری را دوباره اینجا ثبت نکنید. همهٔ مبالغ به تومان است.", style = MaterialTheme.typography.bodySmall)
            }
            item(key = "filters") {
                SoftCard(Modifier.fillMaxWidth()) {
                    Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        SowdaTextButton(onClick = { filtersExpanded = !filtersExpanded }, modifier = Modifier.fillMaxWidth()) {
                            Text(if (filtersExpanded) "بستن جست‌وجو و بازه" else "جست‌وجو و انتخاب بازهٔ زمانی")
                        }
                        if (filtersExpanded) {
                        SowdaOutlinedTextField(query, { query = it.take(120); vm.search(query) }, Modifier.fillMaxWidth(), label = { Text("جستجوی عنوان، دسته یا یادداشت") }, singleLine = true, colors = sowdaFieldColors())
                        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            CashDateField(from, { from = it }, "از تاریخ", vm.today, Modifier.fillMaxWidth())
                            CashDateField(to, { to = it }, "تا تاریخ", vm.today, Modifier.fillMaxWidth())
                        }
                        SowdaTextButton(onClick = { if (vm.setDates(from, to)) filtersExpanded = false }) { Text("اعمال بازه (خالی = همهٔ تاریخ‌ها)") }
                        }
                        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            listOf(-1 to "همه", 1 to "درآمد", 0 to "هزینه").forEach { (value, title) ->
                                SowdaFilterChip(colors = sowdaChipColors(), selected = kind == value, onClick = { kind = value; vm.setKind(value) }, label = { Text(title) })
                            }
                        }
                    }
                }
            }
            item(key = "summary") {
                SoftCard(Modifier.fillMaxWidth()) {
                    Column(Modifier.fillMaxWidth().padding(16.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Text("ماندهٔ دفتر در بازهٔ انتخابی", style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurface.copy(alpha = .82f))
                        Text("${(state.summary.income - state.summary.expense).toString().toPriceFormat()} تومان",
                            style = MaterialTheme.typography.titleLarge, color = MaterialTheme.colorScheme.primary)
                        HorizontalDivider(Modifier.padding(vertical = 6.dp), color = MaterialTheme.colorScheme.onSurface.copy(alpha = .08f))
                        ValueLine("درآمد", "${state.summary.income.toString().toPriceFormat()} تومان")
                        ValueLine("هزینه", "${state.summary.expense.toString().toPriceFormat()} تومان")
                        Text("${state.summary.count} سند • مستقل از سود فروش", style = MaterialTheme.typography.bodySmall)

                    }
                }
            }
            if (busy || state.loading) item(key = "loading") { LinearProgressIndicator(Modifier.fillMaxWidth()) }
            if (state.entries.isEmpty() && !state.loading) item(key = "empty") { Text("سندی در این بازه نیست. برای ثبت از دکمهٔ + استفاده کنید.", Modifier.padding(16.dp)) }
            items(state.entries, key = { it.id }) { entry ->
                SoftCard(Modifier.fillMaxWidth().clickable(enabled = !busy) { vm.resetFormError(); editing = entry; editorOpen = true }) {
                    Row(Modifier.padding(12.dp)) {
                        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            Text(entry.title, style = MaterialTheme.typography.titleMedium)
                            Text("${if (entry.income) "درآمد" else "هزینه"} · ${entry.category} · ${entry.date}", style = MaterialTheme.typography.bodySmall)
                            Text("${entry.amount.toString().toPriceFormat()} تومان", color = MaterialTheme.colorScheme.primary)
                            if (entry.note.isNotBlank()) Text(entry.note, maxLines = 2, style = MaterialTheme.typography.bodySmall)
                        }
                        SowdaIconButton(enabled = !busy, onClick = { deleting = entry }) { Icon(Icons.Default.Delete, "حذف ${entry.title}") }
                    }
                }
            }
            if (state.summary.count > 100) item(key = "pages") {
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                    SowdaTextButton(enabled = state.page > 0 && !state.loading, onClick = { vm.movePage(-1) }) { Text("قبلی") }
                    Text("صفحهٔ ${state.page + 1}", Modifier.padding(top = 12.dp))
                    SowdaTextButton(enabled = (state.page + 1L) * 100 < state.summary.count && !state.loading, onClick = { vm.movePage(1) }) { Text("بعدی") }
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
    SowdaAlertDialog(
        onDismissRequest = onDismiss,
        containerColor = MaterialTheme.colorScheme.surface,
        title = { Text(if (entry == null) "ثبت سند مالی" else "ویرایش سند مالی") },
        text = {
            Column(Modifier.verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    SowdaFilterChip(colors = sowdaChipColors(), selected = income, onClick = { income = true }, label = { Text("درآمد") }, enabled = !busy)
                    SowdaFilterChip(colors = sowdaChipColors(), selected = !income, onClick = { income = false }, label = { Text("هزینه") }, enabled = !busy)
                }
                SowdaOutlinedTextField(title, { title = it.take(120) }, label = { Text("عنوان *") }, singleLine = true, enabled = !busy, colors = sowdaFieldColors())
                SowdaOutlinedTextField(category, { category = it.take(60) }, label = { Text("دسته (اجاره، حقوق، حمل و...) *") }, singleLine = true, enabled = !busy, colors = sowdaFieldColors())
                SowdaOutlinedTextField(amount, { amount = it.take(16) }, label = { Text("مبلغ به تومان *") }, singleLine = true, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number), enabled = !busy, colors = sowdaFieldColors())
                CashDateField(date, { date = it }, "تاریخ شمسی *", today, enabled = !busy)
                SowdaOutlinedTextField(note, { note = it.take(1000) }, label = { Text("یادداشت") }, minLines = 2, maxLines = 4, enabled = !busy, colors = sowdaFieldColors())
                error?.let { Text(it, color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodySmall) }
                Text("ثبت این سند، ماندهٔ مشتری و اعتبار فاکتورها را تغییر نمی‌دهد.", style = MaterialTheme.typography.bodySmall)
            }
        },
        confirmButton = { SowdaTextButton(enabled = !busy, onClick = { onSave(title, category, amount, income, date, note) }) { Text(if (busy) "در حال ذخیره…" else "ذخیره") } },
        dismissButton = { SowdaTextButton(enabled = !busy, onClick = onDismiss) { Text("انصراف") } }
    )
}

@Composable
fun CashDateField(value: String, onChange: (String) -> Unit, label: String, today: String, modifier: Modifier = Modifier, enabled: Boolean = true) {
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
    SowdaOutlinedTextField(
        value, { onChange(it.take(10)) }, modifier,
        label = { Text(label) }, placeholder = { Text("۱۴۰۵/۰۱/۰۱") }, singleLine = true, enabled = enabled, colors = sowdaFieldColors(),
        trailingIcon = { SowdaIconButton(enabled = enabled, onClick = { pickerOpen = true }) { Icon(Icons.Default.CalendarMonth, "انتخاب $label") } }
    )
}
