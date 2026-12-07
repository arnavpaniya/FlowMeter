package com.arnav.flowmeter.data.domain

import com.arnav.flowmeter.data.model.AlertType
import com.arnav.flowmeter.data.model.BucketGranularity
import com.arnav.flowmeter.data.model.ConnectionState
import com.arnav.flowmeter.data.model.DeviceInfo
import com.arnav.flowmeter.data.model.FlowAlert
import com.arnav.flowmeter.data.model.FlowAnalyticsSummary
import com.arnav.flowmeter.data.model.FlowCondition
import com.arnav.flowmeter.data.model.FlowDirection
import com.arnav.flowmeter.data.model.FlowThresholds
import com.arnav.flowmeter.data.model.LeakageAnalysis
import com.arnav.flowmeter.data.model.LeakageStatus
import com.arnav.flowmeter.data.model.MonitoringSession
import com.arnav.flowmeter.data.model.AnalyticsTimeRange
import com.arnav.flowmeter.data.model.SensorReading
import com.arnav.flowmeter.data.model.VolumeBucket
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale
import java.util.TimeZone
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.max

/**
 * Pure domain logic for flow classification, connectivity evaluation,
 * alert generation, session grouping, and timestamp formatting.
 */
object FlowClassifier {

    /**
     * Classifies flow rate (L/min) using configurable thresholds and a small
     * hysteresis band around boundaries to prevent rapid status flickering.
     */
    fun classifyFlow(
        flowRate: Double?,
        previousCondition: FlowCondition,
        thresholds: FlowThresholds
    ): FlowCondition {
        if (flowRate == null || !flowRate.isFinite() || flowRate < 0.0) {
            return FlowCondition.UNKNOWN
        }
        val h = thresholds.hysteresisLpm.coerceAtLeast(0.0)

        if (flowRate <= thresholds.zeroToleranceLpm) {
            return FlowCondition.NO_FLOW
        }

        return when (previousCondition) {
            FlowCondition.LOW -> when {
                flowRate >= thresholds.lowFlowMaxLpm + h ->
                    if (flowRate > thresholds.normalFlowMaxLpm) FlowCondition.HIGH else FlowCondition.NORMAL
                else -> FlowCondition.LOW
            }
            FlowCondition.NORMAL -> when {
                flowRate < thresholds.lowFlowMaxLpm - h -> FlowCondition.LOW
                flowRate > thresholds.normalFlowMaxLpm + h -> FlowCondition.HIGH
                else -> FlowCondition.NORMAL
            }
            FlowCondition.HIGH -> when {
                flowRate <= thresholds.normalFlowMaxLpm - h ->
                    if (flowRate < thresholds.lowFlowMaxLpm) FlowCondition.LOW else FlowCondition.NORMAL
                else -> FlowCondition.HIGH
            }
            else -> when {
                flowRate < thresholds.lowFlowMaxLpm -> FlowCondition.LOW
                flowRate <= thresholds.normalFlowMaxLpm -> FlowCondition.NORMAL
                else -> FlowCondition.HIGH
            }
        }
    }

    /**
     * Evaluates device connectivity from the last received sensor timestamp
     * rather than assuming connectivity from a successful database query.
     */
    fun evaluateConnectionState(
        isLoading: Boolean,
        hasDatabaseError: Boolean,
        device: DeviceInfo?,
        latestReading: SensorReading?,
        nowMillis: Long,
        thresholds: FlowThresholds
    ): ConnectionState {
        if (isLoading && latestReading == null) return ConnectionState.LOADING
        if (hasDatabaseError && latestReading == null) return ConnectionState.DATABASE_ERROR
        if (device != null && !device.status) return ConnectionState.DISCONNECTED
        if (latestReading == null) return ConnectionState.DISCONNECTED

        val ageSeconds = max(0L, (nowMillis - latestReading.timestampUtcMillis) / 1000L)
        return when {
            ageSeconds >= thresholds.disconnectedTimeoutSeconds -> ConnectionState.DISCONNECTED
            ageSeconds >= thresholds.staleTimeoutSeconds -> ConnectionState.STALE_DATA
            latestReading.flowRate <= thresholds.zeroToleranceLpm -> ConnectionState.CONNECTED_NO_FLOW
            else -> ConnectionState.CONNECTED_RECEIVING
        }
    }

