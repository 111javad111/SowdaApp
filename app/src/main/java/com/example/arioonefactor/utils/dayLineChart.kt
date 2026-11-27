package com.example.arioonefactor.utils

import com.example.arioonefactor.ui.components.SowdaCard
import com.example.arioonefactor.ui.components.SowdaIconButton
import com.example.arioonefactor.ui.components.SowdaSurface

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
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
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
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
import com.example.arioonefactor.ui.screans.normalizeShamsi
import com.example.arioonefactor.ui.screans.shamsiAddDays
import com.example.arioonefactor.ui.screans.shamsiToday
import com.example.arioonefactor.ui.screans.shamsiWeekOfYear
import com.example.arioonefactor.ui.screans.shamsiWeekdayIndex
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

private val PadLeft = 40.dp
private val PadRight = 24.dp
private val PadTop = 16.dp
private val PadBottom = 58.dp
private val InnerPadStart = 16.dp
private val ReturnStripHeight = 14.dp
private val ChartHeight = 225.dp

private val ReturnAccent = Color(0xFFEF6C00)

// ═══════════════════════════════════════════════════════════
//  Data Models
// ═══════════════════════════════════════════════════════════

data class DayChartData(
    val weekday: String,
    val date: String,      // "1405/02/01"
    val shortDate: String, // "02/01"

    // ─── ناخالص ───
    val grossSales: Long,
    val grossProfit: Long,

    // ─── مرجوعی ───
    val returnedAmount: Long,
    val returnedProfit: Long,
    val returnedCount: Int
) {
    /** فروش خالص — مبنای رسم خط چارت */
    val sales: Long get() = grossSales - returnedAmount

    /** سود خالص — مبنای رسم خط چارت */
    val profit: Long get() = grossProfit - returnedProfit

    val hasReturn: Boolean get() = returnedAmount != 0L || returnedCount > 0
}

data class WeekInfo(
    val title: String,
    val subtitle: String,
    val isCurrentWeek: Boolean
)

// ═══════════════════════════════════════════════════════════
//  Main Composable
// ═══════════════════════════════════════════════════════════

@Composable
fun UnifiedSalesProfitChart(receiptItems: List<ReceiptItem>) {

    val salesColor = MaterialTheme.colorScheme.primary
    val profitColor = remember { Color(0xFF10B981) }
    val surfaceColor = MaterialTheme.colorScheme.surface
    val vazirFont = remember { FontFamily(Font(R.font.vazirmatn_fd_regular)) }

    var weekOffset by remember { mutableIntStateOf(0) }
    var selectedIndex by remember { mutableStateOf<Int?>(null) }
    var showReturns by remember { mutableStateOf(true) }

    val weekInfo = remember(weekOffset) { getWeekInfo(weekOffset) }
    val weeklyData = remember(receiptItems, weekOffset) {
        buildWeekData(receiptItems, weekOffset)
    }
    val weekHasReturns = weeklyData.any { it.hasReturn }

    SowdaCard(
        modifier = Modifier
            .fillMaxWidth()
            .padding(2.dp, 1.dp),
        colors = CardDefaults.cardColors(containerColor = surfaceColor),
        elevation = CardDefaults.elevatedCardElevation(2.dp)
    ) {
        Column(modifier = Modifier.padding(12.dp, 16.dp)) {

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.Top
            ) {
                Text(
                    text = "تحلیل وضعیت مالی",
                    style = MaterialTheme.typography.titleMedium.copy(fontFamily = vazirFont),
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onSurface
                )
                Column(horizontalAlignment = Alignment.Start) {
                    LegendItem(color = salesColor, label = "فروش خالص", font = vazirFont)
                    LegendItem(color = profitColor, label = "سود خالص", font = vazirFont)
                    if (weekHasReturns) {
                        LegendItem(color = ReturnAccent, label = "مرجوعی", font = vazirFont)
                    }
                }
            }

            Spacer(modifier = Modifier.height(16.dp))

            WeekNavigator(
                weekInfo = weekInfo,
                onPrev = { weekOffset++ },
                onNext = { if (weekOffset > 0) weekOffset-- },
                font = vazirFont
            )

            if (weekHasReturns) {
                Spacer(modifier = Modifier.height(10.dp))
                ReturnSummaryBar(
                    weeklyData = weeklyData,
                    showReturns = showReturns,
                    onToggle = { showReturns = !showReturns },
                    font = vazirFont
                )
            }

            Spacer(modifier = Modifier.height(16.dp))

            AnimatedContent(
                targetState = weekOffset,
                transitionSpec = {
                    val direction = if (targetState > initialState) 1 else -1
                    val enter = slideInHorizontally(
                        animationSpec = tween(350, easing = FastOutSlowInEasing),
                        initialOffsetX = { fullWidth -> direction * fullWidth }
                    ) + fadeIn(animationSpec = tween(350))
                    val exit = slideOutHorizontally(
                        animationSpec = tween(350, easing = FastOutSlowInEasing),
                        targetOffsetX = { fullWidth -> -direction * fullWidth }
                    ) + fadeOut(animationSpec = tween(350))
                    enter togetherWith exit
                },
                label = "weekTransition"
            ) { currentOffset ->
                ChartContent(
                    weeklyData = buildWeekData(receiptItems, currentOffset),
                    selectedIndex = selectedIndex,
                    onSelect = { selectedIndex = it },
                    showReturns = showReturns,
                    salesColor = salesColor,
                    profitColor = profitColor,
                    surfaceColor = surfaceColor,
                    vazirFont = vazirFont
                )
            }
        }
    }
}

