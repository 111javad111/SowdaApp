package com.example.arioonefactor.utils
//
//
//import android.os.Build
//import androidx.annotation.RequiresApi
//import androidx.compose.foundation.Canvas
//import androidx.compose.foundation.background
//import androidx.compose.foundation.gestures.detectDragGestures
//import androidx.compose.foundation.gestures.detectTapGestures
//import androidx.compose.foundation.layout.Arrangement
//import androidx.compose.foundation.layout.Box
//import androidx.compose.foundation.layout.BoxWithConstraints
//import androidx.compose.foundation.layout.Column
//import androidx.compose.foundation.layout.Row
//import androidx.compose.foundation.layout.Spacer
//import androidx.compose.foundation.layout.fillMaxWidth
//import androidx.compose.foundation.layout.height
//import androidx.compose.foundation.layout.padding
//import androidx.compose.foundation.layout.size
//import androidx.compose.foundation.layout.width
//import androidx.compose.foundation.shape.RoundedCornerShape
//import androidx.compose.material3.Card
//import androidx.compose.material3.CardDefaults
//import androidx.compose.material3.MaterialTheme
//import androidx.compose.material3.Text
//import androidx.compose.runtime.Composable
//import androidx.compose.runtime.getValue
//import androidx.compose.runtime.mutableStateOf
//import androidx.compose.runtime.remember
//import androidx.compose.runtime.setValue
//import androidx.compose.ui.Alignment
//import androidx.compose.ui.Modifier
//import androidx.compose.ui.geometry.CornerRadius
//import androidx.compose.ui.geometry.Offset
//import androidx.compose.ui.geometry.Size
//import androidx.compose.ui.graphics.Brush
//import androidx.compose.ui.graphics.Color
//import androidx.compose.ui.graphics.Path
//import androidx.compose.ui.graphics.PathEffect
//import androidx.compose.ui.graphics.StrokeCap
//import androidx.compose.ui.graphics.StrokeJoin
//import androidx.compose.ui.graphics.drawscope.Stroke
//import androidx.compose.ui.input.pointer.pointerInput
//import androidx.compose.ui.platform.LocalDensity
//import androidx.compose.ui.text.TextStyle
//import androidx.compose.ui.text.drawText
//import androidx.compose.ui.text.font.FontWeight
//import androidx.compose.ui.text.rememberTextMeasurer
//import androidx.compose.ui.unit.dp
//import androidx.compose.ui.unit.sp
//import com.example.arioonefactor.R
//import com.example.arioonefactor.data.local.db.entities.ReceiptItem
//import java.text.NumberFormat
//import java.util.Locale
//import kotlin.math.log10
//import kotlin.math.max
//import kotlin.math.pow
//import androidx.compose.ui.text.font.Font
//import androidx.compose.ui.text.font.FontFamily
//import androidx.compose.ui.input.pointer.PointerInputChange
//import kotlin.math.roundToInt
//import java.time.DayOfWeek
//import java.time.LocalDate
//
//
//@Composable
//fun StableMonthlySalesChart(monthItems: List<ReceiptItem>) {
//    val salesData = remember(monthItems) {
//        if (monthItems.isEmpty()) return@remember emptyList<Pair<Int, Long>>()
//
//        val groupedByDay = monthItems.groupBy { item ->
//            item.date.takeLast(2).toIntOrNull() ?: 0
//        }
//
//        groupedByDay.keys.sorted().map { day ->
//            val totalSales = groupedByDay[day]?.sumOf { it.totalPrice } ?: 0L
//            Pair(day, totalSales)
//        }
//    }
//
//    var selectedIndex by remember { mutableStateOf<Int?>(null) }
//
//    if (salesData.isEmpty()) {
//        Card(
//            modifier = Modifier.fillMaxWidth().padding(16.dp),
//            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.3f))
//        ) {
//            Text(
//                text = "هنوز تراکنشی در این ماه ثبت نشده است.",
//                modifier = Modifier.padding(32.dp),
//                color = MaterialTheme.colorScheme.onSurfaceVariant,
//                style = MaterialTheme.typography.bodyMedium
//            )
//        }
//        return
//    }
//
//    val maxSales = remember(salesData) { salesData.maxOfOrNull { it.second } ?: 0L }
//
//    val dynamicChartConfig = remember(maxSales) {
//        val nonZeroMax = if (maxSales == 0L) 1_000_000L else maxSales
//        val targetSteps = 4
//        val rawStep = nonZeroMax / targetSteps
//
//        val logValue = log10(rawStep.coerceAtLeast(1).toDouble()).toInt().toDouble()
//        val magnitude = 10.0.pow(logValue).toLong()
//
//        val normalized = if (magnitude > 0) rawStep.toDouble() / magnitude else 1.0
//
//        val cleanNormalized = when {
//            normalized <= 1.0 -> 1.0
//            normalized <= 2.0 -> 2.0
//            normalized <= 5.0 -> 5.0
//            else -> 10.0
//        }
//
//        val stepSize = (cleanNormalized * magnitude).toLong().coerceAtLeast(100_000L)
//        val finalMax = ((nonZeroMax / stepSize) + 1) * stepSize
//
//        val steps = mutableListOf<Long>()
//        var current = stepSize
//        while (current <= finalMax) {
//            steps.add(current)
//            current += stepSize
//        }
//        Pair(finalMax, steps)
//    }
//
//    val finalMaxAmount = dynamicChartConfig.first
//    val ySteps = dynamicChartConfig.second
//
//    val textMeasurer = rememberTextMeasurer()
//    val primaryColor = MaterialTheme.colorScheme.primary
//    val surfaceColor = MaterialTheme.colorScheme.surface
//
//    // 🌟 تعریف پکیج فونت وزیر برای استفاده در Canvas
//    val vazirFont = remember { FontFamily(Font(R.font.vazirmatn_fd_regular)) }
//
//    Card(
//        modifier = Modifier.fillMaxWidth().padding(10.dp, 16.dp),
//        colors = CardDefaults.cardColors(containerColor = surfaceColor),
//        elevation = CardDefaults.elevatedCardElevation(2.dp)
//    ) {
//        Column(modifier = Modifier.padding(4.dp, 8.dp)) {
//            Text(
//                text = "روند فروش در ماه جاری",
//                style = MaterialTheme.typography.titleMedium.copy(fontFamily = vazirFont),
//                fontWeight = FontWeight.Bold,
//                color = MaterialTheme.colorScheme.onSurface
//            )
//            Spacer(modifier = Modifier.height(24.dp))
//
//            BoxWithConstraints(modifier = Modifier.fillMaxWidth()) {
//                val canvasWidth = constraints.maxWidth.toFloat()
//
//                val density = LocalDensity.current
//                val paddingLeftPx = with(density) { 55.dp.toPx() }
//                val paddingRightPx = with(density) { 24.dp.toPx() }
//                val innerPaddingStartPx = with(density) { 16.dp.toPx() }
//                val chartWidthPx = canvasWidth - paddingLeftPx - paddingRightPx - innerPaddingStartPx
//
//                Canvas(
//                    modifier = Modifier
//                        .fillMaxWidth()
//                        .height(220.dp)
//                        .padding(horizontal = 4.dp)
//                        .pointerInput(salesData) {
//                            detectTapGestures(
//                                onPress = { offset ->
//                                    if (chartWidthPx > 0 && salesData.isNotEmpty()) {
//                                        val stepWidth = chartWidthPx / max(1, salesData.size - 1)
//                                        val index = ((offset.x - paddingLeftPx - innerPaddingStartPx) / stepWidth).roundToInt()
//                                        selectedIndex = index.coerceIn(0, salesData.size - 1)
//                                    }
//                                    tryAwaitRelease()
//                                    selectedIndex = null
//                                }
//                            )
//                        }
//                        .pointerInput(salesData) {
//                            detectDragGestures(
//                                onDragStart = { offset ->
//                                    if (chartWidthPx > 0 && salesData.isNotEmpty()) {
//                                        val stepWidth = chartWidthPx / max(1, salesData.size - 1)
//                                        val index = ((offset.x - paddingLeftPx - innerPaddingStartPx) / stepWidth).roundToInt()
//                                        selectedIndex = index.coerceIn(0, salesData.size - 1)
//                                    }
//                                },
//                                onDrag = { change, _ ->
//                                    if (chartWidthPx > 0 && salesData.isNotEmpty()) {
//                                        val stepWidth = chartWidthPx / max(1, salesData.size - 1)
//                                        val index = ((change.position.x - paddingLeftPx - innerPaddingStartPx) / stepWidth).roundToInt()
//                                        selectedIndex = index.coerceIn(0, salesData.size - 1)
//                                    }
//                                },
//                                onDragEnd = { selectedIndex = null },
//                                onDragCancel = { selectedIndex = null }
//                            )
//                        }
//                ) {
//                    val paddingLeft = 55.dp.toPx()
//                    val paddingRight = 24.dp.toPx()
//                    val paddingTop = 16.dp.toPx()
//                    val innerPaddingStart = 16.dp.toPx()
//                    val paddingBottom = 35.dp.toPx()
//
//                    val chartWidth = size.width - paddingLeft - paddingRight - innerPaddingStart
//                    val chartHeight = size.height - paddingBottom - paddingTop
//                    val baselineY = size.height - paddingBottom
//
//                    // رسم خطوط افقی راهنما و لِیبل‌های قیمت (محور Y)
//                    ySteps.forEach { stepAmount ->
//                        val yPos = baselineY - ((stepAmount.toFloat() / finalMaxAmount) * chartHeight)
//
//                        drawLine(
//                            color = Color.LightGray.copy(alpha = 0.25f),
//                            start = Offset(paddingLeft, yPos),
//                            end = Offset(size.width - paddingRight, yPos),
//                            strokeWidth = 1.dp.toPx(),
//                            pathEffect = PathEffect.dashPathEffect(floatArrayOf(10f, 10f), 0f)
//                        )
//
//                        val labelText = if (stepAmount >= 1_000_000L) {
//                            if (stepAmount % 1_000_000L == 0L) {
//                                "${stepAmount / 1_000_000} م"
//                            } else {
//                                "${stepAmount.toFloat() / 1_000_000} م"
//                            }
//                        } else {
//                            "${stepAmount / 1_000} ه"
//                        }
//
//                        // 🌟 اضافه کردن فونت به متن‌های محور Y
//                        val textLayoutResult = textMeasurer.measure(
//                            text = labelText,
//                            style = TextStyle(fontSize = 10.sp, fontFamily = vazirFont)
//                        )
//
//                        drawText(
//                            textMeasurer = textMeasurer,
//                            text = labelText,
//                            style = TextStyle(
//                                color = Color.DarkGray.copy(alpha = 0.8f),
//                                fontSize = 10.sp,
//                                fontWeight = FontWeight.Bold,
//                                fontFamily = vazirFont
//                            ),
//                            topLeft = Offset(
//                                paddingLeft - textLayoutResult.size.width - 8.dp.toPx(),
//                                yPos - (textLayoutResult.size.height / 2)
//                            )
//                        )
//                    }
//
//                    val points = salesData.mapIndexed { index, pair ->
//                        val x = paddingLeft + innerPaddingStart + (index.toFloat() / max(1, salesData.size - 1)) * chartWidth
//                        val y = baselineY - ((pair.second.toFloat() / finalMaxAmount) * chartHeight)
//                        Offset(x, y) to pair.first.toString()
//                    }
//
//                    drawLine(
//                        color = Color.LightGray.copy(alpha = 0.5f),
//                        start = Offset(paddingLeft, baselineY),
//                        end = Offset(size.width - paddingRight, baselineY),
//                        strokeWidth = 1.dp.toPx()
//                    )
//
//                    if (points.isNotEmpty()) {
//                        // رسم گرادینت زیر نمودار
//                        val fillPath = Path().apply {
//                            moveTo(points.first().first.x, baselineY)
//                            for (i in points.indices) {
//                                lineTo(points[i].first.x, points[i].first.y)
//                            }
//                            lineTo(points.last().first.x, baselineY)
//                            close()
//                        }
//
//                        drawPath(
//                            path = fillPath,
//                            brush = Brush.verticalGradient(
//                                colors = listOf(primaryColor.copy(alpha = 0.25f), Color.Transparent),
//                                startY = paddingTop,
//                                endY = baselineY
//                            )
//                        )
//
//                        // رسم خط اصلی نمودار
//                        val strokePath = Path().apply {
//                            moveTo(points.first().first.x, points.first().first.y)
//                            for (i in 1 until points.size) {
//                                lineTo(points[i].first.x, points[i].first.y)
//                            }
//                        }
//
//                        drawPath(
//                            path = strokePath,
//                            color = primaryColor,
//                            style = Stroke(width = 2.5.dp.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round)
//                        )
//
//                        // رسم نقاط و برچسب روزها (محور X)
//                        points.forEachIndexed { index, (point, dayLabel) ->
//                            val isSelected = index == selectedIndex
//
//                            if (isSelected) {
//                                drawCircle(color = primaryColor.copy(alpha = 0.2f), radius = 10.dp.toPx(), center = point)
//                                drawCircle(color = primaryColor, radius = 5.dp.toPx(), center = point)
//                            } else {
//                                drawCircle(color = surfaceColor, radius = 3.dp.toPx(), center = point)
//                                drawCircle(color = primaryColor.copy(alpha = 0.7f), radius = 3.dp.toPx(), style = Stroke(width = 1.5.dp.toPx()), center = point)
//                            }
//
//                            // 🌟 اضافه کردن فونت به متون محور X (روزها)
//                            val dayLayoutResult = textMeasurer.measure(
//                                text = dayLabel,
//                                style = TextStyle(fontSize = 10.sp, fontFamily = vazirFont)
//                            )
//                            drawText(
//                                textMeasurer = textMeasurer,
//                                text = dayLabel,
//                                style = TextStyle(
//                                    color = if (isSelected) primaryColor else Color.Gray,
//                                    fontSize = 10.sp,
//                                    fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Normal,
//                                    fontFamily = vazirFont
//                                ),
//                                topLeft = Offset(point.x - (dayLayoutResult.size.width / 2), baselineY + 8.dp.toPx())
//                            )
//                        }
//
//                        // رسم تولتیپ (Tooltip) زمان لمس نمودار
//                        selectedIndex?.let { index ->
//                            if (index in points.indices) {
//                                val selectedPoint = points[index].first
//                                val data = salesData[index]
//
//                                val formattedPrice = NumberFormat.getNumberInstance(Locale.US).format(data.second) + " تومان"
//                                val tooltipText = "روز ${data.first}  |  $formattedPrice"
//
//                                // 🌟 هماهنگ‌سازی فونت در مِژور تولتیپ شما
//                                val tooltipResult = textMeasurer.measure(
//                                    text = tooltipText,
//                                    style = TextStyle(
//                                        color = Color.White,
//                                        fontSize = 11.sp,
//                                        fontWeight = FontWeight.SemiBold,
//                                        fontFamily = vazirFont
//                                    )
//                                )
//
//                                val tooltipWidth = tooltipResult.size.width + 20.dp.toPx()
//                                val tooltipHeight = tooltipResult.size.height + 12.dp.toPx()
//
//                                val rawTooltipX = selectedPoint.x - (tooltipWidth / 2)
//                                val minX = paddingLeft
//                                val maxX = size.width - tooltipWidth
//                                val tooltipX = if (rawTooltipX < minX) minX else if (rawTooltipX > maxX) maxX else rawTooltipX
//
//                                val tooltipY = selectedPoint.y - tooltipHeight - 16.dp.toPx()
//
//                                drawRoundRect(
//                                    color = Color.Black.copy(alpha = 0.15f),
//                                    topLeft = Offset(tooltipX, tooltipY + 2.dp.toPx()),
//                                    size = Size(tooltipWidth, tooltipHeight),
//                                    cornerRadius = CornerRadius(8.dp.toPx(), 8.dp.toPx())
//                                )
//
//                                drawRoundRect(
//                                    color = Color(0xFF111827),
//                                    topLeft = Offset(tooltipX, tooltipY),
//                                    size = Size(tooltipWidth, tooltipHeight),
//                                    cornerRadius = CornerRadius(8.dp.toPx(), 8.dp.toPx())
//                                )
//
//                                val arrowPath = Path().apply {
//                                    moveTo(selectedPoint.x - 6.dp.toPx(), tooltipY + tooltipHeight)
//                                    lineTo(selectedPoint.x + 6.dp.toPx(), tooltipY + tooltipHeight)
//                                    lineTo(selectedPoint.x, tooltipY + tooltipHeight + 6.dp.toPx())
//                                    close()
//                                }
//                                drawPath(path = arrowPath, color = Color(0xFF111827))
//
//                                // 🌟 هماهنگ‌سازی فونت هنگام رسم نهایی متن تولتیپ
//                                drawText(
//                                    textMeasurer = textMeasurer,
//                                    text = tooltipText,
//                                    style = TextStyle(
//                                        color = Color.White,
//                                        fontSize = 11.sp,
//                                        fontWeight = FontWeight.SemiBold, // استایل اینجا هم دقیقاً با مِژور بالا یکی شد
//                                        fontFamily = vazirFont
//                                    ),
//                                    topLeft = Offset(tooltipX + 10.dp.toPx(), tooltipY + 6.dp.toPx())
//                                )
//                            }
//                        }
//                    }
//                }
//            }
//        }
//    }
//}
//
//@Composable
//fun StableMonthlyProfitChart(monthItems: List<ReceiptItem>) {
//    val salesData = remember(monthItems) {
//        if (monthItems.isEmpty()) return@remember emptyList<Pair<Int, Long>>()
//
//        val groupedByDay = monthItems.groupBy { item ->
//            item.date.takeLast(2).toIntOrNull() ?: 0
//        }
//
//        groupedByDay.keys.sorted().map { day ->
//            val totalSales = groupedByDay[day]?.sumOf { it.profit } ?: 0L
//            Pair(day, totalSales)
//        }
//    }
//
//    var selectedIndex by remember { mutableStateOf<Int?>(null) }
//
//    if (salesData.isEmpty()) {
//        Card(
//            modifier = Modifier.fillMaxWidth().padding(16.dp),
//            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.3f))
//        ) {
//            Text(
//                text = "هنوز تراکنشی در این ماه ثبت نشده است.",
//                modifier = Modifier.padding(32.dp),
//                color = MaterialTheme.colorScheme.onSurfaceVariant,
//                style = MaterialTheme.typography.bodyMedium
//            )
//        }
//        return
//    }
//
//    val maxSales = remember(salesData) { salesData.maxOfOrNull { it.second } ?: 0L }
//
//    val dynamicChartConfig = remember(maxSales) {
//        val nonZeroMax = if (maxSales == 0L) 1_000_000L else maxSales
//        val targetSteps = 4
//        val rawStep = nonZeroMax / targetSteps
//
//        val logValue = log10(rawStep.coerceAtLeast(1).toDouble()).toInt().toDouble()
//        val magnitude = 10.0.pow(logValue).toLong()
//
//        val normalized = if (magnitude > 0) rawStep.toDouble() / magnitude else 1.0
//
//        val cleanNormalized = when {
//            normalized <= 1.0 -> 1.0
//            normalized <= 2.0 -> 2.0
//            normalized <= 5.0 -> 5.0
//            else -> 10.0
//        }
//
//        val stepSize = (cleanNormalized * magnitude).toLong().coerceAtLeast(100_000L)
//        val finalMax = ((nonZeroMax / stepSize) + 1) * stepSize
//
//        val steps = mutableListOf<Long>()
//        var current = stepSize
//        while (current <= finalMax) {
//            steps.add(current)
//            current += stepSize
//        }
//        Pair(finalMax, steps)
//    }
//
//    val finalMaxAmount = dynamicChartConfig.first
//    val ySteps = dynamicChartConfig.second
//
//    val textMeasurer = rememberTextMeasurer()
//    val primaryColor = remember { Color(0xFF10B981) }
//    val surfaceColor = MaterialTheme.colorScheme.surface
//
//    // 🌟 تعریف پکیج فونت وزیر برای استفاده در Canvas
//    val vazirFont = remember { FontFamily(Font(R.font.vazirmatn_fd_regular)) }
//
//    Card(
//        modifier = Modifier.fillMaxWidth().padding(10.dp, 16.dp),
//        colors = CardDefaults.cardColors(containerColor = surfaceColor),
//        elevation = CardDefaults.elevatedCardElevation(2.dp)
//    ) {
//        Column(modifier = Modifier.padding(4.dp, 8.dp)) {
//            Text(
//                text = "روند سود در ماه جاری",
//                style = MaterialTheme.typography.titleMedium.copy(fontFamily = vazirFont),
//                fontWeight = FontWeight.Bold,
//                color = MaterialTheme.colorScheme.onSurface
//            )
//            Spacer(modifier = Modifier.height(24.dp))
//
//            BoxWithConstraints(modifier = Modifier.fillMaxWidth()) {
//                val canvasWidth = constraints.maxWidth.toFloat()
//
//                val density = LocalDensity.current
//                val paddingLeftPx = with(density) { 55.dp.toPx() }
//                val paddingRightPx = with(density) { 24.dp.toPx() }
//                val innerPaddingStartPx = with(density) { 16.dp.toPx() }
//                val chartWidthPx = canvasWidth - paddingLeftPx - paddingRightPx - innerPaddingStartPx
//
//                Canvas(
//                    modifier = Modifier
//                        .fillMaxWidth()
//                        .height(220.dp)
//                        .padding(horizontal = 4.dp)
//                        .pointerInput(salesData) {
//                            detectTapGestures(
//                                onPress = { offset ->
//                                    if (chartWidthPx > 0 && salesData.isNotEmpty()) {
//                                        val stepWidth = chartWidthPx / max(1, salesData.size - 1)
//                                        val index = ((offset.x - paddingLeftPx - innerPaddingStartPx) / stepWidth).roundToInt()
//                                        selectedIndex = index.coerceIn(0, salesData.size - 1)
//                                    }
//                                    tryAwaitRelease()
//                                    selectedIndex = null
//                                }
//                            )
//                        }
//                        .pointerInput(salesData) {
//                            detectDragGestures(
//                                onDragStart = { offset ->
//                                    if (chartWidthPx > 0 && salesData.isNotEmpty()) {
//                                        val stepWidth = chartWidthPx / max(1, salesData.size - 1)
//                                        val index = ((offset.x - paddingLeftPx - innerPaddingStartPx) / stepWidth).roundToInt()
//                                        selectedIndex = index.coerceIn(0, salesData.size - 1)
//                                    }
//                                },
//                                onDrag = { change, _ ->
//                                    if (chartWidthPx > 0 && salesData.isNotEmpty()) {
//                                        val stepWidth = chartWidthPx / max(1, salesData.size - 1)
//                                        val index = ((change.position.x - paddingLeftPx - innerPaddingStartPx) / stepWidth).roundToInt()
//                                        selectedIndex = index.coerceIn(0, salesData.size - 1)
//                                    }
//                                },
//                                onDragEnd = { selectedIndex = null },
//                                onDragCancel = { selectedIndex = null }
//                            )
//                        }
//                ) {
//                    val paddingLeft = 55.dp.toPx()
//                    val paddingRight = 24.dp.toPx()
//                    val paddingTop = 16.dp.toPx()
//                    val innerPaddingStart = 16.dp.toPx()
//                    val paddingBottom = 35.dp.toPx()
//
//                    val chartWidth = size.width - paddingLeft - paddingRight - innerPaddingStart
//                    val chartHeight = size.height - paddingBottom - paddingTop
//                    val baselineY = size.height - paddingBottom
//
//                    // رسم خطوط افقی راهنما و لِیبل‌های قیمت (محور Y)
//                    ySteps.forEach { stepAmount ->
//                        val yPos = baselineY - ((stepAmount.toFloat() / finalMaxAmount) * chartHeight)
//
//                        drawLine(
//                            color = Color.LightGray.copy(alpha = 0.25f),
//                            start = Offset(paddingLeft, yPos),
//                            end = Offset(size.width - paddingRight, yPos),
//                            strokeWidth = 1.dp.toPx(),
//                            pathEffect = PathEffect.dashPathEffect(floatArrayOf(10f, 10f), 0f)
//                        )
//
//                        val labelText = if (stepAmount >= 1_000_000L) {
//                            if (stepAmount % 1_000_000L == 0L) {
//                                "${stepAmount / 1_000_000} م"
//                            } else {
//                                "${stepAmount.toFloat() / 1_000_000} م"
//                            }
//                        } else {
//                            "${stepAmount / 1_000} ه"
//                        }
//
//                        // 🌟 اضافه کردن فونت به متن‌های محور Y
//                        val textLayoutResult = textMeasurer.measure(
//                            text = labelText,
//                            style = TextStyle(fontSize = 10.sp, fontFamily = vazirFont)
//                        )
//
//                        drawText(
//                            textMeasurer = textMeasurer,
//                            text = labelText,
//                            style = TextStyle(
//                                color = Color.DarkGray.copy(alpha = 0.8f),
//                                fontSize = 10.sp,
//                                fontWeight = FontWeight.Bold,
//                                fontFamily = vazirFont
//                            ),
//                            topLeft = Offset(
//                                paddingLeft - textLayoutResult.size.width - 8.dp.toPx(),
//                                yPos - (textLayoutResult.size.height / 2)
//                            )
//                        )
//                    }
//
//                    val points = salesData.mapIndexed { index, pair ->
//                        val x = paddingLeft + innerPaddingStart + (index.toFloat() / max(1, salesData.size - 1)) * chartWidth
//                        val y = baselineY - ((pair.second.toFloat() / finalMaxAmount) * chartHeight)
//                        Offset(x, y) to pair.first.toString()
//                    }
//
//                    drawLine(
//                        color = Color.LightGray.copy(alpha = 0.5f),
//                        start = Offset(paddingLeft, baselineY),
//                        end = Offset(size.width - paddingRight, baselineY),
//                        strokeWidth = 1.dp.toPx()
//                    )
//
//                    if (points.isNotEmpty()) {
//                        // رسم گرادینت زیر نمودار
//                        val fillPath = Path().apply {
//                            moveTo(points.first().first.x, baselineY)
//                            for (i in points.indices) {
//                                lineTo(points[i].first.x, points[i].first.y)
//                            }
//                            lineTo(points.last().first.x, baselineY)
//                            close()
//                        }
//
//                        drawPath(
//                            path = fillPath,
//                            brush = Brush.verticalGradient(
//                                colors = listOf(primaryColor.copy(alpha = 0.25f), Color.Transparent),
//                                startY = paddingTop,
//                                endY = baselineY
//                            )
//                        )
//
//                        // رسم خط اصلی نمودار
//                        val strokePath = Path().apply {
//                            moveTo(points.first().first.x, points.first().first.y)
//                            for (i in 1 until points.size) {
//                                lineTo(points[i].first.x, points[i].first.y)
//                            }
//                        }
//
//                        drawPath(
//                            path = strokePath,
//                            color = primaryColor,
//                            style = Stroke(width = 2.5.dp.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round)
//                        )
//
//                        // رسم نقاط و برچسب روزها (محور X)
//                        points.forEachIndexed { index, (point, dayLabel) ->
//                            val isSelected = index == selectedIndex
//
//                            if (isSelected) {
//                                drawCircle(color = primaryColor.copy(alpha = 0.2f), radius = 10.dp.toPx(), center = point)
//                                drawCircle(color = primaryColor, radius = 5.dp.toPx(), center = point)
//                            } else {
//                                drawCircle(color = surfaceColor, radius = 3.dp.toPx(), center = point)
//                                drawCircle(color = primaryColor.copy(alpha = 0.7f), radius = 3.dp.toPx(), style = Stroke(width = 1.5.dp.toPx()), center = point)
//                            }
//
//                            // 🌟 اضافه کردن فونت به متون محور X (روزها)
//                            val dayLayoutResult = textMeasurer.measure(
//                                text = dayLabel,
//                                style = TextStyle(fontSize = 10.sp, fontFamily = vazirFont)
//                            )
//                            drawText(
//                                textMeasurer = textMeasurer,
//                                text = dayLabel,
//                                style = TextStyle(
//                                    color = if (isSelected) primaryColor else Color.Gray,
//                                    fontSize = 10.sp,
//                                    fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Normal,
//                                    fontFamily = vazirFont
//                                ),
//                                topLeft = Offset(point.x - (dayLayoutResult.size.width / 2), baselineY + 8.dp.toPx())
//                            )
//                        }
//
//                        // رسم تولتیپ (Tooltip) زمان لمس نمودار
//                        selectedIndex?.let { index ->
//                            if (index in points.indices) {
//                                val selectedPoint = points[index].first
//                                val data = salesData[index]
//
//                                val formattedPrice = NumberFormat.getNumberInstance(Locale.US).format(data.second) + " تومان"
//                                val tooltipText = "روز ${data.first}  |  $formattedPrice"
//
//                                // 🌟 هماهنگ‌سازی فونت در مِژور تولتیپ شما
//                                val tooltipResult = textMeasurer.measure(
//                                    text = tooltipText,
//                                    style = TextStyle(
//                                        color = Color.White,
//                                        fontSize = 11.sp,
//                                        fontWeight = FontWeight.SemiBold,
//                                        fontFamily = vazirFont
//                                    )
//                                )
//
//                                val tooltipWidth = tooltipResult.size.width + 20.dp.toPx()
//                                val tooltipHeight = tooltipResult.size.height + 12.dp.toPx()
//
//                                val rawTooltipX = selectedPoint.x - (tooltipWidth / 2)
//                                val minX = paddingLeft
//                                val maxX = size.width - tooltipWidth
//                                val tooltipX = if (rawTooltipX < minX) minX else if (rawTooltipX > maxX) maxX else rawTooltipX
//
//                                val tooltipY = selectedPoint.y - tooltipHeight - 16.dp.toPx()
//
//                                drawRoundRect(
//                                    color = Color.Black.copy(alpha = 0.15f),
//                                    topLeft = Offset(tooltipX, tooltipY + 2.dp.toPx()),
//                                    size = Size(tooltipWidth, tooltipHeight),
//                                    cornerRadius = CornerRadius(8.dp.toPx(), 8.dp.toPx())
//                                )
//
//                                drawRoundRect(
//                                    color = Color(0xFF111827),
//                                    topLeft = Offset(tooltipX, tooltipY),
//                                    size = Size(tooltipWidth, tooltipHeight),
//                                    cornerRadius = CornerRadius(8.dp.toPx(), 8.dp.toPx())
//                                )
//
//                                val arrowPath = Path().apply {
//                                    moveTo(selectedPoint.x - 6.dp.toPx(), tooltipY + tooltipHeight)
//                                    lineTo(selectedPoint.x + 6.dp.toPx(), tooltipY + tooltipHeight)
//                                    lineTo(selectedPoint.x, tooltipY + tooltipHeight + 6.dp.toPx())
//                                    close()
//                                }
//                                drawPath(path = arrowPath, color = Color(0xFF111827))
//
//                                // 🌟 هماهنگ‌سازی فونت هنگام رسم نهایی متن تولتیپ
//                                drawText(
//                                    textMeasurer = textMeasurer,
//                                    text = tooltipText,
//                                    style = TextStyle(
//                                        color = Color.White,
//                                        fontSize = 11.sp,
//                                        fontWeight = FontWeight.SemiBold, // استایل اینجا هم دقیقاً با مِژور بالا یکی شد
//                                        fontFamily = vazirFont
//                                    ),
//                                    topLeft = Offset(tooltipX + 10.dp.toPx(), tooltipY + 6.dp.toPx())
//                                )
//                            }
//                        }
//                    }
//                }
//            }
//        }
//    }
//}
//
//
//
//
//@Composable
//fun RecentSalesLineChart(receiptItems: List<ReceiptItem>) {
//    var selectedIndex by remember { mutableStateOf<Int?>(null) }
//    val primary = MaterialTheme.colorScheme.primary
//
//    // 🌟 استخراج ۷ روز متوالی تقویمی با استفاده از Calendar (سازگار با نسخه های قدیمی اندروید)
//    // این تابع جایگزین منطق محاسبه تاریخ در کاتلین می‌شود
//    val weeklyProfitData = remember(receiptItems) {
//        if (receiptItems.isEmpty()) return@remember emptyList<Triple<String, String, Long>>()
//
//        // تابع کمکی داخلی برای تبدیل تاریخ شمسی به روز هفته میلادی جهت استخراج نام فارسی روز
//        @RequiresApi(Build.VERSION_CODES.O)
//        fun getPersianWeekday(dateStr: String): String {
//            val parts = dateStr.split('/', '-')
//            if (parts.size < 3) return "نامشخص"
//            val jy = parts[0].toIntOrNull() ?: return "نامشخص"
//            val jm = parts[1].toIntOrNull() ?: return "نامشخص"
//            val jd = parts[2].toIntOrNull() ?: return "نامشخص"
//
//            // الگوریتم فوق‌العاده سبک تبدیل تاریخ جلالی به میلادی بدون نیاز به کتابخانه اضافی
//            val jyBase = jy - 979
//            val jmBase = jm - 1
//            val jdBase = jd - 1
//            var jDays = 365 * jyBase + (jyBase / 33) * 8 + ((jyBase % 33 + 3) / 4)
//            for (i in 0 until jmBase) { jDays += if (i < 6) 31 else if (i < 11) 30 else 29 }
//            jDays += jdBase
//            var gDays = jDays + 79
//            var gy = 1600 + 400 * (gDays / 146097)
//            gDays %= 146097
//            var leap = 1
//            if (gDays >= 36525) {
//                gDays--
//                gy += 100 * (gDays / 36524)
//                gDays %= 36524
//                if (gDays >= 365) { gDays++; leap = 0 }
//            }
//            gy += 4 * (gDays / 1461)
//            gDays %= 1461
//            if (gDays >= 366) { gDays--; gy += gDays / 365; gDays %= 365; leap = 0 }
//            var monthIdx = 0
//            val gDaysInMonth = intArrayOf(31, 28 + leap, 31, 30, 31, 30, 31, 31, 30, 31, 30, 31)
//            while (monthIdx < 12 && gDays >= gDaysInMonth[monthIdx]) {
//                gDays -= gDaysInMonth[monthIdx]
//                monthIdx++
//            }
//            return try {
//                val localDate = LocalDate.of(gy, monthIdx + 1, gDays + 1)
//                when (localDate.dayOfWeek) {
//                    DayOfWeek.SATURDAY -> "شنبه"
//                    DayOfWeek.SUNDAY -> "یکشنبه"
//                    DayOfWeek.MONDAY -> "دوشنبه"
//                    DayOfWeek.TUESDAY -> "سه‌شنبه"
//                    DayOfWeek.WEDNESDAY -> "چهارشنبه"
//                    DayOfWeek.THURSDAY -> "پنج‌شنبه"
//                    DayOfWeek.FRIDAY -> "جمعه"
//                    null -> "نامشخص"
//                }
//            } catch (e: Exception) { "نامشخص" }
//        }
//
//        val groupedByDate = receiptItems.groupBy { it.date }
//        val sortedDates = groupedByDate.keys.filter { it.isNotEmpty() }.sorted()
//        val last7Dates = sortedDates.takeLast(7)
//
//        last7Dates.map { date ->
//            // محاسبه مجموع سود (profit) فاکتورهای این روز
//            val totalProfit = groupedByDate[date]?.sumOf { it.profit } ?: 0L
//            val weekdayName = getPersianWeekday(date)
//            val shortDate = if (date.length >= 5) date.takeLast(5) else date
//            Triple(weekdayName, shortDate, totalProfit) // خروجی: نام روز، تاریخ خلاصه، مبلغ سود
//        }
//    }
//
//    if (weeklyProfitData.isEmpty()) {
//        Card(
//            modifier = Modifier.fillMaxWidth().padding(16.dp),
//            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.3f))
//        ) {
//            Text(
//                text = "تراکنشی در ۷ روز اخیر یافت نشد.",
//                modifier = Modifier.padding(32.dp),
//                color = MaterialTheme.colorScheme.onSurfaceVariant,
//                style = MaterialTheme.typography.bodyMedium
//            )
//        }
//        return
//    }
//
//    val maxProfit = remember(weeklyProfitData) { weeklyProfitData.maxOfOrNull { it.third } ?: 0L }
//
//    val dynamicChartConfig = remember(maxProfit) {
//        val nonZeroMax = if (maxProfit == 0L) 1_000_000L else maxProfit
//        val targetSteps = 4
//        val rawStep = nonZeroMax / targetSteps
//
//        val logValue = log10(rawStep.coerceAtLeast(1).toDouble()).toInt().toDouble()
//        val magnitude = 10.0.pow(logValue).toLong()
//
//        val normalized = if (magnitude > 0) rawStep.toDouble() / magnitude else 1.0
//        val cleanNormalized = when {
//            normalized <= 1.0 -> 1.0
//            normalized <= 2.0 -> 2.0
//            normalized <= 5.0 -> 5.0
//            else -> 10.0
//        }
//
//        val stepSize = (cleanNormalized * magnitude).toLong().coerceAtLeast(100_000L)
//        val finalMax = ((nonZeroMax / stepSize) + 1) * stepSize
//
//        val steps = mutableListOf<Long>()
//        var current = stepSize
//        while (current <= finalMax) {
//            steps.add(current)
//            current += stepSize
//        }
//        Pair(finalMax, steps)
//    }
//
//    val finalMaxAmount = dynamicChartConfig.first
//    val ySteps = dynamicChartConfig.second
//
//    val textMeasurer = rememberTextMeasurer()
//    val surfaceColor = MaterialTheme.colorScheme.surface
//    val vazirFont = remember { FontFamily(Font(R.font.vazirmatn_fd_regular)) }
//    val emeraldColor = remember { primary }
//
//    Card(
//        modifier = Modifier.fillMaxWidth().padding(8.dp, 16.dp),
//        colors = CardDefaults.cardColors(containerColor = surfaceColor),
//        elevation = CardDefaults.elevatedCardElevation(2.dp)
//    ) {
//        Column(modifier = Modifier.padding(4.dp, 8.dp)) {
//            Text(
//                text = "روند فروش ۷ روز اخیر",
//                style = MaterialTheme.typography.titleMedium.copy(fontFamily = vazirFont),
//                fontWeight = FontWeight.Bold,
//                color = MaterialTheme.colorScheme.onSurface
//            )
//            Spacer(modifier = Modifier.height(24.dp))
//
//            BoxWithConstraints(modifier = Modifier.fillMaxWidth()) {
//                val canvasWidth = constraints.maxWidth.toFloat()
//                val density = LocalDensity.current
//
//                val paddingLeftPx = with(density) { 55.dp.toPx() }
//                val paddingRightPx = with(density) { 24.dp.toPx() }
//                val innerPaddingStartPx = with(density) { 16.dp.toPx() }
//                val chartWidthPx = canvasWidth - paddingLeftPx - paddingRightPx - innerPaddingStartPx
//
//                Canvas(
//                    modifier = Modifier
//                        .fillMaxWidth()
//                        .height(220.dp)
//                        .padding(horizontal = 4.dp)
//                        .pointerInput(weeklyProfitData) {
//                            detectTapGestures(
//                                onPress = { offset: Offset ->
//                                    if (chartWidthPx > 0 && weeklyProfitData.isNotEmpty()) {
//                                        val stepWidth = chartWidthPx / max(1, weeklyProfitData.size - 1)
//                                        val index = ((offset.x - paddingLeftPx - innerPaddingStartPx) / stepWidth).roundToInt()
//                                        selectedIndex = index.coerceIn(0, weeklyProfitData.size - 1)
//                                    }
//                                    tryAwaitRelease()
//                                    selectedIndex = null
//                                }
//                            )
//                        }
//                        .pointerInput(weeklyProfitData) {
//                            detectDragGestures(
//                                onDragStart = { offset: Offset ->
//                                    if (chartWidthPx > 0 && weeklyProfitData.isNotEmpty()) {
//                                        val stepWidth = chartWidthPx / max(1, weeklyProfitData.size - 1)
//                                        val index = ((offset.x - paddingLeftPx - innerPaddingStartPx) / stepWidth).roundToInt()
//                                        selectedIndex = index.coerceIn(0, weeklyProfitData.size - 1)
//                                    }
//                                },
//                                onDrag = { change: PointerInputChange, _: Offset ->
//                                    if (chartWidthPx > 0 && weeklyProfitData.isNotEmpty()) {
//                                        val stepWidth = chartWidthPx / max(1, weeklyProfitData.size - 1)
//                                        val index = ((change.position.x - paddingLeftPx - innerPaddingStartPx) / stepWidth).roundToInt()
//                                        selectedIndex = index.coerceIn(0, weeklyProfitData.size - 1)
//                                    }
//                                },
//                                onDragEnd = { selectedIndex = null },
//                                onDragCancel = { selectedIndex = null }
//                            )
//                        }
//                ) {
//                    val paddingLeft = 55.dp.toPx()
//                    val paddingRight = 24.dp.toPx()
//                    val paddingTop = 16.dp.toPx()
//                    val innerPaddingStart = 16.dp.toPx()
//                    val paddingBottom = 35.dp.toPx()
//
//                    val chartWidth = size.width - paddingLeft - paddingRight - innerPaddingStart
//                    val chartHeight = size.height - paddingBottom - paddingTop
//                    val baselineY = size.height - paddingBottom
//
//                    // ۱. خطوط راهنما و برچسب‌های محور Y
//                    ySteps.forEach { stepAmount ->
//                        val yPos = baselineY - ((stepAmount.toFloat() / finalMaxAmount) * chartHeight)
//
//                        drawLine(
//                            color = Color.LightGray.copy(alpha = 0.25f),
//                            start = Offset(paddingLeft, yPos),
//                            end = Offset(size.width - paddingRight, yPos),
//                            strokeWidth = 1.dp.toPx(),
//                            pathEffect = PathEffect.dashPathEffect(floatArrayOf(10f, 10f), 0f)
//                        )
//
//                        val labelText = if (stepAmount >= 1_000_000L) {
//                            "${stepAmount / 1_000_000} م"
//                        } else {
//                            "${stepAmount / 1_000} ه"
//                        }
//
//                        val textLayoutResult = textMeasurer.measure(
//                            text = labelText,
//                            style = TextStyle(fontSize = 10.sp, fontFamily = vazirFont)
//                        )
//
//                        drawText(
//                            textMeasurer = textMeasurer,
//                            text = labelText,
//                            style = TextStyle(
//                                color = Color.DarkGray.copy(alpha = 0.7f),
//                                fontSize = 10.sp,
//                                fontFamily = vazirFont
//                            ),
//                            topLeft = Offset(
//                                paddingLeft - textLayoutResult.size.width - 8.dp.toPx(),
//                                yPos - (textLayoutResult.size.height / 2)
//                            )
//                        )
//                    }
//
//                    // خط مبنا افقی کف
//                    drawLine(
//                        color = Color.LightGray.copy(alpha = 0.5f),
//                        start = Offset(paddingLeft, baselineY),
//                        end = Offset(size.width - paddingRight, baselineY),
//                        strokeWidth = 1.dp.toPx()
//                    )
//
//                    // محاسبه نقشه خطوط چارت بر اساس داده‌های متوالی
//                    val points = weeklyProfitData.mapIndexed { index, triple ->
//                        val x = paddingLeft + innerPaddingStart + (index.toFloat() / max(1, weeklyProfitData.size - 1)) * chartWidth
//                        val y = baselineY - ((triple.third.toFloat() / finalMaxAmount) * chartHeight)
//                        Offset(x, y) to triple.first
//                    }
//
//                    if (points.isNotEmpty()) {
//                        // ۲. رسم گرادینت زیر چارت
//                        val fillPath = Path().apply {
//                            moveTo(points.first().first.x, baselineY)
//                            for (i in points.indices) { lineTo(points[i].first.x, points[i].first.y) }
//                            lineTo(points.last().first.x, baselineY)
//                            close()
//                        }
//
//                        drawPath(
//                            path = fillPath,
//                            brush = Brush.verticalGradient(
//                                colors = listOf(emeraldColor.copy(alpha = 0.25f), Color.Transparent),
//                                startY = paddingTop,
//                                endY = baselineY
//                            )
//                        )
//
//                        // ۳. رسم خط اصلی نمودار
//                        val strokePath = Path().apply {
//                            moveTo(points.first().first.x, points.first().first.y)
//                            for (i in 1 until points.size) { lineTo(points[i].first.x, points[i].first.y) }
//                        }
//
//                        drawPath(
//                            path = strokePath,
//                            color = emeraldColor,
//                            style = Stroke(width = 2.5.dp.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round)
//                        )
//
//                        // ۴. رسم نقاط برخورد و برچسب‌های محور X (شنبه تا جمعه)
//                        points.forEachIndexed { index, (point, dayLabel) ->
//                            val isSelected = index == selectedIndex
//
//                            if (isSelected) {
//                                drawCircle(color = emeraldColor.copy(alpha = 0.2f), radius = 10.dp.toPx(), center = point)
//                                drawCircle(color = emeraldColor, radius = 5.dp.toPx(), center = point)
//                            } else {
//                                drawCircle(color = surfaceColor, radius = 3.dp.toPx(), center = point)
//                                drawCircle(color = emeraldColor.copy(alpha = 0.7f), radius = 3.dp.toPx(), style = Stroke(width = 1.5.dp.toPx()), center = point)
//                            }
//
//                            val dayLayoutResult = textMeasurer.measure(
//                                text = dayLabel,
//                                style = TextStyle(fontSize = 10.sp, fontFamily = vazirFont)
//                            )
//                            drawText(
//                                textMeasurer = textMeasurer,
//                                text = dayLabel,
//                                style = TextStyle(
//                                    color = if (isSelected) emeraldColor else Color.Gray,
//                                    fontSize = 10.sp,
//                                    fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Normal,
//                                    fontFamily = vazirFont
//                                ),
//                                topLeft = Offset(point.x - (dayLayoutResult.size.width / 2), baselineY + 8.dp.toPx())
//                            )
//                        }
//
//                        // ۵. رسم تولتیپ پاپ‌آپ هنگام تاچ
//                        selectedIndex?.let { index ->
//                            if (index in points.indices) {
//                                val selectedPoint = points[index].first
//                                val data = weeklyProfitData[index]
//
//                                val formattedPrice = NumberFormat.getNumberInstance(Locale.US).format(data.third) + " تومان"
//                                val tooltipText = "${data.first} (${data.second})  |  فروش: $formattedPrice"
//
//                                val tooltipResult = textMeasurer.measure(
//                                    text = tooltipText,
//                                    style = TextStyle(color = Color.White, fontSize = 11.sp, fontFamily = vazirFont, fontWeight = FontWeight.SemiBold)
//                                )
//
//                                val tooltipWidth = tooltipResult.size.width + 20.dp.toPx()
//                                val tooltipHeight = tooltipResult.size.height + 12.dp.toPx()
//
//                                val rawTooltipX = selectedPoint.x - (tooltipWidth / 2)
//                                val tooltipX = rawTooltipX.coerceIn(paddingLeft, size.width - tooltipWidth)
//                                val tooltipY = selectedPoint.y - tooltipHeight - 16.dp.toPx()
//
//                                drawRoundRect(
//                                    color = Color(0xFF111827),
//                                    topLeft = Offset(tooltipX, tooltipY),
//                                    size = Size(tooltipWidth, tooltipHeight),
//                                    cornerRadius = CornerRadius(8.dp.toPx(), 8.dp.toPx())
//                                )
//
//                                val arrowPath = Path().apply {
//                                    moveTo(selectedPoint.x - 6.dp.toPx(), tooltipY + tooltipHeight)
//                                    lineTo(selectedPoint.x + 6.dp.toPx(), tooltipY + tooltipHeight)
//                                    lineTo(selectedPoint.x, tooltipY + tooltipHeight + 6.dp.toPx())
//                                    close()
//                                }
//                                drawPath(path = arrowPath, color = Color(0xFF111827))
//
//                                drawText(
//                                    textMeasurer = textMeasurer,
//                                    text = tooltipText,
//                                    style = TextStyle(color = Color.White, fontSize = 11.sp, fontFamily = vazirFont),
//                                    topLeft = Offset(tooltipX + 10.dp.toPx(), tooltipY + 6.dp.toPx())
//                                )
//                            }
//                        }
//                    }
//                }
//            }
//        }
//    }
//}
//
//@Composable
//fun RecentProfitLineChart(receiptItems: List<ReceiptItem>) {
//    var selectedIndex by remember { mutableStateOf<Int?>(null) }
//
//    // 🌟 استخراج ۷ روز اخیر سود + تبدیل خودکار تاریخ شمسی به نام روزهای هفته
//    val weeklyProfitData = remember(receiptItems) {
//        if (receiptItems.isEmpty()) return@remember emptyList<Triple<String, String, Long>>()
//
//        // تابع کمکی داخلی برای تبدیل تاریخ شمسی به روز هفته میلادی جهت استخراج نام فارسی روز
//        @RequiresApi(Build.VERSION_CODES.O)
//        fun getPersianWeekday(dateStr: String): String {
//            val parts = dateStr.split('/', '-')
//            if (parts.size < 3) return "نامشخص"
//            val jy = parts[0].toIntOrNull() ?: return "نامشخص"
//            val jm = parts[1].toIntOrNull() ?: return "نامشخص"
//            val jd = parts[2].toIntOrNull() ?: return "نامشخص"
//
//            // الگوریتم فوق‌العاده سبک تبدیل تاریخ جلالی به میلادی بدون نیاز به کتابخانه اضافی
//            val jyBase = jy - 979
//            val jmBase = jm - 1
//            val jdBase = jd - 1
//            var jDays = 365 * jyBase + (jyBase / 33) * 8 + ((jyBase % 33 + 3) / 4)
//            for (i in 0 until jmBase) { jDays += if (i < 6) 31 else if (i < 11) 30 else 29 }
//            jDays += jdBase
//            var gDays = jDays + 79
//            var gy = 1600 + 400 * (gDays / 146097)
//            gDays %= 146097
//            var leap = 1
//            if (gDays >= 36525) {
//                gDays--
//                gy += 100 * (gDays / 36524)
//                gDays %= 36524
//                if (gDays >= 365) { gDays++; leap = 0 }
//            }
//            gy += 4 * (gDays / 1461)
//            gDays %= 1461
//            if (gDays >= 366) { gDays--; gy += gDays / 365; gDays %= 365; leap = 0 }
//            var monthIdx = 0
//            val gDaysInMonth = intArrayOf(31, 28 + leap, 31, 30, 31, 30, 31, 31, 30, 31, 30, 31)
//            while (monthIdx < 12 && gDays >= gDaysInMonth[monthIdx]) {
//                gDays -= gDaysInMonth[monthIdx]
//                monthIdx++
//            }
//            return try {
//                val localDate = LocalDate.of(gy, monthIdx + 1, gDays + 1)
//                when (localDate.dayOfWeek) {
//                    DayOfWeek.SATURDAY -> "شنبه"
//                    DayOfWeek.SUNDAY -> "یکشنبه"
//                    DayOfWeek.MONDAY -> "دوشنبه"
//                    DayOfWeek.TUESDAY -> "سه‌شنبه"
//                    DayOfWeek.WEDNESDAY -> "چهارشنبه"
//                    DayOfWeek.THURSDAY -> "پنج‌شنبه"
//                    DayOfWeek.FRIDAY -> "جمعه"
//                    null -> "نامشخص"
//                }
//            } catch (e: Exception) { "نامشخص" }
//        }
//
//        val groupedByDate = receiptItems.groupBy { it.date }
//        val sortedDates = groupedByDate.keys.filter { it.isNotEmpty() }.sorted()
//        val last7Dates = sortedDates.takeLast(7)
//
//        last7Dates.map { date ->
//            // محاسبه مجموع سود (profit) فاکتورهای این روز
//            val totalProfit = groupedByDate[date]?.sumOf { it.profit } ?: 0L
//            val weekdayName = getPersianWeekday(date)
//            val shortDate = if (date.length >= 5) date.takeLast(5) else date
//            Triple(weekdayName, shortDate, totalProfit) // خروجی: نام روز، تاریخ خلاصه، مبلغ سود
//        }
//    }
//
//    if (weeklyProfitData.isEmpty()) {
//        Card(
//            modifier = Modifier.fillMaxWidth().padding(16.dp),
//            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.3f))
//        ) {
//            Text(
//                text = "تراکنشی در ۷ روز اخیر یافت نشد.",
//                modifier = Modifier.padding(32.dp),
//                color = MaterialTheme.colorScheme.onSurfaceVariant,
//                style = MaterialTheme.typography.bodyMedium
//            )
//        }
//        return
//    }
//
//    val maxProfit = remember(weeklyProfitData) { weeklyProfitData.maxOfOrNull { it.third } ?: 0L }
//
//    val dynamicChartConfig = remember(maxProfit) {
//        val nonZeroMax = if (maxProfit == 0L) 1_000_000L else maxProfit
//        val targetSteps = 4
//        val rawStep = nonZeroMax / targetSteps
//
//        val logValue = log10(rawStep.coerceAtLeast(1).toDouble()).toInt().toDouble()
//        val magnitude = 10.0.pow(logValue).toLong()
//
//        val normalized = if (magnitude > 0) rawStep.toDouble() / magnitude else 1.0
//        val cleanNormalized = when {
//            normalized <= 1.0 -> 1.0
//            normalized <= 2.0 -> 2.0
//            normalized <= 5.0 -> 5.0
//            else -> 10.0
//        }
//
//        val stepSize = (cleanNormalized * magnitude).toLong().coerceAtLeast(100_000L)
//        val finalMax = ((nonZeroMax / stepSize) + 1) * stepSize
//
//        val steps = mutableListOf<Long>()
//        var current = stepSize
//        while (current <= finalMax) {
//            steps.add(current)
//            current += stepSize
//        }
//        Pair(finalMax, steps)
//    }
//
//    val finalMaxAmount = dynamicChartConfig.first
//    val ySteps = dynamicChartConfig.second
//
//    val textMeasurer = rememberTextMeasurer()
//    val surfaceColor = MaterialTheme.colorScheme.surface
//    val vazirFont = remember { FontFamily(Font(R.font.vazirmatn_fd_regular)) }
//
//    // 🌟 رنگ سبز زمردی مبنای تم بخش سود و زیان
//    val emeraldColor = remember { Color(0xFF10B981) }
//
//    Card(
//        modifier = Modifier.fillMaxWidth().padding(8.dp, 16.dp),
//        colors = CardDefaults.cardColors(containerColor = surfaceColor),
//        elevation = CardDefaults.elevatedCardElevation(2.dp)
//    ) {
//        Column(modifier = Modifier.padding(4.dp, 8.dp)) {
//            Text(
//                text = "روند سود خالص ۷ روز اخیر",
//                style = MaterialTheme.typography.titleMedium.copy(fontFamily = vazirFont),
//                fontWeight = FontWeight.Bold,
//                color = MaterialTheme.colorScheme.onSurface
//            )
//            Spacer(modifier = Modifier.height(24.dp))
//
//            BoxWithConstraints(modifier = Modifier.fillMaxWidth()) {
//                val canvasWidth = constraints.maxWidth.toFloat()
//                val density = LocalDensity.current
//
//                val paddingLeftPx = with(density) { 55.dp.toPx() }
//                val paddingRightPx = with(density) { 24.dp.toPx() }
//                val innerPaddingStartPx = with(density) { 16.dp.toPx() }
//                val chartWidthPx = canvasWidth - paddingLeftPx - paddingRightPx - innerPaddingStartPx
//
//                Canvas(
//                    modifier = Modifier
//                        .fillMaxWidth()
//                        .height(220.dp)
//                        .padding(horizontal = 4.dp)
//                        .pointerInput(weeklyProfitData) {
//                            detectTapGestures(
//                                onPress = { offset: Offset ->
//                                    if (chartWidthPx > 0 && weeklyProfitData.isNotEmpty()) {
//                                        val stepWidth = chartWidthPx / max(1, weeklyProfitData.size - 1)
//                                        val index = ((offset.x - paddingLeftPx - innerPaddingStartPx) / stepWidth).roundToInt()
//                                        selectedIndex = index.coerceIn(0, weeklyProfitData.size - 1)
//                                    }
//                                    tryAwaitRelease()
//                                    selectedIndex = null
//                                }
//                            )
//                        }
//                        .pointerInput(weeklyProfitData) {
//                            detectDragGestures(
//                                onDragStart = { offset: Offset ->
//                                    if (chartWidthPx > 0 && weeklyProfitData.isNotEmpty()) {
//                                        val stepWidth = chartWidthPx / max(1, weeklyProfitData.size - 1)
//                                        val index = ((offset.x - paddingLeftPx - innerPaddingStartPx) / stepWidth).roundToInt()
//                                        selectedIndex = index.coerceIn(0, weeklyProfitData.size - 1)
//                                    }
//                                },
//                                onDrag = { change: PointerInputChange, _: Offset ->
//                                    if (chartWidthPx > 0 && weeklyProfitData.isNotEmpty()) {
//                                        val stepWidth = chartWidthPx / max(1, weeklyProfitData.size - 1)
//                                        val index = ((change.position.x - paddingLeftPx - innerPaddingStartPx) / stepWidth).roundToInt()
//                                        selectedIndex = index.coerceIn(0, weeklyProfitData.size - 1)
//                                    }
//                                },
//                                onDragEnd = { selectedIndex = null },
//                                onDragCancel = { selectedIndex = null }
//                            )
//                        }
//                ) {
//                    val paddingLeft = 55.dp.toPx()
//                    val paddingRight = 24.dp.toPx()
//                    val paddingTop = 16.dp.toPx()
//                    val innerPaddingStart = 16.dp.toPx()
//                    val paddingBottom = 35.dp.toPx()
//
//                    val chartWidth = size.width - paddingLeft - paddingRight - innerPaddingStart
//                    val chartHeight = size.height - paddingBottom - paddingTop
//                    val baselineY = size.height - paddingBottom
//
//                    // ۱. رسم خطوط راهنما و برچسب‌های محور Y
//                    ySteps.forEach { stepAmount ->
//                        val yPos = baselineY - ((stepAmount.toFloat() / finalMaxAmount) * chartHeight)
//
//                        drawLine(
//                            color = Color.LightGray.copy(alpha = 0.25f),
//                            start = Offset(paddingLeft, yPos),
//                            end = Offset(size.width - paddingRight, yPos),
//                            strokeWidth = 1.dp.toPx(),
//                            pathEffect = PathEffect.dashPathEffect(floatArrayOf(10f, 10f), 0f)
//                        )
//
//                        val labelText = if (stepAmount >= 1_000_000L) {
//                            "${stepAmount / 1_000_000} م"
//                        } else {
//                            "${stepAmount / 1_000} ه"
//                        }
//
//                        val textLayoutResult = textMeasurer.measure(
//                            text = labelText,
//                            style = TextStyle(fontSize = 10.sp, fontFamily = vazirFont)
//                        )
//
//                        drawText(
//                            textMeasurer = textMeasurer,
//                            text = labelText,
//                            style = TextStyle(
//                                color = Color.DarkGray.copy(alpha = 0.7f),
//                                fontSize = 10.sp,
//                                fontFamily = vazirFont
//                            ),
//                            topLeft = Offset(
//                                paddingLeft - textLayoutResult.size.width - 8.dp.toPx(),
//                                yPos - (textLayoutResult.size.height / 2)
//                            )
//                        )
//                    }
//
//                    // خط مبنا افقی کف
//                    drawLine(
//                        color = Color.LightGray.copy(alpha = 0.5f),
//                        start = Offset(paddingLeft, baselineY),
//                        end = Offset(size.width - paddingRight, baselineY),
//                        strokeWidth = 1.dp.toPx()
//                    )
//
//                    // محاسبه نقشه خطوط چارت بر اساس داده‌های Triple
//                    val points = weeklyProfitData.mapIndexed { index, triple ->
//                        val x = paddingLeft + innerPaddingStart + (index.toFloat() / max(1, weeklyProfitData.size - 1)) * chartWidth
//                        val y = baselineY - ((triple.third.toFloat() / finalMaxAmount) * chartHeight)
//                        Offset(x, y) to triple.first // مپ کردن نقطه با نام روز هفته
//                    }
//
//                    if (points.isNotEmpty()) {
//                        // ۲. رسم گرادینت سبز زیر چارت
//                        val fillPath = Path().apply {
//                            moveTo(points.first().first.x, baselineY)
//                            for (i in points.indices) { lineTo(points[i].first.x, points[i].first.y) }
//                            lineTo(points.last().first.x, baselineY)
//                            close()
//                        }
//
//                        drawPath(
//                            path = fillPath,
//                            brush = Brush.verticalGradient(
//                                colors = listOf(emeraldColor.copy(alpha = 0.25f), Color.Transparent),
//                                startY = paddingTop,
//                                endY = baselineY
//                            )
//                        )
//
//                        // ۳. رسم خط اصلی نمودار سود
//                        val strokePath = Path().apply {
//                            moveTo(points.first().first.x, points.first().first.y)
//                            for (i in 1 until points.size) { lineTo(points[i].first.x, points[i].first.y) }
//                        }
//
//                        drawPath(
//                            path = strokePath,
//                            color = emeraldColor,
//                            style = Stroke(width = 2.5.dp.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round)
//                        )
//
//                        // ۴. رسم دایره‌های تقاطع نقاط و نمایش نام روزهای هفته در محور X
//                        points.forEachIndexed { index, (point, dayLabel) ->
//                            val isSelected = index == selectedIndex
//
//                            if (isSelected) {
//                                drawCircle(color = emeraldColor.copy(alpha = 0.2f), radius = 10.dp.toPx(), center = point)
//                                drawCircle(color = emeraldColor, radius = 5.dp.toPx(), center = point)
//                            } else {
//                                drawCircle(color = surfaceColor, radius = 3.dp.toPx(), center = point)
//                                drawCircle(color = emeraldColor.copy(alpha = 0.7f), radius = 3.dp.toPx(), style = Stroke(width = 1.5.dp.toPx()), center = point)
//                            }
//
//                            val dayLayoutResult = textMeasurer.measure(
//                                text = dayLabel,
//                                style = TextStyle(fontSize = 10.sp, fontFamily = vazirFont)
//                            )
//                            drawText(
//                                textMeasurer = textMeasurer,
//                                text = dayLabel,
//                                style = TextStyle(
//                                    color = if (isSelected) emeraldColor else Color.Gray,
//                                    fontSize = 10.sp,
//                                    fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Normal,
//                                    fontFamily = vazirFont
//                                ),
//                                topLeft = Offset(point.x - (dayLayoutResult.size.width / 2), baselineY + 8.dp.toPx())
//                            )
//                        }
//
//                        // ۵. رسم تولتیپ پاپ‌آپ پیشرفته هنگام تاچ هر روز هفته
//                        selectedIndex?.let { index ->
//                            if (index in points.indices) {
//                                val selectedPoint = points[index].first
//                                val data = weeklyProfitData[index]
//
//                                val formattedPrice = NumberFormat.getNumberInstance(Locale.US).format(data.third) + " تومان"
//                                val tooltipText = "${data.first} (${data.second})  |  سود: $formattedPrice"
//
//                                val tooltipResult = textMeasurer.measure(
//                                    text = tooltipText,
//                                    style = TextStyle(color = Color.White, fontSize = 11.sp, fontFamily = vazirFont, fontWeight = FontWeight.SemiBold)
//                                )
//
//                                val tooltipWidth = tooltipResult.size.width + 20.dp.toPx()
//                                val tooltipHeight = tooltipResult.size.height + 12.dp.toPx()
//
//                                val rawTooltipX = selectedPoint.x - (tooltipWidth / 2)
//                                val tooltipX = rawTooltipX.coerceIn(paddingLeft, size.width - tooltipWidth)
//                                val tooltipY = selectedPoint.y - tooltipHeight - 16.dp.toPx()
//
//                                // بک‌گراند مشکی شکیل تولتیپ
//                                drawRoundRect(
//                                    color = Color(0xFF111827),
//                                    topLeft = Offset(tooltipX, tooltipY),
//                                    size = Size(tooltipWidth, tooltipHeight),
//                                    cornerRadius = CornerRadius(8.dp.toPx(), 8.dp.toPx())
//                                )
//
//                                // فلش کوچک راهنمای پایین پاپ‌آپ
//                                val arrowPath = Path().apply {
//                                    moveTo(selectedPoint.x - 6.dp.toPx(), tooltipY + tooltipHeight)
//                                    lineTo(selectedPoint.x + 6.dp.toPx(), tooltipY + tooltipHeight)
//                                    lineTo(selectedPoint.x, tooltipY + tooltipHeight + 6.dp.toPx())
//                                    close()
//                                }
//                                drawPath(path = arrowPath, color = Color(0xFF111827))
//
//                                drawText(
//                                    textMeasurer = textMeasurer,
//                                    text = tooltipText,
//                                    style = TextStyle(color = Color.White, fontSize = 11.sp, fontFamily = vazirFont),
//                                    topLeft = Offset(tooltipX + 10.dp.toPx(), tooltipY + 6.dp.toPx())
//                                )
//                            }
//                        }
//                    }
//                }
//            }
//        }
//    }
//}
//
//
//@Composable
//fun AnnualSalesColumnChart(receiptItems: List<ReceiptItem>) {
//    var selectedIndex by remember { mutableStateOf<Int?>(null) }
//
//    // 🌟 تبدیل و گروه‌بندی خودکار فاکتورها به تفکیک ۱۲ ماه سال
//    val monthlyData = remember(receiptItems) {
//        if (receiptItems.isEmpty()) return@remember emptyList<Pair<String, Long>>()
//
//        val monthNames = listOf(
//            "فروردین", "اردیبهشت", "خرداد", "تیر", "مرداد", "شهریور",
//            "مهر", "آبان", "آذر", "دی", "بهمن", "اسفند"
//        )
//
//        // گروه‌بندی بر اساس عدد ماه (جدا کردن بخش وسط تاریخ مثلاً "02")
//        val groupedByMonth = receiptItems.groupBy { item ->
//            val parts = item.date.split('/', '-')
//            if (parts.size >= 2) {
//                parts[1].toIntOrNull() ?: 1
//            } else {
//                // یک لایه محافظتی اضافه در صورتی که جداکننده وجود نداشت
//                item.date.getOrNull(5)?.toString()?.plus(item.date.getOrNull(6) ?: "")?.toIntOrNull() ?: 1
//            }
//        }
//
//        // ساخت آرایه فیکس شده از هر ۱۲ ماه (حتی اگر ماهی فروش نداشته باشد، صفر رد می‌شود)
//        (1..12).map { monthNum ->
//            val totalSales = groupedByMonth[monthNum]?.sumOf { it.totalPrice } ?: 0L
//            Pair(monthNames[monthNum - 1], totalSales)
//        }
//    }
//
//    if (monthlyData.isEmpty()) {
//        Card(
//            modifier = Modifier.fillMaxWidth().padding(16.dp),
//            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.3f))
//        ) {
//            Text(
//                text = "هنوز فاکتوری در دیتابیس ثبت نشده است.",
//                modifier = Modifier.padding(32.dp),
//                color = MaterialTheme.colorScheme.onSurfaceVariant,
//                style = MaterialTheme.typography.bodyMedium
//            )
//        }
//        return
//    }
//
//    val maxSales = remember(monthlyData) { monthlyData.maxOfOrNull { it.second } ?: 0L }
//
//    val dynamicChartConfig = remember(maxSales) {
//        val nonZeroMax = if (maxSales == 0L) 1_000_000L else maxSales
//        val targetSteps = 4
//        val rawStep = nonZeroMax / targetSteps
//
//        val logValue = log10(rawStep.coerceAtLeast(1).toDouble()).toInt().toDouble()
//        val magnitude = 10.0.pow(logValue).toLong()
//
//        val normalized = if (magnitude > 0) rawStep.toDouble() / magnitude else 1.0
//        val cleanNormalized = when {
//            normalized <= 1.0 -> 1.0
//            normalized <= 2.0 -> 2.0
//            normalized <= 5.0 -> 5.0
//            else -> 10.0
//        }
//
//        val stepSize = (cleanNormalized * magnitude).toLong().coerceAtLeast(100_000L)
//        val finalMax = ((nonZeroMax / stepSize) + 1) * stepSize
//
//        val steps = mutableListOf<Long>()
//        var current = stepSize
//        while (current <= finalMax) {
//            steps.add(current)
//            current += stepSize
//        }
//        Pair(finalMax, steps)
//    }
//
//    val finalMaxAmount = dynamicChartConfig.first
//    val ySteps = dynamicChartConfig.second
//
//    val textMeasurer = rememberTextMeasurer()
//    val primaryColor = MaterialTheme.colorScheme.primary
//    val surfaceColor = MaterialTheme.colorScheme.surface
//    val vazirFont = remember { FontFamily(Font(R.font.vazirmatn_fd_regular)) }
//
//    Card(
//        modifier = Modifier.fillMaxWidth().padding(8.dp, 16.dp),
//        colors = CardDefaults.cardColors(containerColor = surfaceColor),
//        elevation = CardDefaults.elevatedCardElevation(2.dp)
//    ) {
//        Column(modifier = Modifier.padding(4.dp, 8.dp)) {
//            Text(
//                text = "مقایسه فروش ماه‌های سال",
//                style = MaterialTheme.typography.titleMedium.copy(fontFamily = vazirFont),
//                fontWeight = FontWeight.Bold,
//                color = MaterialTheme.colorScheme.onSurface
//            )
//            Spacer(modifier = Modifier.height(24.dp))
//
//            BoxWithConstraints(modifier = Modifier.fillMaxWidth()) {
//                val canvasWidth = constraints.maxWidth.toFloat()
//                val density = LocalDensity.current
//
//                val paddingLeftPx = with(density) { 55.dp.toPx() }
//                val paddingRightPx = with(density) { 16.dp.toPx() }
//                val chartWidthPx = canvasWidth - paddingLeftPx - paddingRightPx
//
//                Canvas(
//                    modifier = Modifier
//                        .fillMaxWidth()
//                        .height(240.dp)
//                        .pointerInput(monthlyData) {
//                            detectTapGestures(
//                                onPress = { offset: Offset -> // 🌟 مشخص کردن نوع داده به صورت صریح
//                                    if (chartWidthPx > 0 && monthlyData.isNotEmpty()) {
//                                        val colWidth = chartWidthPx / monthlyData.size
//                                        val index = ((offset.x - paddingLeftPx) / colWidth).toInt()
//                                        selectedIndex = index.coerceIn(0, monthlyData.size - 1)
//                                    }
//                                    tryAwaitRelease()
//                                    selectedIndex = null
//                                }
//                            )
//                        }
//                        .pointerInput(monthlyData) {
//                            detectDragGestures(
//                                onDragStart = { offset: Offset -> // 🌟 مشخص کردن نوع داده به صورت صریح
//                                    if (chartWidthPx > 0 && monthlyData.isNotEmpty()) {
//                                        val colWidth = chartWidthPx / monthlyData.size
//                                        val index = ((offset.x - paddingLeftPx) / colWidth).toInt()
//                                        selectedIndex = index.coerceIn(0, monthlyData.size - 1)
//                                    }
//                                },
//                                onDrag = { change: PointerInputChange, _: Offset -> // 🌟 مشخص کردن نوع داده به صورت صریح
//                                    if (chartWidthPx > 0 && monthlyData.isNotEmpty()) {
//                                        val colWidth = chartWidthPx / monthlyData.size
//                                        val index = ((change.position.x - paddingLeftPx) / colWidth).toInt()
//                                        selectedIndex = index.coerceIn(0, monthlyData.size - 1)
//                                    }
//                                },
//                                onDragEnd = { selectedIndex = null },
//                                onDragCancel = { selectedIndex = null }
//                            )
//                        }
//                ) {
//                    val paddingLeft = 55.dp.toPx()
//                    val paddingRight = 16.dp.toPx()
//                    val paddingTop = 20.dp.toPx()
//                    val paddingBottom = 40.dp.toPx()
//
//                    val chartWidth = size.width - paddingLeft - paddingRight
//                    val chartHeight = size.height - paddingBottom - paddingTop
//                    val baselineY = size.height - paddingBottom
//
//                    // رسم خطوط افقی و لِیبل‌های محور Y
//                    ySteps.forEach { stepAmount ->
//                        val yPos = baselineY - ((stepAmount.toFloat() / finalMaxAmount) * chartHeight)
//
//                        drawLine(
//                            color = Color.LightGray.copy(alpha = 0.25f),
//                            start = Offset(paddingLeft, yPos),
//                            end = Offset(size.width - paddingRight, yPos),
//                            strokeWidth = 1.dp.toPx(),
//                            pathEffect = PathEffect.dashPathEffect(floatArrayOf(10f, 10f), 0f)
//                        )
//
//                        val labelText = if (stepAmount >= 1_000_000L) {
//                            "${stepAmount / 1_000_000} م"
//                        } else {
//                            "${stepAmount / 1_000} ه"
//                        }
//
//                        val textLayoutResult = textMeasurer.measure(
//                            text = labelText,
//                            style = TextStyle(fontSize = 10.sp, fontFamily = vazirFont)
//                        )
//
//                        drawText(
//                            textMeasurer = textMeasurer,
//                            text = labelText,
//                            style = TextStyle(
//                                color = Color.DarkGray.copy(alpha = 0.7f),
//                                fontSize = 10.sp,
//                                fontFamily = vazirFont
//                            ),
//                            topLeft = Offset(
//                                paddingLeft - textLayoutResult.size.width - 8.dp.toPx(),
//                                yPos - (textLayoutResult.size.height / 2)
//                            )
//                        )
//                    }
//
//                    // خط مبدا افقی
//                    drawLine(
//                        color = Color.LightGray.copy(alpha = 0.5f),
//                        start = Offset(paddingLeft, baselineY),
//                        end = Offset(size.width - paddingRight, baselineY),
//                        strokeWidth = 1.dp.toPx()
//                    )
//
//                    // رسم ستون‌ها و لِیبل‌های محور X
//                    if (monthlyData.isNotEmpty()) {
//                        val totalBars = monthlyData.size
//                        val sectionWidth = chartWidth / totalBars
//                        val barWidth = sectionWidth * 0.55f // ضخامت متناسب برای ۱۲ ستون در یک قاب
//
//                        monthlyData.forEachIndexed { index, data ->
//                            val isSelected = index == selectedIndex
//
//                            val sectionLeft = paddingLeft + (index * sectionWidth)
//                            val barLeft = sectionLeft + (sectionWidth - barWidth) / 2
//
//                            val barHeight = (data.second.toFloat() / finalMaxAmount) * chartHeight
//                            val barTop = baselineY - barHeight
//
//                            if (barHeight > 0f) {
//                                drawRoundRect(
//                                    color = if (isSelected) primaryColor else primaryColor.copy(alpha = 0.8f),
//                                    topLeft = Offset(barLeft, barTop),
//                                    size = Size(barWidth, barHeight),
//                                    cornerRadius = CornerRadius(4.dp.toPx(), 4.dp.toPx())
//                                )
//                            }
//
//                            // برچسب نام ماه (نمایش ۲ حرف اول برای جا شدن بی‌نقص در صفحه نمایش‌ها)
//                            val monthLabel = data.first.take(3)
//                            val monthLayoutResult = textMeasurer.measure(
//                                text = monthLabel,
//                                style = TextStyle(fontSize = 9.sp, fontFamily = vazirFont)
//                            )
//
//                            drawText(
//                                textMeasurer = textMeasurer,
//                                text = monthLabel,
//                                style = TextStyle(
//                                    color = if (isSelected) primaryColor else Color.Gray,
//                                    fontSize = 9.sp,
//                                    fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Normal,
//                                    fontFamily = vazirFont
//                                ),
//                                topLeft = Offset(
//                                    barLeft + (barWidth / 2) - (monthLayoutResult.size.width / 2),
//                                    baselineY + 8.dp.toPx()
//                                )
//                            )
//
//                            // رسم تولتیپ هنگام تاچ
//                            if (isSelected) {
//                                val formattedPrice = NumberFormat.getNumberInstance(Locale.US).format(data.second) + " تومان"
//                                val tooltipText = "${data.first}: $formattedPrice"
//
//                                val tooltipResult = textMeasurer.measure(
//                                    text = tooltipText,
//                                    style = TextStyle(color = Color.White, fontSize = 11.sp, fontFamily = vazirFont, fontWeight = FontWeight.SemiBold)
//                                )
//
//                                val tooltipWidth = tooltipResult.size.width + 20.dp.toPx()
//                                val tooltipHeight = tooltipResult.size.height + 12.dp.toPx()
//
//                                val rawTooltipX = (barLeft + barWidth / 2) - (tooltipWidth / 2)
//                                val tooltipX = rawTooltipX.coerceIn(paddingLeft, size.width - tooltipWidth)
//                                val tooltipY = (barTop - tooltipHeight - 12.dp.toPx()).coerceAtLeast(4.dp.toPx())
//
//                                drawRoundRect(
//                                    color = Color(0xFF111827),
//                                    topLeft = Offset(tooltipX, tooltipY),
//                                    size = Size(tooltipWidth, tooltipHeight),
//                                    cornerRadius = CornerRadius(6.dp.toPx(), 6.dp.toPx())
//                                )
//
//                                drawText(
//                                    textMeasurer = textMeasurer,
//                                    text = tooltipText,
//                                    style = TextStyle(color = Color.White, fontSize = 11.sp, fontFamily = vazirFont),
//                                    topLeft = Offset(tooltipX + 10.dp.toPx(), tooltipY + 6.dp.toPx())
//                                )
//                            }
//                        }
//                    }
//                }
//            }
//        }
//    }
//}
//
//
//@Composable
//fun AnnualProfitColumnChart(receiptItems: List<ReceiptItem>) {
//    var selectedIndex by remember { mutableStateOf<Int?>(null) }
//
//    // 🌟 استخراج و گروه‌بندی اتوماتیک میزان «سود خالص» به تفکیک ۱۲ ماه سال
//    val monthlyProfitData = remember(receiptItems) {
//        if (receiptItems.isEmpty()) return@remember emptyList<Pair<String, Long>>()
//
//        val monthNames = listOf(
//            "فروردین", "اردیبهشت", "خرداد", "تیر", "مرداد", "شهریور",
//            "مهر", "آبان", "آذر", "دی", "بهمن", "اسفند"
//        )
//
//        val groupedByMonth = receiptItems.groupBy { item ->
//            val parts = item.date.split('/', '-')
//            if (parts.size >= 2) {
//                parts[1].toIntOrNull() ?: 1
//            } else {
//                item.date.getOrNull(5)?.toString()?.plus(item.date.getOrNull(6) ?: "")?.toIntOrNull() ?: 1
//            }
//        }
//
//        // محاسبه مجموع فیلد سود (profit) برای هر ماه
//        (1..12).map { monthNum ->
//            val totalProfit = groupedByMonth[monthNum]?.sumOf { it.profit } ?: 0L
//            Pair(monthNames[monthNum - 1], totalProfit)
//        }
//    }
//
//    if (monthlyProfitData.isEmpty()) {
//        Card(
//            modifier = Modifier.fillMaxWidth().padding(16.dp),
//            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.3f))
//        ) {
//            Text(
//                text = "هنوز فاکتوری برای محاسبه سود ثبت نشده است.",
//                modifier = Modifier.padding(32.dp),
//                color = MaterialTheme.colorScheme.onSurfaceVariant,
//                style = MaterialTheme.typography.bodyMedium
//            )
//        }
//        return
//    }
//
//    val maxProfit = remember(monthlyProfitData) { monthlyProfitData.maxOfOrNull { it.second } ?: 0L }
//
//    // محاسبه داینامیک سقف و خطوط راهنمای محور Y بر اساس میزان سود
//    val dynamicChartConfig = remember(maxProfit) {
//        val nonZeroMax = if (maxProfit == 0L) 1_000_000L else maxProfit
//        val targetSteps = 4
//        val rawStep = nonZeroMax / targetSteps
//
//        val logValue = log10(rawStep.coerceAtLeast(1).toDouble()).toInt().toDouble()
//        val magnitude = 10.0.pow(logValue).toLong()
//
//        val normalized = if (magnitude > 0) rawStep.toDouble() / magnitude else 1.0
//        val cleanNormalized = when {
//            normalized <= 1.0 -> 1.0
//            normalized <= 2.0 -> 2.0
//            normalized <= 5.0 -> 5.0
//            else -> 10.0
//        }
//
//        val stepSize = (cleanNormalized * magnitude).toLong().coerceAtLeast(100_000L)
//        val finalMax = ((nonZeroMax / stepSize) + 1) * stepSize
//
//        val steps = mutableListOf<Long>()
//        var current = stepSize
//        while (current <= finalMax) {
//            steps.add(current)
//            current += stepSize
//        }
//        Pair(finalMax, steps)
//    }
//
//    val finalMaxAmount = dynamicChartConfig.first
//    val ySteps = dynamicChartConfig.second
//
//    val textMeasurer = rememberTextMeasurer()
//    val surfaceColor = MaterialTheme.colorScheme.surface
//    val vazirFont = remember { FontFamily(Font(R.font.vazirmatn_fd_regular)) }
//
//    // 🌟 رنگ سبز زمردی (Emerald) برای بخش سود و زیان
//    val emeraldColor = remember { Color(0xFF10B981) }
//
//    Card(
//        modifier = Modifier.fillMaxWidth().padding(8.dp, 16.dp),
//        colors = CardDefaults.cardColors(containerColor = surfaceColor),
//        elevation = CardDefaults.elevatedCardElevation(2.dp)
//    ) {
//        Column(modifier = Modifier.padding(4.dp, 8.dp)) {
//            Text(
//                text = "مقایسه سود خالص ماه‌های سال",
//                style = MaterialTheme.typography.titleMedium.copy(fontFamily = vazirFont),
//                fontWeight = FontWeight.Bold,
//                color = MaterialTheme.colorScheme.onSurface
//            )
//            Spacer(modifier = Modifier.height(24.dp))
//
//            BoxWithConstraints(modifier = Modifier.fillMaxWidth()) {
//                val canvasWidth = constraints.maxWidth.toFloat()
//                val density = LocalDensity.current
//
//                val paddingLeftPx = with(density) { 55.dp.toPx() }
//                val paddingRightPx = with(density) { 16.dp.toPx() }
//                val chartWidthPx = canvasWidth - paddingLeftPx - paddingRightPx
//
//                Canvas(
//                    modifier = Modifier
//                        .fillMaxWidth()
//                        .height(240.dp)
//                        .pointerInput(monthlyProfitData) {
//                            detectTapGestures(
//                                onPress = { offset: Offset ->
//                                    if (chartWidthPx > 0 && monthlyProfitData.isNotEmpty()) {
//                                        val colWidth = chartWidthPx / monthlyProfitData.size
//                                        val index = ((offset.x - paddingLeftPx) / colWidth).toInt()
//                                        selectedIndex = index.coerceIn(0, monthlyProfitData.size - 1)
//                                    }
//                                    tryAwaitRelease()
//                                    selectedIndex = null
//                                }
//                            )
//                        }
//                        .pointerInput(monthlyProfitData) {
//                            detectDragGestures(
//                                onDragStart = { offset: Offset ->
//                                    if (chartWidthPx > 0 && monthlyProfitData.isNotEmpty()) {
//                                        val colWidth = chartWidthPx / monthlyProfitData.size
//                                        val index = ((offset.x - paddingLeftPx) / colWidth).toInt()
//                                        selectedIndex = index.coerceIn(0, monthlyProfitData.size - 1)
//                                    }
//                                },
//                                onDrag = { change: PointerInputChange, _: Offset ->
//                                    if (chartWidthPx > 0 && monthlyProfitData.isNotEmpty()) {
//                                        val colWidth = chartWidthPx / monthlyProfitData.size
//                                        val index = ((change.position.x - paddingLeftPx) / colWidth).toInt()
//                                        selectedIndex = index.coerceIn(0, monthlyProfitData.size - 1)
//                                    }
//                                },
//                                onDragEnd = { selectedIndex = null },
//                                onDragCancel = { selectedIndex = null }
//                            )
//                        }
//                ) {
//                    val paddingLeft = 55.dp.toPx()
//                    val paddingRight = 16.dp.toPx()
//                    val paddingTop = 20.dp.toPx()
//                    val paddingBottom = 40.dp.toPx()
//
//                    val chartWidth = size.width - paddingLeft - paddingRight
//                    val chartHeight = size.height - paddingBottom - paddingTop
//                    val baselineY = size.height - paddingBottom
//
//                    // رسم خطوط افقی و لِیبل‌های محور Y
//                    ySteps.forEach { stepAmount ->
//                        val yPos = baselineY - ((stepAmount.toFloat() / finalMaxAmount) * chartHeight)
//
//                        drawLine(
//                            color = Color.LightGray.copy(alpha = 0.25f),
//                            start = Offset(paddingLeft, yPos),
//                            end = Offset(size.width - paddingRight, yPos),
//                            strokeWidth = 1.dp.toPx(),
//                            pathEffect = PathEffect.dashPathEffect(floatArrayOf(10f, 10f), 0f)
//                        )
//
//                        val labelText = if (stepAmount >= 1_000_000L) {
//                            "${stepAmount / 1_000_000} م"
//                        } else {
//                            "${stepAmount / 1_000} ه"
//                        }
//
//                        val textLayoutResult = textMeasurer.measure(
//                            text = labelText,
//                            style = TextStyle(fontSize = 10.sp, fontFamily = vazirFont)
//                        )
//
//                        drawText(
//                            textMeasurer = textMeasurer,
//                            text = labelText,
//                            style = TextStyle(
//                                color = Color.DarkGray.copy(alpha = 0.7f),
//                                fontSize = 10.sp,
//                                fontFamily = vazirFont
//                            ),
//                            topLeft = Offset(
//                                paddingLeft - textLayoutResult.size.width - 8.dp.toPx(),
//                                yPos - (textLayoutResult.size.height / 2)
//                            )
//                        )
//                    }
//
//                    // خط مبدا افقی
//                    drawLine(
//                        color = Color.LightGray.copy(alpha = 0.5f),
//                        start = Offset(paddingLeft, baselineY),
//                        end = Offset(size.width - paddingRight, baselineY),
//                        strokeWidth = 1.dp.toPx()
//                    )
//
//                    // رسم ستون‌ها و لِیبل‌های محور X
//                    if (monthlyProfitData.isNotEmpty()) {
//                        val totalBars = monthlyProfitData.size
//                        val sectionWidth = chartWidth / totalBars
//                        val barWidth = sectionWidth * 0.55f
//
//                        monthlyProfitData.forEachIndexed { index, data ->
//                            val isSelected = index == selectedIndex
//
//                            val sectionLeft = paddingLeft + (index * sectionWidth)
//                            val barLeft = sectionLeft + (sectionWidth - barWidth) / 2
//
//                            val barHeight = (data.second.toFloat() / finalMaxAmount) * chartHeight
//                            val barTop = baselineY - barHeight
//
//                            if (barHeight > 0f) {
//                                drawRoundRect(
//                                    color = if (isSelected) emeraldColor else emeraldColor.copy(alpha = 0.8f),
//                                    topLeft = Offset(barLeft, barTop),
//                                    size = Size(barWidth, barHeight),
//                                    cornerRadius = CornerRadius(4.dp.toPx(), 4.dp.toPx())
//                                )
//                            }
//
//                            val monthLabel = data.first.take(3)
//                            val monthLayoutResult = textMeasurer.measure(
//                                text = monthLabel,
//                                style = TextStyle(fontSize = 9.sp, fontFamily = vazirFont)
//                            )
//
//                            drawText(
//                                textMeasurer = textMeasurer,
//                                text = monthLabel,
//                                style = TextStyle(
//                                    color = if (isSelected) emeraldColor else Color.Gray,
//                                    fontSize = 9.sp,
//                                    fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Normal,
//                                    fontFamily = vazirFont
//                                ),
//                                topLeft = Offset(
//                                    barLeft + (barWidth / 2) - (monthLayoutResult.size.width / 2),
//                                    baselineY + 8.dp.toPx()
//                                )
//                            )
//
//                            // رسم تولتیپ هنگام تاچ سود ماهانه
//                            if (isSelected) {
//                                val formattedPrice = NumberFormat.getNumberInstance(Locale.US).format(data.second) + " تومان"
//                                val tooltipText = "سود ${data.first}: $formattedPrice"
//
//                                val tooltipResult = textMeasurer.measure(
//                                    text = tooltipText,
//                                    style = TextStyle(color = Color.White, fontSize = 11.sp, fontFamily = vazirFont, fontWeight = FontWeight.SemiBold)
//                                )
//
//                                val tooltipWidth = tooltipResult.size.width + 20.dp.toPx()
//                                val tooltipHeight = tooltipResult.size.height + 12.dp.toPx()
//
//                                val rawTooltipX = (barLeft + barWidth / 2) - (tooltipWidth / 2)
//                                val tooltipX = rawTooltipX.coerceIn(paddingLeft, size.width - tooltipWidth)
//                                val tooltipY = (barTop - tooltipHeight - 12.dp.toPx()).coerceAtLeast(4.dp.toPx())
//
//                                drawRoundRect(
//                                    color = Color(0xFF111827),
//                                    topLeft = Offset(tooltipX, tooltipY),
//                                    size = Size(tooltipWidth, tooltipHeight),
//                                    cornerRadius = CornerRadius(6.dp.toPx(), 6.dp.toPx())
//                                )
//
//                                drawText(
//                                    textMeasurer = textMeasurer,
//                                    text = tooltipText,
//                                    style = TextStyle(color = Color.White, fontSize = 11.sp, fontFamily = vazirFont),
//                                    topLeft = Offset(tooltipX + 10.dp.toPx(), tooltipY + 6.dp.toPx())
//                                )
//                            }
//                        }
//                    }
//                }
//            }
//        }
//    }
//}
//
//
//private fun Float.roundToInt(): Int = kotlin.math.round(this).toInt()
