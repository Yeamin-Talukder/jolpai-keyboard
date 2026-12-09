package com.yeamin.jolpai

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class SettingsIndexTest {
    private fun first(q: String) = SettingsIndex.search(q).firstOrNull()?.screen
    private fun screens(q: String) = SettingsIndex.search(q).map { it.screen }

    @Test fun `exact names find their setting`() {
        assertEquals(Destination.SOUND, first("key sounds"))
        assertEquals(Destination.SIZE, first("floating keyboard"))
        assertEquals(Destination.KEY_FONT, first("key font"))
    }

    @Test fun `similar words find it`() {
        assertEquals(Destination.SOUND, first("vibrate"))
        assertEquals(Destination.SOUND, first("vibration"))
        assertEquals(Destination.SOUND, first("haptic"))
        assertEquals(Destination.SUGGESTIONS, first("spell"))
        assertEquals(Destination.THEMES, first("dark mode"))
        assertEquals(Destination.BACKUP, first("export"))
        assertEquals(Destination.VOICE, first("microphone"))
        assertEquals(Destination.CLIPBOARD_SETTINGS, first("copy paste"))
    }

    @Test fun `typos still find it`() {
        assertEquals(Destination.SOUND, first("vibraton"))
        assertEquals(Destination.THEMES, first("themee"))
        assertTrue(Destination.SUGGESTIONS in screens("autocorect"))
    }

    @Test fun `bangla and banglish work`() {
        assertEquals(Destination.SOUND, first("ভাইব্রেশন"))
        assertEquals(Destination.THEMES, first("থিম"))
        assertEquals(Destination.SOUND, first("shobdo"))
        assertEquals(Destination.BACKUP, first("ব্যাকআপ"))
    }

    @Test fun `prefixes work while typing`() {
        assertTrue(Destination.THEMES in screens("the"))
        assertTrue(Destination.SOUND in screens("vib"))
        assertTrue(Destination.PRIVACY in screens("priv"))
    }

    @Test fun `every word has to match and blank finds nothing`() {
        assertTrue(SettingsIndex.search("").isEmpty())
        assertTrue(SettingsIndex.search("   ").isEmpty())
        assertTrue(SettingsIndex.search("zzzzqq").isEmpty())
        assertEquals(Destination.SOUND, first("volume sound"))
    }

    @Test fun `every screen is reachable by its name`() {
        for (e in SettingsIndex.entries.filter { it.isScreen }) {
            assertTrue(e.en, SettingsIndex.search(e.en).any { it.screen == e.screen })
            assertTrue(e.bn, SettingsIndex.search(e.bn).any { it.screen == e.screen })
        }
    }
}
