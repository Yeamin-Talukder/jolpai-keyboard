package com.yeamin.jolpai.perf

import android.Manifest
import android.app.ActivityManager
import android.app.ApplicationExitInfo
import android.content.Context
import android.content.pm.PackageManager
import android.os.BatteryManager
import android.os.Build
import android.os.Debug
import android.os.Handler
import android.os.HandlerThread
import android.os.ParcelFileDescriptor
import android.os.Process
import android.os.SystemClock
import android.view.FrameMetrics
import android.view.Window
import android.view.WindowManager
import com.yeamin.jolpai.core.perf.BatteryDump
import com.yeamin.jolpai.core.perf.BatteryUse
import com.yeamin.jolpai.core.perf.DayStats
import com.yeamin.jolpai.core.perf.Perf
import com.yeamin.jolpai.core.perf.PerfEvent
import com.yeamin.jolpai.core.perf.PerfLog
import com.yeamin.jolpai.ui.PerfListener
import java.io.File
import java.time.LocalDate

/**
 * Collects the keyboard's measurements into a [PerfLog] saved in the app's private files. Only
 * numbers and crash stack traces (without their messages) are kept, and nothing is sent anywhere:
 * the tester shares the report by hand.
 */
class PerfRecorder private constructor(private val context: Context) : PerfListener {

    private val lock = Any()
    private val folder = File(context.filesDir, "perf").apply { mkdirs() }
    private val file = File(folder, "log.txt")
    private var log = PerfLog.parse(runCatching { file.readText() }.getOrDefault(""))

    private val thread = HandlerThread("jolpai-perf", Process.THREAD_PRIORITY_BACKGROUND).apply { start() }
    private val handler = Handler(thread.looper)

    /** The latest key times (ms), for the live chart. Not saved. */
    private val recentKeys = ArrayDeque<Float>()

    /** Touches (nanoTime clock) still waiting for the frame that shows them. */
    private val touches = ArrayDeque<Long>()

    private var window: Window? = null
    private var shownAt = 0L
    private var cpuAtShow = 0L
    private var frameBudgetNanos = 16_666_667L
    private var lastMemorySample = 0L

    init {
        synchronized(lock) {
            log.info["device"] = "${Build.MANUFACTURER} ${Build.MODEL}"
            log.info["android"] = "${Build.VERSION.RELEASE} (API ${Build.VERSION.SDK_INT})"
            log.info["app"] = runCatching { context.packageManager.getPackageInfo(context.packageName, 0).versionName }.getOrNull() ?: "?"
            log.info["abi"] = Build.SUPPORTED_ABIS.firstOrNull() ?: "?"
            val memory = ActivityManager.MemoryInfo()
            context.getSystemService(ActivityManager::class.java).getMemoryInfo(memory)
            log.info["ramGb"] = "%.1f".format(java.util.Locale.US, memory.totalMem / 1e9)
        }
        handler.post(::readPastExits)
    }

    private fun today(): DayStats = log.day(LocalDate.now().toEpochDay())

    // ------------------------------------------------------------------ from the keyboard

    override fun onDuration(name: String, nanos: Long) {
        val key = name.removePrefix("Jolpai.")
        val ms = nanos / 1e6
        synchronized(lock) {
            today().record(key, ms)
            if (key == Perf.KEY) {
                recentKeys.addLast(ms.toFloat())
                while (recentKeys.size > RECENT) recentKeys.removeFirst()
            }
        }
    }

    override fun onTouchDown(eventTimeMillis: Long) {
        synchronized(lock) {
            if (window == null) return // a keyboard preview inside the app, not the real keyboard
            touches.addLast(eventTimeMillis * 1_000_000)
            while (touches.size > 8) touches.removeFirst()
        }
    }

    override fun onKeyboardShown(window: Window?) {
        if (window == null) return
        synchronized(lock) {
            if (this.window != null) return
            this.window = window
            touches.clear()
            shownAt = SystemClock.elapsedRealtime()
            cpuAtShow = Process.getElapsedCpuTime()
            today().count(Perf.SHOWS)
        }
        val rate = runCatching {
            @Suppress("DEPRECATION")
            context.getSystemService(WindowManager::class.java).defaultDisplay.refreshRate
        }.getOrDefault(60f).takeIf { it > 1f } ?: 60f
        synchronized(lock) {
            frameBudgetNanos = (1e9 / rate).toLong()
            log.info["screenHz"] = rate.toInt().toString()
        }
        runCatching { window.addOnFrameMetricsAvailableListener(frames, handler) }
        handler.postDelayed(::sampleMemory, MEMORY_DELAY_MS)
        handler.removeCallbacks(checkpoint)
        handler.postDelayed(checkpoint, SAVE_EVERY_MS)
        handler.removeCallbacks(drainSample)
        handler.postDelayed(drainSample, DRAIN_FIRST_MS)
    }

