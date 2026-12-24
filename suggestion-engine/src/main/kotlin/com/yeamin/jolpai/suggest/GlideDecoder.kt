package com.yeamin.jolpai.suggest

import kotlin.math.sqrt

/**
 * A finger's path across the letter keys, and where those keys are. Everything is given in pixels
 * and kept in key widths, so the matching doesn't depend on the screen, the keyboard's size or a
 * split layout. [keyX]/[keyY]: the centres of a–z (NaN for a letter that isn't on the keyboard).
 */
class GlidePath(x: FloatArray, y: FloatArray, keyX: FloatArray, keyY: FloatArray, keyWidth: Float, rowHeight: Float) {
    internal val keyX = FloatArray(26) { keyX[it] / keyWidth }
    internal val keyY = FloatArray(26) { keyY[it] / rowHeight * ROW }
    internal val x: FloatArray
    internal val y: FloatArray

    /** How far the finger travelled, in key widths. */
    val length: Float

    init {
        // Even steps along the path: a slow finger must not count for more than a fast one.
        val px = FloatArray(x.size) { x[it] / keyWidth }
        val py = FloatArray(y.size) { y[it] / rowHeight * ROW }
        val at = FloatArray(px.size)
        for (i in 1 until px.size) at[i] = at[i - 1] + distance(px[i - 1], py[i - 1], px[i], py[i])
        length = at.lastOrNull() ?: 0f
        val n = (length / STEP).toInt().coerceIn(1, MAX_SAMPLES - 1) + 1
        var from = 0
        this.x = FloatArray(n)
        this.y = FloatArray(n)
        for (i in 0 until n) {
            val want = length * i / (n - 1)
            while (from < px.size - 2 && at[from + 1] < want) from++
            val to = minOf(from + 1, px.size - 1)
            val span = at[to] - at[from]
            val t = if (span <= 0f) 0f else ((want - at[from]) / span).coerceIn(0f, 1f)
            this.x[i] = px[from] + (px[to] - px[from]) * t
            this.y[i] = py[from] + (py[to] - py[from]) * t
        }
    }

    /** The letters the path may start on. */
    internal fun startLetters(): List<Char> = near(0).map { 'a' + it }

    /** The keys within reach of sample [i] (never one that isn't on the keyboard). */
    internal fun near(i: Int): List<Int> = (0 until 26).filter { distance(x[i], y[i], keyX[it], keyY[it]) <= END_REACH }

    internal companion object {
        /** The first and last letter must be within this many key widths of the path's ends. */
        const val END_REACH = 1.6f

        /** A row's height in the path's units: rows are taller than keys are wide, and so are misses. */
        const val ROW = 1.25f
        const val STEP = 0.3f
        const val MAX_SAMPLES = 160

        fun distance(ax: Float, ay: Float, bx: Float, by: Float): Float = sqrt((ax - bx) * (ax - bx) + (ay - by) * (ay - by))
    }
}

/** A word a path may spell: [cost] says how badly it fits (0 = perfectly; a log-probability scale). */
data class GlideMatch(val word: String, val frequency: Int, val cost: Float, val banglish: Boolean = false)

/**
 * Swipe typing: finds the words whose keys a [GlidePath] runs through, in order.
 *
 * For each word that starts and ends near the path's ends and is about as long, the path is
 * divided over the word's letters in the best possible way (dynamic programming): every letter
 * should be passed closely, and between two letters the finger should stay near the straight line
 * joining them. Double letters count once (hello is h-e-l-o). No model and no closed library, so it
 * works offline for any list of words in a–z.
 */
