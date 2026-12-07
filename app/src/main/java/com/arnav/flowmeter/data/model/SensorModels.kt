package com.arnav.flowmeter.data.model

/**
 * Represents a registered ESP32 water flow device in the `devices` table.
 */
data class DeviceInfo(
    val deviceId: String,
    val deviceName: String,
    val location: String,
    val status: Boolean,
    val createdAtIso: String,
    val sensorHealthLabel: String = "Checking...",
    val calibrationStatusLabel: String = "Default (450.0 p/L)"
)

/**
 * Represents a single row from the `sensor_readings` table.
 * Phase 1 core fields are required; Phase 2 (device health) and Phase 3 (water quality)
 * fields are nullable and default to null when absent from the payload.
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
    val calibrationFactor: Double? = null,
    // Phase 2: Device health & telemetry
    val rssiDbm: Int? = null,
    val supplyVoltageV: Double? = null,
    val batteryPercent: Int? = null,
    val uptimeSec: Long? = null,
    val firmwareVersion: String? = null,
    // Phase 3: Water quality & direction
    val waterTempC: Double? = null,
    val waterPressureBar: Double? = null,
    val turbidityNtu: Double? = null,
    val phLevel: Double? = null,
    val tdsPpm: Double? = null,
    val ecUsCm: Double? = null,
    val flowDirection: String? = null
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

enum class FlowUnit(val label: String, val shortLabel: String, val factorFromLpm: Double) {
    LPM("Liters / min", "L/min", 1.0),
    GPM("Gallons / min", "GPM", 0.2641720524),
    LPH("Liters / hour", "L/h", 60.0);

    fun convertFromLpm(lpm: Double): Double = lpm * factorFromLpm
}

enum class FlowDirection(val label: String) {
    FORWARD("Forward"),
    REVERSE("Reverse"),
    NONE("No Flow")
}

enum class AlertType(val label: String) {
    LOW_FLOW("Low Flow Warning"),
    HIGH_FLOW("High Flow Warning"),
    NO_FLOW("No Flow Notice"),
    DEVICE_DISCONNECTED("Device Disconnected"),
    CONTINUOUS_FLOW("Continuous Flow / Leak Risk"),
    SUDDEN_FLOW_SPIKE("Sudden Flow Increase"),
    SUDDEN_FLOW_DROP("Sudden Flow Drop"),
    NIGHT_CONSUMPTION("Unusual Night Consumption"),
    REVERSE_FLOW("Reverse Flow Detected")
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

enum class BucketGranularity(val label: String) {
    HOURLY("Hourly"),
    DAILY("Daily"),
    WEEKLY("Weekly"),
    MONTHLY("Monthly")
}

data class VolumeBucket(
    val label: String,
    val startMillis: Long,
    val endMillis: Long,
    val volumeLiters: Double,
    val avgFlowRateLpm: Double,
    val readingCount: Int
)

data class FlowAnalyticsSummary(
    val avgFlowRateLpm: Double = 0.0,
    val minFlowRateLpm: Double = 0.0,
    val maxFlowRateLpm: Double = 0.0,
    val totalVolumeLiters: Double = 0.0,
    val peakUsageWindow: String = "—",
    val usageFrequencyCount: Int = 0,
    val activeSessionCount: Int = 0,
    val idleTimeSeconds: Long = 0L,
    val idleTimeFormatted: String = "0s",
    val consumptionTrendPercent: Double? = null
)

enum class LeakageStatus(val label: String) {
    NORMAL("Normal"),
    WARNING("Warning"),
    CRITICAL("Critical")
}

data class LeakageAnalysis(
    val leakageStatus: LeakageStatus = LeakageStatus.NORMAL,
    val leakageProbability: Int = 0,
    val continuousFlowDetected: Boolean = false,
    val suddenFlowIncreaseDetected: Boolean = false,
    val suddenFlowDecreaseDetected: Boolean = false,
    val unusualNightConsumptionDetected: Boolean = false,
    val reverseFlowDetected: Boolean = false,
    val summary: String = "No anomalies detected"
)

data class PdfReportData(
    val generatedAtLabel: String,
    val deviceName: String,
    val deviceId: String,
    val location: String,
    val timeRangeLabel: String,
    val flowUnit: FlowUnit,
    val pipeDiameterMm: Double,
    val todayConsumptionLiters: Double,
    val todayAvgFlowRateLpm: Double,
    val todayPeakFlowRateLpm: Double,
    val analyticsSummary: FlowAnalyticsSummary,
    val leakageAnalysis: LeakageAnalysis,
    val sensorHealthLabel: String,
    val calibrationStatusLabel: String,
    val totalReadingsCount: Int,
    val totalAlertsCount: Int,
    val topSessions: List<MonitoringSession>,
    val recentAlerts: List<FlowAlert>
)

enum class BucketGranularity(val label: String) {
    HOURLY("Hourly"),
    DAILY("Daily"),
    WEEKLY("Weekly"),
    MONTHLY("Monthly")
}

data class VolumeBucket(
    val label: String,
    val startMillis: Long,
    val endMillis: Long,
    val volumeLiters: Double,
    val avgFlowRateLpm: Double,
    val readingCount: Int
)

data class FlowAnalyticsSummary(
    val avgFlowRateLpm: Double = 0.0,
    val minFlowRateLpm: Double = 0.0,
    val maxFlowRateLpm: Double = 0.0,
    val totalVolumeLiters: Double = 0.0,
    val peakUsageWindow: String = "—",
    val usageFrequencyCount: Int = 0,
    val activeSessionCount: Int = 0,
    val idleTimeSeconds: Long = 0L,
    val idleTimeFormatted: String = "0s",
    val consumptionTrendPercent: Double? = null
)

enum class LeakageStatus(val label: String) {
    NORMAL("Normal"),
    WARNING("Warning"),
    CRITICAL("Critical")
}

data class LeakageAnalysis(
    val leakageStatus: LeakageStatus = LeakageStatus.NORMAL,
    val leakageProbability: Int = 0,
    val continuousFlowDetected: Boolean = false,
    val suddenFlowIncreaseDetected: Boolean = false,
    val suddenFlowDecreaseDetected: Boolean = false,
    val unusualNightConsumptionDetected: Boolean = false,
    val reverseFlowDetected: Boolean = false,
    val summary: String = "No anomalies detected"
)

data class PdfReportData(
    val generatedAtFormatted: String,
    val deviceName: String,
    val deviceId: String,
    val location: String,
    val timeRangeLabel: String,
    val todayConsumptionLiters: Double,
    val todayAvgFlowRateLpm: Double,
    val todayPeakFlowRateLpm: Double,
    val analyticsSummary: FlowAnalyticsSummary,
    val leakageAnalysis: LeakageAnalysis,
    val sensorHealthLabel: String,
    val calibrationStatusLabel: String,
    val totalAlertsCount: Int,
    val sessions: List<MonitoringSession>,
    val recentAlerts: List<FlowAlert>
)
