package com.yeamin.jolpai.core

import androidx.datastore.preferences.core.PreferenceDataStoreFactory
import com.yeamin.jolpai.core.settings.KeyboardSettings
import com.yeamin.jolpai.core.settings.KeyboardSettingsRepository
import com.yeamin.jolpai.core.settings.PreviousKeyboard
import com.yeamin.jolpai.core.settings.WelcomeChoices
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder
import java.io.File

/** Undo in the settings app: it puts back what one tap changed, and nothing else. */
class SettingsUndoTest {
    @get:Rule val folder = TemporaryFolder()
    private val scope = CoroutineScope(Dispatchers.IO + SupervisorJob())
    private val repository by lazy {
        KeyboardSettingsRepository(PreferenceDataStoreFactory.create(scope = scope) { File(folder.root, "test.preferences_pb") })
    }

    @After fun close() = scope.cancel()

    private suspend fun now(): KeyboardSettings = repository.settings.first()

    @Test fun `undo brings back the theme and the festival it replaced`() = runBlocking {
        repository.chooseTheme("ocean", emptySet())
        val before = now()
        val undo = repository.undoable { repository.chooseTheme("forest", setOf("festival-day")) }
        assertEquals("forest", now().themeId)
        undo()
        assertEquals(before, now())
    }

    @Test fun `undo of a preset restores every setting it touched`() = runBlocking {
        val before = now()
        val undo = repository.undoable {
            repository.applyWelcome(WelcomeChoices.suggestedFor(PreviousKeyboard.RIDMIK, before))
        }
        assertNotEquals(before, now())
        undo()
        assertEquals(before, now())
    }

    @Test fun `undo leaves later changes alone`() = runBlocking {
        val undo = repository.undoable { repository.chooseTheme("forest", emptySet()) }
        repository.setAutoCorrect(!now().autoCorrect)
        val autoCorrect = now().autoCorrect
        undo()
        assertEquals(KeyboardSettings().themeId, now().themeId)
        assertEquals(autoCorrect, now().autoCorrect)
    }
}
