package com.arnav.flowmeter.screens.flow

import androidx.activity.compose.BackHandler
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import com.arnav.flowmeter.components.cards.FlowReadoutCard
import com.arnav.flowmeter.components.cards.Info
import com.arnav.flowmeter.components.cards.InfoCard
import com.arnav.flowmeter.components.cards.Metric
import com.arnav.flowmeter.components.cards.MetricGrid
import com.arnav.flowmeter.components.charts.LiveFlowChartCard
import com.arnav.flowmeter.components.layout.DetailScreen
import com.arnav.flowmeter.components.layout.Gap
import com.arnav.flowmeter.components.layout.SectionHeader
import com.arnav.flowmeter.data.domain.FlowClassifier
import com.arnav.flowmeter.components.displayNumber
import com.arnav.flowmeter.data.state.FlowMeterUiState
import kotlin.math.abs

@Composable
fun FlowDetailScreen(
    uiState: FlowMeterUiState = FlowMeterUiState(),
    modifier: Modifier = Modifier,
    onBackClick: () -> Unit = {}
) {
    BackHandler(onBack = onBackClick)
    val latest = uiState.latestReading

    // Prefer the live window; fall back to today's totals when nothing is streaming.
    val liveRates = uiState.liveReadings.map { abs(it.flowRate) }
    val hasLive = liveRates.isNotEmpty()
    val hasAny = hasLive || latest != null
    val average = if (hasLive) liveRates.average() else uiState.todayAvgFlowRateLpm
    val peak = if (hasLive) liveRates.max() else uiState.todayPeakFlowRateLpm
    val rateUnit = uiState.flowUnit.shortLabel
    fun rate(lpm: Double) = displayNumber(uiState.convertFlowRate(lpm), 2)

    DetailScreen(title = "Flow rate", onBackClick = onBackClick, modifier = modifier) {
        FlowReadoutCard(uiState)
        Gap()
        LiveFlowChartCard(uiState)

        SectionHeader("Statistics", note = if (hasLive) "Live window" else "Today")
        MetricGrid(
            listOf(
                Metric("Average", if (hasAny) rate(average) else "—", rateUnit),
                Metric("Peak", if (hasAny) rate(peak) else "—", rateUnit),
                Metric("Minimum", if (hasLive) rate(liveRates.min()) else "—", rateUnit),
                Metric(
                    "Current session",
                    if (uiState.sessionDurationSeconds > 0L) {
                        FlowClassifier.formatDuration(uiState.sessionDurationSeconds)
                    } else "—"
                )
            )
        )

        SectionHeader("Signal")
        InfoCard(
            listOf(
                Info(
                    "Velocity and direction",
                    if (latest != null) {
                        "${displayNumber(uiState.currentFlowVelocityMs, 2)} m/s, " +
                            uiState.flowDirection.label.lowercase()
                    } else "—"
                ),
                Info(
                    "Sampling interval",
                    (latest?.samplingIntervalSec?.let { displayNumber(it, 2) }
                        ?: displayNumber(uiState.samplingIntervalDefaultSec, 1)) + " s"
                ),
                Info("Last sample", latest?.let { FlowClassifier.formatLocalTime(it.timestampUtcMillis) } ?: "—"),
                Info("Connection", uiState.connectionState.label)
            )
        )
    }
}
