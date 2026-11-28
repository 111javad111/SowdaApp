package com.example.arioonefactor.ui.components

import android.content.Intent
import android.graphics.pdf.PdfDocument
import android.text.Layout
import android.text.StaticLayout
import android.text.TextPaint
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import com.example.arioonefactor.accounting.AccountingRules
import com.example.arioonefactor.data.local.db.entities.Receipt
import com.example.arioonefactor.data.local.db.entities.ReceiptItem
import com.example.arioonefactor.ui.screans.shamsiToday
import com.example.arioonefactor.utils.toPriceFormat
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

/** All values describe the selected period, never the customer's accumulated balance. */
@Composable
fun StitchSalesReport(items: List<ReceiptItem>, receipts: List<Receipt>) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var period by remember { mutableStateOf("ماهانه") }
    var offset by remember { mutableIntStateOf(0) }
    var busy by remember { mutableStateOf(false) }
    var message by remember { mutableStateOf<String?>(null) }
    val today = shamsiToday()
    val range = remember(today, period, offset) {
        val cal = android.icu.util.Calendar.getInstance(android.icu.util.ULocale("fa_IR@calendar=persian"))
        val formatter = android.icu.text.SimpleDateFormat("yyyy/MM/dd", android.icu.util.ULocale("en_US@calendar=persian"))
        when (period) {
            "روزانه" -> cal.add(android.icu.util.Calendar.DATE, offset)
            "هفتگی" -> { cal.add(android.icu.util.Calendar.DATE, offset * 7); cal.add(android.icu.util.Calendar.DATE, -6) }
            "سالانه" -> { cal.add(android.icu.util.Calendar.YEAR, offset); cal.set(android.icu.util.Calendar.MONTH, 0); cal.set(android.icu.util.Calendar.DAY_OF_MONTH, 1) }
            else -> { cal.add(android.icu.util.Calendar.MONTH, offset); cal.set(android.icu.util.Calendar.DAY_OF_MONTH, 1) }
        }
        val start = formatter.format(cal.time)
        when (period) {
            "هفتگی" -> cal.add(android.icu.util.Calendar.DATE, 6)
            "سالانه" -> { cal.add(android.icu.util.Calendar.YEAR, 1); cal.add(android.icu.util.Calendar.DATE, -1) }
            "ماهانه" -> { cal.add(android.icu.util.Calendar.MONTH, 1); cal.add(android.icu.util.Calendar.DATE, -1) }
        }
        start to formatter.format(cal.time)
    }
    val selectedItems = remember(items, range) { items.filter { AccountingRules.normalizeDate(it.date) in range.first..range.second } }
    val selectedReceipts = remember(receipts, range) { receipts.filter { AccountingRules.normalizeDate(it.date) in range.first..range.second } }
    val gross = remember(selectedItems) { selectedItems.filterNot { it.returned }.sumOf { it.totalPrice } }
    val returned = remember(selectedItems) { selectedItems.filter { it.returned }.sumOf { it.totalPrice } }
    val profit = remember(selectedItems) { selectedItems.sumOf { it.profit } }
    val discount = remember(selectedReceipts) { selectedReceipts.sumOf { it.disCount } }
    val total = remember(selectedReceipts) { selectedReceipts.sumOf { it.totalAmount } }
    val paid = remember(selectedReceipts) { selectedReceipts.sumOf { it.paymentAmount } }
    val summary = "گزارش فروش سودا\nاز ${range.first} تا ${range.second}\n" + listOf(
        "فروش ناخالص اقلام" to gross, "مرجوعی اقلام" to returned, "تخفیف فاکتورها" to discount,
        "فروش خالص اقلام پیش از تخفیف و مالیات" to (gross - returned),
        "مبلغ نهایی فاکتورها با تخفیف، مالیات و اجرت" to total,
        "پرداخت هنگام صدور فاکتور" to paid, "سود ناخالص اقلام" to profit
    ).joinToString("\n") { "${it.first}: ${it.second.toString().toPriceFormat()} تومان" } +
        "\n${selectedReceipts.size} فاکتور\nسود اقلام، سود خالص کسب‌وکار نیست؛ هزینه‌های جاری از آن کسر نشده‌اند."
    var exportText by remember { mutableStateOf("") }
    val csv = rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument("text/csv")) { uri ->
        if (uri != null) scope.launch {
            busy = true
            runCatching { withContext(Dispatchers.IO) { context.contentResolver.openOutputStream(uri)?.use { it.write(exportText.toByteArray(Charsets.UTF_8)) } ?: error("Cannot open output") } }
                .onSuccess { message = "فایل گزارش ذخیره شد." }.onFailure { message = "ذخیرهٔ فایل انجام نشد." }
            busy = false
        }
    }
    val pdf = rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument("application/pdf")) { uri ->
        if (uri != null) scope.launch {
            busy = true
            runCatching { withContext(Dispatchers.IO) {
                val document = PdfDocument()
                try {
                    val page = document.startPage(PdfDocument.PageInfo.Builder(595, 842, 1).create())
                    page.canvas.drawColor(android.graphics.Color.WHITE)
                    val paint = TextPaint(android.graphics.Paint.ANTI_ALIAS_FLAG).apply { textSize = 15f; color = android.graphics.Color.BLACK }
                    val layout = StaticLayout.Builder.obtain(exportText, 0, exportText.length, paint, 515)
                        .setAlignment(Layout.Alignment.ALIGN_NORMAL).setTextDirection(android.text.TextDirectionHeuristics.RTL)
                        .setLineSpacing(9f, 1f).build()
                    page.canvas.save(); page.canvas.translate(40f, 40f); layout.draw(page.canvas); page.canvas.restore()
                    document.finishPage(page)
                    context.contentResolver.openOutputStream(uri)?.use { stream -> document.writeTo(stream) } ?: error("Cannot open output")
                } finally { document.close() }
            } }.onSuccess { message = "PDF خلاصه ذخیره شد." }.onFailure { message = "ساخت PDF انجام نشد." }
            busy = false
        }
    }
    StitchSection("تراز تحلیلی فروش", "${range.first} تا ${range.second}", Modifier.padding(16.dp)) {
        Row(Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()).padding(vertical = 4.dp), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            listOf("روزانه", "هفتگی", "ماهانه", "سالانه").forEach { label -> StitchPill(label, period == label, { period = label; offset = 0 }) }
        }
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            SowdaTextButton({ offset-- }, Modifier.weight(1f)) { Text("دوره قبل") }
            SowdaTextButton({ offset = 0 }, Modifier.weight(1f)) { Text("دوره جاری") }
            SowdaTextButton({ offset++ }, Modifier.weight(1f), enabled = offset < 0) { Text("دوره بعد") }
        }
        ValueLine("فروش ناخالص / مرجوعی اقلام", "${gross.toString().toPriceFormat()} / ${returned.toString().toPriceFormat()} تومان")
        ValueLine("تخفیف فاکتورها", "${discount.toString().toPriceFormat()} تومان")
        StitchMetric("فروش خالص اقلام (پیش از تخفیف و مالیات)", "${(gross - returned).toString().toPriceFormat()} تومان", Modifier.fillMaxWidth())
        ValueLine("مبلغ فاکتورها با تخفیف، مالیات و اجرت", "${total.toString().toPriceFormat()} تومان", accent = true)
        ValueLine("سود ناخالص اقلام", "${profit.toString().toPriceFormat()} تومان")
        Text("${selectedReceipts.size} فاکتور • سود اقلام، سود خالص کسب‌وکار نیست؛ هزینه‌های جاری از آن کسر نشده‌اند.", style = MaterialTheme.typography.bodySmall)
        SowdaOutlinedButton({
            fun cell(value: String): String = "\"" + (if (value.startsWith("=") || value.startsWith("+") || value.startsWith("-") || value.startsWith("@")) "'" else "") + value.replace("\"", "\"\"") + "\""
            exportText = "\uFEFF" + listOf("تاریخ,شماره فاکتور,مشتری,مبلغ فاکتور,پرداخت هنگام صدور,تخفیف")
                .plus(selectedReceipts.map { listOf(it.date, it.recNum, it.buyerName, it.totalAmount.toString(), it.paymentAmount.toString(), it.disCount.toString()).joinToString(",", transform = ::cell) }).joinToString("\r\n")
            csv.launch("Sowda-Sales-${range.first.replace('/', '-')}.csv")
        }, Modifier.fillMaxWidth(), enabled = !busy) { Text("خروجی اکسل (CSV فاکتورها)") }
        SowdaOutlinedButton({ exportText = summary; pdf.launch("Sowda-Summary.pdf") }, Modifier.fillMaxWidth(), enabled = !busy) { Text("ذخیره PDF خلاصه گزارش") }
        SowdaOutlinedButton({
            runCatching { context.startActivity(Intent.createChooser(Intent(Intent.ACTION_SEND).setType("text/plain").putExtra(Intent.EXTRA_TEXT, summary), "اشتراک خلاصه فروش")) }
        }, Modifier.fillMaxWidth()) { Text("اشتراک خلاصه") }
        message?.let { Text(it, color = MaterialTheme.colorScheme.primary) }
    }
}
