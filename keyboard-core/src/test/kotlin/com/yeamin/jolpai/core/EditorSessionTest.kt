package com.yeamin.jolpai.core

import android.view.inputmethod.EditorInfo
import android.view.inputmethod.InputConnection
import com.yeamin.jolpai.core.editor.EditorCommand
import com.yeamin.jolpai.core.editor.EditorSession
import com.yeamin.jolpai.core.field.FieldInfo
import com.yeamin.jolpai.core.model.KeyAction
import com.yeamin.jolpai.core.model.LayoutId
import com.yeamin.jolpai.core.settings.KeyboardSettings
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.lang.reflect.Proxy
import kotlin.random.Random

/** The editor keeps its own copy of the text, so typing doesn't wait on the app for it. */
class EditorSessionTest {

    /** An app's text field: [text] with a cursor and a composing region, counting what it is asked. */
    private class App(initial: String = "", var maxLength: Int = Int.MAX_VALUE) {
        val text = StringBuilder(initial)
        var cursor = initial.length
        private var composingStart = -1
        var textReads = 0
        var capsReads = 0
        /** Cursor positions not yet reported to the keyboard. */
        val reports = ArrayList<Int>()

        private fun replace(from: Int, to: Int, new: String) {
            val fitting = new.take(maxOf(0, maxLength - (text.length - (to - from))))
            text.replace(from, to, fitting)
            if (cursor != from + fitting.length) {
                cursor = from + fitting.length
                reports += cursor
            }
        }

        private fun write(new: String, composing: Boolean) {
            val from = if (composingStart >= 0) composingStart else cursor
            replace(from, cursor, new)
            composingStart = if (composing && new.isNotEmpty()) from else -1
        }

        /** The user puts the cursor somewhere else. */
        fun tap(position: Int) {
            composingStart = -1
            cursor = position
            reports += position
        }

        /** The app itself rewrites its field, as a chat box does on Send. */
        fun rewrite(new: String) {
            text.clear().append(new)
            composingStart = -1
            tap(new.length)
        }

        val connection = Proxy.newProxyInstance(
            InputConnection::class.java.classLoader, arrayOf(InputConnection::class.java),
        ) { _, method, args ->
            when (method.name) {
                "getTextBeforeCursor" -> { textReads++; text.substring(maxOf(0, cursor - args[0] as Int), cursor) }
                "getCursorCapsMode" -> { capsReads++; 0 }
                "commitText" -> { write(args[0].toString(), composing = false); true }
                "setComposingText" -> { write(args[0].toString(), composing = true); true }
                "finishComposingText" -> { composingStart = -1; true }
                "deleteSurroundingText" -> {
                    val from = maxOf(0, cursor - args[0] as Int)
                    text.delete(from, cursor)
                    cursor = from
                    reports += cursor
                    true
                }
                else -> if (method.returnType == Boolean::class.javaPrimitiveType) true else null
            }
        } as InputConnection
    }

    private var now = 0L

    private fun session(app: App, position: Int = app.cursor) = EditorSession(
        { app.connection }, clock = { now }, capsModeOf = { text, _ -> if (text.isEmpty() || text.endsWith(". ")) 1 else 0 },
    ).apply {
        onStartInput(EditorInfo().also { it.inputType = 1; it.initialSelStart = position; it.initialSelEnd = position })
    }

    /** The app's selection reports reach the keyboard. */
    private fun EditorSession.deliver(app: App) {
        app.reports.toList().forEach { onSelectionChanged(it, it) }
        app.reports.clear()
    }

    private fun EditorSession.assertMatches(app: App) {
        for (n in listOf(1, 48, 128, 2000)) {
            assertEquals(app.text.substring(maxOf(0, app.cursor - n), app.cursor), textBeforeCursor(n).toString())
        }
    }

    @Test fun `typing asks the app for its text once`() {
        val app = App("hello ")
        val editor = session(app)
        editor.assertMatches(app)
        for (word in listOf("ক", "কা", "কাল")) {
            editor.setComposing(word)
            editor.assertMatches(app)
        }
        editor.finishComposing()
        editor.commit(" ")
        editor.deliver(app)
        editor.deleteBackward()
        editor.replaceBefore(3, "কে")
        editor.commit(". ")
        editor.assertMatches(app)
        assertTrue(editor.isCapsModeAtCursor())
        assertEquals(1, app.textReads)
        assertEquals(0, app.capsReads)
    }

