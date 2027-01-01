package com.arnav.flowmeter.branding.colors

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp

/** A selectable accent. [light] and [dark] are tuned separately so both stay readable. */
data class Accent(val name: String, val light: Color, val dark: Color)

private data class Palette(
    val isDark: Boolean,
    val background: Color,
    val surface: Color,
    val surfaceMuted: Color,
    val outline: Color,
    val textPrimary: Color,
    val textSecondary: Color,
    val textMuted: Color,
    val accent: Color,
    val onAccent: Color,
    val success: Color,
    val warning: Color,
    val danger: Color
)

/**
 * The app's colour tokens. Read these from composables; they follow the selected theme and accent.
 */
object FlowMeterColors {
    /** Brand colour of the logo tile. Constant across themes. Keep in sync with res/values/colors.xml. */
    val Brand = Color(0xFF0B4A5C)

    val CardShape = RoundedCornerShape(14.dp)
    val ControlShape = RoundedCornerShape(10.dp)

    // Order is persisted by index in preferences; append only.
    val Accents = listOf(
        Accent("Marine", Color(0xFF0B6A88), Color(0xFF5CB8D6)),
        Accent("Teal", Color(0xFF0B706A), Color(0xFF4FBFB3)),
        Accent("Indigo", Color(0xFF3F55B5), Color(0xFF93A4F0)),
        Accent("Spruce", Color(0xFF2A7048), Color(0xFF6CC18D))
    )

    private var palette by mutableStateOf(paletteFor(isDark = true, accentIndex = 0))

    val IsDark get() = palette.isDark
    val Background get() = palette.background
    val Surface get() = palette.surface
    val SurfaceMuted get() = palette.surfaceMuted
    val Outline get() = palette.outline
    val TextPrimary get() = palette.textPrimary
    val TextSecondary get() = palette.textSecondary
    val TextMuted get() = palette.textMuted
    val Accent get() = palette.accent
    val OnAccent get() = palette.onAccent
    val Success get() = palette.success
    val Warning get() = palette.warning
    val Danger get() = palette.danger

    fun applyAppearance(isDark: Boolean, accentIndex: Int) {
        palette = paletteFor(isDark, accentIndex)
    }

    private fun paletteFor(isDark: Boolean, accentIndex: Int): Palette {
        val accent = Accents.getOrElse(accentIndex) { Accents.first() }
        return if (isDark) {
            Palette(
                isDark = true,
                background = Color(0xFF0E1315),
                surface = Color(0xFF161D20),
                surfaceMuted = Color(0xFF20292D),
                outline = Color(0xFF2A3539),
                textPrimary = Color(0xFFEEF3F4),
                textSecondary = Color(0xFFA9B6BA),
                textMuted = Color(0xFF849298),
                accent = accent.dark,
                onAccent = Color(0xFF08161B),
                success = Color(0xFF5FBF8A),
                warning = Color(0xFFDDA94B),
                danger = Color(0xFFEB7B72)
            )
        } else {
            Palette(
                isDark = false,
                background = Color(0xFFF3F6F6),
                surface = Color(0xFFFFFFFF),
                surfaceMuted = Color(0xFFE8EEEF),
                outline = Color(0xFFD7DFE1),
                textPrimary = Color(0xFF122024),
                textSecondary = Color(0xFF47585E),
                textMuted = Color(0xFF5F7077),
                accent = accent.light,
                onAccent = Color.White,
                success = Color(0xFF1E7447),
                warning = Color(0xFF8A5A00),
                danger = Color(0xFFB5342C)
            )
        }
    }
}
