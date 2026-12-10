package com.yeamin.jolpai.core.perf

import java.util.TreeMap
import kotlin.math.ceil
import kotlin.math.pow

/**
 * Performance totals for the Jolpai Dev build: one [DayStats] per day, so a month of daily use
 * stays small. Only numbers and crash stack traces are kept, never anything typed. Plain Kotlin;
 * the release app never references it, so R8 leaves it out.
 */
class PerfLog {
    /** Facts about the phone and build ("device", "android", "app" …). */
    val info = LinkedHashMap<String, String>()

    /** Day (epoch day) to that day's totals. */
    val days = TreeMap<Long, DayStats>()

    /** Crashes, freezes and low-memory kills, oldest first. */
    val events = ArrayList<PerfEvent>()

    fun day(day: Long): DayStats {
        val stats = days.getOrPut(day) { DayStats() }
        while (days.size > MAX_DAYS) days.pollFirstEntry()
        return stats
    }

    fun addEvent(event: PerfEvent) {
        events.add(event)
        events.sortBy { it.time }
        while (events.size > MAX_EVENTS) events.removeAt(0)
    }

    /** Every day from [fromDay] on, added together. */
    fun total(fromDay: Long = Long.MIN_VALUE): DayStats {
        val sum = DayStats()
        days.tailMap(fromDay, true).values.forEach(sum::add)
        return sum
    }

    /** The saved and shared form: one tab-separated record per line (read by tools/perf-report.py). */
    fun toText(): String = buildString {
        appendLine(HEADER)
        info.forEach { (k, v) -> appendLine("info\t${clean(k)}\t${clean(v)}") }
        days.forEach { (day, stats) ->
            appendLine("day\t$day")
            stats.timings.forEach { (name, h) ->
                val buckets = h.counts.indices.filter { h.counts[it] > 0 }.joinToString(",") { "$it:${h.counts[it]}" }
                appendLine("t\t${clean(name)}\t${h.count}\t${h.sum}\t${h.max}\t$buckets")
            }
            stats.counters.forEach { (name, v) -> appendLine("n\t${clean(name)}\t$v") }
        }
        events.forEach { appendLine("event\t${it.time}\t${clean(it.kind)}\t${clean(it.detail)}") }
    }

    companion object {
        const val HEADER = "jolpai-perf-1"
        const val MAX_DAYS = 90
        const val MAX_EVENTS = 30

        /** Reads [toText]'s form. Damaged lines are skipped; an unknown file gives an empty log. */
        fun parse(text: String): PerfLog {
            val log = PerfLog()
            val lines = text.lineSequence().iterator()
            if (!lines.hasNext() || lines.next().trim() != HEADER) return log
            var current: DayStats? = null
            for (line in lines) {
                val f = line.split('\t')
                runCatching {
                    when (f[0]) {
                        "info" -> log.info[f[1]] = f[2]
                        "day" -> current = log.day(f[1].toLong())
                        "t" -> {
                            val h = Histogram()
                            h.count = f[2].toInt()
                            h.sum = f[3].toDouble()
                            h.max = f[4].toDouble()
                            f[5].split(',').filter { it.isNotEmpty() }.forEach {
                                val (i, n) = it.split(':')
                                h.counts[i.toInt()] = n.toInt()
                            }
                            current?.timings?.put(f[1], h)
                        }
                        "n" -> current?.counters?.put(f[1], f[2].toLong())
                        "event" -> log.addEvent(PerfEvent(f[1].toLong(), f[2], f[3]))
                    }
                }
            }
            return log
        }

        private fun clean(s: String) = s.replace('\t', ' ').replace('\n', ' ').replace('\r', ' ')
    }
}

/** One crash, freeze or kill. [detail] holds code locations only, never messages. */
data class PerfEvent(val time: Long, val kind: String, val detail: String)

/** One day's measurements: [timings] are spreads of values, [counters] are plain totals. */
class DayStats {
    val timings = LinkedHashMap<String, Histogram>()
    val counters = LinkedHashMap<String, Long>()

    fun record(name: String, value: Double) = timings.getOrPut(name) { Histogram() }.add(value)

    fun count(name: String, by: Long = 1) {
        counters[name] = (counters[name] ?: 0) + by
    }

    operator fun get(name: String): Histogram? = timings[name]

