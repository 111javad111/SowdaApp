package com.example.arioonefactor.utils

import com.example.arioonefactor.ui.components.SowdaCard
import com.example.arioonefactor.ui.components.SowdaSurface

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardReturn
import androidx.compose.material.icons.automirrored.filled.ReceiptLong
import androidx.compose.material.icons.automirrored.filled.TrendingDown
import androidx.compose.material.icons.automirrored.filled.TrendingUp
import androidx.compose.material.icons.filled.Inventory
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.ShoppingCart
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.ElevatedCard
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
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
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.arioonefactor.R
import com.example.arioonefactor.data.local.db.entities.ReceiptItem
import com.example.arioonefactor.ui.screans.normalizeShamsi
import com.example.arioonefactor.ui.screans.shamsiToday
import java.text.NumberFormat
import java.util.Locale
import kotlin.math.abs

// ═══════════════════════════════════════════════════════════
//  مدل خلاصه‌شده محصول در روز (با تفکیک مرجوعی)
// ═══════════════════════════════════════════════════════════

data class ProductDailySummary(
    val productName: String,
    val type: String,

    // ─── فروش ───
    val soldQuantity: Float,
    val soldSales: Long,
    val soldProfit: Long,
    val soldCount: Int,

    // ─── مرجوعی ───
    val returnedQuantity: Float,
    val returnedAmount: Long,
    val returnedProfit: Long,   // منفی ذخیره می‌شود
    val returnedCount: Int,

    val singleProfit: Long
) {
    /** آیا این محصول امروز مرجوعی داشته؟ */
    val hasReturn: Boolean get() = returnedQuantity > 0f || returnedAmount != 0L

    /** آیا کل موجودی فروخته‌شده برگشت خورده؟ */
    val isFullyReturned: Boolean get() = hasReturn && soldQuantity <= returnedQuantity

    // ─── مقادیر خالص ───
    val totalQuantity: Float get() = soldQuantity - returnedQuantity
    val totalSales: Long get() = soldSales - returnedAmount
    val totalProfit: Long get() = soldProfit + returnedProfit

    val itemCount: Int get() = soldCount + returnedCount
}

// رنگ‌های معنایی
private val ProfitGreen = Color(0xFF2E7D32)
private val LossRed = Color(0xFFC62828)
private val ReturnAccent = Color(0xFFEF6C00)

// ═══════════════════════════════════════════════════════════
//  کامپوننت اصلی: باکس فروش امروز
// ═══════════════════════════════════════════════════════════

