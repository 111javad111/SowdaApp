package com.example.arioonefactor.ui.components.sowda

import androidx.compose.foundation.background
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.QrCodeScanner
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.unit.dp
import com.example.arioonefactor.domain.model.DebtState
import com.example.arioonefactor.ui.theme.sowda.LocalSowdaSurfaces
import com.example.arioonefactor.ui.theme.sowda.SowdaShapes
import com.example.arioonefactor.ui.theme.sowda.neuPressed
import com.example.arioonefactor.ui.theme.sowda.neuPrimaryShadow
import com.example.arioonefactor.ui.theme.sowda.neuRaised
import com.example.arioonefactor.ui.theme.sowda.sowdaPrimaryBrush
import com.example.arioonefactor.utils.toPriceFormat

/** Converts Latin digits/grouping to Persian digits with `٬` separator. */
fun String.toFaDigits(): String {
    val fa = "۰۱۲۳۴۵۶۷۸۹"
    return map { ch ->
        when (ch) {
            in '0'..'9' -> fa[ch.code - '0'.code]
            ',' -> '٬'
            else -> ch
        }
    }.joinToString("")
}

fun Long.toFaPrice(): String = toPriceFormat().toFaDigits()

/** Raised sculpted card (DESIGN.md: borderless slab on the canvas). */
@Composable
fun SowdaCard(
    modifier: Modifier = Modifier,
    shape: Shape = SowdaShapes.Card,
    contentPadding: androidx.compose.foundation.layout.PaddingValues =
        androidx.compose.foundation.layout.PaddingValues(16.dp),
    content: @Composable () -> Unit
) {
    val surfaces = LocalSowdaSurfaces.current
    Box(
        modifier = modifier
            .neuRaised(surfaces, shape)
            .padding(contentPadding)
    ) { content() }
}

/** Primary extruded Sowda-blue action (gradient + blue ambient shadow). */
@Composable
fun SowdaPrimaryButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    icon: ImageVector? = null,
    enabled: Boolean = true,
    loading: Boolean = false,
    height: androidx.compose.ui.unit.Dp = 54.dp
) {
    val surfaces = LocalSowdaSurfaces.current
    val shape = RoundedCornerShape(16.dp)
    Row(
        modifier = modifier
            .height(height)
            .neuPrimaryShadow(surfaces, shape)
            .background(sowdaPrimaryBrush(surfaces), shape)
            .clickable(enabled = enabled && !loading) { onClick() },
        horizontalArrangement = Arrangement.Center,
        verticalAlignment = Alignment.CenterVertically
    ) {
        if (loading) {
            CircularProgressIndicator(color = Color.White, modifier = Modifier.size(22.dp), strokeWidth = 2.5.dp)
        } else {
            if (icon != null) {
                Icon(icon, contentDescription = null, tint = Color.White, modifier = Modifier.size(20.dp))
                Spacer(Modifier.width(8.dp))
            }
            Text(
                text,
                color = Color.White,
                style = MaterialTheme.typography.labelLarge,
                fontWeight = FontWeight.Bold
            )
        }
    }
}

/** Secondary neutral extruded button matched to the canvas. */
@Composable
fun SowdaNeuButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    icon: ImageVector? = null,
    enabled: Boolean = true,
    destructive: Boolean = false,
    height: androidx.compose.ui.unit.Dp = 50.dp
) {
    val surfaces = LocalSowdaSurfaces.current
    val shape = RoundedCornerShape(16.dp)
    val fg = if (destructive) MaterialTheme.colorScheme.error else surfaces.textPrimary
    Row(
        modifier = modifier
            .height(height)
            .neuRaised(surfaces, shape, elevation = 5f)
            .clickable(enabled = enabled) { onClick() },
        horizontalArrangement = Arrangement.Center,
        verticalAlignment = Alignment.CenterVertically
    ) {
        if (icon != null) {
            Icon(icon, contentDescription = null, tint = fg, modifier = Modifier.size(19.dp))
            Spacer(Modifier.width(7.dp))
        }
        Text(text, color = fg, style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.SemiBold)
    }
}

/**
 * Inset-well text field (DESIGN.md: carved channel, no border).
 * Label sits above the well; focus glow is intentionally omitted in favour of
 * the same well (keeps the borderless rule).
 */