// ═══════════════════════════════════════════════════════════
//  نسخه بدون ناوبری هفته
// ═══════════════════════════════════════════════════════════

@Composable
fun DaySalesProfitChart(receiptItems: List<ReceiptItem>) {

    val salesColor = MaterialTheme.colorScheme.primary
    val profitColor = remember { Color(0xFF10B981) }
    val surfaceColor = MaterialTheme.colorScheme.surface
    val vazirFont = remember { FontFamily(Font(R.font.vazirmatn_fd_regular)) }

    var selectedIndex by remember { mutableStateOf<Int?>(null) }
    var showReturns by remember { mutableStateOf(true) }

    val weekInfo = remember { getWeekInfo(0) }
    val weeklyData = remember(receiptItems) { buildWeekData(receiptItems, 0) }
    val weekHasReturns = weeklyData.any { it.hasReturn }

    SowdaCard(
        modifier = Modifier
            .fillMaxWidth()
            .padding(2.dp, 1.dp),
        colors = CardDefaults.cardColors(containerColor = surfaceColor),
        elevation = CardDefaults.elevatedCardElevation(2.dp)
    ) {
        Column(modifier = Modifier.padding(12.dp, 16.dp)) {

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.Top
            ) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Text(
                        text = weekInfo.title,
                        style = MaterialTheme.typography.titleSmall.copy(
                            fontFamily = vazirFont,
                            fontWeight = FontWeight.Bold
                        ),
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Text(
                        text = weekInfo.subtitle,
                        style = MaterialTheme.typography.labelSmall.copy(fontFamily = vazirFont),
                        color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.8f)
                    )
                }
                Column(horizontalAlignment = Alignment.Start) {
                    LegendItem(color = salesColor, label = "فروش خالص", font = vazirFont)
                    LegendItem(color = profitColor, label = "سود خالص", font = vazirFont)
                    if (weekHasReturns) {
                        LegendItem(color = ReturnAccent, label = "مرجوعی", font = vazirFont)
                    }
                }
            }

            if (weekHasReturns) {
                Spacer(modifier = Modifier.height(10.dp))
                ReturnSummaryBar(
                    weeklyData = weeklyData,
                    showReturns = showReturns,
                    onToggle = { showReturns = !showReturns },
                    font = vazirFont
                )
            }

            Spacer(modifier = Modifier.height(8.dp))

            ChartContent(
                weeklyData = weeklyData,
                selectedIndex = selectedIndex,
                onSelect = { selectedIndex = it },
                showReturns = showReturns,
                salesColor = salesColor,
                profitColor = profitColor,
                surfaceColor = surfaceColor,
                vazirFont = vazirFont
            )
        }
    }
}

