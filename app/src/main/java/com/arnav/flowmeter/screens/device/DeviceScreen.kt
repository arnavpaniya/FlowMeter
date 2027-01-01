package com.arnav.flowmeter.screens.device

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.arnav.flowmeter.branding.typography.FlowMeterTypography
import com.arnav.flowmeter.components.buttons.SecondaryButton
import com.arnav.flowmeter.components.cards.FlowMeterCard
import com.arnav.flowmeter.components.cards.Info
import com.arnav.flowmeter.components.cards.InfoCard
import com.arnav.flowmeter.components.cards.reading
import com.arnav.flowmeter.components.icons.FlowIcon
import com.arnav.flowmeter.components.icons.FlowIcons
import com.arnav.flowmeter.components.layout.DetailScreen
import com.arnav.flowmeter.components.layout.SectionHeader
import com.arnav.flowmeter.components.status.StatusLabel
import com.arnav.flowmeter.components.status.connectionColor
import com.arnav.flowmeter.components.status.connectionLabel
import com.arnav.flowmeter.components.status.freshnessText
import com.arnav.flowmeter.data.domain.FlowClassifier
import com.arnav.flowmeter.components.displayNumber
import com.arnav.flowmeter.data.state.FlowMeterUiState

private const val NotInstalled = "Not installed"

@Composable
fun DeviceScreen(
    uiState: FlowMeterUiState = FlowMeterUiState(),
    modifier: Modifier = Modifier,
    onBackClick: () -> Unit = {},
    onRefreshClick: () -> Unit = {}
) {
    BackHandler(onBack = onBackClick)
    val latest = uiState.latestReading
    val device = uiState.device
    fun decimal(value: Double?, places: Int) = value?.let { displayNumber(it, places) }

    DetailScreen(title = "Device", onBackClick = onBackClick, modifier = modifier) {
        FlowMeterCard(Modifier.fillMaxWidth()) {
            Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
                Row(
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    FlowIcon(FlowIcons.Sensor, size = 28.dp)
                    Column(Modifier.weight(1f)) {
                        Text(text = device?.deviceName ?: "ESP32 FlowMeter", style = FlowMeterTypography.Heading)
                        Text(text = uiState.freshnessText, style = FlowMeterTypography.Caption)
                    }
                    StatusLabel(uiState.connectionLabel, uiState.connectionColor)
                }
                SecondaryButton("Refresh", onClick = onRefreshClick, modifier = Modifier.fillMaxWidth())
            }
        }

        SectionHeader("Identity")
        InfoCard(
            listOf(
                Info("Location", device?.location ?: "—"),
                Info("Device ID", device?.deviceId ?: "—"),
                Info(
                    "Registration",
                    when (device?.status) {
                        true -> "Active"
                        false -> "Inactive"
                        null -> "—"
                    }
                ),
                Info("Firmware", latest?.firmwareVersion ?: "—"),
                Info("Calibration", uiState.calibrationStatusLabel)
            )
        )

        SectionHeader("Health")
        InfoCard(
            listOf(
                Info("Connection", uiState.connectionState.label),
                Info("Sensor", uiState.sensorHealthLabel),
                Info("Wi-Fi signal", reading(latest?.rssiDbm?.toString(), "dBm")),
                Info("Supply voltage", reading(decimal(latest?.supplyVoltageV, 2), "V")),
                Info("Battery", reading(latest?.batteryPercent?.toString(), "%")),
                Info("Uptime", latest?.uptimeSec?.let { formatUptime(it) } ?: "—"),
                Info("Last sync", latest?.let { FlowClassifier.formatLocalFullDateTime(it.timestampUtcMillis) } ?: "—"),
                Info("Marked stale after", "${uiState.thresholds.staleTimeoutSeconds} s")
            )
        )

        SectionHeader("Water quality", note = "Optional sensors")
        InfoCard(
            listOf(
                Info("Temperature", reading(decimal(latest?.waterTempC, 1), "°C", NotInstalled)),
                Info("Pressure", reading(decimal(latest?.waterPressureBar, 2), "bar", NotInstalled)),
                Info("Turbidity", reading(decimal(latest?.turbidityNtu, 2), "NTU", NotInstalled)),
                Info("pH", decimal(latest?.phLevel, 2) ?: NotInstalled),
                Info("Dissolved solids", reading(decimal(latest?.tdsPpm, 0), "ppm", NotInstalled)),
                Info("Conductivity", reading(decimal(latest?.ecUsCm, 0), "µS/cm", NotInstalled))
            )
        )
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
