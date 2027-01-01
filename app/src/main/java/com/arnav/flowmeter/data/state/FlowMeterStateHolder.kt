package com.arnav.flowmeter.data.state

import com.arnav.flowmeter.data.domain.FlowClassifier
import com.arnav.flowmeter.data.domain.DemoAction
import com.arnav.flowmeter.data.domain.DemoRun
import kotlinx.coroutines.cancel
import com.arnav.flowmeter.data.model.AnalyticsTimeRange
import com.arnav.flowmeter.data.model.BucketGranularity
import com.arnav.flowmeter.data.model.ConnectionState
import com.arnav.flowmeter.data.model.DeviceInfo
import com.arnav.flowmeter.data.model.FlowAlert
import com.arnav.flowmeter.data.model.FlowAnalyticsSummary
import com.arnav.flowmeter.data.model.FlowCondition
import com.arnav.flowmeter.data.model.FlowDirection
import com.arnav.flowmeter.data.model.FlowThresholds
import com.arnav.flowmeter.data.model.FlowUnit
import com.arnav.flowmeter.data.model.LeakageAnalysis
import com.arnav.flowmeter.data.model.MonitoringSession
import com.arnav.flowmeter.data.model.PdfReportData
import com.arnav.flowmeter.data.model.SensorReading
import com.arnav.flowmeter.data.model.VolumeBucket
import com.arnav.flowmeter.data.repository.SensorRepository
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch

data class FlowMeterUiState(
    val demo: DemoRun? = null,
    val demoFresh: Boolean = false,
    val isSupabaseConfigured: Boolean = false,
    val isLoading: Boolean = true,
    val databaseError: String? = null,
    val device: DeviceInfo? = null,
    val latestReading: SensorReading? = null,
    val liveReadings: List<SensorReading> = emptyList(),
    val historicalReadings: List<SensorReading> = emptyList(),
    val filteredAnalyticsReadings: List<SensorReading> = emptyList(),
    val sessions: List<MonitoringSession> = emptyList(),
    val selectedSessionId: String? = null,
    val selectedTimeRange: AnalyticsTimeRange = AnalyticsTimeRange.LAST_24H,
    val customRangeStartMillis: Long? = null,
    val customRangeEndMillis: Long? = null,
    val connectionState: ConnectionState = ConnectionState.LOADING,
    val flowCondition: FlowCondition = FlowCondition.UNKNOWN,
    val activeAlert: FlowAlert? = null,
    val alertHistory: List<FlowAlert> = emptyList(),
    val thresholds: FlowThresholds = FlowThresholds(),
    val sessionDurationSeconds: Long = 0L,
    val calibrationFactorDefault: Double = 450.0,
    val samplingIntervalDefaultSec: Double = 1.0,
    // Commercial Checklist 1: Overview & Live Monitoring
    val flowUnit: FlowUnit = FlowUnit.ML_PER_SEC,
    val pipeDiameterMm: Double = 25.0,
    val flowDirection: FlowDirection = FlowDirection.NONE,
    val currentFlowVelocityMs: Double = 0.0,
    val todayConsumptionLiters: Double = 0.0,
    val todayAvgFlowRateLpm: Double = 0.0,
    val todayPeakFlowRateLpm: Double = 0.0,
    // Commercial Checklist 2: Analytics & Statistics
    val selectedBucketGranularity: BucketGranularity = BucketGranularity.HOURLY,
    val hourlyBuckets: List<VolumeBucket> = emptyList(),
    val dailyBuckets: List<VolumeBucket> = emptyList(),
    val weeklyBuckets: List<VolumeBucket> = emptyList(),
    val monthlyBuckets: List<VolumeBucket> = emptyList(),
    val analyticsSummary: FlowAnalyticsSummary = FlowAnalyticsSummary(),
    // Commercial Checklist 3: Leakage & Anomaly Monitoring
    val leakageAnalysis: LeakageAnalysis = LeakageAnalysis(),
    // Commercial Checklist 4: Device Health & Calibration
    val sensorHealthLabel: String = "Checking...",
    val calibrationStatusLabel: String = "Default (450.0 p/L)"
) {
    val isMonitoringActive: Boolean
        get() = connectionState == ConnectionState.CONNECTED_RECEIVING ||
            connectionState == ConnectionState.CONNECTED_NO_FLOW

    val isStale: Boolean
        get() = connectionState == ConnectionState.STALE_DATA

    val selectedSession: MonitoringSession?
        get() = sessions.firstOrNull { it.id == selectedSessionId } ?: sessions.firstOrNull()

    val activeBuckets: List<VolumeBucket>
        get() = when (selectedBucketGranularity) {
            BucketGranularity.HOURLY -> hourlyBuckets
            BucketGranularity.DAILY -> dailyBuckets
            BucketGranularity.WEEKLY -> weeklyBuckets
            BucketGranularity.MONTHLY -> monthlyBuckets
        }

    val volumeUnitLabel: String
        get() = flowUnit.volumeShortLabel

    fun convertFlowRate(flowRateLpm: Double): Double = flowUnit.convertFromLpm(flowRateLpm)
    fun convertVolume(volumeLiters: Double): Double = flowUnit.convertVolumeFromLiters(volumeLiters)
}

