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
                        label = "Device UUID",
                        value = device?.deviceId?.take(18)?.plus("…") ?: "—",
                        tag = TelemetryDataType.DEVICE
                    )
                    TelemetryRowDivider()
                    TelemetryRegisterRow(
                        label = "Enabled in DB",
                        value = when (device?.status) {
                            true -> "Active"
                            false -> "Inactive"
                            null -> "—"
                        },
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
                            Text(text = "Connectivity & Timing", style = FlowMeterTypography.CardHeaderTitle)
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
                        label = "Last Data Received",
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
        }
    }
}
