package com.arnav.flowmeter.branding.typography

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.em
import androidx.compose.ui.unit.sp
import com.arnav.flowmeter.branding.colors.FlowMeterColors

/**
 * Type scale. Styles are computed on read so their colours follow theme changes.
 * Anything numeric uses tabular figures so live values don't jitter as digits change.
 */
object FlowMeterTypography {
    /** The single dominant reading on a screen. */
    val Display get() = style(60.sp, FontWeight.Medium, FlowMeterColors.TextPrimary, tracking = -0.03f, numeric = true)
    val ScreenTitle get() = style(26.sp, FontWeight.SemiBold, FlowMeterColors.TextPrimary, tracking = -0.01f, line = 32.sp)
    val BarTitle get() = style(18.sp, FontWeight.SemiBold, FlowMeterColors.TextPrimary, line = 24.sp)
    val Heading get() = style(15.sp, FontWeight.SemiBold, FlowMeterColors.TextPrimary, line = 20.sp)
    val Metric get() = style(22.sp, FontWeight.Medium, FlowMeterColors.TextPrimary, tracking = -0.01f, numeric = true)
    val Body get() = style(14.sp, FontWeight.Normal, FlowMeterColors.TextPrimary, line = 20.sp)
    val BodySecondary get() = style(14.sp, FontWeight.Normal, FlowMeterColors.TextSecondary, line = 20.sp)
    val Value get() = style(14.sp, FontWeight.Medium, FlowMeterColors.TextPrimary, line = 20.sp, numeric = true)
    val Label get() = style(13.sp, FontWeight.Medium, FlowMeterColors.TextSecondary, line = 18.sp)
    val Caption get() = style(12.sp, FontWeight.Normal, FlowMeterColors.TextMuted, line = 16.sp, numeric = true)
    val Button get() = style(14.sp, FontWeight.SemiBold, FlowMeterColors.TextPrimary, line = 20.sp)

    private fun style(
        size: TextUnit,
        weight: FontWeight,
        color: Color,
        tracking: Float = 0f,
        line: TextUnit = TextUnit.Unspecified,
        numeric: Boolean = false
    ) = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = weight,
        fontSize = size,
        lineHeight = line,
        letterSpacing = tracking.em,
        color = color,
        fontFeatureSettings = if (numeric) "tnum" else null
    )
}
