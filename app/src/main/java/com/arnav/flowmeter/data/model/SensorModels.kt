package com.arnav.flowmeter.data.model

/**
 * Represents a registered ESP32 water flow device in the `devices` table.
 */
data class DeviceInfo(
    val deviceId: String,
    val deviceName: String,
    val location: String,
    val status: Boolean,
    val createdAtIso: String
)

/**
 * Represents a single row from the `sensor_readings` table.
 * All numeric fields are validated (finite, non-negative) at parse time.
 */
data class SensorReading(
    val id: Long,
    val deviceId: String,
    val flowRate: Double,
    val totalVolume: Double,
    val pulseCount: Int,
    val timestampUtcMillis: Long,
    val timestampIso: String,
    val pulseFrequencyHz: Double? = null,
    val samplingIntervalSec: Double? = null,
    val calibrationFactor: Double? = null
)

/**
 * Configurable thresholds for flow classification and device connectivity timeouts.
 */
data class FlowThresholds(
    val zeroToleranceLpm: Double = 0.02,
    val lowFlowMaxLpm: Double = 1.0,
    val normalFlowMaxLpm: Double = 4.0,
    val hysteresisLpm: Double = 0.08,
    val staleTimeoutSeconds: Long = 15L,
    val disconnectedTimeoutSeconds: Long = 45L
)

enum class FlowCondition(val label: String) {
    NO_FLOW("No Flow"),
    LOW("Low Flow"),
    NORMAL("Normal Flow"),
    HIGH("High Flow"),
    UNKNOWN("No Data")
}

enum class ConnectionState(val label: String) {
    LOADING("Connecting..."),
    CONNECTED_RECEIVING("Connected"),
    CONNECTED_NO_FLOW("Connected · No Flow"),
    STALE_DATA("Stale Data"),
    DISCONNECTED("Disconnected"),
    DATABASE_ERROR("Database Error"),
    NO_HISTORICAL_DATA("No Data")
}

enum class AlertType(val label: String) {
    LOW_FLOW("Low Flow Warning"),
    HIGH_FLOW("High Flow Warning"),
    NO_FLOW("No Flow Notice"),
    DEVICE_DISCONNECTED("Device Disconnected")
}

data class FlowAlert(
    val id: String,
    val type: AlertType,
    val title: String,
    val message: String,
    val timestampMillis: Long,
    val isActive: Boolean
)

/**
 * A contiguous water-flow monitoring session grouped from historical readings.
 */
data class MonitoringSession(
    val id: String,
    val label: String,
    val startTimeMillis: Long,
    val endTimeMillis: Long,
    val durationSeconds: Long,
    val totalVolumeLiters: Double,
    val avgFlowRate: Double,
    val minFlowRate: Double,
    val maxFlowRate: Double,
    val readings: List<SensorReading>
)

enum class AnalyticsTimeRange(val label: String, val durationMillis: Long?) {
    LAST_15M("15 min", 15 * 60 * 1000L),
    LAST_1H("1 hour", 60 * 60 * 1000L),
    LAST_24H("24 hours", 24 * 60 * 60 * 1000L),
    LAST_7D("7 days", 7 * 24 * 60 * 60 * 1000L),
    CUSTOM("Custom", null)
}
