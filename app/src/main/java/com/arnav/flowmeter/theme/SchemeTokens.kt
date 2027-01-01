package com.arnav.flowmeter.theme

import androidx.compose.material3.ColorScheme
import com.arnav.flowmeter.branding.colors.FlowMeterColors

/** Maps the app's tokens onto Material roles so dialogs, switches and sheets match. */
internal fun ColorScheme.withFlowMeterTokens(): ColorScheme = with(FlowMeterColors) {
    copy(
        primary = Accent,
        onPrimary = OnAccent,
        primaryContainer = SurfaceMuted,
        onPrimaryContainer = TextPrimary,
        secondary = Accent,
        onSecondary = OnAccent,
        secondaryContainer = SurfaceMuted,
        onSecondaryContainer = TextPrimary,
        tertiary = Accent,
        onTertiary = OnAccent,
        background = Background,
        onBackground = TextPrimary,
        surface = Surface,
        onSurface = TextPrimary,
        surfaceVariant = SurfaceMuted,
        onSurfaceVariant = TextSecondary,
        surfaceTint = Surface,
        surfaceContainerLowest = Surface,
        surfaceContainerLow = Surface,
        surfaceContainer = Surface,
        surfaceContainerHigh = Surface,
        surfaceContainerHighest = SurfaceMuted,
        outline = TextMuted,
        outlineVariant = Outline,
        error = Danger
    )
}
