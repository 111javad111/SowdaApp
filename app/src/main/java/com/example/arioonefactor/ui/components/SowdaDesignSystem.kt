package com.example.arioonefactor.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.Alignment
import androidx.compose.ui.composed
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.draw.dropShadow
import androidx.compose.ui.platform.LocalGraphicsContext
import androidx.compose.ui.graphics.shadow.Shadow
import androidx.compose.ui.unit.DpOffset
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.*
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.withTransform
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.DialogProperties

/** Sculpted Ledger tokens from the user-provided Stitch export.
 * Real cached blur shadows, not a stroke masquerading as relief. Insets render on
 * the inside of the shape; raised surfaces cast paired highlights and shadows.
 */
fun Modifier.sowdaRelief(shape: Shape = RoundedCornerShape(16.dp), inset: Boolean = false, compact: Boolean = false): Modifier = composed {
    val dark = MaterialTheme.colorScheme.surface.luminance() < .5f
    val highlight = if (dark) Color(0xFF435065).copy(alpha = .26f) else Color.White.copy(alpha = .9f)
    val shade = if (dark) Color.Black.copy(alpha = .65f) else Color(0xFFB8C4D9).copy(alpha = .7f)
    if (inset) {
        // Modifier.innerShadow paints BEFORE its children in this Compose version.
        // Drawing cached painters AFTER content keeps opaque field/card fills from hiding the wells.
        val context = LocalGraphicsContext.current.shadowContext
        val shadowPainter = remember(context, shape, shade) {
            context.createInnerShadowPainter(shape, Shadow(radius = 7.dp, color = shade, offset = DpOffset(3.dp, 3.dp)))
        }
        val lightPainter = remember(context, shape, highlight) {
            context.createInnerShadowPainter(shape, Shadow(radius = 7.dp, color = highlight, offset = DpOffset((-3).dp, (-3).dp)))
        }
        this.drawWithCache {
            onDrawWithContent {
                drawContent()
                with(shadowPainter) { draw(size) }
                with(lightPainter) { draw(size) }
            }
        }
    } else {
        this.dropShadow(shape, Shadow(radius = if (compact) 5.dp else 10.dp, color = shade, offset = DpOffset(if (compact) 2.dp else 5.dp, if (compact) 2.dp else 5.dp)))
            .dropShadow(shape, Shadow(radius = if (compact) 5.dp else 10.dp, color = highlight, offset = DpOffset(if (compact) (-2).dp else (-5).dp, if (compact) (-2).dp else (-5).dp)))
    }
}

@Composable
fun SowdaCard(
    modifier: Modifier = Modifier,
    shape: Shape = MaterialTheme.shapes.large,
    colors: CardColors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
    @Suppress("UNUSED_PARAMETER") elevation: CardElevation = CardDefaults.cardElevation(),
    border: BorderStroke? = null,
    onClick: (() -> Unit)? = null,
    content: @Composable ColumnScope.() -> Unit
) {
    val source = remember { MutableInteractionSource() }
    val pressed by source.collectIsPressedAsState()
    val m = modifier.sowdaRelief(shape, inset = pressed)
    if (onClick == null) {
        Card(m, shape, colors, CardDefaults.cardElevation(0.dp), null, content)
    } else {
        Card(onClick = onClick, modifier = m, shape = shape, colors = colors,
            elevation = CardDefaults.cardElevation(0.dp, pressedElevation = 0.dp),
            border = null, interactionSource = source, content = content)
    }
}

@Composable
fun SowdaSurface(
    modifier: Modifier = Modifier,
    shape: Shape = RectangleShape,
    color: Color = MaterialTheme.colorScheme.surface,
    contentColor: Color = contentColorFor(color),
    @Suppress("UNUSED_PARAMETER") tonalElevation: Dp = 0.dp,
    @Suppress("UNUSED_PARAMETER") shadowElevation: Dp = 0.dp,
    border: BorderStroke? = null,
    onClick: (() -> Unit)? = null,
    content: @Composable () -> Unit
) {
    val source = remember { MutableInteractionSource() }
    val pressed by source.collectIsPressedAsState()
    val m = if (shape == RectangleShape) modifier else modifier.sowdaRelief(shape, pressed)
    if (onClick == null) Surface(m, shape, if (color.alpha == 0f) MaterialTheme.colorScheme.surface else color, contentColor, 0.dp, 0.dp, null, content)
    else Surface(onClick = onClick, modifier = m, shape = shape, color = if (color.alpha == 0f) MaterialTheme.colorScheme.surface else color,
        contentColor = contentColor, tonalElevation = 0.dp, shadowElevation = 0.dp,
        border = null, interactionSource = source, content = content)
}

