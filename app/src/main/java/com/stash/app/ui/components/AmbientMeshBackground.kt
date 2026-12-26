package com.stash.app.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import com.stash.app.ui.theme.StashColors

@Composable
fun AmbientMeshBackground(
    modifier: Modifier = Modifier,
    content: @Composable BoxScope.() -> Unit
) {
    val canvasColor = StashColors.Canvas
    val skyColor = StashColors.AmbientSky
    val tealColor = StashColors.AmbientTeal
    val cobaltColor = StashColors.AmbientCobalt

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(canvasColor)
            // Cache gradient brushes per layout size so scroll/sheet frames do not reallocate.
            .drawWithCache {
                val meshHeight = size.height * 0.45f
                val meshSize = Size(size.width, meshHeight)
                val skyBrush = Brush.radialGradient(
                    colors = listOf(skyColor, Color.Transparent),
                    center = Offset(size.width * 0.15f, size.height * 0.06f),
                    radius = (size.width * 0.78f).coerceAtLeast(1f)
                )
                val tealBrush = Brush.radialGradient(
                    colors = listOf(tealColor, Color.Transparent),
                    center = Offset(size.width * 0.55f, size.height * 0.10f),
                    radius = (size.width * 0.70f).coerceAtLeast(1f)
                )
                val cobaltBrush = Brush.radialGradient(
                    colors = listOf(cobaltColor, Color.Transparent),
                    center = Offset(size.width * 0.88f, size.height * 0.05f),
                    radius = (size.width * 0.72f).coerceAtLeast(1f)
                )
                val fadeBrush = Brush.verticalGradient(
                    colors = listOf(Color.Transparent, canvasColor),
                    startY = meshHeight * 0.55f,
                    endY = meshHeight.coerceAtLeast(1f)
                )
                onDrawBehind {
                    drawRect(brush = skyBrush, size = meshSize)
                    drawRect(brush = tealBrush, size = meshSize)
                    drawRect(brush = cobaltBrush, size = meshSize)
                    drawRect(brush = fadeBrush, size = meshSize)
                }
            },
        content = content
    )
}
