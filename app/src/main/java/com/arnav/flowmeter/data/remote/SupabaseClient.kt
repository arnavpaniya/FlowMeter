package com.arnav.flowmeter.data.remote

import com.arnav.flowmeter.data.domain.FlowClassifier
import com.arnav.flowmeter.data.model.DeviceInfo
import com.arnav.flowmeter.data.model.SensorReading
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.Response
import okhttp3.WebSocket
import okhttp3.WebSocketListener
import org.json.JSONArray
import org.json.JSONObject
import java.net.URLEncoder
import java.util.concurrent.TimeUnit

/**
 * Centralized Supabase REST + Realtime WebSocket client for `devices` and `sensor_readings`.
 */
class SupabaseClient {

    private val httpClient = OkHttpClient.Builder()
        .connectTimeout(10, TimeUnit.SECONDS)
        .readTimeout(15, TimeUnit.SECONDS)
        .pingInterval(25, TimeUnit.SECONDS)
        .build()

    private val _realtimeReadings = MutableSharedFlow<SensorReading>(extraBufferCapacity = 64)
    val realtimeReadings: SharedFlow<SensorReading> = _realtimeReadings.asSharedFlow()

    private var reconnectJob: Job? = null
    @Volatile private var webSocket: WebSocket? = null
    private var heartbeatJob: Job? = null
    private var refCounter = 1

    suspend fun fetchDevices(): Result<List<DeviceInfo>> = withContext(Dispatchers.IO) {
        if (!SupabaseConfig.isConfigured) {
            return@withContext Result.failure(IllegalStateException("Supabase credentials not configured"))
        }
        runCatching {
            val url = "${SupabaseConfig.restBaseUrl}/devices?select=*&order=created_at.desc"
            val body = executeGet(url)
            val array = JSONArray(body)
            buildList {
                for (i in 0 until array.length()) {
                    parseDevice(array.optJSONObject(i))?.let { add(it) }
                }
            }
        }
    }

    suspend fun fetchLatestReading(deviceId: String? = null): Result<SensorReading?> = withContext(Dispatchers.IO) {
        if (!SupabaseConfig.isConfigured) {
            return@withContext Result.failure(IllegalStateException("Supabase credentials not configured"))
        }
        runCatching {
            val deviceFilter = if (!deviceId.isNullOrBlank()) {
                "&device_id=eq.${URLEncoder.encode(deviceId, "UTF-8")}"
            } else {
                ""
            }
            val url = "${SupabaseConfig.restBaseUrl}/sensor_readings?select=*$deviceFilter&order=timestamp.desc&limit=1"
            val body = executeGet(url)
            val array = JSONArray(body)
            if (array.length() > 0) parseReading(array.optJSONObject(0)) else null
        }
    }

    suspend fun fetchReadings(
        sinceUtcIso: String,
        untilUtcIso: String? = null,
        deviceId: String? = null,
        limit: Int = 500
    ): Result<List<SensorReading>> = withContext(Dispatchers.IO) {
        if (!SupabaseConfig.isConfigured) {
            return@withContext Result.failure(IllegalStateException("Supabase credentials not configured"))
        }
        runCatching {
            val sb = StringBuilder("${SupabaseConfig.restBaseUrl}/sensor_readings?select=*")
            sb.append("&timestamp=gte.${URLEncoder.encode(sinceUtcIso, "UTF-8")}")
            if (!untilUtcIso.isNullOrBlank()) {
                sb.append("&timestamp=lte.${URLEncoder.encode(untilUtcIso, "UTF-8")}")
            }
            if (!deviceId.isNullOrBlank()) {
                sb.append("&device_id=eq.${URLEncoder.encode(deviceId, "UTF-8")}")
            }
            require(limit > 0)
            sb.append("&order=timestamp.asc,id.asc&limit=$limit")
            buildList {
                var offset = 0
                while (true) {
                    val page = JSONArray(executeGet("$sb&offset=$offset"))
                    for (i in 0 until page.length()) {
                        parseReading(page.optJSONObject(i))?.let { add(it) }
                    }
                    offset += page.length()
                    if (page.length() < limit) break
                }
            }
        }
    }

