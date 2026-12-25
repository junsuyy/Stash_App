package com.stash.app.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.stash.app.ui.theme.StashColors
import com.stash.app.ui.theme.StashRadii

// Uses translucent glass fill + 1.dp hairline border without Android-12-only blur dependencies.
@Composable
fun GlassCard(
    modifier: Modifier = Modifier,
    cornerRadius: Dp = StashRadii.BentoCard,
    containerColor: Color = StashColors.SurfaceGlass,
    borderColor: Color = StashColors.BorderGlass,
    contentPadding: PaddingValues = PaddingValues(16.dp),
    onClick: (() -> Unit)? = null,
    content: @Composable BoxScope.() -> Unit
) {
    val shape = RoundedCornerShape(cornerRadius)
    val baseModifier = modifier
        .clip(shape)
        .background(containerColor, shape)
        .border(BorderStroke(1.dp, borderColor), shape)
        .let { mod ->
            if (onClick != null) {
                mod.clickable(role = Role.Button, onClick = onClick)
            } else {
                mod
            }
        }
        .padding(contentPadding)

    Box(modifier = baseModifier, content = content)
}
