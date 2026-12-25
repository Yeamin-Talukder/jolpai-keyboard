package com.yeamin.jolpai.theme

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertThrows
import org.junit.Assert.assertTrue
import org.junit.Test

class ThemeTest {
    @Test fun `built-in themes have unique ids and readable labels`() {
        val ids = BuiltInThemes.all.map { it.id }
        assertEquals(ids.size, ids.toSet().size)
        (BuiltInThemes.all + BuiltInThemes.festivals).filter { it.live !is LiveStyle.AppColour }.forEach { t ->
            // Letters and hints must read on the keys as actually seen: over both ends of a
            // gradient and, for a see-through panel, over a white, black or grey app.
            panels(t).forEach { panel ->
                fun check(what: String, ratio: Double, min: Double) = assertTrue("${t.name}: $what %.2f".format(ratio), ratio >= min)
                check("letters", contrast(t.text, over(t.key, panel)), 4.5)
                check("other keys", contrast(t.text, over(t.functionKey, panel)), 4.5)
                check("hints", contrast(t.hint, over(t.key, panel)), 3.0)
            }
        }
        assertEquals(BuiltInThemes.DARK, BuiltInThemes.byId("builtin:dark"))
        assertNull(BuiltInThemes.byId("nope"))
    }

    @Test fun `the default System theme is Material You in the phone's light or dark mode`() {
        assertEquals(BuiltInThemes.MATERIAL_YOU_LIGHT, BuiltInThemes.forSystem(dark = false))
        assertEquals(BuiltInThemes.MATERIAL_YOU_DARK, BuiltInThemes.forSystem(dark = true))
        assertTrue(BuiltInThemes.forSystem(false).dynamic && !BuiltInThemes.forSystem(false).dark)
        assertTrue(BuiltInThemes.forSystem(true).dynamic && BuiltInThemes.forSystem(true).dark)
    }

    @Test fun `the default theme on a fresh install is Olive night`() {
        assertEquals(BuiltInThemes.OLIVE_NIGHT, BuiltInThemes.DEFAULT)
        assertEquals(BuiltInThemes.OLIVE_NIGHT, BuiltInThemes.byId(KeyboardTheme.DEFAULT_ID))
    }

    @Test fun `enter and caps lock icons are readable on the accent colour`() {
        (BuiltInThemes.all + BuiltInThemes.festivals).forEach { t ->
            val ratio = contrast(t.onAccent, t.accent)
            assertTrue("${t.name}: accent contrast %.2f".format(ratio), ratio >= 4.5)
        }
    }

    @Test fun `a replaced theme leads to the one that took its place`() {
        val old = listOf("slate", "ocean", "forest", "mango", "sunset", "glass", "lemonade", "tangerine", "bubblegum", "fx-glass-sheen").map { "builtin:$it" }
        old.forEach { id ->
            assertTrue("$id is gone", BuiltInThemes.all.none { it.id == id })
            assertTrue("$id has a successor", BuiltInThemes.all.any { it.id == BuiltInThemes.currentId(id) })
            assertEquals(BuiltInThemes.currentId(id), BuiltInThemes.byId(id)?.id)
        }
        // Everything else, custom themes and "system" included, keeps its id.
        (BuiltInThemes.all.map { it.id } + listOf(KeyboardTheme.SYSTEM_ID, "custom:3")).forEach { assertEquals(it, BuiltInThemes.currentId(it)) }
    }

    /** What the panel can look like: both ends of its gradient, over any app if it is see-through. */
    private fun panels(t: KeyboardTheme): List<Int> = listOfNotNull(t.background, t.backgroundEnd).flatMap { bg ->
        listOf(0xFFFFFFFF.toInt(), 0xFF000000.toInt(), 0xFF808080.toInt()).map { over(bg, it) }
    }

    @Test fun `key preview and long-press menu are readable`() {
        // Twilight to Glass once drew a near-white bubble under white text.
        BuiltInThemes.all.forEach { t ->
            val ratio = contrast(t.text, ThemeColors.popup(t))
            assertTrue("${t.name}: popup contrast %.2f".format(ratio), ratio >= ThemeColors.MIN_POPUP_CONTRAST)
        }
        // Even a careless custom theme gets a readable bubble.
        val odd = BuiltInThemes.LIGHT.copy(text = 0xFFFFFFFF.toInt(), key = 0x10FFFFFF, background = 0xFFF0F0F0.toInt())
        assertTrue(contrast(odd.text, ThemeColors.popup(odd)) >= ThemeColors.MIN_POPUP_CONTRAST)
    }

    private fun over(top: Int, bottom: Int) = ThemeColors.over(top, bottom)

    private fun contrast(a: Int, b: Int) = ThemeColors.contrast(a, b)

    @Test fun `json round trip`() {
        val t = BuiltInThemes.PLUM_DUSK.copy(id = "custom:7", name = "Mine", labelScale = 1.2f, boldLabels = true)
        val back = ThemeCodec.decode(ThemeCodec.encode(t), "custom:9")
        assertEquals(t.copy(id = "custom:9"), back)
    }

    @Test fun `import clamps silly values`() {
        val json = ThemeCodec.encode(BuiltInThemes.LIGHT.copy(keyRadiusDp = 99f, keyOpacity = 0f, labelScale = 5f))
        val t = ThemeCodec.decode(json, "custom:1")
        assertEquals(24f, t.keyRadiusDp)
        assertEquals(0.2f, t.keyOpacity)
        assertEquals(1.4f, t.labelScale)
    }

    @Test fun `rejects things that are not themes`() {
        assertThrows(IllegalArgumentException::class.java) { ThemeCodec.decode("hello", "custom:1") }
        assertThrows(IllegalArgumentException::class.java) { ThemeCodec.decode("{\"format\":\"other\"}", "custom:1") }
    }

    @Test fun `hex colours`() {
        assertEquals(0xFF1A73E8.toInt(), ThemeCodec.parseHex("#1A73E8"))
        assertEquals(0x801A73E8.toInt(), ThemeCodec.parseHex("801a73e8"))
        assertEquals("#FF1A73E8", ThemeCodec.hex(0xFF1A73E8.toInt()))
    }
}