@Composable
fun SowdaButton(
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    shape: Shape = MaterialTheme.shapes.medium,
    colors: ButtonColors = ButtonDefaults.buttonColors(),
    contentPadding: PaddingValues = PaddingValues(horizontal = 20.dp, vertical = 12.dp),
    content: @Composable RowScope.() -> Unit
) {
    val source = remember { MutableInteractionSource() }
    val pressed by source.collectIsPressedAsState()
    Button(onClick, modifier.heightIn(min = 52.dp).sowdaRelief(shape, pressed || !enabled),
        enabled = enabled, shape = shape, colors = colors, elevation = ButtonDefaults.buttonElevation(0.dp, 0.dp, 0.dp, 0.dp, 0.dp),
        contentPadding = contentPadding, interactionSource = source, content = content)
}

@Composable
fun SowdaOutlinedButton(
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    shape: Shape = MaterialTheme.shapes.medium,
    contentPadding: PaddingValues = PaddingValues(horizontal = 18.dp, vertical = 12.dp),
    content: @Composable RowScope.() -> Unit
) {
    val source = remember { MutableInteractionSource() }
    val pressed by source.collectIsPressedAsState()
    OutlinedButton(onClick, modifier.heightIn(min = 48.dp).sowdaRelief(shape, pressed || !enabled), enabled,
        shape = shape, colors = ButtonDefaults.outlinedButtonColors(containerColor = MaterialTheme.colorScheme.surface),
        border = null,
        contentPadding = contentPadding, interactionSource = source, content = content)
}

@Composable
fun SowdaTextButton(onClick: () -> Unit, modifier: Modifier = Modifier, enabled: Boolean = true,
    content: @Composable RowScope.() -> Unit) {
    val source = remember { MutableInteractionSource() }
    val pressed by source.collectIsPressedAsState()
    TextButton(onClick, modifier.heightIn(min = 48.dp).sowdaRelief(MaterialTheme.shapes.small, inset = pressed, compact = true),
        enabled, shape = MaterialTheme.shapes.small,
        colors = ButtonDefaults.textButtonColors(containerColor = MaterialTheme.colorScheme.surface),
        interactionSource = source, content = content)
}

@Composable
fun SowdaIconButton(onClick: () -> Unit, modifier: Modifier = Modifier, enabled: Boolean = true,
    content: @Composable () -> Unit) {
    val source = remember { MutableInteractionSource() }
    val pressed by source.collectIsPressedAsState()
    IconButton(onClick, modifier.sizeIn(minWidth = 48.dp, minHeight = 48.dp).sowdaRelief(CircleShape, pressed || !enabled),
        enabled, colors = IconButtonDefaults.iconButtonColors(containerColor = MaterialTheme.colorScheme.surface),
        interactionSource = source, content = content)
}

