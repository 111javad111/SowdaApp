package com.example.arioonefactor.ui.theme.sowda

import android.graphics.BlurMaskFilter
import android.graphics.LinearGradient
import android.graphics.Paint
import android.graphics.Path as AndroidPath
import android.graphics.RectF
import android.graphics.Shader
import androidx.compose.foundation.background
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.geometry.CornerSize
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp

/**
 * Neumorphic ("Sculpted Ledger") modifiers — faithful port of the Stitch
 * CSS box-shadow system (see docs/STITCH_FIDELITY.md for the extracted
 * values). DESIGN.md rule: NO solid borders anywhere; depth comes purely
 * from a consistent 135° light source casting dual shadows:
 *
 *  - Extruded (raised):  `-6px -6px 14px rgba(255,255,255,.85)`,
 *    `6px 6px 14px rgba(184,196,217,.65)` on light canvas.
 *  - Inset wells:        `inset -4px -4px 8px rgba(255,255,255,.85)`,
 *    `inset 4px 4px 8px rgba(184,196,217,.65)`.
 *  - Dark canvas: highlight `rgba(255,255,255,.05-.08)`, shade
 *    `rgba(0,0,0,.70-.85)`; inset wells use softer white .25-.4 / black .3.
 *
 * Implementation: real dual soft shadows via blurred native-canvas fills
 * (raised) and gradient-faded blurred inner strokes (pressed), instead of
 * the previous Material-elevation + 1dp gradient border approximation —
 * DESIGN.md explicitly forbids borders ("Absence of Borders").
 *
 * [elevation] is a continuous knob mapped to the CSS presets:
 * offset ≈ cssBlur×0.42, cssBlur ≈ 4dp + elevation×0.75, i.e.
 * elevation 3 → (−2.6, 6) xs · 5 → (−3.3, 8) small ·
 * 8 → (−4.2, 10) medium · 14 → (−6, 14) large cards.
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

/** Shadow colour pair for the current theme, straight from DESIGN.md. */
private data class NeuColors(val highlight: Color, val shade: Color)

private fun neuColors(surfaces: SowdaSurfaces, pressed: Boolean): NeuColors {
    val dark = surfaces.canvas == SowdaColors.CanvasDark
    return if (dark) {
        // DESIGN.md dark equivalency; inset wells softer (Stitch HTML dark
        // insets: white .25-.4 / black .25-.35), raised shade deep .8.
        if (pressed) NeuColors(
            highlight = Color.White.copy(alpha = 0.30f),
            shade = Color.Black.copy(alpha = 0.32f)
        ) else NeuColors(
            highlight = Color.White.copy(alpha = 0.07f),
            shade = Color.Black.copy(alpha = 0.80f)
        )
    } else {
        // Light: white .85 top-left, #B8C4D9 .65 bottom-right (both states).
        NeuColors(
            highlight = surfaces.raisedTopLeft,
            shade = surfaces.raisedBottomRight
        )
    }
}

/** Android path for [shape] at this draw size. */
private fun DrawScope.shapePath(shape: Shape): AndroidPath {
    val path = AndroidPath()
    if (shape is RoundedCornerShape) {
        // CornerSize encoding: absolute dp values are stored >= 0 (dp value),
        // percent values are stored negative (-percent). Convert manually —
        // this avoids depending on internal helpers across Compose versions.
        fun CornerSize.cornerPx(): Float =
            if (x >= 0f) x * density
            else -x / 100f * minOf(size.width, size.height)
        val rtl = layoutDirection == LayoutDirection.Rtl
        val tl = (if (!rtl) shape.topStart else shape.topEnd).cornerPx()
        val tr = (if (!rtl) shape.topEnd else shape.topStart).cornerPx()
        val br = (if (!rtl) shape.bottomEnd else shape.bottomStart).cornerPx()
        val bl = (if (!rtl) shape.bottomStart else shape.bottomEnd).cornerPx()
        path.addRoundRect(
            RectF(0f, 0f, size.width, size.height),
            floatArrayOf(tl, tl, tr, tr, br, br, bl, bl),
            AndroidPath.Direction.CW
        )
    } else {
        // CircleShape and any other shape: ellipse approximation.
        path.addOval(0f, 0f, size.width, size.height, AndroidPath.Direction.CW)
    }
    return path
}

/**
 * Draws the dual CSS shadows of a filled [path]: blurred highlight fill
 * offset top-left, blurred shade fill offset bottom-right. The element's
 * own fill (drawn later by the next modifier in the chain) covers the
 * centres, leaving only the soft halos — exactly like CSS box-shadow.
 */
