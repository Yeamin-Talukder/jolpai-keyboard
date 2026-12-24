package com.yeamin.jolpai.desktop

import com.yeamin.jolpai.bangla.BijoyComposer

/**
 * What the app's text field should do after a key.
 *
 * Remove [deleteBefore] characters before the word being typed, type [commit] in place of the
 * word (which ends it), then show [composing] as the new unfinished word (empty: none), with
 * [choices] in a list under it.
 */
data class TypingReply(
    val handled: Boolean = true,
    val deleteBefore: Int = 0,
    val commit: String = "",
    val composing: String = "",
    val underline: Boolean = false,
    val choices: List<String> = emptyList(),
    val selected: Int = 0,
    val typed: String = "",
)

/**
 * The typing rules of Jolpai for Windows for one text field: keys in, text changes out. The same
 * behaviour as Jolpai for Mac's input controller, kept apart from the system so it can be tested.
 *
 * - Avro: Roman letters collect into a word, shown converted with the dictionary's choices.
 *   Space or Enter types the highlighted choice, ↑ ↓ or Tab pick another, 1 to 9 type the choice
 *   with that number in the list, Esc keeps the letters.
 * - Bijoy: the word is built in place and typed when it ends, so reordering works in every app.
 *
 * Not thread-safe.
 */
class TypingSession(private val engine: MacEngine) {

    /** Show the list of Avro choices (off: the best choice is typed, without a list). */
    var showChoices: Boolean = true

    private val bijoy = BijoyComposer()

    private var roman = ""
    private var choices: List<String> = emptyList()
    private var selected = 0

    private var bijoyWord = ""

    /** The text before the word being typed. */
    private var context = ""

    /** What was typed here lately, for apps that don't let input methods read their text. */
    private var typedHere = ""

    val isComposing: Boolean get() = roman.isNotEmpty() || bijoyWord.isNotEmpty()

    /**
     * Handles [key]: one printable US-keyboard character, or one of the KEY_ names.
     * [textBefore] is the text before the cursor, or null when the app doesn't give it; it is
     * read only when a word starts.
     */
    fun key(layout: String, key: String, textBefore: String?): TypingReply = when {
        key == KEY_COMMIT -> finish("")
        key.startsWith(KEY_PICK) -> pick(key.removePrefix(KEY_PICK).toIntOrNull())
        layout == LAYOUT_BIJOY -> bijoyKey(key, textBefore)
        else -> avroKey(key, textBefore)
    }

    /**
     * Keys the app handled itself since the last call: characters as typed, `\n` for Enter,
     * `\b` for Backspace, and ESC (`\u001B`) when the cursor moved.
     */
    fun noteTyped(notes: String) {
        for (c in notes) when (c) {
            '\b' -> typedHere = typedHere.dropLast(1)
            '\u001B' -> typedHere = ""
            else -> remember(c.toString())
        }
    }

    /** Another field, or the word was dropped by the app: start afresh. */
    fun reset() {
        clearWord()
        typedHere = ""
    }

    // ------------------------------------------------------------------ Avro

    private fun avroKey(key: String, textBefore: String?): TypingReply {
        if (bijoyWord.isNotEmpty()) return finish("") // the layout changed mid-word
        val c = printable(key)
        if (c != null) {
            numberedChoice(c)?.let { return pick(it) }
            if (roman.isEmpty()) context = textBefore ?: typedHere
            roman += c
            return convert()
        }
        if (roman.isEmpty()) return NOT_HANDLED
        return when (key) {
            KEY_BACK -> {
                roman = roman.dropLast(1)
                if (roman.isEmpty()) TypingReply().also { clearWord() } else convert()
            }
            KEY_SPACE -> finish(" ")
            KEY_ENTER -> finish("")
            KEY_ESCAPE -> {
                val letters = roman // an English word, a name: nothing to learn
                clearWord()
                remember(letters)
                TypingReply(commit = letters)
            }
            KEY_DOWN, KEY_TAB -> move(+1)
            KEY_UP, KEY_BACKTAB -> move(-1)
            else -> NOT_HANDLED
        }
    }

    /** Converts the word again: each key can change the whole word. */
    private fun convert(): TypingReply {
        val result = engine.avro(roman, context)
        choices = result.candidates.ifEmpty { listOf(roman) }
        selected = result.selected.coerceIn(0, choices.lastIndex)
        return showAvro()
    }

    private fun move(step: Int): TypingReply {
        if (choices.size > 1) selected = (selected + step + choices.size) % choices.size
        return showAvro()
    }

    /** One choice that is just the letters typed needs no list. */
    private val listShown: Boolean
        get() = showChoices && choices.isNotEmpty() && !(choices.size == 1 && choices[0] == roman)

    /**
     * The choice with the number [c] in the list on screen, or null when [c] is to be typed: there is
     * no such row, or the word has no letters yet, so a number (123, ১২৩) is being typed.
     */
    private fun numberedChoice(c: Char): Int? {
        if (c !in '1'..'9' || !listShown || roman.none { it in 'a'..'z' || it in 'A'..'Z' }) return null
        val firstRow = (selected - LIST_ROWS + 1).coerceAtLeast(0)
        return (firstRow + (c - '1')).takeIf { it in choices.indices }
    }

