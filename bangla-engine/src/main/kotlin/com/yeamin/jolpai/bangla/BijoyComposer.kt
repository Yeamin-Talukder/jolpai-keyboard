package com.yeamin.jolpai.bangla

/**
 * The classic Bijoy key arrangement on a physical (US) keyboard, typed the classic way, for
 * the desktop keyboards. Plain Unicode comes out; the key positions are Bijoy's, the typing
 * order is what Bijoy users are used to:
 *
 * - ি ে ৈ are typed *before* their letter, as they are seen (`d` `j` → কি). The vowel sign
 *   waits after whatever comes next and moves behind the letter, its conjunct (`d` `j` `g` `N` → ক্ষি)
 *   and ্র / ্য (`d` `r` `z` → প্রি).
 * - ো and ৌ: ে before the letter, then া or ৗ after it (`c` `j` `f` → কো).
 * - Reph র্ is typed after the letter it sits on (`m` `A` → র্ম), also after the letter's vowel
 *   sign (`m` `D` `A` → র্মী).
 * - `g` (hasanta) followed by a vowel sign gives the full vowel (`g` `f` → আ), and a vowel sign
 *   with no letter before it is the full vowel; অ then া is আ (`F` `f`). `g` `g` is a visible
 *   hasanta (্ + ZWNJ).
 * - র then ্য is র‍্য (with a zero-width joiner, as in র‍্যাব), not the reph form র্য.
 *
 * The composer remembers only which vowel sign is still waiting, and checks it against the text
 * before the cursor, so a click elsewhere simply drops it. Not thread-safe: one per text field.
 */
class BijoyComposer {

    /** The ি ে ৈ typed before its letter that is still waiting, or null. */
    private var waiting: Char? = null

    /** Whether the waiting sign has its letter yet (it always belongs to the *next* letter). */
    private var attached = false

    /** Clears the waiting vowel sign (the cursor moved, the field changed). */
    fun reset() {
        waiting = null
        attached = false
    }

    /**
     * The edit for [key] (as typed on a US keyboard, shift included: `j`, `J`, `&`) when [before]
     * is the text just before the cursor. Null when Bijoy has nothing on that key (space,
     * punctuation): the key is typed as it is.
     */
    fun compose(before: CharSequence, key: Char): TextEdit? {
        val text = KEYS[key] ?: run {
            waiting = null
            return null
        }
        val pending = waiting?.takeIf { before.lastOrNull() == it }
        if (pending == null) waiting = null
        return if (pending != null) composeAfterWaiting(before, text, pending) else composePlain(before, text)
    }

    private fun composeAfterWaiting(before: CharSequence, text: String, kar: Char): TextEdit {
        val prev = before.getOrNull(before.length - 2) // what comes before the waiting sign
        val first = text[0]
        val hasLetter = attached && prev != null && BanglaChars.isConsonant(prev)
        return when {
            // The sign's letter (or the next letter of its conjunct, after ্): it goes in front of
            // the sign, which keeps waiting in case a conjunct follows (ক্ষি, প্রি).
            !hasLetter && BanglaChars.isConsonant(first) && text.length == 1 -> {
                waiting = kar
                attached = true
                TextEdit(1, text + kar)
            }
            // Hasanta or ্র / ্য after the sign's letter: they belong to the letter, before the sign.
            hasLetter && first == BanglaChars.HASANTA -> {
                waiting = kar
                attached = text.length > 1 // ্র / ্য are whole; after ্ the conjunct's next letter comes
                TextEdit(1, phala(prev, text) + kar)
            }
            // ে waiting, then া / ৗ after its letter: ো / ৌ.
            kar == E_KAR && hasLetter && text.length == 1 && (first == AA_KAR || first == AU_LENGTH_MARK) -> {
                waiting = null
                TextEdit(1, if (first == AA_KAR) O_KAR.toString() else AU_KAR.toString())
            }
            // Reph typed after the letter: in front of the letter's cluster, the sign stays last.
            text == REPH && hasLetter -> {
                waiting = null
                val start = clusterStart(before, before.length - 1)
                val cluster = before.subSequence(start, before.length - 1).toString()
                TextEdit(before.length - start, REPH + cluster + kar)
            }
            else -> {
                waiting = null
                composePlain(before, text)
            }
        }
    }

