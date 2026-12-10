package com.yeamin.jolpai.perf

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.animateContentSize
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.clipRect
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.yeamin.jolpai.SettingsGroup
import com.yeamin.jolpai.SettingsNote
import com.yeamin.jolpai.SettingsScaffold
import com.yeamin.jolpai.core.perf.BatteryUse
import com.yeamin.jolpai.core.perf.DayStats
import com.yeamin.jolpai.core.perf.Perf
import com.yeamin.jolpai.core.perf.PerfEvent
import com.yeamin.jolpai.core.perf.PerfLog
import com.yeamin.jolpai.core.perf.PerfMetric
import com.yeamin.jolpai.core.perf.Verdict
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.withContext
import java.text.SimpleDateFormat
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.util.Date
import java.util.Locale
import kotlin.math.roundToInt

private enum class Period(val label: String, val days: Long?) { TODAY("Today", 1), WEEK("7 days", 7), ALL("All", null) }

/** What the recorder has collected, refreshed every second while the page is open. */
@Composable
fun PerfScreen(recorder: PerfRecorder, onBack: () -> Unit, onShare: () -> Unit, onAppInfo: () -> Unit) {
    var log by remember { mutableStateOf<PerfLog?>(null) }
    var recent by remember { mutableStateOf(emptyList<Float>()) }
    LaunchedEffect(recorder) {
        while (true) {
            recorder.readOwnBatteryUse(60_000)
            log = withContext(Dispatchers.Default) { recorder.snapshot() }
            recent = recorder.recentKeyTimes()
            delay(1000)
        }
    }
    var period by rememberSaveable { mutableStateOf(Period.TODAY) }
    var metric by rememberSaveable { mutableStateOf(PerfMetric.KEY) }

    SettingsScaffold("Performance", onBack) {
        val data = log ?: return@SettingsScaffold
        val from = period.days?.let { LocalDate.now().toEpochDay() - it + 1 } ?: Long.MIN_VALUE
        val stats = data.total(from)

        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Period.entries.forEach { p ->
                FilterChip(selected = period == p, onClick = { period = p }, label = { Text(p.label) })
            }
        }
        Summary(data, stats)

        PerfMetric.entries.chunked(2).forEachIndexed { row, pair ->
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                pair.forEachIndexed { i, m ->
                    MetricCard(m, m.value(stats), m == metric, row * 2 + i, Modifier.weight(1f)) { metric = m }
                }
            }
        }
        SettingsNote("${metric.explain} Target: under ${format(metric.good)} ${metric.unit}. Targets are rules of thumb. Tap a card to chart it.")

        SettingsGroup("${metric.label} by day") { TrendChart(data, from, metric) }
        SettingsGroup("Spread") { Distribution(stats, metric) }
        SettingsGroup("Latest key presses") { LiveBars(recent) }
        SettingsGroup("Starting up") { Startup(stats) }
        SettingsGroup("Crashes and kills") { Problems(data.events) }

        SettingsGroup("Battery: Jolpai Dev itself") { OwnBattery(recorder.ownUse, recorder.canReadOwnUse(), onAppInfo) }
        SettingsGroup("Battery: whole phone while typing") { PhoneDrain(stats, data.info["batteryMah"]?.toDoubleOrNull()) }

        Spacer(Modifier.height(8.dp))
        Button(onClick = onShare, modifier = Modifier.fillMaxWidth().height(52.dp)) { Text("Share performance report") }
        var confirm by remember { mutableStateOf(false) }
        TextButton(
            onClick = {
                if (confirm) recorder.reset()
                confirm = !confirm
            },
            modifier = Modifier.align(Alignment.CenterHorizontally),
        ) { Text(if (confirm) "Tap again to erase all measurements" else "Reset measurements") }
        SettingsNote("Only timings, memory, counts and crash locations are recorded, never what you type. Nothing is sent unless you share it.")
    }
}

@Composable
private fun verdictColor(verdict: Verdict?): Color = when (verdict) {
    Verdict.GOOD -> MaterialTheme.colorScheme.primary
    Verdict.WATCH -> MaterialTheme.colorScheme.tertiary
    Verdict.SLOW -> MaterialTheme.colorScheme.error
    null -> MaterialTheme.colorScheme.outline
}

