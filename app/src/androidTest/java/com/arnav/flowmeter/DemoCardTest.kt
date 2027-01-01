package com.arnav.flowmeter

import androidx.compose.runtime.mutableStateOf
import androidx.compose.ui.test.assertIsEnabled
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import com.arnav.flowmeter.data.domain.DemoAction
import com.arnav.flowmeter.data.domain.DemoRun
import com.arnav.flowmeter.data.model.ConnectionState
import com.arnav.flowmeter.data.model.SensorReading
import com.arnav.flowmeter.data.state.FlowMeterUiState
import com.arnav.flowmeter.screens.home.DemoCard
import org.junit.Rule
import org.junit.Test

class DemoCardTest {
    @get:Rule val compose = createComposeRule()

    @Test fun simulatedPourWithoutCloudWrites() {
        val first = SensorReading(1, "test", 0.0, 0.0, 0, 1000, "",
            calibrationFactor = 450.0, totalPulses = 0, sampleMs = 1000, bootId = "test")
        val state = mutableStateOf(FlowMeterUiState(latestReading = first))
        compose.setContent {
            DemoCard(state.value) { action ->
                state.value = state.value.copy(demo = when (action) {
                    DemoAction.START -> DemoRun.begin(first)
                    DemoAction.FINISH -> state.value.demo?.finish()
                    DemoAction.RESET -> null
                })
            }
        }
        compose.onNodeWithText("Start test").assertIsNotEnabled()
        compose.runOnIdle {
            state.value = state.value.copy(demoFresh = true, connectionState = ConnectionState.CONNECTED_NO_FLOW)
        }
        compose.onNodeWithText("Start test").assertIsEnabled().performClick()
        compose.onNodeWithText("Finish").assertIsNotEnabled()
        for (id in 2L..4L) {
            compose.runOnIdle {
                val sample = first.copy(id = id, sampleMs = id * 1000, totalPulses = 450,
                    pulseCount = if (id == 2L) 450 else 0)
                state.value = state.value.copy(latestReading = sample, demo = state.value.demo!!.accept(sample))
            }
        }
        compose.onNodeWithText("1000.0 mL").assertExists()
        compose.onNodeWithText("Finish").assertIsEnabled().performClick()
        compose.onNodeWithText("Save CSV").assertIsEnabled()
        compose.onNodeWithText("Reset").performClick()
        compose.onNodeWithText("Start test").assertIsEnabled()
    }
}
