package com.arnav.flowmeter.data.state

import com.arnav.flowmeter.data.demo.DemoSensorDataSource
import com.arnav.flowmeter.data.domain.FlowClassifier
import com.arnav.flowmeter.data.model.AnalyticsTimeRange
import com.arnav.flowmeter.data.model.ConnectionState
import com.arnav.flowmeter.data.model.DeviceInfo
import com.arnav.flowmeter.data.model.FlowAlert
import com.arnav.flowmeter.data.model.FlowCondition
import com.arnav.flowmeter.data.model.FlowThresholds
import com.arnav.flowmeter.data.model.MonitoringSession
import com.arnav.flowmeter.data.model.SensorReading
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
    val isDemoMode: Boolean = true,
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
    val samplingIntervalDefaultSec: Double = 2.0
) {
    val isMonitoringActive: Boolean
        get() = connectionState == ConnectionState.CONNECTED_RECEIVING ||
            connectionState == ConnectionState.CONNECTED_NO_FLOW

    val isStale: Boolean
        get() = connectionState == ConnectionState.STALE_DATA

    val selectedSession: MonitoringSession?
        get() = sessions.firstOrNull { it.id == selectedSessionId } ?: sessions.firstOrNull()
}

/**
 * Centralized state holder for Overview, Analytics, Alerts, Device, and Research & Diagnostics.
 */
