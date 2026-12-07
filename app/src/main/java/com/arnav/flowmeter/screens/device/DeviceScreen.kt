package com.arnav.flowmeter.screens.device

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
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
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text
import androidx.compose.material3.ripple
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.arnav.flowmeter.branding.colors.FlowMeterColors
import com.arnav.flowmeter.branding.typography.FlowMeterTypography
import com.arnav.flowmeter.components.buttons.CircularIconButton
import com.arnav.flowmeter.components.cards.DeviceConnectionCard
import com.arnav.flowmeter.components.cards.FlowMeterCard
import com.arnav.flowmeter.components.cards.TelemetryRegisterRow
import com.arnav.flowmeter.components.cards.TelemetryRowDivider
import com.arnav.flowmeter.components.icons.ChevronLeftIcon
import com.arnav.flowmeter.components.icons.ChevronRightIcon
import com.arnav.flowmeter.components.icons.HistoryIcon
import com.arnav.flowmeter.components.icons.InfoSquareIcon
import com.arnav.flowmeter.components.icons.ShieldCheckIcon
import com.arnav.flowmeter.components.icons.WaterDropIcon
import com.arnav.flowmeter.components.icons.WifiIcon
import com.arnav.flowmeter.components.status.TelemetryDataType
import com.arnav.flowmeter.components.status.TelemetryTagChip
import com.arnav.flowmeter.components.waves.HeaderAtmosphericWaves
import com.arnav.flowmeter.data.domain.FlowClassifier
import com.arnav.flowmeter.data.model.ConnectionState
import com.arnav.flowmeter.data.state.FlowMeterUiState

