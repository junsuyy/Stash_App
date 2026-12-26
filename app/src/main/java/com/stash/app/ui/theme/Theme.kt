package com.stash.app.ui.theme

import android.app.Activity
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.SideEffect
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalView
import androidx.core.view.WindowCompat
import com.stash.app.data.prefs.AppLanguage
import com.stash.app.data.prefs.AppThemeMode

private val StashLightColorScheme = lightColorScheme(
    primary = StashLightPalette.accentPrimary,
    onPrimary = Color.White,
    primaryContainer = StashLightPalette.accentSoftBg,
    onPrimaryContainer = StashLightPalette.accentPrimary,
    secondary = StashLightPalette.fabContainer,
    onSecondary = Color.White,
    background = StashLightPalette.canvas,
    onBackground = StashLightPalette.textPrimary,
    surface = StashLightPalette.surfaceSolid,
    onSurface = StashLightPalette.textPrimary,
    surfaceVariant = StashLightPalette.surfaceMuted,
    onSurfaceVariant = StashLightPalette.textSecondaryOnAmbient,
    outline = StashLightPalette.borderSubtle,
    error = StashLightPalette.statusOverdue,
    onError = Color.White
)

private val StashDarkColorScheme = darkColorScheme(
    primary = StashDarkPalette.accentPrimary,
    onPrimary = StashDarkPalette.canvas,
    primaryContainer = StashDarkPalette.accentSoftBg,
    onPrimaryContainer = StashDarkPalette.accentPrimary,
    secondary = StashDarkPalette.fabContainer,
    onSecondary = Color.White,
    background = StashDarkPalette.canvas,
    onBackground = StashDarkPalette.textPrimary,
    surface = StashDarkPalette.surfaceSolid,
    onSurface = StashDarkPalette.textPrimary,
    surfaceVariant = StashDarkPalette.surfaceMuted,
    onSurfaceVariant = StashDarkPalette.textSecondaryOnAmbient,
    outline = StashDarkPalette.borderSubtle,
    error = StashDarkPalette.statusOverdue,
    onError = Color.White
)

@Composable
fun StashTheme(
    themeMode: AppThemeMode = AppThemeMode.LIGHT,
    language: AppLanguage = AppLanguage.EN,
    content: @Composable () -> Unit
) {
    val darkTheme = when (themeMode) {
        AppThemeMode.LIGHT -> false
        AppThemeMode.DARK -> true
        AppThemeMode.SYSTEM -> isSystemInDarkTheme()
    }
    val palette = if (darkTheme) StashDarkPalette else StashLightPalette
    val strings = stringsFor(language)

    val view = LocalView.current
    if (!view.isInEditMode) {
        SideEffect {
            val window = (view.context as? Activity)?.window ?: return@SideEffect
            WindowCompat.getInsetsController(window, view).apply {
                isAppearanceLightStatusBars = !darkTheme
                isAppearanceLightNavigationBars = !darkTheme
            }
        }
    }

    CompositionLocalProvider(
        LocalStashPalette provides palette,
        LocalStashStrings provides strings
    ) {
        MaterialTheme(
            colorScheme = if (darkTheme) StashDarkColorScheme else StashLightColorScheme,
            typography = StashTypography,
            content = content
        )
    }
}
