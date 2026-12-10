package com.yeamin.jolpai.core.perf

/**
 * Android's own estimate of one app's battery use since the last full charge. [parts] splits
 * [appMah] by what used it ("screen", "cpu" …); [drainMah] is what the whole phone used.
 */
data class BatteryUse(val appMah: Double, val drainMah: Double, val onBattery: String, val parts: Map<String, Double>)

/**
 * Picks one app's figures out of `dumpsys batterystats`. Everything else in that report (it names
 * other apps) is read past and never kept.
 */
object BatteryDump {
    private val DRAIN = Regex("""Computed drain: ([\d.]+)""")
    private val ON_BATTERY = Regex("""^\s*Time on battery: (.*?) \(""")
    private val PART = Regex("""(?<=^|\s)([A-Za-z_]+)=([\d.]+)""")

    /** The report's name for an app, such as u0a291. */
    fun uidLabel(uid: Int): String = "u${uid / 100_000}a${uid % 100_000 - 10_000}"

    /** Null when the report has no power estimate (no permission, or just fully charged). */
    fun parse(lines: Sequence<String>, uid: Int): BatteryUse? {
        val wanted = "UID ${uidLabel(uid)}: "
        var onBattery = ""
        var drain: Double? = null
        var inEstimate = false
        var app: Double? = null
        var parts: Map<String, Double>? = null
        for (line in lines) {
            if (onBattery.isEmpty()) ON_BATTERY.find(line)?.let { onBattery = shorten(it.groupValues[1]) }
            val text = line.trim()
            when {
                text.startsWith("Estimated power use") -> inEstimate = true
                !inEstimate -> Unit
                // The line after the app's total splits it by what used the power.
                app != null && parts == null ->
                    parts = PART.findAll(text).mapNotNull { m -> m.groupValues[2].toDoubleOrNull()?.let { m.groupValues[1] to it } }.toMap()
                drain == null -> drain = DRAIN.find(text)?.groupValues?.get(1)?.toDoubleOrNull()
                app == null && text.startsWith(wanted) ->
                    app = text.removePrefix(wanted).substringBefore(' ').toDoubleOrNull()
            }
            // The rest is still read: the dump is written through a pipe that must be emptied.
        }
        return BatteryUse(app ?: return null, drain ?: return null, onBattery, parts.orEmpty())
    }

    /** "4h 3m 37s 365ms" to "4h 3m". */
    private fun shorten(time: String): String =
        time.split(' ').filterNot { it.endsWith("ms") || it.endsWith("s") }.joinToString(" ").ifEmpty { "under a minute" }
}
