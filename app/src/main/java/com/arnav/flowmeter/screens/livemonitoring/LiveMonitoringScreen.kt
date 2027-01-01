package com.arnav.flowmeter.screens.livemonitoring

import androidx.activity.compose.BackHandler
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import com.arnav.flowmeter.components.cards.FlowReadoutCard
import com.arnav.flowmeter.components.cards.Info
import com.arnav.flowmeter.components.cards.InfoCard
import com.arnav.flowmeter.components.cards.Metric
import com.arnav.flowmeter.components.cards.MetricGrid
import com.arnav.flowmeter.components.cards.reading
import com.arnav.flowmeter.components.charts.LiveFlowChartCard
import com.arnav.flowmeter.components.layout.DetailScreen
import com.arnav.flowmeter.components.layout.Gap
import com.arnav.flowmeter.components.layout.SectionHeader
import com.arnav.flowmeter.components.status.StatusLabel
import com.arnav.flowmeter.components.status.connectionColor
import com.arnav.flowmeter.components.status.connectionLabel
import com.arnav.flowmeter.components.status.isOffline
import com.arnav.flowmeter.data.domain.FlowClassifier
import com.arnav.flowmeter.components.displayNumber
import com.arnav.flowmeter.data.state.FlowMeterUiState

@Composable
fun LiveMonitoringScreen(
    uiState: FlowMeterUiState = FlowMeterUiState(),
    modifier: Modifier = Modifier,
    onBackClick: () -> Unit = {}
) {
    BackHandler(onBack = onBackClick)
    val latest = uiState.latestReading

    DetailScreen(
        title = "Live monitoring",
        onBackClick = onBackClick,
        modifier = modifier,
        trailing = { StatusLabel(uiState.connectionLabel, uiState.connectionColor) }
    ) {
        FlowReadoutCard(uiState)
        Gap()
        LiveFlowChartCard(uiState)
        Gap()
        MetricGrid(
            listOf(
                Metric(
                    "Flow velocity",
                    if (latest != null && !uiState.isOffline) {
                        displayNumber(uiState.currentFlowVelocityMs, 2)
                    } else "—",
                    "m/s",
                    "${displayNumber(uiState.pipeDiameterMm, 0)} mm pipe"
                ),
                Metric(
                    "Total volume",
                    latest?.let { displayNumber(uiState.convertVolume(it.totalVolume), 1) } ?: "—",
                    uiState.volumeUnitLabel,
                    "Cumulative"
                ),
                Metric("Direction", uiState.flowDirection.label),
                Metric("Wi-Fi signal", latest?.rssiDbm?.toString() ?: "—", "dBm")
            )
        )

        SectionHeader("Sensor readings")
        InfoCard(
            listOf(
                Info("Pulse count", reading(latest?.pulseCount?.toString(), "pulses")),
                Info(
                    "Pulse frequency",
                    reading(latest?.pulseFrequencyHz?.let { displayNumber(it, 2) }, "Hz")
                ),
                Info(
                    "Sampling interval",
                    (latest?.samplingIntervalSec?.let { displayNumber(it, 2) }
                        ?: displayNumber(uiState.samplingIntervalDefaultSec, 1)) + " s"
                ),
                Info("Last sample", latest?.let { FlowClassifier.formatLocalTime(it.timestampUtcMillis) } ?: "—")
            )
        )
    }
}
