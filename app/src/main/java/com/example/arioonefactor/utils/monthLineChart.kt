package com.example.arioonefactor.utils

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
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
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
import kotlin.math.roundToInt

// ═══════════════════════════════════════════════════════════
//  ثابت‌های چیدمان (مشترک بین Canvas و تشخیص لمس)
// ═══════════════════════════════════════════════════════════

private val MPadLeft = 45.dp
private val MPadRight = 24.dp
private val MPadTop = 16.dp
private val MPadBottom = 48.dp           // فضای نوار مرجوعی + شماره روز
private val MInnerPadStart = 16.dp
private val MReturnStripHeight = 12.dp   // ارتفاع نوار مرجوعی زیر محور
private val MChartHeight = 235.dp

private val MReturnAccent = Color(0xFFEF6C00)

// ═══════════════════════════════════════════════════════════
//  دیتا کلاس نمودار ماهانه (با تفکیک مرجوعی)
// ═══════════════════════════════════════════════════════════

data class MonthChartData(
    val day: Int,

    // ─── ناخالص ───
    val grossSales: Long,
    val grossProfit: Long,

    // ─── مرجوعی ───
    val returnedAmount: Long,   // همیشه مثبت
    val returnedProfit: Long,   // سود از دست رفته (مثبت)
    val returnedCount: Int
) {
    /** فروش خالص — مبنای رسم خط */
    val sales: Long get() = grossSales - returnedAmount

    /** سود خالص — مبنای رسم خط */
    val profit: Long get() = grossProfit - returnedProfit

    val hasReturn: Boolean get() = returnedAmount != 0L || returnedCount > 0
}

// ═══════════════════════════════════════════════════════════
//  Main Composable
// ═══════════════════════════════════════════════════════════

