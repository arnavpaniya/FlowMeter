package com.arnav.flowmeter.data.repository

import com.arnav.flowmeter.data.domain.FlowClassifier
import com.arnav.flowmeter.data.model.DeviceInfo
import com.arnav.flowmeter.data.model.SensorReading
import com.arnav.flowmeter.data.remote.SupabaseClient
import com.arnav.flowmeter.data.remote.SupabaseConfig
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.flow.SharedFlow

/**
 * Data service layer abstracting Supabase REST & Realtime calls from UI state.
 */
class SensorRepository(
    private val client: SupabaseClient = SupabaseClient()
) {
    val isSupabaseConfigured: Boolean
        get() = SupabaseConfig.isConfigured

    val realtimeReadings: SharedFlow<SensorReading>
        get() = client.realtimeReadings

    suspend fun getDevices(): Result<List<DeviceInfo>> = client.fetchDevices()

    suspend fun getLatestReading(deviceId: String? = null): Result<SensorReading?> =
        client.fetchLatestReading(deviceId)

    suspend fun getHistoricalReadings(
        sinceMillis: Long,
        untilMillis: Long? = null,
        deviceId: String? = null,
        limit: Int = 500
    ): Result<List<SensorReading>> {
        val sinceIso = FlowClassifier.formatUtcIso(sinceMillis)
        val untilIso = untilMillis?.let { FlowClassifier.formatUtcIso(it) }
        return client.fetchReadings(
            sinceUtcIso = sinceIso,
            untilUtcIso = untilIso,
            deviceId = deviceId,
            limit = limit
        )
    }

    fun startRealtime(scope: CoroutineScope) = client.startRealtimeSubscription(scope)

    fun stopRealtime() = client.stopRealtimeSubscription()
}
