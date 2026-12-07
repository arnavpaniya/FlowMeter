package com.arnav.flowmeter.screens.session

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
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.arnav.flowmeter.branding.colors.FlowMeterColors
import com.arnav.flowmeter.branding.typography.FlowMeterTypography
import com.arnav.flowmeter.components.buttons.CircularIconButton
import com.arnav.flowmeter.components.cards.DetailMetricCard
import com.arnav.flowmeter.components.cards.FlowMeterCard
import com.arnav.flowmeter.components.cards.TelemetryRegisterRow
import com.arnav.flowmeter.components.cards.TelemetryRowDivider
import com.arnav.flowmeter.components.icons.ChevronLeftIcon
import com.arnav.flowmeter.components.icons.ClockIcon
import com.arnav.flowmeter.components.icons.FlowWavesIcon
import com.arnav.flowmeter.components.icons.HistoryIcon
import com.arnav.flowmeter.components.icons.WaterDropIcon
import com.arnav.flowmeter.components.status.TelemetryDataType
import com.arnav.flowmeter.components.status.TelemetryTagChip
import com.arnav.flowmeter.components.waves.HeaderAtmosphericWaves
import com.arnav.flowmeter.data.domain.FlowClassifier
import com.arnav.flowmeter.data.state.FlowMeterUiState