@Composable
fun DailySalesCollapsibleCard(
    receiptItems: List<ReceiptItem>,
    title: String = "محصولات فروخته‌شده امروز"
) {
    val vazirFont = remember { FontFamily(Font(R.font.vazirmatn_fd_regular)) }
    val surfaceColor = MaterialTheme.colorScheme.surface
    val primaryColor = MaterialTheme.colorScheme.primary
    val profitColor = remember { Color(0xFF10B981) }

    var isExpanded by remember { mutableStateOf(false) }

    // ✅ بدون java.time — روی API 24 هم کار می‌کند
    val todayShamsi = remember { normalizeShamsi(shamsiToday()) }

    val productSummaries = remember(receiptItems, todayShamsi) {
        buildProductSummaries(receiptItems, todayShamsi)
    }

    if (productSummaries.isEmpty()) {
        EmptySalesCard(font = vazirFont)
        return
    }

    // ─── آمار کلی روز ───
    val grossSales = productSummaries.sumOf { it.soldSales }
    val totalReturned = productSummaries.sumOf { it.returnedAmount }
    val netSales = grossSales - totalReturned
    val netProfit = productSummaries.sumOf { it.totalProfit }
    val returnedProductsCount = productSummaries.count { it.hasReturn }
    val hasAnyReturn = totalReturned != 0L || returnedProductsCount > 0

    SowdaCard(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 8.dp, vertical = 8.dp),
        colors = CardDefaults.cardColors(containerColor = surfaceColor),
        elevation = CardDefaults.elevatedCardElevation(2.dp),
        shape = RoundedCornerShape(16.dp)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .clickable { isExpanded = !isExpanded }
                .padding(16.dp)
        ) {

            // ─── هدر ───
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(44.dp)
                            .clip(CircleShape)
                            .background(primaryColor.copy(alpha = 0.12f)),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Default.ShoppingCart,
                            contentDescription = null,
                            tint = primaryColor,
                            modifier = Modifier.size(22.dp)
                        )
                    }

                    Column {
                        Text(
                            text = title,
                            style = MaterialTheme.typography.titleMedium.copy(
                                fontFamily = vazirFont,
                                fontWeight = FontWeight.Bold
                            ),
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Text(
                            text = "تاریخ: $todayShamsi",
                            style = MaterialTheme.typography.labelMedium.copy(
                                fontFamily = vazirFont
                            ),
                            color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.7f)
                        )
                    }
                }

                val rotation by animateFloatAsState(
                    targetValue = if (isExpanded) 180f else 0f,
                    animationSpec = tween(300, easing = FastOutSlowInEasing),
                    label = "arrowRotation"
                )
                Icon(
                    imageVector = Icons.Default.KeyboardArrowDown,
                    contentDescription = if (isExpanded) "بستن" else "باز کردن",
                    modifier = Modifier
                        .size(28.dp)
                        .rotate(rotation),
                    tint = MaterialTheme.colorScheme.onSurface
                )
            }

            Spacer(modifier = Modifier.height(16.dp))

            // ─── خلاصه آماری ───
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                SummaryChip(
                    icon = Icons.Default.Inventory,
                    label = "تعداد محصول",
                    value = "${productSummaries.size} قلم",
                    color = primaryColor,
                    font = vazirFont,
                    modifier = Modifier.weight(1f)
                )
                SummaryChip(
                    icon = Icons.AutoMirrored.Filled.TrendingUp,
                    label = if (hasAnyReturn) "فروش خالص" else "جمع فروش",
                    value = formatPrice(netSales),
                    color = profitColor,
                    font = vazirFont,
                    modifier = Modifier.weight(1f)
                )
            }

            // ⭐ نوار هشدار مرجوعی
            if (hasAnyReturn) {
                Spacer(modifier = Modifier.height(8.dp))
                SowdaSurface(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(12.dp),
                    color = ReturnAccent.copy(alpha = 0.10f)
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 12.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.KeyboardReturn,
                            contentDescription = null,
                            tint = ReturnAccent,
                            modifier = Modifier.size(20.dp)
                        )
                        Spacer(Modifier.width(8.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "مرجوعی امروز",
                                style = MaterialTheme.typography.labelSmall.copy(
                                    fontFamily = vazirFont,
                                    fontSize = 10.sp
                                ),
                                color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.7f)
                            )
                            Text(
                                text = "$returnedProductsCount قلم برگشت خورده",
                                style = MaterialTheme.typography.labelMedium.copy(
                                    fontFamily = vazirFont,
                                    fontWeight = FontWeight.Bold
                                ),
                                color = ReturnAccent
                            )
                        }
                        Text(
                            text = "- ${formatPrice(totalReturned)} ت",
                            style = MaterialTheme.typography.titleSmall.copy(
                                fontFamily = vazirFont,
                                fontWeight = FontWeight.ExtraBold
                            ),
                            color = ReturnAccent
                        )
                    }
                }
            }

            // ─── محتوای جمع‌شونده ───
            AnimatedVisibility(
                visible = isExpanded,
                enter = expandVertically(
                    animationSpec = tween(350, easing = FastOutSlowInEasing)
                ) + fadeIn(animationSpec = tween(350)),
                exit = shrinkVertically(
                    animationSpec = tween(300, easing = FastOutSlowInEasing)
                ) + fadeOut(animationSpec = tween(200))
            ) {
                Column(modifier = Modifier.padding(top = 16.dp)) {

                    HorizontalDivider(
                        color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.08f),
                        thickness = 1.dp
                    )

                    Spacer(modifier = Modifier.height(12.dp))

                    Text(
                        text = "جزئیات محصولات:",
                        style = MaterialTheme.typography.labelLarge.copy(
                            fontFamily = vazirFont,
                            fontWeight = FontWeight.Bold
                        ),
                        color = MaterialTheme.colorScheme.onSurface
                    )

                    Spacer(modifier = Modifier.height(8.dp))

                    Column(modifier = Modifier.fillMaxWidth()) {
                        productSummaries.forEachIndexed { index, product ->
                            ProductRow(
                                product = product,
                                font = vazirFont,
                                isLast = index == productSummaries.size - 1
                            )
                        }
                    }

                    // ─── جمع‌بندی پایانی ───
                    Spacer(modifier = Modifier.height(12.dp))
                    HorizontalDivider(
                        color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.08f)
                    )
                    Spacer(modifier = Modifier.height(12.dp))

                    if (hasAnyReturn) {
                        TotalLine(
                            label = "فروش ناخالص",
                            value = formatPrice(grossSales),
                            color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.75f),
                            font = vazirFont
                        )
                        TotalLine(
                            label = "کسر مرجوعی",
                            value = "- ${formatPrice(totalReturned)}",
                            color = ReturnAccent,
                            font = vazirFont
                        )
                        TotalLine(
                            label = "فروش خالص",
                            value = formatPrice(netSales),
                            color = MaterialTheme.colorScheme.primary,
                            font = vazirFont,
                            bold = true
                        )
                        Spacer(modifier = Modifier.height(6.dp))
                    }

                    TotalLine(
                        label = "سود خالص",
                        value = formatPrice(netProfit),
                        color = if (netProfit >= 0) profitColor else LossRed,
                        font = vazirFont,
                        bold = true
                    )
                }
            }
        }
    }
}

