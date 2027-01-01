package com.arnav.flowmeter.components.cards

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.sp
import com.arnav.flowmeter.branding.colors.FlowMeterColors
import com.arnav.flowmeter.branding.typography.FlowMeterTypography
import com.arnav.flowmeter.components.status.StatusLabel
import com.arnav.flowmeter.components.status.flowStatusColor
import com.arnav.flowmeter.components.status.flowStatusLabel
import com.arnav.flowmeter.components.status.freshnessText
import com.arnav.flowmeter.components.status.isOffline
import com.arnav.flowmeter.components.displayNumber
import com.arnav.flowmeter.data.state.FlowMeterUiState

/** Numerical flow reading for detail screens. */
@Composable
fun FlowReadoutCard(
    uiState: FlowMeterUiState,
    modifier: Modifier = Modifier,
    onClick: (() -> Unit)? = null
) {
    val latest = uiState.latestReading
    val value = if (latest == null || uiState.isOffline) {
        "—"
    } else {
        displayNumber(uiState.convertFlowRate(latest.flowRate), 2)
    }

    FlowMeterCard(modifier = modifier.fillMaxWidth(), onClick = onClick) {
        Column {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(text = "Flow rate", style = FlowMeterTypography.Heading)
                StatusLabel(text = uiState.flowStatusLabel, color = uiState.flowStatusColor)
            }
            ValueWithUnit(
                value = value,
                unit = uiState.flowUnit.shortLabel,
                style = FlowMeterTypography.Display,
                unitStyle = FlowMeterTypography.BarTitle.copy(color = FlowMeterColors.TextSecondary),
                minSize = 32.sp
            )
            Text(text = uiState.freshnessText, style = FlowMeterTypography.Caption)
        }
    }
}