@Composable
fun UnifiedMonthlySalesProfitChart(monthItems: List<ReceiptItem>) {

    // ۱. تجمیع روزانه با تفکیک فروش از مرجوعی
    val monthlyData = remember(monthItems) {
        if (monthItems.isEmpty()) return@remember emptyList<MonthChartData>()

        val groupedByDay = monthItems.groupBy { item ->
            item.date.substringAfterLast("/").trim().toIntOrNull() ?: 0
        }

        val maxDay = groupedByDay.keys.maxOrNull() ?: 1

        (1..maxDay).map { day ->
            val dayItems = groupedByDay[day] ?: emptyList()

            // ⭐ تفکیک بر اساس پرچم returned
            val sold = dayItems.filter { !it.returned }
            val returned = dayItems.filter { it.returned }

            MonthChartData(
                day = day,
                grossSales = sold.sumOf { it.totalPrice },
                grossProfit = sold.sumOf { it.profit },
                returnedAmount = returned.sumOf { it.totalPrice },
                returnedProfit = abs(returned.sumOf { it.profit }),
                returnedCount = returned.size
            )
        }
    }

    var selectedIndex by remember { mutableStateOf<Int?>(null) }
    var showReturns by remember { mutableStateOf(true) }   //  کلید نمایش مرجوعی

    val salesColor = MaterialTheme.colorScheme.primary
    val profitColor = remember { Color(0xFF10B981) }
    val surfaceColor = MaterialTheme.colorScheme.surface
    val backColor = MaterialTheme.colorScheme.background
    val textColor = MaterialTheme.colorScheme.onSurface
    val vazirFont = remember { FontFamily(Font(R.font.vazirmatn_fd_regular)) }

    if (monthlyData.isEmpty()) {
        Card(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            colors = CardDefaults.cardColors(
                containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.3f)
            )
        ) {
            Text(
                text = "هنوز تراکنشی در این ماه ثبت نشده است.",
                modifier = Modifier.padding(32.dp),
                color = MaterialTheme.colorScheme.onSurface,
                style = MaterialTheme.typography.bodyMedium.copy(fontFamily = vazirFont)
            )
        }
        return
    }

    val monthHasReturns = monthlyData.any { it.hasReturn }

    // ۲.  مقیاس محور Y فقط از مقادیر خالص — مرجوعی روی آن اثر ندارد
    val maxAmount = remember(monthlyData) {
        monthlyData.maxOfOrNull { max(it.sales, it.profit) }?.coerceAtLeast(0L) ?: 0L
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
    val maxReturn = remember(monthlyData) {
        monthlyData.maxOfOrNull { it.returnedAmount }?.coerceAtLeast(1L) ?: 1L
    }

    val textMeasurer = rememberTextMeasurer()

    Card(
        modifier = Modifier
            .fillMaxWidth()
            .padding(10.dp, 16.dp),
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
                    text = "تحلیل عملکرد \nمالی ماه جاری",
                    style = MaterialTheme.typography.titleMedium.copy(fontFamily = vazirFont),
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onSurface
                )
                Spacer(Modifier.width(20.dp))

                Column(horizontalAlignment = Alignment.Start) {
                    MonthLegendItem(
                        color = salesColor,
                        label = if (monthHasReturns) "فروش خالص" else "فروش کل",
                        font = vazirFont
                    )
                    MonthLegendItem(color = profitColor, label = "سود خالص", font = vazirFont)
                    if (monthHasReturns) {
                        MonthLegendItem(
                            color = MReturnAccent,
                            label = "مرجوعی",
                            font = vazirFont
                        )
                    }
                }
            }

            //  نوار خلاصه مرجوعی ماه
            if (monthHasReturns) {
                Spacer(modifier = Modifier.height(14.dp))
                MonthlyReturnSummaryBar(
                    monthlyData = monthlyData,
                    showReturns = showReturns,
                    onToggle = { showReturns = !showReturns },
                    font = vazirFont
                )
            }

            Spacer(modifier = Modifier.height(20.dp))

            BoxWithConstraints(modifier = Modifier.fillMaxWidth()) {
                val canvasWidth = constraints.maxWidth.toFloat()
                val density = LocalDensity.current

                //  همان مقادیر Canvas (قبلاً paddingBottom ناهماهنگ بود)
                val padLeftPx = with(density) { MPadLeft.toPx() }
                val padRightPx = with(density) { MPadRight.toPx() }
                val innerPadStartPx = with(density) { MInnerPadStart.toPx() }
                val chartWidthPx = canvasWidth - padLeftPx - padRightPx - innerPadStartPx

                fun indexAt(x: Float): Int {
                    val stepWidth = chartWidthPx / max(1, monthlyData.size - 1)
                    val i = ((x - padLeftPx - innerPadStartPx) / stepWidth).roundToInt()
                    return i.coerceIn(0, monthlyData.size - 1)
                }

                Canvas(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(MChartHeight)
                        .pointerInput(monthlyData) {
                            detectTapGestures(
                                onPress = { offset ->
                                    if (chartWidthPx > 0 && monthlyData.isNotEmpty()) {
                                        selectedIndex = indexAt(offset.x)
                                    }
                                    tryAwaitRelease()
                                    selectedIndex = null
                                }
                            )
                        }
                        .pointerInput(monthlyData) {
                            detectDragGestures(
                                onDragStart = { offset ->
                                    if (chartWidthPx > 0 && monthlyData.isNotEmpty()) {
                                        selectedIndex = indexAt(offset.x)
                                    }
                                },
                                onDrag = { change, _ ->
                                    if (chartWidthPx > 0 && monthlyData.isNotEmpty()) {
                                        selectedIndex = indexAt(change.position.x)
                                    }
                                },
                                onDragEnd = { selectedIndex = null },
                                onDragCancel = { selectedIndex = null }
                            )
                        }
                ) {
                    val paddingLeft = MPadLeft.toPx()
                    val paddingRight = MPadRight.toPx()
                    val paddingTop = MPadTop.toPx()
                    val innerPaddingStart = MInnerPadStart.toPx()
                    val paddingBottom = MPadBottom.toPx()
                    val stripHeight = MReturnStripHeight.toPx()

                    val chartWidth = size.width - paddingLeft - paddingRight - innerPaddingStart
                    val chartHeight = size.height - paddingBottom - paddingTop
                    val baselineY = size.height - paddingBottom

                    // ۳. خطوط راهنما و برچسب محور Y
                    ySteps.forEach { stepAmount ->
                        val yPos =
                            baselineY - ((stepAmount.toFloat() / finalMaxAmount) * chartHeight)

                        drawLine(
                            color = textColor.copy(alpha = 0.2f),
                            start = Offset(paddingLeft, yPos),
                            end = Offset(size.width - paddingRight, yPos),
                            strokeWidth = 1.dp.toPx(),
                            pathEffect = PathEffect.dashPathEffect(floatArrayOf(10f, 10f), 0f)
                        )

                        val labelText = if (stepAmount >= 1_000_000L) {
                            if (stepAmount % 1_000_000L == 0L) "${stepAmount / 1_000_000} م"
                            else "${stepAmount.toFloat() / 1_000_000} م"
                        } else {
                            "${stepAmount / 1_000} ه"
                        }

                        val textLayoutResult = textMeasurer.measure(
                            labelText,
                            TextStyle(fontSize = 10.sp, fontFamily = vazirFont)
                        )

                        drawText(
                            textMeasurer = textMeasurer,
                            text = labelText,
                            style = TextStyle(
                                color = textColor.copy(alpha = 0.6f),
                                fontSize = 10.sp,
                                fontWeight = FontWeight.Bold,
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

                    // نقاط
                    val salesPoints = mutableListOf<Offset>()
                    val profitPoints = mutableListOf<Offset>()

                    monthlyData.forEachIndexed { index, data ->
                        val x = paddingLeft + innerPaddingStart +
                                (index.toFloat() / max(1, monthlyData.size - 1)) * chartWidth

                        // مقادیر منفی روی خط پایه می‌نشینند
                        val ySales =
                            (baselineY - ((data.sales.toFloat() / finalMaxAmount) * chartHeight))
                                .coerceIn(paddingTop, baselineY)
                        val yProfit =
                            (baselineY - ((data.profit.toFloat() / finalMaxAmount) * chartHeight))
                                .coerceIn(paddingTop, baselineY)

                        salesPoints.add(Offset(x, ySales))
                        profitPoints.add(Offset(x, yProfit))
                    }

                    if (salesPoints.isNotEmpty()) {

                        // ۴. گرادیان زیر خط فروش
                        val fillPath = Path().apply {
                            moveTo(salesPoints.first().x, baselineY)
                            salesPoints.forEach { lineTo(it.x, it.y) }
                            lineTo(salesPoints.last().x, baselineY)
                            close()
                        }
                        drawPath(
                            path = fillPath,
                            brush = Brush.verticalGradient(
                                colors = listOf(salesColor.copy(alpha = 0.12f), Color.Transparent),
                                startY = paddingTop,
                                endY = baselineY
                            )
                        )

                        // ۵. خط فروش خالص
                        val salesStrokePath = Path().apply {
                            moveTo(salesPoints.first().x, salesPoints.first().y)
                            for (i in 1 until salesPoints.size) {
                                lineTo(salesPoints[i].x, salesPoints[i].y)
                            }
                        }
                        drawPath(
                            path = salesStrokePath,
                            color = salesColor,
                            style = Stroke(
                                width = 2.5.dp.toPx(),
                                cap = StrokeCap.Round,
                                join = StrokeJoin.Round
                            )
                        )

                        // ۶. خط سود خالص
                        val profitStrokePath = Path().apply {
                            moveTo(profitPoints.first().x, profitPoints.first().y)
                            for (i in 1 until profitPoints.size) {
                                lineTo(profitPoints[i].x, profitPoints[i].y)
                            }
                        }
                        drawPath(
                            path = profitStrokePath,
                            color = profitColor,
                            style = Stroke(
                                width = 2.5.dp.toPx(),
                                cap = StrokeCap.Round,
                                join = StrokeJoin.Round
                            )
                        )

                        // ═══  نوار مرجوعی: زیر محور، مقیاس مستقل ═══
                        if (showReturns) {
                            // عرض میله بر اساس تراکم روزها
                            val rawBar = (chartWidth / max(1, monthlyData.size)) * 0.55f
                            val barWidth = rawBar.coerceIn(2.dp.toPx(), 7.dp.toPx())

                            monthlyData.forEachIndexed { index, data ->
                                if (data.returnedAmount > 0L) {
                                    val x = salesPoints[index].x
                                    val h = (data.returnedAmount.toFloat() / maxReturn) * stripHeight
                                    drawRoundRect(
                                        color = MReturnAccent.copy(
                                            alpha = if (index == selectedIndex) 1f else 0.75f
                                        ),
                                        topLeft = Offset(x - barWidth / 2, baselineY + 2.dp.toPx()),
                                        size = Size(barWidth, h.coerceAtLeast(2.dp.toPx())),
                                        cornerRadius = CornerRadius(1.5.dp.toPx(), 1.5.dp.toPx())
                                    )
                                }
                            }
                        }

                        // ۷. نقاط و شماره روزها
                        val labelStep = when {
                            monthlyData.size <= 15 -> 1
                            monthlyData.size <= 31 -> 2
                            else -> 3
                        }

                        monthlyData.forEachIndexed { index, data ->
                            val sPoint = salesPoints[index]
                            val pPoint = profitPoints[index]
                            val isSelected = index == selectedIndex
                            val dayLabel = data.day.toString()

                            if (isSelected) {
                                drawCircle(color = salesColor, radius = 5.dp.toPx(), center = sPoint)
                                drawCircle(color = profitColor, radius = 5.dp.toPx(), center = pPoint)
                            } else {
                                drawCircle(
                                    color = surfaceColor,
                                    radius = 2.5.dp.toPx(),
                                    center = sPoint
                                )
                                drawCircle(
                                    color = salesColor.copy(alpha = 0.6f),
                                    radius = 2.5.dp.toPx(),
                                    style = Stroke(width = 1.2.dp.toPx()),
                                    center = sPoint
                                )
                                drawCircle(
                                    color = surfaceColor,
                                    radius = 2.5.dp.toPx(),
                                    center = pPoint
                                )
                                drawCircle(
                                    color = profitColor.copy(alpha = 0.6f),
                                    radius = 2.5.dp.toPx(),
                                    style = Stroke(width = 1.2.dp.toPx()),
                                    center = pPoint
                                )
                            }

                            //  حلقه نارنجی روی روزهای مرجوعی‌دار
                            if (data.hasReturn && showReturns) {
                                drawCircle(
                                    color = MReturnAccent,
                                    radius = 5.5.dp.toPx(),
                                    style = Stroke(width = 1.3.dp.toPx()),
                                    center = sPoint
                                )
                            }

                            if (index % labelStep == 0 || index == monthlyData.lastIndex) {
                                val dayLayoutResult = textMeasurer.measure(
                                    dayLabel,
                                    TextStyle(fontSize = 10.sp, fontFamily = vazirFont)
                                )
                                drawText(
                                    textMeasurer = textMeasurer,
                                    text = dayLabel,
                                    style = TextStyle(
                                        color = if (isSelected) textColor
                                        else textColor.copy(alpha = 0.8f),
                                        fontSize = 10.sp,
                                        fontWeight = if (isSelected) FontWeight.Bold
                                        else FontWeight.Normal,
                                        fontFamily = vazirFont
                                    ),
                                    topLeft = Offset(
                                        sPoint.x - (dayLayoutResult.size.width / 2),
                                        baselineY + stripHeight + 6.dp.toPx()
                                    )
                                )
                            }
                        }

                        // ۸. تولتیپ
                        selectedIndex?.let { index ->
                            if (index in monthlyData.indices) {
                                val data = monthlyData[index]
                                val targetX = salesPoints[index].x
                                val format = NumberFormat.getNumberInstance(Locale.US)

                                //  در روزهای مرجوعی‌دار تفکیک کامل
                                val tooltipText = buildString {
                                    append("روز ${data.day} ماه")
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

                                val tooltipX = (targetX - (tooltipWidth / 2)).coerceIn(
                                    paddingLeft,
                                    (size.width - tooltipWidth).coerceAtLeast(paddingLeft)
                                )
                                val tooltipY =
                                    (salesPoints[index].y - tooltipHeight - 16.dp.toPx())
                                        .coerceAtLeast(paddingTop)

                                // سایه
                                drawRoundRect(
                                    color = Color.Black.copy(alpha = 0.15f),
                                    topLeft = Offset(tooltipX, tooltipY + 2.dp.toPx()),
                                    size = Size(tooltipWidth, tooltipHeight),
                                    cornerRadius = CornerRadius(8.dp.toPx(), 8.dp.toPx())
                                )

                                // بدنه
                                drawRoundRect(
                                    color = backColor,
                                    topLeft = Offset(tooltipX, tooltipY),
                                    size = Size(tooltipWidth, tooltipHeight),
                                    cornerRadius = CornerRadius(8.dp.toPx(), 8.dp.toPx())
                                )

                                // حاشیه نارنجی برای روزهای مرجوعی‌دار
                                if (data.hasReturn) {
                                    drawRoundRect(
                                        color = MReturnAccent.copy(alpha = 0.6f),
                                        topLeft = Offset(tooltipX, tooltipY),
                                        size = Size(tooltipWidth, tooltipHeight),
                                        cornerRadius = CornerRadius(8.dp.toPx(), 8.dp.toPx()),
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
//   نوار خلاصه مرجوعی ماه
// ═══════════════════════════════════════════════════════════

@Composable
private fun MonthlyReturnSummaryBar(
    monthlyData: List<MonthChartData>,
    showReturns: Boolean,
    onToggle: () -> Unit,
    font: FontFamily
) {
    val totalGross = monthlyData.sumOf { it.grossSales }
    val totalReturned = monthlyData.sumOf { it.returnedAmount }
    val daysWithReturn = monthlyData.count { it.hasReturn }
    val worstDay = monthlyData.maxByOrNull { it.returnedAmount }
    val format = remember { NumberFormat.getNumberInstance(Locale.US) }

    val returnRatio = if (totalGross > 0L) (totalReturned * 100f / totalGross) else 0f

    Surface(
        shape = RoundedCornerShape(12.dp),
        color = MReturnAccent.copy(alpha = 0.10f),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "مرجوعی این ماه",
                        style = MaterialTheme.typography.labelSmall.copy(
                            fontFamily = font,
                            fontSize = 10.sp
                        ),
                        color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.7f)
                    )
                    Text(
                        text = "- ${format.format(totalReturned)} ت  ",
                        style = MaterialTheme.typography.labelMedium.copy(
                            fontFamily = font,
                            fontWeight = FontWeight.Bold
                        ),
                        color = MReturnAccent
                    )
                }

                Spacer(Modifier.width(8.dp))

                Surface(
                    shape = RoundedCornerShape(8.dp),
                    color = if (showReturns) MReturnAccent.copy(alpha = 0.20f)
                    else Color.Transparent,
                    modifier = Modifier
                        .clickable { onToggle() }
                        .then(
                            if (!showReturns)
                                Modifier.border(
                                    1.dp,
                                    MReturnAccent.copy(alpha = 0.4f),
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
                        color = MReturnAccent,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 5.dp)
                    )
                }
            }

            if (worstDay != null && worstDay.returnedAmount > 0L) {
                Spacer(Modifier.height(4.dp))
                Text(
                    text = "$daysWithReturn روز مرجوعی داشته • بیشترین: روز ${worstDay.day} با ${
                        format.format(worstDay.returnedAmount)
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
private fun MonthLegendItem(color: Color, label: String, font: FontFamily) {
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
