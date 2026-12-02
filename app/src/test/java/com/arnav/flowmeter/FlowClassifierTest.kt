package com.arnav.flowmeter

import com.arnav.flowmeter.data.domain.FlowClassifier
import com.arnav.flowmeter.data.model.AlertType
import com.arnav.flowmeter.data.model.ConnectionState
import com.arnav.flowmeter.data.model.DeviceInfo
import com.arnav.flowmeter.data.model.FlowCondition
import com.arnav.flowmeter.data.model.FlowThresholds
import com.arnav.flowmeter.data.model.SensorReading
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Test

class FlowClassifierTest {

    private val thresholds = FlowThresholds()

    @Test
    fun classifyFlow_respectsThresholdsAndHysteresis() {
        assertEquals(FlowCondition.NO_FLOW, FlowClassifier.classifyFlow(0.0, FlowCondition.UNKNOWN, thresholds))
        assertEquals(FlowCondition.LOW, FlowClassifier.classifyFlow(0.5, FlowCondition.UNKNOWN, thresholds))
        assertEquals(FlowCondition.NORMAL, FlowClassifier.classifyFlow(2.2, FlowCondition.UNKNOWN, thresholds))
        assertEquals(FlowCondition.HIGH, FlowClassifier.classifyFlow(4.6, FlowCondition.UNKNOWN, thresholds))

        // Hysteresis prevents flickering right at 1.0 L/min boundary
        assertEquals(FlowCondition.NORMAL, FlowClassifier.classifyFlow(0.95, FlowCondition.NORMAL, thresholds))
        assertEquals(FlowCondition.LOW, FlowClassifier.classifyFlow(1.04, FlowCondition.LOW, thresholds))
    }

    @Test
    fun evaluateConnectionState_distinguishesZeroFlowFromStaleAndDisconnected() {
        val now = 1_700_000_000_000L
        val device = DeviceInfo("dev-1", "ESP32", "Inlet", status = true, createdAtIso = "")

        val freshZero = SensorReading(
            id = 1L,
            deviceId = "dev-1",
            flowRate = 0.0,
            totalVolume = 10.0,
            pulseCount = 100,
            timestampUtcMillis = now - 3_000L,
            timestampIso = ""
        )
        assertEquals(
            ConnectionState.CONNECTED_NO_FLOW,
            FlowClassifier.evaluateConnectionState(false, false, device, freshZero, now, thresholds)
        )

        val stale = freshZero.copy(timestampUtcMillis = now - 20_000L)
        assertEquals(
            ConnectionState.STALE_DATA,
            FlowClassifier.evaluateConnectionState(false, false, device, stale, now, thresholds)
        )

        val disconnected = freshZero.copy(timestampUtcMillis = now - 60_000L)
        assertEquals(
            ConnectionState.DISCONNECTED,
            FlowClassifier.evaluateConnectionState(false, false, device, disconnected, now, thresholds)
        )
    }

    @Test
    fun evaluateAlert_neverGeneratesFlowAlertsForStaleData() {
        val now = 1_700_000_000_000L
        val reading = SensorReading(
            id = 1L,
            deviceId = "dev-1",
            flowRate = 6.0,
            totalVolume = 12.0,
            pulseCount = 200,
            timestampUtcMillis = now - 20_000L,
            timestampIso = ""
        )
        assertNull(
            FlowClassifier.evaluateAlert(ConnectionState.STALE_DATA, FlowCondition.HIGH, reading, now)
        )
        val highAlert = FlowClassifier.evaluateAlert(ConnectionState.CONNECTED_RECEIVING, FlowCondition.HIGH, reading, now)
        assertNotNull(highAlert)
        assertEquals(AlertType.HIGH_FLOW, highAlert?.type)
    }
}
