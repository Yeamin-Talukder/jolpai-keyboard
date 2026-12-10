package com.yeamin.jolpai.core.editor

/**
 * The keyboard's own copy of the text before the cursor, so a key press doesn't have to ask the
 * app for it. Asking blocks until the app is free, and right after an edit it is busy redrawing:
 * on a Pixel 7 Pro those waits were most of the time a key press took.
 *
 * The copy follows the keyboard's edits. It is dropped as soon as the app reports a cursor
 * position those edits don't explain (the user tapped elsewhere, the app rewrote its text), and
 * after a pause in typing, which catches an app that changed its text without moving the cursor.
 * While the cursor position is unknown, nothing is kept. [clock] is a millisecond uptime clock.
 */
internal class CursorText(private val clock: () -> Long) {

    /** The text before the cursor, composing text included; null when it has to be asked for. */
    private var text: String? = null

    /** Where the cursor is after the keyboard's last edit, or -1 when unknown. */
    private var cursor = -1

    /** The word being composed: the tail of the text, replaced by the next edit. */
    private var composing = ""

    /** Cursor positions of edits the app hasn't reported back yet, oldest first. */
    private val unconfirmed = ArrayDeque<Int>()

    private var touchedAt = 0L

    /** A new field, with the cursor at [position] (-1 when unknown). */
    fun reset(position: Int) {
        composing = ""
        moveTo(position)
    }

    /** The cursor is now at [position] by a move whose text isn't known (-1: unknown). */
    fun moveTo(position: Int) {
        text = null
        unconfirmed.clear()
        cursor = position
    }

    /** The app reports its selection. These arrive late, so one may describe an earlier edit. */
    fun onSelection(start: Int, end: Int) {
        when {
            start != end -> moveTo(-1)
            start == cursor -> unconfirmed.clear() // caught up
            start in unconfirmed -> while (unconfirmed.removeFirst() != start) Unit
            else -> moveTo(start)
        }
    }

    /** The last [maxChars] characters before the cursor, or null when the app has to be asked. */
    fun get(maxChars: Int): String? {
        dropIfStale()
        val known = text ?: return null
        // Deletes can use up the copy while the field has more text before it.
        if (known.length < maxChars && known.length < cursor) return null
        return known.takeLast(maxChars)
    }

    /** Whether an answer from the app can be kept. */
    val canHold: Boolean get() = cursor >= 0

    /** The app answered with [fetched], the text before the cursor. */
    fun fill(fetched: String) {
        // Not kept if it can't be the text before our cursor: longer than the cursor's position,
        // hidden by the app, or without the word being composed at its end.
        val fits = canHold && fetched.length <= cursor && (fetched.isNotEmpty() || cursor == 0) && fetched.endsWith(composing)
        text = if (fits) fetched else null
        touchedAt = clock()
    }

    /**
     * [deleteCount] characters before the cursor and any composing word were replaced by [new],
     * which stays composing if [stillComposing].
     */
    fun replace(deleteCount: Int, new: String, stillComposing: Boolean) {
        dropIfStale() // an edit must not make an old copy look fresh
        val composed = composing.length
        composing = if (stillComposing) new else ""
        // The app deletes around a composing word, which this copy can't mirror.
        if (deleteCount > 0 && composed > 0) return moveTo(-1)
        val removed = deleteCount + composed
        text = text?.dropLast(removed)?.plus(new)
        move(new.length - removed)
    }

    private fun dropIfStale() {
        if (clock() - touchedAt > STALE_MS) text = null
    }

    fun finishComposing() {
        composing = ""
    }

    private fun move(by: Int) {
        if (cursor < 0) return
        cursor = maxOf(0, cursor + by)
        text?.let { if (it.length > MAX_KEPT) text = it.takeLast(FETCH) }
        touchedAt = clock()
        // The app only reports a cursor that moved.
        if (by == 0) return
        unconfirmed.addLast(cursor)
        if (unconfirmed.size > MAX_UNCONFIRMED) unconfirmed.removeFirst()
    }

    companion object {
        /** How much to ask for: covers the longest read while typing (undo history, 2000). */
        const val FETCH = 2048
        private const val MAX_KEPT = 4096
        private const val MAX_UNCONFIRMED = 32

        /** A pause this long drops the copy; the app is idle by then, so asking again is quick. */
        const val STALE_MS = 1000L
    }
}