// ═══════════════════════════════════════════════════════════
//  ⭐ نوار خلاصه مرجوعی هفته
// ═══════════════════════════════════════════════════════════

@Composable
private fun ReturnSummaryBar(
    weeklyData: List<DayChartData>,
    showReturns: Boolean,
    onToggle: () -> Unit,
    font: FontFamily
) {
    val totalGross = weeklyData.sumOf { it.grossSales }
    val totalReturned = weeklyData.sumOf { it.returnedAmount }
    val daysWithReturn = weeklyData.count { it.hasReturn }
    val format = remember { NumberFormat.getNumberInstance(Locale.US) }

    // ✅ حالا واقعاً استفاده می‌شود
    val returnRatio = if (totalGross > 0L) (totalReturned * 100f / totalGross) else 0f
    val ratioText = String.format(Locale.US, "%.1f", returnRatio)

    SowdaSurface(
        shape = RoundedCornerShape(12.dp),
        color = ReturnAccent.copy(alpha = 0.10f),
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 10.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = "مرجوعی این هفته",
                    style = MaterialTheme.typography.labelSmall.copy(
                        fontFamily = font,
                        fontSize = 10.sp
                    ),
                    color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.7f)
                )
                Text(
                    text = "- ${format.format(totalReturned)} ت  •  $daysWithReturn روز  •  ٪$ratioText از فروش",
                    style = MaterialTheme.typography.labelMedium.copy(
                        fontFamily = font,
                        fontWeight = FontWeight.Bold
                    ),
                    color = ReturnAccent
                )
            }

            Spacer(Modifier.width(8.dp))

            SowdaSurface(
                shape = RoundedCornerShape(8.dp),
                color = if (showReturns) ReturnAccent.copy(alpha = 0.20f) else Color.Transparent,
                modifier = Modifier
                    .clickable { onToggle() }
                    .then(
                        if (!showReturns)
                            Modifier.border(
                                1.dp,
                                ReturnAccent.copy(alpha = 0.4f),
                                RoundedCornerShape(8.dp)
                            )
                        else Modifier
                    )
            ) {
                Text(
                    text = if (showReturns) "روی نمودار ✓" else "روی نمودار",
                    style = MaterialTheme.typography.labelSmall.copy(
                        fontFamily = font,
                        fontWeight = FontWeight.Bold,
                        fontSize = 10.sp
                    ),
                    color = ReturnAccent,
                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 5.dp)
                )
            }
        }
    }
}

// ═══════════════════════════════════════════════════════════
//  Week Navigator
// ═══════════════════════════════════════════════════════════

@Composable
private fun WeekNavigator(
    weekInfo: WeekInfo,
    onPrev: () -> Unit,
    onNext: () -> Unit,
    font: FontFamily
) {
    SowdaSurface(
        shape = RoundedCornerShape(12.dp),
        color = MaterialTheme.colorScheme.background,
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 8.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            SowdaIconButton(onClick = onPrev) {
                Text("قبل", color = MaterialTheme.colorScheme.primary)
            }

            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Text(
                    text = weekInfo.title,
                    style = MaterialTheme.typography.titleSmall.copy(
                        fontFamily = font,
                        fontWeight = FontWeight.Bold
                    ),
                    color = MaterialTheme.colorScheme.onSurface
                )
                Text(
                    text = weekInfo.subtitle,
                    style = MaterialTheme.typography.labelSmall.copy(fontFamily = font),
                    color = MaterialTheme.colorScheme.onSurface.copy(0.8f)
                )
            }

            SowdaIconButton(
                onClick = onNext,
                enabled = weekInfo.isCurrentWeek.not()
            ) {
                Text(
                    "بعد",
                    color = if (weekInfo.isCurrentWeek.not())
                        MaterialTheme.colorScheme.primary
                    else
                        MaterialTheme.colorScheme.onSurface.copy(alpha = 0.6f)
                )
            }
        }
    }
}

