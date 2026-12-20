package com.yeamin.jolpai.core

import com.yeamin.jolpai.core.field.FieldInfo
import com.yeamin.jolpai.core.layout.LayoutFactory
import com.yeamin.jolpai.core.model.Key
import com.yeamin.jolpai.core.model.KeyAction
import com.yeamin.jolpai.core.model.KeyboardPage
import com.yeamin.jolpai.core.model.LayoutId
import com.yeamin.jolpai.core.settings.KeyLook
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

/** The English ?123 and =\< pages as Ridmik has them (screenshots of Ridmik's English keyboard, 2026-12-20). */
class EnglishSymbolsTest {

    private fun rows(page: KeyboardPage, look: KeyLook = KeyLook.JOLPAI) =
        LayoutFactory(listOf(LayoutId.ENGLISH, LayoutId.AVRO), false, look)
            .build(LayoutId.ENGLISH, page, false, FieldInfo.DEFAULT).rows.map { it.keys }

    private fun Key.popupLabels() = popup.map { it.label }

    @Test fun `first symbol page has Ridmik's keys and corner twins`() {
        for (look in listOf(KeyLook.JOLPAI, KeyLook.RIDMIK)) {
            val r = rows(KeyboardPage.SYMBOLS, look)
            assertEquals("1234567890".map { it.toString() }, r[0].map { it.label })
            assertEquals("১২৩৪৫৬৭৮৯০".map { it.toString() }, r[0].map { it.hint })
            assertEquals(listOf("@", "#", "৳", "%", "&", "*", "-", "+", "(", ")"), r[1].map { it.label })
            assertEquals(listOf(null, null, "$", null, null, "★", "_", null, "<", ">"), r[1].map { it.hint })
            assertEquals(listOf("=\\<", "!", "\"", "'", ":", ";", "/", "?"), r[2].dropLast(1).map { it.label })
            assertEquals("ঃ", r[2].first { it.label == ":" }.hint)
            assertEquals(KeyAction.Delete, r[2].last().action)
        }
    }

    @Test fun `second symbol page has Ridmik's keys, the joiner key and corner twins`() {
        for (look in listOf(KeyLook.JOLPAI, KeyLook.RIDMIK)) {
            val r = rows(KeyboardPage.SYMBOLS_MORE, look)
            assertEquals(listOf("~", "`", "|", "ৎ", "√", "π", "÷", "×", "{", "}"), r[0].map { it.label })
            assertEquals(listOf("⇥", "£", "$", "%", "^", "°", "_", "=", "[", "]"), r[1].map { it.label })
            assertEquals(listOf("?123", "◂┆▸", "®", "©", "™", "\\", "<", ">"), r[2].dropLast(1).map { it.label })
            assertEquals("ঁ", r[0][3].hint)
            assertEquals("Π", r[0][5].hint)
            assertEquals(listOf("→", "•", "≠"), listOf("^", "°", "=").map { l -> r[1].first { it.label == l }.hint })
            assertEquals(KeyAction.Text("\t"), r[1][0].action)
            // Both pages are as wide as the letter rows, so the keys do not shrink or stretch.
            assertEquals(10f, rows(KeyboardPage.SYMBOLS_MORE, look).take(3).map { row -> LayoutRowWidth.of(row) }.distinct().single())
        }
    }

    @Test fun `joiner key types a zero-width non-joiner and holds র‍্য and a joiner`() {
        val joiner = rows(KeyboardPage.SYMBOLS_MORE)[2][1]
        assertEquals(KeyAction.Text("\u200C"), joiner.action)
        assertEquals("র‍্য", joiner.hint)
        assertEquals(KeyAction.Text("র‍্য"), joiner.popup.first().action)
        assertTrue(joiner.popup.any { it.action == KeyAction.Text("\u200D") })
    }

    @Test fun `holding a symbol with a corner twin types the twin first and groups like characters`() {
        val all = listOf(KeyboardPage.SYMBOLS, KeyboardPage.SYMBOLS_MORE).flatMap { rows(it) }.flatten()
        for (k in all.filter { it.hint != null && it.popup.isNotEmpty() }) {
            assertEquals("${k.label}: the twin comes first", k.hint, k.popupLabels().first())
        }
        for (k in all) assertEquals("${k.label}: no choice twice", k.popupLabels().distinct(), k.popupLabels())
        val star = all.first { it.label == "*" }.popupLabels()
        assertTrue(star.containsAll(listOf("★", "†", "‡")))
        assertTrue(all.first { it.label == "৳" }.popupLabels().containsAll(listOf("$", "€", "£")))
        assertTrue(all.first { it.label == "=" }.popupLabels().containsAll(listOf("≠", "≈")))
        assertTrue(all.first { it.label == "<" }.popupLabels().contains("≤"))
        assertTrue(all.first { it.label == "1" }.popupLabels().first() == "১")
    }

    @Test fun `gboard look keeps its own symbol pages`() {
        val r = rows(KeyboardPage.SYMBOLS, KeyLook.GBOARD)
        assertEquals(listOf("@", "#", "$", "_", "&", "-", "+", "(", ")", "/"), r[1].map { it.label })
        assertNull(r[0][0].hint)
    }

    private object LayoutRowWidth {
        fun of(keys: List<Key>) = keys.fold(0f) { a, k -> a + k.width }
    }
}