@Composable
private fun TotalLine(
    label: String,
    value: String,
    color: Color,
    font: FontFamily,
    bold: Boolean = false
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 3.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = "$label:",
            style = MaterialTheme.typography.titleSmall.copy(
                fontFamily = font,
                fontWeight = if (bold) FontWeight.Bold else FontWeight.Medium
            ),
            color = if (bold) MaterialTheme.colorScheme.onSurface
            else MaterialTheme.colorScheme.onSurface.copy(alpha = 0.7f)
        )
        Text(
            text = "$value تومان",
            style = MaterialTheme.typography.titleSmall.copy(
                fontFamily = font,
                fontWeight = if (bold) FontWeight.ExtraBold else FontWeight.Bold
            ),
            color = color
        )
    }
}

// ═══════════════════════════════════════════════════════════
//  کارت خالی
// ═══════════════════════════════════════════════════════════

@Composable
private fun EmptySalesCard(
    font: FontFamily,
    text: String = "هنوز محصولی امروز فروخته نشده"
) {
    SowdaCard(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 8.dp, vertical = 8.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        shape = RoundedCornerShape(16.dp)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(20.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Icon(
                imageVector = Icons.Default.Inventory,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.onSurface
            )
            Text(
                text = text,
                style = MaterialTheme.typography.bodyMedium.copy(fontFamily = font),
                color = MaterialTheme.colorScheme.onSurface
            )
        }
    }
}

// ═══════════════════════════════════════════════════════════
//  چیپ خلاصه آماری
// ═══════════════════════════════════════════════════════════

@Composable
private fun SummaryChip(
    icon: ImageVector,
    label: String,
    value: String,
    color: Color,
    font: FontFamily,
    modifier: Modifier = Modifier
) {
    SowdaSurface(
        modifier = modifier,
        shape = RoundedCornerShape(12.dp),
        color = color.copy(alpha = 0.08f)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = color,
                modifier = Modifier.size(20.dp)
            )
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = label,
                    style = MaterialTheme.typography.labelSmall.copy(
                        fontFamily = font,
                        fontSize = 10.sp
                    ),
                    color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.7f)
                )
                Text(
                    text = value,
                    style = MaterialTheme.typography.titleSmall.copy(
                        fontFamily = font,
                        fontWeight = FontWeight.Bold
                    ),
                    color = color,
                    maxLines = 1
                )
            }
        }
    }
}

// ═══════════════════════════════════════════════════════════
//  ردیف هر محصول
// ═══════════════════════════════════════════════════════════