class GlideDecoder private constructor(
    /** The word of an entry, from its place in its word list ([source]), so the words aren't kept twice. */
    private val word: (entry: Int, source: Int) -> String,
    private val source: IntArray,
    private val frequencies: ByteArray,
    /** Entries from here on come from the Banglish list. */
    private val banglishFrom: Int,
    /** Words by first and last letter: those of bucket b are order[starts[b] until starts[b + 1]]. */
    private val order: IntArray,
    private val starts: IntArray,
    /** The letters of entry i (0–25, doubles once): shapes[shapeStarts[i] until shapeStarts[i + 1]]. */
    private val shapes: ByteArray,
    private val shapeStarts: IntArray,
    /** Points of word frequency (0–255, a log scale that differs between the lists) one unit of cost weighs. */
    val pointsPerCost: Float,
) {
    val size: Int get() = source.size

    private fun wordOf(i: Int): String = word(i, source[i])

    /** The best [limit] words for [path], fit and frequency together; [extra]: the user's own words with a frequency. */
    fun decode(path: GlidePath, limit: Int, extra: List<Pair<String, Int>> = emptyList()): List<GlideMatch> {
        val scorer = Scorer(path)
        val top = TopN<GlideMatch>(limit)
        val n = path.x.size
        val first = path.near(0)
        val last = path.near(n - 1)
        var worst = Float.NEGATIVE_INFINITY
        var kept = 0
        fun offer(frequency: Int, isBanglish: Boolean, shape: ByteArray, from: Int, to: Int, word: () -> String) {
            // A word already too far behind on frequency alone, or that falls behind while matching, is dropped.
            val allowed = if (kept < limit) MAX_COST else minOf(MAX_COST, (frequency - worst) / pointsPerCost)
            val cost = scorer.cost(shape, from, to - from, allowed)
            if (cost > allowed) return
            val score = frequency - pointsPerCost * cost
            top.offer(GlideMatch(word(), frequency, cost, isBanglish), score)
            kept++
            if (kept >= limit) worst = top.worst()
        }
        extra.forEach { (w, f) -> shapeOf(w)?.let { offer(f, false, it, 0, it.size) { w } } }
        for (a in first) for (b in last) {
            val bucket = a * 26 + b
            for (k in starts[bucket] until starts[bucket + 1]) {
                val i = order[k]
                offer(frequencies[i].toInt() and 0xFF, i >= banglishFrom, shapes, shapeStarts[i], shapeStarts[i + 1]) { wordOf(i) }
            }
        }
        return top.result()
    }

    /** How well words fit one path. Distances to keys and to the lines between keys are worked out once and shared. */
    private class Scorer(private val path: GlidePath) {
        private val n = path.x.size
        private val toKey = arrayOfNulls<FloatArray>(26)
        private val toLine = arrayOfNulls<FloatArray>(26 * 26)
        private var row = FloatArray(MAX_LETTERS)

        private fun key(c: Int): FloatArray = toKey[c] ?: FloatArray(n) { i ->
            val dx = path.x[i] - path.keyX[c]
            val dy = path.y[i] - path.keyY[c]
            (dx * dx + dy * dy) * KEY_WEIGHT
        }.also { toKey[c] = it }

        private fun line(a: Int, b: Int): FloatArray = toLine[a * 26 + b] ?: run {
            val ax = path.keyX[a]
            val ay = path.keyY[a]
            val bx = path.keyX[b] - ax
            val by = path.keyY[b] - ay
            val len2 = bx * bx + by * by
            FloatArray(n) { i ->
                val px = path.x[i] - ax
                val py = path.y[i] - ay
                val t = if (len2 == 0f) 0f else ((px * bx + py * by) / len2).coerceIn(0f, 1f)
                val dx = px - t * bx
                val dy = py - t * by
                (dx * dx + dy * dy) * LINE_WEIGHT
            }
        }.also { toLine[a * 26 + b] = it }

        /** The cost of the word of [size] letters at [at] in [w], or more than [limit] as soon as it must be. */
        fun cost(w: ByteArray, at: Int, size: Int, limit: Float): Float {
            var length = 0f
            for (j in 1 until size) {
                length += GlidePath.distance(path.keyX[w[at + j - 1].toInt()], path.keyY[w[at + j - 1].toInt()], path.keyX[w[at + j].toInt()], path.keyY[w[at + j].toInt()])
            }
            if (length.isNaN()) return Float.POSITIVE_INFINITY
            // People cut corners, so the path is usually a little shorter than the word's.
            val off = (path.length - length * CORNER_CUT) / (LENGTH_SLACK + LENGTH_SLACK_PER_KEY * length)
            val fixed = off * off / 2 + key(w[at].toInt())[0] + key(w[at + size - 1].toInt())[n - 1]
            if (fixed > limit) return fixed
            val segments = size - 1
            if (segments == 0) return fixed
            // row[j]: the best cost with the finger now between letters j and j + 1.
            val r = row
            r[0] = fixed
            for (j in 1 until segments) r[j] = Float.POSITIVE_INFINITY
            for (i in 0 until n) {
                var best = Float.POSITIVE_INFINITY
                for (j in minOf(segments - 1, i) downTo 0) {
                    val stay = r[j]
                    val passed = if (j > 0) r[j - 1] + key(w[at + j].toInt())[i] else Float.POSITIVE_INFINITY
                    val c = (if (stay < passed) stay else passed) + line(w[at + j].toInt(), w[at + j + 1].toInt())[i]
                    r[j] = c
                    if (c < best) best = c
                }
                if (best > limit) return best
            }
            return r[segments - 1]
        }
    }

    companion object {
        private const val MAX_LETTERS = 32

        /** 1 / (2σ²) for passing a letter, σ in key widths. */
        private const val KEY_WEIGHT = 1f / (2 * 0.42f * 0.42f)

        /** Straying from the line between letters, per step of the path (steps close together aren't independent). */
        private const val LINE_WEIGHT = 0.45f
        private const val CORNER_CUT = 0.95f
        private const val LENGTH_SLACK = 0.7f
        private const val LENGTH_SLACK_PER_KEY = 0.10f

        /** Worse than this is no match at all. */
        private const val MAX_COST = 30f

        /** 8.5 (English and Banglish lists) and 12 (Bangla list) points double a word's count: this many a natural-log unit. */
        private const val ENGLISH_POINTS = 12.3f
        private const val BANGLA_POINTS = 17.3f

        /** Words of a–z (an apostrophe is skipped: don't is d-o-n-t) with at least two different keys. */
        internal fun shapeOf(word: String): ByteArray? {
            val out = ByteArray(word.length)
            var k = 0
            for (raw in word) {
                if (raw == '\'') continue
                val c = raw.lowercaseChar()
                if (c !in 'a'..'z') return null
                val b = (c - 'a').toByte()
                if (k == 0 || out[k - 1] != b) out[k++] = b
            }
            return if (k in 2..MAX_LETTERS) out.copyOf(k) else null
        }

        /** Builds the index (a fraction of a second): call off the main thread. */
        fun build(english: EnglishDictionary, banglish: BanglishWords?): GlideDecoder {
            val index = Index()
            english.forEachWord { i, w, f -> if (f >= MIN_FREQUENCY) index.add(i, w, f) }
            val from = index.size
            banglish?.forEachWord { i, w, f -> index.add(i, w, f) }
            return index.build(banglishFrom = from, ENGLISH_POINTS) { i, source -> if (i >= from) banglish!!.wordAt(source) else english.wordAt(source) }
        }

        /**
         * The index for swiping Bangla in English letters (Avro): the [GlideMatch]es are Bangla
         * words. The Banglish list's spellings first, then those [BanglaRomanizer] writes for the
         * everyday words of [bangla], so words missing from the list can be swiped too.
         */
        fun buildBangla(bangla: BanglaDictionary, banglish: BanglishWords?): GlideDecoder {
            val words = ArrayList<String>()
            val index = Index()
            val listed = HashSet<String>()
            banglish?.forEachBangla { spelling, word, f ->
                val w = BanglaNextWords.normalize(word)
                val known = bangla.frequency(w)
                words += w
                listed += "$spelling $w"
                index.add(words.lastIndex, spelling, maxOf(known, minOf(f, LISTED_ONLY)))
            }
            bangla.forEachEveryday { word, f, inList ->
                // Subtitles hold a few broken pieces that start with a vowel sign or a joiner: not words.
                if (f < MIN_BANGLA_FREQUENCY || word.length < 2 || !word[0].isLetter()) return@forEachEveryday
                words += word
                val shapes = HashSet<String>()
                BanglaRomanizer.spellings(word).forEachIndexed { k, spelling ->
                    val shape = shapeOf(spelling)?.decodeToString() ?: return@forEachIndexed
                    if (!shapes.add(shape) || "$spelling $word" in listed) return@forEachIndexed
                    // Less regular spellings, and subtitle words the dictionary doesn't have (often misspelt), come second.
                    val penalty = (if (k == 0) 0 else GUESSED_SPELLING) + (if (inList) 0 else NOT_IN_DICTIONARY)
                    index.add(words.lastIndex, spelling, (f - penalty).coerceAtLeast(0))
                }
            }
            return index.build(banglishFrom = Int.MAX_VALUE, BANGLA_POINTS) { _, source -> words[source] }
        }

        /** Collects words, then packs them by their first and last letter. */
        private class Index {
            private val source = ArrayList<Int>()
            private val freqs = ArrayList<Byte>()
            private val shapes = ArrayList<ByteArray>()
            val size: Int get() = shapes.size

            fun add(index: Int, spelling: String, frequency: Int) {
                val shape = shapeOf(spelling) ?: return
                source += index
                freqs += frequency.coerceIn(0, 255).toByte()
                shapes += shape
            }

            fun build(banglishFrom: Int, pointsPerCost: Float, word: (entry: Int, source: Int) -> String): GlideDecoder {
                val bucket = IntArray(shapes.size) { shapes[it][0] * 26 + shapes[it].last() }
                val starts = IntArray(26 * 26 + 1)
                bucket.forEach { starts[it + 1]++ }
                for (b in 1..26 * 26) starts[b] += starts[b - 1]
                val next = starts.copyOf()
                val order = IntArray(shapes.size)
                for (i in shapes.indices) order[next[bucket[i]]++] = i
                val shapeStarts = IntArray(shapes.size + 1)
                for (i in shapes.indices) shapeStarts[i + 1] = shapeStarts[i] + shapes[i].size
                val packed = ByteArray(shapeStarts.last())
                for (i in shapes.indices) shapes[i].copyInto(packed, shapeStarts[i])
                return GlideDecoder(word, source.toIntArray(), freqs.toByteArray(), banglishFrom, order, starts, packed, shapeStarts, pointsPerCost)
            }
        }

        /** Bangla words at least this common (0–255) get spellings worked out for them. */
        private const val MIN_BANGLA_FREQUENCY = 20
        private const val GUESSED_SPELLING = 5
        private const val NOT_IN_DICTIONARY = 15

        /** The most a Banglish list word counts when the Bangla frequency list doesn't have it. */
        private const val LISTED_ONLY = 90

        /** Rarer words than this only get in the way of a swipe (they can still be typed). */
        private const val MIN_FREQUENCY = 30
    }
}
