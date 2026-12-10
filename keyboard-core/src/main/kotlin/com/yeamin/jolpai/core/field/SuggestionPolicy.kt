package com.yeamin.jolpai.core.field

/**
 * What the keyboard may do with the words typed in a field. This is the one place that decides
 * it; the user's own settings (suggestions, autocorrect, learning) can only narrow it further.
 *
 * Showing a word and changing the text are separate permissions. Many apps and web pages ask for
 * "no suggestions" on ordinary boxes (browsers do for `autocomplete="off"`), meaning "don't spell
 * check this". Words are still offered there, but nothing happens until the user taps one.
 */
data class SuggestionPolicy(
    /** Completions and spelling alternatives in the strip. */
    val words: Boolean = false,
    /** Next-word predictions before anything of the word is typed. */
    val nextWords: Boolean = false,
    /** English typos may be replaced on space. */
    val autoCorrect: Boolean = false,
    /** Avro may put the best dictionary word in the text instead of the plain phonetic spelling. */
    val dictionaryDefault: Boolean = false,
    /** Typed words may be remembered. */
    val learn: Boolean = false,
    /** Calculator results and snippet shortcuts. */
    val tools: Boolean = false,
    /** Predictive touch targets. */
    val predictTouch: Boolean = false,
) {
    companion object {
        /** Password and PIN fields, and fields that don't take words (numbers, dates, raw keys). */
        val OFF = SuggestionPolicy()

        fun of(field: FieldInfo): SuggestionPolicy {
            if (field.isPassword) return OFF
            val prose = field.kind == FieldKind.TEXT
            val email = field.kind == FieldKind.EMAIL
            if (!prose && !email && field.kind != FieldKind.URI) return OFF
            val asked = !field.noSuggestions
            return SuggestionPolicy(
                words = true,
                // Sentence words are noise in an address.
                nextWords = !email,
                autoCorrect = prose && asked,
                dictionaryDefault = asked,
                learn = prose && asked && !field.noPersonalizedLearning,
                tools = asked && !email,
                predictTouch = true,
            )
        }
    }
}
