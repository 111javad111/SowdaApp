package com.example.arioonefactor.utils

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.requiredWidth
import androidx.compose.foundation.layout.width
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.LineHeightStyle
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextDirection
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.arioonefactor.data.local.db.entities.Receipt
import com.example.arioonefactor.data.local.db.entities.ReceiptItem



enum class PaperWidth(
    val mm: Int,
    val dots: Int,
    val label: String,
    val dpi: Int = 203,
    val widthMm: Float,
    val charsPerLine: Int
) {
    MM_48(48, 320, "۴۸ میلی‌متر", widthMm = 40f, charsPerLine = 26),
    MM_58(58, 384, "۵۸ میلی‌متر", widthMm = 48f, charsPerLine = 32),
    MM_76(76, 512, "۷۶ میلی‌متر", widthMm = 64f, charsPerLine = 42),
    MM_80(80, 576, "۸۰ میلی‌متر", widthMm = 72f, charsPerLine = 48);

    companion object {
        fun fromDots(dots: Int): PaperWidth =
            entries.minByOrNull { kotlin.math.abs(it.dots - dots) } ?: MM_58

        fun fromMm(mm: Int): PaperWidth =
            entries.minByOrNull { kotlin.math.abs(it.mm - mm) } ?: MM_58
    }
}

private data class Scale(
    val body: Int,
    val label: Int,
    val tiny: Int,
    val micro: Int,
    val brand: Int,
    val total: Int,
    /** ⭐ حاشیهٔ کنارهٔ کاغذ — مستقل از gap */
    val edge: Int,
    /** فاصلهٔ بین بخش‌ها */
    val gap: Int
)

private fun scaleFor(p: PaperWidth): Scale = when (p) {
    PaperWidth.MM_48 -> Scale(19, 16, 14, 12, 23, 24, edge = 1, gap = 3)
    PaperWidth.MM_58 -> Scale(22, 18, 16, 13, 28, 29, edge = 1, gap = 4)
    PaperWidth.MM_76 -> Scale(26, 21, 18, 15, 34, 34, edge = 2, gap = 5)
    PaperWidth.MM_80 -> Scale(28, 23, 20, 16, 37, 37, edge = 2, gap = 6)
}

private val Ink = Color(0xFF000000)
private val Paper = Color(0xFFFFFFFF)

private const val W_NO = 0.09f
private const val W_NAME = 0.41f
private const val W_QTY = 0.13f
private const val W_FI = 0.18f
private const val W_SUM = 0.19f


@Composable
fun ThermalReceipt(
    receipt: Receipt?,
    items: List<ReceiptItem>,
    paper: PaperWidth = PaperWidth.MM_58,
    font: FontFamily? = null
) {
    val s = scaleFor(paper)

    CompositionLocalProvider(
        LocalDensity provides Density(density = 1f, fontScale = 1f),
        LocalLayoutDirection provides LayoutDirection.Rtl
    ) {
        Column(
            modifier = Modifier
                .requiredWidth(paper.dots.dp)
                .background(Paper)
                .padding(horizontal = s.edge.dp)
                .padding(top = 4.dp, bottom = 20.dp)
        ) {
            Masthead(receipt, s, font)
            MetaBox(receipt, s, font)
            Spacer(Modifier.height(s.gap.dp))
            ItemsTable(items, s, font, paper)
            Spacer(Modifier.height(s.gap.dp))
            TotalsBox(receipt, items, s, font)
            BankBox(receipt, s, font)
            if (receipt?.signatureBytes != null){ SignatureArea(receipt, s, font) }

            Spacer(Modifier.height(s.gap.dp + 1.dp))
            Centered("با تشکر از خرید شما", s.label, font, bold = true)
        }
    }
}


/* ═════════════════ سربرگ ═════════════════ */

