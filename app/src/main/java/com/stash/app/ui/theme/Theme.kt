package com.stash.app.ui.theme

import android.app.Activity
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.SideEffect
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalView
import androidx.core.view.WindowCompat

// Stash enforces Porcelain Light + Electric Cobalt without Material You overrides.
private val StashLightColorScheme = lightColorScheme(
    primary = StashColors.AccentPrimary,
    onPrimary = Color.White,
    primaryContainer = StashColors.AccentSoftBg,
    onPrimaryContainer = StashColors.AccentPrimary,
    secondary = StashColors.FabObsidian,
    onSecondary = Color.White,
    background = StashColors.Canvas,
    onBackground = StashColors.TextPrimary,
    surface = StashColors.SurfaceSolid,
    onSurface = StashColors.TextPrimary,
    surfaceVariant = StashColors.SurfaceMuted,
    onSurfaceVariant = StashColors.TextSecondaryOnAmbient,
    outline = StashColors.BorderSubtle,
    error = StashColors.StatusOverdue,
    onError = Color.White
)

@Composable
fun StashTheme(content: @Composable () -> Unit) {
    val view = LocalView.current
    if (!view.isInEditMode) {
        SideEffect {
            val window = (view.context as? Activity)?.window ?: return@SideEffect
            WindowCompat.getInsetsController(window, view).apply {
                isAppearanceLightStatusBars = true
                isAppearanceLightNavigationBars = true
            }
        }
    }

    MaterialTheme(
        colorScheme = StashLightColorScheme,
        typography = StashTypography,
        content = content
    )
}