@Composable
fun SowdaOutlinedTextField(
    value: String,
    onValueChange: (String) -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    readOnly: Boolean = false,
    textStyle: TextStyle = LocalTextStyle.current,
    label: @Composable (() -> Unit)? = null,
    placeholder: @Composable (() -> Unit)? = null,
    leadingIcon: @Composable (() -> Unit)? = null,
    trailingIcon: @Composable (() -> Unit)? = null,
    suffix: @Composable (() -> Unit)? = null,
    supportingText: @Composable (() -> Unit)? = null,
    isError: Boolean = false,
    visualTransformation: VisualTransformation = VisualTransformation.None,
    keyboardOptions: KeyboardOptions = KeyboardOptions.Default,
    keyboardActions: KeyboardActions = KeyboardActions.Default,
    singleLine: Boolean = false,
    maxLines: Int = if (singleLine) 1 else Int.MAX_VALUE,
    minLines: Int = 1,
    shape: Shape = MaterialTheme.shapes.medium,
    colors: TextFieldColors = sowdaFieldColors()
) {
    Column(modifier = modifier, verticalArrangement = Arrangement.spacedBy(6.dp)) {
        if (label != null) ProvideTextStyle(MaterialTheme.typography.labelLarge) { label() }
        OutlinedTextField(value, onValueChange, Modifier.fillMaxWidth().sowdaRelief(shape, inset = true),
            enabled, readOnly, textStyle, label = null, placeholder = placeholder,
            leadingIcon = leadingIcon, trailingIcon = trailingIcon,
            suffix = suffix, supportingText = null, isError = isError,
            visualTransformation = visualTransformation, keyboardOptions = keyboardOptions,
            keyboardActions = keyboardActions, singleLine = singleLine, maxLines = maxLines,
            minLines = minLines, shape = shape, colors = sowdaFieldColors())
        if (supportingText != null) ProvideTextStyle(MaterialTheme.typography.bodySmall) { supportingText() }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SowdaTopAppBar(
    title: @Composable () -> Unit,
    modifier: Modifier = Modifier,
    navigationIcon: @Composable () -> Unit = {},
    actions: @Composable RowScope.() -> Unit = {},
    windowInsets: WindowInsets = TopAppBarDefaults.windowInsets,
    @Suppress("UNUSED_PARAMETER") colors: TopAppBarColors = TopAppBarDefaults.topAppBarColors()
) {
    Row(modifier.fillMaxWidth().windowInsetsPadding(windowInsets)
        .heightIn(min = 76.dp).padding(horizontal = 16.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
        navigationIcon()
        Column(Modifier.weight(1f)) { ProvideTextStyle(MaterialTheme.typography.titleLarge) { title() } }
        Row(verticalAlignment = Alignment.CenterVertically, content = actions)
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SowdaCenterAlignedTopAppBar(
    title: @Composable () -> Unit,
    modifier: Modifier = Modifier,
    navigationIcon: @Composable () -> Unit = {},
    actions: @Composable RowScope.() -> Unit = {},
    @Suppress("UNUSED_PARAMETER") colors: TopAppBarColors = TopAppBarDefaults.topAppBarColors()
) {
    Row(modifier.fillMaxWidth().statusBarsPadding().heightIn(min = 76.dp)
        .padding(horizontal = 16.dp, vertical = 10.dp), verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp)) {
        navigationIcon()
        Box(Modifier.weight(1f), contentAlignment = Alignment.Center) {
            ProvideTextStyle(MaterialTheme.typography.titleLarge) { title() }
        }
        Row(verticalAlignment = Alignment.CenterVertically, content = actions)
    }
}

@Composable
fun SowdaAlertDialog(
    onDismissRequest: () -> Unit,
    confirmButton: @Composable () -> Unit,
    modifier: Modifier = Modifier,
    dismissButton: @Composable (() -> Unit)? = null,
    title: @Composable (() -> Unit)? = null,
    text: @Composable (() -> Unit)? = null,
    containerColor: Color = MaterialTheme.colorScheme.surface
) {
    AlertDialog(onDismissRequest, confirmButton, modifier.sowdaRelief(MaterialTheme.shapes.extraLarge),
        dismissButton = dismissButton, title = title, text = text,
        shape = MaterialTheme.shapes.extraLarge, containerColor = containerColor,
        tonalElevation = 0.dp)
}

@Composable
fun SowdaFloatingActionButton(
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    shape: Shape = MaterialTheme.shapes.large,
    containerColor: Color = MaterialTheme.colorScheme.primary,
    contentColor: Color = MaterialTheme.colorScheme.onPrimary,
    content: @Composable () -> Unit
) {
    FloatingActionButton(onClick, modifier.sowdaRelief(shape), shape, containerColor, contentColor,
        elevation = FloatingActionButtonDefaults.elevation(0.dp, 0.dp, 0.dp, 0.dp), content = content)
}

@Composable
fun SowdaExtendedFloatingActionButton(
    text: @Composable () -> Unit,
    icon: @Composable () -> Unit,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    shape: Shape = MaterialTheme.shapes.large,
    containerColor: Color = MaterialTheme.colorScheme.primary,
    contentColor: Color = MaterialTheme.colorScheme.onPrimary
) {
    ExtendedFloatingActionButton(text, icon, onClick, modifier.heightIn(min = 56.dp).sowdaRelief(shape),
        shape = shape, containerColor = containerColor, contentColor = contentColor,
        elevation = FloatingActionButtonDefaults.elevation(0.dp, 0.dp, 0.dp, 0.dp))
}

@Composable
fun SowdaFilterChip(
    selected: Boolean,
    onClick: () -> Unit,
    label: @Composable () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    colors: SelectableChipColors = sowdaChipColors()
) {
    FilterChip(selected, onClick, label, modifier.heightIn(min = 48.dp).sowdaRelief(RoundedCornerShape(50), selected),
        enabled, shape = RoundedCornerShape(50), colors = colors, border = null)
}
