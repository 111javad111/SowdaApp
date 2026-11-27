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
import androidx.compose.ui.composed
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.*
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.withTransform
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.DialogProperties

/** Shared by EVERY screen, including the utility dialogs. No bitmaps, blur passes or new hues.
 * Light comes from the upper left; pressed/inset controls reverse the edge lighting.
 * Material components retain their ripple, focus, disabled states and accessibility semantics.
 */
fun Modifier.sowdaRelief(shape: Shape = RoundedCornerShape(20.dp), inset: Boolean = false): Modifier = composed {
    val c = MaterialTheme.colorScheme
    val dark = c.surface.luminance() < .5f
    val light = if (dark) lerp(c.surface, c.onSurface, .12f) else c.surface
    // On dark themes onSurface is LIGHT ink, never a valid drop-shadow color.
    // Derive a darker shade of the existing background instead of adding a hue.
    val shadow = if (dark) Color(c.background.red * .35f, c.background.green * .35f, c.background.blue * .35f) else c.onSurface
    val shade = shadow.copy(alpha = if (dark) .45f else .10f)
    drawWithCache {
        val outline = shape.createOutline(size, layoutDirection, this)
        val edge = Brush.linearGradient(
            if (inset) listOf(shade, light) else listOf(light, shade),
            Offset.Zero, Offset(size.width, size.height)
        )
        val stroke = Stroke(1.dp.toPx())
        val step = 1.dp.toPx()
        onDrawWithContent {
            if (!inset) {
                // Three translucent offsets give soft relief without an offscreen blur layer.
                for (i in 3 downTo 1) {
                    withTransform({ translate(step * i, step * i) }) {
                        drawOutline(outline, shadow.copy(alpha = if (dark) .14f else .025f))
                    }
                    withTransform({ translate(-step * i, -step * i) }) {
                        drawOutline(outline, light.copy(alpha = .16f))
                    }
                }
            }
            drawContent()
            drawOutline(outline, brush = edge, style = stroke)
        }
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
        Card(m, shape, colors, CardDefaults.cardElevation(0.dp), border, content)
    } else {
        Card(onClick = onClick, modifier = m, shape = shape, colors = colors,
            elevation = CardDefaults.cardElevation(0.dp, pressedElevation = 0.dp),
            border = border, interactionSource = source, content = content)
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
    val m = if (shape == RectangleShape || color.alpha == 0f) modifier else modifier.sowdaRelief(shape, pressed)
    if (onClick == null) Surface(m, shape, color, contentColor, 0.dp, 0.dp, border, content)
    else Surface(onClick = onClick, modifier = m, shape = shape, color = color,
        contentColor = contentColor, tonalElevation = 0.dp, shadowElevation = 0.dp,
        border = border, interactionSource = source, content = content)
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
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = .28f)),
        contentPadding = contentPadding, interactionSource = source, content = content)
}

@Composable
fun SowdaTextButton(onClick: () -> Unit, modifier: Modifier = Modifier, enabled: Boolean = true,
    content: @Composable RowScope.() -> Unit) {
    TextButton(onClick, modifier.heightIn(min = 48.dp), enabled, shape = MaterialTheme.shapes.small, content = content)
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
    OutlinedTextField(value, onValueChange, modifier.sowdaRelief(shape, inset = true),
        enabled, readOnly, textStyle, label, placeholder, leadingIcon, trailingIcon,
        suffix = suffix, supportingText = supportingText, isError = isError,
        visualTransformation = visualTransformation, keyboardOptions = keyboardOptions,
        keyboardActions = keyboardActions, singleLine = singleLine, maxLines = maxLines,
        minLines = minLines, shape = shape, colors = colors)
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
    TopAppBar(title, modifier.padding(horizontal = 6.dp), navigationIcon, actions,
        windowInsets = windowInsets, colors = TopAppBarDefaults.topAppBarColors(
            containerColor = MaterialTheme.colorScheme.background,
            titleContentColor = MaterialTheme.colorScheme.onSurface,
            navigationIconContentColor = MaterialTheme.colorScheme.primary,
            actionIconContentColor = MaterialTheme.colorScheme.primary))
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
    CenterAlignedTopAppBar(title, modifier.padding(horizontal = 6.dp), navigationIcon, actions,
        colors = TopAppBarDefaults.centerAlignedTopAppBarColors(containerColor = MaterialTheme.colorScheme.background,
            titleContentColor = MaterialTheme.colorScheme.onSurface,
            navigationIconContentColor = MaterialTheme.colorScheme.primary,
            actionIconContentColor = MaterialTheme.colorScheme.primary))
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
    FilterChip(selected, onClick, label, modifier.heightIn(min = 48.dp).sowdaRelief(MaterialTheme.shapes.small, selected),
        enabled, shape = MaterialTheme.shapes.small, colors = colors)
}