    @Synchronized
    fun startRealtimeSubscription(scope: CoroutineScope) {
        if (!SupabaseConfig.isConfigured) return
        stopRealtimeSubscription()

        val request = Request.Builder()
            .url(SupabaseConfig.realtimeWebSocketUrl)
            .build()

        webSocket = httpClient.newWebSocket(request, object : WebSocketListener() {
            override fun onOpen(webSocket: WebSocket, response: Response) {
                val joinPayload = JSONObject().apply {
                    put("topic", "realtime:public:sensor_readings")
                    put("event", "phx_join")
                    put("payload", JSONObject().apply {
                        if (SupabaseConfig.anonKey.startsWith("eyJ")) {
                            put("access_token", SupabaseConfig.anonKey)
                        }
                        put("config", JSONObject().apply {
                            put("postgres_changes", JSONArray().apply {
                                put(JSONObject().apply {
                                    put("event", "INSERT")
                                    put("schema", "public")
                                    put("table", "sensor_readings")
                                })
                            })
                        })
                    })
                    put("ref", (refCounter++).toString())
                }
                webSocket.send(joinPayload.toString())

                heartbeatJob?.cancel()
                heartbeatJob = scope.launch(Dispatchers.IO) {
                    while (isActive) {
                        delay(25_000L)
                        val hb = JSONObject().apply {
                            put("topic", "phoenix")
                            put("event", "heartbeat")
                            put("payload", JSONObject())
                            put("ref", (refCounter++).toString())
                        }
                        webSocket.send(hb.toString())
                    }
                }
            }

            override fun onMessage(webSocket: WebSocket, text: String) {
                try {
                    val root = JSONObject(text)
                    val event = root.optString("event")
                    if (event == "postgres_changes") {
                        val payload = root.optJSONObject("payload")
                        val data = payload?.optJSONObject("data")
                        val record = data?.optJSONObject("record") ?: payload?.optJSONObject("record")
                        parseReading(record)?.let { reading ->
                            _realtimeReadings.tryEmit(reading)
                        }
                    }
                } catch (_: Exception) {
                }
            }

            override fun onFailure(webSocket: WebSocket, t: Throwable, response: Response?) {
                reconnect(webSocket, scope)
            }

            override fun onClosed(webSocket: WebSocket, code: Int, reason: String) {
                reconnect(webSocket, scope)
            }
        })
    }

    @Synchronized
    private fun reconnect(socket: WebSocket, scope: CoroutineScope) {
        if (socket !== webSocket) return
        heartbeatJob?.cancel()
        reconnectJob?.cancel()
        reconnectJob = scope.launch {
            delay(3000L)
            synchronized(this@SupabaseClient) {
                if (isActive && webSocket === socket) startRealtimeSubscription(scope)
            }
        }
    }

    @Synchronized
    fun stopRealtimeSubscription() {
        reconnectJob?.cancel()
        reconnectJob = null
        heartbeatJob?.cancel()
        heartbeatJob = null
        webSocket?.close(1000, "Client closed")
        webSocket = null
    }

    private fun executeGet(url: String): String {
        val request = Request.Builder()
            .url(url)
            .addHeader("apikey", SupabaseConfig.anonKey)
            .apply { if (SupabaseConfig.anonKey.startsWith("eyJ")) addHeader("Authorization", "Bearer ${SupabaseConfig.anonKey}") }
            .addHeader("Accept", "application/json")
            .get()
            .build()

        httpClient.newCall(request).execute().use { response ->
            val body = response.body?.string().orEmpty()
            if (!response.isSuccessful) {
                throw IllegalStateException("Supabase HTTP ${response.code}: $body")
            }
            return body
        }
    }

    internal fun parseDevice(obj: JSONObject?): DeviceInfo? {
        if (obj == null) return null
        val id = obj.optString("device_id").takeIf { it.isNotBlank() } ?: return null
        return DeviceInfo(
            deviceId = id,
            deviceName = obj.optString("device_name", "ESP32 FlowMeter"),
            location = obj.optString("location", "Unassigned"),
            status = obj.optBoolean("status", true),
            createdAtIso = obj.optString("created_at", "")
        )
    }