/** A ring with one arc per measured metric, coloured by how it did. */
@Composable
private fun Summary(log: PerfLog, stats: DayStats) {
    val verdicts = PerfMetric.entries.mapNotNull { m -> m.value(stats)?.let(m::verdict) }
    val good = verdicts.count { it == Verdict.GOOD }
    val sweep = remember { Animatable(0f) }
    LaunchedEffect(Unit) { sweep.animateTo(1f, tween(1100, easing = FastOutSlowInEasing)) }
    val colors = verdicts.sortedBy { it.ordinal }.map { verdictColor(it) }
    val track = MaterialTheme.colorScheme.surfaceContainerHighest
    Surface(shape = RoundedCornerShape(28.dp), color = MaterialTheme.colorScheme.surfaceContainer, modifier = Modifier.fillMaxWidth()) {
        Row(Modifier.padding(20.dp), verticalAlignment = Alignment.CenterVertically) {
            Box(Modifier.size(104.dp), contentAlignment = Alignment.Center) {
                Canvas(Modifier.size(104.dp)) {
                    val width = 12.dp.toPx()
                    val topLeft = Offset(width / 2, width / 2)
                    val arc = Size(size.width - width, size.height - width)
                    drawArc(track, 0f, 360f, false, topLeft, arc, style = Stroke(width))
                    val part = 360f / colors.size.coerceAtLeast(1)
                    // Gaps between arcs, wide enough for their round ends; one measure alone closes the ring.
                    val gap = if (colors.size > 1) 16f else 0f
                    val cap = if (colors.size > 1) StrokeCap.Round else StrokeCap.Butt
                    colors.forEachIndexed { i, c ->
                        drawArc(c, -90f + i * part + gap / 2, (part - gap) * sweep.value, false, topLeft, arc, style = Stroke(width, cap = cap))
                    }
                }
                Text(
                    if (verdicts.isEmpty()) "—" else "$good/${verdicts.size}",
                    style = MaterialTheme.typography.headlineMedium,
                    fontWeight = FontWeight.SemiBold,
                )
            }
            Spacer(Modifier.width(18.dp))
            Column {
                Text(
                    when {
                        verdicts.isEmpty() -> "Nothing recorded yet"
                        good == verdicts.size -> "All on target"
                        else -> "$good of ${verdicts.size} on target"
                    },
                    style = MaterialTheme.typography.titleLarge,
                )
                Text(
                    if (verdicts.isEmpty()) "Type with Jolpai Dev, then come back."
                    else "${stats[Perf.KEY]?.count ?: 0} key presses · ${stats.counter(Perf.SHOWS)} openings · ${duration(stats.counter(Perf.VISIBLE_MS))} on screen",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                Text(
                    "${log.info["device"].orEmpty()} · ${log.info["screenHz"] ?: "?"} Hz · ${log.days.size} day(s) recorded",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
    }
}

/** One metric: the number counts up, and a bar fills towards the target mark in the middle. */
@Composable
private fun MetricCard(metric: PerfMetric, value: Double?, selected: Boolean, index: Int, modifier: Modifier, onClick: () -> Unit) {
    val enter = remember { Animatable(0f) }
    LaunchedEffect(Unit) {
        delay(index * 70L)
        enter.animateTo(1f, spring(dampingRatio = 0.7f, stiffness = Spring.StiffnessLow))
    }
    val verdict = value?.let(metric::verdict)
    val color by animateColorAsState(verdictColor(verdict), tween(500), label = "verdict")
    val shown by animateFloatAsState(value?.toFloat() ?: 0f, tween(900, easing = FastOutSlowInEasing), label = "value")
    val fill by animateFloatAsState(
        ((value ?: 0.0) / (metric.good * 2)).toFloat().coerceIn(0f, 1f),
        spring(dampingRatio = 0.65f, stiffness = Spring.StiffnessVeryLow),
        label = "fill",
    )
    val border by animateColorAsState(if (selected) MaterialTheme.colorScheme.primary else Color.Transparent, label = "selected")
    val track = MaterialTheme.colorScheme.surfaceContainerHighest
    val mark = MaterialTheme.colorScheme.onSurfaceVariant
    Surface(
        shape = RoundedCornerShape(22.dp),
        color = MaterialTheme.colorScheme.surfaceContainer,
        modifier = modifier
            .graphicsLayer {
                alpha = enter.value.coerceIn(0f, 1f)
                translationY = (1f - enter.value) * 40.dp.toPx()
            }
            .clip(RoundedCornerShape(22.dp))
            .border(2.dp, border, RoundedCornerShape(22.dp))
            .clickable(onClick = onClick),
    ) {
        Column(Modifier.padding(14.dp)) {
            Text(metric.label, style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 1)
            Row(verticalAlignment = Alignment.Bottom) {
                Text(
                    if (value == null) "—" else format(shown.toDouble()),
                    style = MaterialTheme.typography.headlineMedium,
                    fontWeight = FontWeight.SemiBold,
                )
                Spacer(Modifier.width(4.dp))
                Text(metric.unit, style = MaterialTheme.typography.labelMedium, modifier = Modifier.padding(bottom = 5.dp))
            }
            Canvas(Modifier.fillMaxWidth().height(10.dp)) {
                val radius = CornerRadius(size.height / 2)
                drawRoundRect(track, cornerRadius = radius)
                if (value != null) drawRoundRect(color, size = Size((size.width * fill).coerceAtLeast(size.height), size.height), cornerRadius = radius)
                drawLine(mark, Offset(size.width / 2, -2.dp.toPx()), Offset(size.width / 2, size.height + 2.dp.toPx()), 2.dp.toPx())
            }
            Spacer(Modifier.height(6.dp))
            Text(
                when (verdict) {
                    Verdict.GOOD -> "● Good"
                    Verdict.WATCH -> "▲ Watch"
                    Verdict.SLOW -> "■ Over target"
                    null -> "No data yet"
                },
                style = MaterialTheme.typography.labelMedium,
                color = color,
            )
        }
    }
}

/** The metric's daily value as a line that draws itself, with the target as a dashed line. */
@Composable
private fun TrendChart(log: PerfLog, from: Long, metric: PerfMetric) {
    // The last 30 days of the period that have this metric.
    val points = log.days.tailMap(from, true).entries
        .mapNotNull { (day, stats) -> metric.value(stats)?.let { day to it } }
        .takeLast(30)
    if (points.isEmpty()) return Empty("No ${metric.label.lowercase()} measurements in this period.")
    val draw = remember { Animatable(0f) }
    LaunchedEffect(metric, from) {
        draw.snapTo(0f)
        draw.animateTo(1f, tween(1000, easing = FastOutSlowInEasing))
    }
    val top = maxOf(points.maxOf { it.second }, metric.good) * 1.15
    val line = MaterialTheme.colorScheme.primary
    val target = MaterialTheme.colorScheme.tertiary
    val hole = MaterialTheme.colorScheme.surfaceContainer
    val first = points.first().first
    val last = points.last().first
    val description = "${metric.label} by day, latest ${format(points.last().second)} ${metric.unit}"
    Column(Modifier.padding(horizontal = 16.dp, vertical = 10.dp)) {
        Text(
            "Top ${format(top)} ${metric.unit} · dashed line is the target",
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        Spacer(Modifier.height(8.dp))
        Canvas(Modifier.fillMaxWidth().height(140.dp).semantics { contentDescription = description }) {
            val inset = 6.dp.toPx()
            fun x(day: Long) = if (last == first) size.width / 2 else inset + (day - first).toFloat() / (last - first) * (size.width - 2 * inset)
            fun y(v: Double) = (size.height - inset - v / top * (size.height - 2 * inset)).toFloat()
            drawLine(
                target, Offset(0f, y(metric.good)), Offset(size.width, y(metric.good)), 1.5.dp.toPx(),
                pathEffect = PathEffect.dashPathEffect(floatArrayOf(6.dp.toPx(), 6.dp.toPx())),
            )
            val dots = points.map { Offset(x(it.first), y(it.second)) }
            val path = Path()
            dots.forEachIndexed { i, p -> if (i == 0) path.moveTo(p.x, p.y) else path.lineTo(p.x, p.y) }
            clipRect(right = size.width * draw.value) {
                if (dots.size > 1) {
                    val area = Path().apply {
                        addPath(path)
                        lineTo(dots.last().x, size.height)
                        lineTo(dots.first().x, size.height)
                        close()
                    }
                    drawPath(area, Brush.verticalGradient(listOf(line.copy(alpha = 0.28f), Color.Transparent)))
                    drawPath(path, line, style = Stroke(3.dp.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round))
                }
                dots.forEach {
                    drawCircle(line, 5.dp.toPx(), it)
                    drawCircle(hole, 2.5.dp.toPx(), it)
                }
            }
        }
        Row(Modifier.fillMaxWidth()) {
            if (first == last) {
                Text(
                    "${date(first)} · the line appears after a second day",
                    style = MaterialTheme.typography.labelSmall,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.weight(1f),
                )
            } else {
                Text(date(first), style = MaterialTheme.typography.labelSmall, modifier = Modifier.weight(1f))
                Text(date(last), style = MaterialTheme.typography.labelSmall)
            }
        }
    }
}

/** How often each size of value happened: bars grow in one after another. */
@Composable
private fun Distribution(stats: DayStats, metric: PerfMetric) {
    val name = when (metric) {
        PerfMetric.KEY -> Perf.KEY
        PerfMetric.SUGGEST -> Perf.SUGGEST
        PerfMetric.TOUCH -> Perf.TOUCH
        PerfMetric.JANK -> Perf.FRAME
        PerfMetric.RAM -> Perf.RAM
        PerfMetric.CPU -> null
    } ?: return Empty("CPU use is one share per day, so it has no spread. See the daily chart.")
    val histogram = stats[name]
    if (histogram == null || histogram.count == 0) return Empty("Nothing to show yet.")
    val used = histogram.counts.indices.filter { histogram.counts[it] > 0 }
    val range = used.first()..used.last()
    val most = used.maxOf { histogram.counts[it] }
    val unit = if (metric == PerfMetric.RAM) "MB" else "ms"
    val limit = if (metric == PerfMetric.JANK) 16.7 else metric.good
    val ok = MaterialTheme.colorScheme.primary
    val over = MaterialTheme.colorScheme.tertiary
    val grow = remember { Animatable(0f) }
    LaunchedEffect(name) {
        grow.snapTo(0f)
        grow.animateTo(1f, tween(900))
    }
    Column(Modifier.padding(horizontal = 16.dp, vertical = 10.dp)) {
        Canvas(Modifier.fillMaxWidth().height(110.dp).semantics { contentDescription = "Spread of ${metric.label}" }) {
            val bars = range.count()
            val gap = 3.dp.toPx()
            val width = ((size.width - gap * (bars - 1)) / bars).coerceIn(1f, 28.dp.toPx())
            range.forEachIndexed { i, bucket ->
                // Each bar starts a little after the one before it.
                val delayed = ((grow.value - 0.5f * i / bars) / 0.5f).coerceIn(0f, 1f)
                val share = histogram.counts[bucket].toFloat() / most
                val height = if (histogram.counts[bucket] == 0) 0f else (size.height * share * delayed).coerceAtLeast(2.dp.toPx())
                drawRoundRect(
                    if (com.yeamin.jolpai.core.perf.Histogram.upperBound(bucket) > limit * 1.25) over else ok,
                    topLeft = Offset(i * (width + gap), size.height - height),
                    size = Size(width, height),
                    cornerRadius = CornerRadius(3.dp.toPx()),
                )
            }
        }
        Spacer(Modifier.height(6.dp))
        Text(
            "Typical ${format(histogram.percentile(0.5))} · 95% under ${format(histogram.percentile(0.95))} · worst ${format(histogram.max)} $unit",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
}

/** The last presses, newest on the right; each new bar springs up. */
@Composable
private fun LiveBars(times: List<Float>) {
    if (times.isEmpty()) return Empty("Shows your presses since the app last started. Type anywhere, then come back.")
    val top = maxOf(times.max(), PerfMetric.KEY.good.toFloat())
    Column(Modifier.padding(horizontal = 16.dp, vertical = 10.dp)) {
        Row(Modifier.fillMaxWidth().height(70.dp), horizontalArrangement = Arrangement.spacedBy(2.dp), verticalAlignment = Alignment.Bottom) {
            val slots = 60
            repeat(slots) { i ->
                val value = times.getOrNull(i - (slots - times.size))
                val height by animateFloatAsState(
                    if (value == null) 0f else (value / top).coerceIn(0.06f, 1f),
                    spring(dampingRatio = 0.6f, stiffness = Spring.StiffnessMedium),
                    label = "bar",
                )
                Box(
                    Modifier
                        .weight(1f)
                        .fillMaxHeight(height.coerceIn(0f, 1f))
                        .clip(RoundedCornerShape(2.dp))
                        .background(verdictColor(value?.let { PerfMetric.KEY.verdict(it.toDouble()) })),
                )
            }
        }
        Spacer(Modifier.height(6.dp))
        Text(
            "Last: ${format(times.last().toDouble())} ms · tallest: ${format(times.max().toDouble())} ms",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
}

/** Android's estimate for this app: a total, its share of what the phone used, and what used it. */
@Composable
private fun OwnBattery(use: BatteryUse?, allowed: Boolean, onAppInfo: () -> Unit) {
    val soft = MaterialTheme.colorScheme.onSurfaceVariant
    Column(Modifier.fillMaxWidth().padding(16.dp)) {
        if (use == null) {
            Text(
                if (allowed) {
                    "Reading Android's figure… It is empty just after a full charge."
                } else {
                    "This phone hasn't let Jolpai Dev read it. Look at Jolpai Dev's system page, or allow it from a computer with the two commands in the tester notes."
                },
                style = MaterialTheme.typography.bodyMedium,
                color = soft,
            )
            Spacer(Modifier.height(10.dp))
            FilledTonalButton(onClick = onAppInfo) { Text("Open app info") }
            return@Column
        }
        val total by animateFloatAsState(use.appMah.toFloat(), tween(900, easing = FastOutSlowInEasing), label = "mah")
        val share = if (use.drainMah > 0) 100 * use.appMah / use.drainMah else 0.0
        Row(verticalAlignment = Alignment.Bottom) {
            Text(String.format(Locale.US, "%.1f", total), style = MaterialTheme.typography.displaySmall, fontWeight = FontWeight.SemiBold)
            Text(" mAh", style = MaterialTheme.typography.titleMedium, modifier = Modifier.padding(bottom = 6.dp))
        }
        Text(
            "${String.format(Locale.US, "%.2f", share)}% of the ${use.drainMah.roundToInt()} mAh the phone used in ${use.onBattery} on battery, since the last full charge.",
            style = MaterialTheme.typography.bodyMedium,
            color = soft,
        )
        val parts = use.parts.entries.filter { it.value >= 0.05 }.sortedByDescending { it.value }.take(4)
        val largest = parts.firstOrNull()?.value ?: return@Column
        parts.forEach { (name, mah) ->
            key(name) {
                val width by animateFloatAsState((mah / largest).toFloat(), spring(stiffness = Spring.StiffnessVeryLow), label = "part")
                Spacer(Modifier.height(10.dp))
                Row {
                    Text(partName(name), style = MaterialTheme.typography.bodyMedium, modifier = Modifier.weight(1f))
                    Text("${format(mah)} mAh", style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.SemiBold)
                }
                Spacer(Modifier.height(4.dp))
                Box(Modifier.fillMaxWidth().height(8.dp).clip(RoundedCornerShape(4.dp)).background(MaterialTheme.colorScheme.surfaceContainerHighest)) {
                    Box(Modifier.fillMaxWidth(width.coerceIn(0f, 1f)).fillMaxHeight().background(MaterialTheme.colorScheme.primary))
                }
            }
        }
    }
}

private fun partName(name: String) = when (name) {
    "screen" -> "Screen while the app is in front"
    "cpu" -> "Processor"
    "GPU" -> "Graphics"
    "wifi" -> "Wi-Fi"
    "mobile_radio" -> "Mobile network"
    else -> name.replace('_', ' ').replaceFirstChar { it.uppercase() }
}

/** The phone's measured draw while the keyboard was open: everything, not the keyboard alone. */
@Composable
private fun PhoneDrain(stats: DayStats, capacity: Double?) {
    val drain = stats[Perf.DRAIN] ?: return Empty("Measured while you type with the charger unplugged.")
    // The current jumps from second to second, so a few readings say nothing.
    if (drain.count < DRAIN_ENOUGH) {
        return Empty("Collecting: ${drain.count} of $DRAIN_ENOUGH readings. One is taken every 10 seconds of typing, unplugged.")
    }
    val shown by animateFloatAsState(drain.average.toFloat(), tween(900, easing = FastOutSlowInEasing), label = "drain")
    Column(Modifier.padding(16.dp)) {
        Row(verticalAlignment = Alignment.Bottom) {
            Text(shown.roundToInt().toString(), style = MaterialTheme.typography.displaySmall, fontWeight = FontWeight.SemiBold)
            Text(" mA", style = MaterialTheme.typography.titleMedium, modifier = Modifier.padding(bottom = 6.dp))
        }
        Text(
            buildString {
                if (capacity != null && capacity > 0) append("About ${format(100 * drain.average / capacity)}% of the battery for each hour of typing. ")
                append("This is the whole phone, screen and other apps included, so compare themes or phones with it. ")
                append("${drain.count} readings.")
            },
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
}

private const val DRAIN_ENOUGH = 12

private val startupSteps = listOf(
    "imeCreate" to "Keyboard service starts",
    "createInputView" to "Keys are built",
    "startInputView" to "Opening in a text box",
    "loadDictionaries" to "Dictionaries and models load",
    "loadAvro" to "Avro rules load",
    "loadEmoji" to "Emoji load",
)

@Composable
private fun Startup(stats: DayStats) {
    val steps = startupSteps.mapNotNull { (name, label) -> stats[name]?.let { label to it } }
    if (steps.isEmpty()) return Empty("Recorded the next time the keyboard starts.")
    val longest = steps.maxOf { it.second.average }.coerceAtLeast(1.0)
    val color = MaterialTheme.colorScheme.secondary
    val track = MaterialTheme.colorScheme.surfaceContainerHighest
    Column(Modifier.padding(horizontal = 16.dp, vertical = 8.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
        steps.forEach { (label, h) ->
            key(label) {
                val width by animateFloatAsState(
                    (h.average / longest).toFloat().coerceIn(0.02f, 1f),
                    spring(stiffness = Spring.StiffnessVeryLow),
                    label = "startup",
                )
                Column {
                    Row {
                        Text(label, style = MaterialTheme.typography.bodyMedium, modifier = Modifier.weight(1f))
                        Text("${format(h.average)} ms", style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.SemiBold)
                    }
                    Spacer(Modifier.height(4.dp))
                    Box(Modifier.fillMaxWidth().height(8.dp).clip(RoundedCornerShape(4.dp)).background(track)) {
                        Box(Modifier.fillMaxWidth(width.coerceIn(0f, 1f)).fillMaxHeight().background(color))
                    }
                    Text("worst ${format(h.max)} ms · ${h.count} time(s)", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }
        }
    }
}

@Composable
private fun Problems(events: List<PerfEvent>) {
    if (events.isEmpty()) return Empty("None recorded.")
    val time = remember { SimpleDateFormat("d MMM, HH:mm", Locale.US) }
    var open by remember { mutableStateOf<PerfEvent?>(null) }
    Column(Modifier.animateContentSize()) {
        events.asReversed().forEach { event ->
            Column(
                Modifier
                    .fillMaxWidth()
                    .clickable { open = if (open == event) null else event }
                    .padding(horizontal = 16.dp, vertical = 8.dp),
            ) {
                Text("${event.kind} · ${time.format(Date(event.time))}", color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.titleSmall)
                Text(
                    event.detail.replace("; ", "\n"),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = if (open == event) Int.MAX_VALUE else 2,
                )
            }
        }
    }
}

@Composable
private fun Empty(text: String) {
    Text(
        text,
        style = MaterialTheme.typography.bodyMedium,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        textAlign = TextAlign.Start,
        modifier = Modifier.fillMaxWidth().padding(16.dp),
    )
}

private fun format(v: Double): String = when {
    v >= 100 -> v.roundToInt().toString()
    else -> String.format(Locale.US, "%.1f", v)
}

private fun duration(ms: Long): String {
    val minutes = ms / 60_000
    return when {
        minutes >= 60 -> "${minutes / 60} h ${minutes % 60} min"
        minutes >= 1 -> "$minutes min"
        else -> "${ms / 1000} s"
    }
}

private fun date(epochDay: Long): String = LocalDate.ofEpochDay(epochDay).format(DateTimeFormatter.ofPattern("d MMM", Locale.US))
