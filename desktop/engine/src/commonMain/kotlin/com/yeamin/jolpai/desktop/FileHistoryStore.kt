package com.yeamin.jolpai.desktop

import com.yeamin.jolpai.platform.appendToFile
import com.yeamin.jolpai.platform.readFileBytes
import com.yeamin.jolpai.platform.writeFile
import com.yeamin.jolpai.suggest.BanglaSpelling
import com.yeamin.jolpai.suggest.HistorySnapshot
import com.yeamin.jolpai.suggest.HistoryStore
import com.yeamin.jolpai.suggest.Language
import com.yeamin.jolpai.suggest.LearnedBigram
import com.yeamin.jolpai.suggest.LearnedTrigram
import com.yeamin.jolpai.suggest.LearnedWord
import com.yeamin.jolpai.suggest.PersonalWord

/**
 * Keeps what the keyboard learns in one plain text file (the Android keyboard uses a database).
 *
 * Every change is one line added to the end, so saving is instant; [loadSnapshot] reads the
 * lines back in order and, when the file has grown well past what it holds, rewrites it with
 * only the current entries. Lines are tab-separated:
 *
 * - `W lang word count lastUsed weight`, `B lang previous word count lastUsed weight`,
 *   `T lang previous2 previous word count lastUsed weight`: a learned word, pair or three words
 * - `S roman bangla` an Avro pick, `-S roman` one dropped
 * - `P lang word 1|0` a personal word added or removed
 * - `-W lang word`, `-B lang previous word`, `-T lang previous2 previous word`: forgotten
 * - `C`: everything learned was cleared (personal words stay)
 *
 * Nothing here leaves the computer.
 */
class FileHistoryStore(private val path: String) : HistoryStore {

    override fun saveWord(word: LearnedWord) =
        add("W", word.language.storageKey, word.word, word.count, word.lastUsed, word.weight)

    override fun saveBigram(bigram: LearnedBigram) =
        add("B", bigram.language.storageKey, bigram.previous, bigram.word, bigram.count, bigram.lastUsed, bigram.weight)

    override fun saveTrigram(trigram: LearnedTrigram) =
        add("T", trigram.language.storageKey, trigram.previous2, trigram.previous, trigram.word, trigram.count, trigram.lastUsed, trigram.weight)

    override fun saveSelection(roman: String, bangla: String) = add("S", roman, bangla)

    override fun deleteSelection(roman: String) = add("-S", roman)

    override fun savePersonal(word: PersonalWord, present: Boolean) =
        add("P", word.language.storageKey, word.word, if (present) 1 else 0)

    override fun deleteLearned(language: Language, word: String) = add("-W", language.storageKey, word)

    override fun deleteBigram(language: Language, previous: String, word: String) =
        add("-B", language.storageKey, previous, word)

    override fun deleteTrigram(language: Language, previous2: String, previous: String, word: String) =
        add("-T", language.storageKey, previous2, previous, word)

    override fun clearLearned() = add("C")

