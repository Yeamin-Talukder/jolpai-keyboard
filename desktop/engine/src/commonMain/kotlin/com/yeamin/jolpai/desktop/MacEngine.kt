package com.yeamin.jolpai.desktop

import com.yeamin.jolpai.bangla.BijoyComposer
import com.yeamin.jolpai.bangla.phonetic.AvroGrammar
import com.yeamin.jolpai.bangla.phonetic.PhoneticEngine
import com.yeamin.jolpai.platform.EngineResources
import com.yeamin.jolpai.suggest.AvroDictionarySearch
import com.yeamin.jolpai.suggest.AvroSuggester
import com.yeamin.jolpai.suggest.BanglaDictionary
import com.yeamin.jolpai.suggest.Language
import com.yeamin.jolpai.suggest.NextWordModel
import com.yeamin.jolpai.suggest.SuggestOptions
import com.yeamin.jolpai.suggest.Suggester
import com.yeamin.jolpai.suggest.UserHistory
import com.yeamin.jolpai.suggest.WordContext
import kotlin.concurrent.Volatile

/** Avro choices for a Roman word: [candidates] with the default at [selected]. */
class AvroResult(val candidates: List<String>, val selected: Int, val phonetic: String) {
    val selectedText: String get() = candidates.getOrElse(selected) { phonetic }
}

/** Replace the [deleteBefore] characters before the cursor with [insert]. */
class BanglaEdit(val deleteBefore: Int, val insert: String)

/**
 * Jolpai's Bangla typing for the desktop keyboards: Avro phonetic with dictionary words ranked
 * by the Bangla AI model, and the Bijoy layout. The same engines as the Android keyboard;
 * Bangla only (no English or Banglish models are loaded).
 *
 * [dataDirectory] holds the bundled data (`avro/`, `bn/`, `lm/`); [historyFile] is where the
 * words the user picks are remembered (null: nothing is saved).
 *
 * Call [load] once from a background thread. Everything else may be called from the main
 * thread at any time: until loading finishes Avro converts with its rules only.
 */
class MacEngine(dataDirectory: String, historyFile: String?) {

    init {
        EngineResources.directory = dataDirectory
    }

    private val store = historyFile?.let { FileHistoryStore(it) }
    private val history = UserHistory(store)

    @Volatile private var bangla: BanglaDictionary? = null
    @Volatile private var avroSearch: AvroSuggester? = null
    @Volatile private var model: NextWordModel? = null
    @Volatile private var loaded = false

    private val phonetic: PhoneticEngine by lazy { PhoneticEngine(AvroGrammar.load()) }

    private val suggester = Suggester(
        english = { null },
        bangla = { bangla },
        avro = { avroSearch },
        history = history,
        banglaModel = { model },
    )

    private val bijoyComposer = BijoyComposer()

    /** Rank Avro choices and next words with the Bangla AI model (a setting; on by default). */
    @Volatile var useModel: Boolean = true

    /** Learn picked and typed words (a setting; on by default). Off: nothing new is remembered. */
    @Volatile var learning: Boolean = true

    /** True once the dictionary and the AI model are loaded. */
    val isReady: Boolean get() = loaded

    /** Loads the learned words, the Bangla AI model and the dictionary. Blocking; runs once. */
    fun load() {
        if (loaded) return
        store?.let { runCatching { history.load(it.loadSnapshot()) } }
        model = NextWordModel.loadBangla()
        val b = BanglaDictionary.load()
        bangla = b
        avroSearch = AvroSuggester.load(phonetic, AvroDictionarySearch.load(b), b::frequency)
        loaded = true
    }

    // ------------------------------------------------------------------ Avro

    /**
     * The Bangla choices for the Roman word [term] (`ami` → আমি, …). [textBefore] is the text
     * before the word, so the AI model can rank the choices by the sentence.
     */
    fun avro(term: String, textBefore: String): AvroResult {
        if (term.isEmpty()) return AvroResult(emptyList(), 0, "")
        val found = suggester.avro(term, SuggestOptions(context = wordsBefore(textBefore), useModel = useModel))
        if (found != null && found.candidates.isNotEmpty()) {
            return AvroResult(found.candidates, found.selected.coerceIn(0, found.candidates.lastIndex), found.phonetic)
        }
        val converted = phonetic.convert(term)
        return AvroResult(if (converted == term) listOf(term) else listOf(converted, term), 0, converted)
    }

    /** The rule-based Avro conversion of [term], without the dictionary. */
    fun avroPhonetic(term: String): String = phonetic.convert(term)

    /**
     * The user typed [chosen] for the Roman word [term] after [textBefore]: it becomes the first
     * choice for [term] next time, and the word is learned for suggestions.
     */
    fun commitAvro(term: String, chosen: String, textBefore: String) {
        if (term.isEmpty() || chosen.isBlank() || !learning) return
        suggester.recordAvroSelection(term, chosen)
        learn(chosen, textBefore)
    }

    /** Bangla words that may come next after [textBefore], best first. */
    fun nextWords(textBefore: String, limit: Int): List<String> {
        val ctx = WordContext.bangla(textBefore)
        return suggester.nextWords(Language.BANGLA, ctx.previous, limit, SuggestOptions(context = wordsBefore(textBefore), useModel = useModel))
    }

    /** Forgets every word learned from typing. */
    fun forgetLearned() = history.clearLearned()

    // ------------------------------------------------------------------ Bijoy

    /**
     * What the Bijoy key [key] (as on a US keyboard, shift included) does when [textBefore] is
     * the text before the cursor; null when Bijoy has nothing on that key.
     */
    fun bijoy(textBefore: String, key: String): BanglaEdit? {
        val c = key.singleOrNull() ?: return null
        val edit = bijoyComposer.compose(textBefore, c) ?: return null
        return BanglaEdit(edit.deleteBefore, edit.insert)
    }

    /** What each Bijoy key types, by the key as on a US keyboard (`j` → ক, `J` → খ), for a layout chart. */
    fun bijoyKeys(): Map<String, String> = BijoyComposer.KEYS.mapKeys { it.key.toString() }

    /** Drops Bijoy's waiting vowel sign (the cursor moved or the field changed). */
    fun bijoyReset() = bijoyComposer.reset()

    /** Learns a word typed with Bijoy, when it is finished by a space or punctuation. */
    fun learnWord(word: String, textBefore: String) {
        if (word.any { it in 'ঀ'..'৿' }) learn(word, textBefore)
    }

    // ------------------------------------------------------------------

    private fun learn(word: String, textBefore: String) {
        if (!learning || word.none { it in 'ঀ'..'৿' }) return // Roman text kept as typed is not learned
        val ctx = WordContext.bangla(textBefore)
        val previous = ctx.previous
        val previous2 = if (previous != null && ctx.sentence.size >= 2 && ctx.sentence.last() == previous) ctx.sentence[ctx.sentence.size - 2] else null
        history.recordWord(Language.BANGLA, word, previous, previous2)
    }

    /** The words of the sentence before the cursor, oldest first (for the AI model). */
    private fun wordsBefore(textBefore: String): List<String> {
        val ctx = WordContext.bangla(textBefore)
        return if (ctx.current.isEmpty()) ctx.sentence else ctx.sentence + ctx.current
    }
}
