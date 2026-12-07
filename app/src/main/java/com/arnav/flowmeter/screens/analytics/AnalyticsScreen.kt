package com.arnav.flowmeter.screens.analytics

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.DateRangePicker
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberDateRangePickerState
import androidx.compose.material3.ripple
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.arnav.flowmeter.branding.colors.FlowMeterColors
import com.arnav.flowmeter.branding.logo.FlowMeterLogo
import com.arnav.flowmeter.branding.typography.FlowMeterTypography
import com.arnav.flowmeter.components.buttons.CircularIconButton
import com.arnav.flowmeter.components.buttons.TimeRangeSelector
import com.arnav.flowmeter.components.cards.DetailMetricCard
import com.arnav.flowmeter.components.cards.FlowMeterCard
import com.arnav.flowmeter.components.cards.TelemetryRegisterRow
import com.arnav.flowmeter.components.cards.TelemetryRowDivider
import com.arnav.flowmeter.components.charts.HistoricalSeriesChartCard
import com.arnav.flowmeter.components.icons.AnalyticsNavIcon
import com.arnav.flowmeter.components.icons.BellIcon
import com.arnav.flowmeter.components.icons.ClockIcon
import com.arnav.flowmeter.components.icons.HistoryIcon
import com.arnav.flowmeter.components.icons.SettingsGearIcon
import com.arnav.flowmeter.components.icons.TrendingFlowIcon
import com.arnav.flowmeter.components.icons.WaterDropIcon
import com.arnav.flowmeter.components.status.StatusChip
import com.arnav.flowmeter.components.status.TelemetryDataType
import com.arnav.flowmeter.components.waves.HeaderAtmosphericWaves
import com.arnav.flowmeter.data.domain.FlowClassifier
import com.arnav.flowmeter.data.model.AnalyticsTimeRange
import com.arnav.flowmeter.data.model.BucketGranularity
import com.arnav.flowmeter.data.model.PdfReportData
import com.arnav.flowmeter.data.model.VolumeBucket
import com.arnav.flowmeter.data.state.FlowMeterUiState
import com.arnav.flowmeter.utils.ExportResult
import com.arnav.flowmeter.utils.rememberReportExporter
import kotlin.math.max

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
    modifier: Modifier = Modifier,
    onNotificationsClick: () -> Unit = {},
    onSettingsClick: () -> Unit = {}
) {
    val scrollState = rememberScrollState()
    var showCustomRangePicker by remember { mutableStateOf(false) }
    var exportFeedback by remember { mutableStateOf<ExportResult?>(null) }

    val exporter = rememberReportExporter { result ->
        exportFeedback = result
    }

    val ranges = AnalyticsTimeRange.entries
    val selectedRangeIndex = ranges.indexOf(uiState.selectedTimeRange).coerceAtLeast(0)
    val granularities = BucketGranularity.entries
    val selectedGranularityIndex = granularities.indexOf(uiState.selectedBucketGranularity).coerceAtLeast(0)

    val readings = uiState.filteredAnalyticsReadings
    val summary = uiState.analyticsSummary
    val unitLabel = uiState.flowUnit.label
    val hasReadings = readings.isNotEmpty()
    val selectedSession = uiState.selectedSession

    val avgFlowText = if (hasReadings) {
        FlowClassifier.formatDecimal(uiState.convertFlowRate(summary.avgFlowRateLpm), 2)
    } else "—"
    val minFlowText = if (hasReadings) {
        FlowClassifier.formatDecimal(uiState.convertFlowRate(summary.minFlowRateLpm), 2)
    } else "—"
    val maxFlowText = if (hasReadings) {
        FlowClassifier.formatDecimal(uiState.convertFlowRate(summary.maxFlowRateLpm), 2)
    } else "—"

    val trendText = summary.consumptionTrendPercent?.let { pct ->
        val sign = if (pct >= 0.0) "+" else ""
        "$sign${FlowClassifier.formatDecimal(pct, 1)}%"
    } ?: "—"

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(FlowMeterColors.BackgroundDark)
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .verticalScroll(scrollState)
                .padding(horizontal = 20.dp)
                .padding(bottom = 150.dp)
        ) {
            Spacer(modifier = Modifier.height(12.dp))

            // 1. TOP HEADER
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    FlowMeterLogo(size = 36.dp, showContainer = true)
                    Spacer(modifier = Modifier.width(10.dp))
                    Text(text = "FlowMeter", style = FlowMeterTypography.AppBrandTitle)
                }

                Row(verticalAlignment = Alignment.CenterVertically) {
                    CircularIconButton(
                        icon = {
                            BellIcon(
                                size = 18.dp,
                                tint = FlowMeterColors.TextSecondary,
                                hasNotificationDot = uiState.activeAlert != null
                            )
                        },
                        size = 38.dp,
                        onClick = onNotificationsClick
                    )
                    Spacer(modifier = Modifier.width(10.dp))
                    CircularIconButton(
                        icon = { SettingsGearIcon(size = 18.dp, tint = FlowMeterColors.TextSecondary) },
                        size = 38.dp,
                        onClick = onSettingsClick
                    )
                }
            }

            Spacer(modifier = Modifier.height(18.dp))

            // 2. TITLE
            Text(text = "Analytics", style = FlowMeterTypography.GreetingName)
            Spacer(modifier = Modifier.height(4.dp))
            Text(
                text = "Historical consumption, flow statistics & report exports",
                style = FlowMeterTypography.GreetingSubtext
            )

            Spacer(modifier = Modifier.height(12.dp))
            HeaderAtmosphericWaves(modifier = Modifier.fillMaxWidth(), height = 28.dp)
            Spacer(modifier = Modifier.height(18.dp))

            // 3. TIME FILTERS (15m, 1h, 24h, 7d, Custom)
            Text(
                text = "TIME RANGE",
                style = FlowMeterTypography.CardSectionTitle,
                color = FlowMeterColors.TextSecondary
            )
            Spacer(modifier = Modifier.height(10.dp))

            TimeRangeSelector(
                options = ranges.map { it.label },
                selectedIndex = selectedRangeIndex,
                onSelect = { idx ->
                    val chosen = ranges[idx]
                    if (chosen == AnalyticsTimeRange.CUSTOM) {
                        showCustomRangePicker = true
                    } else {
                        onSelectTimeRange(chosen)
                    }
                }
            )

            if (uiState.selectedTimeRange == AnalyticsTimeRange.CUSTOM &&
                uiState.customRangeStartMillis != null &&
                uiState.customRangeEndMillis != null
            ) {
                Spacer(modifier = Modifier.height(8.dp))
                Text(
                    text = "Range: ${FlowClassifier.formatLocalShortDateTime(uiState.customRangeStartMillis)} – ${FlowClassifier.formatLocalShortDateTime(uiState.customRangeEndMillis)}",
                    style = FlowMeterTypography.CardFooterText.copy(fontSize = 11.sp),
                    color = FlowMeterColors.CyanAccent
                )
            }

            Spacer(modifier = Modifier.height(18.dp))

            // 4. HISTORICAL CONSUMPTION BAR CHART (Hourly / Daily / Weekly / Monthly)
            Text(
                text = "CONSUMPTION GRANULARITY",
                style = FlowMeterTypography.CardSectionTitle,
                color = FlowMeterColors.TextSecondary
            )
            Spacer(modifier = Modifier.height(10.dp))

            TimeRangeSelector(
                options = granularities.map { it.label },
                selectedIndex = selectedGranularityIndex,
                onSelect = { idx -> onSelectBucketGranularity(granularities[idx]) }
            )

            Spacer(modifier = Modifier.height(14.dp))

            ConsumptionBarChartCard(
                granularity = uiState.selectedBucketGranularity,
                buckets = uiState.activeBuckets,
                flowUnit = uiState.flowUnit
            )

            Spacer(modifier = Modifier.height(14.dp))

            // 5. FLOW RATE OVER TIME
            HistoricalSeriesChartCard(
                title = "Flow Rate Over Time",
                subtitle = "${readings.size} readings · ${uiState.selectedTimeRange.label}",
                unit = unitLabel,
                timestampsMillis = readings.map { it.timestampUtcMillis },
                values = readings.map { uiState.convertFlowRate(it.flowRate) },
                accentColor = FlowMeterColors.CyanAccent,
                emptyMessage = "No historical flow readings in selected range"
            )

            Spacer(modifier = Modifier.height(14.dp))

            // 6. TOTAL WATER VOLUME OVER TIME
            HistoricalSeriesChartCard(
                title = "Total Water Volume Over Time",
                subtitle = "Cumulative consumption",
                unit = "L",
                timestampsMillis = readings.map { it.timestampUtcMillis },
                values = readings.map { it.totalVolume },
                accentColor = Color(0xFF818CF8),
                emptyMessage = "No volume history in selected range"
            )

            Spacer(modifier = Modifier.height(20.dp))

            // 7. ANALYTICS SUMMARY (Average, Min, Max, Peak Usage, Frequency, Idle Time, Trend)
            Text(
                text = "ANALYTICS SUMMARY",
                style = FlowMeterTypography.CardSectionTitle,
                color = FlowMeterColors.TextSecondary
            )
            Spacer(modifier = Modifier.height(10.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                DetailMetricCard(
                    title = "Avg Flow Rate",
                    value = avgFlowText,
                    unit = unitLabel,
                    subtitle = "Period mean",
                    icon = { TrendingFlowIcon(size = 16.dp, tint = FlowMeterColors.CyanAccent) },
                    dataType = TelemetryDataType.CALCULATED,
                    modifier = Modifier.weight(1f)
                )

                DetailMetricCard(
                    title = "Max Flow Rate",
                    value = maxFlowText,
                    unit = unitLabel,
                    subtitle = "Peak observed",
                    icon = { WaterDropIcon(size = 16.dp, tint = FlowMeterColors.CyanAccent) },
                    dataType = TelemetryDataType.CALCULATED,
                    modifier = Modifier.weight(1f)
                )
            }

            Spacer(modifier = Modifier.height(14.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                DetailMetricCard(
                    title = "Min Flow Rate",
                    value = minFlowText,
                    unit = unitLabel,
                    subtitle = "Minimum observed",
                    icon = { HistoryIcon(size = 16.dp, tint = FlowMeterColors.CyanAccent) },
                    dataType = TelemetryDataType.CALCULATED,
                    modifier = Modifier.weight(1f)
                )

                DetailMetricCard(
                    title = "Consumption Trend",
                    value = trendText,
                    unit = "",
                    subtitle = "vs. prior period",
                    icon = { AnalyticsNavIcon(size = 16.dp, tint = FlowMeterColors.CyanAccent) },
                    dataType = TelemetryDataType.CALCULATED,
                    modifier = Modifier.weight(1f)
                )
            }

            Spacer(modifier = Modifier.height(14.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                DetailMetricCard(
                    title = "Usage Frequency",
                    value = "${summary.usageFrequencyCount}",
                    unit = "events",
                    subtitle = "${summary.activeSessionCount} active session(s)",
                    icon = { AnalyticsNavIcon(size = 16.dp, tint = FlowMeterColors.CyanAccent) },
                    dataType = TelemetryDataType.CALCULATED,
                    modifier = Modifier.weight(1f)
                )

                DetailMetricCard(
                    title = "Idle Time",
                    value = summary.idleTimeFormatted,
                    unit = "",
                    subtitle = "Zero-flow duration",
                    icon = { ClockIcon(size = 16.dp, tint = FlowMeterColors.CyanAccent) },
                    dataType = TelemetryDataType.CALCULATED,
                    modifier = Modifier.weight(1f)
                )
            }

            Spacer(modifier = Modifier.height(14.dp))

            FlowMeterCard(modifier = Modifier.fillMaxWidth()) {
                Column(modifier = Modifier.fillMaxWidth()) {
                    TelemetryRegisterRow(
                        label = "Peak Usage Time",
                        value = summary.peakUsageWindow
                    )
                    TelemetryRowDivider()
                    TelemetryRegisterRow(
                        label = "Total Period Volume",
                        value = FlowClassifier.formatDecimal(uiState.convertVolume(summary.totalVolumeLiters), 1),
                        unit = uiState.volumeUnitLabel
                    )
                    TelemetryRowDivider()
                    TelemetryRegisterRow(
                        label = "Selected Session Duration",
                        value = selectedSession?.let { FlowClassifier.formatDuration(it.durationSeconds) } ?: "—"
                    )
                }
            }

            Spacer(modifier = Modifier.height(20.dp))

            // 8. REPORTS & DATA EXPORTS
            Text(
                text = "REPORTS & EXPORTS",
                style = FlowMeterTypography.CardSectionTitle,
                color = FlowMeterColors.TextSecondary
            )
            Spacer(modifier = Modifier.height(10.dp))

            FlowMeterCard(modifier = Modifier.fillMaxWidth()) {
                Column(modifier = Modifier.fillMaxWidth()) {
                    Text(
                        text = "Save telemetry, alerts, and summary reports directly to device storage.",
                        style = FlowMeterTypography.CardFooterText.copy(fontSize = 12.sp),
                        color = FlowMeterColors.TextSecondary
                    )

                    Spacer(modifier = Modifier.height(14.dp))

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        ExportActionButton(
                            title = "Download CSV Report",
                            subtitle = "${readings.size} filtered rows",
                            isPrimary = true,
                            modifier = Modifier.weight(1f),
                            onClick = {
                                val csv = onBuildCsv()
                                if (csv.isBlank()) {
                                    exportFeedback = ExportResult.Error("No filtered telemetry available to export")
                                } else {
                                    exporter.exportCsv("flowmeter_report", csv)
                                }
                            }
                        )

                        ExportActionButton(
                            title = "Download PDF Report",
                            subtitle = "Summary & diagnostics",
                            isPrimary = true,
                            modifier = Modifier.weight(1f),
                            onClick = {
                                val pdfData = onBuildPdfData()
                                if (pdfData == null) {
                                    exportFeedback = ExportResult.Error("PDF report data is unavailable")
                                } else {
                                    exporter.exportPdf("flowmeter_summary", pdfData)
                                }
                            }
                        )
                    }

                    Spacer(modifier = Modifier.height(10.dp))

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        ExportActionButton(
                            title = "Alert Records CSV",
                            subtitle = "${uiState.alertHistory.size} alert(s)",
                            isPrimary = false,
                            modifier = Modifier.weight(1f),
                            onClick = {
                                val csv = onBuildAlertsCsv()
                                if (csv.isBlank()) {
                                    exportFeedback = ExportResult.Error("No alert history available to export")
                                } else {
                                    exporter.exportCsv("flowmeter_alerts", csv)
                                }
                            }
                        )

                        ExportActionButton(
                            title = "Raw Sensor Data",
                            subtitle = "${uiState.historicalReadings.size} total rows",
                            isPrimary = false,
                            modifier = Modifier.weight(1f),
                            onClick = {
                                val csv = onBuildRawCsv()
                                if (csv.isBlank()) {
                                    exportFeedback = ExportResult.Error("No raw sensor readings available to export")
                                } else {
                                    exporter.exportCsv("flowmeter_raw_sensor", csv)
                                }
                            }
                        )
                    }

                    exportFeedback?.let { feedback ->
                        Spacer(modifier = Modifier.height(12.dp))
                        val isError = feedback is ExportResult.Error
                        val statusColor = if (isError) Color(0xFFF87171) else Color(0xFF34D399)
                        val statusText = when (feedback) {
                            is ExportResult.Success -> feedback.message
                            is ExportResult.Error -> feedback.message
                        }
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(12.dp))
                                .background(statusColor.copy(alpha = 0.12f))
                                .border(1.dp, statusColor.copy(alpha = 0.35f), RoundedCornerShape(12.dp))
                                .padding(horizontal = 12.dp, vertical = 8.dp)
                        ) {
                            Text(
                                text = statusText,
                                style = FlowMeterTypography.CardFooterText.copy(fontSize = 11.sp),
                                color = statusColor
                            )
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(20.dp))

            // 9. MONITORING SESSIONS & COMPARISON
            Text(
                text = "MONITORING SESSIONS",
                style = FlowMeterTypography.CardSectionTitle,
                color = FlowMeterColors.TextSecondary
            )
            Spacer(modifier = Modifier.height(10.dp))

            if (uiState.sessions.isEmpty()) {
                FlowMeterCard(modifier = Modifier.fillMaxWidth()) {
                    Text(
                        text = "No monitoring sessions recorded in this time range.",
                        style = FlowMeterTypography.CardFooterText.copy(fontSize = 12.sp),
                        color = FlowMeterColors.TextMuted
                    )
                }
            } else {
                uiState.sessions.forEach { session ->
                    val isSelected = session.id == selectedSession?.id
                    FlowMeterCard(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(bottom = 10.dp)
                            .border(
                                width = if (isSelected) 1.5.dp else 0.dp,
                                color = if (isSelected) FlowMeterColors.CyanAccent else Color.Transparent,
                                shape = RoundedCornerShape(22.dp)
                            ),
                        onClick = { onSelectSession(session.id) }
                    ) {
                        Column(modifier = Modifier.fillMaxWidth()) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Text(
                                    text = session.label,
                                    style = FlowMeterTypography.CardHeaderTitle.copy(
                                        fontSize = 13.sp,
                                        fontWeight = FontWeight.SemiBold
                                    )
                                )
                                StatusChip(
                                    text = if (isSelected) "Selected" else "${session.readings.size} pts",
                                    accentColor = if (isSelected) FlowMeterColors.CyanAccent else FlowMeterColors.TextSecondary
                                )
                            }
                            Spacer(modifier = Modifier.height(10.dp))
                            TelemetryRegisterRow(
                                label = "Duration",
                                value = FlowClassifier.formatDuration(session.durationSeconds)
                            )
                            TelemetryRowDivider()
                            TelemetryRegisterRow(
                                label = "Session Volume",
                                value = FlowClassifier.formatDecimal(uiState.convertVolume(session.totalVolumeLiters), 1),
                                unit = uiState.volumeUnitLabel
                            )
                            TelemetryRowDivider()
                            TelemetryRegisterRow(
                                label = "Avg / Min / Max",
                                value = "${FlowClassifier.formatDecimal(uiState.convertFlowRate(session.avgFlowRate), 2)} / " +
                                    "${FlowClassifier.formatDecimal(uiState.convertFlowRate(session.minFlowRate), 2)} / " +
                                    FlowClassifier.formatDecimal(uiState.convertFlowRate(session.maxFlowRate), 2),
                                unit = unitLabel
                            )
                        }
                    }
                }
            }
        }
    }

    if (showCustomRangePicker) {
        val pickerState = rememberDateRangePickerState()
        DatePickerDialog(
            onDismissRequest = { showCustomRangePicker = false },
            confirmButton = {
                TextButton(
                    onClick = {
                        val start = pickerState.selectedStartDateMillis
                        val end = pickerState.selectedEndDateMillis
                        if (start != null && end != null) {
                            onSelectCustomRange(start, end + 86_399_000L)
                        }
                        showCustomRangePicker = false
                    }
                ) {
                    Text("Apply", color = FlowMeterColors.CyanAccent)
                }
            },
            dismissButton = {
                TextButton(onClick = { showCustomRangePicker = false }) {
                    Text("Cancel", color = FlowMeterColors.TextSecondary)
                }
            }
        ) {
            DateRangePicker(state = pickerState)
        }
    }
}

