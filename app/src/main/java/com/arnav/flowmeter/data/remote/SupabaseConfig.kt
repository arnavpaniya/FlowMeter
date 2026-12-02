package com.arnav.flowmeter.data.remote

import com.arnav.flowmeter.BuildConfig

/**
 * Centralized Supabase configuration sourced from BuildConfig
 * (populated via local.properties or environment variables, never hardcoded).
 */
object SupabaseConfig {
    val url: String = BuildConfig.SUPABASE_URL.trim().trimEnd('/')
    val anonKey: String = BuildConfig.SUPABASE_ANON_KEY.trim()

    val isConfigured: Boolean
        get() = url.startsWith("https://") && anonKey.isNotBlank()

    val restBaseUrl: String
        get() = "$url/rest/v1"

    val realtimeWebSocketUrl: String
        get() {
            val wsBase = url.replaceFirst("https://", "wss://").replaceFirst("http://", "ws://")
            return "$wsBase/realtime/v1/websocket?apikey=$anonKey&vsn=1.0.0"
        }
}