@Composable
fun SowdaTextField(
    value: String,
    onValueChange: (String) -> Unit,
    modifier: Modifier = Modifier,
    label: String? = null,
    placeholder: String? = null,
    keyboardType: KeyboardType = KeyboardType.Text,
    leadingIcon: ImageVector? = null,
    trailing: @Composable (() -> Unit)? = null,
    visualTransformation: VisualTransformation = VisualTransformation.None,
    singleLine: Boolean = true,
    minLines: Int = 1,
    isError: Boolean = false
) {
    val surfaces = LocalSowdaSurfaces.current
    val shape = SowdaShapes.Field
    Column(modifier = modifier) {
        if (label != null) {
            Text(
                label,
                style = MaterialTheme.typography.labelMedium,
                color = surfaces.textHelper,
                fontWeight = FontWeight.SemiBold
            )
            Spacer(Modifier.height(6.dp))
        }
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clip(shape)
                .neuPressed(surfaces, shape)
                .padding(horizontal = 14.dp, vertical = 4.dp),
            verticalAlignment = if (singleLine) Alignment.CenterVertically else Alignment.Top
        ) {
            if (leadingIcon != null) {
                Icon(
                    leadingIcon,
                    contentDescription = null,
                    tint = surfaces.textHelper,
                    modifier = Modifier.size(20.dp)
                )
                Spacer(Modifier.width(8.dp))
            }
            BasicTextField(
                value = value,
                onValueChange = onValueChange,
                modifier = Modifier.weight(1f),
                textStyle = MaterialTheme.typography.bodyLarge.copy(color = surfaces.textPrimary),
                keyboardOptions = KeyboardOptions(keyboardType = keyboardType),
                visualTransformation = visualTransformation,
                singleLine = singleLine,
                minLines = minLines,
                cursorBrush = SolidColor(MaterialTheme.colorScheme.primary),
                decorationBox = { inner ->
                    Box {
                        if (value.isEmpty() && placeholder != null) {
                            Text(
                                placeholder,
                                style = MaterialTheme.typography.bodyLarge,
                                color = surfaces.textHelper.copy(alpha = 0.75f)
                            )
                        }
                        inner()
                    }
                }
            )
            if (trailing != null) {
                Spacer(Modifier.width(6.dp))
                trailing()
            }
        }
        if (isError) {
            Spacer(Modifier.height(4.dp))
            Text(
                "این فیلد الزامی است",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.error
            )
        }
    }
}

/** Inset search well with optional scan action (Stitch products/customers). */
@Composable
fun SowdaSearchBar(
    value: String,
    onValueChange: (String) -> Unit,
    placeholder: String,
    modifier: Modifier = Modifier,
    onScanClick: (() -> Unit)? = null
) {
    SowdaTextField(
        value = value,
        onValueChange = onValueChange,
        modifier = modifier,
        placeholder = placeholder,
        leadingIcon = Icons.Filled.Search,
        trailing = onScanClick?.let { click ->
            {
                Icon(
                    Icons.Filled.QrCodeScanner,
                    contentDescription = "بارکدخوان",
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier
                        .size(22.dp)
                        .clickable { click() }
                )
            }
        }
    )
}

/** Filter pill: raised when idle, inset + blue when active (DESIGN.md chips). */
@Composable
fun SowdaChip(
    label: String,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val surfaces = LocalSowdaSurfaces.current
    val shape = SowdaShapes.Pill
    Box(
        modifier = modifier
            .then(
                if (selected) Modifier.neuPressed(surfaces, shape)
                else Modifier.neuRaised(surfaces, shape, elevation = 4f)
            )
            .clip(shape)
            .clickable { onClick() }
            .padding(horizontal = 14.dp, vertical = 8.dp),
        contentAlignment = Alignment.Center
    ) {
        Text(
            label,
            style = MaterialTheme.typography.labelMedium,
            fontWeight = if (selected) FontWeight.Bold else FontWeight.SemiBold,
            color = if (selected) MaterialTheme.colorScheme.primary else surfaces.textHelper
        )
    }
}

/**
 * Ledger status pill (Stitch dashboard_1):
 * بدهکار = error-container, تسویه‌شده = secondary-container, بستانکار = primary-fixed.
 */
