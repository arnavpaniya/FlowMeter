package com.arnav.flowmeter.screens.volume

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.sp
import com.arnav.flowmeter.branding.colors.FlowMeterColors
import com.arnav.flowmeter.branding.typography.FlowMeterTypography
import com.arnav.flowmeter.components.buttons.SecondaryButton
import com.arnav.flowmeter.components.cards.FlowMeterCard
import com.arnav.flowmeter.components.cards.Info
import com.arnav.flowmeter.components.cards.InfoCard
import com.arnav.flowmeter.components.cards.Metric
import com.arnav.flowmeter.components.cards.MetricGrid
import com.arnav.flowmeter.components.cards.ValueWithUnit
import com.arnav.flowmeter.components.charts.LiveFlowChartCard
import com.arnav.flowmeter.components.layout.DetailScreen
import com.arnav.flowmeter.components.layout.Gap
import com.arnav.flowmeter.components.layout.SectionHeader
import com.arnav.flowmeter.data.domain.FlowClassifier
import com.arnav.flowmeter.components.displayNumber
import com.arnav.flowmeter.data.state.FlowMeterUiState

@Composable
fun VolumeDetailScreen(
    uiState: FlowMeterUiState = FlowMeterUiState(),
    modifier: Modifier = Modifier,
    onBackClick: () -> Unit = {},
    onViewSessionsClick: () -> Unit = {}
) {
    BackHandler(onBack = onBackClick)
    val latest = uiState.latestReading
    val hasHistory = latest != null || uiState.historicalReadings.isNotEmpty()
    val weekly = uiState.weeklyBuckets.lastOrNull()?.volumeLiters
        ?: uiState.dailyBuckets.takeLast(7).sumOf { it.volumeLiters }
    val monthly = uiState.monthlyBuckets.lastOrNull()?.volumeLiters
        ?: uiState.analyticsSummary.totalVolumeLiters
    val unit = uiState.volumeUnitLabel
    fun volume(liters: Double) = displayNumber(uiState.convertVolume(liters), 1)

    DetailScreen(title = "Water volume", onBackClick = onBackClick, modifier = modifier) {
        FlowMeterCard(Modifier.fillMaxWidth()) {
            Column {
                Text(text = "Total volume", style = FlowMeterTypography.Heading)
                ValueWithUnit(
                    value = latest?.let { volume(it.totalVolume) } ?: "—",
                    unit = unit,
                    style = FlowMeterTypography.Display,
                    unitStyle = FlowMeterTypography.BarTitle.copy(color = FlowMeterColors.TextSecondary),
                    minSize = 32.sp
                )
                Text(
                    text = latest?.let { "Updated ${FlowClassifier.formatLocalTime(it.timestampUtcMillis)}" }
                        ?: "Waiting for the first reading",
                    style = FlowMeterTypography.Caption
                )
            }
        }
        Gap()
        MetricGrid(
            listOf(
                Metric("Today", if (hasHistory) volume(uiState.todayConsumptionLiters) else "—", unit, "Since midnight"),
                Metric("This week", if (hasHistory) volume(weekly) else "—", unit),
                Metric("This month", if (hasHistory) volume(monthly) else "—", unit),
                Metric(
                    "Latest session",
                    uiState.selectedSession?.let { volume(it.totalVolumeLiters) } ?: "—",
                    unit,
                    uiState.selectedSession?.label ?: "No sessions yet"
                )
            )
        )
        Gap()
        LiveFlowChartCard(uiState)

        SectionHeader("How volume is measured")
        InfoCard(
            listOf(
                Info("Method", "Pulse counting"),
                Info(
                    "Calibration factor",
                    "${displayNumber(latest?.calibrationFactor ?: uiState.calibrationFactorDefault, 1)} pulses/L"
                ),
                Info("Pipe diameter", "${displayNumber(uiState.pipeDiameterMm, 1)} mm")
            )
        )
        Gap(16)
        SecondaryButton(text = "View sessions", onClick = onViewSessionsClick, modifier = Modifier.fillMaxWidth())
    }
}
