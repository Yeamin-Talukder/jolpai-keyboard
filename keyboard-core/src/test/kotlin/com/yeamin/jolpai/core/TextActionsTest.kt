package com.yeamin.jolpai.core

import com.yeamin.jolpai.core.field.FieldInfo
import com.yeamin.jolpai.core.model.KeyAction
import com.yeamin.jolpai.core.model.OpenTarget
import com.yeamin.jolpai.core.settings.KeyboardSettings
import com.yeamin.jolpai.core.tools.TextEntities
import com.yeamin.jolpai.core.tools.TextEntities.Kind
import com.yeamin.jolpai.core.tools.TextFinder
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class TextActionsTest {
    private var now = 10_000L

    private fun controller(e: RangeEditor, settings: KeyboardSettings = KeyboardSettings(), field: FieldInfo = FieldInfo.DEFAULT) =
        KeyboardController(e, clock = { now }).apply { updateSettings(settings); onStartInput(field, restarting = false) }

    private fun KeyboardController.key(a: KeyAction) { now += 100; onKey(a) }
    private fun KeyboardController.type(s: String) = s.forEach { key(if (it == ' ') KeyAction.Space else KeyAction.Text(it.toString())) }
    private fun found(text: String) = TextEntities.find(text).map { it.kind to it.value }

    // ---- finding numbers, links and codes

    @Test fun `phone numbers`() {
        assertEquals(listOf(Kind.PHONE to "01712345678"), found("Call 01712-345678 now"))
        assertEquals(listOf(Kind.PHONE to "+8801712345678"), found("+880 1712 345678"))
        assertEquals(listOf(Kind.PHONE to "01712345678"), found("আমার নম্বর ০১৭১২৩৪৫৬৭৮।"))
        assertEquals(listOf(Kind.PHONE to "5551234567"), found("(555) 123-4567"))
        assertEquals(listOf(Kind.PHONE to "01712345678"), found("01712345678 5000 taka"))
        assertEquals(listOf(Kind.PHONE to "01712345678", Kind.PHONE to "01812345678"), found("01712345678, 01812345678"))
    }

    @Test fun `dates, prices and long numbers are not phone numbers`() {
        for (s in listOf("2026-12-25", "25/12/2026", "01-12-2026", "15,000", "1500000", "1234567890", "12:30:45", "192.168.0.1", "3.14159265", "5000 6000 7000"))
            assertEquals(s, emptyList<Any>(), found(s))
    }

    @Test fun `links and email addresses`() {
        assertEquals(listOf(Kind.LINK to "https://example.com/a?b=1"), found("see https://example.com/a?b=1."))
        assertEquals(listOf(Kind.LINK to "https://www.bbc.co.uk"), found("(www.bbc.co.uk)"))
        assertEquals(listOf(Kind.LINK to "https://prothomalo.com/x"), found("prothomalo.com/x, পড়ুন"))
        assertEquals(listOf(Kind.LINK to "https://en.wikipedia.org/wiki/A_(b)"), found("https://en.wikipedia.org/wiki/A_(b)"))
        assertEquals(listOf(Kind.LINK to "https://wa.me/123"), found("wa.me/123"))
        assertEquals(listOf(Kind.EMAIL to "a.b@mail.example.com"), found("Mail a.b@mail.example.com."))
        assertEquals(emptyList<Any>(), found("I am done.Me too. file.txt e.g. this"))
    }

    @Test fun `codes only in messages about a code`() {
        assertEquals(listOf(Kind.CODE to "482913"), found("482913 is your verification code. It expires in 10 minutes."))
        assertEquals(listOf(Kind.CODE to "123456"), found("Your code is G-123456"))
        assertEquals(listOf(Kind.CODE to "4821"), found("আপনার ওটিপি ৪৮২১। কাউকে বলবেন না।"))
        assertEquals(listOf(Kind.CODE to "482913"), found("Tk 5000 paid in 2026. OTP: 482-913"))
        assertEquals(emptyList<Any>(), found("I paid 5000 in 2026"))
        assertEquals(listOf(Kind.CODE to "9911", Kind.PHONE to "01712345678"), found("Call 01712345678, PIN 9911"))
    }

    @Test fun `numbers for WhatsApp`() {
        assertEquals("8801712345678", TextEntities.whatsAppNumber("01712345678"))
        assertEquals("8801712345678", TextEntities.whatsAppNumber("+8801712345678"))
        assertEquals("442071234567", TextEntities.whatsAppNumber("00442071234567"))
        assertNull(TextEntities.whatsAppNumber("5551234567"))
    }

    // ---- selected text

    private fun strip(selected: String, settings: KeyboardSettings = KeyboardSettings(), field: FieldInfo = FieldInfo.DEFAULT): List<StripItem> {
        val text = "x $selected y"
        val e = RangeEditor(text)
        val c = controller(e, settings, field)
        c.hasWhatsApp = { true }
        e.setSelection(2, 2 + selected.length)
        c.onSelectionChanged(e.from, e.to, -1, -1)
        return c.state.value.strip
    }

    @Test fun `a selected number, link or address can be opened`() {
        assertEquals(
            listOf(KeyAction.OpenWith(OpenTarget.CALL, "01712345678"), KeyAction.OpenWith(OpenTarget.MESSAGE, "01712345678"), KeyAction.OpenWith(OpenTarget.WHATSAPP, "8801712345678")),
            strip("01712-345678").map { it.action },
        )
        assertEquals(listOf(KeyAction.OpenWith(OpenTarget.LINK, "https://example.com")), strip("example.com").map { it.action })
        assertEquals(listOf(KeyAction.OpenWith(OpenTarget.EMAIL, "a@b.com")), strip("a@b.com ").map { it.action })
        assertTrue(strip("call 01712345678").none { it.action is KeyAction.OpenWith })
        assertTrue(strip("01712345678", KeyboardSettings(textActions = false)).none { it.action is KeyAction.OpenWith })
        assertTrue(strip("01712345678", field = FieldInfo(isPassword = true)).none { it.action is KeyAction.OpenWith })
    }

    @Test fun `the actions go when the selection goes`() {
        val e = RangeEditor("01712345678")
        val c = controller(e)
        e.setSelection(0, 11)
        c.onSelectionChanged(0, 11, -1, -1)
        assertEquals(2, c.state.value.strip.size) // no WhatsApp on this phone
        e.setSelection(11, 11)
        c.onSelectionChanged(11, 11, -1, -1)
        assertTrue(c.state.value.strip.none { it.action is KeyAction.OpenWith })
    }

    // ---- pieces of a copied message

    @Test fun `parts of a copied message have their own chips`() {
        val e = RangeEditor("")
        val c = controller(e)
        val message = "Your OTP is 482913. Help: 01712345678 or https://example.com/help"
        c.onCopiedText(message, id = 1)
        val strip = c.state.value.strip
        assertEquals(listOf("482913", message, "01712345678", "https://example.com/help"), strip.map { (it.action as KeyAction.PasteText).text })
        c.key(strip[0].action)
        assertEquals("482913", e.text.toString())
        // Another part can follow, once there is a space; pasting it all uses the copy up.
        c.key(KeyAction.Space)
        assertEquals(4, c.state.value.strip.size)
        c.key(KeyAction.PasteText(message))
        c.key(KeyAction.Space)
        assertTrue(c.state.value.strip.none { it.action is KeyAction.PasteText })
    }

    @Test fun `a copied number alone has one chip`() {
        val c = controller(RangeEditor(""))
        c.onCopiedText("01712345678", id = 1)
        assertEquals(1, c.state.value.strip.size)
    }

    // ---- find and replace

    @Test fun `finding text`() {
        fun at(text: String, query: String, whole: Boolean = false) = TextFinder.find(text, query, whole).map { text.substring(it) }
        assertEquals(listOf("Ram", "ram"), at("Ram and program", "ram"))
        assertEquals(listOf("Ram"), at("Ram and program", "ram", whole = true))
        assertEquals(listOf("aa", "aa"), at("aaaaa", "aa"))
        assertEquals(emptyList<String>(), at("abc", ""))
        // কর in করি is only part of a word, though no letter follows it, only a vowel sign.
        assertEquals(listOf("কর"), at("কর করি", "কর", whole = true))
        // One spelling of য় finds the other, and gives back what is really in the text.
        assertEquals(listOf("হ\u09AF\u09BC"), at("তা হ\u09AF\u09BC না", "হ\u09DF"))
        assertEquals(listOf("হ\u09DF"), at("তা হ\u09DF না", "হ\u09AF\u09BC"))
    }

    private fun finder(e: RangeEditor) = controller(e).apply { key(KeyAction.StartFind) }
    private val KeyboardController.find get() = state.value.find!!

    @Test fun `replace a word everywhere, and take it back`() {
        val e = RangeEditor("Rahim went. rahim ate. Rahimul slept.", 11, 11)
        val c = finder(e)
        c.type("rahim")
        assertEquals("rahim", c.find.find)
        assertEquals(3, c.find.count)
        c.key(KeyAction.ToggleWholeWords)
        assertEquals(2, c.find.count)
        c.key(KeyAction.FindFocus(replacement = true))
        c.type("Karim Ali")
        assertEquals("Rahim went. rahim ate. Rahimul slept.", e.text.toString()) // nothing typed into the app
        c.key(KeyAction.ReplaceAll)
        assertEquals("Karim Ali went. Karim Ali ate. Rahimul slept.", e.text.toString())
        assertEquals(15, e.from) // still after "went."
        assertEquals(2, c.find.replaced)
        assertTrue(c.find.canUndo)
        c.key(KeyAction.UndoReplace)
        assertEquals("Rahim went. rahim ate. Rahimul slept.", e.text.toString())
        assertFalse(c.find.canUndo)
        c.key(KeyAction.EndFind)
        assertNull(c.state.value.find)
        c.type("x")
        assertTrue("x" in e.text)
    }

    @Test fun `next, previous and one at a time`() {
        val e = RangeEditor("a1 b a2 b a3", 0, 0)
        val c = finder(e)
        c.type("a")
        c.key(KeyAction.Enter)
        assertEquals(0 to 1, e.from to e.to)
        assertEquals(1, c.find.current)
        c.key(KeyAction.FindNext())
        assertEquals(2, c.find.current)
        c.key(KeyAction.FindNext(back = true))
        c.key(KeyAction.FindNext(back = true))
        assertEquals(3, c.find.current) // round the end
        c.key(KeyAction.FindNext())
        c.key(KeyAction.FindFocus(replacement = true))
        c.type("zz")
        c.key(KeyAction.ReplaceOne)
        assertEquals("zz1 b a2 b a3", e.text.toString())
        assertEquals("a", e.selected)
        assertEquals(6, e.from)
        c.key(KeyAction.EndFind)
        assertFalse(e.hasSelection()) // the next key must not type over it
    }

    @Test fun `removing a word and undoing it`() {
        val e = RangeEditor("one two one", 11, 11)
        val c = finder(e)
        c.type("one")
        c.key(KeyAction.ReplaceAll)
        assertEquals(" two ", e.text.toString())
        c.key(KeyAction.UndoReplace)
        assertEquals("one two one", e.text.toString())
    }

    @Test fun `undo does nothing once the text has changed`() {
        val e = RangeEditor("one two", 7, 7)
        val c = finder(e)
        c.type("one")
        c.key(KeyAction.ReplaceAll)
        e.text.append("!")
        c.key(KeyAction.UndoReplace)
        assertEquals(" two!", e.text.toString())
    }

    @Test fun `the selected word is what to find, and another box closes it`() {
        val e = RangeEditor("say hello", 4, 9)
        val c = finder(e)
        assertEquals("hello", c.find.find)
        assertEquals(1, c.find.current)
        c.key(KeyAction.StartCheck)
        assertNull(c.state.value.find)
        assertNotNull(c.state.value.check)
        c.key(KeyAction.StartFind)
        assertNull(c.state.value.check)
        c.onStartInput(FieldInfo.DEFAULT, restarting = false)
        assertNull(c.state.value.find)
    }
}
