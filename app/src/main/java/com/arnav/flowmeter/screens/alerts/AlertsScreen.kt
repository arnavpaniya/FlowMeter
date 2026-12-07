package com.arnav.flowmeter.screens.alerts

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.arnav.flowmeter.branding.colors.FlowMeterColors
import com.arnav.flowmeter.branding.logo.FlowMeterLogo
import com.arnav.flowmeter.branding.typography.FlowMeterTypography
import com.arnav.flowmeter.components.buttons.CircularIconButton
import com.arnav.flowmeter.components.cards.FlowMeterCard
import com.arnav.flowmeter.components.cards.TelemetryRegisterRow
import com.arnav.flowmeter.components.cards.TelemetryRowDivider
import com.arnav.flowmeter.components.icons.BellIcon
import com.arnav.flowmeter.components.icons.SettingsGearIcon
import com.arnav.flowmeter.components.status.StatusChip
import com.arnav.flowmeter.components.waves.HeaderAtmosphericWaves
import com.arnav.flowmeter.data.domain.FlowClassifier
import com.arnav.flowmeter.data.model.AlertType
import com.arnav.flowmeter.data.model.LeakageStatus
import com.arnav.flowmeter.data.state.FlowMeterUiState

@Composable
fun AlertsScreen(
    uiState: FlowMeterUiState = FlowMeterUiState(),
    modifier: Modifier = Modifier,
    onNotificationsClick: () -> Unit = {},
    onSettingsClick: () -> Unit = {}
) {
    val scrollState = rememberScrollState()
    val active = uiState.activeAlert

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
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    FlowMeterLogo(size = 36.dp, showContainer = true)
                    Spacer(modifier = Modifier.width(10.dp))
                    Text(text = "FlowMeter", style = FlowMeterTypography.AppBrandTitle)
                }

                Row(verticalAlignment = Alignment.CenterVertically) {
                    CircularIconButton(
                        icon = {
                            BellIcon(
                                size = 18.dp,
                                tint = FlowMeterColors.CyanAccent,
                                hasNotificationDot = active != null
                            )
                        },
                        size = 38.dp,
                        onClick = onNotificationsClick
                    )
                    Spacer(modifier = Modifier.width(10.dp))
                    CircularIconButton(
                        icon = { SettingsGearIcon(size = 18.dp, tint = FlowMeterColors.TextSecondary) },
                        size = 38.dp,
                        onClick = onSettingsClick
                    )
                }
            }

            Spacer(modifier = Modifier.height(18.dp))

            Text(text = "Alerts & Status", style = FlowMeterTypography.GreetingName)
            Spacer(modifier = Modifier.height(4.dp))
            Text(
                text = "Leakage detection, anomaly monitoring & flow alerts",
                style = FlowMeterTypography.GreetingSubtext
            )

            Spacer(modifier = Modifier.height(12.dp))
            HeaderAtmosphericWaves(modifier = Modifier.fillMaxWidth(), height = 28.dp)
            Spacer(modifier = Modifier.height(18.dp))

            val leakage = uiState.leakageAnalysis
            val leakageColor = when (leakage.leakageStatus) {
                LeakageStatus.NORMAL -> Color(0xFF34D399)
                LeakageStatus.WARNING -> Color(0xFFFBBF24)
                LeakageStatus.CRITICAL -> Color(0xFFF43F5E)
            }

            Text(
                text = "LEAKAGE & ANOMALY MONITORING",
                style = FlowMeterTypography.CardSectionTitle,
                color = FlowMeterColors.TextSecondary
            )
            Spacer(modifier = Modifier.height(10.dp))

            FlowMeterCard(modifier = Modifier.fillMaxWidth()) {
                Column(modifier = Modifier.fillMaxWidth()) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "Leakage Status: ${leakage.leakageStatus.label}",
                                style = FlowMeterTypography.CardHeaderTitle.copy(
                                    color = leakageColor,
                                    fontWeight = FontWeight.SemiBold
                                )
                            )
                            Spacer(modifier = Modifier.height(4.dp))
                            Text(
                                text = leakage.summary,
                                style = FlowMeterTypography.CardFooterText.copy(fontSize = 12.sp),
                                color = FlowMeterColors.TextSecondary
                            )
                        }
                        Spacer(modifier = Modifier.width(10.dp))
                        StatusChip(
                            text = "${leakage.leakageProbability}% Risk",
                            accentColor = leakageColor,
                            showPulseDot = leakage.leakageStatus != LeakageStatus.NORMAL
                        )
                    }

                    Spacer(modifier = Modifier.height(14.dp))
                    TelemetryRegisterRow(
                        label = "Leakage Probability",
                        value = "${leakage.leakageProbability}",
                        unit = "%"
                    )
                    TelemetryRowDivider()
                    TelemetryRegisterRow(
                        label = "Continuous Flow Detection",
                        value = if (leakage.continuousFlowDetected) "Detected" else "Normal"
                    )
                    TelemetryRowDivider()
                    TelemetryRegisterRow(
                        label = "Sudden Flow Increase",
                        value = if (leakage.suddenFlowIncreaseDetected) "Detected" else "Normal"
                    )
                    TelemetryRowDivider()
                    TelemetryRegisterRow(
                        label = "Sudden Flow Decrease",
                        value = if (leakage.suddenFlowDecreaseDetected) "Detected" else "Normal"
                    )
                    TelemetryRowDivider()
                    TelemetryRegisterRow(
                        label = "Unusual Night Consumption",
                        value = if (leakage.unusualNightConsumptionDetected) "Detected" else "Normal"
                    )
                    TelemetryRowDivider()
                    TelemetryRegisterRow(
                        label = "Reverse Flow Detection",
                        value = if (leakage.reverseFlowDetected) "Detected" else "Normal"
                    )
                }
            }

            Spacer(modifier = Modifier.height(20.dp))

            Text(
                text = "ACTIVE ALERT",
                style = FlowMeterTypography.CardSectionTitle,
                color = FlowMeterColors.TextSecondary
            )
            Spacer(modifier = Modifier.height(10.dp))

            if (active == null) {
                FlowMeterCard(modifier = Modifier.fillMaxWidth()) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "All Systems Normal",
                                style = FlowMeterTypography.CardHeaderTitle.copy(color = Color(0xFF34D399))
                            )
                            Spacer(modifier = Modifier.height(4.dp))
                            Text(
                                text = if (uiState.isStale) {
                                    "Sensor data is currently stale; flow alerts are suppressed."
                                } else {
                                    "Flow rate is within configured operating thresholds."
                                },
                                style = FlowMeterTypography.CardFooterText.copy(fontSize = 12.sp),
                                color = FlowMeterColors.TextSecondary
                            )
                        }
                        StatusChip(text = "Nominal", accentColor = Color(0xFF34D399))
                    }
                }
            } else {
                val color = when (active.type) {
                    AlertType.HIGH_FLOW,
                    AlertType.DEVICE_DISCONNECTED,
                    AlertType.CONTINUOUS_FLOW,
                    AlertType.REVERSE_FLOW -> Color(0xFFF43F5E)
                    AlertType.LOW_FLOW,
                    AlertType.SUDDEN_FLOW_SPIKE,
                    AlertType.SUDDEN_FLOW_DROP,
                    AlertType.NIGHT_CONSUMPTION -> Color(0xFFFBBF24)
                    AlertType.NO_FLOW -> FlowMeterColors.CyanAccent
                }
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(20.dp))
                        .background(color.copy(alpha = 0.12f))
                        .border(1.dp, color.copy(alpha = 0.45f), RoundedCornerShape(20.dp))
                        .padding(16.dp)
                ) {
                    Column(modifier = Modifier.fillMaxWidth()) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = active.title,
                                style = FlowMeterTypography.CardHeaderTitle.copy(
                                    color = color,
                                    fontWeight = FontWeight.SemiBold
                                )
                            )
                            StatusChip(text = "Active", accentColor = color, showPulseDot = true)
                        }
                        Spacer(modifier = Modifier.height(6.dp))
                        Text(
                            text = active.message,
                            style = FlowMeterTypography.CardFooterText.copy(
                                fontSize = 12.sp,
                                color = FlowMeterColors.TextPrimary
                            )
                        )
                        Spacer(modifier = Modifier.height(6.dp))
                        Text(
                            text = "Triggered at ${FlowClassifier.formatLocalTime(active.timestampMillis)}",
                            style = FlowMeterTypography.CardFooterText.copy(fontSize = 11.sp),
                            color = FlowMeterColors.TextSecondary
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(20.dp))

            Text(
                text = "CONFIGURED THRESHOLDS",
                style = FlowMeterTypography.CardSectionTitle,
                color = FlowMeterColors.TextSecondary
            )
            Spacer(modifier = Modifier.height(10.dp))

            FlowMeterCard(modifier = Modifier.fillMaxWidth()) {
                Column(modifier = Modifier.fillMaxWidth()) {
                    TelemetryRegisterRow(
                        label = "No Flow",
                        value = "≤ ${FlowClassifier.formatDecimal(uiState.thresholds.zeroToleranceLpm, 2)}",
                        unit = "L/min"
                    )
                    TelemetryRowDivider()
                    TelemetryRegisterRow(
                        label = "Low Flow",
                        value = "< ${FlowClassifier.formatDecimal(uiState.thresholds.lowFlowMaxLpm, 2)}",
                        unit = "L/min"
                    )
                    TelemetryRowDivider()
                    TelemetryRegisterRow(
                        label = "Normal Flow",
                        value = "${FlowClassifier.formatDecimal(uiState.thresholds.lowFlowMaxLpm, 1)}–${FlowClassifier.formatDecimal(uiState.thresholds.normalFlowMaxLpm, 1)}",
                        unit = "L/min"
                    )
                    TelemetryRowDivider()
                    TelemetryRegisterRow(
                        label = "High Flow",
                        value = "> ${FlowClassifier.formatDecimal(uiState.thresholds.normalFlowMaxLpm, 2)}",
                        unit = "L/min"
                    )
                }
            }

            Spacer(modifier = Modifier.height(20.dp))

            Text(
                text = "RECENT ALERT LOG",
                style = FlowMeterTypography.CardSectionTitle,
                color = FlowMeterColors.TextSecondary
            )
            Spacer(modifier = Modifier.height(10.dp))

            if (uiState.alertHistory.isEmpty()) {
                FlowMeterCard(modifier = Modifier.fillMaxWidth()) {
                    Text(
                        text = "No alerts recorded yet.",
                        style = FlowMeterTypography.CardFooterText.copy(fontSize = 12.sp),
                        color = FlowMeterColors.TextMuted
                    )
                }
            } else {
                FlowMeterCard(modifier = Modifier.fillMaxWidth()) {
                    Column(modifier = Modifier.fillMaxWidth()) {
                        uiState.alertHistory.forEachIndexed { index, item ->
                            TelemetryRegisterRow(
                                label = item.title,
                                value = FlowClassifier.formatLocalTime(item.timestampMillis)
                            )
                            if (index < uiState.alertHistory.lastIndex) {
                                TelemetryRowDivider()
                            }
                        }
                    }
                }
            }
        }
    }
}
