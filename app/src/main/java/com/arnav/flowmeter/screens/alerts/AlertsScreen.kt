package com.arnav.flowmeter.screens.alerts

import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import com.arnav.flowmeter.branding.colors.FlowMeterColors
import com.arnav.flowmeter.components.cards.EmptyState
import com.arnav.flowmeter.components.cards.Info
import com.arnav.flowmeter.components.cards.InfoCard
import com.arnav.flowmeter.components.cards.NoticeCard
import com.arnav.flowmeter.components.icons.FlowIcons
import com.arnav.flowmeter.components.layout.Gap
import com.arnav.flowmeter.components.layout.ScreenTitle
import com.arnav.flowmeter.components.layout.SectionHeader
import com.arnav.flowmeter.components.layout.TabScreen
import com.arnav.flowmeter.components.status.alertColor
import com.arnav.flowmeter.components.status.leakageColor
import com.arnav.flowmeter.data.domain.FlowClassifier
import com.arnav.flowmeter.components.displayNumber
import com.arnav.flowmeter.data.model.LeakageStatus
import com.arnav.flowmeter.data.state.FlowMeterUiState

@Composable
fun AlertsScreen(
    uiState: FlowMeterUiState = FlowMeterUiState(),
    modifier: Modifier = Modifier
) {
    val leakage = uiState.leakageAnalysis
    val active = uiState.activeAlert

    TabScreen(modifier = modifier, header = { ScreenTitle("Alerts") }) {
        if (active != null) {
            NoticeCard(
                title = active.title,
                message = active.message,
                footnote = "Triggered at ${FlowClassifier.formatLocalTime(active.timestampMillis)}",
                color = alertColor(active.type),
                icon = FlowIcons.Warning
            )
        } else if (uiState.isStale) {
            NoticeCard(
                title = "Alerts paused",
                message = "Sensor data is stale. Flow alerts resume with the next reading.",
                color = FlowMeterColors.Warning,
                icon = FlowIcons.Warning
            )
        } else {
            NoticeCard(
                title = "No active alerts",
                message = "Flow is within the configured limits.",
                color = FlowMeterColors.Success,
                icon = FlowIcons.CheckCircle
            )
        }

        SectionHeader("Leak detection")
        NoticeCard(
            title = when (leakage.leakageStatus) {
                LeakageStatus.NORMAL -> "No leak suspected"
                LeakageStatus.WARNING -> "Possible leak"
                LeakageStatus.CRITICAL -> "Leak likely"
            },
            message = leakage.summary,
            footnote = "Estimated probability ${leakage.leakageProbability}%",
            color = leakageColor(leakage.leakageStatus),
            icon = if (leakage.leakageStatus == LeakageStatus.NORMAL) FlowIcons.CheckCircle else FlowIcons.Warning
        )
        Gap()
        InfoCard(
            listOf(
                check("Continuous flow", leakage.continuousFlowDetected),
                check("Sudden increase", leakage.suddenFlowIncreaseDetected),
                check("Sudden decrease", leakage.suddenFlowDecreaseDetected),
                check("Unusual night use", leakage.unusualNightConsumptionDetected),
                check("Reverse flow", leakage.reverseFlowDetected)
            )
        )

        val thresholds = uiState.thresholds
        fun limit(lpm: Double) = displayNumber(uiState.convertFlowRate(lpm), 2)
        SectionHeader("Flow limits", note = uiState.flowUnit.shortLabel)
        InfoCard(
            listOf(
                Info("No flow", "≤ ${limit(thresholds.zeroToleranceLpm)}"),
                Info("Low", "< ${limit(thresholds.lowFlowMaxLpm)}"),
                Info("Normal", "${limit(thresholds.lowFlowMaxLpm)} – ${limit(thresholds.normalFlowMaxLpm)}"),
                Info("High", "> ${limit(thresholds.normalFlowMaxLpm)}")
            )
        )

        SectionHeader("History")
        if (uiState.alertHistory.isEmpty()) {
            EmptyState(title = "No alerts recorded", message = "Past alerts will be listed here.")
        } else {
            InfoCard(
                uiState.alertHistory.map {
                    Info(it.title, FlowClassifier.formatLocalTime(it.timestampMillis))
                }
            )
        }
    }
}

private fun check(label: String, detected: Boolean) = Info(
    label = label,
    value = if (detected) "Detected" else "Not detected",
    valueColor = if (detected) FlowMeterColors.Danger else null
)
