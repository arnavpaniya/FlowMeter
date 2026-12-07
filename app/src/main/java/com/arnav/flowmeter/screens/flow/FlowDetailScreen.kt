package com.arnav.flowmeter.screens.flow

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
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
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.arnav.flowmeter.branding.colors.FlowMeterColors
import com.arnav.flowmeter.branding.typography.FlowMeterTypography
import com.arnav.flowmeter.components.buttons.CircularIconButton
import com.arnav.flowmeter.components.cards.CircularFlowGauge
import com.arnav.flowmeter.components.cards.DetailMetricCard
import com.arnav.flowmeter.components.cards.FlowMeterCard
import com.arnav.flowmeter.components.cards.TelemetryRegisterRow
import com.arnav.flowmeter.components.cards.TelemetryRowDivider
import com.arnav.flowmeter.components.charts.LiveFlowRateChartCard
import com.arnav.flowmeter.components.icons.ChevronLeftIcon
import com.arnav.flowmeter.components.icons.ClockIcon
import com.arnav.flowmeter.components.icons.FlowWavesIcon
import com.arnav.flowmeter.components.icons.HistoryIcon
import com.arnav.flowmeter.components.icons.ShieldSecurityIcon
import com.arnav.flowmeter.components.icons.TrendingFlowIcon
import com.arnav.flowmeter.components.status.StatusChip
import com.arnav.flowmeter.components.status.TelemetryDataType
import com.arnav.flowmeter.components.status.TelemetryTagChip
import com.arnav.flowmeter.components.waves.HeaderAtmosphericWaves
import com.arnav.flowmeter.data.domain.FlowClassifier
import com.arnav.flowmeter.data.model.ConnectionState
import com.arnav.flowmeter.data.model.FlowCondition
import com.arnav.flowmeter.data.state.FlowMeterUiState
import kotlin.math.abs

