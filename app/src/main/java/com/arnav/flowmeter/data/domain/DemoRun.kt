package com.arnav.flowmeter.data.domain

import com.arnav.flowmeter.data.model.SensorReading
import kotlin.math.abs

/** One physical pour. Counters survive missed messages, but never span boots. */
@ConsistentCopyVisibility
data class DemoRun private constructor(
    val start: SensorReading,
    val last: SensorReading,
    val idleSamples: Int = 0,
    val finished: Boolean = false,
    val interruption: String? = null
) {
    val pulses get() = last.totalPulses!! - start.totalPulses!!
    val volumeMl get() = pulses * 1000.0 / start.calibrationFactor!!
    val elapsedMs get() = last.sampleMs!! - start.sampleMs!!
    val errorPercent get() = abs(volumeMl - 1000.0) / 10.0
    val running get() = !finished && interruption == null
    val settled get() = running && idleSamples >= 2

    fun accept(next: SensorReading): DemoRun {
        if (!running || next.deviceId != start.deviceId || next.id <= last.id) return this
        if (next.bootId != start.bootId || next.sampleMs == null || next.sampleMs <= last.sampleMs!! ||
            next.totalPulses == null || next.totalPulses < last.totalPulses!! ||
            next.calibrationFactor != start.calibrationFactor
        ) return copy(interruption = "Device restarted or counter changed. Reset and repeat.")
        val idle = next.totalPulses == last.totalPulses && next.pulseCount == 0
        return copy(last = next, idleSamples = if (idle) idleSamples + 1 else 0)
    }

    fun finish() = if (settled) copy(finished = true) else this

    fun csv(): String {
        if (!finished) return ""
        return "start_id,end_id,elapsed_ms,target_ml,pulses,pulses_per_l,measured_ml,error_percent,status\n" +
            "${start.id},${last.id},$elapsedMs,1000,$pulses,${start.calibrationFactor}," +
            "$volumeMl,$errorPercent,${if (pulses == 0L) "NO_PULSES" else "RECORDED"}\n"
    }

    companion object {
        fun begin(r: SensorReading): DemoRun? {
            if (r.bootId.isNullOrBlank() || r.sampleMs == null || r.totalPulses == null ||
                r.pulseCount != 0 || r.calibrationFactor == null || r.calibrationFactor <= 0.0
            ) return null
            return DemoRun(r, r)
        }
    }
}

enum class DemoAction { START, FINISH, RESET }
