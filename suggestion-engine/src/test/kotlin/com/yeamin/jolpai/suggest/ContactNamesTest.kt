package com.yeamin.jolpai.suggest

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class ContactNamesTest {
    private val names = ContactNames(listOf("Md. Rahim Uddin", "RAHELA khatun", "McAdam (office 2)", "সুমাইয়া আক্তার", "A"))

    @Test fun `names are split into words`() {
        assertTrue(names.contains("rahim"))
        assertTrue(names.contains("Uddin"))
        assertTrue(names.contains("সুমাইয়া"))
        assertFalse(names.contains("2"))
        assertFalse(names.contains("a"))
    }

    @Test fun `plain or shouted names are capitalised, mixed case is kept`() {
        assertEquals("Rahela", names.formOf("rahela"))
        assertEquals("Khatun", names.formOf("KHATUN"))
        assertEquals("McAdam", names.formOf("mcadam"))
    }

    @Test fun `completions are longer names with the prefix`() {
        assertEquals(listOf("Rahela", "Rahim"), names.completions("rah", 5))
        assertEquals(listOf("Rahela"), names.completions("RAH", 1))
        assertEquals(emptyList<String>(), names.completions("rahim", 5))
        assertEquals(emptyList<String>(), names.completions("", 5))
        assertEquals(listOf("আক্তার"), names.completions("আক", 5))
    }
}
