package com.yeamin.jolpai.desktop

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.BeforeClass
import org.junit.Test

class TypingSessionTest {

    companion object {
        private lateinit var engine: MacEngine

        @BeforeClass @JvmStatic fun loadOnce() {
            engine = MacEngine("", null).also { it.load() }
        }
    }

    private lateinit var session: TypingSession

    /** A text field that does what the replies say, as the Windows layer does. */
    private var text = ""
    private var composing = ""
    private var last = TypingReply()

    @Before fun start() {
        engine.forgetLearned()
        session = TypingSession(engine)
    }

    private fun press(layout: String, key: String, readable: Boolean = true): TypingReply {
        val r = session.key(layout, key, if (readable) text else null)
        last = r
        if (!r.handled) {
            if (key == "space") { text += " "; session.noteTyped(" ") }
            if (key == "back") { text = text.dropLast(1); session.noteTyped("\b") }
            return r
        }
        text = text.dropLast(r.deleteBefore) + r.commit
        composing = r.composing
        return r
    }

    private fun type(layout: String, keys: String, readable: Boolean = true) {
        for (c in keys) press(layout, if (c == ' ') "space" else c.toString(), readable)
    }

    private fun nfd(s: String) = java.text.Normalizer.normalize(s, java.text.Normalizer.Form.NFD)

    @Test fun avroSentence() {
        type("avro", "ami banglay ")
        // য় has two spellings in Unicode; either is right here
        assertEquals(nfd("আমি বাংলায় "), nfd(text))
        assertEquals("", composing)
        assertFalse(session.isComposing)
    }

    @Test fun avroShowsTheWordAndChoices() {
        type("avro", "ami")
        assertEquals("আমি", composing)
        assertEquals("", text)
        assertTrue(last.underline)
        assertEquals("ami", last.typed)
        assertTrue(last.choices.size > 1)
        assertEquals(composing, last.choices[last.selected])
    }

    @Test fun avroArrowsWrapAndTypeTheChoice() {
        type("avro", "kotha")
        val choices = last.choices
        val first = last.selected
        press("avro", "down")
        assertEquals(choices[(first + 1) % choices.size], composing)
        press("avro", "up")
        press("avro", "backtab")
        val wrapped = choices[(first - 1 + choices.size) % choices.size]
        assertEquals(wrapped, composing)
        press("avro", "enter")
        assertEquals(wrapped, text)
    }

    @Test fun clickTypesThatChoice() {
        type("avro", "kotha")
        val want = last.choices[1]
        press("avro", "pick:1")
        assertEquals(want, text)
        assertFalse(session.key("avro", "pick:1", text).handled)
        type("avro", "kotha")
        assertFalse(session.key("avro", "pick:99", text).handled)
        assertTrue(session.isComposing)
    }

    @Test fun escapeKeepsTheRomanLetters() {
        type("avro", "Dhaka")
        press("avro", "esc")
        assertEquals("Dhaka", text)
    }

    @Test fun backspaceShortensThenLeavesTheApp() {
        type("avro", "am")
        press("avro", "back")
        assertTrue(session.isComposing)
        press("avro", "back")
        assertEquals("", composing)
        assertFalse(session.isComposing)
        assertFalse(press("avro", "back").handled)
    }

    @Test fun avroPunctuationAndDigits() {
        type("avro", "123 ")
        assertEquals("১২৩ ", text)
    }

    @Test fun numberKeysTypeThatChoice() {
        type("avro", "kotha")
        val want = last.choices[1]
        press("avro", "2")
        assertEquals(want, text)
        assertEquals("", composing)
        assertFalse(session.isComposing)
        type("avro", "kotha") // and it is learned, as any pick
        assertEquals(want, composing)
    }

    @Test fun numberKeysFollowTheRowsOnScreen() {
        type("avro", "kotha")
        val choices = last.choices
        press("avro", "up") // wraps to the last choice, which may scroll the list
        val first = maxOf(0, last.selected - 8)
        press("avro", "1")
        assertEquals(choices[first], text)
    }

    @Test fun numbersWithoutAChoiceAreTyped() {
        type("avro", "ami0 ")
        assertTrue(text, text.endsWith("০ "))
        text = ""
        session.showChoices = false // no numbers on screen to pick by
        type("avro", "ami1 ")
        assertTrue(text, text.endsWith("১ "))
    }

    @Test fun keysOutsideAWordAreTheApps() {
        for (key in listOf("space", "back", "enter", "esc", "up", "down", "tab", "backtab")) {
            assertFalse(key, session.key("avro", key, "").handled)
            if (key != "enter") assertFalse(key, session.key("bijoy", key, "").handled)
        }
    }

    @Test fun choicesCanBeHidden() {
        session.showChoices = false
        type("avro", "ami")
        assertTrue(last.choices.isEmpty())
        assertEquals("আমি", composing)
    }

    @Test fun bijoyReorders() {
        type("bijoy", "djgN ")
        assertEquals("ক্ষি ", text)
        type("bijoy", "jmDA ")
        assertEquals("ক্ষি কর্মী ", text)
        type("bijoy", "cjf")
        assertEquals("কো", composing)
        assertFalse(last.underline)
    }

    @Test fun bijoyPunctuationEndsTheWord() {
        type("bijoy", "jf,")
        assertEquals("কা,", text)
        assertFalse(session.isComposing)
        type("bijoy", "G")
        assertEquals("।", composing)
    }

    @Test fun bijoyBackspaceTakesOneCharacter() {
        type("bijoy", "jf")
        press("bijoy", "back")
        assertEquals("ক", composing)
        press("bijoy", "back")
        assertFalse(session.isComposing)
    }

    @Test fun bijoyChangesTextBeforeTheWord() {
        text = "ক্"
        type("bijoy", "f") // hasanta + া is the full vowel
        assertEquals("কআ", text)
        assertFalse(session.isComposing)
    }

    @Test fun bijoyWorksWhenTheAppHidesItsText() {
        type("bijoy", "jg", readable = false)
        press("bijoy", "commit", readable = false)
        type("bijoy", "f", readable = false)
        assertEquals("কআ", text)
    }

    @Test fun changingLayoutFinishesTheWord() {
        type("avro", "ami")
        press("bijoy", "j")
        assertEquals("আমি", text)
        assertFalse(session.isComposing)
    }

    @Test fun picksAreLearned() {
        type("avro", "kotha")
        val other = last.choices.first { it != composing }
        while (composing != other) press("avro", "down")
        press("avro", "space")
        type("avro", "kotha")
        assertEquals(other, composing)
    }

    @Test fun protocol() {
        fun ask(vararg fields: String) = TypingProtocol.answer(session, fields.joinToString("\u001F")).split('\u001F')
        for (c in "am") ask("K", "avro", c.toString(), "1", "", "")
        val r = ask("K", "avro", "i", "0", "", "\u001B")
        assertEquals(8, r.size)
        assertEquals("1", r[0])
        assertEquals("আমি", r[3])
        assertEquals("1", r[4])
        assertEquals("ami", r[6])
        assertEquals("আমি", r[7].split('\u001E')[r[5].toInt()])
        assertEquals("আমি ", ask("K", "avro", "space", "0", "", "")[2])
        ask("K", "avro", "a", "0", "", "")
        ask("R")
        assertFalse(session.isComposing)
        assertEquals("0", ask("nonsense")[0])
        assertEquals("0", ask("K", "avro")[0])
    }
}
