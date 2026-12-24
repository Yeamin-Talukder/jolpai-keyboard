package com.yeamin.jolpai.core.editor

import android.os.SystemClock
import android.text.TextUtils
import android.view.KeyEvent
import android.view.inputmethod.EditorInfo
import android.view.inputmethod.InputConnection
import com.yeamin.jolpai.core.field.EnterAction
import com.yeamin.jolpai.core.field.FieldInfo

/**
 * [TextEditor] backed by the current Android [InputConnection].
 *
 * The connection is fetched fresh for every call through [connection], because the
 * service's connection changes whenever focus moves to another field.
 * Selection is tracked from `onUpdateSelection` callbacks instead of being queried,
 * since asking the app (an IPC round trip) is slow in some apps such as WebView.
 * For the same reason the text before the cursor is kept here while typing, see [CursorText].
 */
class EditorSession(
    private val connection: () -> InputConnection?,
    clock: () -> Long = SystemClock::uptimeMillis,
    private val capsModeOf: (CharSequence, Int) -> Int = { text, modes -> TextUtils.getCapsMode(text, text.length, modes) },
) : TextEditor {

    private var inputType: Int = 0
    private var selStart = -1
    private var selEnd = -1
    private val before = CursorText(clock)

    fun onStartInput(info: EditorInfo?) {
        inputType = info?.inputType ?: 0
        selStart = info?.initialSelStart ?: -1
        selEnd = info?.initialSelEnd ?: -1
        // A field with no input type (a terminal, a game) gives no text to rely on.
        before.reset(if (inputType != 0 && selStart == selEnd) selStart else -1)
    }

    fun onSelectionChanged(newStart: Int, newEnd: Int) {
        selStart = newStart
        selEnd = newEnd
        if (inputType != 0) before.onSelection(newStart, newEnd)
    }

    /** The field was changed other than through this editor (an image was sent). */
    fun forget() = before.moveTo(-1)

    override fun textBeforeCursor(maxChars: Int): CharSequence {
        val ic = connection() ?: return ""
        before.get(maxChars)?.let { return it }
        if (!before.canHold || hasSelection() || maxChars > CursorText.FETCH) return ic.getTextBeforeCursor(maxChars, 0) ?: ""
        val fetched = ic.getTextBeforeCursor(CursorText.FETCH, 0)?.toString() ?: return ""
        before.fill(fetched)
        return fetched.takeLast(maxChars)
    }

    override fun textAfterCursor(maxChars: Int): CharSequence =
        connection()?.getTextAfterCursor(maxChars, 0) ?: ""

    override fun hasSelection(): Boolean = selStart >= 0 && selEnd >= 0 && selStart != selEnd

    override fun selectedText(maxChars: Int): CharSequence =
        if (!hasSelection()) "" else connection()?.getSelectedText(0)?.let { if (it.length > maxChars) it.subSequence(0, maxChars) else it } ?: ""

    override fun selectionStart(): Int = minOf(selStart, selEnd)
    override fun selectionEnd(): Int = maxOf(selStart, selEnd)

    override fun setSelection(start: Int, end: Int) {
        val ic = connection() ?: return
        ic.setSelection(start, end)
        // Update right away: the app's confirmation arrives later, and repeated word
        // selections (backspace swipe) must build on this one.
        selStart = start
        selEnd = end
        before.moveTo(if (start == end) start else -1)
    }

    override fun commit(text: CharSequence) {
        val ic = connection() ?: return
        ic.commitText(text, 1)
        inserted(text, composing = false)
    }

    override fun replaceSelected(text: CharSequence) {
        // One edit, so the app reports only the final selection.
        val ic = connection() ?: return
        ic.beginBatchEdit()
        super.replaceSelected(text)
        ic.endBatchEdit()
    }

    override fun batch(edits: () -> Unit) {
        val ic = connection() ?: return edits()
        ic.beginBatchEdit()
        try {
            edits()
        } finally {
            ic.endBatchEdit()
        }
    }

    override fun setComposing(text: CharSequence) {
        val ic = connection() ?: return
        ic.setComposingText(text, 1)
        inserted(text, composing = true)
    }

    override fun finishComposing() {
        connection()?.finishComposingText()
        before.finishComposing()
    }

    private fun inserted(text: CharSequence, composing: Boolean) {
        // Over a selection the new position depends on the app: wait for it to report.
        if (hasSelection()) before.moveTo(-1)
        before.replace(0, text.toString(), composing)
    }

    override fun replaceBefore(deleteCount: Int, text: CharSequence) {
        val ic = connection() ?: return
        if (deleteCount <= 0) {
            commit(text)
            return
        }
        ic.beginBatchEdit()
        ic.deleteSurroundingText(deleteCount, 0)
        ic.commitText(text, 1)
        ic.endBatchEdit()
        if (hasSelection()) before.moveTo(-1)
        before.replace(deleteCount, text.toString(), stillComposing = false)
    }

    override fun deleteBackward() {
        val ic = connection() ?: return
        if (hasSelection()) {
            commit("")
            return
        }
        val count = Deletion.lengthToDelete(textBeforeCursor(BACKSPACE_CONTEXT))
        if (count > 0) {
            ic.deleteSurroundingText(count, 0)
            before.replace(count, "", stillComposing = false)
        } else {
            // Nothing we can see before the cursor: let the app handle a real key press
            // (e.g. removing a chip in a recipient field, or fields that hide their text).
            sendKey(ic, KeyEvent.KEYCODE_DEL)
        }
    }

    override fun performEnter(field: FieldInfo) {
        val ic = connection() ?: return
        if (field.enterAction == EnterAction.NEWLINE) {
            sendKey(ic, KeyEvent.KEYCODE_ENTER)
        } else {
            ic.performEditorAction(field.editorActionId)
            before.moveTo(-1)
        }
    }

    override fun run(command: EditorCommand, extendSelection: Boolean) {
        val ic = connection() ?: return
        val shift = if (extendSelection) KeyEvent.META_SHIFT_ON or KeyEvent.META_SHIFT_LEFT_ON else 0
        val ctrl = KeyEvent.META_CTRL_ON or KeyEvent.META_CTRL_LEFT_ON
        before.moveTo(-1) // the app does the editing: its text is unknown until it reports
        when (command) {
            EditorCommand.SELECT_ALL -> ic.performContextMenuAction(android.R.id.selectAll)
            EditorCommand.CUT -> ic.performContextMenuAction(android.R.id.cut)
            EditorCommand.COPY -> ic.performContextMenuAction(android.R.id.copy)
            EditorCommand.PASTE -> ic.performContextMenuAction(android.R.id.paste)
            EditorCommand.UNDO -> sendKey(ic, KeyEvent.KEYCODE_Z, ctrl)
            EditorCommand.REDO -> sendKey(ic, KeyEvent.KEYCODE_Z, ctrl or KeyEvent.META_SHIFT_ON or KeyEvent.META_SHIFT_LEFT_ON)
            EditorCommand.LEFT -> sendKey(ic, KeyEvent.KEYCODE_DPAD_LEFT, shift)
            EditorCommand.RIGHT -> sendKey(ic, KeyEvent.KEYCODE_DPAD_RIGHT, shift)
            EditorCommand.UP -> sendKey(ic, KeyEvent.KEYCODE_DPAD_UP, shift)
            EditorCommand.DOWN -> sendKey(ic, KeyEvent.KEYCODE_DPAD_DOWN, shift)
            EditorCommand.LINE_START -> sendKey(ic, KeyEvent.KEYCODE_MOVE_HOME, shift)
            EditorCommand.LINE_END -> sendKey(ic, KeyEvent.KEYCODE_MOVE_END, shift)
        }
    }

    override fun isCapsModeAtCursor(): Boolean {
        val ic = connection() ?: return false
        if (inputType == 0) return false
        // The same rule the app applies, on the kept text when there is one.
        if (before.canHold && !hasSelection()) {
            val text = textBeforeCursor(CursorText.FETCH)
            if (before.get(CursorText.FETCH) != null) return capsModeOf(text, inputType) != 0
        }
        return ic.getCursorCapsMode(inputType) != 0
    }

    private fun sendKey(ic: InputConnection, keyCode: Int, meta: Int = 0) {
        before.moveTo(-1)
        val now = SystemClock.uptimeMillis()
        val flags = KeyEvent.FLAG_SOFT_KEYBOARD or KeyEvent.FLAG_KEEP_TOUCH_MODE
        ic.sendKeyEvent(KeyEvent(now, now, KeyEvent.ACTION_DOWN, keyCode, 0, meta, -1, 0, flags))
        ic.sendKeyEvent(KeyEvent(now, now, KeyEvent.ACTION_UP, keyCode, 0, meta, -1, 0, flags))
    }

    private companion object {
        /** Enough context to find the last grapheme, even a long emoji sequence. */
        const val BACKSPACE_CONTEXT = 32
    }
}