    /** Everything saved so far. Compacts the file when it holds many outdated lines. */
    fun loadSnapshot(): HistorySnapshot {
        val text = readFileBytes(path)?.decodeToString() ?: return HistorySnapshot()
        val words = LinkedHashMap<String, LearnedWord>()
        val bigrams = LinkedHashMap<String, LearnedBigram>()
        val trigrams = LinkedHashMap<String, LearnedTrigram>()
        val selections = LinkedHashMap<String, String>()
        val personal = LinkedHashMap<String, PersonalWord>()
        var lines = 0
        for (line in text.lineSequence()) {
            if (line.isEmpty()) continue
            lines++
            val f = line.split('\t')
            runCatching {
                when (f[0]) {
                    "W" -> lang(f[1])?.let { l -> words[id(l, f[2])] = LearnedWord(l, f[2], f[3].toInt(), f[4].toLong(), f[5].toFloat()) }
                    "B" -> lang(f[1])?.let { l -> bigrams[id(l, f[2], f[3])] = LearnedBigram(l, f[2], f[3], f[4].toInt(), f[5].toLong(), f[6].toFloat()) }
                    "T" -> lang(f[1])?.let { l -> trigrams[id(l, f[2], f[3], f[4])] = LearnedTrigram(l, f[2], f[3], f[4], f[5].toInt(), f[6].toLong(), f[7].toFloat()) }
                    "S" -> selections[f[1]] = f[2]
                    "-S" -> selections.remove(f[1])
                    "P" -> lang(f[1])?.let { l -> if (f[3] == "1") personal[id(l, f[2])] = PersonalWord(l, f[2]) else personal.remove(id(l, f[2])) }
                    "-W" -> lang(f[1])?.let { l -> forget(l, f[2], words, bigrams, trigrams) }
                    "-B" -> lang(f[1])?.let { l -> bigrams.remove(id(l, f[2], f[3])) }
                    "-T" -> lang(f[1])?.let { l -> trigrams.remove(id(l, f[2], f[3], f[4])) }
                    "C" -> { words.clear(); bigrams.clear(); trigrams.clear(); selections.clear() }
                }
            } // a damaged line is skipped
        }
        val snapshot = HistorySnapshot(words.values.toList(), bigrams.values.toList(), trigrams.values.toList(), selections, personal.values.toList())
        val held = words.size + bigrams.size + trigrams.size + selections.size + personal.size
        if (lines > 2 * held + COMPACT_SLACK) compact(snapshot)
        return snapshot
    }

    /** Rewrites the file with only [snapshot]'s entries. */
    private fun compact(snapshot: HistorySnapshot) {
        val out = StringBuilder()
        snapshot.words.forEach { line(out, "W", it.language.storageKey, it.word, it.count, it.lastUsed, it.weight) }
        snapshot.bigrams.forEach { line(out, "B", it.language.storageKey, it.previous, it.word, it.count, it.lastUsed, it.weight) }
        snapshot.trigrams.forEach { line(out, "T", it.language.storageKey, it.previous2, it.previous, it.word, it.count, it.lastUsed, it.weight) }
        snapshot.selections.forEach { (roman, bangla) -> line(out, "S", roman, bangla) }
        snapshot.personal.forEach { line(out, "P", it.language.storageKey, it.word, 1) }
        writeFile(path, out.toString())
    }

    private fun add(vararg fields: Any) {
        val out = StringBuilder()
        if (line(out, *fields)) appendToFile(path, out.toString())
    }

    /** Appends one line; false (and nothing added) if a field holds a tab or line break. */
    private fun line(out: StringBuilder, vararg fields: Any): Boolean {
        val texts = fields.map { it.toString() }
        if (texts.any { t -> t.any { it == '\t' || it == '\n' || it == '\r' } }) return false
        texts.joinTo(out, "\t")
        out.append('\n')
        return true
    }

    private fun lang(key: String): Language? = Language.fromStorageKey(key)

    /** The same word in any case or Bangla spelling variant counts as one (as in UserHistory). */
    private fun key(word: String) = BanglaSpelling.normalize(word.lowercase())

    private fun id(l: Language, vararg words: String) = l.storageKey + "\t" + words.joinToString("\t") { key(it) }

    /** A forgotten word goes from the words, and from every pair and three-word sequence it ends. */
    private fun forget(
        l: Language,
        word: String,
        words: MutableMap<String, LearnedWord>,
        bigrams: MutableMap<String, LearnedBigram>,
        trigrams: MutableMap<String, LearnedTrigram>,
    ) {
        val k = key(word)
        words.remove(id(l, word))
        bigrams.values.removeAll { it.language == l && key(it.word) == k }
        trigrams.values.removeAll { it.language == l && key(it.word) == k }
    }

    companion object {
        /** Outdated lines tolerated before the file is rewritten. */
        private const val COMPACT_SLACK = 2000
    }
}
