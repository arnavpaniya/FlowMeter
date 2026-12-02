package com.arnav.flowmeter.screens.analytics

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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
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
import com.arnav.flowmeter.components.icons.ChevronRightIcon
import com.arnav.flowmeter.components.icons.ClockIcon
import com.arnav.flowmeter.components.icons.HistoryIcon
import com.arnav.flowmeter.components.icons.SettingsGearIcon
import com.arnav.flowmeter.components.icons.TrendingFlowIcon
import com.arnav.flowmeter.components.icons.WaterDropIcon
import com.arnav.flowmeter.components.status.StatusChip
import com.arnav.flowmeter.components.status.TelemetryDataType
import com.arnav.flowmeter.components.status.TelemetryTagChip
import com.arnav.flowmeter.components.waves.HeaderAtmosphericWaves
import com.arnav.flowmeter.data.domain.FlowClassifier
import com.arnav.flowmeter.data.model.AnalyticsTimeRange
import com.arnav.flowmeter.data.state.FlowMeterUiState

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AnalyticsScreen(
    uiState: FlowMeterUiState = FlowMeterUiState(),
    onSelectTimeRange: (AnalyticsTimeRange) -> Unit = {},
    onSelectCustomRange: (Long, Long) -> Unit = { _, _ -> },
    onSelectSession: (String) -> Unit = {},
    modifier: Modifier = Modifier,
    onNotificationsClick: () -> Unit = {},
    onSettingsClick: () -> Unit = {}
) {
    val scrollState = rememberScrollState()
    var showCustomRangePicker by remember { mutableStateOf(false) }

    val ranges = AnalyticsTimeRange.entries
    val selectedRangeIndex = ranges.indexOf(uiState.selectedTimeRange).coerceAtLeast(0)
    val readings = uiState.filteredAnalyticsReadings

    val avgFlow = if (readings.isNotEmpty()) readings.map { it.flowRate }.average() else null
    val minFlow = readings.minOfOrNull { it.flowRate }
    val maxFlow = readings.maxOfOrNull { it.flowRate }
    val selectedSession = uiState.selectedSession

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
                text = "Historical flow trends, volume & session comparison",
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

            Spacer(modifier = Modifier.height(16.dp))

            // 4. FLOW RATE OVER TIME
            HistoricalSeriesChartCard(
                title = "Flow Rate Over Time",
                subtitle = "${readings.size} readings · ${uiState.selectedTimeRange.label}",
                unit = "L/min",
                timestampsMillis = readings.map { it.timestampUtcMillis },
                values = readings.map { it.flowRate },
                accentColor = FlowMeterColors.CyanAccent,
                emptyMessage = "No historical flow readings in selected range"
            )

            Spacer(modifier = Modifier.height(14.dp))

            // 5. TOTAL WATER VOLUME OVER TIME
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

            // 6. FLOW STATISTICS (Average, Min, Max, Session Duration)
            Text(
                text = "FLOW STATISTICS",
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
                    value = avgFlow?.let { FlowClassifier.formatDecimal(it, 2) } ?: "—",
                    unit = "L/min",
                    subtitle = "Period mean",
                    icon = { TrendingFlowIcon(size = 16.dp, tint = FlowMeterColors.CyanAccent) },
                    dataType = TelemetryDataType.CALCULATED,
                    modifier = Modifier.weight(1f)
                )

                DetailMetricCard(
                    title = "Max Flow Rate",
                    value = maxFlow?.let { FlowClassifier.formatDecimal(it, 2) } ?: "—",
                    unit = "L/min",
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
                    value = minFlow?.let { FlowClassifier.formatDecimal(it, 2) } ?: "—",
                    unit = "L/min",
                    subtitle = "Minimum observed",
                    icon = { HistoryIcon(size = 16.dp, tint = FlowMeterColors.CyanAccent) },
                    dataType = TelemetryDataType.CALCULATED,
                    modifier = Modifier.weight(1f)
                )

                DetailMetricCard(
                    title = "Session Duration",
                    value = selectedSession?.let { FlowClassifier.formatDuration(it.durationSeconds) } ?: "—",
                    unit = "",
                    subtitle = "${uiState.sessions.size} session(s)",
                    icon = { ClockIcon(size = 16.dp, tint = FlowMeterColors.CyanAccent) },
                    dataType = TelemetryDataType.CALCULATED,
                    modifier = Modifier.weight(1f)
                )
            }

            Spacer(modifier = Modifier.height(20.dp))

            // 7. MONITORING SESSIONS & COMPARISON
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
                                value = FlowClassifier.formatDecimal(session.totalVolumeLiters, 2),
                                unit = "L"
                            )
                            TelemetryRowDivider()
                            TelemetryRegisterRow(
                                label = "Avg / Min / Max",
                                value = "${FlowClassifier.formatDecimal(session.avgFlowRate, 2)} / " +
                                    "${FlowClassifier.formatDecimal(session.minFlowRate, 2)} / " +
                                    FlowClassifier.formatDecimal(session.maxFlowRate, 2),
                                unit = "L/min"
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