@Composable
fun ProductRow(
    product: ProductDailySummary,
    font: FontFamily,
    isLast: Boolean = false
) {
    val isProfitable = product.totalProfit >= 0L
    val profitColor = if (isProfitable) ProfitGreen else LossRed
    val cardAccent = if (product.isFullyReturned) ReturnAccent else profitColor

    val marginPercent =
        if (product.totalSales != 0L)
            (product.totalProfit * 100f / product.totalSales)
        else 0f

    val safeQty = product.totalQuantity.toLong().coerceAtLeast(1)
    val unitPrice = if (product.totalQuantity > 0f) product.totalSales / safeQty else 0L
    val unitProfit = if (product.totalQuantity > 0f) product.totalProfit / safeQty else 0L

    SowdaSurface(
        modifier = Modifier
            .fillMaxWidth()
            .padding(bottom = if (isLast) 0.dp else 10.dp),
        shape = RoundedCornerShape(18.dp),
        color = if (product.hasReturn) ReturnAccent.copy(alpha = 0.04f)
        else MaterialTheme.colorScheme.surface,
        border = if (product.hasReturn)
            BorderStroke(1.dp, ReturnAccent.copy(alpha = 0.35f))
        else null,
        shadowElevation = if (product.hasReturn) 0.dp else 1.dp
    ) {
        Column(modifier = Modifier.fillMaxWidth()) {

            /* ═══════ سربرگ ═══════ */
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(start = 12.dp, end = 12.dp, top = 12.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(
                    modifier = Modifier
                        .size(42.dp)
                        .clip(RoundedCornerShape(13.dp))
                        .background(
                            Brush.linearGradient(
                                listOf(
                                    cardAccent.copy(alpha = 0.22f),
                                    cardAccent.copy(alpha = 0.08f)
                                )
                            )
                        ),
                    contentAlignment = Alignment.Center
                ) {
                    if (product.isFullyReturned) {
                        Icon(
                            Icons.AutoMirrored.Filled.KeyboardReturn,
                            contentDescription = "مرجوعی کامل",
                            tint = ReturnAccent,
                            modifier = Modifier.size(20.dp)
                        )
                    } else {
                        Text(
                            text = product.productName.trim().take(1),
                            style = MaterialTheme.typography.titleMedium.copy(
                                fontFamily = font,
                                fontWeight = FontWeight.ExtraBold
                            ),
                            color = MaterialTheme.colorScheme.primary
                        )
                    }
                }

                Spacer(Modifier.width(10.dp))

                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = product.productName,
                        style = MaterialTheme.typography.titleMedium.copy(
                            fontFamily = font,
                            fontWeight = FontWeight.Bold
                        ),
                        color = MaterialTheme.colorScheme.onSurface,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        textDecoration = if (product.isFullyReturned)
                            TextDecoration.LineThrough else TextDecoration.None
                    )

                    Spacer(Modifier.height(4.dp))

                    Row(
                        Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(5.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        MiniChip(
                            text = "×${formatQuantity(product.totalQuantity)}",
                            color = MaterialTheme.colorScheme.primary,
                            font = font,
                            strong = true
                        )

                        if (product.hasReturn) {
                            MiniChip(
                                text = "مرجوعی ×${formatQuantity(product.returnedQuantity)}",
                                color = ReturnAccent,
                                font = font,
                                strong = true
                            )
                        }

                        if (product.type.isNotEmpty() && product.type != product.productName) {
                            MiniChip(
                                text = product.type,
                                color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.65f),
                                font = font
                            )
                        }

                        if (product.itemCount > 1) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(
                                    Icons.AutoMirrored.Filled.ReceiptLong,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.45f),
                                    modifier = Modifier.size(12.dp)
                                )
                                Spacer(Modifier.width(3.dp))
                                Text(
                                    text = "${product.itemCount}",
                                    style = MaterialTheme.typography.labelSmall.copy(
                                        fontFamily = font,
                                        fontSize = 10.sp
                                    ),
                                    color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.45f)
                                )
                            }
                        }
                    }
                }

                // بج درصد حاشیه سود
                SowdaSurface(
                    shape = RoundedCornerShape(10.dp),
                    color = profitColor.copy(alpha = 0.12f)
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 5.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = if (isProfitable) Icons.AutoMirrored.Filled.TrendingUp
                            else Icons.AutoMirrored.Filled.TrendingDown,
                            contentDescription = null,
                            tint = profitColor,
                            modifier = Modifier.size(14.dp)
                        )
                        Spacer(Modifier.width(3.dp))
                        Text(
                            text = formatPercent(marginPercent),
                            style = MaterialTheme.typography.labelMedium.copy(
                                fontFamily = font,
                                fontWeight = FontWeight.ExtraBold
                            ),
                            color = profitColor
                        )
                    }
                }
            }

            Spacer(Modifier.height(12.dp))

            /* ═══════ ⭐ نوار توضیح مرجوعی ═══════ */
            if (product.hasReturn) {
                SowdaSurface(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 12.dp),
                    shape = RoundedCornerShape(12.dp),
                    color = ReturnAccent.copy(alpha = 0.12f)
                ) {
                    Column(modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(
                                Icons.AutoMirrored.Filled.KeyboardReturn,
                                contentDescription = null,
                                tint = ReturnAccent,
                                modifier = Modifier.size(15.dp)
                            )
                            Spacer(Modifier.width(6.dp))
                            Text(
                                text = if (product.isFullyReturned)
                                    "کل این کالا مرجوع شده است"
                                else
                                    "بخشی از این کالا مرجوع شده است",
                                style = MaterialTheme.typography.labelMedium.copy(
                                    fontFamily = font,
                                    fontWeight = FontWeight.Bold
                                ),
                                color = ReturnAccent
                            )
                        }

                        Spacer(Modifier.height(6.dp))

                        ReturnDetailLine(
                            label = "فروش ناخالص",
                            value = "${formatQuantity(product.soldQuantity)} ${product.type} • ${
                                formatPrice(product.soldSales)
                            } ت",
                            font = font,
                            color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.7f)
                        )
                        ReturnDetailLine(
                            label = "برگشت‌خورده",
                            value = "${formatQuantity(product.returnedQuantity)} ${product.type} • - ${
                                formatPrice(product.returnedAmount)
                            } ت",
                            font = font,
                            color = ReturnAccent
                        )
                        if (product.returnedCount > 0) {
                            ReturnDetailLine(
                                label = "در چند فاکتور",
                                value = "${product.returnedCount} فاکتور",
                                font = font,
                                color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.6f)
                            )
                        }
                        ReturnDetailLine(
                            label = "سود از دست رفته",
                            value = "${formatPrice(abs(product.returnedProfit))} ت",
                            font = font,
                            color = LossRed
                        )
                    }
                }

                Spacer(Modifier.height(10.dp))
            }

            /* ═══════ نوار حاشیه سود ═══════ */
            ProfitBar(
                fraction = (marginPercent / 100f).coerceIn(0f, 1f),
                color = profitColor,
                modifier = Modifier.padding(horizontal = 12.dp)
            )

            Spacer(Modifier.height(12.dp))

            /* ═══════ دو کارت آمار ═══════ */
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 12.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                StatBlock(
                    label = if (product.hasReturn) "فروش خالص" else "فروش",
                    value = formatPrice(product.totalSales),
                    sub = "واحد: ${formatPrice(unitPrice)}",
                    accent = MaterialTheme.colorScheme.primary,
                    font = font,
                    modifier = Modifier.weight(1f)
                )
                StatBlock(
                    label = if (product.hasReturn) "سود خالص" else "سود",
                    value = formatPrice(product.totalProfit),
                    sub = "واحد: ${formatPrice(unitProfit)}",
                    accent = profitColor,
                    font = font,
                    modifier = Modifier.weight(1f)
                )
            }

            Spacer(Modifier.height(12.dp))
        }
    }
}

