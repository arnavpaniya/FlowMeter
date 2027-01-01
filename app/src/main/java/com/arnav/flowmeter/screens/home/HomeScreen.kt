package com.arnav.flowmeter.screens.home

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.ui.unit.dp
import com.arnav.flowmeter.branding.logo.FlowMeterLogo
import com.arnav.flowmeter.branding.typography.FlowMeterTypography
import com.arnav.flowmeter.components.cards.FlowMeterCard
import com.arnav.flowmeter.components.cards.LinkRow
import com.arnav.flowmeter.components.cards.Metric
import com.arnav.flowmeter.components.cards.MetricGrid
import com.arnav.flowmeter.components.cards.NoticeCard
import com.arnav.flowmeter.components.icons.FlowIcons
import com.arnav.flowmeter.components.layout.Gap
import com.arnav.flowmeter.components.layout.SectionHeader
import com.arnav.flowmeter.components.layout.TabScreen
import com.arnav.flowmeter.components.status.StatusLabel
import com.arnav.flowmeter.components.status.alertColor
import com.arnav.flowmeter.components.status.connectionColor
import com.arnav.flowmeter.components.status.connectionLabel
import com.arnav.flowmeter.data.domain.DemoAction
import com.arnav.flowmeter.data.domain.FlowClassifier
import com.arnav.flowmeter.components.displayNumber
import com.arnav.flowmeter.data.state.FlowMeterUiState

@Composable
fun HomeScreen(
    uiState: FlowMeterUiState,
    modifier: Modifier = Modifier,
    onDemoAction: (DemoAction) -> Unit = {},
    onAlertsClick: () -> Unit = {},
    onFlowDetailClick: () -> Unit = {},
    onVolumeDetailClick: () -> Unit = {},
    onSessionDetailClick: () -> Unit = {},
    onDeviceHealthClick: () -> Unit = {}
) {
    val latest = uiState.latestReading
    val hasToday = latest != null || uiState.historicalReadings.isNotEmpty()
    val rateUnit = uiState.flowUnit.shortLabel
    fun rate(lpm: Double) = displayNumber(uiState.convertFlowRate(lpm), 2)
    fun volume(liters: Double) = displayNumber(uiState.convertVolume(liters), 1)

    TabScreen(
        modifier = modifier,
        header = {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(bottom = 16.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                FlowMeterLogo(size = 34.dp)
                Text(text = "FlowMeter", style = FlowMeterTypography.BarTitle, modifier = Modifier.weight(1f))
                StatusLabel(
                    text = uiState.connectionLabel,
                    color = uiState.connectionColor,
                    modifier = Modifier
                        .clip(CircleShape)
                        .clickable(onClickLabel = "Open device status", onClick = onDeviceHealthClick)
                )
            }
        }
    ) {
        LivePanel(uiState, onFlowDetailClick)
        Gap()
        DemoCard(uiState, onDemoAction)
        Gap()
        val live = latest?.takeIf { uiState.isMonitoringActive }
        MetricGrid(
            listOf(
                Metric("Pulse frequency", live?.pulseFrequencyHz?.let { displayNumber(it, 2) } ?: "—",
                    unit = "Hz", onClick = onDeviceHealthClick),
                Metric("Flow velocity", live?.let { displayNumber(uiState.currentFlowVelocityMs, 3) } ?: "—",
                    unit = "m/s", onClick = onFlowDetailClick)
            )
        )

        uiState.activeAlert?.let { alert ->
            Gap()
            NoticeCard(
                title = alert.title,
                message = alert.message,
                color = alertColor(alert.type),
                icon = FlowIcons.Warning,
                onClick = onAlertsClick
            )
        }

        SectionHeader("Usage")
        MetricGrid(
            listOf(
                Metric(
                    label = "Used today",
                    value = if (hasToday) volume(uiState.todayConsumptionLiters) else "—",
                    unit = uiState.volumeUnitLabel,
                    onClick = onVolumeDetailClick
                ),
                Metric(
                    label = "Average today",
                    value = if (hasToday) rate(uiState.todayAvgFlowRateLpm) else "—",
                    unit = rateUnit,
                    onClick = onFlowDetailClick
                ),
                Metric(
                    label = "Peak today",
                    value = if (hasToday) rate(uiState.todayPeakFlowRateLpm) else "—",
                    unit = rateUnit,
                    onClick = onFlowDetailClick
                ),
                Metric(
                    label = "Meter total",
                    value = latest?.let { volume(it.totalVolume) } ?: "—",
                    unit = uiState.volumeUnitLabel,
                    note = "Since restart",
                    onClick = onVolumeDetailClick
                )
            )
        )
        SectionHeader("Meter")
        FlowMeterCard(modifier = Modifier.fillMaxWidth(), padded = false) {
            LinkRow(
                title = "Session details",
                subtitle = if (uiState.sessionDurationSeconds > 0L)
                    FlowClassifier.formatDuration(uiState.sessionDurationSeconds) else "No session recorded",
                onClick = onSessionDetailClick
            )
        }
        Gap()
        FlowMeterCard(modifier = Modifier.fillMaxWidth(), padded = false) {
            LinkRow(
                title = uiState.device?.deviceName ?: "ESP32 FlowMeter",
                subtitle = uiState.device?.location ?: "Device status and health",
                onClick = onDeviceHealthClick
            )
        }
    }
}
