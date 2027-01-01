package com.arnav.flowmeter.screens.analytics

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.DateRangePicker
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberDateRangePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.arnav.flowmeter.branding.colors.FlowMeterColors
import com.arnav.flowmeter.branding.typography.FlowMeterTypography
import com.arnav.flowmeter.components.buttons.SegmentedControl
import com.arnav.flowmeter.components.cards.EmptyState
import com.arnav.flowmeter.components.cards.FlowMeterCard
import com.arnav.flowmeter.components.cards.Info
import com.arnav.flowmeter.components.cards.InfoCard
import com.arnav.flowmeter.components.cards.InfoRows
import com.arnav.flowmeter.components.cards.LinkRow
import com.arnav.flowmeter.components.cards.Metric
import com.arnav.flowmeter.components.cards.MetricGrid
import com.arnav.flowmeter.components.cards.NoticeCard
import com.arnav.flowmeter.components.cards.SessionRow
import com.arnav.flowmeter.components.cards.sessionDetails
import com.arnav.flowmeter.components.charts.ConsumptionChartCard
import com.arnav.flowmeter.components.charts.HistoryChartCard
import com.arnav.flowmeter.components.icons.FlowIcons
import com.arnav.flowmeter.components.layout.Gap
import com.arnav.flowmeter.components.layout.ScreenTitle
import com.arnav.flowmeter.components.layout.SectionHeader
import com.arnav.flowmeter.components.layout.TabScreen
import com.arnav.flowmeter.data.domain.FlowClassifier
import com.arnav.flowmeter.components.displayNumber
import com.arnav.flowmeter.data.model.AnalyticsTimeRange
import com.arnav.flowmeter.data.model.BucketGranularity
import com.arnav.flowmeter.data.model.PdfReportData
import com.arnav.flowmeter.data.state.FlowMeterUiState
import com.arnav.flowmeter.utils.ExportResult
import com.arnav.flowmeter.utils.rememberReportExporter

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AnalyticsScreen(
    uiState: FlowMeterUiState = FlowMeterUiState(),
    onSelectTimeRange: (AnalyticsTimeRange) -> Unit = {},
    onSelectCustomRange: (Long, Long) -> Unit = { _, _ -> },
    onSelectSession: (String) -> Unit = {},
    onSelectBucketGranularity: (BucketGranularity) -> Unit = {},
    onBuildCsv: () -> String = { "" },
    onBuildRawCsv: () -> String = { "" },
    onBuildAlertsCsv: () -> String = { "" },
    onBuildPdfData: () -> PdfReportData? = { null },
    modifier: Modifier = Modifier
) {
    var showRangePicker by remember { mutableStateOf(false) }

    val readings = uiState.filteredAnalyticsReadings
    val summary = uiState.analyticsSummary
    val rateUnit = uiState.flowUnit.shortLabel
    val timestamps = readings.map { it.timestampUtcMillis }
    fun rate(lpm: Double) =
        if (readings.isEmpty()) "—" else displayNumber(uiState.convertFlowRate(lpm), 2)

    TabScreen(modifier = modifier, header = { ScreenTitle("Analytics") }) {
        val ranges = AnalyticsTimeRange.entries
        SegmentedControl(
            options = ranges.map { it.label },
            selectedIndex = ranges.indexOf(uiState.selectedTimeRange),
            onSelect = { index ->
                if (ranges[index] == AnalyticsTimeRange.CUSTOM) showRangePicker = true
                else onSelectTimeRange(ranges[index])
            }
        )
        if (uiState.selectedTimeRange == AnalyticsTimeRange.CUSTOM &&
            uiState.customRangeStartMillis != null &&
            uiState.customRangeEndMillis != null
        ) {
            Gap(8)
            Text(
                text = "${FlowClassifier.formatLocalShortDateTime(uiState.customRangeStartMillis)} – " +
                    FlowClassifier.formatLocalShortDateTime(uiState.customRangeEndMillis),
                style = FlowMeterTypography.Caption
            )
        }

        SectionHeader(
            "Summary",
            note = if (readings.size == 1) "1 reading" else "${readings.size} readings"
        )
        MetricGrid(
            listOf(
                Metric(
                    "Volume",
                    if (readings.isEmpty()) "—"
                    else displayNumber(uiState.convertVolume(summary.totalVolumeLiters), 1),
                    uiState.volumeUnitLabel
                ),
                Metric(
                    "Change",
                    summary.consumptionTrendPercent?.let {
                        (if (it >= 0) "+" else "") + displayNumber(it, 1) + "%"
                    } ?: "—",
                    note = "From previous period"
                ),
                Metric("Average flow", rate(summary.avgFlowRateLpm), rateUnit),
                Metric("Peak flow", rate(summary.maxFlowRateLpm), rateUnit)
            )
        )
        Gap()
        InfoCard(
            listOf(
                Info("Minimum flow", rate(summary.minFlowRateLpm).let { if (it == "—") it else "$it $rateUnit" }),
                Info("Busiest time", summary.peakUsageWindow),
                Info("Times water was used", summary.usageFrequencyCount.toString()),
                Info("Active sessions", summary.activeSessionCount.toString()),
                Info("Idle time", summary.idleTimeFormatted)
            )
        )

        SectionHeader("Water use")
        val granularities = BucketGranularity.entries
        SegmentedControl(
            options = granularities.map { it.label },
            selectedIndex = granularities.indexOf(uiState.selectedBucketGranularity),
            onSelect = { onSelectBucketGranularity(granularities[it]) }
        )
        Gap()
        ConsumptionChartCard(uiState.selectedBucketGranularity, uiState.activeBuckets, uiState)

        SectionHeader("Over time", note = uiState.selectedTimeRange.label)
        HistoryChartCard(
            title = "Flow rate",
            unit = rateUnit,
            timestampsMillis = timestamps,
            values = readings.map { uiState.convertFlowRate(it.flowRate) },
            emptyMessage = "No flow readings in this range"
        )
        Gap()
        HistoryChartCard(
            title = "Total volume",
            unit = uiState.volumeUnitLabel,
            timestampsMillis = timestamps,
            values = readings.map { uiState.convertVolume(it.totalVolume) },
            emptyMessage = "No volume readings in this range",
            fromZero = false
        )

        SectionHeader("Sessions")
        if (uiState.sessions.isEmpty()) {
            EmptyState("No sessions in this range", "Choose a longer time range to see earlier sessions.")
        } else {
            FlowMeterCard(modifier = Modifier.fillMaxWidth(), padded = false) {
                Column {
                    uiState.sessions.forEachIndexed { index, session ->
                        if (index > 0) HorizontalDivider(color = FlowMeterColors.Outline)
                        val isSelected = session.id == uiState.selectedSession?.id
                        SessionRow(
                            session = session,
                            uiState = uiState,
                            isSelected = isSelected,
                            onClick = { onSelectSession(session.id) }
                        )
                        if (isSelected) {
                            InfoRows(
                                sessionDetails(session, uiState),
                                Modifier
                                    .background(FlowMeterColors.Background)
                                    .padding(horizontal = 16.dp)
                            )
                        }
                    }
                }
            }
        }

        SectionHeader("Export")
        ExportSection(uiState, onBuildCsv, onBuildRawCsv, onBuildAlertsCsv, onBuildPdfData)
    }

    if (showRangePicker) {
        val pickerState = rememberDateRangePickerState()
        DatePickerDialog(
            onDismissRequest = { showRangePicker = false },
            confirmButton = {
                TextButton(
                    onClick = {
                        val start = pickerState.selectedStartDateMillis
                        val end = pickerState.selectedEndDateMillis
                        if (start != null && end != null) onSelectCustomRange(start, end + 86_399_000L)
                        showRangePicker = false
                    }
                ) { Text("Apply") }
            },
            dismissButton = {
                TextButton(onClick = { showRangePicker = false }) { Text("Cancel") }
            }
        ) {
            DateRangePicker(
                state = pickerState,
                title = {
                    Text(
                        text = "Select dates",
                        style = FlowMeterTypography.Label,
                        modifier = Modifier.padding(start = 24.dp, top = 24.dp)
                    )
                }
            )
        }
    }
}