@Composable
fun DeviceScreen(
    uiState: FlowMeterUiState = FlowMeterUiState(),
    modifier: Modifier = Modifier,
    onBackClick: () -> Unit = {},
    onRefreshClick: () -> Unit = {}
) {
    BackHandler(onBack = onBackClick)
    val scrollState = rememberScrollState()
    val latest = uiState.latestReading
    val device = uiState.device

    val badgeColor = when (uiState.connectionState) {
        ConnectionState.CONNECTED_RECEIVING -> Color(0xFF34D399)
        ConnectionState.CONNECTED_NO_FLOW -> FlowMeterColors.CyanAccent
        ConnectionState.STALE_DATA -> Color(0xFFFBBF24)
        ConnectionState.DISCONNECTED, ConnectionState.DATABASE_ERROR -> Color(0xFFF43F5E)
        else -> FlowMeterColors.TextSecondary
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
            Spacer(modifier = Modifier.height(10.dp))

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
                            text = "Device Status",
                            style = FlowMeterTypography.GreetingName.copy(fontSize = 22.sp)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        TelemetryTagChip(type = TelemetryDataType.DEVICE)
                    }
                    Text(
                        text = "ESP32 Wi-Fi & Supabase telemetry link",
                        style = FlowMeterTypography.GreetingSubtext
                    )
                }
            }

            Spacer(modifier = Modifier.height(10.dp))
            HeaderAtmosphericWaves(modifier = Modifier.fillMaxWidth(), height = 28.dp)
            Spacer(modifier = Modifier.height(14.dp))

            DeviceConnectionCard(
                deviceTitle = device?.deviceName ?: "ESP32 FlowMeter",
                statusSubtitle = if (uiState.isMonitoringActive) {
                    "Monitoring Active · ${device?.location ?: "Unassigned"}"
                } else {
                    "Monitoring Inactive · ${uiState.connectionState.label}"
                },
                statusBadgeText = uiState.connectionState.label,
                statusBadgeColor = badgeColor,
                onConnectClick = onRefreshClick
            )

            Spacer(modifier = Modifier.height(14.dp))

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
                                    .size(32.dp)
                                    .clip(CircleShape)
                                    .background(FlowMeterColors.DarkBlueIconBg),
                                contentAlignment = Alignment.Center
                            ) {
                                InfoSquareIcon(size = 18.dp, tint = FlowMeterColors.CyanAccent)
                            }
                            Spacer(modifier = Modifier.width(10.dp))
                            Text(text = "Device Identity", style = FlowMeterTypography.CardHeaderTitle)
                        }
                        TelemetryTagChip(type = TelemetryDataType.DEVICE)
                    }

                    Spacer(modifier = Modifier.height(14.dp))
                    TelemetryRegisterRow(label = "Device Name", value = device?.deviceName ?: "—", tag = TelemetryDataType.DEVICE)
                    TelemetryRowDivider()
                    TelemetryRegisterRow(label = "Location", value = device?.location ?: "—", tag = TelemetryDataType.DEVICE)
                    TelemetryRowDivider()
                    TelemetryRegisterRow(
                        label = "Device ID",
                        value = device?.deviceId ?: "—",
                        tag = TelemetryDataType.DEVICE
                    )
                    TelemetryRowDivider()
                    TelemetryRegisterRow(
                        label = "Device Status",
                        value = when (device?.status) {
                            true -> "Active"
                            false -> "Inactive"
                            null -> "—"
                        },
                        tag = TelemetryDataType.DEVICE
                    )
                    TelemetryRowDivider()
                    TelemetryRegisterRow(
                        label = "Sensor Health",
                        value = uiState.sensorHealthLabel,
                        tag = TelemetryDataType.QUALITY
                    )
                    TelemetryRowDivider()
                    TelemetryRegisterRow(
                        label = "Calibration Status",
                        value = uiState.calibrationStatusLabel,
                        tag = TelemetryDataType.DEVICE
                    )
                }
            }

            Spacer(modifier = Modifier.height(14.dp))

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
                                    .size(32.dp)
                                    .clip(CircleShape)
                                    .background(FlowMeterColors.DarkBlueIconBg),
                                contentAlignment = Alignment.Center
                            ) {
                                WifiIcon(size = 18.dp, tint = FlowMeterColors.CyanAccent)
                            }
                            Spacer(modifier = Modifier.width(10.dp))
                            Text(text = "Device Health & Telemetry", style = FlowMeterTypography.CardHeaderTitle)
                        }
                        TelemetryTagChip(type = TelemetryDataType.QUALITY)
                    }

                    Spacer(modifier = Modifier.height(14.dp))
                    TelemetryRegisterRow(
                        label = "Connection State",
                        value = uiState.connectionState.label,
                        tag = TelemetryDataType.QUALITY
                    )
                    TelemetryRowDivider()
                    TelemetryRegisterRow(
                        label = "Wi-Fi Signal Strength",
                        value = latest?.rssiDbm?.toString() ?: "—",
                        unit = if (latest?.rssiDbm != null) "dBm" else "",
                        tag = TelemetryDataType.DEVICE
                    )
                    TelemetryRowDivider()
                    TelemetryRegisterRow(
                        label = "Supply Voltage",
                        value = latest?.supplyVoltageV?.let { FlowClassifier.formatDecimal(it, 2) } ?: "—",
                        unit = if (latest?.supplyVoltageV != null) "V" else "",
                        tag = TelemetryDataType.DEVICE
                    )
                    TelemetryRowDivider()
                    TelemetryRegisterRow(
                        label = "Battery Level",
                        value = latest?.batteryPercent?.toString() ?: "—",
                        unit = if (latest?.batteryPercent != null) "%" else "",
                        tag = TelemetryDataType.DEVICE
                    )
                    TelemetryRowDivider()
                    TelemetryRegisterRow(
                        label = "Device Uptime",
                        value = latest?.uptimeSec?.let { formatUptime(it) } ?: "—",
                        tag = TelemetryDataType.DEVICE
                    )
                    TelemetryRowDivider()
                    TelemetryRegisterRow(
                        label = "Firmware Version",
                        value = latest?.firmwareVersion ?: "—",
                        tag = TelemetryDataType.DEVICE
                    )
                    TelemetryRowDivider()
                    TelemetryRegisterRow(
                        label = "Last Synchronization Time",
                        value = latest?.let { FlowClassifier.formatLocalFullDateTime(it.timestampUtcMillis) } ?: "—",
                        tag = TelemetryDataType.QUALITY
                    )
                    TelemetryRowDivider()
                    TelemetryRegisterRow(
                        label = "Stale Timeout",
                        value = uiState.thresholds.staleTimeoutSeconds.toString(),
                        unit = "s",
                        tag = TelemetryDataType.DEVICE
                    )
                }
            }

            Spacer(modifier = Modifier.height(14.dp))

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
                                    .size(32.dp)
                                    .clip(CircleShape)
                                    .background(FlowMeterColors.DarkBlueIconBg),
                                contentAlignment = Alignment.Center
                            ) {
                                WaterDropIcon(size = 18.dp, tint = FlowMeterColors.CyanAccent)
                            }
                            Spacer(modifier = Modifier.width(10.dp))
                            Text(text = "Water Parameters (Optional Sensors)", style = FlowMeterTypography.CardHeaderTitle)
                        }
                        TelemetryTagChip(type = TelemetryDataType.QUALITY)
                    }

                    Spacer(modifier = Modifier.height(14.dp))
                    TelemetryRegisterRow(
                        label = "Water Temperature",
                        value = latest?.waterTempC?.let { FlowClassifier.formatDecimal(it, 1) } ?: "Not Installed",
                        unit = if (latest?.waterTempC != null) "°C" else "",
                        tag = TelemetryDataType.QUALITY
                    )
                    TelemetryRowDivider()
                    TelemetryRegisterRow(
                        label = "Water Pressure",
                        value = latest?.waterPressureBar?.let { FlowClassifier.formatDecimal(it, 2) } ?: "Not Installed",
                        unit = if (latest?.waterPressureBar != null) "bar" else "",
                        tag = TelemetryDataType.QUALITY
                    )
                    TelemetryRowDivider()
                    TelemetryRegisterRow(
                        label = "Turbidity",
                        value = latest?.turbidityNtu?.let { FlowClassifier.formatDecimal(it, 2) } ?: "Not Installed",
                        unit = if (latest?.turbidityNtu != null) "NTU" else "",
                        tag = TelemetryDataType.QUALITY
                    )
                    TelemetryRowDivider()
                    TelemetryRegisterRow(
                        label = "pH Level",
                        value = latest?.phLevel?.let { FlowClassifier.formatDecimal(it, 2) } ?: "Not Installed",
                        unit = if (latest?.phLevel != null) "pH" else "",
                        tag = TelemetryDataType.QUALITY
                    )
                    TelemetryRowDivider()
                    TelemetryRegisterRow(
                        label = "TDS",
                        value = latest?.tdsPpm?.let { FlowClassifier.formatDecimal(it, 0) } ?: "Not Installed",
                        unit = if (latest?.tdsPpm != null) "ppm" else "",
                        tag = TelemetryDataType.QUALITY
                    )
                    TelemetryRowDivider()
                    TelemetryRegisterRow(
                        label = "Electrical Conductivity",
                        value = latest?.ecUsCm?.let { FlowClassifier.formatDecimal(it, 0) } ?: "Not Installed",
                        unit = if (latest?.ecUsCm != null) "µS/cm" else "",
                        tag = TelemetryDataType.QUALITY
                    )
                }
            }
        }
    }
}

private fun formatUptime(uptimeSec: Long): String {
    val safe = uptimeSec.coerceAtLeast(0L)
    val days = safe / 86400L
    val hours = (safe % 86400L) / 3600L
    val minutes = (safe % 3600L) / 60L
    val seconds = safe % 60L
    return when {
        days > 0 -> "${days}d ${hours}h ${minutes}m"
        hours > 0 -> "${hours}h ${minutes}m ${seconds}s"
        minutes > 0 -> "${minutes}m ${seconds}s"
        else -> "${seconds}s"
    }
}
