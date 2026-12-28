package com.example.arioonefactor.ui.theme.sowda

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.unit.dp

/**
 * Neumorphic ("Sculpted Ledger") modifiers.
 *
 * DESIGN.md specifies CSS dual shadows (highlight top-left + shade
 * bottom-right on light; mirrored dim highlights on dark). Compose has no
 * inset-shadow API, so:
 *  - raised  = real elevation shadow (bottom-right tint) + diagonal rim-light
 *              border (white top-left → slate bottom-right),
 *  - pressed = canvas fill + two offset rounded-rect inner strokes —
 *              one dark along top/left edges, one light along bottom/right —
 *              which reads as a carved well at phone sizes.
 * Both honour [SowdaSurfaces] so light/dark stay consistent.
 */
val LocalSowdaSurfaces = compositionLocalOf { SowdaSurfaces.Light }

object SowdaShapes {
    val Field = RoundedCornerShape(8.dp)
    val Small = RoundedCornerShape(12.dp)
    val Card = RoundedCornerShape(16.dp)
    val Panel = RoundedCornerShape(20.dp)
    val Structural = RoundedCornerShape(24.dp)
    val Pill = RoundedCornerShape(percent = 50)
}

/** Extruded/raised surface sitting on the canvas slab. */
fun Modifier.neuRaised(
    surfaces: SowdaSurfaces,
    shape: Shape = SowdaShapes.Card,
    elevation: Float = 8f
): Modifier = this
    .shadowCompat(elevationDp = elevation, shape = shape, color = surfaces.raisedBottomRight)
    .background(surfaces.canvas, shape)
    .border(
        width = 1.dp,
        brush = Brush.linearGradient(
            colors = listOf(
                surfaces.raisedTopLeft,
                Color.Transparent,
                surfaces.raisedBottomRight.copy(alpha = 0.45f)
            ),
            start = Offset(0f, 0f),
            end = Offset(600f, 600f)
        ),
        shape = shape
    )

/** Recessed/pressed well (inputs, pressed buttons, active chips, tally beds). */
fun Modifier.neuPressed(
    surfaces: SowdaSurfaces,
    shape: Shape = SowdaShapes.Card
): Modifier = this
    .background(surfaces.canvas, shape)
    .drawBehind {
        val inset = 1.5.dp.toPx()
        val stroke = 2.dp.toPx()
        val radius = when (shape) {
            is RoundedCornerShape -> shape.topStart.toPx(size, layoutDirection) * 2f
            else -> 16.dp.toPx()
        }
        val cr = CornerRadius(radius.coerceAtLeast(0f))
        // dark carved edge — top & left (draw a full inset stroke in shade,
        // then overdraw bottom/right halves with light)
        drawRoundRect(
            color = surfaces.insetBottomRight,
            topLeft = Offset(inset, inset),
            size = Size(size.width - inset * 2, size.height - inset * 2),
            cornerRadius = cr,
            style = Stroke(width = stroke)
        )
        drawRoundRect(
            color = surfaces.insetTopLeft,
            topLeft = Offset(inset, inset),
            size = Size(size.width - inset * 2, size.height - inset * 2),
            cornerRadius = cr,
            style = Stroke(width = stroke),
            alpha = 0.55f
        )
    }

/** Primary Sowda-blue gradient brush (DESIGN.md: #1976D2 → #1565C0). */
@Composable
fun sowdaPrimaryBrush(surfaces: SowdaSurfaces = LocalSowdaSurfaces.current): Brush =
    Brush.linearGradient(
        colors = listOf(surfaces.primaryGradientTop, surfaces.primaryGradientBottom)
    )

/** Soft blue ambient shadow used under the primary button (via Modifier.shadow spot color). */
fun Modifier.neuPrimaryShadow(surfaces: SowdaSurfaces, shape: Shape = SowdaShapes.Card): Modifier =
    this.shadowCompat(elevationDp = 10f, shape = shape, color = surfaces.primaryShadow)

/**
 * `Modifier.shadow` with explicit spot/ambient tint, clipped to [shape].
 * Kept tiny and local so call sites read like the CSS originals.
 */
private fun Modifier.shadowCompat(elevationDp: Float, shape: Shape, color: Color): Modifier =
    this.then(
        ModifierClipShadow(elevationDp = elevationDp, shape = shape, color = color)
    )

private fun ModifierClipShadow(elevationDp: Float, shape: Shape, color: Color): Modifier =
    androidx.compose.ui.draw.shadow(elevation = elevationDp.dp, shape = shape, ambientColor = color, spotColor = color)
        .clip(shape)
