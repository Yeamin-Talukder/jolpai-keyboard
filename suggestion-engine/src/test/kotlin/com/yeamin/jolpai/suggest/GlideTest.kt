package com.yeamin.jolpai.suggest

import kotlin.math.pow
import kotlin.math.sin
import kotlin.random.Random
import kotlin.random.asJavaRandom
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

/** Made-up swipes over a QWERTY keyboard (100 × 150 px keys). Not a substitute for real fingers. */
internal object Swipes {
    const val W = 100f
    const val H = 150f
    val keyX = FloatArray(26)
    val keyY = FloatArray(26)

    init {
        listOf("qwertyuiop" to 0.5f, "asdfghjkl" to 1f, "zxcvbnm" to 2f).forEachIndexed { r, (row, left) ->
            row.forEachIndexed { i, c -> keyX[c - 'a'] = (left + i) * W; keyY[c - 'a'] = (r + 0.5f) * H }
        }
    }

    /** Aims at each letter missing by [miss] (standard deviation, in keys), bows between them, and rounds corners off. */
    fun of(word: String, miss: Float, random: Random): GlidePath {
        val gauss = random.asJavaRandom()
        val shape = GlideDecoder.shapeOf(word)!!
        val ax = shape.map { keyX[it.toInt()] + gauss.nextGaussian().toFloat() * miss * W }
        val ay = shape.map { keyY[it.toInt()] + gauss.nextGaussian().toFloat() * miss * H * 0.8f }
        val x = ArrayList<Float>()
        val y = ArrayList<Float>()
        for (i in 1 until ax.size) {
            val bow = gauss.nextGaussian().toFloat() * miss * 0.4f
            for (k in 0 until 12) {
                val t = k / 12f
                val s = t * t * (3 - 2 * t)
                val b = sin(Math.PI * s).toFloat() * bow
                x += ax[i - 1] + (ax[i] - ax[i - 1]) * s - (ay[i] - ay[i - 1]) * b
                y += ay[i - 1] + (ay[i] - ay[i - 1]) * s + (ax[i] - ax[i - 1]) * b
            }
        }
        x += ax.last(); y += ay.last()
        // Corner cutting: a running average, with the ends kept.
        val r = 2
        fun smooth(v: List<Float>) = FloatArray(v.size) { i -> val m = minOf(r, i, v.size - 1 - i); (i - m..i + m).map { v[it] }.average().toFloat() }
        return GlidePath(smooth(x), smooth(y), keyX, keyY, W, H)
    }
}

class GlideTest {
    private companion object {
        val english by lazy { EnglishDictionary.load() }
        val banglish by lazy { BanglishWords.load() }
        val decoder by lazy { GlideDecoder.build(english, banglish) }
        val bangla by lazy { BanglaDictionary.load() }
        val banglaModel by lazy { NextWordModel.loadBangla() }
        val model by lazy { NextWordModel.loadEnglish() }
        val banglishModel by lazy { NextWordModel.loadBanglish() }
        fun suggester(history: UserHistory = UserHistory()) =
            Suggester({ english }, { null }, { null }, history, model = { model }, banglish = { banglish }, banglishModel = { banglishModel }).apply { prepareGlide() }
    }

    @Test fun `clean swipes give everyday words`() {
        val s = suggester()
        val missed = listOf("the", "hello", "you", "keyboard", "tomorrow", "because", "please", "good", "morning", "what", "where", "thanks", "don't", "people", "think", "about")
            .filter { it !in s.glide(Swipes.of(it, 0f, Random(1))).take(1) }
        assertEquals(emptyList<String>(), missed)
    }

    @Test fun `banglish words can be swiped`() {
        val s = suggester()
        val options = SuggestOptions(context = listOf("ami", "tomake"), useModel = true)
        assertTrue("onek" in s.glide(Swipes.of("onek", 0.1f, Random(2)), options))
        assertTrue("valobashi" in s.glide(Swipes.of("valobashi", 0.1f, Random(3)), options))
        assertTrue(s.glide(Swipes.of("valobashi", 0.1f, Random(3)), options.copy(banglish = false)).none { it == "valobashi" })
    }

    @Test fun `the user's own words can be swiped`() {
        val history = UserHistory().apply { addPersonal(Language.ENGLISH, "Yeamin") }
        assertEquals("Yeamin", suggester(history).glide(Swipes.of("yeamin", 0.1f, Random(4))).first())
    }

    @Test fun `the sentence chooses between words on the same path`() {
        val s = suggester()
        val path = { Swipes.of("to", 0f, Random(5)) }
        assertTrue(s.glide(path(), SuggestOptions(context = listOf("i", "want"), useModel = true)).first() in listOf("to", "too"))
    }

    @Test fun `shapes`() {
        assertEquals("helo", GlideDecoder.shapeOf("Hello")!!.map { 'a' + it.toInt() }.joinToString(""))
        assertEquals("dont", GlideDecoder.shapeOf("don't")!!.map { 'a' + it.toInt() }.joinToString(""))
        assertEquals(null, GlideDecoder.shapeOf("aa"))
        assertEquals(null, GlideDecoder.shapeOf("আমি"))
    }

