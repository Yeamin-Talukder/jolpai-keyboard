package com.yeamin.jolpai.core

import com.yeamin.jolpai.core.editor.EditorCommand
import com.yeamin.jolpai.core.editor.TextEditor
import com.yeamin.jolpai.core.field.FieldInfo
import com.yeamin.jolpai.core.field.FieldKind
import com.yeamin.jolpai.core.model.LayoutId
import com.yeamin.jolpai.core.model.EditCommand
import com.yeamin.jolpai.core.model.KeyAction
import com.yeamin.jolpai.core.model.ShiftState
import com.yeamin.jolpai.core.settings.AppLayouts
import com.yeamin.jolpai.core.settings.KeyboardSettings
import com.yeamin.jolpai.core.tools.AmountWords
import com.yeamin.jolpai.core.tools.LetterCase
import com.yeamin.jolpai.core.tools.SelectionWrap
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

/** A field with a real cursor and selection. */
internal class RangeEditor(initial: String, var from: Int = initial.length, var to: Int = initial.length) : TextEditor {
    val text = StringBuilder(initial)
    private var composing = -1
    /** What the app says is selected, when it cuts it short. */
    var reported: String? = null
    val selected: String get() = text.substring(from, to)
    override fun textBeforeCursor(maxChars: Int): CharSequence = text.substring(maxOf(0, from - maxChars), from)
    override fun textAfterCursor(maxChars: Int): CharSequence = text.substring(to, minOf(text.length, to + maxChars))
    override fun hasSelection() = from != to
    override fun selectedText(maxChars: Int): CharSequence = reported ?: selected
    override fun selectionStart() = from
    override fun selectionEnd() = to
    override fun setSelection(start: Int, end: Int) { from = start; to = end }
    override fun commit(text: CharSequence) {
        if (composing >= 0) from = composing
        composing = -1
        this.text.replace(from, to, text.toString())
        from += text.length
        to = from
    }
    override fun setComposing(text: CharSequence) {
        val start = if (composing >= 0) composing else from
        commit(text)
        composing = start
    }
    override fun finishComposing() { composing = -1 }
    override fun replaceBefore(deleteCount: Int, text: CharSequence) { composing = -1; from -= deleteCount; commit(text) }
    override fun deleteBackward() { if (from == to && from > 0) from--; commit("") }
    override fun performEnter(field: FieldInfo) = commit("\n")
    override fun run(command: EditorCommand, extendSelection: Boolean) = Unit
    override fun isCapsModeAtCursor() = false
}

class SelectionAndAmountTest {
    private var now = 10_000L

    private fun controller(e: TextEditor, settings: KeyboardSettings = KeyboardSettings(), field: FieldInfo = FieldInfo.DEFAULT) =
        KeyboardController(e, clock = { now }).apply { updateSettings(settings); onStartInput(field, restarting = false) }

    private fun KeyboardController.key(a: KeyAction) { now += 100; onKey(a) }
    private fun KeyboardController.type(s: String) = s.forEach { key(if (it == ' ') KeyAction.Space else KeyAction.Text(it.toString())) }

    // ---- Shift changes the case

    @Test fun `letter case goes round`() {
        assertEquals("Hello World" to LetterCase.Case.TITLE, LetterCase.next("hello world"))
        assertEquals("HELLO WORLD", LetterCase.next("Hello World")?.first)
        assertEquals("hello world", LetterCase.next("HELLO WORLD")?.first)
        assertEquals("Hello", LetterCase.next("heLLo")?.first)
        assertEquals("Don't", LetterCase.next("don't")?.first)
        assertEquals("a", LetterCase.next("A")?.first)
        assertNull(LetterCase.next("বাংলা ১২"))
    }

    @Test fun `shift changes the selected text and keeps it selected`() {
        val e = RangeEditor("say hello now", 4, 9)
        val c = controller(e)
        for (want in listOf("Hello", "HELLO", "hello", "Hello")) {
            c.key(KeyAction.Shift)
            assertEquals("say $want now", e.text.toString())
            assertEquals(want, e.selected)
        }
        c.key(KeyAction.Edit(EditCommand.UNDO))
        assertEquals("say hello now", e.text.toString())
    }

    @Test fun `shift goes off when the selection goes`() {
        val e = RangeEditor("hello", 0, 5)
        val c = controller(e)
        c.key(KeyAction.Shift)
        assertEquals(ShiftState.ON, c.state.value.shift)
        e.setSelection(5, 5)
        c.onSelectionChanged(5, 5, -1, -1)
        assertEquals(ShiftState.OFF, c.state.value.shift)
    }

    @Test fun `text the app cuts short is never replaced`() {
        val e = RangeEditor("hello world", 0, 11).apply { reported = "hello" }
        val c = controller(e)
        c.key(KeyAction.Shift)
        assertEquals("hello world", e.text.toString())
        assertEquals(ShiftState.ON, c.state.value.shift)
    }

    // ---- wrapping

    @Test fun `marks go around the selection`() {
        for ((mark, want) in mapOf("(" to "a (word) b", "\"" to "a \"word\" b", "*" to "a *word* b", "[" to "a [word] b")) {
            val e = RangeEditor("a word b", 2, 6)
            val c = controller(e)
            c.key(KeyAction.Text(mark))
            assertEquals(want, e.text.toString())
            assertEquals(want.length - 2, e.from) // after the closing mark
            c.key(KeyAction.Edit(EditCommand.UNDO))
            assertEquals("a word b", e.text.toString())
        }
        assertEquals(" *word* ", SelectionWrap.wrap("*", " word "))
    }