    /**
     * Generates active alerts only from valid, fresh, connected readings,
     * or a disconnection alert when the device goes offline.
     */
    fun evaluateAlert(
        connectionState: ConnectionState,
        flowCondition: FlowCondition,
        latestReading: SensorReading?,
        nowMillis: Long
    ): FlowAlert? {
        return when (connectionState) {
            ConnectionState.DISCONNECTED -> FlowAlert(
                id = "alert_disconnected",
                type = AlertType.DEVICE_DISCONNECTED,
                title = "Device Disconnected",
                message = if (latestReading != null) {
                    "No readings received since ${formatLocalTime(latestReading.timestampUtcMillis)}."
                } else {
                    "Waiting for ESP32 flow sensor to publish readings."
                },
                timestampMillis = nowMillis,
                isActive = true
            )
            ConnectionState.STALE_DATA,
            ConnectionState.LOADING,
            ConnectionState.DATABASE_ERROR,
            ConnectionState.NO_HISTORICAL_DATA -> null // Never generate flow alerts from stale/invalid data
            ConnectionState.CONNECTED_NO_FLOW -> FlowAlert(
                id = "alert_no_flow",
                type = AlertType.NO_FLOW,
                title = "No Water Flow",
                message = "Device is connected and online, but flow rate is 0.00 L/min.",
                timestampMillis = latestReading?.timestampUtcMillis ?: nowMillis,
                isActive = true
            )
            ConnectionState.CONNECTED_RECEIVING -> when (flowCondition) {
                FlowCondition.LOW -> FlowAlert(
                    id = "alert_low_flow",
                    type = AlertType.LOW_FLOW,
                    title = "Low Flow Warning",
                    message = "Flow rate (${formatDecimal(latestReading?.flowRate ?: 0.0)} L/min) is below normal operating range.",
                    timestampMillis = latestReading?.timestampUtcMillis ?: nowMillis,
                    isActive = true
                )
                FlowCondition.HIGH -> FlowAlert(
                    id = "alert_high_flow",
                    type = AlertType.HIGH_FLOW,
                    title = "High Flow Warning",
                    message = "Flow rate (${formatDecimal(latestReading?.flowRate ?: 0.0)} L/min) exceeds normal threshold.",
                    timestampMillis = latestReading?.timestampUtcMillis ?: nowMillis,
                    isActive = true
                )
                else -> null
            }
        }
    }

    /**
     * Groups chronologically sorted readings into monitoring sessions.
     * A gap of more than 3 minutes between readings starts a new session.
     */
    fun groupIntoSessions(
        readings: List<SensorReading>,
        sessionGapMillis: Long = 3 * 60 * 1000L
    ): List<MonitoringSession> {
        if (readings.isEmpty()) return emptyList()
        val sorted = readings.sortedBy { it.timestampUtcMillis }
        val groups = mutableListOf<MutableList<SensorReading>>()

        for (reading in sorted) {
            val current = groups.lastOrNull()
            if (current == null || reading.timestampUtcMillis - current.last().timestampUtcMillis > sessionGapMillis) {
                groups.add(mutableListOf(reading))
            } else {
                current.add(reading)
            }
        }

        return groups.mapIndexed { idx, group ->
            val start = group.first().timestampUtcMillis
            val end = group.last().timestampUtcMillis
            val durationSec = max(1L, (end - start) / 1000L)
            val flowValues = group.map { it.flowRate }
            val volumeDelta = max(0.0, group.last().totalVolume - group.first().totalVolume)
            val totalVol = if (volumeDelta > 0.0) volumeDelta else group.last().totalVolume

            MonitoringSession(
                id = "session_${idx + 1}_$start",
                label = "Session ${idx + 1} · ${formatLocalShortDateTime(start)}",
                startTimeMillis = start,
                endTimeMillis = end,
                durationSeconds = durationSec,
                totalVolumeLiters = totalVol,
                avgFlowRate = flowValues.average(),
                minFlowRate = flowValues.minOrNull() ?: 0.0,
                maxFlowRate = flowValues.maxOrNull() ?: 0.0,
                readings = group
            )
        }.reversed() // Most recent session first
    }

    fun parseUtcTimestampMillis(iso: String): Long? {
        val cleaned = iso.trim()
        val patterns = listOf(
            "yyyy-MM-dd'T'HH:mm:ss.SSS'Z'",
            "yyyy-MM-dd'T'HH:mm:ss'Z'",
            "yyyy-MM-dd'T'HH:mm:ss.SSSX",
            "yyyy-MM-dd'T'HH:mm:ssX",
            "yyyy-MM-dd HH:mm:ss.SSS",
            "yyyy-MM-dd HH:mm:ss"
        )
        for (pattern in patterns) {
            try {
                val sdf = SimpleDateFormat(pattern, Locale.US).apply {
                    timeZone = TimeZone.getTimeZone("UTC")
                }
                val parsed = sdf.parse(cleaned)
                if (parsed != null) return parsed.time
            } catch (_: Exception) {
            }
        }
        return null
    }

    fun formatUtcIso(millis: Long): String {
        val sdf = SimpleDateFormat("yyyy-MM-dd'T'HH:mm:ss.SSS'Z'", Locale.US).apply {
            timeZone = TimeZone.getTimeZone("UTC")
        }
        return sdf.format(Date(millis))
    }

    fun formatLocalTime(millis: Long): String {
        val sdf = SimpleDateFormat("HH:mm:ss", Locale.getDefault())
        return sdf.format(Date(millis))
    }

    fun formatLocalShortDateTime(millis: Long): String {
        val sdf = SimpleDateFormat("MMM d, HH:mm", Locale.getDefault())
        return sdf.format(Date(millis))
    }

    fun formatLocalFullDateTime(millis: Long): String {
        val sdf = SimpleDateFormat("yyyy-MM-dd HH:mm:ss", Locale.getDefault())
        return sdf.format(Date(millis))
    }

    fun formatDuration(seconds: Long): String {
        val safe = max(0L, seconds)
        val hrs = safe / 3600
        val mins = (safe % 3600) / 60
        val secs = safe % 60
        return when {
            hrs > 0 -> String.format(Locale.US, "%dh %02dm %02ds", hrs, mins, secs)
            mins > 0 -> String.format(Locale.US, "%dm %02ds", mins, secs)
            else -> String.format(Locale.US, "%ds", secs)
        }
    }

    fun formatDecimal(value: Double, decimals: Int = 2): String {
        return if (value.isFinite()) {
            String.format(Locale.US, "%.${decimals}f", value)
        } else {
            "—"
        }
    }
}
