package com.yeamin.jolpai.core

import com.yeamin.jolpai.core.field.FieldInfo
import com.yeamin.jolpai.core.model.KeyAction
import com.yeamin.jolpai.core.model.LayoutId
import com.yeamin.jolpai.core.settings.KeyboardSettings
import com.yeamin.jolpai.suggest.BanglaDictionary
import com.yeamin.jolpai.suggest.BanglishWords
import com.yeamin.jolpai.suggest.EmojiHints
import com.yeamin.jolpai.suggest.EnglishDictionary
import com.yeamin.jolpai.suggest.Language
import com.yeamin.jolpai.suggest.NextWordModel
import com.yeamin.jolpai.suggest.Suggester
import com.yeamin.jolpai.suggest.UserHistory
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

/** Emoji by meaning for Bangla, and phrases after the next words, in the strip. */
class BanglaEmojiAndPhraseTest {
    companion object {
        private val english by lazy { EnglishDictionary.load() }
        private val bangla by lazy { BanglaDictionary.load() }
        private val banglish by lazy { BanglishWords.load() }
        private val enModel by lazy { NextWordModel.loadEnglish() }
        private val bnModel by lazy { NextWordModel.loadBangla() }
    }

    private var now = 10_000L
    private val editor = FakeEditor().apply { capSentences = false }
    private val history = UserHistory()
    private val suggester = Suggester({ english }, { bangla }, { null }, history, model = { enModel }, banglaModel = { bnModel }, banglish = { banglish })

    private fun controller(layout: LayoutId, settings: KeyboardSettings = KeyboardSettings()) = KeyboardController(
        editor,
        clock = { now },
        suggester = suggester,
        emojiHint = EmojiHints::forWords,
        emojiMeaning = suggester::banglaEmoji,
    ).apply {
        updateSettings(settings.copy(autoCapitalize = false))
        onStartInput(FieldInfo.DEFAULT, restarting = false)
        onKey(KeyAction.SelectLayout(layout))
    }

    private fun type(k: KeyboardController, s: String) = s.forEach { ch ->
        now += 1000
        k.onKey(if (ch == ' ') KeyAction.Space else KeyAction.Text(ch.toString()))
    }

    private fun strip(k: KeyboardController) = k.state.value.strip.map { it.label }

    @Test fun `a bangla word on no list gets an emoji`() {
        val c = controller(LayoutId.NATIONAL)
        type(c, "আমি খুব নিরাশ ")
        assertTrue(strip(c).toString(), "😔" in strip(c))
    }

    @Test fun `without predictions only the list's emoji are left`() {
        val c = controller(LayoutId.NATIONAL, KeyboardSettings(smartPredictions = false))
        type(c, "আমি খুব নিরাশ ")
        assertFalse(strip(c).toString(), "😔" in strip(c))
    }

    @Test fun `a sure phrase follows the next words, and is typed and learned word by word`() {
        val c = controller(LayoutId.ENGLISH)
        type(c, "please let ")
        val phrase = c.state.value.strip.first { it.label == "me know" }
        assertEquals(2, c.state.value.strip.indexOf(phrase))
        now += 1000
        c.onKey(phrase.action)
        assertEquals("please let me know ", editor.text.toString())
        assertEquals(1, history.count(Language.ENGLISH, "know"))
        assertEquals(1, history.bigramCount(Language.ENGLISH, "me", "know"))
        assertEquals(0, history.count(Language.ENGLISH, "me know"))
    }

    @Test fun `the phrase goes away with the next key`() {
        val c = controller(LayoutId.ENGLISH)
        type(c, "please let ")
        assertTrue("me know" in strip(c))
        type(c, "h")
        assertFalse("me know" in strip(c))
    }

    @Test fun `bangla phrases too`() {
        val c = controller(LayoutId.NATIONAL)
        type(c, "তোকে আর কাজ করতে ")
        assertTrue(strip(c).toString(), "হবে না" in strip(c))
    }
}
