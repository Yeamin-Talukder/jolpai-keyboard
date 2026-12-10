package com.yeamin.jolpai.core.perf

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class PerfLogTest {

    @Test
    fun `percentile is within a quarter of the real value`() {
        val h = Histogram()
        for (i in 1..100) h.add(i.toDouble())
        assertEquals(100, h.count)
        assertEquals(50.5, h.average, 1e-9)
        assertEquals(100.0, h.max, 1e-9)
        assertTrue(h.percentile(0.95) in 95.0..95.0 * 1.25)
        assertTrue(h.percentile(0.5) in 50.0..50.0 * 1.25)
    }

    @Test
    fun `percentile never passes the largest value`() {
        val h = Histogram()
        h.add(3.0)
        assertEquals(3.0, h.percentile(0.95), 1e-9)
        h.add(1e9) // beyond the last bucket
        assertTrue(h.percentile(1.0) <= h.max)
        assertEquals(0.0, Histogram().percentile(0.95), 1e-9)
    }

    @Test
    fun `saved text reads back the same`() {
        val log = PerfLog()
        log.info["device"] = "Test\tPhone\nOne"
        log.day(20_000).apply {
            record(Perf.KEY, 1.5)
            record(Perf.KEY, 12.0)
            count(Perf.FRAMES, 200)
            count(Perf.JANKY, 4)
        }
        log.addEvent(PerfEvent(5L, "crash", "java.lang.IllegalStateException; at a.B.c(B.kt:1)"))
        val text = log.toText()
        val back = PerfLog.parse(text)
        assertEquals(text, back.toText())
        assertEquals("Test Phone One", back.info["device"])
        assertEquals(2, back.days[20_000L]!![Perf.KEY]!!.count)
        assertEquals(1, back.events.size)
    }

    @Test
    fun `damaged lines and unknown files are skipped`() {
        assertTrue(PerfLog.parse("something else\nday\t1").days.isEmpty())
        val log = PerfLog.parse("${PerfLog.HEADER}\nday\t7\nt\tkey\toops\nn\tframes\t10\n")
        assertEquals(10L, log.days[7L]!!.counter(Perf.FRAMES))
    }

    @Test
    fun `totals add days and honour the start day`() {
        val log = PerfLog()
        log.day(1).apply { record(Perf.KEY, 2.0); count(Perf.CPU_MS, 100); count(Perf.VISIBLE_MS, 1000) }
        log.day(2).apply { record(Perf.KEY, 4.0); count(Perf.CPU_MS, 300); count(Perf.VISIBLE_MS, 1000) }
        assertEquals(2, log.total()[Perf.KEY]!!.count)
        assertEquals(1, log.total(fromDay = 2)[Perf.KEY]!!.count)
        assertEquals(20.0, PerfMetric.CPU.value(log.total())!!, 1e-9)
        assertEquals(1, log.days[1L]!![Perf.KEY]!!.count) // totalling leaves the days alone
    }

    @Test
    fun `only the newest days and events are kept`() {
        val log = PerfLog()
        for (d in 1L..PerfLog.MAX_DAYS + 5L) log.day(d)
        assertEquals(PerfLog.MAX_DAYS, log.days.size)
        assertEquals(6L, log.days.firstKey())
        for (t in 1L..PerfLog.MAX_EVENTS + 3L) log.addEvent(PerfEvent(t, "anr", ""))
        assertEquals(PerfLog.MAX_EVENTS, log.events.size)
        assertEquals(4L, log.events.first().time)
    }

    @Test
    fun `verdicts and missing data`() {
        assertNull(PerfMetric.JANK.value(DayStats()))
        assertEquals(Verdict.GOOD, PerfMetric.KEY.verdict(8.0))
        assertEquals(Verdict.WATCH, PerfMetric.KEY.verdict(12.0))
        assertEquals(Verdict.SLOW, PerfMetric.KEY.verdict(40.0))
    }
}
