package com.arnav.flowmeter.components.icons

import androidx.compose.foundation.layout.size
import androidx.compose.material3.Icon
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.graphics.vector.addPathNodes
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.arnav.flowmeter.branding.colors.FlowMeterColors

/** One outlined icon set: 24-unit grid, 1.75 stroke, round caps. */
object FlowIcons {
    val Home = icon("home", "M4 10.5 L12 4 L20 10.5 V19 A1 1 0 0 1 19 20 H5 A1 1 0 0 1 4 19 Z M9.5 20 V14 H14.5 V20")
    val Analytics = icon("analytics", "M4 4 V20 H20 M8.5 16 V12 M13 16 V7 M17.5 16 V10")
    val Alerts = icon("alerts", "M6 10 A6 6 0 0 1 18 10 C18 14.5 20 16 20 16 H4 C4 16 6 14.5 6 10 Z M10 19.5 A2.2 2.2 0 0 0 14 19.5")
    val Settings = icon("settings", "M4 7 H11 M17 7 H20 M14 4.5 A2.5 2.5 0 1 1 14 9.5 A2.5 2.5 0 1 1 14 4.5 M4 17 H7 M13 17 H20 M10 14.5 A2.5 2.5 0 1 1 10 19.5 A2.5 2.5 0 1 1 10 14.5")
    val ChevronRight = icon("chevron_right", "M9.5 6 L15.5 12 L9.5 18")
    val ArrowBack = icon("arrow_back", "M20 12 H4.5 M11 5.5 L4.5 12 L11 18.5")
    val Check = icon("check", "M5 12.5 L10 17.5 L19 7")
    val Warning = icon("warning", "M12 4 L21 19.5 H3 Z M12 10 V14 M12 16.8 V16.9")
    val CheckCircle = icon("check_circle", "M12 3.5 A8.5 8.5 0 1 1 12 20.5 A8.5 8.5 0 1 1 12 3.5 M8.5 12.3 L11 14.8 L15.5 9.5")
    val Sensor = icon("sensor", "M7 7 H17 V17 H7 Z M10 4 V7 M14 4 V7 M10 17 V20 M14 17 V20 M4 10 H7 M4 14 H7 M17 10 H20 M17 14 H20")

    private fun icon(name: String, path: String): ImageVector =
        ImageVector.Builder(name, 24.dp, 24.dp, 24f, 24f).addPath(
            pathData = addPathNodes(path),
            stroke = SolidColor(Color.Black),
            strokeLineWidth = 1.75f,
            strokeLineCap = StrokeCap.Round,
            strokeLineJoin = StrokeJoin.Round
        ).build()
}

@Composable
fun FlowIcon(
    icon: ImageVector,
    modifier: Modifier = Modifier,
    size: Dp = 20.dp,
    tint: Color = FlowMeterColors.TextSecondary,
    contentDescription: String? = null
) {
    Icon(icon, contentDescription, modifier.size(size), tint)
}