    @Test fun `other keys and other fields still replace`() {
        val e = RangeEditor("word", 0, 4)
        controller(e).key(KeyAction.Text("x"))
        assertEquals("x", e.text.toString())
        val url = RangeEditor("word", 0, 4)
        controller(url, field = FieldInfo(kind = FieldKind.URI)).key(KeyAction.Text("("))
        assertEquals("(", url.text.toString())
    }

    // ---- amounts

    private fun offers(s: String, english: Boolean = false) = AmountWords.offersFor(s, english).map { it.text }

    @Test fun `numbers in words`() {
        assertEquals("পনেরো হাজার", AmountWords.bangla(15_000))
        assertEquals("বারো লাখ চৌত্রিশ হাজার পাঁচশো সাতষট্টি", AmountWords.bangla(1_234_567))
        assertEquals("একশো কোটি", AmountWords.bangla(1_000_000_000))
        assertEquals("twelve lakh thirty-four thousand five hundred sixty-seven", AmountWords.english(1_234_567))
        assertEquals("ninety-nine", AmountWords.english(99))
        assertEquals("নিরানব্বই", AmountWords.bangla(99))
        assertEquals(100, (0L..99L).map(AmountWords::bangla).toSet().size)
        assertEquals("12,34,56,789", AmountWords.group("123456789"))
    }

    @Test fun `amounts are offered`() {
        assertEquals(listOf("পনেরো হাজার টাকা", "15,000 tk"), offers("pay 15000 tk"))
        assertEquals(listOf("15,00,000", "পনেরো লাখ"), offers("1500000"))
        assertEquals(listOf("পাঁচশো টাকা"), offers("৳500"))
        assertEquals(listOf("পনেরো হাজার টাকা", "১৫,০০০ টাকা"), offers("১৫০০০ টাকা"))
        assertEquals(listOf("দশ টাকা পঞ্চাশ পয়সা".replace("\u09df", "\u09af\u09bc")), offers("10.50 tk"))
        assertEquals("five hundred taka", offers("500 tk", english = true).last())
    }

    @Test fun `other numbers offer nothing`() {
        for (s in listOf("2026", "01712345678", "01712345678 tk", "+8801712345678", "abc15000", "25/12/20260", "15000 t", "0 tk", "")) {
            assertTrue(s, offers(s).isEmpty())
        }
    }

    @Test fun `tapping an amount replaces it`() {
        val e = RangeEditor("")
        val c = controller(e)
        c.type("pay 15000 tk")
        val item = c.state.value.strip.first()
        assertEquals("পনেরো হাজার টাকা", item.label)
        c.key(item.action)
        assertEquals("pay পনেরো হাজার টাকা", e.text.toString())
    }

    @Test fun `amounts work while avro is composing`() {
        val e = RangeEditor("")
        val c = controller(e, KeyboardSettings(lastLayout = LayoutId.AVRO))
        assertEquals(LayoutId.AVRO, c.state.value.layoutId)
        c.type("15000 tk")
        val item = c.state.value.strip.first()
        assertEquals("পনেরো হাজার টাকা", item.label)
        c.key(item.action)
        assertEquals("পনেরো হাজার টাকা", e.text.toString())
    }

    // ---- a layout for each app

    private fun KeyboardController.open(app: String, field: FieldInfo = FieldInfo.DEFAULT): LayoutId {
        onStartInput(field, restarting = false, app = app)
        return state.value.layoutId
    }

    @Test fun `each app opens with its own layout`() {
        val saved = mutableListOf<Pair<String, LayoutId>>()
        val c = controller(RangeEditor(""), KeyboardSettings(lastLayout = LayoutId.AVRO))
        c.onAppLayoutChosen = { app, id -> saved += app to id }
        c.open("chat")
        c.type("a") // only typed in, never switched
        c.open("mail")
        c.key(KeyAction.SelectLayout(LayoutId.ENGLISH))
        assertEquals(LayoutId.AVRO, c.open("chat"))
        assertEquals(LayoutId.ENGLISH, c.open("mail"))
        assertEquals(listOf("chat" to LayoutId.AVRO, "mail" to LayoutId.ENGLISH), saved)
        // Private fields are not remembered.
        c.open("bank", FieldInfo(noPersonalizedLearning = true))
        c.type("a")
        assertEquals(2, saved.size)
    }

    @Test fun `saved app layouts load, and the switch turns them off`() {
        val s = KeyboardSettings(lastLayout = LayoutId.ENGLISH, appLayouts = mapOf("chat" to LayoutId.AVRO))
        val c = KeyboardController(RangeEditor(""), clock = { now })
        c.onStartInput(FieldInfo.DEFAULT, restarting = false, app = "chat") // before the settings are read
        c.updateSettings(s)
        assertEquals(LayoutId.AVRO, c.state.value.layoutId)
        assertEquals(LayoutId.ENGLISH, controller(RangeEditor(""), s.copy(rememberLayoutPerApp = false)).open("chat"))
        assertEquals(LayoutId.ENGLISH, controller(RangeEditor(""), s.copy(rememberLastLayout = false)).open("chat"))
    }

    @Test fun `app layouts are stored newest last and capped`() {
        var stored: String? = null
        for (i in 0..AppLayouts.MAX_APPS) stored = AppLayouts.encode(AppLayouts.decode(stored), "app$i", LayoutId.AVRO)
        val apps = AppLayouts.decode(stored)
        assertEquals(AppLayouts.MAX_APPS, apps.size)
        assertTrue("app0" !in apps && apps["app100"] == LayoutId.AVRO)
        assertTrue(AppLayouts.decode("junk\n=\nx=nolayout").isEmpty())
    }
}
