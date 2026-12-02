package com.arnav.flowmeter.branding.colors

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp

object FlowMeterColors {
    val CardShape = RoundedCornerShape(20.dp)

    // Backgrounds
    var BackgroundDark by mutableStateOf(Color(0xFF090D16))
        private set
    var BackgroundNavy by mutableStateOf(Color(0xFF0B101D))
        private set

    // Cards & Surfaces
    var CardBackground by mutableStateOf(Color(0xFF111927))
        private set
    var CardSurface by mutableStateOf(Color(0xFF141E30))
        private set
    var CardSurfaceGlass by mutableStateOf(Color(0xCC111927))
        private set
    var CardBorder by mutableStateOf(Color(0x3338BDF8))
        private set
    var CardBorderSubtle by mutableStateOf(Color(0x1A38BDF8))
        private set
    var CardBorderGlow by mutableStateOf(Color(0x6600A3FF))
        private set
    var DividerDark by mutableStateOf(Color(0x1A38BDF8))
        private set

    // Accents & Blues
    var ElectricBlue by mutableStateOf(Color(0xFF00A3FF))
        private set
    var CyanAccent by mutableStateOf(Color(0xFF38BDF8))
        private set
    var DeepBlue by mutableStateOf(Color(0xFF0284C7))
        private set
    var AquaGlow by mutableStateOf(Color(0xFF00E5FF))
        private set
    var DarkBlueAction by mutableStateOf(Color(0xFF162238))
        private set
    var DarkBlueIconBg by mutableStateOf(Color(0xFF131D2E))
        private set

    // Typography
    var TextPrimary by mutableStateOf(Color(0xFFFFFFFF))
        private set
    var TextSecondary by mutableStateOf(Color(0xFF8E9EB5))
        private set
    var TextMuted by mutableStateOf(Color(0xFF556987))
        private set
    var TextLightBlue by mutableStateOf(Color(0xFFBAE6FD))
        private set

    // Status Chips
    var StatusWaitingBg by mutableStateOf(Color(0x2638BDF8))
        private set
    var StatusWaitingText by mutableStateOf(Color(0xFF7DD3FC))
        private set
    var StatusWaitingBorder by mutableStateOf(Color(0x4038BDF8))
        private set

    // Gradients
    val ConnectButtonBrush: Brush
        get() = Brush.horizontalGradient(colors = listOf(DeepBlue, ElectricBlue))

    val CardBorderBrush: Brush
        get() = Brush.linearGradient(
            colors = listOf(
                CyanAccent.copy(alpha = 0.40f),
                ElectricBlue.copy(alpha = 0.12f),
                CyanAccent.copy(alpha = 0.25f)
            )
        )

    val ActiveNavBrush: Brush
        get() = Brush.horizontalGradient(
            colors = listOf(
                DeepBlue.copy(alpha = 0.20f),
                ElectricBlue.copy(alpha = 0.30f)
            )
        )

    val WaveGradient1: List<Color>
        get() = listOf(
            ElectricBlue.copy(alpha = 0f),
            ElectricBlue.copy(alpha = 0.15f),
            CyanAccent.copy(alpha = 0.25f),
            CyanAccent.copy(alpha = 0f)
        )

    val WaveGradient2: List<Color>
        get() = listOf(
            DeepBlue.copy(alpha = 0f),
            AquaGlow.copy(alpha = 0.12f),
            ElectricBlue.copy(alpha = 0.20f),
            DeepBlue.copy(alpha = 0f)
        )

    fun applyAppearance(isDark: Boolean, accentIndex: Int) {
        val (electric, cyan, deep, aqua) = when (accentIndex) {
            1 -> listOf(Color(0xFF06B6D4), Color(0xFF22D3EE), Color(0xFF0891B2), Color(0xFF67E8F9)) // Cyan Glow
            2 -> listOf(Color(0xFF2563EB), Color(0xFF60A5FA), Color(0xFF1D4ED8), Color(0xFF93C5FD)) // Ocean Deep
            3 -> listOf(Color(0xFF10B981), Color(0xFF34D399), Color(0xFF059669), Color(0xFF6EE7B7)) // Aquamarine
            else -> listOf(Color(0xFF00A3FF), Color(0xFF38BDF8), Color(0xFF0284C7), Color(0xFF00E5FF)) // Electric Azure
        }

        ElectricBlue = electric
        CyanAccent = cyan
        DeepBlue = deep
        AquaGlow = aqua

        if (isDark) {
            BackgroundDark = Color(0xFF090D16)
            BackgroundNavy = Color(0xFF0B101D)
            CardBackground = Color(0xFF111927)
            CardSurface = Color(0xFF141E30)
            CardSurfaceGlass = Color(0xCC111927)
            TextPrimary = Color(0xFFFFFFFF)
            TextSecondary = Color(0xFF8E9EB5)
            TextMuted = Color(0xFF556987)
            TextLightBlue = Color(0xFFBAE6FD)
            DarkBlueAction = Color(0xFF162238)
            DarkBlueIconBg = Color(0xFF131D2E)
            StatusWaitingText = cyan
        } else {
            BackgroundDark = Color(0xFFF1F5F9)
            BackgroundNavy = Color(0xFFE2E8F0)
            CardBackground = Color(0xFFFFFFFF)
            CardSurface = Color(0xFFF8FAFC)
            CardSurfaceGlass = Color(0xE6FFFFFF)
            TextPrimary = Color(0xFF0F172A)
            TextSecondary = Color(0xFF475569)
            TextMuted = Color(0xFF64748B)
            TextLightBlue = deep
            DarkBlueAction = Color(0xFFE2E8F0)
            DarkBlueIconBg = cyan.copy(alpha = 0.14f)
            StatusWaitingText = deep
        }

        CardBorder = cyan.copy(alpha = if (isDark) 0.22f else 0.30f)
        CardBorderSubtle = cyan.copy(alpha = if (isDark) 0.10f else 0.18f)
        CardBorderGlow = electric.copy(alpha = 0.40f)
        DividerDark = cyan.copy(alpha = if (isDark) 0.10f else 0.18f)
        StatusWaitingBg = cyan.copy(alpha = 0.15f)
        StatusWaitingBorder = cyan.copy(alpha = 0.25f)
    }
}