@Composable
private fun Masthead(receipt: Receipt?, s: Scale, font: FontFamily?) {
    val business = receipt?.sellerBusiness?.clean()
    val name = receipt?.sellerName?.clean()


    Column(
        modifier = Modifier.fillMaxWidth(),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Text(
            text = business ?: name ?: "فاکتور فروش",
            modifier = Modifier.fillMaxWidth(),
            textAlign = TextAlign.Center,
            style = ts(s.brand, font, bold = true),
            maxLines = 2,
            overflow = TextOverflow.Ellipsis
        )

        val contact = buildList {
            receipt?.sellerPhon?.clean()?.let { add(it) }
        }



        Row{
            if (business != null && name != null && business != name) {
                Centered(name, s.label, font)          // ⭐ Spacer حذف شد
            }
            Spacer(Modifier.width(5.dp))
            receipt?.sellerPhon?.clean()?.let {
                Spacer(Modifier.height(1.dp))
                Centered(it, s.tiny, font)
            }
        }


//            if (contact.isNotEmpty()) {
//                Spacer(Modifier.height(1.dp))
//                Centered(contact.joinToString("  •  "), s.tiny, font)
//            }


        receipt?.sellerAddress?.clean()?.let {
            Spacer(Modifier.height(1.dp))
            Text(
                text = it,
                modifier = Modifier.fillMaxWidth(),
                textAlign = TextAlign.Center,
                style = ts(s.tiny, font),
                maxLines = 2,
                overflow = TextOverflow.Ellipsis
            )
        }

        Spacer(Modifier.height(s.gap.dp + 1.dp))

        Box(
            modifier = Modifier
                .fillMaxWidth()
                .background(Ink)
                .padding(vertical = 3.dp)      // ⭐ 5 → 3
        ) {
            Text(
                text = "صورتحساب فروش کالا و خدمات",
                modifier = Modifier.fillMaxWidth(),
                textAlign = TextAlign.Center,
                style = ts(s.label, font, bold = true).copy(color = Paper)
            )
        }
    }
}


/* ═════════════════ کادر مشخصات ═════════════════ */

@Composable
private fun MetaBox(receipt: Receipt?, s: Scale, font: FontFamily?) {
    Spacer(Modifier.height(s.gap.dp))

    Column(
        Modifier
            .fillMaxWidth()
            .border(2.dp, Ink)
    ) {
        Row(
            Modifier
                .fillMaxWidth()
                .height(IntrinsicSize.Min)
        ) {
            MetaCell("شماره", receipt?.recNum?.clean() ?: "—", s, font, Modifier.weight(1f))
            VLine()
            MetaCell("تاریخ", receipt?.date?.clean() ?: "—", s, font, Modifier.weight(1f))
        }

        Rule(1)

        Row(
            Modifier
                .fillMaxWidth()
                .padding(horizontal = 6.dp, vertical = 2.dp),   // ⭐ 4 → 2
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text("خریدار:", style = ts(s.micro, font))
            Spacer(Modifier.width(4.dp))
            Text(
                receipt?.buyerName?.clean() ?: "—",
                style = ts(s.tiny, font, bold = true),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f, fill = false)
            )
            receipt?.buyerPhon?.clean()?.let {
                Spacer(Modifier.width(5.dp))
                Text("• $it", style = ts(s.micro, font))
            }
        }
    }
}