    private fun composePlain(before: CharSequence, text: String): TextEdit {
        val prev = before.lastOrNull()
        if (text.length == 1) {
            val c = text[0]
            if (c in PRE_BASE) {
                // Typed before its letter: wait for the letter. After hasanta it is the full vowel.
                if (prev == BanglaChars.HASANTA) return TextEdit(1, KAR_TO_VOWEL.getValue(c).toString())
                waiting = c
                attached = false
                return TextEdit.insert(c.toString())
            }
            if (BanglaChars.isKar(c) || c == AU_LENGTH_MARK) {
                if (prev == BanglaChars.HASANTA) KAR_TO_VOWEL[c]?.let { return TextEdit(1, it.toString()) }
                if (prev == 'অ' && c == AA_KAR) return TextEdit(1, "আ")
                if (prev == E_KAR && c == AA_KAR) return TextEdit(1, O_KAR.toString())
                if (prev == E_KAR && c == AU_LENGTH_MARK) return TextEdit(1, AU_KAR.toString())
                if (prev == null || !canCarryKar(prev)) KAR_TO_VOWEL[c]?.let { return TextEdit.insert(it.toString()) }
                return TextEdit.insert(c.toString())
            }
            if (c == BanglaChars.HASANTA && prev == BanglaChars.HASANTA) {
                return TextEdit(1, "${BanglaChars.HASANTA}${BanglaChars.ZWNJ}")
            }
        }
        if (text == REPH && prev != null) {
            // After the letter, or after the letter's vowel signs: in front of the letter's cluster.
            var end = before.length
            while (end > 0 && isVowelSign(before[end - 1])) end--
            if (end > 0 && BanglaChars.isConsonant(before[end - 1])) {
                val start = clusterStart(before, end)
                return TextEdit(before.length - start, REPH + before.subSequence(start, before.length))
            }
        }
        return TextEdit.insert(phala(prev, text))
    }

    /** Where the consonant cluster C(্C)* that ends at [end] starts. */
    private fun clusterStart(before: CharSequence, end: Int): Int {
        var start = end - 1
        while (start >= 2 && before[start - 1] == BanglaChars.HASANTA && BanglaChars.isConsonant(before[start - 2])) start -= 2
        return start
    }

    /** র then ্য is র‍্য: the joiner keeps র whole (র‍্যাব), not the reph form র্য. */
    private fun phala(prev: Char?, text: String): String =
        if (prev == 'র' && text == YA_PHALA) BanglaChars.ZWJ + text else text

    private fun isVowelSign(c: Char): Boolean = BanglaChars.isKar(c) || c == AU_LENGTH_MARK

    private fun canCarryKar(prev: Char): Boolean = BanglaChars.isConsonant(prev) || prev == NUKTA || prev == BanglaChars.ZWJ

    companion object {
        const val REPH = "র্"
        private const val YA_PHALA = "্য"
        private const val NUKTA = '়'
        private const val AA_KAR = 'া'
        private const val E_KAR = 'ে'
        private const val O_KAR = 'ো'
        private const val AU_KAR = 'ৌ'
        private const val AU_LENGTH_MARK = 'ৗ'

        /** The vowel signs drawn before their letter, typed first in Bijoy. */
        private const val PRE_BASE = "িেৈ"

        private val KAR_TO_VOWEL: Map<Char, Char> = mapOf(
            'া' to 'আ', 'ি' to 'ই', 'ী' to 'ঈ', 'ু' to 'উ', 'ূ' to 'ঊ', 'ৃ' to 'ঋ',
            'ে' to 'এ', 'ৈ' to 'ঐ', 'ো' to 'ও', 'ৌ' to 'ঔ', 'ৗ' to 'ঔ',
        )

        /** What each key of a US keyboard types in Bijoy (shifted keys as their shifted character). */
        val KEYS: Map<Char, String> = buildMap {
            // Top row
            put('q', "ঙ"); put('Q', "ং")
            put('w', "য"); put('W', "য়")
            put('e', "ড"); put('E', "ঢ")
            put('r', "প"); put('R', "ফ")
            put('t', "ট"); put('T', "ঠ")
            put('y', "চ"); put('Y', "ছ")
            put('u', "জ"); put('U', "ঝ")
            put('i', "হ"); put('I', "ঞ")
            put('o', "গ"); put('O', "ঘ")
            put('p', "ড়"); put('P', "ঢ়")
            // Home row
            put('a', "ৃ"); put('A', "র্")
            put('s', "ু"); put('S', "ূ")
            put('d', "ি"); put('D', "ী")
            put('f', "া"); put('F', "অ")
            put('g', "্"); put('G', "।")
            put('h', "ব"); put('H', "ভ")
            put('j', "ক"); put('J', "খ")
            put('k', "ত"); put('K', "থ")
            put('l', "দ"); put('L', "ধ")
            // Bottom row
            put('z', "্র"); put('Z', "্য")
            put('x', "ও"); put('X', "ৗ")
            put('c', "ে"); put('C', "ৈ")
            put('v', "র"); put('V', "ল")
            put('b', "ন"); put('B', "ণ")
            put('n', "স"); put('N', "ষ")
            put('m', "ম"); put('M', "শ")
            // Others
            put('\\', "ৎ"); put('|', "ঃ")
            put('&', "ঁ"); put('$', "৳")
            for (d in 0..9) put('0' + d, ('০' + d).toString())
        }
    }
}