@Composable
fun SessionDetailScreen(
    uiState: FlowMeterUiState = FlowMeterUiState(),
    modifier: Modifier = Modifier,
    onBackClick: () -> Unit = {}
) {
    BackHandler(onBack = onBackClick)
    val scrollState = rememberScrollState()
    val sessions = uiState.sessions
    val selectedSession = uiState.selectedSession
    val totalSessionVolume = sessions.sumOf { it.totalVolumeLiters }
    val avgDurationMin = if (sessions.isNotEmpty()) {
        sessions.map { it.durationSeconds / 60.0 }.average()
    } else 0.0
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
                            text = "Flow Sessions",
                            style = FlowMeterTypography.GreetingName.copy(fontSize = 22.sp)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        TelemetryTagChip(type = TelemetryDataType.CALCULATED)
                    }
                    Text(
                        text = "Water draw event logs & session telemetry",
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

            // 3. SESSION SUMMARY (3 Metric Cards)
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                DetailMetricCard(
                    title = "Total Sessions",
                    value = sessions.size.toString(),
                    subtitle = "Recorded",
                    icon = { HistoryIcon(size = 16.dp, tint = FlowMeterColors.CyanAccent) },
                    modifier = Modifier.weight(1f)
                )

                DetailMetricCard(
                    title = "Session Vol",
                    value = if (sessions.isNotEmpty()) FlowClassifier.formatDecimal(totalSessionVolume, 2) else "—",
                    unit = "L",
                    subtitle = "Sum total",
                    icon = { WaterDropIcon(size = 16.dp, tint = FlowMeterColors.CyanAccent) },
                    modifier = Modifier.weight(1f)
                )

                DetailMetricCard(
                    title = "Avg Duration",
                    value = if (sessions.isNotEmpty()) FlowClassifier.formatDecimal(avgDurationMin, 1) else "—",
                    unit = "m",
                    subtitle = "Per event",
                    icon = { ClockIcon(size = 16.dp, tint = FlowMeterColors.CyanAccent) },
                    modifier = Modifier.weight(1f)
                )
            }

            Spacer(modifier = Modifier.height(14.dp))

            // 4. MAIN RECORDED SESSIONS LIST CARD
            FlowMeterCard(
                modifier = Modifier.fillMaxWidth(),
                cornerRadius = 24.dp
            ) {
                if (sessions.isEmpty()) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 24.dp, horizontal = 12.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Box(
                            modifier = Modifier
                                .size(54.dp)
                                .clip(CircleShape)
                                .background(FlowMeterColors.DarkBlueIconBg),
                            contentAlignment = Alignment.Center
                        ) {
                            HistoryIcon(size = 28.dp, tint = FlowMeterColors.CyanAccent)
                        }

                        Spacer(modifier = Modifier.height(14.dp))

                        Text(
                            text = "No recorded sessions",
                            style = FlowMeterTypography.CardHeaderTitle.copy(fontSize = 16.sp)
                        )

                        Spacer(modifier = Modifier.height(4.dp))

                        Text(
                            text = "FlowMeter automatically detects and segments water draw events into distinct activity sessions when your device is active.",
                            style = FlowMeterTypography.CardFooterText,
                            fontSize = 12.sp,
                            color = FlowMeterColors.TextSecondary,
                            lineHeight = 16.sp,
                            modifier = Modifier.padding(horizontal = 12.dp)
                        )
                    }
                } else {
                    Column(modifier = Modifier.fillMaxWidth()) {
                        Text(
                            text = "Recorded Sessions (${sessions.size})",
                            style = FlowMeterTypography.CardHeaderTitle
                        )
                        Spacer(modifier = Modifier.height(12.dp))

                        sessions.take(10).forEachIndexed { index, session ->
                            if (index > 0) {
                                TelemetryRowDivider()
                            }
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(vertical = 8.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = session.label,
                                        style = FlowMeterTypography.CardHeaderTitle.copy(
                                            fontSize = 13.sp,
                                            fontWeight = FontWeight.SemiBold
                                        )
                                    )
                                    Text(
                                        text = "${FlowClassifier.formatLocalTime(session.startTimeMillis)} – ${FlowClassifier.formatLocalTime(session.endTimeMillis)} · ${FlowClassifier.formatDuration(session.durationSeconds)}",
                                        style = FlowMeterTypography.CardFooterText.copy(fontSize = 11.sp),
                                        color = FlowMeterColors.TextSecondary
                                    )
                                }
                                Column(horizontalAlignment = Alignment.End) {
                                    Text(
                                        text = "${FlowClassifier.formatDecimal(uiState.convertVolume(session.totalVolumeLiters), 1)} ${uiState.volumeUnitLabel}",
                                        style = FlowMeterTypography.CardHeaderTitle.copy(
                                            fontSize = 13.sp,
                                            color = FlowMeterColors.CyanAccent
                                        )
                                    )
                                    Text(
                                        text = "Peak ${FlowClassifier.formatDecimal(uiState.convertFlowRate(session.maxFlowRate), 2)} $unitShort",
                                        style = FlowMeterTypography.CardFooterText.copy(fontSize = 11.sp),
                                        color = FlowMeterColors.TextSecondary
                                    )
                                }
                            }
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(14.dp))

            // 5. SELECTED / LATEST SESSION TELEMETRY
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
                                FlowWavesIcon(size = 16.dp, tint = FlowMeterColors.CyanAccent)
                            }
                            Spacer(modifier = Modifier.width(10.dp))
                            Text(
                                text = selectedSession?.label ?: "Session Telemetry",
                                style = FlowMeterTypography.CardHeaderTitle
                            )
                        }

                        TelemetryTagChip(type = TelemetryDataType.CALCULATED)
                    }

                    Spacer(modifier = Modifier.height(12.dp))

                    TelemetryRegisterRow(
                        label = "Session Start / End",
                        value = selectedSession?.let {
                            "${FlowClassifier.formatLocalTime(it.startTimeMillis)} – ${FlowClassifier.formatLocalTime(it.endTimeMillis)}"
                        } ?: "—",
                        tag = TelemetryDataType.DEVICE
                    )
                    TelemetryRowDivider()
                    TelemetryRegisterRow(
                        label = "Session Duration",
                        value = selectedSession?.let { FlowClassifier.formatDuration(it.durationSeconds) } ?: "—",
                        tag = TelemetryDataType.CALCULATED
                    )
                    TelemetryRowDivider()
                    TelemetryRegisterRow(
                        label = "Cumulative Session Volume",
                        value = selectedSession?.let { FlowClassifier.formatDecimal(uiState.convertVolume(it.totalVolumeLiters), 1) } ?: "—",
                        unit = if (selectedSession != null) uiState.volumeUnitLabel else "",
                        tag = TelemetryDataType.CALCULATED
                    )
                    TelemetryRowDivider()
                    TelemetryRegisterRow(
                        label = "Average Flow Rate",
                        value = selectedSession?.let {
                            FlowClassifier.formatDecimal(uiState.convertFlowRate(it.avgFlowRate), 2)
                        } ?: "—",
                        unit = if (selectedSession != null) unitShort else "",
                        tag = TelemetryDataType.CALCULATED
                    )
                    TelemetryRowDivider()
                    TelemetryRegisterRow(
                        label = "Peak Flow Rate",
                        value = selectedSession?.let {
                            FlowClassifier.formatDecimal(uiState.convertFlowRate(it.maxFlowRate), 2)
                        } ?: "—",
                        unit = if (selectedSession != null) unitShort else "",
                        tag = TelemetryDataType.CALCULATED
                    )
                    TelemetryRowDivider()
                    TelemetryRegisterRow(
                        label = "Minimum Flow Rate",
                        value = selectedSession?.let {
                            FlowClassifier.formatDecimal(uiState.convertFlowRate(it.minFlowRate), 2)
                        } ?: "—",
                        unit = if (selectedSession != null) unitShort else "",
                        tag = TelemetryDataType.CALCULATED
                    )
                }
            }
        }
    }
}
