package com.arnav.flowmeter.ui.theme

import android.app.Activity
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.SideEffect
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.unit.Density
import androidx.core.view.WindowCompat
import com.arnav.flowmeter.branding.colors.FlowMeterColors
import com.arnav.flowmeter.theme.dark.FlowMeterDarkColorScheme
import com.arnav.flowmeter.theme.light.FlowMeterLightColorScheme

@Composable
fun FlowMeterTheme(
    themeIndex: Int = 1, // 0: Light, 1: Dark, 2: System
    fontSizeIndex: Int = 1, // 0: Small (90%), 1: Default (100%), 2: Large (115%)
    accentIndex: Int = 0, // 0: Electric Azure, 1: Cyan Glow, 2: Ocean Deep, 3: Aquamarine
    content: @Composable () -> Unit
) {
    val darkTheme = when (themeIndex) {
        0 -> false
        1 -> true
        else -> isSystemInDarkTheme()
    }

    FlowMeterColors.applyAppearance(isDark = darkTheme, accentIndex = accentIndex)

    val colorScheme = if (darkTheme) FlowMeterDarkColorScheme else FlowMeterLightColorScheme

    val fontScaleMultiplier = when (fontSizeIndex) {
        0 -> 0.90f
        2 -> 1.15f
        else -> 1.0f
    }
    val currentDensity = LocalDensity.current
    val scaledDensity = Density(
        density = currentDensity.density,
        fontScale = currentDensity.fontScale * fontScaleMultiplier
    )

    val view = LocalView.current
    if (!view.isInEditMode) {
        SideEffect {
            val window = (view.context as Activity).window
            window.statusBarColor = FlowMeterColors.BackgroundDark.toArgb()
            window.navigationBarColor = FlowMeterColors.BackgroundDark.toArgb()
            WindowCompat.getInsetsController(window, view).isAppearanceLightStatusBars = !darkTheme
            WindowCompat.getInsetsController(window, view).isAppearanceLightNavigationBars = !darkTheme
        }
    }

    CompositionLocalProvider(LocalDensity provides scaledDensity) {
        MaterialTheme(
            colorScheme = colorScheme,
            content = content
        )
    }
}