    internal fun parseReading(obj: JSONObject?): SensorReading? {
        if (obj == null) return null
        val id = obj.optLong("id", -1L)
        val deviceId = obj.optString("device_id").takeIf { it.isNotBlank() } ?: return null
        val flowRate = obj.optDouble("flow_rate", Double.NaN)
        val totalVolume = obj.optDouble("total_volume", Double.NaN)
        val pulseCount = obj.optInt("pulse_count", -1)
        val timestampIso = obj.optString("timestamp").takeIf { it.isNotBlank() } ?: return null
        val tsMillis = FlowClassifier.parseUtcTimestampMillis(timestampIso) ?: return null

        if (!flowRate.isFinite()) return null
        if (!totalVolume.isFinite() || totalVolume < 0.0) return null
        if (pulseCount < 0) return null

        val freq = optFiniteDouble(obj, "pulse_frequency")?.takeIf { it >= 0.0 }
        val interval = optFiniteDouble(obj, "sampling_interval")?.takeIf { it > 0.0 }
        val calFactor = optFiniteDouble(obj, "calibration_factor")?.takeIf { it > 0.0 }

        val rssi = optIntNullable(obj, "rssi") ?: optIntNullable(obj, "rssi_dbm")
        val supplyVoltage = (optFiniteDouble(obj, "supply_voltage") ?: optFiniteDouble(obj, "supply_voltage_v"))
            ?.takeIf { it >= 0.0 }
        val battery = (optIntNullable(obj, "battery_level") ?: optIntNullable(obj, "battery_percent"))
            ?.coerceIn(0, 100)
        val uptime = optLongNullable(obj, "uptime_sec")?.takeIf { it >= 0L }
        val firmware = optStringNullable(obj, "firmware_version")

        val waterTemp = optFiniteDouble(obj, "water_temp_c")
        val waterPressure = optFiniteDouble(obj, "water_pressure_bar")?.takeIf { it >= 0.0 }
        val turbidity = optFiniteDouble(obj, "turbidity_ntu")?.takeIf { it >= 0.0 }
        val ph = optFiniteDouble(obj, "ph_level")?.takeIf { it in 0.0..14.0 }
        val tds = optFiniteDouble(obj, "tds_ppm")?.takeIf { it >= 0.0 }
        val ec = optFiniteDouble(obj, "ec_us_cm")?.takeIf { it >= 0.0 }
        val direction = optStringNullable(obj, "flow_direction")

        return SensorReading(
            id = if (id >= 0L) id else tsMillis,
            deviceId = deviceId,
            flowRate = flowRate,
            totalVolume = totalVolume,
            pulseCount = pulseCount,
            timestampUtcMillis = tsMillis,
            timestampIso = timestampIso,
            pulseFrequencyHz = freq,
            samplingIntervalSec = interval,
            calibrationFactor = calFactor,
            rssiDbm = rssi,
            supplyVoltageV = supplyVoltage,
            batteryPercent = battery,
            uptimeSec = uptime,
            firmwareVersion = firmware,
            waterTempC = waterTemp,
            waterPressureBar = waterPressure,
            turbidityNtu = turbidity,
            phLevel = ph,
            tdsPpm = tds,
            ecUsCm = ec,
            flowDirection = direction,
            bootId = optStringNullable(obj, "boot_id"),
            sampleMs = optLongNullable(obj, "sample_ms"),
            totalPulses = optLongNullable(obj, "total_pulses"),
            fallingEdges = optLongNullable(obj, "falling_edges"),
            signalHigh = obj.opt("signal_high") as? Boolean,
            resetReason = optIntNullable(obj, "reset_reason")
        )
    }

    private fun optFiniteDouble(obj: JSONObject, key: String): Double? {
        if (!obj.has(key) || obj.isNull(key)) return null
        return obj.optDouble(key, Double.NaN).takeIf { it.isFinite() }
    }

    private fun optIntNullable(obj: JSONObject, key: String): Int? {
        if (!obj.has(key) || obj.isNull(key)) return null
        val raw = obj.opt(key)
        return when (raw) {
            is Number -> raw.toInt()
            is String -> raw.trim().toIntOrNull()
            else -> null
        }
    }

    private fun optLongNullable(obj: JSONObject, key: String): Long? {
        if (!obj.has(key) || obj.isNull(key)) return null
        val raw = obj.opt(key)
        return when (raw) {
            is Number -> raw.toLong()
            is String -> raw.trim().toLongOrNull()
            else -> null
        }
    }

    private fun optStringNullable(obj: JSONObject, key: String): String? {
        if (!obj.has(key) || obj.isNull(key)) return null
        return obj.optString(key).trim().takeIf { it.isNotEmpty() }
    }
}