class FlowMeterStateHolder(
    private val repository: SensorRepository = SensorRepository()
) {
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)

    private val _uiState = MutableStateFlow(
        FlowMeterUiState(
            isDemoMode = !repository.isSupabaseConfigured,
            isSupabaseConfigured = repository.isSupabaseConfigured
        )
    )
    val uiState: StateFlow<FlowMeterUiState> = _uiState.asStateFlow()

    private var liveLoopJob: Job? = null
    private var realtimeCollectJob: Job? = null
    private var stalenessTickerJob: Job? = null

    init {
        startStalenessTicker()
        if (_uiState.value.isDemoMode) {
            startDemoMode()
        } else {
            startLiveSupabaseMode()
        }
    }

    fun setDemoMode(enabled: Boolean) {
        if (!enabled && !repository.isSupabaseConfigured) {
            _uiState.update {
                it.copy(
                    isDemoMode = false,
                    isLoading = false,
                    databaseError = "Supabase credentials not configured (SUPABASE_URL / SUPABASE_ANON_KEY).",
                    connectionState = ConnectionState.DATABASE_ERROR
                )
            }
            stopAllStreams()
            return
        }
        _uiState.update { it.copy(isDemoMode = enabled, databaseError = null) }
        if (enabled) {
            startDemoMode()
        } else {
            startLiveSupabaseMode()
        }
    }

    fun updateThresholds(newThresholds: FlowThresholds) {
        _uiState.update { state ->
            val now = System.currentTimeMillis()
            val conn = FlowClassifier.evaluateConnectionState(
                isLoading = state.isLoading,
                hasDatabaseError = state.databaseError != null,
                device = state.device,
                latestReading = state.latestReading,
                nowMillis = now,
                thresholds = newThresholds
            )
            val cond = if (conn == ConnectionState.CONNECTED_RECEIVING || conn == ConnectionState.CONNECTED_NO_FLOW) {
                FlowClassifier.classifyFlow(state.latestReading?.flowRate, state.flowCondition, newThresholds)
            } else {
                FlowCondition.UNKNOWN
            }
            val alert = FlowClassifier.evaluateAlert(conn, cond, state.latestReading, now)
            state.copy(
                thresholds = newThresholds,
                connectionState = conn,
                flowCondition = cond,
                activeAlert = alert
            )
        }
    }

    fun selectAnalyticsTimeRange(range: AnalyticsTimeRange) {
        _uiState.update { state ->
            val filtered = filterReadings(
                readings = state.historicalReadings,
                range = range,
                customStart = state.customRangeStartMillis,
                customEnd = state.customRangeEndMillis
            )
            val sessions = FlowClassifier.groupIntoSessions(filtered)
            state.copy(
                selectedTimeRange = range,
                filteredAnalyticsReadings = filtered,
                sessions = sessions,
                selectedSessionId = sessions.firstOrNull()?.id
            )
        }
        if (!_uiState.value.isDemoMode && repository.isSupabaseConfigured) {
            refreshHistoricalFromSupabase()
        }
    }

    fun setCustomDateRange(startMillis: Long, endMillis: Long) {
        val normalizedStart = minOf(startMillis, endMillis)
        val normalizedEnd = maxOf(startMillis, endMillis)
        _uiState.update { state ->
            val filtered = filterReadings(
                readings = state.historicalReadings,
                range = AnalyticsTimeRange.CUSTOM,
                customStart = normalizedStart,
                customEnd = normalizedEnd
            )
            val sessions = FlowClassifier.groupIntoSessions(filtered)
            state.copy(
                selectedTimeRange = AnalyticsTimeRange.CUSTOM,
                customRangeStartMillis = normalizedStart,
                customRangeEndMillis = normalizedEnd,
                filteredAnalyticsReadings = filtered,
                sessions = sessions,
                selectedSessionId = sessions.firstOrNull()?.id
            )
        }
        if (!_uiState.value.isDemoMode && repository.isSupabaseConfigured) {
            refreshHistoricalFromSupabase()
        }
    }

    fun selectSession(sessionId: String) {
        _uiState.update { it.copy(selectedSessionId = sessionId) }
    }

    fun refreshNow() {
        if (_uiState.value.isDemoMode) {
            startDemoMode()
        } else {
            startLiveSupabaseMode()
        }
    }

    fun buildCsvExport(readings: List<SensorReading> = _uiState.value.filteredAnalyticsReadings): String {
        val sb = StringBuilder()
        sb.appendLine("id,device_id,timestamp_utc,timestamp_local,flow_rate_lpm,total_volume_l,pulse_count,pulse_frequency_hz,sampling_interval_s,calibration_factor")
        for (r in readings.sortedBy { it.timestampUtcMillis }) {
            val local = FlowClassifier.formatLocalFullDateTime(r.timestampUtcMillis)
            val freq = r.pulseFrequencyHz?.let { FlowClassifier.formatDecimal(it, 2) } ?: ""
            val interval = r.samplingIntervalSec?.let { FlowClassifier.formatDecimal(it, 2) } ?: ""
            val cal = r.calibrationFactor?.let { FlowClassifier.formatDecimal(it, 1) } ?: ""
            sb.appendLine(
                "${r.id},${r.deviceId},${r.timestampIso},$local," +
                    "${FlowClassifier.formatDecimal(r.flowRate, 3)}," +
                    "${FlowClassifier.formatDecimal(r.totalVolume, 3)}," +
                    "${r.pulseCount},$freq,$interval,$cal"
            )
        }
        return sb.toString()
    }

    private fun stopAllStreams() {
        liveLoopJob?.cancel()
        liveLoopJob = null
        realtimeCollectJob?.cancel()
        realtimeCollectJob = null
        repository.stopRealtime()
    }

    private fun startDemoMode() {
        stopAllStreams()
        val now = System.currentTimeMillis()
        val history = DemoSensorDataSource.generateHistoricalReadings(now)
        _uiState.update { state ->
            state.copy(
                isLoading = false,
                databaseError = null,
                device = DemoSensorDataSource.demoDevice,
                historicalReadings = history,
                liveReadings = history.takeLast(30)
            )
        }
        history.lastOrNull()?.let { ingestReading(it) }

        liveLoopJob = scope.launch {
            while (isActive) {
                delay(2_000L)
                val next = DemoSensorDataSource.nextLiveReading(System.currentTimeMillis())
                ingestReading(next)
            }
        }
    }

    private fun startLiveSupabaseMode() {
        stopAllStreams()
        _uiState.update { it.copy(isLoading = true, databaseError = null) }

        scope.launch {
            val devicesResult = repository.getDevices()
            val primaryDevice = devicesResult.getOrNull()?.firstOrNull()
            val latestResult = repository.getLatestReading(primaryDevice?.deviceId)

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
    }

    private fun refreshHistoricalFromSupabase() {
        scope.launch {
            val state = _uiState.value
            val now = System.currentTimeMillis()
            val since = when (state.selectedTimeRange) {
                AnalyticsTimeRange.CUSTOM -> state.customRangeStartMillis ?: (now - 24 * 3600 * 1000L)
                else -> now - (state.selectedTimeRange.durationMillis ?: (24 * 3600 * 1000L))
            }
            val until = if (state.selectedTimeRange == AnalyticsTimeRange.CUSTOM) state.customRangeEndMillis else null

            val result = repository.getHistoricalReadings(
                sinceMillis = since,
                untilMillis = until,
                deviceId = state.device?.deviceId,
                limit = 500
            )
            result.onSuccess { list ->
                _uiState.update { cur ->
                    val merged = mergeReadings(cur.historicalReadings, list)
                    val filtered = filterReadings(
                        readings = merged,
                        range = cur.selectedTimeRange,
                        customStart = cur.customRangeStartMillis,
                        customEnd = cur.customRangeEndMillis
                    )
                    val sessions = FlowClassifier.groupIntoSessions(filtered)
                    cur.copy(
                        historicalReadings = merged,
                        filteredAnalyticsReadings = filtered,
                        sessions = sessions,
                        selectedSessionId = cur.selectedSessionId ?: sessions.firstOrNull()?.id,
                        liveReadings = if (cur.liveReadings.isEmpty()) merged.takeLast(30) else cur.liveReadings
                    )
                }
            }.onFailure { err ->
                _uiState.update { it.copy(databaseError = err.message) }
            }
        }
    }

    private fun ingestReading(reading: SensorReading) {
        _uiState.update { state ->
            // Deduplicate by timestamp + id
            val existingByTs = state.historicalReadings.any {
                it.id == reading.id || it.timestampUtcMillis == reading.timestampUtcMillis
            }
            val updatedHistory = if (existingByTs) {
                state.historicalReadings
            } else {
                (state.historicalReadings + reading).sortedBy { it.timestampUtcMillis }
            }

            val updatedLive = (state.liveReadings + reading)
                .distinctBy { it.timestampUtcMillis }
                .sortedBy { it.timestampUtcMillis }
                .takeLast(40)

            val newest = updatedHistory.lastOrNull() ?: reading
            val now = System.currentTimeMillis()
            val conn = FlowClassifier.evaluateConnectionState(
                isLoading = false,
                hasDatabaseError = state.databaseError != null,
                device = state.device,
                latestReading = newest,
                nowMillis = now,
                thresholds = state.thresholds
            )
            val cond = if (conn == ConnectionState.CONNECTED_RECEIVING || conn == ConnectionState.CONNECTED_NO_FLOW) {
                FlowClassifier.classifyFlow(newest.flowRate, state.flowCondition, state.thresholds)
            } else {
                FlowCondition.UNKNOWN
            }

            val filtered = filterReadings(
                readings = updatedHistory,
                range = state.selectedTimeRange,
                customStart = state.customRangeStartMillis,
                customEnd = state.customRangeEndMillis
            )
            val sessions = FlowClassifier.groupIntoSessions(filtered)
            val currentSessionDuration = sessions.firstOrNull()?.durationSeconds ?: 0L

            val newAlert = FlowClassifier.evaluateAlert(conn, cond, newest, now)
            val updatedAlertHistory = if (
                newAlert != null &&
                state.alertHistory.firstOrNull()?.type != newAlert.type
            ) {
                (listOf(newAlert) + state.alertHistory).take(25)
            } else {
                state.alertHistory
            }

            state.copy(
                isLoading = false,
                latestReading = newest,
                liveReadings = updatedLive,
                historicalReadings = updatedHistory,
                filteredAnalyticsReadings = filtered,
                sessions = sessions,
                selectedSessionId = state.selectedSessionId ?: sessions.firstOrNull()?.id,
                connectionState = conn,
                flowCondition = cond,
                activeAlert = newAlert,
                alertHistory = updatedAlertHistory,
                sessionDurationSeconds = currentSessionDuration
            )
        }
    }

    private fun startStalenessTicker() {
        stalenessTickerJob?.cancel()
        stalenessTickerJob = scope.launch {
            while (isActive) {
                delay(2_000L)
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
                        state
                    } else {
                        val cond = if (conn == ConnectionState.CONNECTED_RECEIVING || conn == ConnectionState.CONNECTED_NO_FLOW) {
                            FlowClassifier.classifyFlow(state.latestReading?.flowRate, state.flowCondition, state.thresholds)
                        } else {
                            FlowCondition.UNKNOWN
                        }
                        val alert = FlowClassifier.evaluateAlert(conn, cond, state.latestReading, now)
                        state.copy(
                            connectionState = conn,
                            flowCondition = cond,
                            activeAlert = alert
                        )
                    }
                }
            }
        }
    }

    private fun mergeReadings(existing: List<SensorReading>, incoming: List<SensorReading>): List<SensorReading> {
        return (existing + incoming)
            .distinctBy { it.timestampUtcMillis }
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

    fun dispose() {
        stopAllStreams()
        stalenessTickerJob?.cancel()
    }
}
