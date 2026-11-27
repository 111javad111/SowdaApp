package com.example.arioonefactor.utils

import com.example.arioonefactor.ui.components.SowdaCard
import com.example.arioonefactor.ui.components.SowdaSurface

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.PointerInputChange
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.drawText
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.arioonefactor.R
import com.example.arioonefactor.data.local.db.entities.ReceiptItem
import java.text.NumberFormat
import java.util.Locale
import kotlin.math.abs
import kotlin.math.log10
import kotlin.math.max
import kotlin.math.pow

// ═══════════════════════════════════════════════════════════
//  ثابت‌های چیدمان (مشترک بین Canvas و تشخیص لمس)
// ═══════════════════════════════════════════════════════════

private val APadLeft = 45.dp
private val APadRight = 16.dp
private val APadTop = 20.dp
private val APadBottom = 50.dp           // فضای نوار مرجوعی + نام ماه
private val AReturnStripHeight = 12.dp
private val AChartHeight = 250.dp

private val AReturnAccent = Color(0xFFEF6C00)

// ═══════════════════════════════════════════════════════════
//  مدل داده سالانه (با تفکیک مرجوعی)
// ═══════════════════════════════════════════════════════════

data class AnnualChartData(
    val monthName: String,

    // ─── ناخالص ───
    val grossSales: Long,
    val grossProfit: Long,

    // ─── مرجوعی ───
    val returnedAmount: Long,   // همیشه مثبت
    val returnedProfit: Long,   // سود از دست رفته (مثبت)
    val returnedCount: Int
) {
    /** فروش خالص — مبنای رسم ستون */
    val sales: Long get() = grossSales - returnedAmount

    /** سود خالص — مبنای رسم ستون */
    val profit: Long get() = grossProfit - returnedProfit

    val hasReturn: Boolean get() = returnedAmount != 0L || returnedCount > 0
}

// ═══════════════════════════════════════════════════════════
//  Main Composable
// ═══════════════════════════════════════════════════════════