    private fun showAvro(): TypingReply {
        return TypingReply(
            composing = choices[selected],
            underline = true,
            choices = if (listShown) choices else emptyList(),
            selected = selected,
            typed = roman,
        )
    }

    private fun pick(index: Int?): TypingReply {
        if (roman.isEmpty() || index == null || index !in choices.indices) return NOT_HANDLED
        selected = index
        return finish("")
    }

    // ------------------------------------------------------------------ Bijoy

    private fun bijoyKey(key: String, textBefore: String?): TypingReply {
        if (roman.isNotEmpty()) return finish("")
        if (key == KEY_BACK) {
            if (bijoyWord.isEmpty()) return NOT_HANDLED
            // Takes back one character of the word, with any joiner that belonged to it.
            bijoyWord = bijoyWord.dropLast(1).trimEnd('\u200C', '\u200D')
            bijoy.reset()
            if (bijoyWord.isEmpty()) clearWord()
            return TypingReply(composing = bijoyWord)
        }
        if (key == KEY_SPACE) return if (bijoyWord.isEmpty()) NOT_HANDLED else finish(" ")
        val c = printable(key) ?: return if (bijoyWord.isEmpty()) NOT_HANDLED else finish("")
        if (bijoyWord.isEmpty()) context = textBefore ?: typedHere
        val edit = bijoy.compose(context + bijoyWord, c) ?: return finish(c.toString()) // punctuation
        if (edit.deleteBefore <= bijoyWord.length) {
            bijoyWord = bijoyWord.dropLast(edit.deleteBefore) + edit.insert
            return TypingReply(composing = bijoyWord)
        }
        // The edit reaches into text typed before the word (a vowel sign typed after a click into
        // a word): change that text in place.
        val reach = edit.deleteBefore - bijoyWord.length
        clearWord()
        typedHere = typedHere.dropLast(reach)
        remember(edit.insert)
        return TypingReply(deleteBefore = reach, commit = edit.insert)
    }

    // ------------------------------------------------------------------

    /** Types the word being typed, then [suffix], and learns the word. */
    private fun finish(suffix: String): TypingReply {
        val text = when {
            roman.isNotEmpty() -> {
                val chosen = choices.getOrNull(selected) ?: engine.avroPhonetic(roman)
                engine.commitAvro(roman, chosen, context)
                chosen
            }
            bijoyWord.isNotEmpty() -> {
                learnBijoy(context + bijoyWord)
                bijoyWord
            }
            else -> ""
        } + suffix
        clearWord()
        remember(text)
        return TypingReply(commit = text)
    }

    /** Learns the whole word that ends [text]: part of it may have been there already. */
    private fun learnBijoy(text: String) {
        val start = text.indexOfLast { it == ' ' || it == '\n' || it == '\r' || it == '\t' } + 1
        val word = text.substring(start)
        if (word.isNotEmpty()) engine.learnWord(word, text.substring(0, start))
    }

    private fun clearWord() {
        roman = ""
        choices = emptyList()
        selected = 0
        bijoyWord = ""
        context = ""
        bijoy.reset()
    }

    private fun remember(text: String) {
        typedHere = (typedHere + text).takeLast(200)
    }

    private fun printable(key: String): Char? = key.singleOrNull()?.takeIf { it in '!'..'~' }

    companion object {
        const val LAYOUT_AVRO = "avro"
        const val LAYOUT_BIJOY = "bijoy"

        const val KEY_SPACE = "space"
        const val KEY_BACK = "back"
        const val KEY_ENTER = "enter"
        const val KEY_ESCAPE = "esc"
        const val KEY_UP = "up"
        const val KEY_DOWN = "down"
        const val KEY_TAB = "tab"
        const val KEY_BACKTAB = "backtab"
        const val KEY_COMMIT = "commit"

        /** `pick:2` types the third choice (a click on it). */
        const val KEY_PICK = "pick:"

        /** Rows the list shows at once: kMaxRows in desktop/windows/tip/CandidateList.cpp. */
        private const val LIST_ROWS = 9

        private val NOT_HANDLED = TypingReply(handled = false)
    }
}

/**
 * [TypingSession] as text messages, so the Windows input method (loaded into every app) can
 * stay small and ask Jolpai's own process. Fields are separated by U+001F, choices by U+001E.
 *
 * - `K layout key hasText(1|0) textBefore notes`: a key
 * - `R`: reset
 *
 * The reply: `handled deleteBefore commit composing underline selected typed choices`.
 */
object TypingProtocol {
    private const val FIELD = '\u001F'
    private const val ITEM = '\u001E'

    fun answer(session: TypingSession, request: String): String {
        val f = request.split(FIELD)
        return when {
            f[0] == "R" -> {
                session.reset()
                encode(TypingReply())
            }
            f[0] == "K" && f.size >= 6 -> {
                session.noteTyped(f[5])
                encode(session.key(f[1], f[2], if (f[3] == "1") f[4] else null))
            }
            else -> encode(TypingReply(handled = false))
        }
    }

    private fun encode(r: TypingReply): String = listOf(
        if (r.handled) "1" else "0", r.deleteBefore.toString(), r.commit, r.composing,
        if (r.underline) "1" else "0", r.selected.toString(), r.typed, r.choices.joinToString(ITEM.toString()),
    ).joinToString(FIELD.toString())
}