    @Test fun `ways of writing Bangla in English letters`() {
        fun has(bangla: String, vararg roman: String) {
            val got = BanglaRomanizer.spellings(bangla)
            roman.forEach { assertTrue("$bangla: $it not in $got", it in got) }
        }
        has("ভালো", "valo", "bhalo")
        has("আমরা", "amra")
        has("করছে", "korche", "korse")
        has("বড়", "bor", "boro")
        has("খাওয়া", "khaoya", "khawa", "khaowa")
        has("শক্ত", "shokto")
        has("নিয়ে", "niye", "nie")
        assertEquals(emptyList<String>(), BanglaRomanizer.spellings("abc"))
    }

    @Test fun `bangla words can be swiped`() {
        val s = banglaSuggester()
        val missed = listOf("ami" to "আমি", "tumi" to "তুমি", "valobashi" to "ভালোবাসি", "kemon" to "কেমন", "bangladesh" to "বাংলাদেশ", "korchi" to "করছি", "dhonnobad" to "ধন্যবাদ")
            .mapNotNull { (r, b) -> s.glideBangla(Swipes.of(r, 0f, Random(1))).let { got -> if (BanglaNextWords.normalize(b) in got.take(1)) null else "$r $got" } }
        assertEquals(emptyList<String>(), missed)
        // ভালবাসি and ভালোবাসি are both right; the two come first.
        assertTrue("ভালোবাসি" in s.glideBangla(Swipes.of("bhalobashi", 0f, Random(1))).take(2))
    }

    private fun banglaSuggester() = Suggester({ null }, { bangla }, { null }, UserHistory(), banglaModel = { banglaModel }, banglish = { banglish }).apply { prepareGlide() }

    /**
     * Real Banglish spellings (the list's), swiped. "Not in the list": the same with the list left
     * out of the index, so only the spellings worked out from the Bangla words can match.
     */
    @Test fun `accuracy of bangla swipes`() {
        val pairs = ArrayList<Triple<String, String, Double>>()
        banglish.forEachBangla { r, b, f -> if (GlideDecoder.shapeOf(r) != null && r.length >= 2) pairs += Triple(r, BanglaNextWords.normalize(b), 2.0.pow(f / 8.5)) }
        val total = pairs.sumOf { it.third }
        val random = Random(42)
        fun pick(): Triple<String, String, Double> { var r = random.nextDouble() * total; for (p in pairs) { r -= p.third; if (r <= 0) return p }; return pairs.last() }
        val all = banglaSuggester()
        val without = Suggester({ null }, { bangla }, { null }, UserHistory()).apply { prepareGlide() }
        for ((name, s) in listOf("list and worked out" to all, "not in the list" to without)) for (common in listOf(true, false)) for (miss in listOf(0.1f, 0.2f, 0.3f)) {
            val n = 500
            var first = 0; var three = 0; var nanos = 0L
            val bad = ArrayList<String>()
            repeat(n) {
                val (r, b) = if (common) pick() else pairs.random(random)
                val path = Swipes.of(r, miss, random)
                val t = System.nanoTime()
                val got = s.glideBangla(path, SuggestOptions(limit = 4))
                nanos += System.nanoTime() - t
                if (got.firstOrNull() == b) first++ else if (bad.size < 9) bad += "$r $b→${got.firstOrNull()}"
                if (b in got.take(3)) three++
            }
            println("BNGLIDE $name ${if (common) "as in text" else "any listed"} miss=$miss: first ${first * 100 / n}% top3 ${three * 100 / n}% ${nanos / n / 1000} us $bad")
            if (s === all && common && miss <= 0.2f) assertTrue("first $first of $n", first >= n * 0.75)
        }
    }

    /** How often the right word comes first (and in the first three) for words as common as in real text. */
    @Test fun `accuracy on made-up swipes`() {
        val words = ArrayList<Pair<String, Double>>()
        english.forEachWord { _, w, f -> if (f >= 60 && w == w.lowercase() && GlideDecoder.shapeOf(w) != null) words += w to 2.0.pow(f / 8.5) }
        val total = words.sumOf { it.second }
        val random = Random(42)
        fun pick(): String { var r = random.nextDouble() * total; for ((w, p) in words) { r -= p; if (r <= 0) return w }; return words.last().first }
        val s = suggester()
        s.glide(Swipes.of("warm", 0f, random))
        for (miss in listOf(0.1f, 0.2f, 0.3f)) {
            for ((name, next) in listOf("as in text" to { pick() }, "any common word" to { var w: Pair<String, Double>; do { w = words.random(random) } while (w.second < 2.0.pow(110 / 8.5)); w.first })) {
                val n = 600
                var first = 0
                var three = 0
                var nanos = 0L
                val bad = ArrayList<String>()
                repeat(n) {
                    val w = next()
                    val path = Swipes.of(w, miss, random)
                    val t = System.nanoTime()
                    val got = s.glide(path, SuggestOptions(limit = 4))
                    nanos += System.nanoTime() - t
                    if (got.firstOrNull() == w) first++ else if (bad.size < 12) bad += "$w→${got.firstOrNull()}"
                    if (w in got.take(3)) three++
                }
                println("GLIDE miss=$miss $name: first ${first * 100 / n}% top3 ${three * 100 / n}% ${nanos / n / 1000} us  $bad")
                if (miss <= 0.2f && name == "as in text") assertTrue("first $first of $n", first >= n * 0.85)
            }
        }
    }
}
