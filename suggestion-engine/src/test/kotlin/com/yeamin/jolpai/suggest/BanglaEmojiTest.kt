package com.yeamin.jolpai.suggest

import com.yeamin.jolpai.bangla.phonetic.AvroGrammar
import com.yeamin.jolpai.bangla.phonetic.PhoneticEngine
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Assume.assumeTrue
import org.junit.Test
import java.io.File

class BanglaEmojiTest {
    companion object {
        private val model by lazy { NextWordModel.loadBangla()!! }
        private val banglish by lazy { BanglishWords.load() }
        private val dict by lazy { BanglaDictionary.load() }
        private val english by lazy { EnglishDictionary.load() }
        private val avro by lazy { AvroSuggester.load(PhoneticEngine(AvroGrammar.load()), AvroDictionarySearch.load(dict), dict::frequency) }
        private val s by lazy { Suggester({ english }, { dict }, { avro }, UserHistory(), banglaModel = { model }, banglish = { banglish }) }
    }

    private fun emoji(sentence: String) = s.banglaEmoji(sentence.split(' '))

    @Test fun `words no list has get the emoji of the word they are used like`() {
        assertTrue("❤️" in emoji("আমি তোমাকে ভালোবেসেছিলাম"))
        assertEquals("🔥", emoji("খেলাটা অসাধারণ").first())
        assertEquals("😔", emoji("আমি খুব নিরাশ").first())
    }

    @Test fun `words with an ending are found by their stem`() {
        assertEquals("🌧️", emoji("আজ বৃষ্টিতে ভিজলাম").first())
        assertEquals("📝", emoji("কাল পরীক্ষার").first())
        assertEquals("☕", emoji("এক কাপ চায়ের").first())
    }

    @Test fun `opposites are not mixed up`() {
        assertTrue(emoji("অনেক কান্নার").none { it in listOf("😂", "😄", "🤣", "😊") })
        assertTrue(emoji("সে মারা গেছে").none { it in listOf("😂", "😄", "🎉", "😊") })
        assertTrue(emoji("আমি খুশি না").isEmpty())
    }

    @Test fun `plain words, look-alikes and swear words give nothing`() {
        listOf("আমি এখন যাচ্ছি", "আমি থাকব", "আমরা যাব", "তুমি কি চাই", "তারা এখন কোথায়", "তুমি কাকে বললে", "দাম বাড়িয়ে দিল", "আমি পারবোনা")
            .forEach { assertEquals(it, emptyList<String>(), emoji(it)) }
        banglish.offensiveBangla.forEach { assertEquals(emptyList<String>(), s.banglaEmoji(listOf(it))) }
    }

    @Test fun `banglish is read as bangla, english is left alone`() {
        assertEquals("🏥", emoji("ami haspatale").first())
        assertEquals("😔", emoji("ami khub hotash").first())
        assertTrue(emoji("i am going to the shop").isEmpty())
    }

    @Test fun `a phrase counts as a whole`() = assertEquals("😴", emoji("শুভ রাত্রি").first())

    /** Prints what held-out sentences get (LM_BN_DIR, as [BanglaModelEvalTest]) for judging by eye. */
    @Test fun `emoji on held-out sentences`() {
        val dir = System.getenv("LM_BN_DIR")?.let(::File)
        assumeTrue(dir != null)
        for (n in listOf("chat", "youtube", "subtitles", "commonvoice")) {
            val lines = File(dir, "valid-$n.txt").readLines().map { it.split(' ') }.filter { it.size >= 3 }.shuffled(kotlin.random.Random(77)).take(2000)
            val start = System.nanoTime()
            val new = lines.map { s.banglaEmoji(it) }
            val ms = (System.nanoTime() - start) / 1e6 / lines.size
            val list = lines.count { EmojiHints.forWords(it).isNotEmpty() }
            println("BE $n: sentences with emoji, list ${100 * list / lines.size}%% → by meaning ${100 * new.count { it.isNotEmpty() } / lines.size}%%, %.2f ms each".format(ms))
            lines.zip(new).filter { (l, e) -> e.isNotEmpty() && EmojiHints.forWords(l).isEmpty() }.take(50)
                .forEach { (l, e) -> println("BES $n ${l.takeLast(5).joinToString(" ")} → ${e.joinToString("")}") }
        }
    }
}
