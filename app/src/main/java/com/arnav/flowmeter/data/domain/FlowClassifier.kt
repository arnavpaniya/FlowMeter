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
        if (flowRate == null || !flowRate.isFinite()) {
            return FlowCondition.UNKNOWN
        }
        val magnitude = abs(flowRate)
        val h = thresholds.hysteresisLpm.coerceAtLeast(0.0)

        if (magnitude <= thresholds.zeroToleranceLpm) {
            return FlowCondition.NO_FLOW
        }

        return when (previousCondition) {
            FlowCondition.LOW -> when {
                magnitude >= thresholds.lowFlowMaxLpm + h ->
                    if (magnitude > thresholds.normalFlowMaxLpm) FlowCondition.HIGH else FlowCondition.NORMAL
                else -> FlowCondition.LOW
            }
            FlowCondition.NORMAL -> when {
                magnitude < thresholds.lowFlowMaxLpm - h -> FlowCondition.LOW
                magnitude > thresholds.normalFlowMaxLpm + h -> FlowCondition.HIGH
                else -> FlowCondition.NORMAL
            }
            FlowCondition.HIGH -> when {
                magnitude <= thresholds.normalFlowMaxLpm - h ->
                    if (magnitude < thresholds.lowFlowMaxLpm) FlowCondition.LOW else FlowCondition.NORMAL
                else -> FlowCondition.HIGH
            }
            else -> when {
                magnitude < thresholds.lowFlowMaxLpm -> FlowCondition.LOW
                magnitude <= thresholds.normalFlowMaxLpm -> FlowCondition.NORMAL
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
            abs(latestReading.flowRate) <= thresholds.zeroToleranceLpm -> ConnectionState.CONNECTED_NO_FLOW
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

    fun detectFlowDirection(
        reading: SensorReading?,
        thresholds: FlowThresholds
    ): FlowDirection {
        if (reading == null) return FlowDirection.NONE
        val dirStr = reading.flowDirection?.trim()?.uppercase(Locale.US)
        val isExplicitReverse = dirStr == "REVERSE" || dirStr == "REV" || dirStr == "BACKWARD" || dirStr == "-1"
        if (abs(reading.flowRate) <= thresholds.zeroToleranceLpm && !isExplicitReverse) {
            return FlowDirection.NONE
        }
        return if (reading.flowRate < 0.0 || isExplicitReverse) {
            FlowDirection.REVERSE
        } else {
            FlowDirection.FORWARD
        }
    }

    /**
     * Computes flow velocity (m/s) from flow rate (L/min) and pipe inner diameter (mm).
     */
    fun computeFlowVelocityMs(flowRateLpm: Double, pipeDiameterMm: Double): Double {
        if (!flowRateLpm.isFinite() || !pipeDiameterMm.isFinite() || pipeDiameterMm <= 0.0) {
            return 0.0
        }
        val radiusMeters = pipeDiameterMm / 2000.0
        val areaSqMeters = PI * radiusMeters * radiusMeters
        if (areaSqMeters <= 0.0) return 0.0
        val flowCubicMetersPerSec = abs(flowRateLpm) / 60_000.0
        return flowCubicMetersPerSec / areaSqMeters
    }

    /**
     * Computes total consumed volume (L) across chronologically sorted readings,
     * gracefully handling ESP32 counter resets (when totalVolume drops after a reboot).
     */
    fun computeVolumeLiters(readings: List<SensorReading>): Double {
        if (readings.isEmpty()) return 0.0
        val sorted = readings.sortedBy { it.timestampUtcMillis }
        if (sorted.size == 1) return 0.0
        var total = 0.0
        for (i in 1 until sorted.size) {
            val prev = sorted[i - 1].totalVolume
            val curr = sorted[i].totalVolume
            total += if (curr >= prev) (curr - prev) else curr
        }
        return max(0.0, total)
    }

    /**
     * Returns Triple(todayConsumptionLiters, todayAvgFlowRateLpm, todayPeakFlowRateLpm).
     */
    fun computeTodayMetrics(
        readings: List<SensorReading>,
        nowMillis: Long = System.currentTimeMillis()
    ): Triple<Double, Double, Double> {
        if (readings.isEmpty()) return Triple(0.0, 0.0, 0.0)
        val cal = Calendar.getInstance().apply {
            timeInMillis = nowMillis
            set(Calendar.HOUR_OF_DAY, 0)
            set(Calendar.MINUTE, 0)
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
        }
        val todayStart = cal.timeInMillis
        val todayReadings = readings.filter { it.timestampUtcMillis >= todayStart }.sortedBy { it.timestampUtcMillis }
        if (todayReadings.isEmpty()) return Triple(0.0, 0.0, 0.0)

        val consumption = computeVolumeLiters(todayReadings)
        val magnitudes = todayReadings.map { abs(it.flowRate) }
        val avg = magnitudes.average()
        val peak = magnitudes.maxOrNull() ?: 0.0
        return Triple(consumption, avg, peak)
    }

    fun bucketReadings(
        readings: List<SensorReading>,
        granularity: BucketGranularity
    ): List<VolumeBucket> {
        if (readings.isEmpty()) return emptyList()
        val sorted = readings.sortedBy { it.timestampUtcMillis }
        val cal = Calendar.getInstance()

        data class BucketKey(val key: Long, val label: String, val start: Long, val end: Long)

        val hourFormat = SimpleDateFormat("HH:00", Locale.getDefault())
        val dayFormat = SimpleDateFormat("MMM d", Locale.getDefault())
        val monthFormat = SimpleDateFormat("MMM yyyy", Locale.getDefault())

        val grouped = LinkedHashMap<Long, Pair<BucketKey, MutableList<SensorReading>>>()

        for (r in sorted) {
            cal.timeInMillis = r.timestampUtcMillis
            val bucketKey: BucketKey = when (granularity) {
                BucketGranularity.HOURLY -> {
                    cal.set(Calendar.MINUTE, 0)
                    cal.set(Calendar.SECOND, 0)
                    cal.set(Calendar.MILLISECOND, 0)
                    val start = cal.timeInMillis
                    BucketKey(start, hourFormat.format(Date(start)), start, start + 3600_000L - 1)
                }
                BucketGranularity.DAILY -> {
                    cal.set(Calendar.HOUR_OF_DAY, 0)
                    cal.set(Calendar.MINUTE, 0)
                    cal.set(Calendar.SECOND, 0)
                    cal.set(Calendar.MILLISECOND, 0)
                    val start = cal.timeInMillis
                    BucketKey(start, dayFormat.format(Date(start)), start, start + 86_400_000L - 1)
                }
                BucketGranularity.WEEKLY -> {
                    cal.set(Calendar.HOUR_OF_DAY, 0)
                    cal.set(Calendar.MINUTE, 0)
                    cal.set(Calendar.SECOND, 0)
                    cal.set(Calendar.MILLISECOND, 0)
                    cal.set(Calendar.DAY_OF_WEEK, cal.firstDayOfWeek)
                    val start = cal.timeInMillis
                    BucketKey(start, "Wk ${dayFormat.format(Date(start))}", start, start + 7 * 86_400_000L - 1)
                }
                BucketGranularity.MONTHLY -> {
                    cal.set(Calendar.DAY_OF_MONTH, 1)
                    cal.set(Calendar.HOUR_OF_DAY, 0)
                    cal.set(Calendar.MINUTE, 0)
                    cal.set(Calendar.SECOND, 0)
                    cal.set(Calendar.MILLISECOND, 0)
                    val start = cal.timeInMillis
                    cal.add(Calendar.MONTH, 1)
                    val end = cal.timeInMillis - 1
                    BucketKey(start, monthFormat.format(Date(start)), start, end)
                }
            }
            val entry = grouped.getOrPut(bucketKey.key) { bucketKey to mutableListOf() }
            entry.second.add(r)
        }

        return grouped.values.map { (meta, list) ->
            VolumeBucket(
                label = meta.label,
                startMillis = meta.start,
                endMillis = meta.end,
                volumeLiters = computeVolumeLiters(list),
                avgFlowRateLpm = list.map { abs(it.flowRate) }.average(),
                readingCount = list.size
            )
        }
    }

    fun computeAnalyticsSummary(
        filteredReadings: List<SensorReading>,
        allReadings: List<SensorReading>,
        sessions: List<MonitoringSession>,
        range: AnalyticsTimeRange,
        customStartMillis: Long?,
        customEndMillis: Long?,
        thresholds: FlowThresholds,
        nowMillis: Long = System.currentTimeMillis()
    ): FlowAnalyticsSummary {
        if (filteredReadings.isEmpty()) {
            return FlowAnalyticsSummary()
        }
        val sorted = filteredReadings.sortedBy { it.timestampUtcMillis }
        val magnitudes = sorted.map { abs(it.flowRate) }
        val avgFlow = magnitudes.average()
        val minFlow = magnitudes.minOrNull() ?: 0.0
        val maxFlow = magnitudes.maxOrNull() ?: 0.0
        val totalVol = computeVolumeLiters(sorted)

        // Peak usage time window based on hourly buckets
        val hourly = bucketReadings(sorted, BucketGranularity.HOURLY)
        val peakBucket = hourly.maxByOrNull { it.volumeLiters } ?: hourly.maxByOrNull { it.avgFlowRateLpm }
        val peakWindow = if (peakBucket != null) {
            val endHour = SimpleDateFormat("HH:00", Locale.getDefault()).format(Date(peakBucket.endMillis + 1L))
            "${peakBucket.label} – $endHour"
        } else {
            "—"
        }

        // Idle time: sum of intervals where flow is <= zeroToleranceLpm
        var idleSec = 0L
        for (i in 1 until sorted.size) {
            val prev = sorted[i - 1]
            val curr = sorted[i]
            if (abs(prev.flowRate) <= thresholds.zeroToleranceLpm) {
                idleSec += max(0L, (curr.timestampUtcMillis - prev.timestampUtcMillis) / 1000L)
            }
        }

        val activeSessions = sessions.count { it.maxFlowRate > thresholds.zeroToleranceLpm }

        // Consumption trend (% change vs previous equivalent window)
        val windowDuration = when (range) {
            AnalyticsTimeRange.CUSTOM -> {
                val s = customStartMillis ?: (nowMillis - 24 * 3600 * 1000L)
                val e = customEndMillis ?: nowMillis
                max(1L, e - s)
            }
            else -> range.durationMillis ?: (24 * 3600 * 1000L)
        }
        val currentEnd = if (range == AnalyticsTimeRange.CUSTOM) (customEndMillis ?: nowMillis) else nowMillis
        val currentStart = currentEnd - windowDuration
        val prevStart = currentStart - windowDuration
        val prevReadings = allReadings.filter { it.timestampUtcMillis in prevStart until currentStart }
        val prevVol = computeVolumeLiters(prevReadings)
        val trendPercent = if (prevVol > 0.001) {
            ((totalVol - prevVol) / prevVol) * 100.0
        } else {
            null
        }

        return FlowAnalyticsSummary(
            avgFlowRateLpm = avgFlow,
            minFlowRateLpm = minFlow,
            maxFlowRateLpm = maxFlow,
            totalVolumeLiters = totalVol,
            peakUsageWindow = peakWindow,
            usageFrequencyCount = sessions.size,
            activeSessionCount = activeSessions,
            idleTimeSeconds = idleSec,
            idleTimeFormatted = formatDuration(idleSec),
            consumptionTrendPercent = trendPercent
        )
    }

    /**
     * Evaluates leakage and anomaly indicators from recent readings.
     */
    fun analyzeLeakage(
        readings: List<SensorReading>,
        thresholds: FlowThresholds,
        nowMillis: Long = System.currentTimeMillis()
    ): LeakageAnalysis {
        if (readings.isEmpty()) return LeakageAnalysis()
        val last24h = readings
            .filter { it.timestampUtcMillis >= nowMillis - 24 * 3600 * 1000L }
            .sortedBy { it.timestampUtcMillis }
        if (last24h.isEmpty()) return LeakageAnalysis()

        // 1. Continuous flow >= 30 min (without a gap > 5 min)
        var continuousFlowDetected = false
        var streakStart: Long? = null
        var lastActiveTs: Long? = null
        for (r in last24h) {
            val active = abs(r.flowRate) > thresholds.zeroToleranceLpm
            if (active) {
                if (streakStart == null || (lastActiveTs != null && r.timestampUtcMillis - lastActiveTs > 5 * 60 * 1000L)) {
                    streakStart = r.timestampUtcMillis
                }
                lastActiveTs = r.timestampUtcMillis
                if (r.timestampUtcMillis - streakStart >= 30 * 60 * 1000L) {
                    continuousFlowDetected = true
                }
            } else {
                streakStart = null
                lastActiveTs = null
            }
        }

        // 2. Sudden flow increase / decrease (compare latest against preceding baseline)
        var suddenIncrease = false
        var suddenDecrease = false
        if (last24h.size >= 5) {
            val latest = abs(last24h.last().flowRate)
            val baseline = last24h.dropLast(1).takeLast(10).map { abs(it.flowRate) }.average()
            if (latest > max(thresholds.normalFlowMaxLpm, baseline * 2.0) && (latest - baseline) >= 1.5) {
                suddenIncrease = true
            }
            if (baseline >= 1.0 && latest < baseline * 0.3 && (baseline - latest) >= 1.0) {
                suddenDecrease = true
            }
        }

        // 3. Unusual night consumption (00:00 .. 04:59 local time)
        val cal = Calendar.getInstance()
        val unusualNight = last24h.any { r ->
            cal.timeInMillis = r.timestampUtcMillis
            val hour = cal.get(Calendar.HOUR_OF_DAY)
            hour in 0..4 && abs(r.flowRate) > thresholds.zeroToleranceLpm
        }

        // 4. Reverse flow (in recent 15 minutes or latest reading)
        val recentCutoff = nowMillis - 15 * 60 * 1000L
        val reverseFlow = last24h.any { r ->
            r.timestampUtcMillis >= recentCutoff && detectFlowDirection(r, thresholds) == FlowDirection.REVERSE
        }

        var probability = 0
        if (continuousFlowDetected) probability += 45
        if (unusualNight) probability += 30
        if (suddenIncrease) probability += 15
        if (suddenDecrease) probability += 10
        if (reverseFlow) probability += 20
        probability = probability.coerceIn(0, 100)

        val status = when {
            probability >= 70 || (continuousFlowDetected && unusualNight) -> LeakageStatus.CRITICAL
            probability >= 25 || continuousFlowDetected || suddenIncrease || suddenDecrease || unusualNight || reverseFlow ->
                LeakageStatus.WARNING
            else -> LeakageStatus.NORMAL
        }

        val reasons = buildList {
            if (continuousFlowDetected) add("Continuous flow ≥ 30 min")
            if (unusualNight) add("Night flow (00:00–05:00)")
            if (suddenIncrease) add("Sudden flow spike")
            if (suddenDecrease) add("Sudden flow drop")
            if (reverseFlow) add("Reverse flow")
        }
        val summary = if (reasons.isEmpty()) "No anomalies detected" else reasons.joinToString(" · ")

        return LeakageAnalysis(
            leakageStatus = status,
            leakageProbability = probability,
            continuousFlowDetected = continuousFlowDetected,
            suddenFlowIncreaseDetected = suddenIncrease,
            suddenFlowDecreaseDetected = suddenDecrease,
            unusualNightConsumptionDetected = unusualNight,
            reverseFlowDetected = reverseFlow,
            summary = summary
        )
    }

    fun evaluateLeakageAlerts(
        analysis: LeakageAnalysis,
        latestReading: SensorReading?,
        nowMillis: Long = System.currentTimeMillis()
    ): List<FlowAlert> {
        val ts = latestReading?.timestampUtcMillis ?: nowMillis
        return buildList {
            if (analysis.continuousFlowDetected) {
                add(
                    FlowAlert(
                        id = "alert_continuous_flow_$ts",
                        type = AlertType.CONTINUOUS_FLOW,
                        title = "Continuous Flow Detected",
                        message = "Water flow has remained active for ≥ 30 minutes (${analysis.leakageProbability}% leak risk).",
                        timestampMillis = ts,
                        isActive = true
                    )
                )
            }
            if (analysis.unusualNightConsumptionDetected) {
                add(
                    FlowAlert(
                        id = "alert_night_flow_$ts",
                        type = AlertType.NIGHT_CONSUMPTION,
                        title = "Unusual Night Consumption",
                        message = "Water flow detected between 00:00 and 05:00 local time.",
                        timestampMillis = ts,
                        isActive = true
                    )
                )
            }
            if (analysis.suddenFlowIncreaseDetected) {
                add(
                    FlowAlert(
                        id = "alert_sudden_spike_$ts",
                        type = AlertType.SUDDEN_FLOW_SPIKE,
                        title = "Sudden Flow Increase",
                        message = "Flow rate spiked abruptly to ${formatDecimal(abs(latestReading?.flowRate ?: 0.0))} L/min.",
                        timestampMillis = ts,
                        isActive = true
                    )
                )
            }
            if (analysis.suddenFlowDecreaseDetected) {
                add(
                    FlowAlert(
                        id = "alert_sudden_drop_$ts",
                        type = AlertType.SUDDEN_FLOW_DROP,
                        title = "Sudden Flow Drop",
                        message = "Flow rate dropped abruptly to ${formatDecimal(abs(latestReading?.flowRate ?: 0.0))} L/min.",
                        timestampMillis = ts,
                        isActive = true
                    )
                )
            }
            if (analysis.reverseFlowDetected) {
                add(
                    FlowAlert(
                        id = "alert_reverse_flow_$ts",
                        type = AlertType.REVERSE_FLOW,
                        title = "Reverse Flow Detected",
                        message = "Reverse water flow direction detected on the sensor line.",
                        timestampMillis = ts,
                        isActive = true
                    )
                )
            }
        }
    }

    fun deriveSensorHealthLabel(
        connectionState: ConnectionState,
        latestReading: SensorReading?
    ): String {
        return when {
            connectionState == ConnectionState.DISCONNECTED ||
                connectionState == ConnectionState.DATABASE_ERROR -> "Offline"
            connectionState == ConnectionState.STALE_DATA -> "Degraded (Stale)"
            latestReading?.supplyVoltageV != null && latestReading.supplyVoltageV < 3.0 -> "Low Voltage"
            latestReading?.rssiDbm != null && latestReading.rssiDbm < -85 -> "Weak Signal"
            connectionState == ConnectionState.CONNECTED_RECEIVING ||
                connectionState == ConnectionState.CONNECTED_NO_FLOW -> "Healthy"
            else -> "Checking..."
        }
    }

    fun deriveCalibrationStatusLabel(
        latestReading: SensorReading?,
        defaultFactor: Double = 450.0
    ): String {
        val factor = latestReading?.calibrationFactor
        return if (factor != null) {
            "Calibrated (${formatDecimal(factor, 1)} p/L)"
        } else {
            "Default (${formatDecimal(defaultFactor, 1)} p/L)"
        }
    }

    fun parseUtcTimestampMillis(iso: String): Long? {
        // Normalize Postgres 1..6 digit fractional seconds (e.g. .123456 -> .123) and trailing +00:00 -> Z
        var cleaned = iso.trim()
        cleaned = cleaned.replace(Regex("(\\.\\d{3})\\d+"), "$1")
        cleaned = cleaned.replace(Regex("([+-]00:00|\\+0000|\\+00)$"), "Z")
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
