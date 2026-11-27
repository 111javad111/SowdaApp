package com.example.arioonefactor.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.arioonefactor.data.local.db.entities.Receipt
import com.example.arioonefactor.data.local.db.entities.ReceiptItem
import com.example.arioonefactor.utils.toPriceFormat
import com.example.arioonefactor.utils.formatDecimalPreserveFraction
import com.example.arioonefactor.utils.DisplaySignature
import kotlin.math.abs

/** One document for on-screen preview AND the image sent to the customer. No clipped table cells. */
@Composable
fun InvoiceDocument(receipt: Receipt?, items: List<ReceiptItem>, modifier: Modifier = Modifier) {
    val c = MaterialTheme.colorScheme
    Column(modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        SoftCard(Modifier.fillMaxWidth()) {
            Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(receipt?.sellerBusiness.orEmpty().ifBlank { "فاکتور فروش" },
                    style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold, color = c.primary)
                Text("فاکتور فروش • ${receipt?.date.orEmpty()}", style = MaterialTheme.typography.bodySmall)
                Text(receipt?.recNum.orEmpty(), style = MaterialTheme.typography.bodySmall)
                if (!receipt?.sellerName.isNullOrBlank()) Text("فروشنده: ${receipt?.sellerName}", style = MaterialTheme.typography.bodySmall)
                if (!receipt?.sellerPhon.isNullOrBlank()) Text("تماس: ${receipt?.sellerPhon}", style = MaterialTheme.typography.bodySmall)
                if (!receipt?.sellerAddress.isNullOrBlank()) Text(receipt?.sellerAddress.orEmpty(), style = MaterialTheme.typography.bodySmall)
                HorizontalDivider(color = c.onSurface.copy(alpha = .08f))
                Text("خریدار: ${receipt?.buyerName.orEmpty()}", style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.Bold)
                if (!receipt?.buyerPhon.isNullOrBlank()) Text(receipt?.buyerPhon.orEmpty(), style = MaterialTheme.typography.bodySmall)
            }
        }
        SoftCard(Modifier.fillMaxWidth()) {
            Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text("شرح اقلام • مبالغ به تومان", style = MaterialTheme.typography.bodySmall, color = c.primary)
                items.forEachIndexed { index, item ->
                    if (index > 0) HorizontalDivider(color = c.onSurface.copy(alpha = .07f))
                    Text("${index + 1}. ${item.productName}${if (item.returned) " — مرجوعی" else ""}",
                        style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.Bold)
                    Text("${formatDecimalPreserveFraction(item.quantity)} ${item.type} × ${item.unitPrice.toString().toPriceFormat()} تومان",
                        style = MaterialTheme.typography.bodySmall, color = c.onSurface.copy(alpha = .75f))
                    item.consumerPrice?.takeIf { it > 0 }?.let {
                        Text("قیمت مصرف‌کنندهٔ هر واحد: ${it.toString().toPriceFormat()} تومان", style = MaterialTheme.typography.bodySmall)
                    }
                    Text("جمع: ${if (item.returned) "− " else ""}${item.totalPrice.toString().toPriceFormat()} تومان",
                        style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.Bold, color = c.primary)
                }
            }
        }
        SoftCard(Modifier.fillMaxWidth()) {
            Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(9.dp)) {
                fun money(value: Long) = "${value.toString().toPriceFormat()} تومان"
                ValueLine("جمع فروش", money(items.filterNot { it.returned }.sumOf { it.totalPrice }))
                val returned = items.filter { it.returned }.sumOf { it.totalPrice }
                if (returned != 0L) ValueLine("کسر مرجوعی", money(-returned))
                if ((receipt?.disCount ?: 0) != 0L) ValueLine("تخفیف", money(-(receipt?.disCount ?: 0L)))
                if ((receipt?.tax ?: 0) != 0L) ValueLine("مالیات", money(receipt?.tax ?: 0L))
                if ((receipt?.wage ?: 0) != 0L) ValueLine("اجرت", money(receipt?.wage ?: 0L))
                ValueLine("مبلغ نهایی این فاکتور", money(receipt?.totalAmount ?: 0), accent = true)
                HorizontalDivider(color = c.onSurface.copy(alpha = .08f))
                ValueLine(if ((receipt?.buyerDebt ?: 0) < 0) "بستانکاری قبلی" else "ماندهٔ قبلی", money(abs(receipt?.buyerDebt ?: 0)))
                ValueLine("پرداخت این فاکتور", money(receipt?.paymentAmount ?: 0))
                ValueLine(when {
                    (receipt?.finalAmount ?: 0) == 0L -> "تسویه شد"
                    (receipt?.finalAmount ?: 0) < 0 -> "بستانکاری نهایی مشتری"
                    else -> "ماندهٔ قابل پرداخت مشتری"
                }, money(abs(receipt?.finalAmount ?: 0)), accent = true)
                if (!receipt?.paymentMethod.isNullOrBlank()) Text("روش پرداخت: ${receipt?.paymentMethod}", style = MaterialTheme.typography.bodySmall)
                if (!receipt?.sellerCN.isNullOrBlank()) ValueLine("شماره کارت", receipt?.sellerCN.orEmpty())
                if (!receipt?.sellerIBAN.isNullOrBlank()) ValueLine("شبا", receipt?.sellerIBAN.orEmpty())
            }
        }
        receipt?.signatureBytes?.let { bytes ->
            SoftCard(Modifier.fillMaxWidth()) {
                Column(Modifier.padding(12.dp)) {
                    Text("امضای مشتری", style = MaterialTheme.typography.bodySmall)
                    DisplaySignature(bytes)
                }
            }
        }
    }
}
