package com.stash.app.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import com.stash.app.ui.theme.StashColors

@Composable
fun AmbientMeshBackground(
    modifier: Modifier = Modifier,
    content: @Composable BoxScope.() -> Unit
) {
    Box(
        modifier = modifier
            .fillMaxSize()
            .background(StashColors.Canvas)
            .drawBehind {
                val meshHeight = size.height * 0.45f
                drawRect(
                    brush = Brush.radialGradient(
                        colors = listOf(StashColors.AmbientSky, Color.Transparent),
                        center = Offset(size.width * 0.15f, size.height * 0.06f),
                        radius = size.width * 0.78f
                    ),
                    size = size.copy(height = meshHeight)
                )
                drawRect(
                    brush = Brush.radialGradient(
                        colors = listOf(StashColors.AmbientTeal, Color.Transparent),
                        center = Offset(size.width * 0.55f, size.height * 0.10f),
                        radius = size.width * 0.70f
                    ),
                    size = size.copy(height = meshHeight)
                )
                drawRect(
                    brush = Brush.radialGradient(
                        colors = listOf(StashColors.AmbientCobalt, Color.Transparent),
                        center = Offset(size.width * 0.88f, size.height * 0.05f),
                        radius = size.width * 0.72f
                    ),
                    size = size.copy(height = meshHeight)
                )
                drawRect(
                    brush = Brush.verticalGradient(
                        colors = listOf(Color.Transparent, StashColors.Canvas),
                        startY = meshHeight * 0.55f,
                        endY = meshHeight
                    ),
                    size = size.copy(height = meshHeight)
                )
            },
        content = content
    )
}