@Composable
fun SowdaStatusBadge(balanceToman: Long, modifier: Modifier = Modifier) {
    val state = DebtState.of(balanceToman)
    val (bg, fg, label) = when (state) {
        DebtState.DEBTOR -> Triple(
            MaterialTheme.colorScheme.errorContainer,
            MaterialTheme.colorScheme.onErrorContainer, "بدهکار"
        )
        DebtState.CREDITOR -> Triple(
            MaterialTheme.colorScheme.primaryFixed,
            MaterialTheme.colorScheme.onPrimaryFixed, "بستانکار"
        )
        DebtState.SETTLED -> Triple(
            MaterialTheme.colorScheme.secondaryContainer,
            MaterialTheme.colorScheme.onSecondaryContainer, "تسویه‌شده"
        )
    }
    Box(
        modifier = modifier
            .clip(SowdaShapes.Pill)
            .background(bg)
            .padding(horizontal = 9.dp, vertical = 3.dp),
        contentAlignment = Alignment.Center
    ) {
        Text(label, style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Bold, color = fg)
    }
}

/**
 * Money readout: Persian digits, تومان unit at label size next to the value
 * (DESIGN.md currency typography policy).
 */
@Composable
fun SowdaMoneyText(
    amountToman: Long,
    modifier: Modifier = Modifier,
    big: Boolean = false,
    color: Color? = null,
    unit: String = "تومان"
) {
    val surfaces = LocalSowdaSurfaces.current
    Row(modifier = modifier, verticalAlignment = Alignment.CenterVertically) {
        Text(
            amountToman.toFaPrice(),
            style = if (big) MaterialTheme.typography.displayMedium else MaterialTheme.typography.headlineSmall,
            fontWeight = FontWeight.ExtraBold,
            color = color ?: surfaces.textPrimary
        )
        Spacer(Modifier.width(5.dp))
        Text(unit, style = MaterialTheme.typography.labelMedium, color = surfaces.textHelper)
    }
}

/** Round avatar with the customer's initial (Stitch ledger rows). */
@Composable
fun SowdaAvatar(name: String, modifier: Modifier = Modifier, size: androidx.compose.ui.unit.Dp = 44.dp) {
    val surfaces = LocalSowdaSurfaces.current
    val initial = name.trim().firstOrNull()?.toString() ?: "؟"
    Box(
        modifier = modifier
            .size(size)
            .clip(SowdaShapes.Pill)
            .neuPressed(surfaces, SowdaShapes.Pill),
        contentAlignment = Alignment.Center
    ) {
        Text(
            initial,
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.Bold,
            color = MaterialTheme.colorScheme.primary
        )
    }
}

/** Carved groove divider (no solid lines — DESIGN.md). */
@Composable
fun SowdaDividerGroove(modifier: Modifier = Modifier) {
    val surfaces = LocalSowdaSurfaces.current
    // DESIGN.md groove: 1px carved line — white .8 above, slate .4 below
    // (theme alphas already encoded in the surface colours; scaled here).
    Column(modifier = modifier.fillMaxWidth()) {
        Box(
            Modifier
                .fillMaxWidth()
                .height(1.dp)
                .background(surfaces.raisedTopLeft)
        )
        Box(
            Modifier
                .fillMaxWidth()
                .height(1.dp)
                .background(surfaces.raisedBottomRight.copy(alpha = surfaces.raisedBottomRight.alpha * 0.62f))
        )
    }
}

/** Two-option inset segmented control (e.g. درآمد/هزینه, فروش/مرجوعی). */
@Composable
fun SowdaSegmentedControl(
    options: List<String>,
    selectedIndex: Int,
    onSelect: (Int) -> Unit,
    modifier: Modifier = Modifier
) {
    val surfaces = LocalSowdaSurfaces.current
    Row(
        modifier = modifier
            .clip(SowdaShapes.Card)
            .neuPressed(surfaces, SowdaShapes.Card)
            .padding(4.dp),
        horizontalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        options.forEachIndexed { index, label ->
            val selected = index == selectedIndex
            Box(
                modifier = Modifier
                    .weight(1f)
                    .clip(SowdaShapes.Small)
                    .then(
                        if (selected) Modifier.background(MaterialTheme.colorScheme.primary, SowdaShapes.Small)
                        else Modifier.background(Color.Transparent, SowdaShapes.Small)
                    )
                    .clickable { onSelect(index) }
                    .padding(vertical = 10.dp),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    label,
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = FontWeight.Bold,
                    color = if (selected) Color.White else surfaces.textHelper
                )
            }
        }
    }
}