private fun DrawScope.drawDualShadow(path: AndroidPath, colors: NeuColors, offsetPx: Float, blurPx: Float) {
    val maskRadius = (blurPx * 0.55f).coerceAtLeast(0.5f)
    val shadePaint = Paint().apply {
        isAntiAlias = true
        style = Paint.Style.FILL
        color = colors.shade.toArgb()
        maskFilter = BlurMaskFilter(maskRadius, BlurMaskFilter.Blur.NORMAL)
    }
    val lightPaint = Paint().apply {
        isAntiAlias = true
        style = Paint.Style.FILL
        color = colors.highlight.toArgb()
        maskFilter = BlurMaskFilter(maskRadius, BlurMaskFilter.Blur.NORMAL)
    }
    with(drawContext.canvas.nativeCanvas) {
        save()
        translate(offsetPx, offsetPx) // shade → bottom-right
        drawPath(path, shadePaint)
        restore()
        save()
        translate(-offsetPx, -offsetPx) // highlight → top-left
        drawPath(path, lightPaint)
        restore()
    }
}

/** Extruded/raised surface sitting on the canvas slab (CSS dual shadow). */
fun Modifier.neuRaised(
    surfaces: SowdaSurfaces,
    shape: Shape = SowdaShapes.Card,
    elevation: Float = 8f
): Modifier = this
    .drawBehind {
        val cssBlurDp = 4f + elevation * 0.75f
        val offsetPx = (cssBlurDp * 0.42f).dp.toPx()
        val blurPx = cssBlurDp.dp.toPx()
        drawDualShadow(shapePath(shape), neuColors(surfaces, pressed = false), offsetPx, blurPx)
    }
    .background(surfaces.canvas, shape)

/**
 * Recessed/pressed well (inputs, pressed buttons, active chips, tally beds).
 * True inner shadows: blurred gradient-faded strokes clipped inside the
 * shape — shade along the top/left inner edges, highlight along the
 * bottom/right inner edges (CSS `inset` shadows).
 */
fun Modifier.neuPressed(
    surfaces: SowdaSurfaces,
    shape: Shape = SowdaShapes.Card,
    elevation: Float = 6f
): Modifier = this
    .background(surfaces.canvas, shape)
    .drawWithContent {
        drawContent()
        val colors = neuColors(surfaces, pressed = true)
        val cssBlurDp = elevation * 1.05f
        val blurPx = cssBlurDp.dp.toPx()
        val innerStrokeWidth = (cssBlurDp * 1.5f).dp.toPx()
        val path = shapePath(shape)
        val w = size.width
        val h = size.height
        with(drawContext.canvas.nativeCanvas) {
            save()
            clipPath(path)
            // Shade: inner top + left edges, fading diagonally (CSS inset 3px 3px).
            val shadePaint = Paint().apply {
                isAntiAlias = true
                style = Paint.Style.STROKE
                strokeWidth = innerStrokeWidth
                maskFilter = BlurMaskFilter(blurPx * 0.5f, BlurMaskFilter.Blur.NORMAL)
                shader = LinearGradient(
                    0f, 0f, w * 0.78f, h * 0.78f,
                    colors.shade.toArgb(), android.graphics.Color.TRANSPARENT,
                    Shader.TileMode.CLAMP
                )
            }
            drawPath(path, shadePaint)
            // Highlight: inner bottom + right edges, fading diagonally.
            val lightPaint = Paint().apply {
                isAntiAlias = true
                style = Paint.Style.STROKE
                strokeWidth = innerStrokeWidth
                maskFilter = BlurMaskFilter(blurPx * 0.5f, BlurMaskFilter.Blur.NORMAL)
                shader = LinearGradient(
                    w, h, w * 0.22f, h * 0.22f,
                    colors.highlight.toArgb(), android.graphics.Color.TRANSPARENT,
                    Shader.TileMode.CLAMP
                )
            }
            drawPath(path, lightPaint)
            restore()
        }
    }

/** Primary Sowda-blue gradient brush (DESIGN.md: #1976D2 → #1565C0). */
@Composable
fun sowdaPrimaryBrush(surfaces: SowdaSurfaces = LocalSowdaSurfaces.current): Brush =
    Brush.linearGradient(
        colors = listOf(surfaces.primaryGradientTop, surfaces.primaryGradientBottom)
    )

/**
 * Ambient blue shadow under the primary button — Stitch CSS:
 * `-4px -4px 10px rgba(255,255,255,.8), 4px 4px 14px rgba(21,101,192,.65)`
 * (blue ambient lower-left in the RTL paradigm = bottom-right offset here),
 * plus a faint white rim highlight on the top-left.
 */
fun Modifier.neuPrimaryShadow(surfaces: SowdaSurfaces, shape: Shape = SowdaShapes.Card): Modifier =
    this.drawBehind {
        val colors = NeuColors(
            highlight = Color.White.copy(alpha = if (surfaces.canvas == SowdaColors.CanvasDark) 0.10f else 0.80f),
            shade = surfaces.primaryShadow.copy(alpha = if (surfaces.canvas == SowdaColors.CanvasDark) 0.60f else 0.55f)
        )
        drawDualShadow(
            path = shapePath(shape),
            colors = colors,
            offsetPx = 4f.dp.toPx(),
            blurPx = 13f.dp.toPx()
        )
    }
