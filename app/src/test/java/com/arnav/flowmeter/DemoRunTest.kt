package com.arnav.flowmeter

import com.arnav.flowmeter.data.domain.DemoRun
import com.arnav.flowmeter.data.domain.FlowClassifier
import com.arnav.flowmeter.data.model.SensorReading
import org.junit.Assert.*
import org.junit.Test

class DemoRunTest {
    private fun row(id: Long, total: Long, count: Int = 0) = SensorReading(
        id, "meter", count / 7.5, total / 450.0, count, id * 1000, "",
        calibrationFactor = 450.0, bootId = "first", totalPulses = total, sampleMs = id * 1000
    )

    @Test fun oneLitreEvenWhenIntermediateReadingsAreMissed() {
        val start = DemoRun.begin(row(1, 90))!!
        val burst = start.accept(row(8, 540, 12))
        assertEquals(450L, burst.pulses)
        assertEquals(1000.0, burst.volumeMl, 1e-8)
        assertFalse(burst.finish().finished)
        val result = burst.accept(row(9, 540)).accept(row(10, 540)).finish()
        assertTrue(result.finished)
        assertEquals(0.0, result.errorPercent, 1e-8)
        assertEquals(result, result.accept(row(11, 999)))
        assertTrue(result.csv().contains("1000.0,0.0,RECORDED"))
    }

    @Test fun zeroPulseTestIsExplicit() {
        val done = DemoRun.begin(row(1, 300))!!.accept(row(2, 300)).accept(row(3, 300)).finish()
        assertTrue(done.csv().contains("NO_PULSES"))
        assertEquals(0.0, done.volumeMl, 0.0)
    }

    @Test fun rejectOldFirmwareOrMovingBaseline() {
        assertNull(DemoRun.begin(row(1, 0).copy(bootId = null)))
        assertNull(DemoRun.begin(row(1, 19, 19)))
    }

    @Test fun ignoreDuplicatesAndOtherMetersButInvalidateReset() {
        val run = DemoRun.begin(row(1, 5))!!.accept(row(2, 455, 450))
        assertEquals(run, run.accept(row(1, 5)))
        assertEquals(run, run.accept(row(3, 111).copy(deviceId = "other")))
        assertNotNull(run.accept(row(4, 0)).interruption)
        assertNotNull(run.accept(row(4, 600).copy(bootId = "next")).interruption)
        assertNotNull(run.accept(row(4, 600).copy(calibrationFactor = 200.0)).interruption)
    }

    @Test fun sessionVolumeHandlesIdleAndRestart() {
        fun volume(vararg totals: Long) = FlowClassifier.groupIntoSessions(
            totals.mapIndexed { i, total -> row(i.toLong(), total) }
        ).single().totalVolumeLiters
        assertEquals(0.0, volume(54000, 54000), 0.0)
        assertEquals(8.0, volume(54000, 56250, 450, 1350), 0.00001)
    }
}
