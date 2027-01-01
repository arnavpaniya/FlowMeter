package com.arnav.flowmeter.components.cards

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import com.arnav.flowmeter.branding.colors.FlowMeterColors
import com.arnav.flowmeter.branding.typography.FlowMeterTypography
import com.arnav.flowmeter.components.icons.FlowIcon
import com.arnav.flowmeter.components.icons.FlowIcons
import com.arnav.flowmeter.data.domain.FlowClassifier
import com.arnav.flowmeter.components.displayNumber
import com.arnav.flowmeter.data.model.MonitoringSession
import com.arnav.flowmeter.data.state.FlowMeterUiState

/** One monitoring session: when it ran, how long, and how much water passed. */
@Composable
fun SessionRow(
    session: MonitoringSession,
    uiState: FlowMeterUiState,
    modifier: Modifier = Modifier,
    isSelected: Boolean = false,
    onClick: (() -> Unit)? = null
) {
    Row(
        modifier = modifier
            .fillMaxWidth()
            .then(if (onClick != null) Modifier.clickable(onClick = onClick) else Modifier)
            .semantics { selected = isSelected }
            .padding(horizontal = 16.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
            Text(text = session.label, style = FlowMeterTypography.Value)
            Text(
                text = "${FlowClassifier.formatLocalTime(session.startTimeMillis)} – " +
                    "${FlowClassifier.formatLocalTime(session.endTimeMillis)} · " +
                    FlowClassifier.formatDuration(session.durationSeconds),
                style = FlowMeterTypography.Caption
            )
        }
        Column(horizontalAlignment = Alignment.End, verticalArrangement = Arrangement.spacedBy(2.dp)) {
            Text(
                text = "${displayNumber(uiState.convertVolume(session.totalVolumeLiters), 1)} ${uiState.volumeUnitLabel}",
                style = FlowMeterTypography.Value
            )
            Text(
                text = "Peak ${displayNumber(uiState.convertFlowRate(session.maxFlowRate), 2)} ${uiState.flowUnit.shortLabel}",
                style = FlowMeterTypography.Caption
            )
        }
        if (isSelected) FlowIcon(FlowIcons.Check, size = 18.dp, tint = FlowMeterColors.Accent)
    }
}

/** Duration, volume and rate figures for a session. */
fun sessionDetails(session: MonitoringSession, uiState: FlowMeterUiState): List<Info> {
    val rateUnit = uiState.flowUnit.shortLabel
    fun rate(lpm: Double) = "${displayNumber(uiState.convertFlowRate(lpm), 2)} $rateUnit"
    return listOf(
        Info(
            "Start and end",
            "${FlowClassifier.formatLocalTime(session.startTimeMillis)} – ${FlowClassifier.formatLocalTime(session.endTimeMillis)}"
        ),
        Info("Duration", FlowClassifier.formatDuration(session.durationSeconds)),
        Info(
            "Volume",
            "${displayNumber(uiState.convertVolume(session.totalVolumeLiters), 1)} ${uiState.volumeUnitLabel}"
        ),
        Info("Average flow", rate(session.avgFlowRate)),
        Info("Peak flow", rate(session.maxFlowRate)),
        Info("Minimum flow", rate(session.minFlowRate)),
        Info("Readings", session.readings.size.toString())
    )
}
