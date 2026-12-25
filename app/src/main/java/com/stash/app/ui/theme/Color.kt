package com.stash.app.ui.theme

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp

object StashColors {
    val Canvas = Color(0xFFF4F6F9)
    val AmbientSky = Color(0xFFD4E5F7)
    val AmbientTeal = Color(0xFFDCEEF0)
    val AmbientCobalt = Color(0xFFE3EAFF)

    val SurfaceSolid = Color(0xFFFFFFFF)
    val SurfaceGlass = Color(0x9EFFFFFF)       // 62% white
    val SurfaceGlassStrong = Color(0xD1FFFFFF) // 82% white
    val SurfaceMuted = Color(0xFFF6F7F9)

    val BorderGlass = Color(0xD9FFFFFF)        // 85% white
    val BorderSubtle = Color(0xFFE5E7EB)

    val AccentPrimary = Color(0xFF2563EB)
    val AccentSoftBg = Color(0xFFEFF6FF)
    val FabObsidian = Color(0xFF0F172A)

    val TextPrimary = Color(0xFF0F172A)
    val TextSecondary = Color(0xFF64748B)
    // Passes WCAG AA (5.90:1) over the lightest top ambient mesh color (#D4E5F7).
    val TextSecondaryOnAmbient = Color(0xFF475569)

    val StatusOverdue = Color(0xFFEF4444)
    val StatusOverdueText = Color(0xFFDC2626)
    val StatusOverdueSoftBg = Color(0xFFFEF2F2)

    val StatusWarning = Color(0xFFF59E0B)
    val StatusWarningText = Color(0xFF92400E)
    val StatusWarningSoftBg = Color(0xFFFEF3C7)

    val HeatmapLevels = listOf(
        Color(0xFFE8EEF5),
        Color(0xFFBFDBFE),
        Color(0xFF60A5FA),
        Color(0xFF2563EB),
        Color(0xFF1D4ED8)
    )
}

object StashRadii {
    val SheetTop = 28.dp
    val BentoCard = 20.dp
    val ActivityStrip = 18.dp
    val TaskCard = 16.dp
    val Chip = 8.dp
    val Squircle = 6.dp
}