    @Test fun `late reports of the keyboard's own edits keep the copy`() {
        val app = App()
        val editor = session(app)
        editor.assertMatches(app)
        "abcdef".forEach { editor.commit(it.toString()) }
        editor.deliver(app)
        editor.assertMatches(app)
        assertEquals(1, app.textReads)
    }

    @Test fun `moving the cursor or rewriting the field asks again`() {
        val app = App("one two")
        val editor = session(app)
        editor.assertMatches(app)
        app.tap(3)
        editor.deliver(app)
        editor.assertMatches(app)
        editor.commit("!")
        editor.deliver(app)
        editor.assertMatches(app)
        app.rewrite("")
        editor.deliver(app)
        editor.assertMatches(app)
    }

    @Test fun `a field that cuts text short is noticed when it reports`() {
        val app = App("abc", maxLength = 5)
        val editor = session(app)
        editor.assertMatches(app)
        editor.commit("defgh")
        editor.deliver(app)
        editor.assertMatches(app)
    }

    @Test fun `a change the app doesn't report is picked up after a pause`() {
        val app = App("hello")
        val editor = session(app)
        editor.assertMatches(app)
        app.text.setCharAt(0, 'H')
        now += 2000
        editor.assertMatches(app)

        // Also when the first thing after the pause is an edit.
        app.text.setCharAt(1, 'E')
        now += 2000
        editor.commit("!")
        editor.assertMatches(app)
    }

    @Test fun `app commands and unknown cursor positions are never answered from the copy`() {
        val app = App("hello")
        val editor = session(app, position = -1)
        editor.textBeforeCursor(8)
        editor.textBeforeCursor(8)
        assertEquals(2, app.textReads)

        val known = session(app)
        known.textBeforeCursor(8)
        known.run(EditorCommand.PASTE)
        app.rewrite("pasted")
        known.assertMatches(app)
    }

    @Test fun `a long field keeps matching through deletes`() {
        val app = App("x".repeat(6000))
        val editor = session(app)
        repeat(400) {
            editor.replaceBefore(20, "")
            editor.deliver(app)
            editor.assertMatches(app)
        }
    }

    @Test fun `random typing, tapping and rewriting always matches the field`() {
        val random = Random(1)
        val app = App()
        val editor = session(app)
        repeat(5000) {
            val word = listOf("a", "ক", "কাল", " ", ". ", "😀")[random.nextInt(6)]
            when (random.nextInt(9)) {
                0, 1 -> editor.commit(word)
                2, 3 -> editor.setComposing(word)
                4 -> editor.finishComposing()
                5 -> { editor.finishComposing(); editor.deleteBackward() }
                6 -> { editor.finishComposing(); editor.replaceBefore(minOf(2, app.cursor), word) }
                7 -> if (random.nextInt(4) == 0) { editor.finishComposing(); app.tap(random.nextInt(app.text.length + 1)); editor.deliver(app) }
                else -> if (random.nextInt(10) == 0) {
                    editor.finishComposing()
                    val unmoved = app.cursor == word.length
                    app.rewrite(word)
                    editor.deliver(app)
                    if (unmoved) now += 2000 // nothing to notice it by until the next pause
                }
            }
            if (random.nextBoolean()) editor.deliver(app)
            // Reports still on the way can't have changed the text: edits are the keyboard's own.
            editor.assertMatches(app)
        }
        assertTrue("reads: ${app.textReads}", app.textReads < 1500)
    }

    @Test fun `typing through the keyboard barely reads from the app`() {
        for (layout in listOf(LayoutId.ENGLISH, LayoutId.AVRO)) {
            val app = App()
            val editor = session(app)
            val controller = KeyboardController(editor, clock = { now }).apply {
                updateSettings(KeyboardSettings())
                onStartInput(FieldInfo.DEFAULT, restarting = false)
                onKey(KeyAction.SelectLayout(layout))
            }
            app.textReads = 0
            for (c in "ami bhat khai. tumi ki koro ") {
                now += 150
                controller.onKey(if (c == ' ') KeyAction.Space else KeyAction.Text(c.toString()))
                app.reports.toList().forEach {
                    editor.onSelectionChanged(it, it)
                    controller.onSelectionChanged(it, it, -1, -1)
                }
                app.reports.clear()
            }
            assertTrue("$layout reads: ${app.textReads}, caps: ${app.capsReads}", app.textReads <= 1 && app.capsReads == 0)
            assertEquals(app.text.substring(0, app.cursor), editor.textBeforeCursor(2000).toString())
        }
    }
}