    /** Saves now and then while the keyboard is up: a kill or an update gives no warning. */
    private val checkpoint = object : Runnable {
        override fun run() {
            synchronized(lock) {
                if (window == null) return
                countVisibleTime()
            }
            sampleMemory()
            save()
            handler.postDelayed(this, SAVE_EVERY_MS)
        }
    }

    override fun onKeyboardHidden() {
        val old = synchronized(lock) {
            val old = window ?: return
            window = null
            touches.clear()
            countVisibleTime()
            old
        }
        runCatching { old.removeOnFrameMetricsAvailableListener(frames) }
        handler.removeCallbacks(checkpoint)
        handler.removeCallbacks(drainSample)
        handler.post {
            sampleMemory()
            save()
        }
        readOwnBatteryUse(OWN_USE_EVERY_MS)
    }

    // ------------------------------------------------------------------ battery

    /** The phone's current draw while the keyboard is up, off the charger. */
    private val drainSample = object : Runnable {
        override fun run() {
            if (synchronized(lock) { window == null }) return
            sampleDrain()
            handler.postDelayed(this, DRAIN_EVERY_MS)
        }
    }

    private fun sampleDrain() {
        val battery = context.getSystemService(BatteryManager::class.java) ?: return
        if (battery.isCharging) return
        val raw = battery.getLongProperty(BatteryManager.BATTERY_PROPERTY_CURRENT_NOW)
        if (raw == 0L || raw == Long.MIN_VALUE) return // the phone doesn't report it
        // Microamps by Android's rules and negative while discharging, but some phones give
        // milliamps or the other sign. No phone draws 20 A, or runs a screen on 20 µA.
        val size = kotlin.math.abs(raw)
        val milliamps = if (size < 20_000) size.toDouble() else size / 1000.0
        val charge = battery.getLongProperty(BatteryManager.BATTERY_PROPERTY_CHARGE_COUNTER)
        val level = battery.getIntProperty(BatteryManager.BATTERY_PROPERTY_CAPACITY)
        synchronized(lock) {
            today().record(Perf.DRAIN, milliamps)
            // The battery's size, worked out from what is left and what share of full that is.
            if (charge > 0 && level in 20..100) log.info["batteryMah"] = (charge / 10 / level).toString()
        }
    }

    /** Android's own figure for this app needs two permissions given from a computer. */
    fun canReadOwnUse(): Boolean = listOf(Manifest.permission.DUMP, Manifest.permission.PACKAGE_USAGE_STATS)
        .all { context.checkSelfPermission(it) == PackageManager.PERMISSION_GRANTED }

    /** The last figure read, or null. */
    @Volatile
    var ownUse: BatteryUse? = null
        private set

    private var ownUseReadAt = 0L

    /** Reads Android's estimate in the background, if allowed and the last one is older than [maxAge]. */
    fun readOwnBatteryUse(maxAge: Long) {
        if (!canReadOwnUse()) return
        synchronized(lock) {
            val now = SystemClock.elapsedRealtime()
            if (ownUseReadAt != 0L && now - ownUseReadAt < maxAge) return
            ownUseReadAt = now
        }
        Thread({
            val use = runCatching(::dumpOwnUse).getOrNull() ?: return@Thread
            ownUse = use
            synchronized(lock) {
                log.info["ownMah"] = "%.2f".format(java.util.Locale.US, use.appMah)
                log.info["phoneMah"] = "%.0f".format(java.util.Locale.US, use.drainMah)
                log.info["onBattery"] = use.onBattery
            }
            handler.post(::save)
        }, "jolpai-battery").start()
    }

    /** Streams the system's battery report through a pipe, so it is never written to storage. */
    private fun dumpOwnUse(): BatteryUse? {
        val (read, write) = ParcelFileDescriptor.createPipe()
        val writer = Thread {
            write.use { runCatching { Debug.dumpService("batterystats", it.fileDescriptor, arrayOf<String>()) } }
        }
        writer.start()
        return ParcelFileDescriptor.AutoCloseInputStream(read).bufferedReader().useLines {
            BatteryDump.parse(it, Process.myUid())
        }
    }

    /** Adds the time and CPU since the last call, while the keyboard is up. Call with [lock] held. */
    private fun countVisibleTime() {
        val now = SystemClock.elapsedRealtime()
        val cpu = Process.getElapsedCpuTime()
        today().count(Perf.VISIBLE_MS, now - shownAt)
        today().count(Perf.CPU_MS, cpu - cpuAtShow)
        shownAt = now
        cpuAtShow = cpu
    }