@Composable
fun FlowDetailScreen(
    uiState: FlowMeterUiState = FlowMeterUiState(),
    modifier: Modifier = Modifier,
    onBackClick: () -> Unit = {}
) {
    BackHandler(onBack = onBackClick)
    val scrollState = rememberScrollState()
    val latest = uiState.latestReading
    val isLive = uiState.connectionState == ConnectionState.CONNECTED_RECEIVING ||
        uiState.connectionState == ConnectionState.CONNECTED_NO_FLOW
    val isStale = uiState.connectionState == ConnectionState.STALE_DATA
    val isDisconnected = uiState.connectionState == ConnectionState.DISCONNECTED ||
        uiState.connectionState == ConnectionState.DATABASE_ERROR

    val flowStatusColor = when {
        uiState.connectionState == ConnectionState.LOADING -> FlowMeterColors.StatusWaitingText
        isDisconnected -> Color(0xFFF43F5E)
        isStale -> Color(0xFFFBBF24)
        uiState.flowCondition == FlowCondition.HIGH -> Color(0xFFF43F5E)
        uiState.flowCondition == FlowCondition.LOW -> Color(0xFFFBBF24)
        uiState.flowCondition == FlowCondition.NO_FLOW -> FlowMeterColors.TextSecondary
        uiState.flowCondition == FlowCondition.NORMAL -> Color(0xFF34D399)
        else -> FlowMeterColors.StatusWaitingText
    }

    val flowStatusLabel = when {
        uiState.connectionState == ConnectionState.LOADING -> "Connecting"
        uiState.connectionState == ConnectionState.DATABASE_ERROR -> "DB Error"
        isDisconnected -> "Disconnected"
        isStale -> "Stale Data"
        else -> uiState.flowCondition.label
    }

    val flowValueText = when {
        isDisconnected || latest == null -> "—"
        else -> FlowClassifier.formatDecimal(uiState.convertFlowRate(latest.flowRate), 2)
    }

    val gaugeProgress = if (isLive && latest != null) {
        (abs(latest.flowRate) / (uiState.thresholds.normalFlowMaxLpm * 1.5)).toFloat().coerceIn(0f, 1f)
    } else {
        0f
    }

    val liveRates = uiState.liveReadings.map { abs(it.flowRate) }
    val hasLiveStats = liveRates.isNotEmpty()
    val avgRate = if (hasLiveStats) liveRates.average() else uiState.todayAvgFlowRateLpm
    val peakRate = if (hasLiveStats) (liveRates.maxOrNull() ?: 0.0) else uiState.todayPeakFlowRateLpm
    val minRate = if (hasLiveStats) (liveRates.minOrNull() ?: 0.0) else 0.0
    val unitShort = uiState.flowUnit.shortLabel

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
                .padding(bottom = 150.dp) // Clearance for floating navigation
        ) {
            Spacer(modifier = Modifier.height(10.dp))

            // 1. TOP HEADER WITH BACK BUTTON
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                CircularIconButton(
                    icon = { ChevronLeftIcon(size = 18.dp, tint = FlowMeterColors.TextPrimary) },
                    size = 38.dp,
                    onClick = onBackClick
                )
                Spacer(modifier = Modifier.width(12.dp))
                Column {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(
                            text = "Current Flow",
                            style = FlowMeterTypography.GreetingName.copy(fontSize = 22.sp)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        TelemetryTagChip(type = TelemetryDataType.MEASURED)
                    }
                    Text(
                        text = "Real-time fluid dynamics & rate statistics",
                        style = FlowMeterTypography.GreetingSubtext
                    )
                }
            }

            Spacer(modifier = Modifier.height(10.dp))

            // 2. ATMOSPHERIC FLOWING WAVE
            HeaderAtmosphericWaves(
                modifier = Modifier.fillMaxWidth(),
                height = 28.dp
            )

            Spacer(modifier = Modifier.height(14.dp))

            // 3. HERO FLOW GAUGE CARD
            FlowMeterCard(
                modifier = Modifier.fillMaxWidth(),
                cornerRadius = 24.dp
            ) {
                Column(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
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
                                FlowWavesIcon(size = 18.dp, tint = flowStatusColor)
                            }
                            Spacer(modifier = Modifier.width(10.dp))
                            Text(
                                text = "Instantaneous Rate",
                                style = FlowMeterTypography.CardHeaderTitle
                            )
                        }

                        StatusChip(
                            text = flowStatusLabel,
                            accentColor = flowStatusColor,
                            showPulseDot = uiState.connectionState == ConnectionState.CONNECTED_RECEIVING
                        )
                    }

                    Spacer(modifier = Modifier.height(16.dp))

                    CircularFlowGauge(
                        size = 180.dp,
                        value = flowValueText,
                        unit = unitShort,
                        progressFraction = gaugeProgress,
                        accentColor = flowStatusColor
                    )

                    Spacer(modifier = Modifier.height(12.dp))

                    Text(
                        text = when (uiState.connectionState) {
                            ConnectionState.CONNECTED_RECEIVING ->
                                "Live · Velocity ${FlowClassifier.formatDecimal(uiState.currentFlowVelocityMs, 2)} m/s (${uiState.flowDirection.label})"
                            ConnectionState.CONNECTED_NO_FLOW ->
                                "Sensor online · Zero flow detected"
                            ConnectionState.STALE_DATA ->
                                "Stale sensor data · Last received ${FlowClassifier.formatLocalTime(latest?.timestampUtcMillis ?: 0L)}"
                            ConnectionState.DISCONNECTED ->
                                "Offline · Waiting for ESP32 telemetry"
                            ConnectionState.DATABASE_ERROR ->
                                uiState.databaseError ?: "Database connection error"
                            else -> "Waiting for device telemetry..."
                        },
                        style = FlowMeterTypography.CardFooterText.copy(
                            color = FlowMeterColors.TextSecondary,
                            fontSize = 12.sp
                        )
                    )
                }
            }

            Spacer(modifier = Modifier.height(14.dp))

            // 4. LIVE FLOW TREND CHART CARD
            LiveFlowRateChartCard(
                readings = uiState.liveReadings,
                isStale = isStale,
                isDisconnected = isDisconnected
            )

            Spacer(modifier = Modifier.height(14.dp))

            // 5. FLOW STATISTICS (2x2 Grid)
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                DetailMetricCard(
                    title = "Average Flow",
                    value = if (hasLiveStats || latest != null) {
                        FlowClassifier.formatDecimal(uiState.convertFlowRate(avgRate), 2)
                    } else "—",
                    unit = unitShort,
                    subtitle = if (hasLiveStats) "Live window mean" else "Today mean",
                    icon = { HistoryIcon(size = 16.dp, tint = FlowMeterColors.CyanAccent) },
                    dataType = TelemetryDataType.CALCULATED,
                    modifier = Modifier.weight(1f)
                )

                DetailMetricCard(
                    title = "Peak Flow",
                    value = if (hasLiveStats || latest != null) {
                        FlowClassifier.formatDecimal(uiState.convertFlowRate(peakRate), 2)
                    } else "—",
                    unit = unitShort,
                    subtitle = "Max observed",
                    icon = { TrendingFlowIcon(size = 16.dp, tint = FlowMeterColors.CyanAccent) },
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
                    title = "Minimum Flow",
                    value = if (hasLiveStats) {
                        FlowClassifier.formatDecimal(uiState.convertFlowRate(minRate), 2)
                    } else "—",
                    unit = unitShort,
                    subtitle = "Low baseline",
                    icon = { FlowWavesIcon(size = 16.dp, tint = FlowMeterColors.CyanAccent) },
                    dataType = TelemetryDataType.CALCULATED,
                    modifier = Modifier.weight(1f)
                )

                DetailMetricCard(
                    title = "Active Session",
                    value = if (uiState.sessionDurationSeconds > 0L) {
                        FlowClassifier.formatDuration(uiState.sessionDurationSeconds)
                    } else "—",
                    unit = "",
                    subtitle = if (uiState.isMonitoringActive) "Monitoring active" else "Session duration",
                    icon = { ClockIcon(size = 16.dp, tint = FlowMeterColors.CyanAccent) },
                    dataType = TelemetryDataType.CALCULATED,
                    modifier = Modifier.weight(1f)
                )
            }

            Spacer(modifier = Modifier.height(14.dp))

            // 6. READING QUALITY & SAMPLING INFORMATION CARD
            FlowMeterCard(modifier = Modifier.fillMaxWidth()) {
                Column(modifier = Modifier.fillMaxWidth()) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Box(
                                modifier = Modifier
                                    .size(30.dp)
                                    .clip(CircleShape)
                                    .background(FlowMeterColors.DarkBlueIconBg),
                                contentAlignment = Alignment.Center
                            ) {
                                ShieldSecurityIcon(size = 16.dp, tint = FlowMeterColors.CyanAccent)
                            }
                            Spacer(modifier = Modifier.width(10.dp))
                            Text(
                                text = "Reading Quality & Hardware",
                                style = FlowMeterTypography.CardHeaderTitle
                            )
                        }

                        TelemetryTagChip(type = TelemetryDataType.QUALITY)
                    }

                    Spacer(modifier = Modifier.height(14.dp))

                    TelemetryRegisterRow(
                        label = "Sampling Interval",
                        value = latest?.samplingIntervalSec?.let { FlowClassifier.formatDecimal(it, 2) }
                            ?: FlowClassifier.formatDecimal(uiState.samplingIntervalDefaultSec, 1),
                        unit = "sec",
                        tag = TelemetryDataType.DEVICE
                    )
                    TelemetryRowDivider()
                    TelemetryRegisterRow(
                        label = "Last Sample Timestamp",
                        value = latest?.let { FlowClassifier.formatLocalTime(it.timestampUtcMillis) } ?: "—",
                        tag = TelemetryDataType.QUALITY
                    )
                    TelemetryRowDivider()
                    TelemetryRegisterRow(
                        label = "Sensor Stream Integrity",
                        value = uiState.connectionState.label,
                        tag = TelemetryDataType.QUALITY
                    )
                    TelemetryRowDivider()
                    TelemetryRegisterRow(
                        label = "Flow Velocity & Direction",
                        value = if (latest != null) {
                            "${FlowClassifier.formatDecimal(uiState.currentFlowVelocityMs, 2)} m/s · ${uiState.flowDirection.label}"
                        } else "—",
                        tag = TelemetryDataType.CALCULATED
                    )
                }
            }
        }
    }
}