// ═══════════════════════════════════════════════════════════
//  Chart Content
// ═══════════════════════════════════════════════════════════

@Composable
private fun ChartContent(
    weeklyData: List<DayChartData>,
    selectedIndex: Int?,
    onSelect: (Int?) -> Unit,
    showReturns: Boolean,
    salesColor: Color,
    profitColor: Color,
    surfaceColor: Color,
    vazirFont: FontFamily
) {
    val textColor = MaterialTheme.colorScheme.onSurface
    val background = MaterialTheme.colorScheme.background

    val isEmpty = weeklyData.all {
        it.grossSales == 0L && it.grossProfit == 0L && it.returnedAmount == 0L
    }
    if (isEmpty) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(ChartHeight),
            contentAlignment = Alignment.Center
        ) {
            Text(
                text = "تراکنشی در این هفته یافت نشد",
                style = MaterialTheme.typography.bodyMedium.copy(fontFamily = vazirFont),
                color = MaterialTheme.colorScheme.onSurface
            )
        }
        return
    }

    // ⭐ مقیاس محور Y فقط از مقادیر خالص
    val maxAmount = remember(weeklyData) {
        weeklyData.maxOfOrNull { max(it.sales, it.profit) }?.coerceAtLeast(0L) ?: 0L
    }
    val (finalMaxAmount, ySteps) = remember(maxAmount) { computeChartConfig(maxAmount) }

    val maxReturn = remember(weeklyData) {
        weeklyData.maxOfOrNull { it.returnedAmount }?.coerceAtLeast(1L) ?: 1L
    }

    val textMeasurer = rememberTextMeasurer()

    BoxWithConstraints(modifier = Modifier.fillMaxWidth()) {
        val canvasWidth = constraints.maxWidth.toFloat()
        val density = LocalDensity.current

        val padLeftPx = with(density) { PadLeft.toPx() }
        val padRightPx = with(density) { PadRight.toPx() }
        val innerPadStartPx = with(density) { InnerPadStart.toPx() }
        val chartWidthPx = canvasWidth - padLeftPx - padRightPx - innerPadStartPx

        fun indexAt(x: Float): Int {
            val stepWidth = chartWidthPx / max(1, weeklyData.size - 1)
            val i = ((x - padLeftPx - innerPadStartPx) / stepWidth).roundToInt()
            return i.coerceIn(0, weeklyData.size - 1)
        }

        Canvas(
            modifier = Modifier
                .fillMaxWidth()
                .height(ChartHeight)
                .pointerInput(weeklyData) {
                    detectTapGestures(
                        onPress = { offset: Offset ->
                            if (chartWidthPx > 0 && weeklyData.isNotEmpty()) {
                                onSelect(indexAt(offset.x))
                            }
                            tryAwaitRelease()
                            onSelect(null)
                        }
                    )
                }
                .pointerInput(weeklyData) {
                    detectDragGestures(
                        onDragStart = { offset: Offset ->
                            if (chartWidthPx > 0 && weeklyData.isNotEmpty()) {
                                onSelect(indexAt(offset.x))
                            }
                        },
                        onDrag = { change: PointerInputChange, _ ->
                            if (chartWidthPx > 0 && weeklyData.isNotEmpty()) {
                                onSelect(indexAt(change.position.x))
                            }
                        },
                        onDragEnd = { onSelect(null) },
                        onDragCancel = { onSelect(null) }
                    )
                }
        ) {
            val paddingLeft = PadLeft.toPx()
            val paddingRight = PadRight.toPx()
            val paddingTop = PadTop.toPx()
            val innerPaddingStart = InnerPadStart.toPx()
            val paddingBottom = PadBottom.toPx()
            val stripHeight = ReturnStripHeight.toPx()

            val chartWidth = size.width - paddingLeft - paddingRight - innerPaddingStart
            val chartHeight = size.height - paddingBottom - paddingTop
            val baselineY = size.height - paddingBottom

            // ─── خطوط راهنمای افقی ───
            ySteps.forEach { stepAmount ->
                val yPos = baselineY - ((stepAmount.toFloat() / finalMaxAmount) * chartHeight)
                drawLine(
                    color = textColor.copy(alpha = 0.2f),
                    start = Offset(paddingLeft, yPos),
                    end = Offset(size.width - paddingRight, yPos),
                    strokeWidth = 1.dp.toPx(),
                    pathEffect = PathEffect.dashPathEffect(floatArrayOf(10f, 10f), 0f)
                )
                val labelText = when {
                    stepAmount >= 1_000_000L -> "${stepAmount / 1_000_000} م"
                    stepAmount >= 1_000L -> "${stepAmount / 1_000} ه"
                    else -> "$stepAmount ت"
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
                        fontFamily = vazirFont
                    ),
                    topLeft = Offset(
                        paddingLeft - textLayoutResult.size.width - 6.dp.toPx(),
                        yPos - (textLayoutResult.size.height / 2)
                    )
                )
            }

            // ─── محور افقی ───
            drawLine(
                color = textColor.copy(alpha = 0.4f),
                start = Offset(paddingLeft, baselineY),
                end = Offset(size.width - paddingRight, baselineY),
                strokeWidth = 1.dp.toPx()
            )

            // ─── نقاط ───
            val salesPoints = mutableListOf<Offset>()
            val profitPoints = mutableListOf<Offset>()

            weeklyData.forEachIndexed { index, data ->
                val x = paddingLeft + innerPaddingStart +
                        (index.toFloat() / max(1, weeklyData.size - 1)) * chartWidth

                val ySales = (baselineY - ((data.sales.toFloat() / finalMaxAmount) * chartHeight))
                    .coerceIn(paddingTop, baselineY)
                val yProfit = (baselineY - ((data.profit.toFloat() / finalMaxAmount) * chartHeight))
                    .coerceIn(paddingTop, baselineY)

                salesPoints.add(Offset(x, ySales))
                profitPoints.add(Offset(x, yProfit))
            }

            if (salesPoints.isNotEmpty()) {

                // ─── سطح زیر نمودار فروش ───
                val salesFillPath = Path().apply {
                    moveTo(salesPoints.first().x, baselineY)
                    salesPoints.forEach { lineTo(it.x, it.y) }
                    lineTo(salesPoints.last().x, baselineY)
                    close()
                }
                drawPath(
                    path = salesFillPath,
                    brush = Brush.verticalGradient(
                        colors = listOf(salesColor.copy(alpha = 0.12f), Color.Transparent),
                        startY = paddingTop,
                        endY = baselineY
                    )
                )

                // ─── خط فروش خالص ───
                val salesStrokePath = Path().apply {
                    moveTo(salesPoints.first().x, salesPoints.first().y)
                    for (i in 1 until salesPoints.size) lineTo(salesPoints[i].x, salesPoints[i].y)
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

                // ─── خط سود خالص ───
                val profitStrokePath = Path().apply {
                    moveTo(profitPoints.first().x, profitPoints.first().y)
                    for (i in 1 until profitPoints.size) lineTo(profitPoints[i].x, profitPoints[i].y)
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

                // ═══════ ⭐ نوار مرجوعی: زیر محور، مقیاس مستقل ═══════
                if (showReturns) {
                    val barWidth = 7.dp.toPx()
                    weeklyData.forEachIndexed { index, data ->
                        if (data.returnedAmount > 0L) {
                            val x = salesPoints[index].x
                            val h = (data.returnedAmount.toFloat() / maxReturn) * stripHeight
                            drawRoundRect(
                                color = ReturnAccent.copy(
                                    alpha = if (index == selectedIndex) 1f else 0.75f
                                ),
                                topLeft = Offset(x - barWidth / 2, baselineY + 2.dp.toPx()),
                                size = Size(barWidth, h.coerceAtLeast(2.dp.toPx())),
                                cornerRadius = CornerRadius(2.dp.toPx(), 2.dp.toPx())
                            )
                        }
                    }
                }

                // ─── نقاط روی خطوط ───
                weeklyData.forEachIndexed { index, data ->
                    val sPoint = salesPoints[index]
                    val pPoint = profitPoints[index]
                    val isSelected = index == selectedIndex

                    if (isSelected) {
                        drawCircle(color = salesColor, radius = 5.dp.toPx(), center = sPoint)
                        drawCircle(color = profitColor, radius = 5.dp.toPx(), center = pPoint)
                    } else {
                        drawCircle(color = surfaceColor, radius = 3.dp.toPx(), center = sPoint)
                        drawCircle(
                            color = salesColor.copy(alpha = 0.7f),
                            radius = 3.dp.toPx(),
                            style = Stroke(width = 1.5.dp.toPx()),
                            center = sPoint
                        )
                        drawCircle(color = surfaceColor, radius = 3.dp.toPx(), center = pPoint)
                        drawCircle(
                            color = profitColor.copy(alpha = 0.7f),
                            radius = 3.dp.toPx(),
                            style = Stroke(width = 1.5.dp.toPx()),
                            center = pPoint
                        )
                    }

                    // ⭐ حلقه نارنجی دور نقطه‌ی روزهای مرجوعی‌دار
                    if (data.hasReturn && showReturns) {
                        drawCircle(
                            color = ReturnAccent,
                            radius = 6.5.dp.toPx(),
                            style = Stroke(width = 1.5.dp.toPx()),
                            center = sPoint
                        )
                    }

                    // برچسب روز
                    val dayLayoutResult = textMeasurer.measure(
                        data.weekday,
                        TextStyle(fontSize = 10.sp, fontFamily = vazirFont)
                    )
                    drawText(
                        textMeasurer = textMeasurer,
                        text = data.weekday,
                        style = TextStyle(
                            color = if (isSelected) textColor else textColor.copy(alpha = 0.8f),
                            fontSize = 10.sp,
                            fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Normal,
                            fontFamily = vazirFont
                        ),
                        topLeft = Offset(
                            sPoint.x - (dayLayoutResult.size.width / 2),
                            baselineY + stripHeight + 5.dp.toPx()
                        )
                    )

                    // برچسب تاریخ
                    val dateLayoutResult = textMeasurer.measure(
                        data.shortDate,
                        TextStyle(fontSize = 8.sp, fontFamily = vazirFont)
                    )
                    drawText(
                        textMeasurer = textMeasurer,
                        text = data.shortDate,
                        style = TextStyle(
                            color = if (isSelected) textColor else textColor.copy(alpha = 0.8f),
                            fontSize = 8.sp,
                            fontFamily = vazirFont
                        ),
                        topLeft = Offset(
                            sPoint.x - (dateLayoutResult.size.width / 2),
                            baselineY + stripHeight + 18.dp.toPx()
                        )
                    )
                }

                // ─── تولتیپ ───
                selectedIndex?.let { index ->
                    if (index in weeklyData.indices) {
                        val data = weeklyData[index]
                        val targetX = salesPoints[index].x
                        val format = NumberFormat.getNumberInstance(Locale.US)

                        val tooltipText = buildString {
                            append("${data.weekday} (${data.date})")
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
                            lineHeight = 16.sp
                        )
                        val tooltipResult = textMeasurer.measure(
                            text = tooltipText,
                            style = tooltipStyle
                        )
                        val tooltipWidth = tooltipResult.size.width + 20.dp.toPx()
                        val tooltipHeight = tooltipResult.size.height + 12.dp.toPx()
                        val tooltipX = (targetX - (tooltipWidth / 2))
                            .coerceIn(
                                paddingLeft,
                                (size.width - tooltipWidth).coerceAtLeast(paddingLeft)
                            )
                        val tooltipY = (salesPoints[index].y - tooltipHeight - 16.dp.toPx())
                            .coerceAtLeast(paddingTop)

                        drawRoundRect(
                            color = background,
                            topLeft = Offset(tooltipX, tooltipY),
                            size = Size(tooltipWidth, tooltipHeight),
                            cornerRadius = CornerRadius(8.dp.toPx(), 8.dp.toPx())
                        )
                        if (data.hasReturn) {
                            drawRoundRect(
                                color = ReturnAccent.copy(alpha = 0.6f),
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
                            topLeft = Offset(tooltipX + 10.dp.toPx(), tooltipY + 6.dp.toPx())
                        )
                    }
                }
            }
        }
    }
}

// ═══════════════════════════════════════════════════════════
//  Legend Item
// ═══════════════════════════════════════════════════════════

@Composable
private fun LegendItem(color: Color, label: String, font: FontFamily) {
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

// ═══════════════════════════════════════════════════════════
//  Date Utilities — ✅ بدون java.time، سازگار با API 24
// ═══════════════════════════════════════════════════════════

private val weekdayNames = listOf(
    "شنبه", "یکشنبه", "دوشنبه", "سه‌شنبه",
    "چهارشنبه", "پنج‌شنبه", "جمعه"
)

/** شنبهٔ هفتهٔ موردنظر را برمی‌گرداند (weekOffset=0 یعنی این هفته) */
private fun weekStartShamsi(weekOffset: Int): String {
    val today = shamsiToday()
    val todayIdx = shamsiWeekdayIndex(today)
    return shamsiAddDays(today, -(todayIdx + weekOffset * 7))
}

/**
 * ⭐ ساخت داده‌های ۷ روزه با تفکیک فروش از مرجوعی
 */
private fun buildWeekData(
    receiptItems: List<ReceiptItem>,
    weekOffset: Int
): List<DayChartData> {
    val groupedByDate = receiptItems.groupBy { normalizeShamsi(it.date) }
    val start = weekStartShamsi(weekOffset)

    return (0 until 7).map { i ->
        val dateStr = normalizeShamsi(shamsiAddDays(start, i))
        val parts = dateStr.split("/")
        val shortDate = if (parts.size == 3) "${parts[1]}/${parts[2]}" else dateStr

        val dayItems = groupedByDate[dateStr] ?: emptyList()

        // ⭐ تفکیک بر اساس پرچم returned
        val sold = dayItems.filter { !it.returned }
        val returned = dayItems.filter { it.returned }

        DayChartData(
            weekday = weekdayNames[i],
            date = dateStr,
            shortDate = shortDate,
            grossSales = sold.sumOf { it.totalPrice },
            grossProfit = sold.sumOf { it.profit },
            returnedAmount = returned.sumOf { it.totalPrice },
            returnedProfit = abs(returned.sumOf { it.profit }),
            returnedCount = returned.size
        )
    }
}

private fun getWeekInfo(weekOffset: Int): WeekInfo {
    val start = weekStartShamsi(weekOffset)
    val end = shamsiAddDays(start, 6)

    val startParts = start.split("/")
    val endParts = end.split("/")
    val year = startParts.getOrNull(0) ?: "----"

    val weekNumber = shamsiWeekOfYear(start)
    val isCurrent = weekOffset == 0

    val title = when (weekOffset) {
        0 -> "این هفته — هفته $weekNumber از سال $year"
        1 -> "هفته قبل — هفته $weekNumber از سال $year"
        else -> "هفته $weekNumber از سال $year"
    }

    val subtitle = if (startParts.size == 3 && endParts.size == 3) {
        "از ${startParts[1]}/${startParts[2]} تا ${endParts[1]}/${endParts[2]}"
    } else "—"

    return WeekInfo(title, subtitle, isCurrent)
}

private fun computeChartConfig(maxAmount: Long): Pair<Long, List<Long>> {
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
    return Pair(finalMax, steps)
}
