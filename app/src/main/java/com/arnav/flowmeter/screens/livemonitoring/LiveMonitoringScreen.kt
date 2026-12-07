package com.arnav.flowmeter.screens.livemonitoring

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
import com.arnav.flowmeter.components.icons.DeviceSensorIcon
import com.arnav.flowmeter.components.icons.FlowWavesIcon
import com.arnav.flowmeter.components.icons.TrendingFlowIcon
import com.arnav.flowmeter.components.icons.WaterDropIcon
import com.arnav.flowmeter.components.icons.WifiIcon
import com.arnav.flowmeter.components.status.StatusChip
import com.arnav.flowmeter.components.status.TelemetryDataType
import com.arnav.flowmeter.components.status.TelemetryTagChip
import com.arnav.flowmeter.components.waves.HeaderAtmosphericWaves
import com.arnav.flowmeter.data.domain.FlowClassifier
import com.arnav.flowmeter.data.model.ConnectionState
import com.arnav.flowmeter.data.model.FlowCondition
import com.arnav.flowmeter.data.model.FlowDirection
import com.arnav.flowmeter.data.state.FlowMeterUiState
import kotlin.math.abs

@Composable
fun LiveMonitoringScreen(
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

    val directionColor = when (uiState.flowDirection) {
        FlowDirection.FORWARD -> Color(0xFF34D399)
        FlowDirection.REVERSE -> Color(0xFFF43F5E)
        FlowDirection.NONE -> FlowMeterColors.TextSecondary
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
                .padding(bottom = 150.dp) // Clearance for floating navigation
        ) {
            Spacer(modifier = Modifier.height(10.dp))

            // 1. TOP HEADER WITH BACK BUTTON & LIVE INDICATOR
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.weight(1f)
                ) {
                    CircularIconButton(
                        icon = { ChevronLeftIcon(size = 18.dp, tint = FlowMeterColors.TextPrimary) },
                        size = 38.dp,
                        onClick = onBackClick
                    )
                    Spacer(modifier = Modifier.width(12.dp))
                    Column {
                        Text(
                            text = "Live Monitoring",
                            style = FlowMeterTypography.GreetingName.copy(fontSize = 24.sp)
                        )
                        Text(
                            text = latest?.let {
                                "Updated ${FlowClassifier.formatLocalTime(it.timestampUtcMillis)}"
                            } ?: "Real-time flow sensor stream",
                            style = FlowMeterTypography.GreetingSubtext
                        )
                    }
                }

                StatusChip(
                    text = if (uiState.connectionState == ConnectionState.CONNECTED_RECEIVING) "LIVE" else flowStatusLabel,
                    accentColor = flowStatusColor,
                    showPulseDot = uiState.connectionState == ConnectionState.CONNECTED_RECEIVING
                )
            }

            Spacer(modifier = Modifier.height(10.dp))

            // 2. ATMOSPHERIC FLOWING WAVE
            HeaderAtmosphericWaves(
                modifier = Modifier.fillMaxWidth(),
                height = 28.dp
            )

            Spacer(modifier = Modifier.height(14.dp))

            // 3. MAIN LIVE GAUGE CARD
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
                                    .size(34.dp)
                                    .clip(CircleShape)
                                    .background(FlowMeterColors.DarkBlueIconBg),
                                contentAlignment = Alignment.Center
                            ) {
                                FlowWavesIcon(size = 18.dp, tint = flowStatusColor)
                            }
                            Spacer(modifier = Modifier.width(10.dp))
                            Text(
                                text = "Real-Time Flow Rate",
                                style = FlowMeterTypography.CardHeaderTitle
                            )
                        }

                        StatusChip(
                            text = flowStatusLabel,
                            accentColor = flowStatusColor,
                            showPulseDot = uiState.connectionState == ConnectionState.CONNECTED_RECEIVING
                        )
                    }

                    Spacer(modifier = Modifier.height(14.dp))

                    CircularFlowGauge(
                        size = 176.dp,
                        value = flowValueText,
                        unit = uiState.flowUnit.shortLabel,
                        progressFraction = gaugeProgress,
                        accentColor = flowStatusColor
                    )

                    Spacer(modifier = Modifier.height(12.dp))

                    Text(
                        text = when (uiState.connectionState) {
                            ConnectionState.CONNECTED_RECEIVING ->
                                "Streaming · ${FlowClassifier.formatLocalTime(latest?.timestampUtcMillis ?: 0L)}"
                            ConnectionState.CONNECTED_NO_FLOW ->
                                "Sensor online · Zero flow detected"
                            ConnectionState.STALE_DATA ->
                                "Stale stream · Last reading ${FlowClassifier.formatLocalTime(latest?.timestampUtcMillis ?: 0L)}"
                            ConnectionState.DISCONNECTED ->
                                "Device offline · Waiting for telemetry"
                            ConnectionState.DATABASE_ERROR ->
                                uiState.databaseError ?: "Database connection error"
                            else -> "Connecting to telemetry stream..."
                        },
                        style = FlowMeterTypography.CardFooterText.copy(
                            color = FlowMeterColors.TextSecondary,
                            fontSize = 12.sp
                        )
                    )
                }
            }

            Spacer(modifier = Modifier.height(14.dp))

            // 4. LIVE FLOW VISUALIZATION CHART
            LiveFlowRateChartCard(
                readings = uiState.liveReadings,
                isStale = isStale,
                isDisconnected = isDisconnected
            )

            Spacer(modifier = Modifier.height(14.dp))

            // 5. LIVE KINEMATICS & CUMULATIVE VOLUME (2x2 Grid)
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                DetailMetricCard(
                    title = "Flow Velocity",
                    value = if (latest != null && !isDisconnected) {
                        FlowClassifier.formatDecimal(uiState.currentFlowVelocityMs, 2)
                    } else "—",
                    unit = "m/s",
                    subtitle = "Pipe Ø ${FlowClassifier.formatDecimal(uiState.pipeDiameterMm, 0)} mm",
                    icon = { TrendingFlowIcon(size = 16.dp, tint = FlowMeterColors.CyanAccent) },
                    dataType = TelemetryDataType.CALCULATED,
                    modifier = Modifier.weight(1f)
                )

                DetailMetricCard(
                    title = "Total Volume",
                    value = latest?.let { FlowClassifier.formatDecimal(uiState.convertVolume(it.totalVolume), 1) } ?: "—",
                    unit = uiState.volumeUnitLabel,
                    subtitle = "Cumulative water",
                    icon = { WaterDropIcon(size = 16.dp, tint = FlowMeterColors.CyanAccent) },
                    dataType = TelemetryDataType.MEASURED,
                    modifier = Modifier.weight(1f)
                )
            }

            Spacer(modifier = Modifier.height(14.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                DetailMetricCard(
                    title = "Flow Direction",
                    value = uiState.flowDirection.label,
                    unit = "",
                    subtitle = if (uiState.flowDirection == FlowDirection.REVERSE) "Reverse alert!" else "Sensor polarity",
                    icon = { FlowWavesIcon(size = 16.dp, tint = directionColor) },
                    dataType = TelemetryDataType.MEASURED,
                    modifier = Modifier.weight(1f)
                )

                DetailMetricCard(
                    title = "Wi-Fi Signal",
                    value = latest?.rssiDbm?.toString() ?: "—",
                    unit = if (latest?.rssiDbm != null) "dBm" else "",
                    subtitle = if (latest?.rssiDbm != null) "ESP32 RSSI" else "Not reported",
                    icon = { WifiIcon(size = 16.dp, tint = FlowMeterColors.CyanAccent) },
                    dataType = TelemetryDataType.QUALITY,
                    modifier = Modifier.weight(1f)
                )
            }

            Spacer(modifier = Modifier.height(14.dp))

            // 6. LIVE SENSOR READINGS (pulseCount, pulseFrequencyHz, samplingIntervalSec)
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
                                DeviceSensorIcon(size = 16.dp, tint = FlowMeterColors.CyanAccent)
                            }
                            Spacer(modifier = Modifier.width(10.dp))
                            Text(
                                text = "Live Sensor Readings",
                                style = FlowMeterTypography.CardHeaderTitle
                            )
                        }

                        TelemetryTagChip(type = TelemetryDataType.MEASURED)
                    }

                    Spacer(modifier = Modifier.height(14.dp))

                    TelemetryRegisterRow(
                        label = "Pulse Count",
                        value = latest?.pulseCount?.toString() ?: "—",
                        unit = if (latest != null) "pulses" else "",
                        tag = TelemetryDataType.MEASURED
                    )
                    TelemetryRowDivider()
                    TelemetryRegisterRow(
                        label = "Pulse Frequency",
                        value = latest?.pulseFrequencyHz?.let { FlowClassifier.formatDecimal(it, 2) } ?: "—",
                        unit = if (latest?.pulseFrequencyHz != null) "Hz" else "",
                        tag = TelemetryDataType.MEASURED
                    )
                    TelemetryRowDivider()
                    TelemetryRegisterRow(
                        label = "Sampling Interval",
                        value = latest?.samplingIntervalSec?.let { FlowClassifier.formatDecimal(it, 2) }
                            ?: FlowClassifier.formatDecimal(uiState.samplingIntervalDefaultSec, 1),
                        unit = "sec",
                        tag = TelemetryDataType.DEVICE
                    )
                    TelemetryRowDivider()
                    TelemetryRegisterRow(
                        label = "Last Data Received",
                        value = latest?.let { FlowClassifier.formatLocalTime(it.timestampUtcMillis) } ?: "—",
                        tag = TelemetryDataType.QUALITY
                    )
                }
            }
        }
    }
}
