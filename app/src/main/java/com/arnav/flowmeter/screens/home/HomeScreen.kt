package com.arnav.flowmeter.screens.home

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
import androidx.compose.material3.Text
import androidx.compose.material3.ripple
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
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
import com.arnav.flowmeter.components.cards.CurrentFlowCard
import com.arnav.flowmeter.components.cards.DeviceConnectionCard
import com.arnav.flowmeter.components.cards.FlowMeterCard
import com.arnav.flowmeter.components.cards.SummaryMetricCard
import com.arnav.flowmeter.components.cards.TotalRuntimeCard
import com.arnav.flowmeter.components.charts.LiveFlowRateChartCard
import com.arnav.flowmeter.components.icons.BellIcon
import com.arnav.flowmeter.components.icons.ChevronRightIcon
import com.arnav.flowmeter.components.icons.FlowWavesIcon
import com.arnav.flowmeter.components.icons.SettingsGearIcon
import com.arnav.flowmeter.components.icons.TrendingFlowIcon
import com.arnav.flowmeter.components.icons.WaterDropIcon
import com.arnav.flowmeter.components.status.TelemetryDataType
import com.arnav.flowmeter.components.status.TelemetryTagChip
import com.arnav.flowmeter.components.waves.HeaderAtmosphericWaves
import com.arnav.flowmeter.data.domain.FlowClassifier
import com.arnav.flowmeter.data.model.AlertType
import com.arnav.flowmeter.data.model.ConnectionState
import com.arnav.flowmeter.data.model.FlowCondition
import com.arnav.flowmeter.data.state.FlowMeterUiState
import kotlin.math.abs

