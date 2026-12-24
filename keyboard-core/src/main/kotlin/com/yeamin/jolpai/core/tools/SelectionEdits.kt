package com.yeamin.jolpai.core.tools

import java.util.Locale

/** What Shift does to selected English text: hello → Hello → HELLO → hello. */
object LetterCase {
    enum class Case { LOWER, TITLE, UPPER }

    /** [text] in the next case and which case that is, or null when it has no capitals to change (Bangla, digits). */
    fun next(text: String): Pair<String, Case>? {
        val lower = text.lowercase(Locale.ROOT)
        val upper = text.uppercase(Locale.ROOT)
        if (lower == upper) return null
        val title = title(lower)
        return when (text) {
            upper -> lower to Case.LOWER // before title: for a single letter they are the same
            title -> upper to Case.UPPER
            else -> title to Case.TITLE // lower case, or mixed
        }
    }

    /** A capital on every word; an apostrophe inside a word doesn't start one (don't → Don't). */
    private fun title(lower: String): String = buildString {
        var inWord = false
        for (c in lower) {
            append(if (!inWord && c.isLetter()) c.uppercaseChar() else c)
            inWord = c.isLetterOrDigit() || inWord && (c == '\'' || c == '’')
        }
    }
}

/** Typing an opening bracket, a quote or a WhatsApp mark over selected text puts it around the text. */
object SelectionWrap {
    private val PAIRS = mapOf(
        "(" to ")", "[" to "]", "{" to "}", "“" to "”", "‘" to "’",
        "\"" to "\"", "'" to "'", "*" to "*", "_" to "_", "~" to "~", "`" to "`",
    )

    /**
     * [selected] with [mark] around it, or null when [mark] doesn't wrap. Spaces at the ends stay
     * outside the marks: WhatsApp shows `*word* ` in bold but not `*word *`.
     */
    fun wrap(mark: String, selected: String): String? {
        val close = PAIRS[mark] ?: return null
        val core = selected.trim()
        if (core.isEmpty()) return null
        val at = selected.indexOf(core)
        return selected.substring(0, at) + mark + core + close + selected.substring(at + core.length)
    }
}
