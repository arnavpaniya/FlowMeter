package com.arnav.flowmeter.data.demo

import com.arnav.flowmeter.data.domain.FlowClassifier
import com.arnav.flowmeter.data.model.DeviceInfo
import com.arnav.flowmeter.data.model.SensorReading
import kotlin.math.max
import kotlin.math.sin

/**
 * Explicitly separated Demo/Mock data generator for testing the UI
 * without physical ESP32 hardware or Supabase credentials.
 */
object DemoSensorDataSource {

    val demoDevice = DeviceInfo(
        deviceId = "00000000-0000-4000-8000-00000000e532",
        deviceName = "ESP32 FlowMeter (Demo)",
        location = "Main Inlet Pipe",
        status = true,
        createdAtIso = FlowClassifier.formatUtcIso(System.currentTimeMillis() - 7L * 24 * 3600 * 1000)
    )

    private var cumulativeVolume = 42.60
    private var cumulativePulses = 19170
    private var nextId = 1000L
    private var tickIndex = 0

    fun generateHistoricalReadings(nowMillis: Long = System.currentTimeMillis()): List<SensorReading> {
        val readings = mutableListOf<SensorReading>()
        var runningVol = 12.40
        var runningPulses = 5580
        var idCounter = 1L

        // Session 1: 3 days ago (20 readings)
        val s1Start = nowMillis - 3L * 24 * 3600 * 1000
        for (i in 0 until 20) {
            val ts = s1Start + i * 30_000L
            val flow = (1.8 + 0.9 * sin(i * 0.4)).coerceAtLeast(0.4)
            runningVol += flow * 0.5
            runningPulses += (flow * 225).toInt()
            readings.add(
                SensorReading(
                    id = idCounter++,
                    deviceId = demoDevice.deviceId,
                    flowRate = flow,
                    totalVolume = runningVol,
                    pulseCount = runningPulses,
                    timestampUtcMillis = ts,
                    timestampIso = FlowClassifier.formatUtcIso(ts),
                    pulseFrequencyHz = flow * 7.5,
                    samplingIntervalSec = 2.0,
                    calibrationFactor = 450.0
                )
            )
        }

        // Session 2: 2 hours ago (25 readings)
        val s2Start = nowMillis - 2L * 3600 * 1000
        for (i in 0 until 25) {
            val ts = s2Start + i * 15_000L
            val flow = if (i in 18..22) 4.45 else (2.4 + 0.8 * sin(i * 0.35)).coerceAtLeast(0.6)
            runningVol += flow * 0.25
            runningPulses += (flow * 112).toInt()
            readings.add(
                SensorReading(
                    id = idCounter++,
                    deviceId = demoDevice.deviceId,
                    flowRate = flow,
                    totalVolume = runningVol,
                    pulseCount = runningPulses,
                    timestampUtcMillis = ts,
                    timestampIso = FlowClassifier.formatUtcIso(ts),
                    pulseFrequencyHz = flow * 7.5,
                    samplingIntervalSec = 2.0,
                    calibrationFactor = 450.0
                )
            )
        }

        // Current live session: last 2 minutes (30 readings, 2s apart)
        val s3Start = nowMillis - 60_000L
        for (i in 0 until 30) {
            val ts = s3Start + i * 2_000L
            val flow = (2.35 + 0.65 * sin(i * 0.28)).coerceAtLeast(0.3)
            runningVol += flow * (2.0 / 60.0)
            runningPulses += (flow * 15).toInt()
            readings.add(
                SensorReading(
                    id = idCounter++,
                    deviceId = demoDevice.deviceId,
                    flowRate = flow,
                    totalVolume = runningVol,
                    pulseCount = runningPulses,
                    timestampUtcMillis = ts,
                    timestampIso = FlowClassifier.formatUtcIso(ts),
                    pulseFrequencyHz = flow * 7.5,
                    samplingIntervalSec = 2.0,
                    calibrationFactor = 450.0
                )
            )
        }

        cumulativeVolume = runningVol
        cumulativePulses = runningPulses
        nextId = idCounter
        return readings
    }

    fun nextLiveReading(nowMillis: Long = System.currentTimeMillis()): SensorReading {
        tickIndex++
        // Cycle smoothly through Normal, Low, High, and brief Zero-flow to demonstrate states
        val mod = tickIndex % 28
        val flow = when {
            mod in 24..27 -> 0.0
            mod in 18..21 -> 4.35 + 0.25 * sin(tickIndex * 0.5)
            mod in 12..15 -> 0.65 + 0.15 * sin(tickIndex * 0.4)
            else -> 2.45 + 0.55 * sin(tickIndex * 0.35)
        }.let { max(0.0, it) }

        val samplingSec = 2.0
        cumulativeVolume += flow * (samplingSec / 60.0)
        val pulsesInStep = (flow * 7.5 * samplingSec).toInt()
        cumulativePulses += pulsesInStep

        return SensorReading(
            id = nextId++,
            deviceId = demoDevice.deviceId,
            flowRate = flow,
            totalVolume = cumulativeVolume,
            pulseCount = cumulativePulses,
            timestampUtcMillis = nowMillis,
            timestampIso = FlowClassifier.formatUtcIso(nowMillis),
            pulseFrequencyHz = flow * 7.5,
            samplingIntervalSec = samplingSec,
            calibrationFactor = 450.0
        )
    }
}
