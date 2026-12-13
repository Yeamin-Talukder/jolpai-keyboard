package com.yeamin.jolpai.suggest

import java.util.TreeMap

/**
 * The single words of the names in the phone's contacts, so they can be suggested and are never
 * "corrected". Held in memory only: nothing here is written to disk or learned.
 */
class ContactNames(displayNames: Iterable<String>) {
    /** Lower-cased, normalised word → the form to type. */
    private val words = TreeMap<String, String>()

    init {
        for (name in displayNames) {
            if (words.size >= MAX_WORDS) break
            for (token in name.split(SEPARATORS)) {
                if (token.length !in 2..MAX_LENGTH || token.any { it.isDigit() }) continue
                words.putIfAbsent(key(token), form(token))
            }
        }
    }

    val size: Int get() = words.size

    fun contains(word: String): Boolean = words.containsKey(key(word))

    /** How [word] is written as a name ("rahim" → "Rahim"), or null if it is no contact's name. */
    fun formOf(word: String): String? = words[key(word)]

    /** Names that start with [prefix] and are longer than it, in alphabetical order. */
    fun completions(prefix: String, limit: Int): List<String> {
        val k = key(prefix)
        if (k.isEmpty()) return emptyList()
        return words.tailMap(k, false).entries.asSequence().takeWhile { it.key.startsWith(k) }.take(limit).map { it.value }.toList()
    }

    companion object {
        val EMPTY = ContactNames(emptyList())

        private const val MAX_WORDS = 10_000
        private const val MAX_LENGTH = 30

        /** Everything but letters, their vowel signs, digits, joiners and apostrophes. */
        private val SEPARATORS = Regex("[^\\p{L}\\p{M}\\p{N}'‌‍]+")

        private fun key(word: String) = BanglaSpelling.normalize(word.lowercase())

        /** Names saved as "rahim" or "RAHIM" are typed "Rahim"; mixed case is left as saved. */
        private fun form(token: String): String =
            if (token == token.lowercase() || token == token.uppercase()) {
                token.lowercase().replaceFirstChar { it.uppercaseChar() }
            } else {
                token
            }
    }
}