@Composable
fun UnifiedAnnualColumnChart(receiptItems: List<ReceiptItem>) {
    var selectedIndex by remember { mutableStateOf<Int?>(null) }
    var showReturns by remember { mutableStateOf(true) }   // ⭐ کلید نمایش مرجوعی

    val salesColor = MaterialTheme.colorScheme.primary
    val profitColor = remember { Color(0xFF10B981) }
    val surfaceColor = MaterialTheme.colorScheme.surface
    val background = MaterialTheme.colorScheme.background
    val textColor = MaterialTheme.colorScheme.onSurface
    val vazirFont = remember { FontFamily(Font(R.font.vazirmatn_fd_regular)) }

    // ۱. گروه‌بندی ۱۲ ماه با تفکیک فروش از مرجوعی
    val annualData = remember(receiptItems) {
        if (receiptItems.isEmpty()) return@remember emptyList<AnnualChartData>()

        val monthNames = listOf(
            "فروردین", "اردیبهشت", "خرداد", "تیر", "مرداد", "شهریور",
            "مهر", "آبان", "آذر", "دی", "بهمن", "اسفند"
        )

        val groupedByMonth = receiptItems.groupBy { item ->
            val parts = item.date.split('/', '-', '.')
            parts.getOrNull(1)?.trim()?.toIntOrNull()?.coerceIn(1, 12) ?: 1
        }

        (1..12).map { monthNum ->
            val monthItems = groupedByMonth[monthNum] ?: emptyList()

            // ⭐ تفکیک بر اساس پرچم returned
            val sold = monthItems.filter { !it.returned }
            val returned = monthItems.filter { it.returned }

            AnnualChartData(
                monthName = monthNames[monthNum - 1],
                grossSales = sold.sumOf { it.totalPrice },
                grossProfit = sold.sumOf { it.profit },
                returnedAmount = returned.sumOf { it.totalPrice },
                returnedProfit = abs(returned.sumOf { it.profit }),
                returnedCount = returned.size
            )
        }
    }

    if (annualData.isEmpty()) {
        SowdaCard(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            colors = CardDefaults.cardColors(
                containerColor = MaterialTheme.colorScheme.surface.copy(alpha = 0.3f)
            )
        ) {
            Text(
                text = "در این سال فروشی ثبت نشده است.",
                modifier = Modifier.padding(32.dp),
                color = MaterialTheme.colorScheme.onSurface,
                style = MaterialTheme.typography.bodyMedium.copy(fontFamily = vazirFont)
            )
        }
        return
    }

    val yearHasReturns = annualData.any { it.hasReturn }

    // ۲. ⭐ مقیاس محور Y فقط از مقادیر خالص
    val maxAmount = remember(annualData) {
        annualData.maxOfOrNull { max(it.sales, it.profit) }?.coerceAtLeast(0L) ?: 0L
    }

    val dynamicChartConfig = remember(maxAmount) {
        val nonZeroMax = if (maxAmount <= 0L) 1_000_000L else maxAmount
        val targetSteps = 4
        val rawStep = nonZeroMax / targetSteps

        val logValue = log10(rawStep.coerceAtLeast(1).toDouble()).toInt().toDouble()
        val magnitude = 10.0.pow(logValue).toLong()

        val normalized = if (magnitude > 0) rawStep.toDouble() / magnitude else 1.0
        val cleanNormalized = when {
            normalized <= 1.0 -> 1.0
            normalized <= 2.0 -> 2.0
            normalized <= 5.0 -> 5.0
            else -> 10.0
        }

        val stepSize = (cleanNormalized * magnitude).toLong().coerceAtLeast(100_000L)
        val finalMax = ((nonZeroMax / stepSize) + 1) * stepSize

        val steps = mutableListOf<Long>()
        var current = stepSize
        while (current <= finalMax) {
            steps.add(current)
            current += stepSize
        }
        Pair(finalMax, steps)
    }

    val finalMaxAmount = dynamicChartConfig.first
    val ySteps = dynamicChartConfig.second

    // مقیاس مستقل نوار مرجوعی
    val maxReturn = remember(annualData) {
        annualData.maxOfOrNull { it.returnedAmount }?.coerceAtLeast(1L) ?: 1L
    }

    val textMeasurer = rememberTextMeasurer()

    SowdaCard(
        modifier = Modifier
            .fillMaxWidth()
            .padding(8.dp, 16.dp),
        colors = CardDefaults.cardColors(containerColor = surfaceColor),
        elevation = CardDefaults.elevatedCardElevation(2.dp)
    ) {
        Column(modifier = Modifier.padding(12.dp, 16.dp)) {

            // ─── هدر ───
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.Top
            ) {
                Text(
                    text = "مقایسه سالانه \nفروش و سود خالص",
                    style = MaterialTheme.typography.titleMedium.copy(fontFamily = vazirFont),
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onSurface
                )
                Spacer(Modifier.width(20.dp))

                Column(horizontalAlignment = Alignment.Start) {
                    AnnualLegendItem(
                        color = salesColor,
                        label = if (yearHasReturns) "فروش خالص" else "فروش کل",
                        font = vazirFont
                    )
                    AnnualLegendItem(color = profitColor, label = "سود خالص", font = vazirFont)
                    if (yearHasReturns) {
                        AnnualLegendItem(
                            color = AReturnAccent,
                            label = "مرجوعی",
                            font = vazirFont
                        )
                    }
                }
            }

            // ⭐ نوار خلاصه مرجوعی سال
            if (yearHasReturns) {
                Spacer(modifier = Modifier.height(14.dp))
                AnnualReturnSummaryBar(
                    annualData = annualData,
                    showReturns = showReturns,
                    onToggle = { showReturns = !showReturns },
                    font = vazirFont
                )
            }

            Spacer(modifier = Modifier.height(20.dp))

            BoxWithConstraints(modifier = Modifier.fillMaxWidth()) {
                val canvasWidth = constraints.maxWidth.toFloat()
                val density = LocalDensity.current

                val padLeftPx = with(density) { APadLeft.toPx() }
                val padRightPx = with(density) { APadRight.toPx() }
                val chartWidthPx = canvasWidth - padLeftPx - padRightPx

                fun indexAt(x: Float): Int {
                    val colWidth = chartWidthPx / annualData.size
                    val i = ((x - padLeftPx) / colWidth).toInt()
                    return i.coerceIn(0, annualData.size - 1)
                }

                Canvas(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(AChartHeight)
                        .pointerInput(annualData) {
                            detectTapGestures(
                                onPress = { offset: Offset ->
                                    if (chartWidthPx > 0 && annualData.isNotEmpty()) {
                                        selectedIndex = indexAt(offset.x)
                                    }
                                    tryAwaitRelease()
                                    selectedIndex = null
                                }
                            )
                        }
                        .pointerInput(annualData) {
                            detectDragGestures(
                                onDragStart = { offset: Offset ->
                                    if (chartWidthPx > 0 && annualData.isNotEmpty()) {
                                        selectedIndex = indexAt(offset.x)
                                    }
                                },
                                onDrag = { change: PointerInputChange, _: Offset ->
                                    if (chartWidthPx > 0 && annualData.isNotEmpty()) {
                                        selectedIndex = indexAt(change.position.x)
                                    }
                                },
                                onDragEnd = { selectedIndex = null },
                                onDragCancel = { selectedIndex = null }
                            )
                        }
                ) {
                    val paddingLeft = APadLeft.toPx()
                    val paddingRight = APadRight.toPx()
                    val paddingTop = APadTop.toPx()
                    val paddingBottom = APadBottom.toPx()
                    val stripHeight = AReturnStripHeight.toPx()

                    val chartWidth = size.width - paddingLeft - paddingRight
                    val chartHeight = size.height - paddingBottom - paddingTop
                    val baselineY = size.height - paddingBottom

                    // ۲. خطوط راهنما و برچسب محور Y
                    ySteps.forEach { stepAmount ->
                        val yPos =
                            baselineY - ((stepAmount.toFloat() / finalMaxAmount) * chartHeight)

                        drawLine(
                            color = Color.LightGray.copy(alpha = 0.2f),
                            start = Offset(paddingLeft, yPos),
                            end = Offset(size.width - paddingRight, yPos),
                            strokeWidth = 1.dp.toPx(),
                            pathEffect = PathEffect.dashPathEffect(floatArrayOf(10f, 10f), 0f)
                        )

                        val labelText = if (stepAmount >= 1_000_000L)
                            "${stepAmount / 1_000_000} م"
                        else "${stepAmount / 1_000} ه"

                        val textLayoutResult = textMeasurer.measure(
                            labelText,
                            TextStyle(fontSize = 10.sp, fontFamily = vazirFont)
                        )

                        drawText(
                            textMeasurer = textMeasurer,
                            text = labelText,
                            style = TextStyle(
                                color = textColor.copy(alpha = 0.8f),
                                fontSize = 10.sp,
                                fontFamily = vazirFont
                            ),
                            topLeft = Offset(
                                paddingLeft - textLayoutResult.size.width - 6.dp.toPx(),
                                yPos - (textLayoutResult.size.height / 2)
                            )
                        )
                    }

                    // خط مبنا
                    drawLine(
                        color = Color.LightGray.copy(alpha = 0.5f),
                        start = Offset(paddingLeft, baselineY),
                        end = Offset(size.width - paddingRight, baselineY),
                        strokeWidth = 1.dp.toPx()
                    )

                    // ۳. رسم ستون‌ها
                    if (annualData.isNotEmpty()) {
                        val totalMonths = annualData.size
                        val sectionWidth = chartWidth / totalMonths
                        val barWidth = sectionWidth * 0.32f
                        val barSpacing = 1.5.dp.toPx()

                        annualData.forEachIndexed { index, data ->
                            val isSelected = index == selectedIndex

                            val sectionLeft = paddingLeft + (index * sectionWidth)
                            val totalGroupWidth = (barWidth * 2) + barSpacing
                            val groupStartLeft = sectionLeft + (sectionWidth - totalGroupWidth) / 2

                            val salesBarLeft = groupStartLeft
                            val profitBarLeft = groupStartLeft + barWidth + barSpacing

                            // ارتفاع بر اساس مقادیر خالص (منفی = صفر)
                            val salesBarHeight =
                                ((data.sales.toFloat() / finalMaxAmount) * chartHeight)
                                    .coerceIn(0f, chartHeight)
                            val profitBarHeight =
                                ((data.profit.toFloat() / finalMaxAmount) * chartHeight)
                                    .coerceIn(0f, chartHeight)

                            val activeAlpha =
                                if (selectedIndex == null || isSelected) 1.0f else 0.4f

                            // ─── ستون فروش خالص ───
                            if (salesBarHeight > 0f) {
                                drawRoundRect(
                                    color = salesColor.copy(alpha = activeAlpha),
                                    topLeft = Offset(salesBarLeft, baselineY - salesBarHeight),
                                    size = Size(barWidth, salesBarHeight),
                                    cornerRadius = CornerRadius(3.dp.toPx(), 3.dp.toPx())
                                )

                                // ⭐ کلاهک توخالی نارنجی: نشان می‌دهد فروش ناخالص کجا بود
                                if (showReturns && data.hasReturn) {
                                    val grossHeight =
                                        ((data.grossSales.toFloat() / finalMaxAmount) * chartHeight)
                                            .coerceIn(0f, chartHeight)
                                    val capHeight = (grossHeight - salesBarHeight)
                                        .coerceAtLeast(0f)

                                    if (capHeight > 0.5f) {
                                        drawRoundRect(
                                            color = AReturnAccent.copy(alpha = activeAlpha * 0.8f),
                                            topLeft = Offset(
                                                salesBarLeft,
                                                baselineY - salesBarHeight - capHeight
                                            ),
                                            size = Size(barWidth, capHeight),
                                            cornerRadius = CornerRadius(3.dp.toPx(), 3.dp.toPx()),
                                            style = Stroke(width = 1.2.dp.toPx())
                                        )
                                    }
                                }
                            }

                            // ─── ستون سود خالص ───
                            if (profitBarHeight > 0f) {
                                drawRoundRect(
                                    color = profitColor.copy(alpha = activeAlpha),
                                    topLeft = Offset(profitBarLeft, baselineY - profitBarHeight),
                                    size = Size(barWidth, profitBarHeight),
                                    cornerRadius = CornerRadius(3.dp.toPx(), 3.dp.toPx())
                                )
                            }

                            // ═══ ⭐ نوار مرجوعی زیر محور (مقیاس مستقل) ═══
                            if (showReturns && data.returnedAmount > 0L) {
                                val h = (data.returnedAmount.toFloat() / maxReturn) * stripHeight
                                drawRoundRect(
                                    color = AReturnAccent.copy(
                                        alpha = if (isSelected) 1f else activeAlpha * 0.75f
                                    ),
                                    topLeft = Offset(
                                        groupStartLeft,
                                        baselineY + 2.dp.toPx()
                                    ),
                                    size = Size(totalGroupWidth, h.coerceAtLeast(2.dp.toPx())),
                                    cornerRadius = CornerRadius(1.5.dp.toPx(), 1.5.dp.toPx())
                                )
                            }

                            // ─── نام ماه ───
                            val monthLabel = data.monthName.take(3)
                            val monthLayoutResult = textMeasurer.measure(
                                monthLabel,
                                TextStyle(fontSize = 9.sp, fontFamily = vazirFont)
                            )

                            drawText(
                                textMeasurer = textMeasurer,
                                text = monthLabel,
                                style = TextStyle(
                                    color = if (isSelected) textColor
                                    else textColor.copy(alpha = 0.7f),
                                    fontSize = 9.sp,
                                    fontWeight = if (isSelected) FontWeight.Bold
                                    else FontWeight.Normal,
                                    fontFamily = vazirFont
                                ),
                                topLeft = Offset(
                                    sectionLeft + (sectionWidth / 2) -
                                            (monthLayoutResult.size.width / 2),
                                    baselineY + stripHeight + 6.dp.toPx()
                                )
                            )

                            // ۴. تولتیپ
                            if (isSelected) {
                                val format = NumberFormat.getNumberInstance(Locale.US)

                                // ⭐ تفکیک کامل در ماه‌های مرجوعی‌دار
                                val tooltipText = buildString {
                                    append(data.monthName)
                                    if (data.hasReturn) {
                                        append("\nفروش ناخالص: ${format.format(data.grossSales)} ت")
                                        append("\nمرجوعی: -${format.format(data.returnedAmount)} ت")
                                        append("\nفروش خالص: ${format.format(data.sales)} ت")
                                        append("\nسود خالص: ${format.format(data.profit)} ت")
                                    } else {
                                        append("\nفروش: ${format.format(data.sales)} ت")
                                        append("\nسود: ${format.format(data.profit)} ت")
                                    }
                                }

                                val tooltipStyle = TextStyle(
                                    fontSize = 11.sp,
                                    fontFamily = vazirFont,
                                    fontWeight = FontWeight.SemiBold,
                                    lineHeight = 16.sp
                                )

                                val tooltipResult = textMeasurer.measure(
                                    text = tooltipText,
                                    style = tooltipStyle
                                )

                                val tooltipWidth = tooltipResult.size.width + 20.dp.toPx()
                                val tooltipHeight = tooltipResult.size.height + 12.dp.toPx()

                                val middleOfGroup = groupStartLeft + (totalGroupWidth / 2)
                                val tooltipX = (middleOfGroup - (tooltipWidth / 2))
                                    .coerceIn(
                                        paddingLeft,
                                        (size.width - tooltipWidth).coerceAtLeast(paddingLeft)
                                    )

                                val highestBarTop =
                                    baselineY - max(salesBarHeight, profitBarHeight)
                                val tooltipY = (highestBarTop - tooltipHeight - 12.dp.toPx())
                                    .coerceAtLeast(4.dp.toPx())

                                drawRoundRect(
                                    color = background,
                                    topLeft = Offset(tooltipX, tooltipY),
                                    size = Size(tooltipWidth, tooltipHeight),
                                    cornerRadius = CornerRadius(6.dp.toPx(), 6.dp.toPx())
                                )

                                // حاشیه نارنجی برای ماه‌های مرجوعی‌دار
                                if (data.hasReturn) {
                                    drawRoundRect(
                                        color = AReturnAccent.copy(alpha = 0.6f),
                                        topLeft = Offset(tooltipX, tooltipY),
                                        size = Size(tooltipWidth, tooltipHeight),
                                        cornerRadius = CornerRadius(6.dp.toPx(), 6.dp.toPx()),
                                        style = Stroke(width = 1.dp.toPx())
                                    )
                                }

                                drawText(
                                    textMeasurer = textMeasurer,
                                    text = tooltipText,
                                    style = tooltipStyle.copy(color = textColor),
                                    topLeft = Offset(
                                        tooltipX + 10.dp.toPx(),
                                        tooltipY + 6.dp.toPx()
                                    )
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

// ═══════════════════════════════════════════════════════════
//  ⭐ نوار خلاصه مرجوعی سال
// ═══════════════════════════════════════════════════════════

@Composable
private fun AnnualReturnSummaryBar(
    annualData: List<AnnualChartData>,
    showReturns: Boolean,
    onToggle: () -> Unit,
    font: FontFamily
) {
    val totalGross = annualData.sumOf { it.grossSales }
    val totalReturned = annualData.sumOf { it.returnedAmount }
    val monthsWithReturn = annualData.count { it.hasReturn }
    val worstMonth = annualData.maxByOrNull { it.returnedAmount }
    val format = remember { NumberFormat.getNumberInstance(Locale.US) }

    val returnRatio = if (totalGross > 0L) (totalReturned * 100f / totalGross) else 0f

    SowdaSurface(
        shape = RoundedCornerShape(12.dp),
        color = AReturnAccent.copy(alpha = 0.10f),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "مرجوعی امسال",
                        style = MaterialTheme.typography.labelSmall.copy(
                            fontFamily = font,
                            fontSize = 10.sp
                        ),
                        color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.7f)
                    )
                    Text(
                        text = "- ${format.format(totalReturned)} ت ",
                        style = MaterialTheme.typography.labelMedium.copy(
                            fontFamily = font,
                            fontWeight = FontWeight.Bold
                        ),
                        color = AReturnAccent
                    )
                }

                Spacer(Modifier.width(8.dp))

                SowdaSurface(
                    shape = RoundedCornerShape(8.dp),
                    color = if (showReturns) AReturnAccent.copy(alpha = 0.20f)
                    else Color.Transparent,
                    modifier = Modifier
                        .clickable { onToggle() }
                        .then(
                            if (!showReturns)
                                Modifier.border(
                                    1.dp,
                                    AReturnAccent.copy(alpha = 0.4f),
                                    RoundedCornerShape(8.dp)
                                )
                            else Modifier
                        )
                ) {
                    Text(
                        text = if (showReturns) "نمایش روی نمودار ✓" else "نمایش روی نمودار",
                        style = MaterialTheme.typography.labelSmall.copy(
                            fontFamily = font,
                            fontWeight = FontWeight.Bold,
                            fontSize = 10.sp
                        ),
                        color = AReturnAccent,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 5.dp)
                    )
                }
            }

            if (worstMonth != null && worstMonth.returnedAmount > 0L) {
                Spacer(Modifier.height(4.dp))
                Text(
                    text = "$monthsWithReturn ماه مرجوعی داشته • بیشترین: ${worstMonth.monthName} با ${
                        format.format(worstMonth.returnedAmount)
                    } ت",
                    style = MaterialTheme.typography.labelSmall.copy(
                        fontFamily = font,
                        fontSize = 10.sp
                    ),
                    color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.6f)
                )
            }
        }
    }
}

// ═══════════════════════════════════════════════════════════
//  Legend
// ═══════════════════════════════════════════════════════════

@Composable
private fun AnnualLegendItem(color: Color, label: String, font: FontFamily) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        Box(
            modifier = Modifier
                .size(10.dp)
                .background(color, RoundedCornerShape(2.dp))
        )
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall.copy(fontFamily = font),
            color = MaterialTheme.colorScheme.onSurface
        )
    }
}