@Composable
private fun ConsumptionBarChartCard(
    granularity: BucketGranularity,
    buckets: List<VolumeBucket>,
    flowUnit: com.arnav.flowmeter.data.model.FlowUnit,
    modifier: Modifier = Modifier
) {
    val displayedBuckets = remember(buckets) { buckets.takeLast(12) }
    val totalBucketVolume = flowUnit.convertVolumeFromLiters(displayedBuckets.sumOf { it.volumeLiters })

    FlowMeterCard(
        modifier = modifier.fillMaxWidth(),
        cornerRadius = 22.dp
    ) {
        Column(modifier = Modifier.fillMaxWidth()) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Box(
                        modifier = Modifier
                            .size(32.dp)
                            .clip(CircleShape)
                            .background(FlowMeterColors.DarkBlueIconBg),
                        contentAlignment = Alignment.Center
                    ) {
                        WaterDropIcon(size = 16.dp, tint = FlowMeterColors.CyanAccent)
                    }
                    Spacer(modifier = Modifier.width(10.dp))
                    Column {
                        Text(
                            text = "${granularity.label} Consumption",
                            style = FlowMeterTypography.CardHeaderTitle.copy(fontSize = 14.sp)
                        )
                        Text(
                            text = "${displayedBuckets.size} bucket(s) · ${FlowClassifier.formatDecimal(totalBucketVolume, 1)} ${flowUnit.volumeShortLabel} total",
                            style = FlowMeterTypography.CardFooterText.copy(fontSize = 11.sp),
                            color = FlowMeterColors.TextSecondary
                        )
                    }
                }

                StatusChip(
                    text = flowUnit.volumeFullLabel,
                    accentColor = FlowMeterColors.CyanAccent
                )
            }

            Spacer(modifier = Modifier.height(14.dp))

            if (displayedBuckets.isEmpty()) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(130.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = "No ${granularity.label.lowercase()} consumption buckets available",
                        style = FlowMeterTypography.CardFooterText.copy(fontSize = 12.sp),
                        color = FlowMeterColors.TextMuted
                    )
                }
            } else {
                val maxVolume = max(0.1, (displayedBuckets.maxOfOrNull { it.volumeLiters } ?: 0.1) * 1.15)
                val barGradient = Brush.verticalGradient(
                    colors = listOf(FlowMeterColors.CyanAccent, FlowMeterColors.ElectricBlue)
                )

                Row(modifier = Modifier.fillMaxWidth()) {
                    Column(
                        modifier = Modifier
                            .height(130.dp)
                            .padding(end = 8.dp),
                        verticalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(
                            text = FlowClassifier.formatDecimal(maxVolume, 1),
                            style = FlowMeterTypography.CardFooterText.copy(fontSize = 10.sp),
                            color = FlowMeterColors.TextMuted
                        )
                        Text(
                            text = FlowClassifier.formatDecimal(maxVolume / 2.0, 1),
                            style = FlowMeterTypography.CardFooterText.copy(fontSize = 10.sp),
                            color = FlowMeterColors.TextMuted
                        )
                        Text(
                            text = "0.0",
                            style = FlowMeterTypography.CardFooterText.copy(fontSize = 10.sp),
                            color = FlowMeterColors.TextMuted
                        )
                    }

                    Canvas(
                        modifier = Modifier
                            .weight(1f)
                            .height(130.dp)
                    ) {
                        val w = size.width
                        val h = size.height
                        val gridColor = FlowMeterColors.CardBorderSubtle
                        for (i in 0..2) {
                            val gy = h * (i / 2f)
                            drawLine(
                                color = gridColor,
                                start = Offset(0f, gy),
                                end = Offset(w, gy),
                                strokeWidth = 1.dp.toPx()
                            )
                        }

                        val count = displayedBuckets.size
                        val slotWidth = w / count.toFloat()
                        val barWidth = (slotWidth * 0.56f).coerceIn(8.dp.toPx(), 28.dp.toPx())
                        val corner = CornerRadius(6.dp.toPx(), 6.dp.toPx())

                        displayedBuckets.forEachIndexed { index, bucket ->
                            val ratio = (bucket.volumeLiters / maxVolume).toFloat().coerceIn(0f, 1f)
                            val barHeight = max(3.dp.toPx(), h * ratio)
                            val left = index * slotWidth + (slotWidth - barWidth) / 2f
                            val top = h - barHeight
                            drawRoundRect(
                                brush = barGradient,
                                topLeft = Offset(left, top),
                                size = Size(barWidth, barHeight),
                                cornerRadius = corner
                            )
                        }
                    }
                }

                Spacer(modifier = Modifier.height(6.dp))

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(start = 32.dp),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    val firstLabel = displayedBuckets.first().label
                    val midLabel = if (displayedBuckets.size > 2) {
                        displayedBuckets[displayedBuckets.size / 2].label
                    } else ""
                    val lastLabel = if (displayedBuckets.size > 1) {
                        displayedBuckets.last().label
                    } else ""

                    Text(
                        text = firstLabel,
                        style = FlowMeterTypography.CardFooterText.copy(fontSize = 10.sp),
                        color = FlowMeterColors.TextMuted,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    if (midLabel.isNotEmpty()) {
                        Text(
                            text = midLabel,
                            style = FlowMeterTypography.CardFooterText.copy(fontSize = 10.sp),
                            color = FlowMeterColors.TextMuted,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    if (lastLabel.isNotEmpty()) {
                        Text(
                            text = lastLabel,
                            style = FlowMeterTypography.CardFooterText.copy(fontSize = 10.sp),
                            color = FlowMeterColors.TextMuted,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun ExportActionButton(
    title: String,
    subtitle: String,
    isPrimary: Boolean,
    modifier: Modifier = Modifier,
    onClick: () -> Unit
) {
    val backgroundModifier = if (isPrimary) {
        Modifier.background(FlowMeterColors.ConnectButtonBrush)
    } else {
        Modifier
            .background(FlowMeterColors.DarkBlueAction)
            .border(1.dp, FlowMeterColors.CardBorderSubtle, RoundedCornerShape(16.dp))
    }

    Box(
        modifier = modifier
            .clip(RoundedCornerShape(16.dp))
            .then(backgroundModifier)
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = ripple(color = FlowMeterColors.CyanAccent.copy(alpha = 0.25f)),
                onClick = onClick
            )
            .padding(horizontal = 12.dp, vertical = 12.dp)
    ) {
        Column(modifier = Modifier.fillMaxWidth()) {
            Text(
                text = title,
                style = FlowMeterTypography.CardHeaderTitle.copy(
                    fontSize = 12.sp,
                    fontWeight = FontWeight.SemiBold
                ),
                color = Color.White,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Spacer(modifier = Modifier.height(2.dp))
            Text(
                text = subtitle,
                style = FlowMeterTypography.CardFooterText.copy(fontSize = 10.sp),
                color = if (isPrimary) Color.White.copy(alpha = 0.8f) else FlowMeterColors.TextSecondary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}