/* ─────────── اجزای کمکی ─────────── */

@Composable
private fun ReturnDetailLine(
    label: String,
    value: String,
    font: FontFamily,
    color: Color
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 2.dp),
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelMedium.copy(fontFamily = font),
            color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.6f)
        )
        Text(
            text = value,
            style = MaterialTheme.typography.labelMedium.copy(
                fontFamily = font,
                fontWeight = FontWeight.Bold
            ),
            color = color
        )
    }
}

@Composable
private fun MiniChip(
    text: String,
    color: Color,
    font: FontFamily,
    strong: Boolean = false
) {
    Box(
        modifier = Modifier
            .clip(RoundedCornerShape(6.dp))
            .then(
                if (strong) Modifier.background(color.copy(alpha = 0.14f))
                else Modifier.border(0.8.dp, color.copy(alpha = 0.35f), RoundedCornerShape(6.dp))
            )
            .padding(horizontal = 6.dp, vertical = 2.dp)
    ) {
        Text(
            text = text,
            style = MaterialTheme.typography.bodyMedium,
            color = color,
            maxLines = 1
        )
    }
}

@Composable
private fun ProfitBar(
    fraction: Float,
    color: Color,
    modifier: Modifier = Modifier
) {
    Box(
        modifier = modifier
            .fillMaxWidth()
            .height(5.dp)
            .clip(CircleShape)
            .background(color.copy(alpha = 0.10f))
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth(fraction.coerceAtLeast(0.02f))
                .height(5.dp)
                .clip(CircleShape)
                .background(
                    Brush.horizontalGradient(
                        listOf(color.copy(alpha = 0.55f), color)
                    )
                )
        )
    }
}

