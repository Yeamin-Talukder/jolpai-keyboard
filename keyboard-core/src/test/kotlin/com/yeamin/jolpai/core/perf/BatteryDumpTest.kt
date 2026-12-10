package com.yeamin.jolpai.core.perf

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class BatteryDumpTest {

    // Lines as printed by a Pixel 7 Pro on Android 17.
    private val dump = """
        |  Time on battery: 4h 3m 37s 365ms (70.8%) realtime, 3h 48m 17s 787ms (93.7%) uptime
        |  UID u0a291: not in the estimate
        |  Estimated power use (mAh):
        |    Capacity: 4130, Computed drain: 1801, actual drain: 1801
        |    UID u0a325: 1.32 fg: 0.00370 (7s 907ms) bg: 1.10 (4h 53m 9s 101ms)
        |        screen=0.110 cpu=0.911 cpu:bg=0.841
        |    UID u0a291: 7.83 fg: 2.57 (9m 32s 801ms) bg: 0.656 (4m 21s 687ms)
        |        screen=4.05 cpu=3.33 cpu:fg=2.33 GPU=0.449 GPU:fg=0.244
        |        (on battery, screen on) screen=4.05 cpu=3.15
    """.trimMargin()

    @Test
    fun `reads only the asked app's figures`() {
        val use = BatteryDump.parse(dump.lineSequence(), 10291)!!
        assertEquals(7.83, use.appMah, 1e-9)
        assertEquals(1801.0, use.drainMah, 1e-9)
        assertEquals("4h 3m", use.onBattery)
        assertEquals(mapOf("screen" to 4.05, "cpu" to 3.33, "GPU" to 0.449), use.parts)
    }

    @Test
    fun `names the app as the report does`() {
        assertEquals("u0a291", BatteryDump.uidLabel(10291))
        assertEquals("u10a5", BatteryDump.uidLabel(1_010_005))
    }

    @Test
    fun `no estimate gives nothing`() {
        assertNull(BatteryDump.parse(sequenceOf("Permission Denial: can't dump"), 10291))
        assertNull(BatteryDump.parse(dump.lineSequence(), 10999))
    }
}