    private val frames = Window.OnFrameMetricsAvailableListener { _, metrics, _ ->
        // A window's first frame builds everything, so it says nothing about smoothness.
        if (metrics.getMetric(FrameMetrics.FIRST_DRAW_FRAME) == 1L) return@OnFrameMetricsAvailableListener
        val total = metrics.getMetric(FrameMetrics.TOTAL_DURATION)
        val start = metrics.getMetric(FrameMetrics.INTENDED_VSYNC_TIMESTAMP)
        synchronized(lock) {
            val deadline = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                metrics.getMetric(FrameMetrics.DEADLINE)
            } else {
                frameBudgetNanos
            }
            val day = today()
            day.record(Perf.FRAME, total / 1e6)
            day.count(Perf.FRAMES)
            if (total > deadline) day.count(Perf.JANKY)
            // The first frame that starts after a touch is the one that shows it.
            while (touches.isNotEmpty() && touches.first() <= start) {
                val latency = (start + total - touches.removeFirst()) / 1e6
                if (latency < STALE_TOUCH_MS) day.record(Perf.TOUCH, latency)
            }
        }
    }

    private fun sampleMemory() {
        val now = SystemClock.elapsedRealtime()
        if (lastMemorySample != 0L && now - lastMemorySample < MEMORY_EVERY_MS) return
        lastMemorySample = now
        val megabytes = Debug.getPss() / 1024.0
        synchronized(lock) { today().record(Perf.RAM, megabytes) }
    }

    // ------------------------------------------------------------------ crashes and kills

    /** Saves a crash at once: the process is about to die. */
    fun recordCrash(error: Throwable) {
        synchronized(lock) { log.addEvent(PerfEvent(System.currentTimeMillis(), "crash", stackOf(error))) }
        save()
    }

    /** Freezes, native crashes and low-memory kills of earlier runs, which Android remembers (11+). */
    private fun readPastExits() {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.R) return
        val exits = runCatching {
            context.getSystemService(ActivityManager::class.java).getHistoricalProcessExitReasons(context.packageName, 0, 20)
        }.getOrNull() ?: return
        synchronized(lock) {
            val seen = log.info["lastExit"]?.toLongOrNull() ?: 0L
            exits.filter { it.timestamp > seen }.forEach { exit ->
                val kind = when (exit.reason) {
                    ApplicationExitInfo.REASON_ANR -> "freeze"
                    ApplicationExitInfo.REASON_CRASH_NATIVE -> "native crash"
                    ApplicationExitInfo.REASON_LOW_MEMORY -> "killed: low memory"
                    ApplicationExitInfo.REASON_EXCESSIVE_RESOURCE_USAGE -> "killed: used too much"
                    else -> null // Java crashes are recorded with their stack as they happen
                }
                if (kind != null) log.addEvent(PerfEvent(exit.timestamp, kind, "memory ${exit.pss / 1024} MB"))
            }
            exits.maxOfOrNull { it.timestamp }?.let { if (it > seen) log.info["lastExit"] = it.toString() }
        }
        save()
    }

    // ------------------------------------------------------------------ for the dashboard

    /** A copy of everything recorded, safe to read while the keyboard keeps working. */
    fun snapshot(): PerfLog = synchronized(lock) {
        if (window != null) countVisibleTime()
        PerfLog.parse(log.toText())
    }

    fun recentKeyTimes(): List<Float> = synchronized(lock) { recentKeys.toList() }

    fun reset() {
        synchronized(lock) {
            val kept = log.info
            log = PerfLog().apply { info.putAll(kept) }
            recentKeys.clear()
        }
        handler.post(::save)
    }

    /** The report as a file to share. */
    fun writeReport(): File {
        val reports = File(context.cacheDir, "perf").apply { mkdirs() }
        reports.listFiles()?.forEach { it.delete() }
        val model = Build.MODEL.replace(Regex("[^A-Za-z0-9]+"), "-")
        return File(reports, "jolpai-perf-$model-${LocalDate.now()}.txt").apply { writeText(snapshot().toText()) }
    }

    private fun save() {
        val text = synchronized(lock) { log.toText() }
        synchronized(file) {
            runCatching {
                val temp = File(folder, "log.tmp")
                temp.writeText(text)
                temp.renameTo(file)
            }
        }
    }

    companion object {
        private const val RECENT = 60
        private const val STALE_TOUCH_MS = 1000.0
        private const val MEMORY_DELAY_MS = 4000L
        private const val MEMORY_EVERY_MS = 60_000L
        private const val SAVE_EVERY_MS = 30_000L
        private const val DRAIN_FIRST_MS = 2_000L
        private const val DRAIN_EVERY_MS = 10_000L
        private const val OWN_USE_EVERY_MS = 600_000L

        @Volatile
        private var instance: PerfRecorder? = null

        fun get(context: Context): PerfRecorder = instance ?: synchronized(this) {
            instance ?: PerfRecorder(context.applicationContext).also { instance = it }
        }

        /** Where the failure happened, class names and lines only: messages can quote typed text. */
        private fun stackOf(error: Throwable): String = buildString {
            var cause: Throwable? = error
            var depth = 0
            while (cause != null && depth < 3) {
                if (depth > 0) append(" | caused by ")
                append(cause.javaClass.name)
                cause.stackTrace.take(12).forEach { append("; at $it") }
                cause = cause.cause
                depth++
            }
        }
    }
}
