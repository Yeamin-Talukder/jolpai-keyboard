package com.yeamin.jolpai.core.tools

/**
 * Finding a word in the text being written, for Find and replace. Capital and small letters
 * count as the same, and so do the two ways Unicode has of writing some Bangla letters (য় as one
 * character or as য + a dot), which look alike on screen.
 */
object TextFinder {
    /** The places [query] is in [text], in order and not overlapping, as positions in [text]. */
    fun find(text: String, query: String, wholeWords: Boolean = false, limit: Int = 2000): List<IntRange> {
        val q = Folded(query)
        if (q.text.isEmpty()) return emptyList()
        val t = Folded(text)
        val out = ArrayList<IntRange>()
        var i = 0
        while (out.size < limit) {
            i = t.text.indexOf(q.text, i, ignoreCase = true)
            if (i < 0) break
            val end = i + q.text.length
            val whole = !wholeWords ||
                (i == 0 || !isWord(t.text[i - 1]) || !isWord(q.text.first())) &&
                (end == t.text.length || !isWord(t.text[end]) || !isWord(q.text.last()))
            if (whole) {
                out += t.at[i] until t.at[end]
                i = end
            } else {
                i++
            }
        }
        return out
    }

    /** Letters, digits and the signs that belong to a letter (Bangla vowel signs, hasanta). */
    private fun isWord(c: Char): Boolean = c.isLetterOrDigit() || when (c.category) {
        CharCategory.NON_SPACING_MARK, CharCategory.COMBINING_SPACING_MARK -> true
        else -> c == '\u200C' || c == '\u200D' || c == '_'
    }

    /** The text with two-character spellings of one Bangla letter joined; [at] leads back. */
    private class Folded(source: String) {
        val text: String
        val at: IntArray

        init {
            val out = StringBuilder(source.length)
            val from = IntArray(source.length + 1)
            var i = 0
            while (i < source.length) {
                from[out.length] = i
                val pair = if (i + 1 < source.length) joined(source[i], source[i + 1]) else null
                out.append(pair ?: source[i])
                i += if (pair != null) 2 else 1
            }
            from[out.length] = source.length
            text = out.toString()
            at = from
        }

        private fun joined(a: Char, b: Char): Char? = when {
            b == '\u09BC' && a == '\u09AF' -> '\u09DF'
            b == '\u09BC' && a == '\u09A1' -> '\u09DC'
            b == '\u09BC' && a == '\u09A2' -> '\u09DD'
            a == '\u09C7' && b == '\u09BE' -> '\u09CB'
            a == '\u09C7' && b == '\u09D7' -> '\u09CC'
            else -> null
        }
    }
}