@Composable
private fun ExportSection(
    uiState: FlowMeterUiState,
    onBuildCsv: () -> String,
    onBuildRawCsv: () -> String,
    onBuildAlertsCsv: () -> String,
    onBuildPdfData: () -> PdfReportData?
) {
    var result by remember { mutableStateOf<ExportResult?>(null) }
    val exporter = rememberReportExporter { result = it }

    fun exportCsv(name: String, csv: String, emptyMessage: String) {
        if (csv.isBlank()) result = ExportResult.Error(emptyMessage) else exporter.exportCsv(name, csv)
    }

    FlowMeterCard(modifier = Modifier.fillMaxWidth(), padded = false) {
        Column {
            LinkRow(
                title = "Summary report (PDF)",
                subtitle = "Totals, leak checks and recent sessions",
                onClick = {
                    val data = onBuildPdfData()
                    if (data == null) result = ExportResult.Error("There is no report data to export")
                    else exporter.exportPdf("flowmeter_summary", data)
                }
            )
            HorizontalDivider(color = FlowMeterColors.Outline)
            LinkRow(
                title = "Readings in this range (CSV)",
                subtitle = "${uiState.filteredAnalyticsReadings.size} rows",
                onClick = {
                    exportCsv("flowmeter_report", onBuildCsv(), "There are no readings in this range to export")
                }
            )
            HorizontalDivider(color = FlowMeterColors.Outline)
            LinkRow(
                title = "All sensor data (CSV)",
                subtitle = "${uiState.historicalReadings.size} rows",
                onClick = {
                    exportCsv("flowmeter_raw_sensor", onBuildRawCsv(), "There is no sensor data to export")
                }
            )
            HorizontalDivider(color = FlowMeterColors.Outline)
            LinkRow(
                title = "Alert history (CSV)",
                subtitle = "${uiState.alertHistory.size} rows",
                onClick = {
                    exportCsv("flowmeter_alerts", onBuildAlertsCsv(), "There are no alerts to export")
                }
            )
        }
    }

    result?.let {
        Gap()
        when (it) {
            is ExportResult.Success ->
                NoticeCard("Export saved", it.message, FlowMeterColors.Success, FlowIcons.CheckCircle)
            is ExportResult.Error ->
                NoticeCard("Export failed", it.message, FlowMeterColors.Danger, FlowIcons.Warning)
        }
    }
}
