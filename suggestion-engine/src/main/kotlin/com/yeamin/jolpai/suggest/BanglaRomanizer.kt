package com.yeamin.jolpai.suggest

/**
 * The ways people write a Bangla word in English letters (ভালো → valo, bhalo), so a word can be
 * swiped on the Avro keyboard without its spelling being in the Banglish list.
 *
 * Swiping can't tell capital from small letters or one letter from the same one doubled, so
 * neither is told apart here (ট and ত are both t). The sounds people spell in more than one way
 * (ভ v/bh, শ sh/s, চ ch/c, য j/z …) each take one spelling throughout a word; the vowel after a
 * consonant that Bangla doesn't write is given as o, left out where speech drops it (আমরা →
 * amra), and may close the word (বড় → boro).
 */
internal object BanglaRomanizer {
    private const val HASANTA = '\u09CD'

    private val CONSONANTS = mapOf(
        'ক' to "k", 'খ' to "kh", 'গ' to "g", 'ঘ' to "gh", 'ঙ' to "ng", 'ছ' to "ch", 'জ' to "j", 'ঝ' to "jh", 'ঞ' to "n",
        'ট' to "t", 'ঠ' to "th", 'ড' to "d", 'ঢ' to "dh", 'ণ' to "n", 'ত' to "t", 'থ' to "th", 'দ' to "d", 'ধ' to "dh", 'ন' to "n",
        'প' to "p", 'ব' to "b", 'ম' to "m", 'র' to "r", 'ল' to "l", 'স' to "s", 'হ' to "h",
        '\u09DC' to "r", '\u09DD' to "r", '\u09DF' to "y", 'ৎ' to "t",
        'চ' to "ch", 'ফ' to "f", 'ভ' to "v", 'য' to "j", 'শ' to "sh", 'ষ' to "sh",
    )
    private val VOWELS = mapOf(
        'অ' to "o", 'আ' to "a", 'ই' to "i", 'ঈ' to "i", 'উ' to "u", 'ঊ' to "u", 'ঋ' to "ri", 'এ' to "e", 'ঐ' to "oi", 'ও' to "o", 'ঔ' to "ou",
    )
    private val SIGNS = mapOf(
        '\u09BE' to "a", '\u09BF' to "i", '\u09C0' to "i", '\u09C1' to "u", '\u09C2' to "u", '\u09C3' to "ri",
        '\u09C7' to "e", '\u09C8' to "oi", '\u09CB' to "o", '\u09CC' to "ou",
    )

    /** One thing people write differently: which words it matters to is found by trying it. */
    private enum class Way { BH, SH, S, C, PH, Z, DROP_O, FINAL_O, NO_YA, E_YA, W, WA, OWA, NO_Y, CHH_S }

    /** Up to [limit] spellings of [word] in a–z, the most regular first; empty if it has other characters. */
    fun spellings(word: String, limit: Int = 20): List<String> {
        val w = BanglaNextWords.normalize(word)
        val plain = write(w, emptySet()) ?: return emptyList()
        val out = LinkedHashSet<String>()
        out += plain
        val matters = Way.entries.filter { write(w, setOf(it)) != plain }
        // One change, then two together, then three: the fewer, the likelier.
        val sets = ArrayList<Set<Way>>()
        matters.forEach { sets += setOf(it) }
        for (i in matters.indices) for (j in i + 1 until matters.size) sets += setOf(matters[i], matters[j])
        for (i in matters.indices) for (j in i + 1 until matters.size) for (k in j + 1 until matters.size) sets += setOf(matters[i], matters[j], matters[k])
        for (s in sets) {
            if (out.size >= limit) break
            write(w, s)?.let { out += it }
        }
        return out.toList()
    }

    private fun write(w: String, ways: Set<Way>): String? {
        val out = StringBuilder(w.length * 2)
        var vowelBefore = false // a vowel has been written since the last break
        var i = 0
        while (i < w.length) {
            val c = w[i]
            val next = w.getOrNull(i + 1)
            val joined = i > 0 && w[i - 1] == HASANTA
            val vowel = VOWELS[c]
            when {
                vowel != null -> {
                    // খাওয়া: khaoya, khawa or khaowa.
                    if (c == 'ও' && next == '\u09DF' && (Way.WA in ways || Way.OWA in ways)) {
                        out.append(if (Way.WA in ways) "w" else "ow")
                        i++ // the য়; its vowel sign follows
                    } else {
                        out.append(vowel)
                    }
                    vowelBefore = true
                }
                SIGNS[c] != null -> {
                    val yaPhala = i >= 2 && w[i - 1] == 'য' && w[i - 2] == HASANTA
                    out.append(if (c == '\u09BE' && yaPhala && Way.E_YA in ways) "e" else SIGNS.getValue(c))
                    vowelBefore = true
                }
                c == HASANTA -> Unit
                c == 'ং' -> out.append("ng")
                c == 'ঃ' || c == 'ঁ' -> Unit
                else -> {
                    val plain = CONSONANTS[c] ?: return null
                    val afterVowelSound = out.isNotEmpty() && out.last() in "ie"
                    out.append(
                        when {
                            c == 'য' && joined -> if (Way.NO_YA in ways || Way.E_YA in ways) "" else "y"
                            c == 'ব' && joined && w.getOrNull(i - 2)?.let { it != 'ম' && it != 'র' && it != 'ব' && it != 'দ' } == true -> if (Way.W in ways) "w" else ""
                            c == 'ষ' && joined && w.getOrNull(i - 2) == 'ক' -> "h" // ক্ষ: kh
                            c == 'ঞ' && joined && w.getOrNull(i - 2) == 'জ' -> "" // জ্ঞ: g (below)
                            c == 'জ' && next == HASANTA && w.getOrNull(i + 2) == 'ঞ' -> "g"
                            c == 'ঙ' && next == HASANTA && w.getOrNull(i + 2) != 'গ' -> "n" // অঙ্ক: onko
                            c == 'ঙ' && next == HASANTA -> "n"
                            c == 'ভ' && Way.BH in ways -> "bh"
                            (c == 'শ' || c == 'ষ') && Way.S in ways -> "s"
                            c == 'স' && Way.SH in ways -> "sh"
                            c == 'চ' && Way.C in ways -> "c"
                            c == 'ছ' && Way.CHH_S in ways -> "s"
                            c == 'ফ' && Way.PH in ways -> "ph"
                            c == 'য' && Way.Z in ways -> "z"
                            c == '\u09DF' && Way.NO_Y in ways && afterVowelSound && next != null -> ""
                            else -> plain
                        },
                    )
                    // The vowel that isn't written.
                    if (next != HASANTA && next?.let { it in SIGNS } != true && c != 'ৎ') {
                        val following = w.getOrNull(i + 1)
                        val last = following == null
                        val beforeSyllable = following in CONSONANTS && w.getOrNull(i + 2)?.let { it in SIGNS } == true
                        when {
                            following == 'ং' || following == 'ঃ' || following == 'ঁ' -> out.append('o')
                            last -> if ((joined && c != '\u09DF') || Way.FINAL_O in ways) out.append('o')
                            c == '\u09DF' && vowelBefore && beforeSyllable -> Unit
                            vowelBefore && beforeSyllable && !joined && Way.DROP_O in ways -> Unit
                            else -> { out.append('o'); vowelBefore = true }
                        }
                    }
                }
            }
            i++
        }
        return out.toString()
    }
}
