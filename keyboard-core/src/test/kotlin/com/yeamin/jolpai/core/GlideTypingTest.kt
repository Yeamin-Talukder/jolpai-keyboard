package com.yeamin.jolpai.core

import com.yeamin.jolpai.core.field.FieldInfo
import com.yeamin.jolpai.core.model.EditCommand
import com.yeamin.jolpai.core.model.KeyAction
import com.yeamin.jolpai.core.model.LayoutId
import com.yeamin.jolpai.core.model.ShiftState
import com.yeamin.jolpai.core.settings.KeyboardSettings
import com.yeamin.jolpai.suggest.EnglishDictionary
import com.yeamin.jolpai.suggest.GlidePath
import com.yeamin.jolpai.suggest.Language
import com.yeamin.jolpai.suggest.Suggester
import com.yeamin.jolpai.suggest.UserHistory
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class GlideTypingTest {
    private var now = 10_000L
    private val dict = EnglishDictionary.parse(listOf("hello\t150", "help\t140", "hero\t120", "world\t150", "would\t170", "you\t200"), emptyList())
    private val history = UserHistory()
    private val editor = FakeEditor().apply { capSentences = false }
    private val controller = KeyboardController(editor, clock = { now }, suggester = Suggester({ dict }, { null }, { null }, history).apply { prepareGlide() })
        .apply { updateSettings(KeyboardSettings()); onStartInput(FieldInfo.DEFAULT, restarting = false) }

    private val text get() = editor.text.toString()
    private fun key(a: KeyAction) { now += 300; controller.onKey(a) }

    /** Straight lines through the middle of each letter's key. */
    private fun swipe(word: String, on: KeyboardController = controller) {
        val kx = FloatArray(26)
        val ky = FloatArray(26)
        listOf("qwertyuiop" to 50f, "asdfghjkl" to 100f, "zxcvbnm" to 200f).forEachIndexed { r, (row, left) ->
            row.forEachIndexed { i, c -> kx[c - 'a'] = left + i * 100f; ky[c - 'a'] = 75f + r * 150f }
        }
        val x = word.map { kx[it - 'a'] }.toFloatArray()
        val y = word.map { ky[it - 'a'] }.toFloatArray()
        now += 300
        on.onKey(KeyAction.Glide(GlidePath(x, y, kx, ky, 100f, 150f)))
    }

    @Test fun `swiped words get spaces between them, not before punctuation`() {
        swipe("hello")
        assertEquals("hello", text)
        swipe("world")
        assertEquals("hello world", text)
        key(KeyAction.Text("."))
        assertEquals("hello world.", text)
        swipe("you")
        assertEquals("hello world. you", text)
        key(KeyAction.Space)
        swipe("help")
        assertEquals("hello world. you help", text)
        assertTrue(history.count(Language.ENGLISH, "hello") > 0) // learned like typed words
    }

    @Test fun `a tapped letter starts a new word`() {
        swipe("hello")
        key(KeyAction.Text("a"))
        key(KeyAction.Text("b"))
        assertEquals("hello ab", text)
    }

    @Test fun `backspace takes back the whole swiped word once`() {
        swipe("hello")
        swipe("world")
        key(KeyAction.Delete)
        assertEquals("hello ", text)
        key(KeyAction.Delete)
        assertEquals("hello", text)
        key(KeyAction.Delete)
        assertEquals("hell", text)
    }

    @Test fun `undo takes back a swiped word`() {
        swipe("hello")
        key(KeyAction.Edit(EditCommand.UNDO))
        assertEquals("", text)
    }

    @Test fun `other matches are offered and replace the word`() {
        swipe("world")
        val strip = controller.state.value.strip
        assertEquals("world", strip.first().label)
        val other = strip.first { it.label == "would" }
        key(other.action)
        assertEquals("would ", text)
        swipe("you")
        assertEquals("would you", text)
    }

    @Test fun `shift gives a capital, once`() {
        key(KeyAction.Shift)
        swipe("hello")
        swipe("world")
        assertEquals("Hello world", text)
        assertEquals(ShiftState.OFF, controller.state.value.shift)
    }

    @Test fun `off in password fields, on fixed Bangla layouts and by the setting`() {
        assertTrue(controller.state.value.glide)
        controller.onStartInput(FieldInfo(isPassword = true), restarting = false)
        assertFalse(controller.state.value.glide)
        swipe("hello")
        assertEquals("", text)
        controller.onStartInput(FieldInfo.DEFAULT, restarting = false)
        key(KeyAction.SelectLayout(LayoutId.NATIONAL))
        assertFalse(controller.state.value.glide)
        key(KeyAction.SelectLayout(LayoutId.ENGLISH))
        controller.updateSettings(KeyboardSettings(glideTyping = false))
        assertFalse(controller.state.value.glide)
    }

    // ---- Bangla, on the Avro layout

    private val bangla by lazy { com.yeamin.jolpai.suggest.BanglaDictionary.load() }
    private val banglish by lazy { com.yeamin.jolpai.suggest.BanglishWords.load() }
    private fun avro() = KeyboardController(
        editor, clock = { now },
        suggester = Suggester({ dict }, { bangla }, { null }, history, banglish = { banglish }).apply { prepareGlide() },
    ).apply {
        updateSettings(KeyboardSettings())
        onStartInput(FieldInfo.DEFAULT, restarting = false)
        onKey(KeyAction.SelectLayout(LayoutId.AVRO))
    }

    @Test fun `swiping Bangla on the Avro keyboard`() {
        val c = avro()
        assertTrue(c.state.value.glide)
        swipe("ami", c)
        swipe("valobashi", c)
        assertEquals("আমি ভালোবাসি", text)
        assertEquals("ভালোবাসি", c.state.value.strip.first().label)
        assertTrue(c.state.value.strip.size > 1)
        assertEquals(1, history.count(Language.BANGLA, "আমি")) // finished by the next swipe
        c.onKey(KeyAction.Delete)
        assertEquals("আমি ", text)
        assertEquals(0, history.count(Language.BANGLA, "ভালোবাসি")) // a wrong guess is not learned
    }

    @Test fun `typing after a swiped Bangla word`() {
        val c = avro()
        swipe("tumi", c)
        c.onKey(KeyAction.Text("k"))
        assertEquals("তুমি ক", text)
        c.onKey(KeyAction.Space)
        swipe("ami", c)
        c.onKey(KeyAction.Text("."))
        assertTrue(text, text.endsWith("আমি।"))
        assertEquals(1, history.count(Language.BANGLA, "আমি"))
    }
}