@Composable
private fun MetaCell(
    label: String,
    value: String,
    s: Scale,
    font: FontFamily?,
    modifier: Modifier = Modifier
) {
    Row(
        modifier.padding(horizontal = 6.dp, vertical = 2.dp),   // ⭐ 4 → 2
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(label, style = ts(s.micro, font))
        Spacer(Modifier.width(4.dp))
        Text(
            value,
            style = ts(s.tiny, font, bold = true),
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}


/* ═════════════════ جدول اقلام ═════════════════ */

@Composable
private fun ItemsTable(
    items: List<ReceiptItem>,
    s: Scale,
    font: FontFamily?,
    paper: PaperWidth
) {
    val sold = items.filter { !it.returned }
    val returned = items.filter { it.returned }
    val compact = paper == PaperWidth.MM_48

    Column(
        Modifier
            .fillMaxWidth()
            .border(2.dp, Ink)
    ) {
        Row(
            Modifier
                .fillMaxWidth()
                .background(Ink)
                .padding(vertical = 3.dp)      // ⭐ 5 → 3
        ) {
            HeadCell("#", s.micro, font, W_NO)
            HeadCell("شرح کالا", s.micro, font, W_NAME, TextAlign.Start)
            HeadCell("تعداد", s.micro, font, W_QTY)
            if (!compact) HeadCell("فی", s.micro, font, W_FI)
            HeadCell("مبلغ", s.micro, font, if (compact) W_FI + W_SUM else W_SUM, TextAlign.End)
        }

        sold.forEachIndexed { i, item ->
            if (i > 0) Rule(1)
            ItemRow(item, s, font, compact, i + 1, false)
        }

        if (returned.isNotEmpty()) {
            Rule(2)
            Box(
                Modifier
                    .fillMaxWidth()
                    .background(Ink)
                    .padding(vertical = 2.dp)      // ⭐ 3 → 2
            ) {
                Text(
                    "اقلام مرجوعی",
                    modifier = Modifier.fillMaxWidth(),
                    textAlign = TextAlign.Center,
                    style = ts(s.micro, font, bold = true).copy(color = Paper)
                )
            }

            returned.forEachIndexed { i, item ->
                if (i > 0) Rule(1)
                ItemRow(item, s, font, compact, i + 1, true)
            }
        }
    }
}

@Composable
private fun ItemRow(
    item: ReceiptItem,
    s: Scale,
    font: FontFamily?,
    compact: Boolean,
    row: Int,
    isReturn: Boolean
) {
    val qty = formatDecimalPreserveFraction(item.quantity)

    Row(
        Modifier
            .fillMaxWidth()
            .height(IntrinsicSize.Min)
            .padding(vertical = 2.dp),      // ⭐ 5 → 2 — بزرگ‌ترین برنده در جدول
        verticalAlignment = Alignment.Top
    ) {
        Text(
            text = if (isReturn) "↩$row" else "$row",
            modifier = Modifier.weight(W_NO),
            textAlign = TextAlign.Center,
            style = ts(s.tiny, font, bold = true),
            maxLines = 1
        )

        VLine()

        Column(
            Modifier
                .weight(W_NAME)
                .padding(horizontal = 3.dp)
        ) {
            Text(
                text = item.productName,
                style = ts(s.label, font, bold = true),
                maxLines = 2,
                overflow = TextOverflow.Ellipsis
            )
            val sub = buildList {
                item.type.clean()?.let { add(it) }
                if (isReturn) add("برگشتی")
            }
            item.consumerPrice?.takeIf { it > 0 }?.let { consumer ->
                Text("مصرف‌کننده: ${consumer.toString().toPriceFormat()}", style = ts(s.micro, font))
            }
            if (sub.isNotEmpty()) {
                Text(sub.joinToString(" • "), style = ts(s.micro, font))
            }
        }

        VLine()

        Text(
            text = qty,
            modifier = Modifier.weight(W_QTY),
            textAlign = TextAlign.Center,
            style = ts(s.tiny, font, bold = true),
            maxLines = 1
        )

        if (!compact) {
            VLine()
            Text(
                text = item.unitPrice.toString().toPriceFormat(),
                modifier = Modifier.weight(W_FI),
                textAlign = TextAlign.Center,
                style = ts(s.tiny, font),
                maxLines = 1
            )
        }

        VLine()

        Text(
            text = (if (isReturn) "−" else "") + item.totalPrice.toString().toPriceFormat(),
            modifier = Modifier
                .weight(if (compact) W_FI + W_SUM else W_SUM)
                .padding(end = 3.dp),
            textAlign = TextAlign.End,
            style = ts(s.tiny, font, bold = true),
            maxLines = 1
        )
    }
}


/* ═════════════════ جمع‌بندی ═════════════════ */

@Composable
private fun TotalsBox(
    receipt: Receipt?,
    items: List<ReceiptItem>,
    s: Scale,
    font: FontFamily?
) {
    val sold = items.filter { !it.returned }
    val returned = items.filter { it.returned }

    val soldTotal = sold.sumOf { it.totalPrice }
    val returnedTotal = returned.sumOf { it.totalPrice }
    val net = soldTotal - returnedTotal

    val discount = receipt?.disCount ?: 0L
    val tax = receipt?.tax ?: 0L
    val wage = receipt?.wage ?: 0L
    val debt = receipt?.buyerDebt ?: 0L
    val paid = receipt?.paymentAmount ?: 0L

    Column(Modifier.fillMaxWidth()) {

        Column(
            Modifier
                .fillMaxWidth()
                .border(2.dp, Ink)
        ) {
            TotalLine("جمع اقلام (${sold.size})", soldTotal.toString().toPriceFormat(), s, font)

            if (returned.isNotEmpty()) {
                TotalLine(
                    "کسر مرجوعی (${returned.size})",
                    "−${returnedTotal.toString().toPriceFormat()}", s, font
                )
                TotalLine("جمع خالص", net.toString().toPriceFormat(), s, font, bold = true)
            }

            if (discount > 0L)
                TotalLine("تخفیف", "−${discount.toString().toPriceFormat()}", s, font)
            if (tax > 0L)
                TotalLine("مالیات و عوارض", tax.toString().toPriceFormat(), s, font)
            if (wage > 0L)
                TotalLine("کارمزد", wage.toString().toPriceFormat(), s, font)

            val invoiceTotal = receipt?.totalAmount ?: (net - discount + tax + wage)
            if (invoiceTotal != net) {
                TotalLine(
                    "مبلغ فاکتور",
                    invoiceTotal.toString().toPriceFormat(),
                    s,
                    font,
                    bold = true
                )
            }

            if (debt != 0L) {
                TotalLine(
                    if (debt > 0) "مانده قبلی" else "بستانکاری قبلی",
                    kotlin.math.abs(debt).toString().toPriceFormat(), s, font
                )
            }

            val payLabel = receipt?.paymentMethod?.clean()
                ?.let { "پرداخت — $it" } ?: "پرداخت شده"
            TotalLine(payLabel, paid.toString().toPriceFormat(), s, font)
        }

        val finalAmount = receipt?.finalAmount ?: 0L
        val finalTitle = when {
            finalAmount == 0L -> "تسویه شد"
            finalAmount > 0L -> "قابل پرداخت"
            else -> "بستانکاری"
        }

        Row(
            Modifier
                .fillMaxWidth()
                .background(Ink)
                .padding(horizontal = 8.dp, vertical = 5.dp),   // ⭐ 7 → 5
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.Bottom
        ) {
            Text(finalTitle, style = ts(s.label, font, bold = true).copy(color = Paper))
            Row(verticalAlignment = Alignment.Bottom) {
                Text(
                    kotlin.math.abs(finalAmount).toString().toPriceFormat(),
                    style = ts(s.total, font, bold = true).copy(color = Paper)
                )
                Spacer(Modifier.width(3.dp))
                Text(
                    "تومان",
                    style = ts(s.micro, font).copy(color = Paper),
                    modifier = Modifier.padding(bottom = 2.dp)
                )
            }
        }
    }
}

@Composable
private fun TotalLine(
    label: String,
    value: String,
    s: Scale,
    font: FontFamily?,
    bold: Boolean = false
) {
    if (bold) Rule(1)
    Row(
        Modifier
            .fillMaxWidth()
            .padding(horizontal = 8.dp, vertical = 1.dp),   // ⭐ 3 → 1
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(label, style = ts(s.tiny, font, bold), maxLines = 1)
        Text(
            value,
            style = ts(if (bold) s.label else s.tiny, font, bold = true),
            maxLines = 1
        )
    }
}


/* ═════════════════ اطلاعات بانکی ═════════════════ */

@Composable
private fun BankBox(receipt: Receipt?, s: Scale, font: FontFamily?) {
    val card = receipt?.sellerCN?.clean()
    val iban = receipt?.sellerIBAN?.clean()
    if (card == null && iban == null) return

    Spacer(Modifier.height(s.gap.dp))

    /* ⭐ عنوان «اطلاعات پرداخت» حذف شد — شمارهٔ کارت
     *    خودش گویاست و ۲۰ پیکسل صرفه‌جویی می‌شود */
    Column(
        Modifier
            .fillMaxWidth()
            .border(2.dp, Ink)
            .padding(horizontal = 6.dp, vertical = 3.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        card?.let {
            CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
                Text(
                    it.groupByFour(),
                    style = ts(s.body, font, bold = true)
                        .copy(textDirection = TextDirection.Ltr, letterSpacing = 1.sp)
                )
            }
        }
        iban?.let {
            Text(
                "IR${it.groupByFour()}",
                style = ts(s.body, font).copy(textDirection = TextDirection.Ltr)
            )
        }
    }
}


/* ═════════════════ امضا ═════════════════ */

@Composable
private fun SignatureArea(receipt: Receipt?, s: Scale, font: FontFamily?) {
    Spacer(Modifier.height(s.gap.dp))

    Text(
        text = "امضای خریدار به منزلهٔ تأیید کالا و مبلغ است",
        modifier = Modifier.fillMaxWidth(),
        textAlign = TextAlign.Center,
        style = ts(s.micro, font)
    )

    Spacer(Modifier.height(2.dp))

    if (receipt?.signatureBytes != null) {
        Box(
            Modifier
                .fillMaxWidth()
                .border(1.dp, Ink)
                .padding(2.dp),
            contentAlignment = Alignment.Center
        ) {
            DisplaySignature(
                signatureBytes = receipt.signatureBytes,
                modifier = Modifier.fillMaxWidth(0.55f)
            )
        }
    } else {
        // ⭐ 56 → 40  — هنوز جای کافی برای امضای دستی
        Box(
            Modifier
                .fillMaxWidth()
                .height(40.dp)
                .border(1.dp, Ink)
        )
    }
    /* ⭐ برچسب «امضای خریدار» زیر کادر حذف شد —
     *    متن بالای کادر همان را می‌گوید */
}


/* ═════════════════ اجزای پایه ═════════════════ */

/**
 * ⭐ کلید فشرده‌سازی
 *
 * lineHeight از 1.32 به 1.12 کم شد و LineHeightStyle اضافه شد
 * تا فضای اضافهٔ بالا و پایین خط حذف شود.
 *
 * بدون Trim، Compose برای هر خط متن فضای اضافه می‌گذارد که
 * روی ۲۵ خط فاکتور حدود ۹۵ پیکسل می‌شود.
 */
private fun ts(size: Int, font: FontFamily?, bold: Boolean = false) = TextStyle(
    fontSize = size.sp,
    fontFamily = font,
    fontWeight = if (bold) FontWeight.Black else FontWeight.Bold,
    color = Ink,
    lineHeight = (size * 1.12).sp,
    lineHeightStyle = LineHeightStyle(
        alignment = LineHeightStyle.Alignment.Center,
        trim = LineHeightStyle.Trim.Both        // ⭐ فضای اضافهٔ بالا و پایین
    )
)

private fun String.clean(): String? {
    val t = trim()
    if (t.isEmpty()) return null
    if (t in listOf("بدون نام", "بدون شماره", "بدون آدرس", "بدون شغل", "بدون نوع", "-")) return null
    return t
}

@Composable
private fun Rule(thickness: Int) {
    Box(
        Modifier
            .fillMaxWidth()
            .height(thickness.dp)
            .background(Ink)
    )
}

@Composable
private fun VLine() {
    Box(
        Modifier
            .width(1.dp)
            .fillMaxHeight()
            .background(Ink)
    )
}

@Composable
private fun Centered(
    text: String,
    size: Int,
    font: FontFamily?,
    bold: Boolean = false
) {
    Text(
        text = text,
        textAlign = TextAlign.Center,
        style = ts(size, font, bold),
        maxLines = 2,
        overflow = TextOverflow.Ellipsis
    )
}

@Composable
private fun RowScope.HeadCell(
    text: String,
    size: Int,
    font: FontFamily?,
    weight: Float,
    align: TextAlign = TextAlign.Center
) {
    Text(
        text = text,
        modifier = Modifier
            .weight(weight)
            .padding(horizontal = 3.dp),
        textAlign = align,
        style = ts(size, font, bold = true).copy(color = Paper),
        maxLines = 1
    )
}
