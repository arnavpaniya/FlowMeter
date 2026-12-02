package com.arnav.flowmeter.components.status

import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.wrapContentWidth
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.arnav.flowmeter.branding.colors.FlowMeterColors
import com.arnav.flowmeter.branding.typography.FlowMeterTypography

enum class TelemetryDataType(
    val label: String,
    val tag: String,
    val color: Color,
    val description: String
) {
    MEASURED("Measured", "MEASURED", Color(0xFF00E5FF), "Direct hardware & sensor readings"),
    CALCULATED("Calculated", "CALCULATED", Color(0xFF818CF8), "Derived metrics & telemetry calculations"),
    DEVICE("Device", "DEVICE", Color(0xFF34D399), "Hardware specs & system status"),
    QUALITY("Quality", "QUALITY", Color(0xFFFBBF24), "Signal strength & data validity"),
    DIAGNOSTIC("Diagnostic", "DIAGNOSTIC", Color(0xFFF43F5E), "Error events & hardware faults")
}

@Composable
fun StatusChip(
    text: String = "Waiting for data",
    accentColor: Color = FlowMeterColors.StatusWaitingText,
    showPulseDot: Boolean = false,
    modifier: Modifier = Modifier
) {
    val dotAlpha = if (showPulseDot) {
        val transition = rememberInfiniteTransition(label = "status_pulse")
        val alpha by transition.animateFloat(
            initialValue = 0.35f,
            targetValue = 1f,
            animationSpec = infiniteRepeatable(
                animation = tween(durationMillis = 900),
                repeatMode = RepeatMode.Reverse
            ),
            label = "dot_alpha"
        )
        alpha
    } else {
        1f
    }

    Box(
        modifier = modifier
            .clip(RoundedCornerShape(14.dp))
            .background(accentColor.copy(alpha = 0.14f))
            .border(
                width = 1.dp,
                color = accentColor.copy(alpha = 0.38f),
                shape = RoundedCornerShape(14.dp)
            )
            .padding(horizontal = 10.dp, vertical = 4.dp),
        contentAlignment = Alignment.Center
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            if (showPulseDot) {
                Box(
                    modifier = Modifier
                        .size(6.dp)
                        .clip(CircleShape)
                        .background(accentColor.copy(alpha = dotAlpha))
                )
                Spacer(modifier = Modifier.width(6.dp))
            }
            Text(
                text = text,
                style = FlowMeterTypography.StatusBadgeText.copy(color = accentColor)
            )
        }
    }
}

@Composable
fun TelemetryTagChip(
    type: TelemetryDataType,
    modifier: Modifier = Modifier
) {
    Box(
        modifier = modifier
            .wrapContentWidth(unbounded = true)
            .clip(RoundedCornerShape(6.dp))
            .background(type.color.copy(alpha = 0.12f))
            .border(
                width = 1.dp,
                color = type.color.copy(alpha = 0.35f),
                shape = RoundedCornerShape(6.dp)
            )
            .padding(horizontal = 6.dp, vertical = 2.dp),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = type.tag,
            maxLines = 1,
            softWrap = false,
            style = FlowMeterTypography.CardFooterText.copy(
                fontSize = 9.sp,
                fontWeight = FontWeight.Bold,
                letterSpacing = 0.8.sp,
                color = type.color
            )
        )
    }
}