/**
 * Centralized state holder for Overview, Analytics, Alerts, Device, and Research & Diagnostics.
 */
class FlowMeterStateHolder(
    private val repository: SensorRepository = SensorRepository()
) : androidx.lifecycle.ViewModel() {
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Default)

    private val _uiState = MutableStateFlow(
        FlowMeterUiState(
            isSupabaseConfigured = repository.isSupabaseConfigured
        )
    )
    val uiState: StateFlow<FlowMeterUiState> = _uiState.asStateFlow()

    private var realtimeCollectJob: Job? = null
    private var initialJob: Job? = null
    private var historyJob: Job? = null
    private var livePollJob: Job? = null
    private var stalenessTickerJob: Job? = null

    init {
        startStalenessTicker()
        startLiveOrReportUnconfigured()
    }

    private fun startLiveOrReportUnconfigured() {
        if (!repository.isSupabaseConfigured) {
            _uiState.update {
                it.copy(
                    isLoading = false,
                    databaseError = "Supabase credentials not configured (SUPABASE_URL / SUPABASE_ANON_KEY).",
                    connectionState = ConnectionState.DATABASE_ERROR
                )
            }
            stopAllStreams()
            return
        }
        startLiveSupabaseMode()
    }

    fun updateThresholds(newThresholds: FlowThresholds) {
        _uiState.update { state ->
            recomputeDerivedState(state.copy(thresholds = newThresholds))
        }
    }

    fun updateFlowUnit(unit: FlowUnit) {
        _uiState.update { it.copy(flowUnit = unit) }
    }

    fun updatePipeDiameterMm(diameterMm: Double) {
        val safe = if (diameterMm.isFinite()) diameterMm.coerceIn(1.0, 2000.0) else 25.0
        _uiState.update { state ->
            val velocity = FlowClassifier.computeFlowVelocityMs(
                flowRateLpm = state.latestReading?.flowRate ?: 0.0,
                pipeDiameterMm = safe
            )
            state.copy(
                pipeDiameterMm = safe,
                currentFlowVelocityMs = velocity
            )
        }
    }

    fun updateBucketGranularity(granularity: BucketGranularity) {
        _uiState.update { it.copy(selectedBucketGranularity = granularity) }
    }

    fun selectAnalyticsTimeRange(range: AnalyticsTimeRange) {
        _uiState.update { state ->
            recomputeDerivedState(state.copy(selectedTimeRange = range), resetSelectedSession = true)
        }
        if (repository.isSupabaseConfigured) {
            refreshHistoricalFromSupabase()
        }
    }

    fun setCustomDateRange(startMillis: Long, endMillis: Long) {
        val normalizedStart = minOf(startMillis, endMillis)
        val normalizedEnd = maxOf(startMillis, endMillis)
        _uiState.update { state ->
            recomputeDerivedState(
                state.copy(
                    selectedTimeRange = AnalyticsTimeRange.CUSTOM,
                    customRangeStartMillis = normalizedStart,
                    customRangeEndMillis = normalizedEnd
                ),
                resetSelectedSession = true
            )
        }
        if (repository.isSupabaseConfigured) {
            refreshHistoricalFromSupabase()
        }
    }

    fun selectSession(sessionId: String) {
        _uiState.update { it.copy(selectedSessionId = sessionId) }
    }

    fun demoAction(action: DemoAction) {
        _uiState.update { state ->
            val latest = state.latestReading
            val fresh = state.demoFresh && latest != null &&
                System.currentTimeMillis() - latest.timestampUtcMillis in -1000L..4000L
            when (action) {
                DemoAction.START -> if (fresh && state.demo == null)
                    state.copy(demo = DemoRun.begin(latest)) else state
                DemoAction.FINISH -> if (fresh) state.copy(demo = state.demo?.finish()) else state
                DemoAction.RESET -> state.copy(demo = null)
            }
        }
    }

    fun refreshNow() {
        startLiveOrReportUnconfigured()
    }

    fun buildCsvExport(readings: List<SensorReading> = _uiState.value.filteredAnalyticsReadings): String {
        if (readings.isEmpty()) return ""
        val sb = StringBuilder()
        sb.appendLine("id,device_id,timestamp_utc,timestamp_local,flow_rate_lpm,total_volume_l,pulse_count,pulse_frequency_hz,sampling_interval_s,calibration_factor,flow_ml_s,total_ml,total_pulses,sample_ms")
        for (r in readings.sortedBy { it.timestampUtcMillis }) {
            val local = FlowClassifier.formatLocalFullDateTime(r.timestampUtcMillis)
            val freq = r.pulseFrequencyHz?.let { FlowClassifier.formatDecimal(it, 2) } ?: ""
            val interval = r.samplingIntervalSec?.let { FlowClassifier.formatDecimal(it, 2) } ?: ""
            val cal = r.calibrationFactor?.let { FlowClassifier.formatDecimal(it, 1) } ?: ""
            sb.appendLine(
                "${r.id},${r.deviceId},${r.timestampIso},$local," +
                    "${FlowClassifier.formatDecimal(r.flowRate, 3)}," +
                    "${FlowClassifier.formatDecimal(r.totalVolume, 3)}," +
                    "${r.pulseCount},$freq,$interval,$cal,${r.flowRate * 1000 / 60},${r.totalVolume * 1000},${r.totalPulses ?: ""},${r.sampleMs ?: ""}"
            )
        }
        return sb.toString()
    }

    fun buildRawCsvExport(readings: List<SensorReading> = _uiState.value.historicalReadings): String {
        if (readings.isEmpty()) return ""
        val sb = StringBuilder()
        sb.appendLine(
            "id,device_id,timestamp_utc,timestamp_local,flow_rate_lpm,flow_direction,total_volume_l," +
                "pulse_count,pulse_frequency_hz,sampling_interval_s,calibration_factor," +
                "rssi_dbm,supply_voltage_v,battery_percent,uptime_sec,firmware_version," +
                "water_temp_c,water_pressure_bar,turbidity_ntu,ph_level,tds_ppm,ec_us_cm,boot_id,sample_ms,total_pulses,falling_edges,signal_high,reset_reason"
        )
        for (r in readings.sortedBy { it.timestampUtcMillis }) {
            val local = FlowClassifier.formatLocalFullDateTime(r.timestampUtcMillis)
            val freq = r.pulseFrequencyHz?.let { FlowClassifier.formatDecimal(it, 2) } ?: ""
            val interval = r.samplingIntervalSec?.let { FlowClassifier.formatDecimal(it, 2) } ?: ""
            val cal = r.calibrationFactor?.let { FlowClassifier.formatDecimal(it, 1) } ?: ""
            val rssi = r.rssiDbm?.toString() ?: ""
            val voltage = r.supplyVoltageV?.let { FlowClassifier.formatDecimal(it, 2) } ?: ""
            val battery = r.batteryPercent?.toString() ?: ""
            val uptime = r.uptimeSec?.toString() ?: ""
            val fw = r.firmwareVersion ?: ""
            val temp = r.waterTempC?.let { FlowClassifier.formatDecimal(it, 2) } ?: ""
            val pressure = r.waterPressureBar?.let { FlowClassifier.formatDecimal(it, 3) } ?: ""
            val turbidity = r.turbidityNtu?.let { FlowClassifier.formatDecimal(it, 2) } ?: ""
            val ph = r.phLevel?.let { FlowClassifier.formatDecimal(it, 2) } ?: ""
            val tds = r.tdsPpm?.let { FlowClassifier.formatDecimal(it, 1) } ?: ""
            val ec = r.ecUsCm?.let { FlowClassifier.formatDecimal(it, 1) } ?: ""
            val dir = FlowClassifier.detectFlowDirection(r, _uiState.value.thresholds).label
            sb.appendLine(
                "${r.id},${r.deviceId},${r.timestampIso},$local," +
                    "${FlowClassifier.formatDecimal(r.flowRate, 3)},$dir," +
                    "${FlowClassifier.formatDecimal(r.totalVolume, 3)}," +
                    "${r.pulseCount},$freq,$interval,$cal," +
                    "$rssi,$voltage,$battery,$uptime,$fw,$temp,$pressure,$turbidity,$ph,$tds,$ec,${r.bootId.orEmpty()},${r.sampleMs ?: ""},${r.totalPulses ?: ""}," +
                    "${r.fallingEdges ?: ""},${r.signalHigh ?: ""},${r.resetReason ?: ""}"
            )
        }
        return sb.toString()
    }

    fun buildAlertHistoryCsvExport(alerts: List<FlowAlert> = _uiState.value.alertHistory): String {
        if (alerts.isEmpty()) return ""
        val sb = StringBuilder()
        sb.appendLine("id,type,title,message,timestamp_utc,timestamp_local,is_active")
        for (a in alerts.sortedByDescending { it.timestampMillis }) {
            val utc = FlowClassifier.formatUtcIso(a.timestampMillis)
            val local = FlowClassifier.formatLocalFullDateTime(a.timestampMillis)
            val safeMsg = a.message.replace("\"", "\"\"")
            val safeTitle = a.title.replace("\"", "\"\"")
            sb.appendLine("${a.id},${a.type.name},\"$safeTitle\",\"$safeMsg\",$utc,$local,${a.isActive}")
        }
        return sb.toString()
    }

    fun buildPdfReportData(): PdfReportData {
        val state = _uiState.value
        val now = System.currentTimeMillis()
        return PdfReportData(
            generatedAtLabel = FlowClassifier.formatLocalFullDateTime(now),
            deviceName = state.device?.deviceName ?: "ESP32 FlowMeter",
            deviceId = state.device?.deviceId ?: "—",
            location = state.device?.location ?: "Unassigned",
            timeRangeLabel = state.selectedTimeRange.label,
            flowUnit = state.flowUnit,
            pipeDiameterMm = state.pipeDiameterMm,
            todayConsumptionLiters = state.todayConsumptionLiters,
            todayAvgFlowRateLpm = state.todayAvgFlowRateLpm,
            todayPeakFlowRateLpm = state.todayPeakFlowRateLpm,
            analyticsSummary = state.analyticsSummary,
            leakageAnalysis = state.leakageAnalysis,
            sensorHealthLabel = state.sensorHealthLabel,
            calibrationStatusLabel = state.calibrationStatusLabel,
            totalReadingsCount = state.filteredAnalyticsReadings.size,
            totalAlertsCount = state.alertHistory.size,
            topSessions = state.sessions.take(10),
            recentAlerts = state.alertHistory.take(15)
        )
    }


    private fun stopAllStreams() {
        initialJob?.cancel()
        historyJob?.cancel()
        realtimeCollectJob?.cancel()
        realtimeCollectJob = null
        livePollJob?.cancel()
        livePollJob = null
        repository.stopRealtime()
    }

    private fun startLiveSupabaseMode() {
        stopAllStreams()
        _uiState.update { it.copy(isLoading = true, databaseError = null) }

        initialJob = scope.launch {
            val devicesResult = repository.getDevices()
            val primaryDevice = devicesResult.getOrNull()?.firstOrNull()
            if (primaryDevice == null) {
                _uiState.update { it.copy(isLoading = false, databaseError =
                    devicesResult.exceptionOrNull()?.message ?: "No registered device") }
                return@launch
            }
            val latestResult = repository.getLatestReading(primaryDevice.deviceId)

            val dbError = devicesResult.exceptionOrNull()?.message
                ?: latestResult.exceptionOrNull()?.message

            _uiState.update { state ->
                state.copy(
                    isLoading = false,
                    databaseError = dbError,
                    device = primaryDevice
                )
            }

            latestResult.getOrNull()?.let { ingestReading(it) }
            refreshHistoricalFromSupabase()
        }

        repository.startRealtime(scope)
        realtimeCollectJob = scope.launch {
            repository.realtimeReadings.collect { incoming ->
                ingestReading(incoming)
            }
        }

        // Resilient REST polling fallback in case WebSocket is blocked or drops
        livePollJob = scope.launch {
            while (isActive) {
                delay(1_000L)
                val deviceId = _uiState.value.device?.deviceId ?: continue
                repository.getLatestReading(deviceId).getOrNull()?.let { latest ->
                    val currentLatest = _uiState.value.latestReading
                    if (currentLatest == null ||
                        latest.id != currentLatest.id ||
                        latest.timestampUtcMillis > currentLatest.timestampUtcMillis
                    ) {
                        ingestReading(latest)
                    }
                }
            }
        }
    }

    private fun refreshHistoricalFromSupabase() {
        historyJob?.cancel()
        historyJob = scope.launch {
            val state = _uiState.value
            if (state.device == null) return@launch
            val now = System.currentTimeMillis()
            val since = when (state.selectedTimeRange) {
                AnalyticsTimeRange.CUSTOM -> state.customRangeStartMillis ?: (now - 24 * 3600 * 1000L)
                else -> now - (state.selectedTimeRange.durationMillis ?: (24 * 3600 * 1000L))
            }
            val until = if (state.selectedTimeRange == AnalyticsTimeRange.CUSTOM) state.customRangeEndMillis else null

            val result = repository.getHistoricalReadings(
                sinceMillis = since,
                untilMillis = until ?: now,
                deviceId = state.device.deviceId,
                limit = 500
            )
            result.onSuccess { list ->
                _uiState.update { cur ->
                    val merged = mergeReadings(cur.historicalReadings, list)
                    val updated = cur.copy(
                        historicalReadings = merged,
                        liveReadings = if (cur.liveReadings.isEmpty()) merged.takeLast(30) else cur.liveReadings
                    )
                    recomputeDerivedState(updated)
                }
            }.onFailure { err ->
                _uiState.update { it.copy(databaseError = err.message) }
            }
        }
    }

    private fun ingestReading(reading: SensorReading) {
        _uiState.update { state ->
            if (state.device?.deviceId != reading.deviceId) return@update state
            val previous = state.latestReading
            if (previous != null && reading.id <= previous.id) return@update state
            // A single fresh database timestamp can be a delayed retry. Require
            // consecutive samples from this boot before enabling a test.
            val livePair = previous != null && previous.bootId == reading.bootId &&
                previous.sampleMs != null && reading.sampleMs != null &&
                reading.sampleMs - previous.sampleMs in 1L..4000L &&
                System.currentTimeMillis() - previous.timestampUtcMillis in -1000L..5000L
            val history = state.historicalReadings
            val updatedHistory = if (history.isEmpty() || reading.timestampUtcMillis > history.last().timestampUtcMillis)
                history + reading else mergeReadings(history, listOf(reading))

            val updatedLive = (state.liveReadings + reading)
                .distinctBy { it.id }
                .sortedBy { it.timestampUtcMillis }
                .takeLast(40)

            recomputeDerivedState(
                state.copy(
                    isLoading = false,
                    latestReading = reading,
                    demo = state.demo?.accept(reading),
                    demoFresh = livePair && System.currentTimeMillis() - reading.timestampUtcMillis in -1000L..4000L,
                    liveReadings = updatedLive,
                    historicalReadings = updatedHistory
                ),
                appendLeakageAlerts = true
            )
        }
    }

    private fun startStalenessTicker() {
        stalenessTickerJob?.cancel()
        stalenessTickerJob = scope.launch {
            while (isActive) {
                delay(1_000L)
                _uiState.update { state ->
                    val now = System.currentTimeMillis()
                    val conn = FlowClassifier.evaluateConnectionState(
                        isLoading = state.isLoading,
                        hasDatabaseError = state.databaseError != null,
                        device = state.device,
                        latestReading = state.latestReading,
                        nowMillis = now,
                        thresholds = state.thresholds
                    )
                    if (conn == state.connectionState) {
                        if (state.demoFresh && now - (state.latestReading?.timestampUtcMillis ?: 0L) > 4000L)
                            state.copy(demoFresh = false) else state
                    } else {
                        recomputeDerivedState(state, nowMillis = now)
                    }
                }
            }
        }
    }

    private fun recomputeDerivedState(
        state: FlowMeterUiState,
        nowMillis: Long = System.currentTimeMillis(),
        resetSelectedSession: Boolean = false,
        appendLeakageAlerts: Boolean = false
    ): FlowMeterUiState {
        val newest = state.latestReading
        val conn = FlowClassifier.evaluateConnectionState(
            isLoading = state.isLoading,
            hasDatabaseError = state.databaseError != null,
            device = state.device,
            latestReading = newest,
            nowMillis = nowMillis,
            thresholds = state.thresholds
        )
        val cond = if (conn == ConnectionState.CONNECTED_RECEIVING || conn == ConnectionState.CONNECTED_NO_FLOW) {
            FlowClassifier.classifyFlow(newest?.flowRate, state.flowCondition, state.thresholds)
        } else {
            FlowCondition.UNKNOWN
        }

        val filtered = filterReadings(
            readings = state.historicalReadings,
            range = state.selectedTimeRange,
            customStart = state.customRangeStartMillis,
            customEnd = state.customRangeEndMillis
        )
        val sessions = FlowClassifier.groupIntoSessions(filtered)
        val currentSessionDuration = sessions.firstOrNull()?.durationSeconds ?: 0L

        val direction = if (conn == ConnectionState.CONNECTED_RECEIVING || conn == ConnectionState.CONNECTED_NO_FLOW) {
            FlowClassifier.detectFlowDirection(newest, state.thresholds)
        } else {
            FlowDirection.NONE
        }
        val velocity = if (conn == ConnectionState.CONNECTED_RECEIVING) {
            FlowClassifier.computeFlowVelocityMs(newest?.flowRate ?: 0.0, state.pipeDiameterMm)
        } else {
            0.0
        }

        val (todayVol, todayAvg, todayPeak) = FlowClassifier.computeTodayMetrics(
            readings = state.historicalReadings,
            nowMillis = nowMillis
        )

        val hourly = FlowClassifier.bucketReadings(filtered, BucketGranularity.HOURLY)
        val daily = FlowClassifier.bucketReadings(state.historicalReadings, BucketGranularity.DAILY)
        val weekly = FlowClassifier.bucketReadings(state.historicalReadings, BucketGranularity.WEEKLY)
        val monthly = FlowClassifier.bucketReadings(state.historicalReadings, BucketGranularity.MONTHLY)

        val summary = FlowClassifier.computeAnalyticsSummary(
            filteredReadings = filtered,
            allReadings = state.historicalReadings,
            sessions = sessions,
            range = state.selectedTimeRange,
            customStartMillis = state.customRangeStartMillis,
            customEndMillis = state.customRangeEndMillis,
            thresholds = state.thresholds,
            nowMillis = nowMillis
        )

        val leakage = FlowClassifier.analyzeLeakage(
            readings = state.historicalReadings,
            thresholds = state.thresholds,
            nowMillis = nowMillis
        )

        val newAlert = FlowClassifier.evaluateAlert(conn, cond, newest, nowMillis)
        val leakageAlerts = if (appendLeakageAlerts) {
            FlowClassifier.evaluateLeakageAlerts(leakage, newest, nowMillis)
        } else {
            emptyList()
        }

        val existingHeadType = state.alertHistory.firstOrNull()?.type
        val incomingAlerts = buildList {
            if (newAlert != null && existingHeadType != newAlert.type) {
                add(newAlert)
            }
            for (la in leakageAlerts) {
                if (state.alertHistory.none { it.type == la.type && (nowMillis - it.timestampMillis) < 15 * 60 * 1000L }) {
                    add(la)
                }
            }
        }
        val updatedAlertHistory = if (incomingAlerts.isNotEmpty()) {
            (incomingAlerts + state.alertHistory).take(50)
        } else {
            state.alertHistory
        }

        val healthLabel = FlowClassifier.deriveSensorHealthLabel(conn, newest)
        val calLabel = FlowClassifier.deriveCalibrationStatusLabel(newest, state.calibrationFactorDefault)
        val updatedDevice = state.device?.copy(
            sensorHealthLabel = healthLabel,
            calibrationStatusLabel = calLabel
        )

        return state.copy(
            device = updatedDevice,
            filteredAnalyticsReadings = filtered,
            sessions = sessions,
            selectedSessionId = if (resetSelectedSession) {
                sessions.firstOrNull()?.id
            } else {
                state.selectedSessionId ?: sessions.firstOrNull()?.id
            },
            connectionState = conn,
            flowCondition = cond,
            activeAlert = newAlert,
            alertHistory = updatedAlertHistory,
            sessionDurationSeconds = currentSessionDuration,
            flowDirection = direction,
            currentFlowVelocityMs = velocity,
            todayConsumptionLiters = todayVol,
            todayAvgFlowRateLpm = todayAvg,
            todayPeakFlowRateLpm = todayPeak,
            hourlyBuckets = hourly,
            dailyBuckets = daily,
            weeklyBuckets = weekly,
            monthlyBuckets = monthly,
            analyticsSummary = summary,
            leakageAnalysis = leakage,
            sensorHealthLabel = healthLabel,
            calibrationStatusLabel = calLabel
        )
    }

    private fun mergeReadings(existing: List<SensorReading>, incoming: List<SensorReading>): List<SensorReading> {
        return (existing + incoming)
            .distinctBy { it.id }
            .sortedBy { it.timestampUtcMillis }
    }

    private fun filterReadings(
        readings: List<SensorReading>,
        range: AnalyticsTimeRange,
        customStart: Long?,
        customEnd: Long?
    ): List<SensorReading> {
        if (readings.isEmpty()) return emptyList()
        val now = System.currentTimeMillis()
        return when (range) {
            AnalyticsTimeRange.CUSTOM -> {
                val start = customStart ?: (now - 24 * 3600 * 1000L)
                val end = customEnd ?: now
                readings.filter { it.timestampUtcMillis in start..end }
            }
            else -> {
                val window = range.durationMillis ?: (24 * 3600 * 1000L)
                val cutoff = now - window
                readings.filter { it.timestampUtcMillis >= cutoff }
            }
        }
    }

    override fun onCleared() {
        stopAllStreams()
        stalenessTickerJob?.cancel()
        scope.cancel()
    }
}
