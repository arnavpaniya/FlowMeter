package com.arnav.flowmeter.screens.volume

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
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.arnav.flowmeter.branding.colors.FlowMeterColors
import com.arnav.flowmeter.branding.typography.FlowMeterTypography
import com.arnav.flowmeter.components.buttons.CircularIconButton
import com.arnav.flowmeter.components.buttons.PrimaryActionButton
import com.arnav.flowmeter.components.cards.DetailMetricCard
import com.arnav.flowmeter.components.cards.EmptyChartCard
import com.arnav.flowmeter.components.cards.FlowMeterCard
import com.arnav.flowmeter.components.cards.TelemetryRegisterRow
import com.arnav.flowmeter.components.cards.TelemetryRowDivider
import com.arnav.flowmeter.components.charts.LiveFlowRateChartCard
import com.arnav.flowmeter.components.icons.CalendarIcon
import com.arnav.flowmeter.components.icons.ChevronLeftIcon
import com.arnav.flowmeter.components.icons.ClockIcon
import com.arnav.flowmeter.components.icons.HistoryIcon
import com.arnav.flowmeter.components.icons.WaterDropIcon
import com.arnav.flowmeter.components.status.TelemetryDataType
import com.arnav.flowmeter.components.status.TelemetryTagChip
import com.arnav.flowmeter.components.waves.HeaderAtmosphericWaves
import com.arnav.flowmeter.data.domain.FlowClassifier
import com.arnav.flowmeter.data.model.ConnectionState
import com.arnav.flowmeter.data.state.FlowMeterUiState

