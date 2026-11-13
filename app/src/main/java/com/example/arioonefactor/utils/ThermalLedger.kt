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
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.arioonefactor.viewModel.LedgerRowKind
import com.example.arioonefactor.viewModel.TransactionItem



private val Ink = Color(0xFF000000)
private val Paper = Color(0xFFFFFFFF)

/* عرض ستون‌ها — مجموع ۱.۰۰ */
private const val L_DESC = 0.40f
private const val L_DEBIT = 0.20f
private const val L_CREDIT = 0.20f
private const val L_BAL = 0.20f

private data class LScale(
    val body: Int, val label: Int, val tiny: Int, val micro: Int,
    val brand: Int, val total: Int, val edge: Int, val gap: Int
)

private fun lScaleFor(p: PaperWidth): LScale = when (p) {
    PaperWidth.MM_48 -> LScale(17, 15, 13, 11, 22, 23, 2, 3)
    PaperWidth.MM_58 -> LScale(19, 17, 15, 12, 26, 27, 2, 4)
    PaperWidth.MM_76 -> LScale(23, 20, 17, 14, 32, 32, 3, 5)
    PaperWidth.MM_80 -> LScale(25, 22, 19, 15, 35, 35, 3, 6)
}


@Composable
fun ThermalLedger(
    buyerName: String,
    buyerPhone: String,
    isFemale: Boolean,
    sellerBusiness: String?,
    sellerPhone: String?,
    fromDate: String,
    toDate: String,
    transactions: List<TransactionItem>,
    paper: PaperWidth = PaperWidth.MM_58,
    font: FontFamily? = null
) {
    val s = lScaleFor(paper)

    val docCount = transactions.count { it.kind != LedgerRowKind.OPENING }
    val totalDebit = transactions.filter { it.kind != LedgerRowKind.OPENING }.sumOf { it.debit }
    val totalCredit = transactions.filter { it.kind != LedgerRowKind.OPENING }.sumOf { it.credit }
    val finalBalance = transactions.lastOrNull()?.balance ?: 0L

    CompositionLocalProvider(
        LocalDensity provides Density(density = 1f, fontScale = 1f),
        LocalLayoutDirection provides LayoutDirection.Rtl
    ) {
        Column(
            Modifier
                .requiredWidth(paper.dots.dp)
                .background(Paper)
                .padding(horizontal = s.edge.dp)
                .padding(top = 3.dp, bottom = 20.dp)
        ) {

            /* ── سربرگ ── */
            sellerBusiness?.trim()?.takeIf { it.isNotBlank() }?.let {
                Text(
                    it,
                    Modifier.fillMaxWidth(),
                    textAlign = TextAlign.Center,
                    style = lts(s.brand, font, bold = true),
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
            }
            sellerPhone?.trim()?.takeIf { it.isNotBlank() }?.let {
                Text(
                    it,
                    Modifier.fillMaxWidth(),
                    textAlign = TextAlign.Center,
                    style = lts(s.tiny, font)
                )
            }

            Spacer(Modifier.height(s.gap.dp + 1.dp))

            Box(
                Modifier
                    .fillMaxWidth()
                    .background(Ink)
                    .padding(vertical = 3.dp)
            ) {
                Text(
                    "گزارش معین حساب",
                    Modifier.fillMaxWidth(),
                    textAlign = TextAlign.Center,
                    style = lts(s.label, font, bold = true).copy(color = Paper)
                )
            }

            Spacer(Modifier.height(s.gap.dp))

            /* ── مشخصات مشتری و بازه ── */
            Column(
                Modifier
                    .fillMaxWidth()
                    .border(2.dp, Ink)
            ) {
                Row(
                    Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 6.dp, vertical = 2.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("مشتری:", style = lts(s.micro, font))
                    Spacer(Modifier.width(4.dp))
                    Text(
                        "${if (isFemale) "خانم" else "آقای"} $buyerName",
                        style = lts(s.tiny, font, bold = true),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f, fill = false)
                    )
                    buyerPhone.trim().takeIf { it.isNotBlank() }?.let {
                        Spacer(Modifier.width(5.dp))
                        Text("• $it", style = lts(s.micro, font))
                    }
                }

                LRule(1)

                Row(Modifier.fillMaxWidth().height(IntrinsicSize.Min)) {
                    LCell("از", PersianDateUtils.prettyDate(fromDate), s, font, Modifier.weight(1f))
                    LVLine()
                    LCell("تا", PersianDateUtils.prettyDate(toDate), s, font, Modifier.weight(1f))
                }
            }

            Spacer(Modifier.height(s.gap.dp))

            /* ── جدول گردش ── */
            Column(
                Modifier
                    .fillMaxWidth()
                    .border(2.dp, Ink)
            ) {
                Row(
                    Modifier
                        .fillMaxWidth()
                        .background(Ink)
                        .padding(vertical = 3.dp)
                ) {
                    LHead("شرح", s.micro, font, L_DESC, TextAlign.Start)
                    LHead("بدهکار", s.micro, font, L_DEBIT)
                    LHead("بستانکار", s.micro, font, L_CREDIT)
                    LHead("مانده", s.micro, font, L_BAL, TextAlign.End)
                }

                if (transactions.isEmpty()) {
                    Text(
                        "در این بازه سندی ثبت نشده",
                        Modifier.fillMaxWidth().padding(vertical = 14.dp),
                        textAlign = TextAlign.Center,
                        style = lts(s.tiny, font)
                    )
                } else {
                    transactions.forEachIndexed { i, item ->
                        if (i > 0) LRule(1)
                        LedgerRow(item, s, font)
                    }
                }
            }

            Spacer(Modifier.height(s.gap.dp))

            /* ── جمع‌بندی ── */
            Column(
                Modifier
                    .fillMaxWidth()
                    .border(2.dp, Ink)
            ) {
                LTotal("تعداد اسناد", docCount.toString(), s, font)
            }

            /* ── نوار مانده نهایی ── */
            val label = when {
                finalBalance > 0L -> "بدهکار"
                finalBalance < 0L -> "بستانکار"
                else -> "تسویه شده"
            }

            Row(
                Modifier
                    .fillMaxWidth()
                    .background(Ink)
                    .padding(horizontal = 8.dp, vertical = 5.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.Bottom
            ) {
                Text(
                    "مانده حساب — $label",
                    style = lts(s.label, font, bold = true).copy(color = Paper)
                )
                Row(verticalAlignment = Alignment.Bottom) {
                    Text(
                        kotlin.math.abs(finalBalance).toString().toPriceFormat(),
                        style = lts(s.total, font, bold = true).copy(color = Paper)
                    )
                    Spacer(Modifier.width(3.dp))
                    Text(
                        "تومان",
                        style = lts(s.micro, font).copy(color = Paper),
                        modifier = Modifier.padding(bottom = 2.dp)
                    )
                }
            }

            Spacer(Modifier.height(s.gap.dp + 2.dp))
            Text(
                "این گزارش صرفاً جهت اطلاع است و حکم مفاصاحساب ندارد",
                Modifier.fillMaxWidth(),
                textAlign = TextAlign.Center,
                style = lts(s.micro, font)
            )
        }
    }
}


@Composable
private fun LedgerRow(item: TransactionItem, s: LScale, font: FontFamily?) {
    val isOpening = item.kind == LedgerRowKind.OPENING

    Row(
        Modifier
            .fillMaxWidth()
            .height(IntrinsicSize.Min)
            .padding(vertical = 2.dp),
        verticalAlignment = Alignment.Top
    ) {
        Column(
            Modifier
                .weight(L_DESC)
                .padding(horizontal = 3.dp)
        ) {
            Text(
                // زیرردیف پرداخت با فلش مشخص می‌شود
                text = if (item.isSubRow) "↳ ${item.title}" else item.title,
                style = lts(
                    if (item.isSubRow) s.micro else s.tiny,
                    font,
                    bold = !item.isSubRow
                ),
                maxLines = 2,
                overflow = TextOverflow.Ellipsis
            )
            if (!isOpening) {
                Text(
                    PersianDateUtils.prettyDate(item.date),
                    style = lts(s.micro, font)
                )
            }
        }

        LVLine()
        LNum(if (item.debit == 0L) "—" else item.debit.toString().toPriceFormat(),
            s, font, L_DEBIT, item.debit > 0L)

        LVLine()
        LNum(if (item.credit == 0L) "—" else item.credit.toString().toPriceFormat(),
            s, font, L_CREDIT, item.credit > 0L)

        LVLine()
        Text(
            // قدرمطلق — روی کاغذ سیاه‌وسفید علامت منفی گم می‌شود
            kotlin.math.abs(item.balance).toString().toPriceFormat(),
            Modifier
                .weight(L_BAL)
                .padding(end = 3.dp),
            textAlign = TextAlign.End,
            style = lts(s.micro, font, bold = true),
            maxLines = 1
        )
    }
}

@Composable
private fun RowScope.LNum(
    text: String, s: LScale, font: FontFamily?, w: Float, filled: Boolean
) {
    Text(
        text,
        Modifier.weight(w).padding(horizontal = 2.dp),
        textAlign = TextAlign.Center,
        style = lts(s.micro, font, bold = filled),
        maxLines = 1
    )
}

@Composable
private fun LCell(
    label: String, value: String, s: LScale, font: FontFamily?, modifier: Modifier
) {
    Row(
        modifier.padding(horizontal = 6.dp, vertical = 2.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(label, style = lts(s.micro, font))
        Spacer(Modifier.width(4.dp))
        Text(value, style = lts(s.tiny, font, bold = true), maxLines = 1)
    }
}

@Composable
private fun LTotal(label: String, value: String, s: LScale, font: FontFamily?) {
    Row(
        Modifier
            .fillMaxWidth()
            .padding(horizontal = 8.dp, vertical = 1.dp),
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Text(label, style = lts(s.tiny, font), maxLines = 1)
        Text(value, style = lts(s.tiny, font, bold = true), maxLines = 1)
    }
}

@Composable
private fun RowScope.LHead(
    text: String, size: Int, font: FontFamily?, w: Float,
    align: TextAlign = TextAlign.Center
) {
    Text(
        text,
        Modifier.weight(w).padding(horizontal = 3.dp),
        textAlign = align,
        style = lts(size, font, bold = true).copy(color = Paper),
        maxLines = 1
    )
}

@Composable
private fun LRule(t: Int) {
    Box(Modifier.fillMaxWidth().height(t.dp).background(Ink))
}

@Composable
private fun LVLine() {
    Box(Modifier.width(1.dp).fillMaxHeight().background(Ink))
}

/** همان استایل ThermalReceipt — lineHeight فشرده با Trim */
private fun lts(size: Int, font: FontFamily?, bold: Boolean = false) = TextStyle(
    fontSize = size.sp,
    fontFamily = font,
    fontWeight = if (bold) FontWeight.Black else FontWeight.Bold,
    color = Ink,
    lineHeight = (size * 1.12).sp,
    lineHeightStyle = LineHeightStyle(
        alignment = LineHeightStyle.Alignment.Center,
        trim = LineHeightStyle.Trim.Both
    )
)