@Composable
fun HomeScreen(
    uiState: FlowMeterUiState,
    modifier: Modifier = Modifier,
    onNotificationsClick: () -> Unit = {},
    onSettingsClick: () -> Unit = {},
    onFlowDetailClick: () -> Unit = {},
    onVolumeDetailClick: () -> Unit = {},
    onSessionDetailClick: () -> Unit = {},
    onDeviceHealthClick: () -> Unit = {}
) {
    val scrollState = rememberScrollState()
    val latest = uiState.latestReading
    val isLive = uiState.connectionState == ConnectionState.CONNECTED_RECEIVING ||
        uiState.connectionState == ConnectionState.CONNECTED_NO_FLOW
    val isStale = uiState.connectionState == ConnectionState.STALE_DATA
    val isDisconnected = uiState.connectionState == ConnectionState.DISCONNECTED ||
        uiState.connectionState == ConnectionState.DATABASE_ERROR

    val flowStatusColor = when {
        uiState.connectionState == ConnectionState.LOADING -> FlowMeterColors.StatusWaitingText
        uiState.connectionState == ConnectionState.DATABASE_ERROR -> Color(0xFFF43F5E)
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
        isDisconnected || uiState.connectionState == ConnectionState.DATABASE_ERROR -> "—"
        latest == null -> "—"
        else -> FlowClassifier.formatDecimal(latest.flowRate, 2)
    }

    val gaugeProgress = if (isLive && latest != null) {
        (abs(latest.flowRate) / (uiState.thresholds.normalFlowMaxLpm * 1.5)).toFloat().coerceIn(0f, 1f)
    } else {
        0f
    }

    val flowFooterText = when (uiState.connectionState) {
        ConnectionState.LOADING -> "Connecting to telemetry stream..."
        ConnectionState.DATABASE_ERROR -> uiState.databaseError ?: "Database connection error"
        ConnectionState.DISCONNECTED -> if (latest != null) {
            "Offline · Last reading at ${FlowClassifier.formatLocalTime(latest.timestampUtcMillis)}"
        } else {
            "Waiting for ESP32 device readings"
        }
        ConnectionState.STALE_DATA -> "Stale sensor data · Last received ${FlowClassifier.formatLocalTime(latest?.timestampUtcMillis ?: 0L)}"
        ConnectionState.CONNECTED_NO_FLOW -> "Sensor online · Zero flow detected"
        ConnectionState.CONNECTED_RECEIVING -> "Live · Updated ${FlowClassifier.formatLocalTime(latest?.timestampUtcMillis ?: 0L)}"
        ConnectionState.NO_HISTORICAL_DATA -> "No historical readings recorded"
    }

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

            // 1. TOP HEADER: Logo + Action Controls
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    FlowMeterLogo(size = 36.dp, showContainer = true)
                    Spacer(modifier = Modifier.width(10.dp))
                    Text(
                        text = "FlowMeter",
                        style = FlowMeterTypography.AppBrandTitle
                    )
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

            // 2. TITLE SECTION
            Column(modifier = Modifier.fillMaxWidth()) {
                Text(
                    text = "Water Flow Overview",
                    style = FlowMeterTypography.GreetingName.copy(fontSize = 24.sp)
                )
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = uiState.device?.let { "${it.deviceName} · ${it.location}" }
                        ?: "Smart ESP32 water monitoring",
                    style = FlowMeterTypography.GreetingSubtext
                )
            }

            Spacer(modifier = Modifier.height(12.dp))

            HeaderAtmosphericWaves(
                modifier = Modifier.fillMaxWidth(),
                height = 28.dp
            )

            // 3. ACTIVE ALERT BANNER (if any valid alert is active)
            uiState.activeAlert?.let { alert ->
                Spacer(modifier = Modifier.height(14.dp))
                val alertColor = when (alert.type) {
                    AlertType.HIGH_FLOW,
                    AlertType.DEVICE_DISCONNECTED,
                    AlertType.CONTINUOUS_FLOW,
                    AlertType.SUDDEN_FLOW_SPIKE,
                    AlertType.REVERSE_FLOW -> Color(0xFFF43F5E)
                    AlertType.LOW_FLOW,
                    AlertType.SUDDEN_FLOW_DROP,
                    AlertType.NIGHT_CONSUMPTION -> Color(0xFFFBBF24)
                    AlertType.NO_FLOW -> FlowMeterColors.CyanAccent
                }
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(16.dp))
                        .background(alertColor.copy(alpha = 0.12f))
                        .border(1.dp, alertColor.copy(alpha = 0.40f), RoundedCornerShape(16.dp))
                        .clickable { onNotificationsClick() }
                        .padding(horizontal = 14.dp, vertical = 12.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = alert.title,
                                style = FlowMeterTypography.CardHeaderTitle.copy(
                                    fontSize = 13.sp,
                                    color = alertColor,
                                    fontWeight = FontWeight.SemiBold
                                )
                            )
                            Spacer(modifier = Modifier.height(2.dp))
                            Text(
                                text = alert.message,
                                style = FlowMeterTypography.CardFooterText.copy(
                                    fontSize = 11.sp,
                                    color = FlowMeterColors.TextPrimary
                                )
                            )
                        }
                        Spacer(modifier = Modifier.width(8.dp))
                        ChevronRightIcon(size = 14.dp, tint = alertColor)
                    }
                }
            }

            Spacer(modifier = Modifier.height(18.dp))

            // 4. CURRENT FLOW RATE & LIVE STATUS
            Text(
                text = "REAL-TIME FLOW",
                style = FlowMeterTypography.CardSectionTitle,
                color = FlowMeterColors.TextSecondary
            )
            Spacer(modifier = Modifier.height(10.dp))

            CurrentFlowCard(
                flowValueText = flowValueText,
                statusText = flowStatusLabel,
                statusColor = flowStatusColor,
                showPulseDot = uiState.connectionState == ConnectionState.CONNECTED_RECEIVING,
                gaugeProgress = gaugeProgress,
                footerText = flowFooterText,
                onClick = onFlowDetailClick
            )

            Spacer(modifier = Modifier.height(16.dp))

            // 5. LIVE FLOW-RATE GRAPH WITH TIMESTAMPS
            LiveFlowRateChartCard(
                readings = uiState.liveReadings,
                isStale = isStale,
                isDisconnected = isDisconnected
            )

            Spacer(modifier = Modifier.height(20.dp))

            // 6. PRIMARY METRICS BENTO GRID (Total Volume + Flow Status + Session Duration)
            Text(
                text = "PRIMARY METRICS",
                style = FlowMeterTypography.CardSectionTitle,
                color = FlowMeterColors.TextSecondary
            )
            Spacer(modifier = Modifier.height(10.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                SummaryMetricCard(
                    title = "Total Volume",
                    unit = uiState.volumeUnitLabel,
                    icon = { WaterDropIcon(size = 18.dp, tint = FlowMeterColors.CyanAccent) },
                    dataType = TelemetryDataType.MEASURED,
                    value = latest?.let { FlowClassifier.formatDecimal(uiState.convertVolume(it.totalVolume), 1) } ?: "—",
                    subtitle = "Cumulative total",
                    onClick = onVolumeDetailClick,
                    modifier = Modifier.weight(1f)
                )

                SummaryMetricCard(
                    title = "Flow Status",
                    unit = "",
                    icon = { FlowWavesIcon(size = 18.dp, tint = flowStatusColor) },
                    dataType = TelemetryDataType.CALCULATED,
                    value = flowStatusLabel,
                    subtitle = if (isStale) "Data older than ${uiState.thresholds.staleTimeoutSeconds}s"
                    else if (isDisconnected) "Check ESP32 Wi-Fi"
                    else "Threshold classified",
                    onClick = onFlowDetailClick,
                    modifier = Modifier.weight(1f)
                )
            }

            Spacer(modifier = Modifier.height(14.dp))

            // Today's Consumption, Average Flow Rate & Peak Flow Rate
            val hasTodayData = latest != null || uiState.historicalReadings.isNotEmpty()
            val unitLabel = uiState.flowUnit.shortLabel

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                SummaryMetricCard(
                    title = "Today's Water",
                    unit = uiState.volumeUnitLabel,
                    icon = { WaterDropIcon(size = 18.dp, tint = FlowMeterColors.CyanAccent) },
                    dataType = TelemetryDataType.CALCULATED,
                    value = if (hasTodayData) FlowClassifier.formatDecimal(uiState.convertVolume(uiState.todayConsumptionLiters), 1) else "—",
                    subtitle = "Today's consumption",
                    onClick = onVolumeDetailClick,
                    modifier = Modifier.weight(1f)
                )

                SummaryMetricCard(
                    title = "Avg Flow",
                    unit = unitLabel,
                    icon = { TrendingFlowIcon(size = 18.dp, tint = FlowMeterColors.CyanAccent) },
                    dataType = TelemetryDataType.CALCULATED,
                    value = if (hasTodayData) FlowClassifier.formatDecimal(uiState.convertFlowRate(uiState.todayAvgFlowRateLpm), 2) else "—",
                    subtitle = "Today (${uiState.flowUnit.label})",
                    onClick = onFlowDetailClick,
                    modifier = Modifier.weight(1f)
                )
            }

            Spacer(modifier = Modifier.height(14.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                SummaryMetricCard(
                    title = "Peak Flow",
                    unit = unitLabel,
                    icon = { FlowWavesIcon(size = 18.dp, tint = Color(0xFFFBBF24)) },
                    dataType = TelemetryDataType.CALCULATED,
                    value = if (hasTodayData) FlowClassifier.formatDecimal(uiState.convertFlowRate(uiState.todayPeakFlowRateLpm), 2) else "—",
                    subtitle = "Today max (${uiState.flowUnit.label})",
                    onClick = onFlowDetailClick,
                    modifier = Modifier.weight(1f)
                )

                SummaryMetricCard(
                    title = "Flow Velocity",
                    unit = "m/s",
                    icon = { TrendingFlowIcon(size = 18.dp, tint = Color(0xFF34D399)) },
                    dataType = TelemetryDataType.CALCULATED,
                    value = if (latest != null) FlowClassifier.formatDecimal(uiState.currentFlowVelocityMs, 2) else "—",
                    subtitle = "Direction: ${uiState.flowDirection.label}",
                    onClick = onFlowDetailClick,
                    modifier = Modifier.weight(1f)
                )
            }

            Spacer(modifier = Modifier.height(14.dp))

            TotalRuntimeCard(
                durationText = if (uiState.sessionDurationSeconds > 0L) {
                    FlowClassifier.formatDuration(uiState.sessionDurationSeconds)
                } else {
                    "—"
                },
                subtitleText = if (uiState.isMonitoringActive) {
                    "Monitoring Active · Current session"
                } else {
                    "Monitoring Inactive"
                },
                onClick = onSessionDetailClick
            )

            Spacer(modifier = Modifier.height(20.dp))

            // 7. DEVICE STATUS & RESEARCH LINK
            Text(
                text = "DEVICE STATUS",
                style = FlowMeterTypography.CardSectionTitle,
                color = FlowMeterColors.TextSecondary
            )
            Spacer(modifier = Modifier.height(10.dp))

            val deviceBadgeColor = when {
                isDisconnected -> Color(0xFFF43F5E)
                isStale -> Color(0xFFFBBF24)
                isLive -> Color(0xFF34D399)
                else -> FlowMeterColors.TextSecondary
            }

            val deviceSubtitle = buildString {
                append(if (uiState.isMonitoringActive) "Monitoring: Active" else "Monitoring: Inactive")
                if (latest != null) {
                    append(" · Last data: ")
                    append(FlowClassifier.formatLocalTime(latest.timestampUtcMillis))
                } else {
                    append(" · No data received yet")
                }
            }

            DeviceConnectionCard(
                deviceTitle = uiState.device?.deviceName ?: "ESP32 FlowMeter",
                statusSubtitle = deviceSubtitle,
                statusBadgeText = uiState.connectionState.label,
                statusBadgeColor = deviceBadgeColor,
                onConnectClick = onDeviceHealthClick
            )
        }
    }
}
