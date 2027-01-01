package com.arnav.flowmeter.screens.home

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.arnav.flowmeter.branding.colors.FlowMeterColors as Colors
import com.arnav.flowmeter.branding.typography.FlowMeterTypography as Type
import com.arnav.flowmeter.components.cards.FlowMeterCard
import com.arnav.flowmeter.components.cards.ValueWithUnit
import com.arnav.flowmeter.components.charts.Plot
import com.arnav.flowmeter.components.displayNumber
import com.arnav.flowmeter.components.icons.FlowIcon
import com.arnav.flowmeter.components.icons.FlowIcons
import com.arnav.flowmeter.components.status.freshnessText
import com.arnav.flowmeter.data.domain.FlowClassifier
import com.arnav.flowmeter.data.state.FlowMeterUiState

@Composable
internal fun LivePanel(state: FlowMeterUiState, onDetails: () -> Unit) {
    val unit = state.flowUnit.shortLabel
    val active = state.isMonitoringActive
    val samples = if (active) state.liveReadings else emptyList()
    val values = samples.map { state.convertFlowRate(it.flowRate) }
    val times = samples.map { FlowClassifier.formatLocalTime(it.timestampUtcMillis) }
    val current = state.latestReading?.takeIf { active }?.let { state.convertFlowRate(it.flowRate) }
    var picked by remember(samples.lastOrNull()?.id) { mutableStateOf<Int?>(null) }
    FlowMeterCard(Modifier.fillMaxWidth()) {
        Column {
            Row(Modifier.fillMaxWidth().clickable(onClickLabel = "Flow details", onClick = onDetails),
                verticalAlignment = Alignment.CenterVertically) {
                Column(Modifier.weight(1f)) {
                    Text("Live flow", style = Type.Heading)
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(current?.let { displayNumber(it, 2) } ?: "—",
                            style = Type.Display.copy(color = Colors.Accent), maxLines = 1,
                            autoSize = androidx.compose.foundation.text.TextAutoSize.StepBased(24.sp, 54.sp),
                            modifier = Modifier.weight(1f, fill = false).alignByBaseline())
                        Spacer(Modifier.width(8.dp))
                        Text(unit, style = Type.BarTitle.copy(color = Colors.TextSecondary),
                            modifier = Modifier.alignByBaseline())
                    }
                }
                FlowIcon(FlowIcons.ChevronRight)
            }
            val point = picked?.takeIf { it in values.indices }
            Text(if (point != null) "${times[point]}   ·   ${displayNumber(values[point], 2)} $unit"
                else state.freshnessText, style = Type.Caption)
            Spacer(Modifier.height(12.dp))
            if (values.size >= 2) {
                Plot("Live flow", unit, times, values, Colors.Accent, bars = false,
                    fromZero = true, selected = point, height = 126.dp) { picked = it }
            } else {
                val grid = Colors.Outline
                Box(Modifier.fillMaxWidth().height(80.dp), contentAlignment = Alignment.Center) {
                    Canvas(Modifier.matchParentSize()) {
                        for (i in 0..3) {
                            val y = size.height * i / 3
                            drawLine(grid, Offset(0f, y), Offset(size.width, y), 1.dp.toPx())
                        }
                    }
                    Text(if (active) "Collecting samples…" else "Waiting for live readings", style = Type.Label)
                }
            }
            Spacer(Modifier.height(12.dp))
            Row(Modifier.fillMaxWidth()) {
                val avg = values.takeIf { it.isNotEmpty() }?.average()
                for ((label, value) in listOf("Average" to avg, "Peak" to values.maxOrNull())) {
                    Column(Modifier.weight(1f)) {
                        Text(label, style = Type.Caption)
                        ValueWithUnit(value?.let { displayNumber(it, 2) } ?: "—", unit, Type.Metric)
                    }
                }
            }
        }
    }
}
