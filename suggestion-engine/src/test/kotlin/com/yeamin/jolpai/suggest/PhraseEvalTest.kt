package com.yeamin.jolpai.suggest

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assume.assumeTrue
import org.junit.Test
import java.io.File

/**
 * How often a phrase is offered and how often it is exactly what comes next, on held-out sentences.
 * LM_BN_DIR: Bangla (as [BanglaModelEvalTest]) and the everyday English sentences of [ModelEvalTest];
 * LM_PHRASE_SWEEP tries other limits.
 */
class PhraseEvalTest {
    private val s by lazy {
        val en = EnglishDictionary.load()
        val bn = BanglaDictionary.load()
        val bw = BanglishWords.load()
        val m = listOf(NextWordModel.loadEnglish(), NextWordModel.loadBangla(), NextWordModel.loadBanglish())
        Suggester({ en }, { bn }, { null }, UserHistory(), model = { m[0] }, banglaModel = { m[1] }, banglish = { bw }, banglishModel = { m[2] })
    }

    private fun measure(name: String, language: Language, sentences: List<List<String>>) {
        val sweep = System.getenv("LM_PHRASE_SWEEP") != null
        val limits = if (sweep) listOf(0.02f, 0.04f, 0.08f, 0.15f).flatMap { w -> listOf(0.25f, 0.4f, 0.55f).map { PhraseBuilder.Limits(w, it) } } else listOf(s.phraseLimits)
        for (l in limits) {
            s.phraseLimits = l
            var places = 0; var shown = 0; var right = 0; var firstTwo = 0; var ns = 0L;
            val examples = ArrayList<String>()
            for (w in sentences) for (i in 1 until w.size) {
                places++
                val o = SuggestOptions(context = w.take(i), useModel = true)
                val firsts = s.nextWords(language, w[i - 1], 3, o)
                val t = System.nanoTime()
                val phrase = s.nextPhrase(language, firsts, o)?.split(' ')
                ns += System.nanoTime() - t
                if (phrase == null) continue
                shown++
                fun match(n: Int) = (0 until n).all { k -> w.getOrNull(i + k)?.let { it.equals(phrase[k], ignoreCase = true) } == true }
                val ok = match(phrase.size)
                if (ok) right++
                if (match(2)) firstTwo++
                examples += "${w.take(i).takeLast(4).joinToString(" ")} → [${phrase.joinToString(" ")}] ${if (ok) "✓" else "✗ " + w.drop(i).take(3).joinToString(" ")}"
            }
            println("PH $name $l: shown %.1f%% of places, exactly right %.1f%% (first two words %.1f%%), %.1f ms average".format(100.0 * shown / places, 100.0 * right / maxOf(1, shown), 100.0 * firstTwo / maxOf(1, shown), ns / 1e6 / places))
            if (!sweep) examples.shuffled(kotlin.random.Random(4)).take(30).forEach { println("PHX $name $it") }
        }
    }

    private fun read(name: String, n: Int) = System.getenv("LM_BN_DIR")?.let { File(it, "valid-$name.txt") }?.takeIf { it.exists() }
        ?.readLines()?.map { it.split(' ').filter { w -> w.isNotEmpty() } }?.filter { it.size >= 3 && it.none { w -> w == "<unk>" } }?.shuffled(kotlin.random.Random(8))?.take(n)

    private fun phrase(language: Language, sentence: String): String? {
        val o = SuggestOptions(context = sentence.split(' '), useModel = true)
        return s.nextPhrase(language, s.nextWords(language, o.context.last(), 3, o), o)
    }

    @Test fun `a phrase is offered only when the model is sure`() {
        assertEquals("হবে না", phrase(Language.BANGLA, "তোকে আর কাজ করতে"))
        assertEquals("me know", phrase(Language.ENGLISH, "please let"))
        assertNull(phrase(Language.BANGLA, "আমি তোমার"))
        assertNull(phrase(Language.ENGLISH, "the"))
    }

    @Test fun `no phrase in banglish or with predictions off`() {
        assertNull(phrase(Language.ENGLISH, "ami tomake"))
        val o = SuggestOptions(context = listOf("thank"), useModel = false)
        assertNull(s.nextPhrase(Language.ENGLISH, listOf("you"), o))
    }

    @Test fun `phrases on held-out sentences`() {
        assumeTrue(System.getenv("LM_BN_DIR") != null)
        val n = if (System.getenv("LM_PHRASE_SWEEP") != null) 250 else 400
        for (f in (System.getenv("LM_PHRASE_SETS") ?: "chat,youtube,subtitles,commonvoice").split(',')) read(f, n)?.let { measure(f, Language.BANGLA, it) }
        measure("english", Language.ENGLISH, ModelEvalTest.SENTENCES.map { it.split(' ') })
    }
}
