package com.arnav.flowmeter.screens.home

import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.arnav.flowmeter.branding.colors.FlowMeterColors
import com.arnav.flowmeter.branding.typography.FlowMeterTypography
import com.arnav.flowmeter.components.buttons.PrimaryButton
import com.arnav.flowmeter.components.buttons.SecondaryButton
import com.arnav.flowmeter.components.cards.FlowMeterCard
import com.arnav.flowmeter.data.domain.DemoAction
import com.arnav.flowmeter.data.domain.FlowClassifier.formatDecimal
import com.arnav.flowmeter.data.domain.DemoRun
import com.arnav.flowmeter.data.state.FlowMeterUiState
import com.arnav.flowmeter.utils.ExportResult
import com.arnav.flowmeter.utils.rememberReportExporter

@Composable
internal fun DemoCard(state: FlowMeterUiState, action: (DemoAction) -> Unit) {
    val run = state.demo
    val live = state.latestReading
    val fresh = state.demoFresh && state.isMonitoringActive
    val ready = fresh && live != null && DemoRun.begin(live) != null
    val shown = run?.last ?: live
    var feedback by remember(run?.start?.id) { mutableStateOf("") }
    val exporter = rememberReportExporter {
        feedback = when (it) {
            is ExportResult.Error -> it.message
            is ExportResult.Success -> it.message
        }
    }
    val hint = when {
        run?.interruption != null -> run.interruption
        run?.finished == true && run.pulses == 0L -> "No pulses recorded. Check the signal before calibrating."
        run?.finished == true -> "Difference from 1,000 mL · ${formatDecimal(run.errorPercent, 1)}%"
        !state.isMonitoringActive -> "Connect the ESP32 to start a test."
        live?.bootId == null -> "Flash firmware 1.2.0 to enable pulse diagnostics."
        !fresh -> "Waiting for two fresh readings. Keep the valve closed."
        run == null && !ready -> "Close the valve before starting."
        run == null -> "Close the valve, tap Start, then pour 1,000 mL."
        run.pulses == 0L -> "No pulses yet. If water passed, finish and check the signal."
        run.settled -> "Counter stable. Finish when the pour is complete."
        else -> "Recording. After the pour, wait for two idle samples."
    }
    FlowMeterCard(Modifier.fillMaxWidth()) {
        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
            val ml = run?.volumeMl ?: 0.0
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                Text("1 L pour test", style = FlowMeterTypography.Heading, modifier = Modifier.weight(1f))
                Text("${formatDecimal(ml / 10, 1)}%", style = FlowMeterTypography.Value.copy(color = FlowMeterColors.Accent))
            }
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                Text("${formatDecimal(ml, 1)} mL", style = FlowMeterTypography.Metric,
                    modifier = Modifier.alignByBaseline())
                Text("  /  1,000 mL", style = FlowMeterTypography.Label, modifier = Modifier.alignByBaseline())
            }
            LinearProgressIndicator(
                progress = { (ml / 1000).toFloat().coerceIn(0f, 1f) },
                modifier = Modifier.fillMaxWidth().height(8.dp),
                color = FlowMeterColors.Accent,
                trackColor = FlowMeterColors.SurfaceMuted,
                drawStopIndicator = {}
            )
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                Text("${run?.pulses ?: 0} pulses", style = FlowMeterTypography.Value)
                Text("${formatDecimal((run?.elapsedMs ?: 0L) / 1000.0, 1)} s elapsed",
                    style = FlowMeterTypography.Value)
            }
            Text(hint, style = FlowMeterTypography.BodySecondary)
            if (shown?.totalPulses != null && (fresh || run?.running == false)) {
                val pin = when (shown.signalHigh) { true -> "HIGH"; false -> "LOW"; null -> "—" }
                Text("GPIO 27 $pin · Boot edges ↑${shown.totalPulses} ↓${shown.fallingEdges ?: "—"}",
                    style = FlowMeterTypography.Caption)
            }
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                when {
                    run == null -> PrimaryButton("Start test", modifier = Modifier.fillMaxWidth(), enabled = ready, onClick = { action(DemoAction.START) })
                    run.running -> PrimaryButton("Finish", enabled = fresh && run.settled, onClick = { action(DemoAction.FINISH) })
                    run.finished -> PrimaryButton("Save CSV", onClick = { exporter.exportCsv("flowmeter_1L", run.csv()) })
                }
                if (run != null) SecondaryButton(
                    text = if (run.running) "Cancel test" else "Reset",
                    onClick = { action(DemoAction.RESET) }
                )
            }
            if (feedback.isNotEmpty()) Text(feedback, style = FlowMeterTypography.BodySecondary)
        }
    }
}
