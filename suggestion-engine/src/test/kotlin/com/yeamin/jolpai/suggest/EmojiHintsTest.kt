package com.yeamin.jolpai.suggest

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class EmojiHintsTest {
    @Test fun `bangla and banglish words get a fitting emoji`() {
        assertEquals("❤️", EmojiHints.forWords(listOf("ami", "tomake", "valobashi")).first())
        assertEquals("❤️", EmojiHints.forWords(listOf("আমি", "তোমাকে", "ভালোবাসি")).first())
        assertEquals("🎂", EmojiHints.forWords(listOf("শুভ", "জন্মদিন")).first())
        assertEquals("🌙", EmojiHints.forWords(listOf("eid", "mubarak")).first())
    }

    @Test fun `newest words come first and punctuation is ignored`() {
        val e = EmojiHints.forWords(listOf("brishti", "hocche", "cha"))
        assertEquals("☕", e.first())
        assertTrue("🌧️" in EmojiHints.forWords(listOf("aj", "brishti,"), limit = 3))
    }

    @Test fun `plain words give nothing and the limit holds`() {
        assertTrue(EmojiHints.forWords(listOf("ami", "ekhon", "jachchi")).isEmpty())
        assertTrue(EmojiHints.forWords(emptyList()).isEmpty())
        assertTrue(EmojiHints.forWords(listOf("valobashi", "khushi", "hasi"), limit = 2).size <= 2)
    }
}
