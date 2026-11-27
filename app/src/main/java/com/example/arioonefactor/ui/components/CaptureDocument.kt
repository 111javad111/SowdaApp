package com.example.arioonefactor.ui.components

import androidx.compose.foundation.layout.Box
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.graphics.layer.GraphicsLayer
import androidx.compose.ui.layout.layout
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.Dp

/** Measure the whole document, record it, but do not paint it over the screen or alpha-cull it. */
@Composable
fun CaptureDocument(layer: GraphicsLayer, width: Dp, content: @Composable () -> Unit) {
    val widthPx = with(LocalDensity.current) { width.roundToPx() }
    Box(Modifier.layout { measurable, _ ->
        val child = measurable.measure(Constraints.fixedWidth(widthPx))
        layout(0, 0) { child.place(0, 0) }
    }.drawWithContent {
        layer.record { this@drawWithContent.drawContent() }
    }) { content() }
}