@Composable
fun VolumeDetailScreen(
    uiState: FlowMeterUiState = FlowMeterUiState(),
    modifier: Modifier = Modifier,
    onBackClick: () -> Unit = {},
    onViewSessionsClick: () -> Unit = {}
) {
    BackHandler(onBack = onBackClick)
    val scrollState = rememberScrollState()
    val latest = uiState.latestReading
    val isDisconnected = uiState.connectionState == ConnectionState.DISCONNECTED ||
        uiState.connectionState == ConnectionState.DATABASE_ERROR
    val hasHistory = latest != null || uiState.historicalReadings.isNotEmpty()

    val weeklyVolume = uiState.weeklyBuckets.lastOrNull()?.volumeLiters
        ?: uiState.dailyBuckets.takeLast(7).sumOf { it.volumeLiters }
    val monthlyVolume = uiState.monthlyBuckets.lastOrNull()?.volumeLiters
        ?: uiState.analyticsSummary.totalVolumeLiters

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
                            text = "Water Usage & Volume",
                            style = FlowMeterTypography.GreetingName.copy(fontSize = 22.sp)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        TelemetryTagChip(type = TelemetryDataType.CALCULATED)
                    }
                    Text(
                        text = "Cumulative volume & consumption breakdown",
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

            // 3. HERO TOTAL VOLUME CARD
            FlowMeterCard(
                modifier = Modifier.fillMaxWidth(),
                cornerRadius = 24.dp
            ) {
                Column(modifier = Modifier.fillMaxWidth()) {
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
                                WaterDropIcon(size = 18.dp, tint = FlowMeterColors.CyanAccent)
                            }
                            Spacer(modifier = Modifier.width(10.dp))
                            Text(
                                text = "Total Cumulative Volume",
                                style = FlowMeterTypography.CardHeaderTitle
                            )
                        }

                        TelemetryTagChip(type = TelemetryDataType.MEASURED)
                    }

                    Spacer(modifier = Modifier.height(16.dp))

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.Bottom,
                        horizontalArrangement = Arrangement.Center
                    ) {
                        Text(
                            text = latest?.let { FlowClassifier.formatDecimal(uiState.convertVolume(it.totalVolume), 1) } ?: "—",
                            style = FlowMeterTypography.MetricPlaceholderLarge.copy(fontSize = 44.sp)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = uiState.flowUnit.volumeFullLabel,
                            style = FlowMeterTypography.UnitLabel.copy(fontSize = 18.sp),
                            modifier = Modifier.padding(bottom = 6.dp)
                        )
                    }

                    Spacer(modifier = Modifier.height(10.dp))

                    Text(
                        text = latest?.let {
                            "Last updated at ${FlowClassifier.formatLocalTime(it.timestampUtcMillis)}"
                        } ?: "Total volume measured across all recorded sessions",
                        style = FlowMeterTypography.CardFooterText.copy(
                            color = FlowMeterColors.TextSecondary,
                            fontSize = 12.sp
                        ),
                        modifier = Modifier.align(Alignment.CenterHorizontally)
                    )
                }
            }

            Spacer(modifier = Modifier.height(14.dp))

            // 4. PERIODIC BREAKDOWN (2x2 Grid)
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                DetailMetricCard(
                    title = "Today",
                    value = if (hasHistory) FlowClassifier.formatDecimal(uiState.convertVolume(uiState.todayConsumptionLiters), 1) else "—",
                    unit = uiState.volumeUnitLabel,
                    subtitle = "Since midnight",
                    icon = { WaterDropIcon(size = 16.dp, tint = FlowMeterColors.CyanAccent) },
                    dataType = TelemetryDataType.CALCULATED,
                    modifier = Modifier.weight(1f)
                )

                DetailMetricCard(
                    title = "This Week",
                    value = if (hasHistory) FlowClassifier.formatDecimal(uiState.convertVolume(weeklyVolume), 1) else "—",
                    unit = uiState.volumeUnitLabel,
                    subtitle = "Current week",
                    icon = { CalendarIcon(size = 16.dp, tint = FlowMeterColors.CyanAccent) },
                    dataType = TelemetryDataType.CALCULATED,
                    modifier = Modifier.weight(1f)
                )
            }

            Spacer(modifier = Modifier.height(14.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                DetailMetricCard(
                    title = "This Month",
                    value = if (hasHistory) FlowClassifier.formatDecimal(uiState.convertVolume(monthlyVolume), 1) else "—",
                    unit = uiState.volumeUnitLabel,
                    subtitle = "Current cycle",
                    icon = { HistoryIcon(size = 16.dp, tint = FlowMeterColors.CyanAccent) },
                    dataType = TelemetryDataType.CALCULATED,
                    modifier = Modifier.weight(1f)
                )

                DetailMetricCard(
                    title = "Latest Session",
                    value = uiState.selectedSession?.let {
                        FlowClassifier.formatDecimal(uiState.convertVolume(it.totalVolumeLiters), 1)
                    } ?: "—",
                    unit = uiState.volumeUnitLabel,
                    subtitle = uiState.selectedSession?.label ?: "No active session",
                    icon = { ClockIcon(size = 16.dp, tint = FlowMeterColors.CyanAccent) },
                    dataType = TelemetryDataType.CALCULATED,
                    modifier = Modifier.weight(1f)
                )
            }

            Spacer(modifier = Modifier.height(14.dp))

            // 5. USAGE TREND CHART
            if (uiState.liveReadings.isNotEmpty()) {
                LiveFlowRateChartCard(
                    readings = uiState.liveReadings,
                    isStale = uiState.isStale,
                    isDisconnected = isDisconnected
                )
            } else {
                EmptyChartCard(
                    title = "Consumption Trend",
                    subtitle = "Volume accumulation over time",
                    emptyMessage = "No historical consumption recorded",
                    hint = "Volume telemetry will accumulate as fluid flows through the sensor",
                    icon = { WaterDropIcon(size = 18.dp, tint = FlowMeterColors.CyanAccent) }
                )
            }

            Spacer(modifier = Modifier.height(14.dp))

            // 6. VOLUME CALCULATION SPECIFICATIONS CARD
            FlowMeterCard(modifier = Modifier.fillMaxWidth()) {
                Column(modifier = Modifier.fillMaxWidth()) {
                    Text(
                        text = "Integration & Precision Specifications",
                        style = FlowMeterTypography.CardHeaderTitle
                    )
                    Spacer(modifier = Modifier.height(12.dp))

                    TelemetryRegisterRow(
                        label = "Integration Method",
                        value = "Discrete Riemann Pulse Summation",
                        tag = TelemetryDataType.CALCULATED
                    )
                    TelemetryRowDivider()
                    TelemetryRegisterRow(
                        label = "Calibration Factor (K-Factor)",
                        value = "${FlowClassifier.formatDecimal(latest?.calibrationFactor ?: uiState.calibrationFactorDefault, 1)} pulses/L",
                        tag = TelemetryDataType.DEVICE
                    )
                    TelemetryRowDivider()
                    TelemetryRegisterRow(
                        label = "Configured Pipe Diameter",
                        value = "${FlowClassifier.formatDecimal(uiState.pipeDiameterMm, 1)} mm",
                        tag = TelemetryDataType.DEVICE
                    )
                }
            }

            Spacer(modifier = Modifier.height(18.dp))

            // 7. ACTIONS
            PrimaryActionButton(
                text = "View Sessions",
                onClick = onViewSessionsClick,
                modifier = Modifier.fillMaxWidth()
            )
        }
    }
}