@Composable
private fun StatBlock(
    label: String,
    value: String,
    sub: String,
    accent: Color,
    font: FontFamily,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier
            .clip(RoundedCornerShape(14.dp))
            .background(accent.copy(alpha = 0.07f))
            .padding(horizontal = 10.dp, vertical = 9.dp)
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Box(
                modifier = Modifier
                    .size(5.dp)
                    .clip(CircleShape)
                    .background(accent)
            )
            Spacer(Modifier.width(5.dp))
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall.copy(
                    fontFamily = font,
                    fontWeight = FontWeight.Bold
                ),
                color = accent.copy(alpha = 0.85f)
            )
        }

        Spacer(Modifier.height(5.dp))

        Row(verticalAlignment = Alignment.Bottom) {
            Text(
                text = value,
                style = MaterialTheme.typography.titleMedium,
                color = accent,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Spacer(Modifier.width(3.dp))
            Text(
                text = "تومان",
                style = MaterialTheme.typography.labelMedium.copy(fontFamily = font),
                color = accent.copy(alpha = 0.7f),
                modifier = Modifier.padding(bottom = 1.dp)
            )
        }

        Spacer(Modifier.height(3.dp))

        Text(
            text = sub,
            style = MaterialTheme.typography.labelMedium,
            color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.8f),
            maxLines = 1
        )
    }
}

// ═══════════════════════════════════════════════════════════
//  توابع کمکی
// ═══════════════════════════════════════════════════════════

/**
 * ⭐ گروه‌بندی آیتم‌ها بر اساس نام محصول، با تفکیک فروش از مرجوعی
 * ✅ بدون @RequiresApi — از normalizeShamsi عمومی استفاده می‌کند
 */
private fun buildProductSummaries(
    receiptItems: List<ReceiptItem>,
    targetDate: String
): List<ProductDailySummary> {
    return receiptItems
        .filter { normalizeShamsi(it.date) == targetDate }
        .groupBy { it.productName }
        .map { (name, items) ->

            val sold = items.filter { !it.returned }
            val returned = items.filter { it.returned }
            val firstItem = items.first()

            ProductDailySummary(
                productName = name,
                type = firstItem.type,

                soldQuantity = sold.sumOf { it.quantity.toDouble() }.toFloat(),
                soldSales = sold.sumOf { it.totalPrice },
                soldProfit = sold.sumOf { it.profit },
                soldCount = sold.size,

                returnedQuantity = returned.sumOf { it.quantity.toDouble() }.toFloat(),
                returnedAmount = returned.sumOf { it.totalPrice },
                returnedProfit = -abs(returned.sumOf { it.profit }),
                returnedCount = returned.size,

                singleProfit = firstItem.profit
            )
        }
        .sortedWith(
            compareByDescending<ProductDailySummary> { it.hasReturn }
                .thenByDescending { it.totalSales }
        )
}

private fun formatPrice(amount: Long): String =
    NumberFormat.getNumberInstance(Locale.US).format(amount)

private fun formatQuantity(quantity: Float): String =
    if (quantity == quantity.toInt().toFloat()) quantity.toInt().toString()
    else String.format(Locale.US, "%.2f", quantity)

/** درصد با علامت درست: ٪۲۵ یا -٪۲۵ */
private fun formatPercent(percent: Float): String {
    val rounded = String.format(Locale.US, "%.0f", abs(percent))
    return if (percent < 0) "-٪$rounded" else "٪$rounded"
}
