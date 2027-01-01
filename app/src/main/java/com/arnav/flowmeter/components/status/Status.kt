package com.arnav.flowmeter.components.status

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import com.arnav.flowmeter.branding.colors.FlowMeterColors
import com.arnav.flowmeter.branding.typography.FlowMeterTypography
import com.arnav.flowmeter.data.domain.FlowClassifier
import com.arnav.flowmeter.data.model.AlertType
import com.arnav.flowmeter.data.model.ConnectionState
import com.arnav.flowmeter.data.model.FlowCondition
import com.arnav.flowmeter.data.model.LeakageStatus
import com.arnav.flowmeter.data.state.FlowMeterUiState

/** Coloured dot plus label. The label always carries the meaning; colour only reinforces it. */
@Composable
fun StatusLabel(text: String, color: Color, modifier: Modifier = Modifier) {
    Row(
        modifier = modifier
            .background(color.copy(alpha = 0.12f), CircleShape)
            .padding(horizontal = 10.dp, vertical = 5.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(
            Modifier
                .size(7.dp)
                .background(color, CircleShape)
        )
        Spacer(Modifier.width(6.dp))
        Text(text = text, style = FlowMeterTypography.Label.copy(color = color), maxLines = 1)
    }
}

val FlowMeterUiState.isOffline: Boolean
    get() = connectionState == ConnectionState.DISCONNECTED ||
        connectionState == ConnectionState.DATABASE_ERROR

/** Short wording for the flow state, falling back to the connection state when there is no live flow. */
val FlowMeterUiState.flowStatusLabel: String
    get() = when (connectionState) {
        ConnectionState.LOADING -> "Connecting"
        ConnectionState.DATABASE_ERROR -> "Database error"
        ConnectionState.DISCONNECTED -> "Offline"
        ConnectionState.STALE_DATA -> "Stale data"
        else -> flowCondition.label
    }

val FlowMeterUiState.flowStatusColor: Color
    get() = when (connectionState) {
        ConnectionState.LOADING -> FlowMeterColors.TextSecondary
        ConnectionState.DATABASE_ERROR, ConnectionState.DISCONNECTED -> FlowMeterColors.Danger
        ConnectionState.STALE_DATA -> FlowMeterColors.Warning
        else -> flowConditionColor(flowCondition)
    }

fun flowConditionColor(condition: FlowCondition): Color = when (condition) {
    FlowCondition.HIGH -> FlowMeterColors.Danger
    FlowCondition.LOW -> FlowMeterColors.Warning
    FlowCondition.NORMAL -> FlowMeterColors.Success
    FlowCondition.NO_FLOW, FlowCondition.UNKNOWN -> FlowMeterColors.TextSecondary
}

val FlowMeterUiState.connectionLabel: String
    get() = when (connectionState) {
        ConnectionState.LOADING -> "Connecting"
        ConnectionState.CONNECTED_RECEIVING, ConnectionState.CONNECTED_NO_FLOW -> "Online"
        ConnectionState.STALE_DATA -> "Stale data"
        ConnectionState.DISCONNECTED -> "Offline"
        ConnectionState.DATABASE_ERROR -> "Database error"
        ConnectionState.NO_HISTORICAL_DATA -> "No data"
    }

val FlowMeterUiState.connectionColor: Color
    get() = when (connectionState) {
        ConnectionState.CONNECTED_RECEIVING, ConnectionState.CONNECTED_NO_FLOW -> FlowMeterColors.Success
        ConnectionState.STALE_DATA -> FlowMeterColors.Warning
        ConnectionState.DISCONNECTED, ConnectionState.DATABASE_ERROR -> FlowMeterColors.Danger
        ConnectionState.LOADING, ConnectionState.NO_HISTORICAL_DATA -> FlowMeterColors.TextSecondary
    }

/** One line explaining how current the displayed reading is. */
val FlowMeterUiState.freshnessText: String
    get() {
        val lastSeen = latestReading?.let { FlowClassifier.formatLocalTime(it.timestampUtcMillis) }
        return when (connectionState) {
            ConnectionState.LOADING -> "Connecting to the meter…"
            ConnectionState.DATABASE_ERROR -> databaseError ?: "Could not reach the database"
            ConnectionState.DISCONNECTED ->
                if (lastSeen != null) "Last reading at $lastSeen" else "Waiting for the first reading"
            ConnectionState.STALE_DATA -> "Last reading at ${lastSeen ?: "—"}"
            ConnectionState.CONNECTED_NO_FLOW -> "Sensor online, no pulses detected"
            ConnectionState.CONNECTED_RECEIVING -> "Updated ${lastSeen ?: "—"}"
            ConnectionState.NO_HISTORICAL_DATA -> "No readings recorded yet"
        }
    }

fun alertColor(type: AlertType): Color = when (type) {
    AlertType.HIGH_FLOW,
    AlertType.DEVICE_DISCONNECTED,
    AlertType.CONTINUOUS_FLOW,
    AlertType.SUDDEN_FLOW_SPIKE,
    AlertType.REVERSE_FLOW -> FlowMeterColors.Danger
    AlertType.LOW_FLOW,
    AlertType.SUDDEN_FLOW_DROP,
    AlertType.NIGHT_CONSUMPTION -> FlowMeterColors.Warning
    AlertType.NO_FLOW -> FlowMeterColors.Accent
}

fun leakageColor(status: LeakageStatus): Color = when (status) {
    LeakageStatus.NORMAL -> FlowMeterColors.Success
    LeakageStatus.WARNING -> FlowMeterColors.Warning
    LeakageStatus.CRITICAL -> FlowMeterColors.Danger
}