    fun counter(name: String): Long = counters[name] ?: 0

    fun add(other: DayStats) {
        other.timings.forEach { (name, h) -> timings.getOrPut(name) { Histogram() }.add(h) }
        other.counters.forEach { (name, v) -> count(name, v) }
    }
}

/**
 * Values counted into buckets that widen by a quarter each step, from 0.1 up: enough to give
 * percentiles to within a quarter without keeping every value.
 */
class Histogram {
    val counts = IntArray(SIZE)
    var count = 0
    var sum = 0.0
    var max = 0.0

    val average: Double get() = if (count == 0) 0.0 else sum / count

    fun add(value: Double) {
        val v = value.coerceAtLeast(0.0)
        counts[bucket(v)]++
        count++
        sum += v
        if (v > max) max = v
    }

    fun add(other: Histogram) {
        for (i in counts.indices) counts[i] += other.counts[i]
        count += other.count
        sum += other.sum
        if (other.max > max) max = other.max
    }

    /** The value that [fraction] of the entries stay under (0.95 for the 95th percentile). */
    fun percentile(fraction: Double): Double {
        if (count == 0) return 0.0
        val rank = ceil(fraction * count).toInt().coerceIn(1, count)
        var seen = 0
        for (i in counts.indices) {
            seen += counts[i]
            if (seen >= rank) return upperBound(i).coerceAtMost(max)
        }
        return max
    }

    companion object {
        const val SIZE = 56
        private const val FIRST = 0.1
        private const val STEP = 1.25

        /** The largest value bucket [i] holds; the last bucket holds everything above. */
        fun upperBound(i: Int): Double = FIRST * STEP.pow(i)

        fun bucket(value: Double): Int {
            var bound = FIRST
            var i = 0
            while (value > bound && i < SIZE - 1) {
                bound *= STEP
                i++
            }
            return i
        }
    }
}

/** What the dashboard judges, each with the limit it should stay under (rules of thumb). */
enum class PerfMetric(
    val label: String,
    val unit: String,
    val good: Double,
    val explain: String,
) {
    KEY("Key handling", "ms", 8.0, "Time to act on a key press. 95 of 100 presses are faster than this."),
    SUGGEST("Suggestions", "ms", 50.0, "Time to work out the words in the bar. 95 of 100 are faster."),
    TOUCH("Touch to redraw", "ms", 50.0, "From your finger touching a key to the frame being drawn. 95 of 100 are faster."),
    JANK("Slow frames", "%", 5.0, "Frames that missed the screen's deadline, so motion stutters."),
    RAM("Memory (PSS)", "MB", 150.0, "Average memory the whole app holds."),
    CPU("CPU while open", "%", 15.0, "Share of one processor core used while the keyboard is on screen."),
    ;

    /** This metric's value in [stats], or null when nothing was recorded. */
    fun value(stats: DayStats): Double? = when (this) {
        KEY -> stats[Perf.KEY]?.percentile(0.95)
        SUGGEST -> stats[Perf.SUGGEST]?.percentile(0.95)
        TOUCH -> stats[Perf.TOUCH]?.percentile(0.95)
        JANK -> stats.counter(Perf.FRAMES).takeIf { it > 0 }?.let { 100.0 * stats.counter(Perf.JANKY) / it }
        RAM -> stats[Perf.RAM]?.average
        CPU -> stats.counter(Perf.VISIBLE_MS).takeIf { it > 0 }?.let { 100.0 * stats.counter(Perf.CPU_MS) / it }
    }

    fun verdict(value: Double): Verdict = when {
        value <= good -> Verdict.GOOD
        value <= good * 2 -> Verdict.WATCH
        else -> Verdict.SLOW
    }
}

enum class Verdict { GOOD, WATCH, SLOW }

/** The names measurements are stored under. */
object Perf {
    const val KEY = "key"
    const val SUGGEST = "suggest"
    const val TOUCH = "touch"
    const val FRAME = "frame"
    const val RENDER = "render"
    const val RAM = "ram"
    const val FRAMES = "frames"
    const val JANKY = "janky"
    const val SHOWS = "shows"
    /** The whole phone's battery current while the keyboard is open, in mA. */
    const val DRAIN = "drain"
    const val CPU_MS = "cpuMs"
    const val VISIBLE_MS = "visibleMs"
}
