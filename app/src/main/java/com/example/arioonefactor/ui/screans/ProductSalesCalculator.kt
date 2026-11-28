package com.example.arioonefactor.ui.screans

import com.example.arioonefactor.ui.components.SowdaButton
import com.example.arioonefactor.ui.components.SowdaOutlinedTextField
import com.example.arioonefactor.ui.components.SowdaTextButton

import androidx.compose.foundation.layout.*
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Calculate
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.arioonefactor.accounting.AccountingRules
import com.example.arioonefactor.accounting.SalesAnalytics
import com.example.arioonefactor.base.PersianDate
import com.example.arioonefactor.data.local.db.entities.ReceiptItem
import com.example.arioonefactor.ui.components.*
import com.example.arioonefactor.utils.toPriceFormat
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

@Composable
fun ProductSalesCalculator(items: List<ReceiptItem>) {
    val today = PersianDate().today()
    var from by rememberSaveable { mutableStateOf(today.take(7) + "/01") }
    var to by rememberSaveable { mutableStateOf(today) }
    var appliedFrom by rememberSaveable { mutableStateOf(from) }
    var appliedTo by rememberSaveable { mutableStateOf(to) }
    var query by rememberSaveable { mutableStateOf("") }
    var expanded by rememberSaveable { mutableStateOf(false) }
    var error by remember { mutableStateOf<String?>(null) }
    var limit by rememberSaveable { mutableIntStateOf(5) }
    val totals by produceState(emptyList<SalesAnalytics.ProductTotal>(), items, appliedFrom, appliedTo) {
        value = withContext(Dispatchers.Default) { SalesAnalytics.products(items, appliedFrom, appliedTo) }
    }
    val visible = remember(totals, query) { totals.filter { it.name.contains(query.trim(), ignoreCase = true) } }
    fun apply(start: String, end: String) {
        val first = AccountingRules.normalizeDate(start)
        val last = AccountingRules.normalizeDate(end)
        if (first.isBlank() || last.isBlank() || first > last) error = "تاریخ یا ترتیب بازه معتبر نیست"
        else { from = first; to = last; appliedFrom = first; appliedTo = last; error = null; limit = 5 }
    }
    SoftCard(Modifier.fillMaxWidth().padding(10.dp)) {
        SowdaTextButton(onClick = { expanded = !expanded }, modifier = Modifier.fillMaxWidth()) {
            Icon(Icons.Default.Calculate, null)
            Spacer(Modifier.width(8.dp))
            Text("محاسبهٔ فروش هر محصول", style = MaterialTheme.typography.titleSmall)
        }
        if (expanded) Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(16.dp)) {
            FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                listOf("امروز", "۷ روز", "ماه", "سال", "همه").forEach { label ->
                    SowdaTextButton(onClick = {
                        val start = when (label) {
                            "امروز" -> today
                            "۷ روز" -> shamsiAddDays(today, -6)
                            "ماه" -> today.take(7) + "/01"
                            "سال" -> today.take(4) + "/01/01"
                            else -> items.map { AccountingRules.normalizeDate(it.date) }.filter { it.isNotBlank() }.minOrNull() ?: today
                        }
                        apply(start, today)
                    }) { Text(label) }
                }
            }
            CashDateField(from, { from = it }, "از تاریخ", today, Modifier.fillMaxWidth())
            CashDateField(to, { to = it }, "تا تاریخ", today, Modifier.fillMaxWidth())
            SowdaButton(onClick = { apply(from, to) }, modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp)) { Text("محاسبهٔ بازه") }
            error?.let { Text(it, color = MaterialTheme.colorScheme.error) }
            SowdaOutlinedTextField(query, { query = it }, Modifier.fillMaxWidth(), label = { Text("نام محصول") }, colors = sowdaFieldColors())
            Text("بازهٔ گزارش: $appliedFrom تا $appliedTo", style = MaterialTheme.typography.bodySmall)
            Text("تعداد خالص = فروش − مرجوعی؛ هر واحد جدا محاسبه می‌شود.", style = MaterialTheme.typography.bodySmall)
            if (visible.isEmpty()) Text("برای این محصول و بازه فروشی پیدا نشد.")
            visible.take(limit).forEach { total ->
                HorizontalDivider(color = MaterialTheme.colorScheme.onSurface.copy(alpha = .08f))
                Text(total.name, fontWeight = FontWeight.Bold, style = MaterialTheme.typography.bodyMedium)
                fun quantity(value: Double) = java.text.DecimalFormat("#,##0.######").format(value)
                ValueLine("مقدار فروش / مرجوعی (${total.unit})", "${quantity(total.soldQuantity)} / ${quantity(total.returnedQuantity)}")
                ValueLine("مقدار خالص (${total.unit})", quantity(total.netQuantity), accent = true)
                ValueLine("فروش خالص", "${total.netSales.toString().toPriceFormat()} تومان", accent = true)
                ValueLine("مبلغ مرجوعی / سود اقلام", "${total.returnedAmount.toString().toPriceFormat()} / ${total.profit.toString().toPriceFormat()} تومان")
            }
            if (visible.size > limit) SowdaTextButton(onClick = { limit += 5 }) { Text("نمایش محصولات بیشتر (${visible.size})") }
        }
    }
}
