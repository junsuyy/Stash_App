package com.stash.app.ui.theme

import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp

@Immutable
data class StashColorPalette(
    val isDark: Boolean,
    val canvas: Color,
    val ambientSky: Color,
    val ambientTeal: Color,
    val ambientCobalt: Color,
    val surfaceSolid: Color,
    val surfaceGlass: Color,
    val surfaceGlassStrong: Color,
    val surfaceMuted: Color,
    val borderGlass: Color,
    val borderSubtle: Color,
    val accentPrimary: Color,
    val accentSolid: Color,
    val accentSoftBg: Color,
    val fabContainer: Color,
    val textPrimary: Color,
    val textSecondary: Color,
    val textSecondaryOnAmbient: Color,
    val statusOverdue: Color,
    val statusOverdueText: Color,
    val statusOverdueSoftBg: Color,
    val statusWarning: Color,
    val statusWarningText: Color,
    val statusWarningSoftBg: Color,
    val widgetBackground: Color,
    val heatmapLevels: List<Color>
)

val StashLightPalette = StashColorPalette(
    isDark = false,
    canvas = Color(0xFFF4F6F9),
    ambientSky = Color(0xFFD4E5F7),
    ambientTeal = Color(0xFFDCEEF0),
    ambientCobalt = Color(0xFFE3EAFF),
    surfaceSolid = Color(0xFFFFFFFF),
    surfaceGlass = Color(0x9EFFFFFF),
    surfaceGlassStrong = Color(0xD1FFFFFF),
    surfaceMuted = Color(0xFFF6F7F9),
    borderGlass = Color(0xD9FFFFFF),
    borderSubtle = Color(0xFFE5E7EB),
    accentPrimary = Color(0xFF2563EB),
    accentSolid = Color(0xFF2563EB),
    accentSoftBg = Color(0xFFEFF6FF),
    fabContainer = Color(0xFF0F172A),
    textPrimary = Color(0xFF0F172A),
    textSecondary = Color(0xFF64748B),
    textSecondaryOnAmbient = Color(0xFF475569),
    statusOverdue = Color(0xFFEF4444),
    statusOverdueText = Color(0xFFDC2626),
    statusOverdueSoftBg = Color(0xFFFEF2F2),
    statusWarning = Color(0xFFF59E0B),
    statusWarningText = Color(0xFF92400E),
    statusWarningSoftBg = Color(0xFFFEF3C7),
    widgetBackground = Color(0xEBFFFFFF),
    heatmapLevels = listOf(
        Color(0xFFE8EEF5),
        Color(0xFFBFDBFE),
        Color(0xFF60A5FA),
        Color(0xFF2563EB),
        Color(0xFF1D4ED8)
    )
)

val StashDarkPalette = StashColorPalette(
    isDark = true,
    canvas = Color(0xFF0B1120),
    ambientSky = Color(0xFF132645),
    ambientTeal = Color(0xFF122D3A),
    ambientCobalt = Color(0xFF1A2B56),
    surfaceSolid = Color(0xFF111827),
    surfaceGlass = Color(0xB8111827),
    surfaceGlassStrong = Color(0xE0111827),
    surfaceMuted = Color(0xFF1E293B),
    borderGlass = Color(0x3394A3B8),
    borderSubtle = Color(0xFF263347),
    accentPrimary = Color(0xFF60A5FA),
    accentSolid = Color(0xFF2563EB),
    accentSoftBg = Color(0xFF172554),
    fabContainer = Color(0xFF2563EB),
    textPrimary = Color(0xFFF8FAFC),
    textSecondary = Color(0xFF94A3B8),
    textSecondaryOnAmbient = Color(0xFF94A3B8),
    statusOverdue = Color(0xFFEF4444),
    statusOverdueText = Color(0xFFF87171),
    statusOverdueSoftBg = Color(0xFF3B151B),
    statusWarning = Color(0xFFF59E0B),
    statusWarningText = Color(0xFFFBBF24),
    statusWarningSoftBg = Color(0xFF38280B),
    widgetBackground = Color(0xEB111827),
    heatmapLevels = listOf(
        Color(0xFF1E293B),
        Color(0xFF1E3A8A),
        Color(0xFF1D4ED8),
        Color(0xFF3B82F6),
        Color(0xFF93C5FD)
    )
)

val LocalStashPalette = staticCompositionLocalOf { StashLightPalette }

object StashColors {
    val Canvas: Color @Composable @ReadOnlyComposable get() = LocalStashPalette.current.canvas
    val AmbientSky: Color @Composable @ReadOnlyComposable get() = LocalStashPalette.current.ambientSky
    val AmbientTeal: Color @Composable @ReadOnlyComposable get() = LocalStashPalette.current.ambientTeal
    val AmbientCobalt: Color @Composable @ReadOnlyComposable get() = LocalStashPalette.current.ambientCobalt
    val SurfaceSolid: Color @Composable @ReadOnlyComposable get() = LocalStashPalette.current.surfaceSolid
    val SurfaceGlass: Color @Composable @ReadOnlyComposable get() = LocalStashPalette.current.surfaceGlass
    val SurfaceGlassStrong: Color @Composable @ReadOnlyComposable get() = LocalStashPalette.current.surfaceGlassStrong
    val SurfaceMuted: Color @Composable @ReadOnlyComposable get() = LocalStashPalette.current.surfaceMuted
    val BorderGlass: Color @Composable @ReadOnlyComposable get() = LocalStashPalette.current.borderGlass
    val BorderSubtle: Color @Composable @ReadOnlyComposable get() = LocalStashPalette.current.borderSubtle
    val AccentPrimary: Color @Composable @ReadOnlyComposable get() = LocalStashPalette.current.accentPrimary
    val AccentSolid: Color @Composable @ReadOnlyComposable get() = LocalStashPalette.current.accentSolid
    val AccentSoftBg: Color @Composable @ReadOnlyComposable get() = LocalStashPalette.current.accentSoftBg
    val FabObsidian: Color @Composable @ReadOnlyComposable get() = LocalStashPalette.current.fabContainer
    val TextPrimary: Color @Composable @ReadOnlyComposable get() = LocalStashPalette.current.textPrimary
    val TextSecondary: Color @Composable @ReadOnlyComposable get() = LocalStashPalette.current.textSecondary
    val TextSecondaryOnAmbient: Color @Composable @ReadOnlyComposable get() = LocalStashPalette.current.textSecondaryOnAmbient
    val StatusOverdue: Color @Composable @ReadOnlyComposable get() = LocalStashPalette.current.statusOverdue
    val StatusOverdueText: Color @Composable @ReadOnlyComposable get() = LocalStashPalette.current.statusOverdueText
    val StatusOverdueSoftBg: Color @Composable @ReadOnlyComposable get() = LocalStashPalette.current.statusOverdueSoftBg
    val StatusWarning: Color @Composable @ReadOnlyComposable get() = LocalStashPalette.current.statusWarning
    val StatusWarningText: Color @Composable @ReadOnlyComposable get() = LocalStashPalette.current.statusWarningText
    val StatusWarningSoftBg: Color @Composable @ReadOnlyComposable get() = LocalStashPalette.current.statusWarningSoftBg
    val HeatmapLevels: List<Color> @Composable @ReadOnlyComposable get() = LocalStashPalette.current.heatmapLevels
}

object StashRadii {
    val SheetTop = 28.dp
    val BentoCard = 20.dp
    val ActivityStrip = 18.dp
    val TaskCard = 16.dp
    val Chip = 8.dp
    val Squircle = 6.dp
}
