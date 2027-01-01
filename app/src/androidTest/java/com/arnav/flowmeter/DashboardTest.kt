package com.arnav.flowmeter

import androidx.compose.ui.graphics.asAndroidBitmap
import androidx.compose.runtime.mutableStateOf
import androidx.compose.ui.test.*
import androidx.compose.ui.test.junit4.createComposeRule
import com.arnav.flowmeter.data.domain.DemoRun
import com.arnav.flowmeter.data.model.ConnectionState
import com.arnav.flowmeter.data.model.SensorReading
import com.arnav.flowmeter.data.state.FlowMeterUiState
import com.arnav.flowmeter.screens.home.HomeScreen
import com.arnav.flowmeter.ui.theme.FlowMeterTheme
import org.junit.Rule
import org.junit.Test

class DashboardTest {
    @get:Rule val compose = createComposeRule()

    @Test fun dashboardTracksActivePourAndStaleReadings() {
        val counts = listOf(0, 0, 2, 8, 12, 15, 16, 14, 11, 9, 7, 8, 10, 14, 17, 16, 15, 12, 10, 11, 12)
        var total = 0L
        val rows = counts.mapIndexed { i, count ->
            total += count
            SensorReading(i.toLong(), "test", count / 7.5 / 0.3, total / 450.0, count,
                1800000000000L + i * 300L, "", pulseFrequencyHz = count / 0.3,
                calibrationFactor = 450.0, totalPulses = total, sampleMs = i * 300L,
                bootId = "test", signalHigh = true, fallingEdges = total)
        }
        val test = DemoRun.begin(rows.first())!!.accept(rows.last())
        val state = mutableStateOf(FlowMeterUiState(
            latestReading = rows.last(), liveReadings = rows, demo = test,
            connectionState = ConnectionState.CONNECTED_RECEIVING, demoFresh = true,
            currentFlowVelocityMs = 0.181
        ))
        val theme = mutableStateOf(1)
        compose.setContent { FlowMeterTheme(themeIndex = theme.value) { HomeScreen(state.value) } }
        for (mode in listOf(1, 0)) {
            compose.runOnIdle { theme.value = mode }
            compose.onNodeWithText("88.89").assertIsDisplayed()
            compose.onNodeWithText("$total pulses").assertIsDisplayed()
            compose.onNodeWithText("Finish").assertIsNotEnabled()
            compose.onNodeWithContentDescription("Live flow chart", substring = true).assertIsDisplayed()
            val image = compose.onRoot().captureToImage()
            val dir = androidx.test.platform.app.InstrumentationRegistry.getInstrumentation().targetContext.cacheDir
            java.io.File(dir, "dashboard$mode.png").outputStream().use {
                image.asAndroidBitmap().compress(android.graphics.Bitmap.CompressFormat.PNG, 100, it)
            }
        }
        compose.runOnIdle { state.value = state.value.copy(connectionState = ConnectionState.STALE_DATA) }
        compose.onNodeWithText("88.89").assertDoesNotExist()
        compose.onNodeWithText("Waiting for live readings").assertIsDisplayed()
    }
}
