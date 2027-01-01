package com.arnav.flowmeter.screens.session

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material3.HorizontalDivider
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import com.arnav.flowmeter.branding.colors.FlowMeterColors
import com.arnav.flowmeter.components.cards.EmptyState
import com.arnav.flowmeter.components.cards.FlowMeterCard
import com.arnav.flowmeter.components.cards.InfoCard
import com.arnav.flowmeter.components.cards.Metric
import com.arnav.flowmeter.components.cards.MetricGrid
import com.arnav.flowmeter.components.cards.SessionRow
import com.arnav.flowmeter.components.cards.sessionDetails
import com.arnav.flowmeter.components.layout.DetailScreen
import com.arnav.flowmeter.components.layout.SectionHeader
import com.arnav.flowmeter.data.domain.FlowClassifier
import com.arnav.flowmeter.components.displayNumber
import com.arnav.flowmeter.data.state.FlowMeterUiState

private const val MaxListed = 10

@Composable
fun SessionDetailScreen(
    uiState: FlowMeterUiState = FlowMeterUiState(),
    modifier: Modifier = Modifier,
    onBackClick: () -> Unit = {}
) {
    BackHandler(onBack = onBackClick)
    val sessions = uiState.sessions

    DetailScreen(title = "Sessions", onBackClick = onBackClick, modifier = modifier) {
        if (sessions.isEmpty()) {
            EmptyState(
                title = "No sessions yet",
                message = "A session is recorded automatically whenever the meter is sending readings."
            )
            return@DetailScreen
        }

        MetricGrid(
            listOf(
                Metric(
                    "Total volume",
                    displayNumber(uiState.convertVolume(sessions.sumOf { it.totalVolumeLiters }), 1),
                    uiState.volumeUnitLabel
                ),
                Metric(
                    "Average duration",
                    FlowClassifier.formatDuration(sessions.map { it.durationSeconds }.average().toLong())
                )
            )
        )

        uiState.selectedSession?.let { session ->
            SectionHeader(session.label)
            InfoCard(sessionDetails(session, uiState))
        }

        SectionHeader(
            "Recorded sessions",
            note = if (sessions.size > MaxListed) "$MaxListed of ${sessions.size}" else "${sessions.size}"
        )
        FlowMeterCard(modifier = Modifier.fillMaxWidth(), padded = false) {
            Column {
                sessions.take(MaxListed).forEachIndexed { index, session ->
                    if (index > 0) HorizontalDivider(color = FlowMeterColors.Outline)
                    SessionRow(session, uiState)
                }
            }
        }
    }
}
