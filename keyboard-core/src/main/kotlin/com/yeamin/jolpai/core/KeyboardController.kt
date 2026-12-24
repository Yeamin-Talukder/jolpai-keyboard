package com.yeamin.jolpai.core

import com.yeamin.jolpai.bangla.phonetic.AvroGrammar
import com.yeamin.jolpai.bangla.phonetic.PhoneticEngine
import com.yeamin.jolpai.core.editor.TextEditor
import com.yeamin.jolpai.core.editor.UndoHistory
import com.yeamin.jolpai.core.field.FieldInfo
import com.yeamin.jolpai.core.field.FieldKind
import com.yeamin.jolpai.core.field.SuggestionPolicy
import com.yeamin.jolpai.core.input.AvroProcessor
import com.yeamin.jolpai.core.input.Composition
import com.yeamin.jolpai.core.input.EnglishProcessor
import com.yeamin.jolpai.core.input.InputProcessor
import com.yeamin.jolpai.core.input.NationalProcessor
import com.yeamin.jolpai.core.layout.LayoutFactory
import com.yeamin.jolpai.core.model.KeyAction
import com.yeamin.jolpai.core.model.HostCommand
import com.yeamin.jolpai.core.model.KeyboardLayout
import com.yeamin.jolpai.core.model.KeyboardPage
import com.yeamin.jolpai.core.model.LayoutId
import com.yeamin.jolpai.core.model.OpenTarget
import com.yeamin.jolpai.core.model.ShiftState
import com.yeamin.jolpai.core.settings.DEFAULT_LONG_PRESS_MS
import com.yeamin.jolpai.core.settings.KeyboardSettings
import com.yeamin.jolpai.suggest.NextChars
import com.yeamin.jolpai.core.gesture.BuiltIns
import com.yeamin.jolpai.core.gesture.EmojiTab
import com.yeamin.jolpai.core.gesture.EnterHold
import com.yeamin.jolpai.core.gesture.SlideSelection
import com.yeamin.jolpai.core.gesture.GestureDispatcher
import com.yeamin.jolpai.suggest.TypingScript
import com.yeamin.jolpai.suggest.WordContext
import com.yeamin.jolpai.core.editor.EditorCommand
import com.yeamin.jolpai.core.editor.InMemoryEditor
import com.yeamin.jolpai.core.model.ToolbarItem
import com.yeamin.jolpai.core.settings.VoiceLanguage
import com.yeamin.jolpai.core.model.DateTimeKind
import com.yeamin.jolpai.core.model.EditCommand
import com.yeamin.jolpai.core.model.Panel
import com.yeamin.jolpai.core.tools.AmountWords
import com.yeamin.jolpai.core.tools.TextEntities
import com.yeamin.jolpai.core.tools.TextFinder
import com.yeamin.jolpai.core.tools.Calculator
import com.yeamin.jolpai.core.tools.TextUnits
import java.text.DateFormat
import java.util.Date
import java.util.Locale
import com.yeamin.jolpai.suggest.AvroCandidates
import com.yeamin.jolpai.suggest.Language
import com.yeamin.jolpai.suggest.SuggestOptions
import com.yeamin.jolpai.suggest.Suggester
import com.yeamin.jolpai.suggest.WordSuggestions
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

/**
 * The translate box: what has been typed ([source]), the direction, and its translation once the
 * service has one for exactly this text (null while translating, or when it failed).
 */
/** The phone's clipboard, as the keyboard's own boxes need it (supplied by the keyboard service). */
interface BoxClipboard {
    fun copy(text: String)

    /** The clipboard's text, or null when it holds none. */
    fun paste(): String?
}

data class TranslateUi(
    val source: String,
    val toBangla: Boolean,
    val translation: String?,
    /**
     * Spelling and grammar suggestions for the finished words of [source] (as in the Check card),
     * shown as chips under the box; nothing is changed until the user taps one.
     */
    val issues: List<com.yeamin.jolpai.suggest.TextIssue> = emptyList(),
)

/**
 * The Check card: the [issues] found in the text field (in text order). [stale]: the text has
 * changed since it was checked (the card offers to check again). [fixed]: how many suggestions
 * were applied since the card opened. [empty]: there was no text to check.
 */
data class CheckUi(
    val issues: List<com.yeamin.jolpai.suggest.TextIssue>,
    val stale: Boolean,
    val fixed: Int,
    val empty: Boolean,
    /** The text that was checked (for the optional on-device AI proofreading). */
    val text: String = "",
)

/**
 * Find and replace: what is in the two boxes ([inReplacement]: the keys type into the second),
 * how many places were found, and the number of the one selected in the app (0: none).
 */
data class FindUi(
    val find: String,
    val replacement: String,
    val inReplacement: Boolean,
    val count: Int,
    val current: Int,
    val wholeWords: Boolean,
    /** How many places the last replace changed (0: nothing to report), and whether it can be undone. */
    val replaced: Int = 0,
    val canUndo: Boolean = false,
    /** False when the app doesn't say where the cursor is, so its text can't be changed safely. */
    val available: Boolean = true,
)

/** One entry in the suggestion strip; [longPress] is what holding it does, if anything. */
data class StripItem(val label: String, val action: KeyAction, val emphasized: Boolean = false, val longPress: KeyAction? = null)

/** Everything the keyboard view needs to draw. */
data class KeyboardUiState(
    val layout: KeyboardLayout,
    val layoutId: LayoutId,
    val page: KeyboardPage,
    val shift: ShiftState,
    val field: FieldInfo,
    /** The Avro word being typed, if any. */
    val composition: Composition? = null,
    /** The suggestion strip; empty when there is nothing to suggest (or suggestions are off). */
    val strip: List<StripItem> = emptyList(),
    /** A panel shown in place of the keys. */
    val panel: Panel = Panel.NONE,
    /** Editing panel: cursor moves currently extend the selection. */
    val selecting: Boolean = false,
    /** Space-bar and backspace swipe gestures are on. */
    val cursorSwipe: Boolean = true,
    /** Ridmik look: sliding along the space bar changes the language instead of moving the cursor. */
    val spaceLanguageSwipe: Boolean = false,
    /** The layouts the user switches between, in order (for the language button's picker). */
    val enabledLayouts: List<LayoutId> = emptyList(),
    /** The layout used before the current one, to jump back to it; null until the first switch. */
    val lastLayout: LayoutId? = null,
    /** Holding space for trackpad mode, moving up or down moves between lines. */
    val trackpadVertical: Boolean = true,
    /** How long a key is held before its long-press characters appear, in ms. */
    val longPressMs: Long = DEFAULT_LONG_PRESS_MS.toLong(),
    /** Long-press Enter gestures (emoji, slide to select), or null when off, in password fields and while typing into a box. */
    val enterHold: EnterHold? = null,
    /** Custom gesture shortcuts, or null when off (and in password fields). */
    val gestures: GestureDispatcher? = null,
    /** The emoji tab to open on (from a GIF/sticker shortcut), or null. */
    val emojiTab: EmojiTab? = null,
    /** Next-letter probabilities for predictive touch targets, or null (off, or not ready). */
    val nextChars: NextChars? = null,
    /** Swipe typing is possible here: sliding over letters types a word. */
    val glide: Boolean = false,
    /** Learn this user's touch offsets now (setting on, not a private field). */
    val touchCalibration: Boolean = false,
    /** While non-null, the keys type into this panel's search box ([searchQuery]). */
    val search: Panel? = null,
    /** While non-null, the keys type into the translate box above the toolbar. */
    val translate: TranslateUi? = null,
    /** While non-null, the Check card (spelling, punctuation, grammar) is open above the toolbar. */
    val check: CheckUi? = null,
    /** While non-null, find and replace is open above the toolbar and the keys type into it. */
    val find: FindUi? = null,
    val searchQuery: String = "",
    /** The last search for the panel being shown ("" for none). */
    val panelQuery: String = "",
    val toolbar: List<ToolbarItem> = ToolbarItem.DEFAULT,
    /** Emoji and clipboard open above the keyboard (true) or in place of the keys. */
    val panelsAbove: Boolean = true,
    /** BCP-47 tag voice typing should listen for, e.g. "bn-BD". */
    val voiceLanguageTag: String = "en-US",
    val emojiSkinTone: Int = 0,
    /** Styled typing (𝐁𝐨𝐥𝐝, 𝐼𝑡𝑎𝑙𝑖𝑐 …) turned on from the editing panel, or null. */
    val textStyle: com.yeamin.jolpai.core.tools.TextStyle? = null,
)

/**
 * Runs suggestion work. The service runs it on a background thread and delivers the result
 * on the main thread; tests run it immediately.
 */
/** Runs work off the main thread (or inline in tests) and delivers the result on the main thread. */
interface BackgroundWork {
    fun <T> run(work: () -> T, deliver: (T) -> Unit)

    companion object {
        val IMMEDIATE = object : BackgroundWork {
            override fun <T> run(work: () -> T, deliver: (T) -> Unit) = deliver(work())
        }
    }
}

fun interface SuggestionRunner {
    fun run(work: () -> WordSuggestions, deliver: (WordSuggestions) -> Unit)

    companion object {
        val IMMEDIATE = SuggestionRunner { work, deliver -> deliver(work()) }
    }
}

/**
 * The keyboard's state machine: active layout, page, shift state, which processor receives
 * key presses, and the suggestion strip. Pure Kotlin on top of [TextEditor], so it is
 * unit-tested on the PC.
 *
 * All calls happen on the main thread; text is committed synchronously in [onKey].
 * Suggestions for English and National are computed through [runner] (in the background on a
 * phone); Avro candidates are computed inline because they decide the text shown while typing.
 *
 * @param suggester null disables suggestions, autocorrect and learning entirely.
 * @param avroEngine loaded lazily; call [preloadAvro] from a background thread to keep the
 *   first Avro key press fast.
 * @param snippetFor the snippet text for a shortcut the user defined, or null.
 * @param wallClock the time of day, for date/time insertion ([clock] is a monotonic clock).
 */
class KeyboardController(
    private val appEditor: TextEditor,
    private val clock: () -> Long,
    private val suggester: Suggester? = null,
    private val runner: SuggestionRunner = SuggestionRunner.IMMEDIATE,
    private val avroEngine: Lazy<PhoneticEngine> = lazy { PhoneticEngine(AvroGrammar.load()) },
    private val snippetFor: (String) -> String? = { null },
    private val wallClock: () -> Long = System::currentTimeMillis,
    /** Emoji to suggest for a typed word (already filtered to ones the device can draw). */
    private val emojiFor: (String) -> List<String> = { emptyList() },
    /** Emoji matching a search query, for searching from the emoji panel. */
    private val emojiSearch: (String) -> List<String> = { emptyList() },
    /** Emoji that fit a sentence's words (oldest first), by meaning; called in the background. */
    private val emojiPredict: (List<String>) -> List<String> = { emptyList() },
    /** Emoji for Bangla and Banglish words in a sentence (oldest first), from a built-in list. */
    private val emojiHint: (List<String>) -> List<String> = { emptyList() },
    /** Emoji by meaning for a Bangla or Banglish sentence (oldest word first), from the Bangla model. */
    private val emojiMeaning: (List<String>) -> List<String> = { emptyList() },
    /** Where next-letter predictions for predictive touch are computed. */
    private val touchRunner: BackgroundWork = BackgroundWork.IMMEDIATE,
    /** Where the check card's next-word-model pass runs (word choice, spelling by context). */
    private val checkRunner: BackgroundWork = BackgroundWork.IMMEDIATE,
) {
    /** Called when the user explicitly picks a layout, so it can be saved as the last-used one. */
    var onLayoutChosen: ((LayoutId) -> Unit)? = null

    /** The layout now used in an app (its package name) changed, to be saved. */
    var onAppLayoutChosen: ((app: String, layout: LayoutId) -> Unit)? = null

    /** Called when an emoji is inserted, so it can be added to the recents. */
    var onEmojiUsed: ((String) -> Unit)? = null

    /**
     * The phone's clipboard, for cut / copy / paste inside the keyboard's own boxes (translate,
     * search): those boxes aren't app text fields, so the app can't do it for them.
     */
    var boxClipboard: BoxClipboard? = null

    /** Typing statistics (counts only), or null. Never told about password, private or box typing. */
    var stats: com.yeamin.jolpai.core.stats.TypingEvents? = null

    private val countStats: Boolean get() = stats != null && !typingInBox && !editorField.isSensitive

    /** Typing speed: bursts of key presses, reported to [stats] when each ends. */
    private val speed = com.yeamin.jolpai.core.stats.SpeedMeter { typed, deleted, millis -> stats?.typingBurst(typed, deleted, millis) }

    // ------------------------------------------------------------------ search mode

    /** The search box of a panel; the keys type here while [searchPanel] is set. */
    private val searchBuffer = InMemoryEditor()
    private var searchPanel: Panel? = null
    private val panelQueries = HashMap<Panel, String>()

    // ------------------------------------------------------------------ translate mode

    /** The translate box; the keys type here while [translating]. */
    private val translateBuffer = InMemoryEditor()
    private var translating = false
    private var translateToBangla = true
    private var layoutBeforeTranslate: LayoutId? = null

    /** The latest translation and the text it belongs to (set by the service, which translates). */
    private var translatedSource: String? = null
    private var translatedText: String? = null

    // ------------------------------------------------------------------ find and replace

    private var finding = false
    private val findBuffer = InMemoryEditor()
    private val replaceBuffer = InMemoryEditor()
    private var inReplacement = false
    private var wholeWords = false

    /** The app's text as last read, where it starts (absolute position), and the places found in it. */
    private var findText = ""
    private var findBase = 0
    private var findPlaces: List<IntRange> = emptyList()
    private var findCurrent = -1
    private var findAvailable = true

    /** The last replacement, to take back while the text is still as it left it. */
    private class Replaced(val textAfter: String, val base: Int, val places: List<IntRange>, val originals: List<String>)
    private var lastReplaced: Replaced? = null

    // ------------------------------------------------------------------ check mode

    private var checking = false
    private var checkIssues: List<com.yeamin.jolpai.suggest.TextIssue> = emptyList()
    private var checkStale = false
    private var checkFixed = 0
    private var checkEmpty = false
    private val checkIgnored = HashSet<String>()

    /** Where the checked text starts in the field (absolute position), and the text itself. */
    private var checkBase = 0
    private var checkText = ""

    /** Typing goes into one of the keyboard's own boxes, not the app. */
    private val typingInBox: Boolean get() = searchPanel != null || translating || finding

    /** Where key presses go: the app's text field, a panel's search box, or the translate box. */
    private val editor: TextEditor
        get() = when {
            searchPanel != null -> searchBuffer
            translating -> translateBuffer
            finding -> if (inReplacement) replaceBuffer else findBuffer
            else -> appEditor
        }

    /**
     * The service reports a translation of [source] (null when it failed); it is shown, and
     * Enter inserts it, only while the box still holds that same text.
     */
    fun setTranslation(source: String, text: String?) {
        if (!translating) return
        translatedSource = source
        translatedText = text
        publish()
    }

    /** Voice typing is showing words that aren't final yet. */
    private var voiceComposing = false

    private var settings = KeyboardSettings()
    private var settingsLoaded = false
    private var editorField = FieldInfo.DEFAULT
    private var layouts = layoutFactory(settings)

    /** The layout the user chose. */
    private var userLayout = LayoutId.ENGLISH

    /** The app being typed in (null: unknown), and the layout last used in each app. */
    private var currentApp: String? = null
    private val appLayouts = HashMap<String, LayoutId>()

    /** The layout the user was on before the current one (for double-tap on the language button). */
    private var lastLayout: LayoutId? = null

    /** The layout shown now; differs from [userLayout] in email/URL/password fields. */
    private var activeLayout = LayoutId.ENGLISH
    private var page = KeyboardPage.LETTERS
    private var shift = ShiftState.OFF
    private var shiftIsAutomatic = false
    private var lastShiftTap = Long.MIN_VALUE

    // ------------------------------------------------------------------ suggestion state

    private var wordContext = WordContext.EMPTY
    private var wordSuggestions = WordSuggestions.EMPTY
    private var nextWords: List<String> = emptyList()
    /** Emoji that fit the sentence, shown after a space with the next words. */
    private var nextEmoji: List<String> = emptyList()
    /** A phrase the model is sure of, offered after the next words. */
    private var nextPhrase: String? = null
    /** Moves on when the field changes or suggestions go off, so a late result is dropped. */
    private var suggestionGeneration = 0

    /** The last space autocorrected [original] to [replacement]; Backspace right now undoes it. */
    private data class AutoCorrection(val original: String, val replacement: String)
    private var undoableCorrection: AutoCorrection? = null

    /** Undo and redo of Jolpai's own edits in this field (see [UndoHistory]). */
    private val history = UndoHistory()

    /** Whether the last Undo/Redo was done by Jolpai itself (false: it was passed to the app). */
    var lastUndoHandled: Boolean = false
        private set

    /** A word the user un-corrected; it is not autocorrected again while being typed. */
    private var rejectedWord: String? = null

    /** An unknown word the user just chose as typed: offer to add it to the dictionary. */
    private var offerToAdd: Pair<String, Language>? = null

    /** Text just copied, offered for pasting until it is used, hidden or too old. */
    private class Copied(val text: String, val id: Long, val until: Long) {
        /** The useful parts of a longer text; none when the text is just that part. */
        val pieces: List<TextEntities.Entity> = TextEntities.find(text, limit = 3).filter { it.text != text.trim() }
    }
    private var copied: Copied? = null
    /** The last copy that was pasted or hidden, so it isn't offered again. */
    private var usedCopy: Long? = null

    /** A suggested word the user held down: the strip asks whether to remove it. */
    private var removeOffer: Pair<String, Language>? = null

    /** The word just swiped and the other words the swipe may have meant, until something else is typed. */
    private class Glided(val word: String, val others: List<String>)
    private var glided: Glided? = null

    /** A calculation typed before the cursor ("12*3="), offered in the strip. */
    private var calculation: Calculator.Result? = null

    /** An amount typed before the cursor ("15000 tk"), offered in words and with commas. */
    private var amounts: List<AmountWords.Offer> = emptyList()

    /** A snippet shortcut typed before the cursor, offered in the strip and expanded by space. */
    private var pendingSnippet: String? = null

    // ------------------------------------------------------------------ panels and editing

    private var panel = Panel.NONE
    private var selecting = false

    /** Styled typing from the editing panel: typed English letters come out in this style. */
    private var textStyle: com.yeamin.jolpai.core.tools.TextStyle? = null

    private val processors: Map<LayoutId, InputProcessor> = mapOf(
        LayoutId.ENGLISH to EnglishProcessor { settings.doubleSpacePeriod },
        LayoutId.AVRO to AvroProcessor(
            engine = { avroEngine.value },
            doubleSpaceEnabled = { settings.doubleSpacePeriod },
            candidatesFor = { term -> avroCandidates(term) },
        ),
        LayoutId.NATIONAL to NationalProcessor({ settings.doubleSpacePeriod }, { settings.banglaAutoVowels }),
        // Probhat types in the same logical order as the National layout, so it shares its composer.
        LayoutId.PROBHAT to NationalProcessor({ settings.doubleSpacePeriod }, { settings.banglaAutoVowels }),
    )

    private val processor: InputProcessor get() = processors.getValue(activeLayout)

    /** What the focused app field allows; see [SuggestionPolicy]. */
    private val policy: SuggestionPolicy get() = SuggestionPolicy.of(editorField)

    private fun avroCandidates(term: String): AvroCandidates? {
        if (!suggestionsEnabled) return null
        // With the Bangla model, the words before this one rank the candidates.
        val found = if (settings.smartPredictions && settings.banglaModel) {
            suggester?.avro(term, SuggestOptions(context = banglaContextBefore().sentence, useModel = true))
        } else {
            suggester?.avro(term)
        } ?: return null
        if (typingInBox || policy.dictionaryDefault) return found
        // The field asked for no suggestions: the plain phonetic spelling goes in, and the
        // dictionary words are only offered.
        val asTyped = found.phonetic
        return found.copy(candidates = listOf(asTyped) + found.candidates.filter { it != asTyped }, selected = 0)
    }

    private val _state = MutableStateFlow(buildState())
    val state: StateFlow<KeyboardUiState> = _state.asStateFlow()

    /** Loads the Avro rules. Safe to call from any thread. */
    fun preloadAvro() {
        avroEngine.value
    }

    fun updateSettings(newSettings: KeyboardSettings) {
        val first = !settingsLoaded
        val layoutsChanged = newSettings.enabledLayouts != settings.enabledLayouts || newSettings.numberRow != settings.numberRow ||
            newSettings.keyLook != settings.keyLook
        settings = newSettings
        settingsLoaded = true
        if (layoutsChanged) layouts = layoutFactory(newSettings)
        // After the first load this class knows best: a saved copy may be a switch behind.
        if (!newSettings.layoutPerApp) appLayouts.clear() else if (first) newSettings.appLayouts.forEach { (app, id) -> appLayouts.putIfAbsent(app, id) }
        if (first || userLayout !in newSettings.enabledLayouts) {
            userLayout = layoutForApp() ?: newSettings.startLayout
        }
        if (first || activeLayout !in newSettings.enabledLayouts) {
            processor.finishComposing(editor)
            activeLayout = layoutForField(editorField)
        }
        updateAutoShift()
        refreshSuggestions(force = true)
        publish()
    }

    fun onStartInput(newField: FieldInfo, restarting: Boolean, app: String? = null) {
        // Compose apps (Jolpai's own settings too) and WebViews host every text field in one
        // view, so moving from a text field to a number or phone field arrives as a *restart*
        // on that view. A different kind of field is a new field: it gets its own page (the
        // number pad) and layout, as if it had started fresh.
        val newFieldStarted = !restarting || newField.kind != editorField.kind || newField.isPassword != editorField.isPassword
        editorField = newField
        currentApp = app
        recase = null
        glided = null
        suggestionGeneration++
        if (newFieldStarted) {
            speed.flush()
            textStyle = null // styled typing is for the field it was turned on in
            // A panel's search box left open would keep the keys, and the strip, to itself.
            endSearch(keepQuery = false)
            voiceComposing = false
            endTranslate()
            endCheck()
            endFind()
            selectedEntity = null
            processors.values.forEach { it.reset() }
            if (settingsLoaded && !settings.rememberLastLayout) userLayout = settings.startLayout
            layoutForApp()?.let { userLayout = it }
            activeLayout = layoutForField(newField)
            page = when (newField.kind) {
                FieldKind.NUMBER, FieldKind.DATETIME -> KeyboardPage.NUMBER
                FieldKind.PHONE -> KeyboardPage.PHONE
                else -> KeyboardPage.LETTERS
            }
            shift = ShiftState.OFF
            shiftIsAutomatic = false
            panel = Panel.NONE
            selecting = false
            endSelectSlide()
            history.clear() // undo steps belong to the field they were made in
        } else {
            dropLostComposition()
        }
        undoableCorrection = null
        rejectedWord = null
        offerToAdd = null
        removeOffer = null
        updateAutoShift()
        refreshSuggestions(force = true)
        publish()
    }

    /**
     * A restart can mean the app rewrote its text (a chat box emptied on Send). A word the app no
     * longer holds before the cursor must not carry on into the next one.
     */
    private fun dropLostComposition() {
        val composition = processor.composition ?: return
        if (editor.textBeforeCursor(composition.bangla.length).toString() == composition.bangla) return
        processor.onCursorMoved(editor)
    }

    fun onFinishInput() {
        speed.flush()
        suggestionGeneration++
        processor.finishComposing(editor)
        processors.values.forEach { it.reset() }
        wordContext = WordContext.EMPTY
        wordSuggestions = WordSuggestions.EMPTY
        nextWords = emptyList()
        nextEmoji = emptyList()
        nextPhrase = null
        publish()
    }

    /**
     * The phone's clipboard now holds [text], copied [ageMs] ago; null when it holds nothing that
     * may be shown. [id] tells one copy from another. Copies made in a password field are never offered.
     */
    fun onCopiedText(text: String?, id: Long, ageMs: Long = 0) {
        if (editorField.isPassword) usedCopy = id
        val age = ageMs.coerceAtLeast(0)
        val next = text?.takeIf { it.isNotBlank() && id != usedCopy && age < COPIED_OFFER_MS }
            ?.let { Copied(it, id, clock() + COPIED_OFFER_MS - age) }
        if (next?.id == copied?.id && next?.text == copied?.text) return
        copied = next
        publish()
    }

    private fun useCopied() {
        usedCopy = copied?.id ?: return
        copied = null
    }

    /**
     * The chips that paste the copied text, between words only: all of it, and the code, phone
     * number, link or email address in it (a code comes first: it is why the message was copied).
     */
    private fun copiedItems(): List<StripItem> {
        val c = copied ?: return emptyList()
        if (!settings.suggestCopiedText || clock() >= c.until || editorField.isPassword || typingInBox) return emptyList()
        if (removeOffer != null || offerToAdd != null || pendingSnippet != null) return emptyList()
        if (processor.composition != null || wordContext.current.isNotEmpty()) return emptyList()
        val all = copiedChip("📋", c.text, c.text)
        val (codes, others) = c.pieces.map { it.kind to copiedChip(iconOf(it.kind), it.text, if (it.kind == TextEntities.Kind.CODE) it.value else it.text) }
            .partition { it.first == TextEntities.Kind.CODE }
        return codes.map { it.second } + all + others.map { it.second }
    }

    private fun copiedChip(icon: String, shown: String, pasted: String): StripItem {
        val line = shown.trim().replace(WHITESPACE, " ")
        val preview = if (line.length > COPIED_PREVIEW) line.take(COPIED_PREVIEW - 1) + "…" else line
        return StripItem("$icon $preview", KeyAction.PasteText(pasted), emphasized = true, longPress = KeyAction.HideCopiedText)
    }

    private fun iconOf(kind: TextEntities.Kind): String = when (kind) {
        TextEntities.Kind.CODE -> "🔑"
        TextEntities.Kind.PHONE -> "📞"
        TextEntities.Kind.LINK -> "🔗"
        TextEntities.Kind.EMAIL -> "✉️"
    }

    /** Dictionaries finished loading: recompute suggestions for what is on screen. */
    fun onSuggestionDataLoaded() {
        translateIssuesCache = null
        refreshSuggestions(force = true)
        publish()
    }

    /**
     * The cursor or selection changed. [composingStart]/[composingEnd] are the app's composing
     * region (-1 if none).
     *
     * Updates arrive asynchronously, so one may describe the text as it was a few key presses
     * ago. If it doesn't match the word we're composing, we check the real text before the
     * cursor before deciding the user moved the cursor away.
     */
    fun onSelectionChanged(selStart: Int, selEnd: Int, composingStart: Int, composingEnd: Int) {
        if (recase != null && selStart == selEnd) {
            // The text Shift changed is no longer selected: its shift state goes with it.
            recase = null
            shift = ShiftState.OFF
            shiftIsAutomatic = false
            publish()
        }
        val composition = processor.composition
        if (composition != null) {
            val consistent = selStart == selEnd && composingStart >= 0 && selEnd == composingEnd
            if (!consistent) {
                val cursorAfterWord = !editor.hasSelection() &&
                    editor.textBeforeCursor(composition.bangla.length).toString() == composition.bangla
                if (!cursorAfterWord) {
                    processor.onCursorMoved(editor)
                    undoableCorrection = null
                    updateAutoShift()
                    refreshSuggestions(force = true)
                    publish()
                    return
                }
            }
            return
        }
        val entityChanged = readSelectedEntity()
        val shiftChanged = updateAutoShift()
        val contextChanged = refreshSuggestions(force = false)
        if (contextChanged) removeOffer = null
        if (finding) readFindPlaces() // the user moved the cursor, or changed the text in the app
        if (shiftChanged || contextChanged || entityChanged || finding) publish()
    }

    fun onKey(action: KeyAction) {
        // Asking about a suggested word types nothing, so it leaves undo, autocorrect and the
        // rest exactly as they were.
        if (onRemoveAction(action)) return
        removeOffer = null
        // Jolpai's own undo history (so Undo works in every app): mark a step before the edit.
        val isUndoRedo = action is KeyAction.Edit && (action.command == EditCommand.UNDO || action.command == EditCommand.REDO)
        if (!isUndoRedo) history.before(undoKindOf(action), appEditor, clock())
        val undo = undoableCorrection
        undoableCorrection = null
        if (action is KeyAction.Text || action == KeyAction.Space || action is KeyAction.Glide) noteAppLayout()
        val swiped = glided
        if (action != KeyAction.Shift && action !is KeyAction.Glide) glided = null
        if (action !is KeyAction.Shift && action !is KeyAction.SwitchPage) offerToAdd = null
        // A swiped Bangla word is learned once something is typed after it, like a typed one.
        if (swiped != null && activeLayout == LayoutId.AVRO && isAtEndOf(swiped) &&
            (action is KeyAction.Text || action == KeyAction.Space || action == KeyAction.Enter || action is KeyAction.Glide)
        ) {
            banglaContextBefore().let { learn(Language.BANGLA, swiped.word, it.previous, it.secondPrevious()) }
        }
        if (countStats) when (action) {
            is KeyAction.Text, KeyAction.Space, KeyAction.Enter -> speed.typed(clock())
            KeyAction.Delete -> speed.deleted(clock())
            else -> Unit
        }

        when (action) {
            is KeyAction.Text -> {
                // A letter tapped after a swiped word starts the next word.
                if (swiped != null && action.text.firstOrNull()?.isLetterOrDigit() == true && isAtEndOf(swiped)) spaceAfterGlide()
                val style = textStyle
                if (wrapSelection(action.text)) {
                    // Handled: the mark went around the selected text.
                } else if (style == null || !styledTyping(style, action.text)) {
                    if (endsWord(action.text)) finishWord(autoCorrect = true)
                    processor.onText(action.text, editor)
                }
                if (shift == ShiftState.ON) {
                    shift = ShiftState.OFF
                    shiftIsAutomatic = false
                }
            }
            KeyAction.Space -> {
                val composition = processor.composition
                val shortcut = pendingSnippet
                if (shortcut != null && snippetFor(shortcut) != null) {
                    expandSnippet(shortcut)
                } else if (composition != null) {
                    val previous = banglaContextBefore()
                    processor.onSpace(editor, clock())
                    learnAvro(composition, composition.bangla, previous)
                } else {
                    val correction = finishWord(autoCorrect = true)
                    processor.onSpace(editor, clock())
                    undoableCorrection = correction
                }
            }
            is KeyAction.Glide -> glide(action.path)
            KeyAction.Delete -> {
                if (undo != null && revert(undo)) {
                    // Handled: the autocorrection was undone.
                } else if (swiped != null && isAtEndOf(swiped)) {
                    editor.replaceBefore(swiped.word.length, "") // a wrong guess goes as a whole
                } else {
                    processor.onDelete(editor)
                }
            }
            KeyAction.Enter -> if (searchPanel != null) {
                endSearch(keepQuery = true)
            } else if (translating) {
                processor.finishComposing(translateBuffer)
                val source = translateBuffer.text
                val text = translatedText?.takeIf { translatedSource == source && it.isNotBlank() }
                if (text != null) commitTranslation(text)
            } else if (finding) {
                findNext(back = false)
            } else {
                val composition = processor.composition
                if (composition != null) {
                    val previous = banglaContextBefore()
                    processor.finishComposing(editor)
                    learnAvro(composition, composition.bangla, previous)
                } else {
                    finishWord(autoCorrect = true)
                }
                editor.performEnter(editorField)
            }
            is KeyAction.CommitCandidate -> commitCandidate(action)
            is KeyAction.AddToDictionary -> suggester?.history?.addPersonal(action.language, action.word)
            // Handled by onRemoveAction before anything else.
            is KeyAction.AskRemoveSuggestion, is KeyAction.RemoveSuggestion, KeyAction.KeepSuggestion, KeyAction.HideCopiedText -> Unit
            KeyAction.Shift -> onShift()
            is KeyAction.SwitchPage -> {
                page = action.page
                shift = ShiftState.OFF
                shiftIsAutomatic = false
            }
            KeyAction.ToggleNumberPad -> {
                // From any field and any page: the number pad, over any open panel; again: the letters.
                if (searchPanel != null) endSearch(keepQuery = false)
                val open = page == KeyboardPage.NUMBER && panel == Panel.NONE
                panel = Panel.NONE
                page = if (open) KeyboardPage.LETTERS else KeyboardPage.NUMBER
                shift = ShiftState.OFF
                shiftIsAutomatic = false
            }
            KeyAction.NextLayout -> {
                val enabled = settings.enabledLayouts
                val next = enabled[(enabled.indexOf(activeLayout) + 1).mod(enabled.size)]
                selectLayout(next)
            }
            KeyAction.PreviousLayout -> {
                val enabled = settings.enabledLayouts
                selectLayout(enabled[(enabled.indexOf(activeLayout) - 1).mod(enabled.size)])
            }
            is KeyAction.SelectLayout -> selectLayout(action.id)
            is KeyAction.PasteText -> {
                if (action.text == copied?.text) useCopied()
                endComposing()
                editor.commit(action.text)
            }
            is KeyAction.InsertSnippet -> {
                endComposing()
                val start = editor.selectionStart()
                val filled = fillSnippet(action.text)
                editor.commit(filled.text)
                filled.cursor?.let { at -> if (start >= 0) editor.setSelection(start + at, start + at) }
            }
            is KeyAction.SetTextStyle -> setTextStyle(action.style)
            is KeyAction.Shortcut -> runShortcut(action)
            is KeyAction.OpenEmojiTab -> {
                if (searchPanel != null) endSearch(keepQuery = false)
                endComposing()
                emojiTab = action.tab
                panel = Panel.EMOJI
            }
            is KeyAction.ReplaceBefore -> {
                endComposing()
                editor.replaceBefore(action.count, action.text)
            }
            is KeyAction.ExpandSnippet -> expandSnippet(action.shortcut)
            is KeyAction.Edit -> {
                endComposing()
                edit(action.command)
            }
            is KeyAction.SelectBack -> selectBack(action.words)
            is KeyAction.EndSelectBack -> endSelectBack(action.delete)
            is KeyAction.SelectSlide -> selectSlide(action.chars, action.lines)
            KeyAction.EndSelectSlide -> endSelectSlide()
            is KeyAction.MoveCursor -> {
                endComposing()
                val command = if (action.steps < 0) EditorCommand.LEFT else EditorCommand.RIGHT
                repeat(kotlin.math.abs(action.steps)) { editor.run(command, extendSelection = selecting) }
            }
            is KeyAction.InsertDateTime -> {
                endComposing()
                editor.commit(formatDateTime(action.kind))
            }
            is KeyAction.ShowPanel -> {
                // Emoji and clipboard toggle: asking for the open one again (the 😊 key, a
                // gesture) closes it, like the toolbar button does.
                val toggleOff = action.panel == panel && action.panel in TOGGLE_PANELS && searchPanel == null
                emojiTab = null
                if (searchPanel != null) endSearch(keepQuery = false)
                if (checking && action.panel != Panel.NONE) endCheck()
                if (translating && action.panel != Panel.NONE) endTranslate()
                if (finding && action.panel != Panel.NONE) endFind()
                if (action.panel != Panel.NONE && !toggleOff) endComposing()
                panel = if (toggleOff) Panel.NONE else action.panel
                if (panel != Panel.EDITING) selecting = false
            }
            is KeyAction.InsertEmoji -> {
                val searching = searchPanel != null
                if (searching) endSearch(keepQuery = true)
                endComposing()
                val before = appEditor.textBeforeCursor(1)
                val needsSpace = action.afterWord && before.isNotEmpty() && !before[0].isWhitespace()
                appEditor.commit(if (needsSpace) " ${action.emoji}" else action.emoji)
                onEmojiUsed?.invoke(action.emoji)
                if (countStats) stats?.emoji()
            }
            is KeyAction.StartSearch -> {
                if (translating) endTranslate()
                if (checking) endCheck()
                endFind()
                endComposing()
                searchPanel = action.panel
                searchBuffer.clear()
                panel = Panel.NONE
                page = KeyboardPage.LETTERS
                shift = ShiftState.OFF
            }
            is KeyAction.EndSearch -> when {
                searchPanel != null -> endSearch(action.keepQuery)
                !action.keepQuery -> panelQueries.remove(panel) // the panel's "✕ clear search"
            }
            is KeyAction.VoicePartial -> {
                if (!voiceComposing) {
                    endComposing()
                    voiceComposing = true
                }
                appEditor.setComposing(action.text)
            }
            is KeyAction.VoiceFinal -> {
                if (!voiceComposing) endComposing()
                voiceComposing = false
                val text = action.text.trim()
                if (text.isEmpty()) appEditor.finishComposing() else appEditor.commit("$text ")
            }
            KeyAction.StartCheck -> {
                if (searchPanel != null) endSearch(keepQuery = false)
                if (translating) endTranslate()
                endFind()
                endComposing()
                panel = Panel.NONE
                checking = true
                checkFixed = 0
                checkIgnored.clear()
                runCheck()
            }
            KeyAction.EndCheck -> endCheck()
            KeyAction.Recheck -> if (checking) {
                endComposing()
                runCheck()
            }
            is KeyAction.FixIssue -> if (checking) {
                endComposing()
                if (checkStale) runCheck()
                // The card sends the issue with the word the user picked as its replacement: the
                // suggested fix or one of the alternatives ("takl" → talk / tail / tall).
                val chosen = action.issue.replacement
                val current = checkIssues.firstOrNull { it == action.issue }
                    ?: checkIssues.firstOrNull { it.start == action.issue.start && it.original == action.issue.original && chosen in it.choices }
                    ?: checkIssues.firstOrNull { it.original == action.issue.original && chosen in it.choices }
                if (current != null && chosen in current.choices) {
                    if (current.kind == com.yeamin.jolpai.suggest.IssueKind.SPELLING) learnCheckChoice(current, chosen)
                    applyFixes(listOf(current.copy(replacement = chosen)))
                    checkFixed++
                }
                runCheck()
            }
            KeyAction.FixAllIssues -> if (checking) {
                endComposing()
                // "Fix all" fixes the whole text, not only what the quick first pass looked up.
                if (checkStale) runCheck(full = true)
                // A fix can uncover the next one ("its better then"): check again, up to 3 rounds.
                var rounds = 0
                while (checkIssues.isNotEmpty() && rounds < 3) {
                    checkFixed += checkIssues.size
                    applyFixes(checkIssues)
                    runCheck(full = true)
                    rounds++
                }
            }
            is KeyAction.ApplyRewrite -> if (checking) {
                endComposing()
                if (checkStale) runCheck()
                val original = action.original
                // Rewrite the part that was proofread (the checked text ends where it ends).
                val at = checkText.lastIndexOf(original)
                if (original.isNotEmpty() && at >= 0 && action.replacement != original) {
                    applyFixes(listOf(com.yeamin.jolpai.suggest.TextIssue(at, at + original.length, original, action.replacement, com.yeamin.jolpai.suggest.IssueKind.GRAMMAR, "AI suggestion")))
                    checkFixed++
                }
                runCheck()
            }
            is KeyAction.IgnoreIssue -> if (checking) {
                checkIgnored += action.issue.original
                checkIssues = checkIssues.filter { it.original != action.issue.original }
                // A "misspelled" word the user keeps (a name, a rare word) joins their dictionary,
                // so it is never flagged again, in the checker or in suggestions.
                if (action.issue.kind == com.yeamin.jolpai.suggest.IssueKind.SPELLING) {
                    val word = action.issue.original.trim()
                    val lang = if (word.any { it in 'ঀ'..'৿' }) Language.BANGLA else Language.ENGLISH
                    if (word.isNotEmpty()) suggester?.history?.addPersonal(lang, word)
                }
            }
            is KeyAction.StartTranslate -> startTranslate(action.toBangla)
            KeyAction.EndTranslate -> endTranslate()
            KeyAction.SwapTranslate -> swapTranslate()
            KeyAction.ApplyTranslateSpelling -> if (translating) fixTranslate(translateIssues(translateBuffer.text))
            is KeyAction.FixTranslateIssue -> if (translating) {
                val current = translateIssues(translateBuffer.text)
                fixTranslate(listOfNotNull(current.firstOrNull { it == action.issue } ?: current.firstOrNull { it.original == action.issue.original && it.replacement == action.issue.replacement }))
            }
            is KeyAction.IgnoreTranslateIssue -> if (translating) translateIgnored += action.issue.original
            KeyAction.ClearTranslate -> if (translating) {
                processor.finishComposing(translateBuffer)
                processor.reset()
                translateBuffer.clear()
            }
            is KeyAction.CommitTranslation -> if (translating && action.text.isNotBlank()) {
                processor.finishComposing(translateBuffer)
                commitTranslation(action.text)
            }
            KeyAction.StartFind -> startFind()
            KeyAction.EndFind -> endFind()
            is KeyAction.FindFocus -> if (finding) {
                endComposing()
                inReplacement = action.replacement
            }
            KeyAction.ClearFind -> if (finding) {
                processors.values.forEach { it.reset() }
                (if (inReplacement) replaceBuffer else findBuffer).clear()
            }
            is KeyAction.FindNext -> if (finding) findNext(action.back)
            KeyAction.ToggleWholeWords -> wholeWords = !wholeWords
            KeyAction.ReplaceOne -> if (finding) replaceOne()
            KeyAction.ReplaceAll -> if (finding) replacePlaces(all = true)
            KeyAction.UndoReplace -> if (finding) undoReplace()
            is KeyAction.OpenWith -> Unit // carried out by the service
            is KeyAction.Host -> Unit // handled by the service before it reaches here
        }
        if (checking && !action.isCheckAction()) checkStale = true
        if (finding) readFindPlaces()
        readSelectedEntity()
        if (undoKindOf(action) != UndoHistory.Kind.OTHER || isUndoRedo) history.after(appEditor)
        updateAutoShift()
        refreshSuggestions(force = false)
        publish()
    }

    /** Long-press on a suggestion and the answers to it. Returns false for every other action. */
    private fun onRemoveAction(action: KeyAction): Boolean {
        when (action) {
            is KeyAction.AskRemoveSuggestion -> {
                if (suggester == null || !suggestionsEnabled) return true
                val bangla = action.word.any { it in '\u0980'..'\u09FF' }
                removeOffer = action.word to if (bangla) Language.BANGLA else Language.ENGLISH
                offerToAdd = null
            }
            is KeyAction.RemoveSuggestion -> removeWord(action.word, action.language)
            KeyAction.KeepSuggestion -> removeOffer = null
            KeyAction.HideCopiedText -> useCopied()
            else -> return false
        }
        publish()
        return true
    }

    private fun removeWord(word: String, language: Language) {
        removeOffer = null
        val history = suggester?.history ?: return
        history.forget(language, word)
        if (history.isPersonal(language, word)) history.removePersonal(language, word)
        // Everything on screen may still hold the word: work it all out again.
        wordSuggestions = WordSuggestions.EMPTY
        nextWords = emptyList()
        nextEmoji = emptyList()
        nextPhrase = null
        nextCharsKey = null
        processor.refresh(editor)
        refreshSuggestions(force = true)
    }

    /** What kind of edit [action] makes in the app's field, for undo steps. */
    private fun undoKindOf(action: KeyAction): UndoHistory.Kind = when {
        typingInBox -> UndoHistory.Kind.OTHER // typing into a panel's search box or the translate box
        action is KeyAction.Text && wrapped(action.text) != null -> UndoHistory.Kind.INSERT
        action is KeyAction.Text -> if (endsWord(action.text) || action.text.isBlank()) UndoHistory.Kind.WORD_END else UndoHistory.Kind.TYPE
        action == KeyAction.Space || action == KeyAction.Enter -> UndoHistory.Kind.WORD_END
        action == KeyAction.Delete -> UndoHistory.Kind.DELETE
        action is KeyAction.EndSelectBack -> if (action.delete) UndoHistory.Kind.DELETE else UndoHistory.Kind.OTHER
        action is KeyAction.Glide || action is KeyAction.CommitCandidate || action is KeyAction.PasteText || action is KeyAction.InsertSnippet ||
            action is KeyAction.ReplaceBefore || action is KeyAction.ExpandSnippet || action is KeyAction.InsertDateTime ||
            action is KeyAction.InsertEmoji || action is KeyAction.FixIssue || action is KeyAction.FixAllIssues ||
            action is KeyAction.CommitTranslation -> UndoHistory.Kind.INSERT
        action is KeyAction.Edit -> when (action.command) {
            EditCommand.CUT, EditCommand.PASTE, EditCommand.DELETE_WORD -> UndoHistory.Kind.INSERT
            else -> UndoHistory.Kind.OTHER
        }
        else -> UndoHistory.Kind.OTHER
    }

    private fun KeyAction.isCheckAction() = this is KeyAction.StartCheck || this is KeyAction.Recheck || this is KeyAction.ApplyRewrite ||
        this is KeyAction.FixIssue || this is KeyAction.FixAllIssues || this is KeyAction.IgnoreIssue ||
        this is KeyAction.EndCheck || this is KeyAction.ShowPanel

    /** Leaves search mode and shows the panel again, with the typed query if [keepQuery]. */
    private fun endSearch(keepQuery: Boolean) {
        val target = searchPanel ?: return
        processor.finishComposing(searchBuffer)
        processors.values.forEach { it.reset() }
        panelQueries[target] = if (keepQuery) searchBuffer.text.trim() else ""
        searchPanel = null
        searchBuffer.clear()
        panel = target
    }

    /**
     * Reads the text around the cursor (up to [CHECK_WINDOW] characters each way, starting at a
     * sentence boundary) and checks it. Positions are kept as absolute offsets in the field, so
     * fixes can be applied anywhere in it.
     */
    private fun runCheck(full: Boolean = false) {
        val before = appEditor.textBeforeCursor(CHECK_WINDOW).toString()
        val after = appEditor.textAfterCursor(CHECK_WINDOW).toString()
        var cut = 0
        if (before.length >= CHECK_WINDOW) {
            // Start at a sentence boundary so the first words aren't judged out of context.
            val boundary = before.indexOfFirst { it in ".!?।\n" }
            cut = if (boundary in 0 until before.length - 1) boundary + 1 else 0
        }
        val text = before.substring(cut) + after
        val cursor = appEditor.selectionStart().takeIf { it >= 0 } ?: before.length
        checkBase = cursor - before.length + cut
        checkText = text
        checkEmpty = text.isBlank()
        val checker = suggester?.checker
        val endsAtFieldEnd = after.length < CHECK_WINDOW
        // The rules first, at once, looking up only the unknown words nearest the cursor (the card
        // opens without a wait); then the whole text in the background, with the next-word model
        // (word choice, spelling by context) when it is on, replacing the list if the text is unchanged.
        val focus = before.length - cut
        val searchLimit = if (full) com.yeamin.jolpai.suggest.TextChecker.MAX_SEARCHED_WORDS else com.yeamin.jolpai.suggest.TextChecker.QUICK_SEARCH
        checkIssues = checker?.check(text, checkIgnored, endsAtFieldEnd, searchLimit = searchLimit, focus = focus).orEmpty()
        checkStale = false
        val generation = ++checkGeneration
        val useModel = settings.smartPredictions && settings.englishModel && checker?.canUseModel == true
        if (checker != null && (useModel || !full)) {
            val ignored = checkIgnored.toSet()
            checkRunner.run(work = { checker.check(text, ignored, endsAtFieldEnd, useModel = useModel, focus = focus) }) { issues ->
                if (generation == checkGeneration && checking && !checkStale && checkText == text) {
                    checkIssues = issues.filter { it.original !in checkIgnored }
                    publish()
                }
            }
        }
    }

    /** Bumped by every check, so a slower model pass never overwrites a newer result. */
    private var checkGeneration = 0

    /** Applies [issues] (positions in [checkText]) from last to first, then puts the cursor back. */
    private fun applyFixes(issues: List<com.yeamin.jolpai.suggest.TextIssue>) {
        var cursor = appEditor.selectionStart().takeIf { it >= 0 } ?: (checkBase + checkText.length)
        issues.sortedByDescending { it.start }.forEach { issue ->
            val start = checkBase + issue.start
            val end = checkBase + issue.end
            appEditor.setSelection(start, end)
            appEditor.commit(issue.replacement)
            val delta = issue.replacement.length - (issue.end - issue.start)
            cursor = when {
                cursor >= end -> cursor + delta
                cursor > start -> start + issue.replacement.length
                else -> cursor
            }
        }
        appEditor.setSelection(cursor, cursor)
    }

    /** Opens find and replace; a short selection in the app becomes what to find. */
    private fun startFind() {
        if (searchPanel != null) endSearch(keepQuery = false)
        if (translating) endTranslate()
        if (checking) endCheck()
        endComposing()
        val selected = if (finding || editorField.isPassword) "" else wholeSelection().orEmpty()
        panel = Panel.NONE
        selecting = false
        finding = true
        inReplacement = false
        findBuffer.clear()
        replaceBuffer.clear()
        lastReplaced = null
        findCurrent = -1
        if (selected.length in 1..FIND_FROM_SELECTION && '\n' !in selected) findBuffer.commit(selected.trim())
        page = KeyboardPage.LETTERS
        shift = ShiftState.OFF
        shiftIsAutomatic = false
    }

    private fun endFind() {
        if (!finding) return
        processor.finishComposing(editor)
        processors.values.forEach { it.reset() }
        finding = false
        findBuffer.clear()
        replaceBuffer.clear()
        findText = ""
        findPlaces = emptyList()
        findCurrent = -1
        lastReplaced = null
        shift = ShiftState.OFF
        shiftIsAutomatic = false
        // A place left selected would be typed over by the next key: put the cursor after it.
        val end = appEditor.selectionEnd()
        if (appEditor.hasSelection() && end >= 0) appEditor.setSelection(end, end)
        history.clear() // its steps may not fit the changed text
    }

    /** Reads the app's text again and looks for what is in the find box. */
    private fun readFindPlaces() {
        val start = appEditor.selectionStart()
        val end = appEditor.selectionEnd()
        val before = appEditor.textBeforeCursor(FIND_WINDOW).toString()
        val selected = if (end > start) appEditor.selectedText(FIND_WINDOW).toString() else ""
        findAvailable = !editorField.isPassword && start >= before.length && selected.length == end - start
        if (!findAvailable) {
            findPlaces = emptyList()
            findCurrent = -1
            return
        }
        findText = before + selected + appEditor.textAfterCursor(FIND_WINDOW)
        findBase = start - before.length
        findPlaces = TextFinder.find(findText, findBuffer.text.trim(), wholeWords)
        val from = before.length
        findCurrent = if (selected.isEmpty()) -1 else findPlaces.indexOfFirst { it.first == from && it.last + 1 == from + selected.length }
    }

    /** Selects the next place after the cursor in the app, going round at the end. */
    private fun findNext(back: Boolean) {
        readFindPlaces()
        if (findPlaces.isEmpty()) return
        val start = appEditor.selectionStart() - findBase
        val end = appEditor.selectionEnd() - findBase
        val next = if (back) findPlaces.lastOrNull { it.last < start } ?: findPlaces.last()
        else findPlaces.firstOrNull { it.first >= end } ?: findPlaces.first()
        appEditor.setSelection(findBase + next.first, findBase + next.last + 1)
    }

    /** Replaces the selected place and selects the next; with none selected, only selects one. */
    private fun replaceOne() {
        readFindPlaces()
        if (findCurrent >= 0) replacePlaces(all = false)
        findNext(back = false)
    }

    /** Replaces every place found, or the selected one: from last to first, so positions hold. */
    private fun replacePlaces(all: Boolean) {
        endComposing()
        readFindPlaces()
        val places = if (all) findPlaces else listOfNotNull(findPlaces.getOrNull(findCurrent))
        if (places.isEmpty()) return
        val with = replaceBuffer.text.trim()
        val originals = places.map { findText.substring(it.first, it.last + 1) }
        val cursor = appEditor.selectionStart() - findBase
        val after = StringBuilder(findText)
        appEditor.batch {
            places.asReversed().forEach { p ->
                after.replace(p.first, p.last + 1, with)
                appEditor.setSelection(findBase + p.first, findBase + p.last + 1)
                appEditor.commit(with)
            }
            // The cursor goes back to where it was in the sentence (after the place, if it was in one).
            var moved = cursor
            places.forEach { p -> if (p.first <= cursor) moved += if (p.last < cursor) with.length - (p.last + 1 - p.first) else p.first - cursor + with.length }
            val at = findBase + moved.coerceIn(0, after.length)
            appEditor.setSelection(at, at)
        }
        var shiftBy = 0
        val now = places.map { p ->
            val from = p.first + shiftBy
            shiftBy += with.length - (p.last + 1 - p.first)
            from until from + with.length
        }
        lastReplaced = Replaced(after.toString(), findBase, now, originals)
        history.clear()
    }

    private fun undoReplace() {
        endComposing()
        readFindPlaces()
        val r = lastReplaced ?: return
        lastReplaced = null
        // Only while the text is just as the replacement left it.
        if (!findAvailable || r.base != findBase || r.textAfter != findText) return
        val cursor = appEditor.selectionStart()
        appEditor.batch {
            r.places.indices.reversed().forEach { i ->
                val p = r.places[i]
                appEditor.setSelection(findBase + p.first, findBase + p.first + (p.last + 1 - p.first))
                appEditor.commit(r.originals[i])
            }
            val end = findBase + r.textAfter.length + r.originals.sumOf { it.length } - r.places.sumOf { it.last + 1 - it.first }
            appEditor.setSelection(cursor.coerceAtMost(end), cursor.coerceAtMost(end))
        }
    }

    private fun findUi() = FindUi(
        find = findBuffer.text,
        replacement = replaceBuffer.text,
        inReplacement = inReplacement,
        count = findPlaces.size,
        current = findCurrent + 1,
        wholeWords = wholeWords,
        replaced = lastReplaced?.takeIf { it.textAfter == findText }?.places?.size ?: 0,
        canUndo = lastReplaced?.textAfter == findText,
        available = findAvailable,
    )

    private fun endCheck() {
        if (!checking) return
        checking = false
        checkIssues = emptyList()
        checkIgnored.clear()
        checkStale = false
        checkFixed = 0
    }

    /**
     * Opens the translate box. The keys switch to the language being typed (English keys for
     * English to Bangla, the user's Bangla layout for Bangla to English) without changing the
     * saved layout; closing the box brings the previous layout back.
     */
    private fun startTranslate(toBangla: Boolean) {
        if (searchPanel != null) endSearch(keepQuery = false)
        if (checking) endCheck()
        endFind()
        endComposing()
        panel = Panel.NONE
        if (!translating) layoutBeforeTranslate = activeLayout
        translating = true
        translateToBangla = toBangla
        translateBuffer.clear()
        translatedSource = null
        translatedText = null
        useTranslateLayout()
    }

    private fun endTranslate() {
        if (!translating) return
        translateIgnored.clear()
        translateIssuesCache = null
        processor.finishComposing(translateBuffer)
        processors.values.forEach { it.reset() }
        translating = false
        translateBuffer.clear()
        translatedSource = null
        translatedText = null
        layoutBeforeTranslate?.let { if (it in settings.enabledLayouts) activeLayout = it }
        layoutBeforeTranslate = null
        page = KeyboardPage.LETTERS
        shift = ShiftState.OFF
        shiftIsAutomatic = false
    }

    /** Turns the direction round; what was translated becomes the text to translate back. */
    private fun swapTranslate() {
        if (!translating) return
        processor.finishComposing(translateBuffer)
        val previous = translatedText?.takeIf { translatedSource == translateBuffer.text }
        translateToBangla = !translateToBangla
        translateBuffer.clear()
        if (!previous.isNullOrBlank()) translateBuffer.commit(previous)
        translatedSource = null
        translatedText = null
        useTranslateLayout()
    }

    private fun useTranslateLayout() {
        val bangla = layoutBeforeTranslate?.takeIf { it != LayoutId.ENGLISH }
            ?: settings.enabledLayouts.firstOrNull { it != LayoutId.ENGLISH }
        val wanted = if (translateToBangla) LayoutId.ENGLISH else bangla
        processors.values.forEach { it.reset() }
        if (wanted != null && wanted in settings.enabledLayouts) activeLayout = wanted
        page = KeyboardPage.LETTERS
        shift = ShiftState.OFF
        shiftIsAutomatic = false
    }

    /** Suggestions the user dismissed in the translate box (cleared when it closes). */
    private val translateIgnored = HashSet<String>()

    /**
     * The checker's suggestions for the finished words in the translate box (the word still
     * being typed is left alone). Positions are in [text].
     */
    private fun translateIssues(text: String): List<com.yeamin.jolpai.suggest.TextIssue> {
        if (text.isBlank()) return emptyList()
        val checker = suggester?.checker ?: return emptyList()
        val done = if (text.last().isWhitespace() || text.last() in ".,!?।") text.length else text.trimEnd().lastIndexOf(' ').let { if (it < 0) 0 else it }
        if (done == 0) return emptyList()
        val finished = text.substring(0, done)
        // Asked on every screen update (several per key press): check each finished text once.
        translateIssuesCache?.let { (key, issues) -> if (key.first == finished && key.second == translateIgnored) return issues }
        val issues = checker.check(finished, translateIgnored, endsAtFieldEnd = false)
        translateIssuesCache = (finished to translateIgnored.toSet()) to issues
        return issues
    }

    /** The last [translateIssues] result, for the finished text and dismissed words it was for. */
    private var translateIssuesCache: Pair<Pair<String, Set<String>>, List<com.yeamin.jolpai.suggest.TextIssue>>? = null

    /** Applies [issues] to the translate box (last first, so earlier positions stay valid). */
    private fun fixTranslate(issues: List<com.yeamin.jolpai.suggest.TextIssue>) {
        if (issues.isEmpty()) return
        processor.finishComposing(translateBuffer)
        val sb = StringBuilder(translateBuffer.text)
        issues.sortedByDescending { it.start }.forEach { if (it.end <= sb.length) sb.replace(it.start, it.end, it.replacement) }
        processors.values.forEach { it.reset() }
        translateBuffer.clear()
        translateBuffer.commit(sb.toString())
        wordSuggestions = WordSuggestions.EMPTY
    }

    /**
     * Cut, copy and paste in the translate or search box (it has no selection, so cut and copy
     * take the whole text). Pasted text goes in at the end, on one line.
     */
    private fun boxEdit(command: EditCommand) {
        val clip = boxClipboard ?: return
        val box = editor as? InMemoryEditor ?: return
        processor.finishComposing(box)
        when (command) {
            EditCommand.COPY -> box.text.takeIf { it.isNotBlank() }?.let { clip.copy(it) }
            EditCommand.CUT -> box.text.takeIf { it.isNotBlank() }?.let {
                clip.copy(it)
                processors.values.forEach { p -> p.reset() }
                box.clear()
            }
            EditCommand.PASTE -> clip.paste()?.replace(Regex("\\s+"), " ")?.takeIf { it.isNotBlank() }?.let { box.commit(it) }
            else -> Unit
        }
        selecting = false
    }

    /** Puts the translation into the app (with a space either side as needed) and empties the box. */
    private fun commitTranslation(text: String) {
        val before = appEditor.textBeforeCursor(1)
        val space = before.isNotEmpty() && !before[0].isWhitespace()
        appEditor.commit((if (space) " " else "") + text.trim() + " ")
        processors.values.forEach { it.reset() }
        translateBuffer.clear()
        translatedSource = null
        translatedText = null
    }

    // ------------------------------------------------------------------ editing, snippets, tools

    /** Commits an Avro word in progress (and learns it), so an edit acts on settled text. */
    private fun endComposing() {
        val composition = processor.composition
        if (composition != null) {
            val previous = banglaContextBefore()
            processor.finishComposing(editor)
            learnAvro(composition, composition.bangla, previous)
        }
        processors.values.forEach { it.reset() }
    }

    // Backspace swipe: the cursor where it started and the text before it, so the range can grow and shrink.
    private var backAnchor = -1
    private var backText = ""

    private fun selectBack(words: Int) {
        if (backAnchor < 0) {
            endComposing()
            if (editor.selectionStart() < 0) return
            backAnchor = editor.selectionStart()
            backText = editor.textBeforeCursor(CONTEXT_CHARS).toString()
        }
        var length = 0
        repeat(words) {
            val n = TextUnits.wordLengthBefore(backText.substring(0, backText.length - length))
            if (n == 0) return@repeat
            length += n
        }
        editor.setSelection(backAnchor - length, backAnchor)
    }

    private fun endSelectBack(delete: Boolean) {
        if (backAnchor < 0) return
        if (delete && editor.hasSelection()) editor.deleteBackward() else editor.setSelection(backAnchor, backAnchor)
        backAnchor = -1
        backText = ""
    }

    // Enter hold-and-slide: the fixed end of the selection, the known text around it (positions
    // in [slideText] are absolute positions minus [slideBase]) and where the moving end started.
    private var slideAnchor = -1
    private var slideBase = 0
    private var slideText = ""
    private var slideFrom = 0

    /**
     * Selects from where the Enter slide started to [lines] lines and [chars] characters away,
     * through the same [TextEditor.setSelection] the backspace swipe uses. An existing selection
     * is kept and its end moves; otherwise the selection grows from the cursor.
     */
    private fun selectSlide(chars: Int, lines: Int) {
        if (slideAnchor < 0) {
            endComposing()
            val start = editor.selectionStart()
            if (start < 0) return
            val end = editor.selectionEnd().coerceAtLeast(start)
            val before = editor.textBeforeCursor(SLIDE_CHARS).toString()
            val selected = if (end > start) editor.selectedText(SLIDE_CHARS).toString() else ""
            // A selection too long to read whole: keep only the text before it (the slide can shrink it from the start).
            val whole = selected.length == end - start
            val after = if (whole) editor.textAfterCursor(SLIDE_CHARS).toString() else ""
            slideAnchor = start
            slideBase = start - before.length
            slideText = before + (if (whole) selected + after else "")
            slideFrom = before.length + (if (whole) selected.length else 0)
        }
        val focus = slideBase + SlideSelection.focus(slideText, slideFrom, chars, lines)
        editor.setSelection(minOf(slideAnchor, focus), maxOf(slideAnchor, focus))
    }

    /** The slide ended: the selection stays where it is. */
    private fun endSelectSlide() {
        slideAnchor = -1
        slideText = ""
    }

    /** Called for gesture actions the keyboard service carries out (open settings, mode toggles). */
    var onHostCommand: ((HostCommand) -> Unit)? = null

    /** The emoji tab a shortcut asked for, until the panel closes. */
    private var emojiTab: EmojiTab? = null

    /** Runs a gesture shortcut through the existing actions; unavailable ones do nothing. */
    private fun runShortcut(shortcut: KeyAction.Shortcut) {
        if (!shortcut.action.available) return
        shortcut.action.toKeyActions(shortcut.text, activeLayout).forEach { a ->
            if (a is KeyAction.Host) onHostCommand?.invoke(a.command) else onKey(a)
        }
    }

    /**
     * With nothing selected, cut, copy and paste act on the whole text. Not in select mode (the
     * app may not have reported the new selection yet) or when the cursor position is unknown
     * (there may be a selection we cannot see). True when it selected everything.
     */
    private fun selectAllIfNone(): Boolean {
        if (selecting || editor.hasSelection() || editor.selectionStart() < 0) return false
        editor.run(EditorCommand.SELECT_ALL)
        return true
    }

    private fun edit(command: EditCommand) {
        if (typingInBox && (command == EditCommand.CUT || command == EditCommand.COPY || command == EditCommand.PASTE)) {
            boxEdit(command)
            return
        }
        when (command) {
            EditCommand.TOGGLE_SELECT -> selecting = !selecting
            EditCommand.SELECT_ALL -> editor.run(EditorCommand.SELECT_ALL)
            EditCommand.CUT -> { selectAllIfNone(); editor.run(EditorCommand.CUT); selecting = false }
            EditCommand.COPY -> {
                val cursor = editor.selectionStart()
                val all = selectAllIfNone()
                editor.run(EditorCommand.COPY)
                // Put the cursor back: left selected, the next key would replace all the text.
                if (all) editor.setSelection(cursor, cursor)
                selecting = false
            }
            EditCommand.PASTE -> { selectAllIfNone(); editor.run(EditorCommand.PASTE) }
            // Our own history first (works in every app); otherwise ask the app (Ctrl+Z).
            EditCommand.UNDO -> {
                lastUndoHandled = !typingInBox && (undoRecase() || history.undo(appEditor))
                if (!lastUndoHandled) editor.run(EditorCommand.UNDO)
            }
            EditCommand.REDO -> {
                lastUndoHandled = !typingInBox && history.redo(appEditor)
                if (!lastUndoHandled) editor.run(EditorCommand.REDO)
            }
            EditCommand.LEFT -> editor.run(EditorCommand.LEFT, selecting)
            EditCommand.RIGHT -> editor.run(EditorCommand.RIGHT, selecting)
            EditCommand.UP -> editor.run(EditorCommand.UP, selecting)
            EditCommand.DOWN -> editor.run(EditorCommand.DOWN, selecting)
            EditCommand.LINE_START -> editor.run(EditorCommand.LINE_START, selecting)
            EditCommand.LINE_END -> editor.run(EditorCommand.LINE_END, selecting)
            EditCommand.DELETE_WORD -> {
                if (editor.hasSelection()) {
                    editor.deleteBackward()
                } else {
                    val n = TextUnits.wordLengthBefore(editor.textBeforeCursor(CONTEXT_CHARS))
                    if (n > 0) editor.replaceBefore(n, "") else editor.deleteBackward()
                }
            }
            EditCommand.SELECT_WORD_LEFT -> {
                val start = editor.selectionStart()
                val end = editor.selectionEnd()
                if (start < 0) return
                val n = TextUnits.wordLengthBefore(editor.textBeforeCursor(CONTEXT_CHARS))
                if (n > 0) editor.setSelection(start - n, end)
            }
            EditCommand.SELECT_WORD_RIGHT -> {
                val start = editor.selectionStart()
                val end = editor.selectionEnd()
                if (start < 0) return
                val n = TextUnits.wordLengthAfter(editor.textAfterCursor(CONTEXT_CHARS))
                if (n > 0) editor.setSelection(start, end + n)
            }
        }
    }

    /**
     * Replaces the typed snippet shortcut with the snippet text (its variables filled in),
     * followed by a space, or with the cursor where the snippet's {cursor} is.
     */
    private fun expandSnippet(shortcut: String) {
        val raw = snippetFor(shortcut) ?: return
        val filled = fillSnippet(raw)
        val composition = processor.composition
        if (composition != null && composition.roman == shortcut) {
            if (filled.cursor == null) {
                processor.commitCandidate(filled.text, editor, clock())
                return
            }
            processor.reset()
            editor.commit(filled.text) // replaces the composing shortcut
        } else {
            val before = editor.textBeforeCursor(shortcut.length)
            if (before.toString() != shortcut) return
            editor.replaceBefore(shortcut.length, filled.text)
            if (filled.cursor == null) {
                processor.onSpace(editor, clock())
                return
            }
        }
        // {cursor}: put the cursor there instead of adding a space.
        val end = editor.selectionStart()
        if (end >= 0) {
            val at = end - filled.text.length + filled.cursor
            editor.setSelection(at, at)
        }
    }

    /** A snippet's text with {date}, {time}, {bangla_date}, {clipboard} … filled in. */
    private fun fillSnippet(text: String): com.yeamin.jolpai.core.tools.SnippetVariables.Expanded =
        com.yeamin.jolpai.core.tools.SnippetVariables.expand(text, wallClock(), clipboard = { boxClipboard?.paste() })

    /** Today's date or the time, in Bangla (digits and month names) on the Bangla layouts. */
    private fun formatDateTime(kind: DateTimeKind): String {
        if (kind == DateTimeKind.BANGLA_DATE) {
            val today = java.time.Instant.ofEpochMilli(wallClock()).atZone(java.time.ZoneId.systemDefault()).toLocalDate()
            return com.yeamin.jolpai.core.tools.BanglaCalendar.format(today)
        }
        val locale = if (language == Language.BANGLA) Locale.forLanguageTag("bn-BD") else Locale.getDefault()
        val format = when (kind) {
            DateTimeKind.TIME -> DateFormat.getTimeInstance(DateFormat.SHORT, locale)
            else -> DateFormat.getDateInstance(DateFormat.LONG, locale)
        }
        return format.format(Date(wallClock()))
    }

    // ------------------------------------------------------------------ text styles

    /**
     * From the editing panel: with text selected, restyle it (and keep it selected so another
     * style can be tried); with nothing selected, turn styled typing on or off.
     */
    private fun setTextStyle(style: com.yeamin.jolpai.core.tools.TextStyle?) {
        val selected = if (editor.hasSelection()) editor.selectedText().toString() else ""
        if (selected.isNotEmpty()) {
            val start = editor.selectionStart()
            val styled = if (style == null) {
                com.yeamin.jolpai.core.tools.TextStyle.plain(selected)
            } else {
                com.yeamin.jolpai.core.tools.TextStyle.apply(style, selected)
            }
            editor.commit(styled)
            if (start >= 0) editor.setSelection(start, start + styled.length)
            return
        }
        endComposing()
        textStyle = if (style == textStyle) null else style
    }

    /**
     * Styled typing: commits [text] in [style] when it is something the style changes (English
     * letters and digits; any letter for strike and underline). Returns false to type it normally.
     */
    private fun styledTyping(style: com.yeamin.jolpai.core.tools.TextStyle, text: String): Boolean {
        if (text.isEmpty() || typingInBox || editorField.isSensitive) return false
        val cp = text.codePointAt(0)
        val markStyle = style == com.yeamin.jolpai.core.tools.TextStyle.STRIKE || style == com.yeamin.jolpai.core.tools.TextStyle.UNDERLINE
        // English letters and digits (Bangla can be struck or underlined by selecting it instead).
        val styleable = if (markStyle) Character.isLetterOrDigit(cp) && activeLayout == LayoutId.ENGLISH else
            text.length == 1 && com.yeamin.jolpai.core.tools.TextStyle.styles(style, cp)
        if (!styleable) return false
        endComposing()
        editor.commit(com.yeamin.jolpai.core.tools.TextStyle.apply(style, text))
        return true
    }

    // ------------------------------------------------------------------ words, autocorrect, learning

    private val language: Language
        get() = if (activeLayout == LayoutId.ENGLISH) Language.ENGLISH else Language.BANGLA

    /** Whether the strip offers words: the field's [policy] and the user's setting. */
    private val suggestionsEnabled: Boolean
        get() = if (translating || finding && activeLayout == LayoutId.AVRO) {
            // The translate box is plain text: suggestions help spell what is being translated.
            // In find and replace Avro needs them too: ভালো is one of the words "valo" may be.
            searchPanel == null && suggester != null && !editorField.isPassword
        } else {
            !typingInBox && suggester != null && settings.showSuggestions && policy.words
        }

    /** Learning never happens in password, private (incognito), address or no-suggestion fields. */
    private val learningEnabled: Boolean
        get() = !typingInBox && suggester != null && settings.personalizedLearning && policy.learn

    /**
     * Autocorrect as set for normal typing. Never in the translate box: there misspellings are
     * offered as suggestion chips instead, so nothing changes without the user's say.
     */
    private val autoCorrectEnabled: Boolean
        get() = suggestionsEnabled && activeLayout == LayoutId.ENGLISH && !translating &&
            settings.autoCorrect && policy.autoCorrect

    private fun suggestOptions(typed: String, ctx: WordContext = wordContext) = SuggestOptions(
        autoCorrect = autoCorrectEnabled && typed != rejectedWord,
        blockOffensive = settings.blockOffensiveWords,
        context = ctx.sentence,
        // Each language uses its own model (English, or Bangla for Avro, জাতীয় and প্রভাত).
        useModel = settings.smartPredictions,
        useEnglishModel = settings.englishModel,
        useBanglaModel = settings.banglaModel,
        useBanglishModel = settings.banglishModel,
        banglish = settings.banglishSuggestions,
    )

    /** The next-word model is used for English typing (it knows English only). */
    private val modelEnabled: Boolean
        get() = settings.smartPredictions && settings.englishModel && activeLayout == LayoutId.ENGLISH

    /** Emoji by meaning for a sentence, when emoji suggestions and the model are both on. */
    private fun predictEmoji(words: List<String>): List<String> {
        if (!settings.emojiSuggestions || words.isEmpty()) return emptyList()
        // Bangla and Banglish words have their own list (they work on every layout); the English
        // meaning model adds to it while typing English.
        val byMeaning = if (modelEnabled) emojiPredict(words) else emptyList()
        // The Bangla model reads the newest word first and knows the list's words too, so it leads.
        val bangla = if (settings.smartPredictions && settings.banglaModel) emojiMeaning(words) else emptyList()
        return (bangla + emojiHint(words) + byMeaning).distinct().take(MAX_EMOJI)
    }

    private fun readContext(): WordContext {
        val before = editor.textBeforeCursor(CONTEXT_CHARS)
        return if (activeLayout == LayoutId.ENGLISH) WordContext.english(before) else WordContext.bangla(before)
    }

    private fun banglaContextBefore(): WordContext = WordContext.bangla(editor.textBeforeCursor(CONTEXT_CHARS))

    /** Characters typed on the letter pages that end a word (Avro handles its own punctuation). */
    private fun endsWord(text: String): Boolean =
        activeLayout != LayoutId.AVRO && text.length == 1 && text[0] in ".,!?;:।"

    /**
     * Called when a word is finished by space, Enter or punctuation (English and National).
     * Applies an English autocorrection if there is a confident one, and learns the word.
     * Returns the correction made, so a following Backspace can undo it.
     */
    private fun finishWord(autoCorrect: Boolean): AutoCorrection? {
        if (suggester == null || activeLayout == LayoutId.AVRO || editor.hasSelection()) return null
        val ctx = readContext()
        if (ctx.current.isEmpty()) return null
        var word = ctx.current
        var correction: AutoCorrection? = null
        if (autoCorrect && autoCorrectEnabled && word != rejectedWord) {
            // Suggestions for the word may not be back yet; the key press then waits for this,
            // so only the correction is worked out.
            val fix = if (wordSuggestions.typed == word) wordSuggestions.autoCorrect else suggester.englishCorrection(word, suggestOptions(word, ctx))
            if (fix != null && fix != word) {
                editor.replaceBefore(word.length, fix)
                correction = AutoCorrection(word, fix)
                word = fix
                if (countStats) stats?.autocorrected()
            }
        }
        learn(language, word, ctx.previous, ctx.secondPrevious())
        if (word != rejectedWord) rejectedWord = null
        return correction
    }

    // ------------------------------------------------------------------ swipe typing

    /** English or Avro keys in a text field (or one of the keyboard's own boxes), with a word list to match. */
    private val glideAllowed: Boolean
        get() = settings.glideTyping && suggester != null && (activeLayout == LayoutId.ENGLISH || activeLayout == LayoutId.AVRO) && page == KeyboardPage.LETTERS &&
            textStyle == null && !editorField.isPassword && (typingInBox || editorField.kind == FieldKind.TEXT)

    /**
     * Types the word a swipe most likely means, after a space when one is needed; the strip offers
     * the others. No space follows: the next swipe or letter adds it, so punctuation fits.
     */
    private fun glide(path: com.yeamin.jolpai.suggest.GlidePath) {
        glided = null
        if (!glideAllowed) return
        // Read before typing the space: the word before it belongs to the sentence as well.
        val ctx = readContext()
        val sentence = if (ctx.current.isEmpty() || editor.hasSelection()) ctx.sentence else ctx.sentence + ctx.current
        val options = suggestOptions("", ctx).copy(limit = GLIDE_CHOICES, context = sentence)
        val found = if (activeLayout == LayoutId.AVRO) suggester!!.glideBangla(path, options) else suggester!!.glide(path, options)
        if (found.isEmpty()) return
        val last = editor.textBeforeCursor(1).lastOrNull()
        if (last != null && !editor.hasSelection() && needsSpaceAfter(last)) spaceAfterGlide()
        val cased = found.map {
            when (shift) {
                ShiftState.LOCKED -> it.uppercase()
                ShiftState.ON -> it.replaceFirstChar { c -> c.uppercaseChar() }
                ShiftState.OFF -> it
            }
        }.distinct()
        endComposing()
        editor.commit(cased.first())
        glided = Glided(cased.first(), cased.drop(1))
        rejectedWord = cased.first() // chosen already: space must not autocorrect it
        if (countStats) speed.typed(clock(), cased.first().length)
        if (shift == ShiftState.ON) {
            shift = ShiftState.OFF
            shiftIsAutomatic = false
        }
    }

    private fun isAtEndOf(g: Glided): Boolean =
        !editor.hasSelection() && editor.textBeforeCursor(g.word.length).toString() == g.word

    /** Finishes the word before the cursor (learning it) with a space, as if it had been typed. */
    private fun spaceAfterGlide() {
        finishWord(autoCorrect = false)
        editor.commit(" ")
        updateAutoShift()
    }

    /** A word swiped after [c] is a new word: after a letter or closing mark, not after a space, ( or @. */
    private fun needsSpaceAfter(c: Char): Boolean =
        !c.isWhitespace() && (c.isLetterOrDigit() || c in ".,!?;:।)]}…%" || c in 'ঀ'..'৿' || c.isSurrogate())

    /** Backspace right after an autocorrection: put back what the user typed. */
    private fun revert(c: AutoCorrection): Boolean {
        val expected = c.replacement + " "
        if (editor.textBeforeCursor(expected.length).toString() != expected) return false
        editor.replaceBefore(expected.length, c.original)
        rejectedWord = c.original
        suggester?.history?.let { if (learningEnabled) it.recordWord(Language.ENGLISH, c.original, null) }
        return true
    }

    private fun commitCandidate(action: KeyAction.CommitCandidate) {
        val composition = processor.composition
        if (composition != null) {
            val previous = banglaContextBefore()
            if (countStats) speed.typed(clock())
            processor.commitCandidate(action.text, editor, clock())
            learnAvro(composition, action.text, previous)
            return
        }
        val ctx = readContext()
        if (countStats) {
            val saved = action.text.length - ctx.current.length
            stats?.suggestionPicked(saved)
            speed.typed(clock(), saved.coerceAtLeast(0) + 1) // the rest of the word, and the space
        }
        if (ctx.current.isNotEmpty()) editor.replaceBefore(ctx.current.length, action.text) else editor.commit(action.text)
        // An email address has no spaces, so none follows a word picked there.
        if (typingInBox || editorField.kind != FieldKind.EMAIL) processor.onSpace(editor, clock())
        if (' ' in action.text) learnPhrase(action.text, ctx) else learn(language, action.text, ctx.previous, ctx.secondPrevious())
        if (action.verbatim) {
            rejectedWord = action.text
            val known = wordSuggestions.typed == action.text && wordSuggestions.typedIsKnown
            if (!known && learningEnabled) offerToAdd = action.text to language
        }
    }

    /**
     * The user picked [chosen] for a misspelling in the Check card: remember it with the word
     * before it, so the same choice ranks first next time ("want to takl" → talk).
     */
    private fun learnCheckChoice(issue: com.yeamin.jolpai.suggest.TextIssue, chosen: String) {
        if (!learningEnabled) return
        val history = suggester?.history ?: return
        val before = checkText.substring(0, issue.start.coerceIn(0, checkText.length)).trimEnd(' ')
        val previous = Regex("[\\p{L}\\p{M}']+$").find(before)?.value
        val language = if (chosen.any { it in 'ঀ'..'৿' }) Language.BANGLA else Language.ENGLISH
        history.recordWord(language, chosen, previous)
    }

    /** A phrase is learned word by word, each after the ones before it, as if it had been typed. */
    private fun learnPhrase(phrase: String, before: WordContext) {
        var previous2 = before.secondPrevious()
        var previous = before.previous
        phrase.split(' ').filter { it.isNotEmpty() }.forEach { w ->
            learn(language, w, previous, previous2)
            previous2 = previous
            previous = w
        }
    }

    private fun learn(language: Language, word: String, previous: String?, previous2: String? = null) {
        if (countStats && word.isNotBlank()) stats?.word(language == Language.BANGLA)
        if (!learningEnabled || word.isBlank()) return
        suggester?.history?.recordWord(language, word, previous, previous2)
    }

    /**
     * The word before [WordContext.previous] in the same sentence, for learning three-word
     * sequences; null at a sentence's start or when the previous word isn't the sentence's last.
     */
    private fun WordContext.secondPrevious(): String? {
        val p = previous ?: return null
        if (sentence.size < 2 || !sentence.last().equals(p, ignoreCase = true)) return null
        return sentence[sentence.size - 2]
    }

    private fun learnAvro(composition: Composition, committed: String, before: WordContext) {
        val previous = before.previous
        if (countStats && committed.isNotBlank()) stats?.word(committed.any { it in 'ঀ'..'৿' })
        if (!learningEnabled) return
        val s = suggester ?: return
        s.recordAvroSelection(composition.roman, committed)
        val isBangla = committed.any { it in 'ঀ'..'৿' }
        s.history.recordWord(if (isBangla) Language.BANGLA else Language.ENGLISH, committed, previous, before.secondPrevious())
    }

    /**
     * Re-reads the word around the cursor and requests suggestions if it changed (or if
     * [force]). Returns true when the context changed.
     */
    private fun refreshSuggestions(force: Boolean): Boolean {
        val textPage = page == KeyboardPage.LETTERS || page == KeyboardPage.SYMBOLS
        val composition = processor.composition
        // The translate box also gets word suggestions (but not the calculator or snippets).
        val readText = suggestionsEnabled || toolsAllowed || translating && searchPanel == null
        val before: CharSequence = if (readText && textPage && composition == null) editor.textBeforeCursor(CONTEXT_CHARS) else ""
        val oldCalculation = calculation
        val oldSnippet = pendingSnippet
        val oldAmounts = amounts
        calculation = if (toolsAllowed && before.isNotEmpty()) Calculator.resultFor(before) else null
        pendingSnippet = when {
            !toolsAllowed || !textPage -> null
            composition != null -> composition.roman.takeIf { snippetFor(it) != null }
            else -> TextUnits.lastToken(before).takeIf { it.length >= 2 && snippetFor(it) != null }
        }
        amounts = if (calculation == null && pendingSnippet == null) readAmounts(composition) else emptyList()
        val toolsChanged = amounts != oldAmounts || calculation != oldCalculation || pendingSnippet != oldSnippet

        val s = suggester
        if (s == null || !suggestionsEnabled || !textPage) {
            suggestionGeneration++
            val changed = wordContext != WordContext.EMPTY || nextWords.isNotEmpty() || toolsChanged
            wordContext = WordContext.EMPTY
            wordSuggestions = WordSuggestions.EMPTY
            nextWords = emptyList()
            nextEmoji = emptyList()
            nextPhrase = null
            return changed
        }
        if (composition != null) return toolsChanged // Avro candidates come with the composition
        val ctx = if (activeLayout == LayoutId.ENGLISH) WordContext.english(before) else WordContext.bangla(before)
        val changed = ctx != wordContext || toolsChanged
        if (!changed && !force) return false
        wordContext = ctx
        val generation = suggestionGeneration
        if (ctx.current.isEmpty()) {
            wordSuggestions = WordSuggestions.EMPTY
            nextWords = emptyList()
            nextEmoji = emptyList()
            nextPhrase = null
            if (settings.nextWordPrediction && (translating || policy.nextWords)) {
                // In the background: with the model this reads the whole sentence.
                val lang = language
                val options = suggestOptions("", ctx)
                val emojiWords = ctx.sentence
                runner.run(
                    work = {
                        WordSuggestions("", s.nextWords(lang, ctx.previous, options = options), null, false, emoji = predictEmoji(emojiWords))
                    },
                    deliver = { result ->
                        if (generation == suggestionGeneration && wordContext == ctx) {
                            nextWords = result.candidates
                            nextEmoji = result.emoji
                            publish()
                            findPhrase(s, lang, ctx, options, generation)
                        }
                    },
                )
            }
        } else {
            nextWords = emptyList()
            nextEmoji = emptyList()
            nextPhrase = null
            val typed = ctx.current
            val lang = language
            val options = suggestOptions(typed, ctx)
            runner.run(
                work = {
                    if (lang == Language.ENGLISH) {
                        val r = s.english(typed, options)
                        // Emoji by meaning, for the sentence with the word as it will be.
                        val emoji = if (r.typedIsKnown || r.autoCorrect != null) predictEmoji(ctx.sentence + (r.autoCorrect ?: typed)) else emptyList()
                        r.copy(emoji = emoji)
                    } else {
                        s.bangla(typed, options = options).copy(emoji = predictEmoji(ctx.sentence + typed))
                    }
                },
                deliver = { result ->
                    if (generation == suggestionGeneration && wordContext.current == result.typed) {
                        wordSuggestions = result
                        publish()
                    }
                },
            )
        }
        return changed
    }

    /** After the next words are up: whether the model is sure of a whole phrase (it takes a few more runs). */
    private fun findPhrase(s: Suggester, lang: Language, ctx: WordContext, options: SuggestOptions, generation: Int) {
        val firsts = nextWords
        if (!options.useModel || firsts.isEmpty()) return
        runner.run(
            work = { WordSuggestions("", listOfNotNull(s.nextPhrase(lang, firsts, options)), null, false) },
            deliver = { result ->
                if (generation == suggestionGeneration && wordContext == ctx && result.candidates.isNotEmpty()) {
                    nextPhrase = result.candidates.first()
                    publish()
                }
            },
        )
    }

    /** Also on the number pad and while Avro is still composing the digits or the word টাকা. */
    private fun readAmounts(composition: Composition?): List<AmountWords.Offer> {
        if (!toolsAllowed || editorField.kind != FieldKind.TEXT) return emptyList()
        val text = editor.textBeforeCursor(CONTEXT_CHARS).toString()
        // "tk" is no Bangla word: Avro shows letters for it, so read it as the currency.
        val shown = composition?.takeIf { it.roman.lowercase() in AVRO_TAKA }?.bangla?.takeIf { text.endsWith(it) }
            ?: return AmountWords.offersFor(text, english = activeLayout == LayoutId.ENGLISH)
        return AmountWords.offersFor(text.dropLast(shown.length) + TAKA, english = false)
            .map { it.copy(replace = it.replace - TAKA.length + shown.length) }
    }

    /** Calculator and snippets, even with suggestions turned off. */
    private val toolsAllowed: Boolean
        get() = !typingInBox && policy.tools

    /** The strip; while styled typing is on, it starts with the style's name and ✕ to turn it off. */
    private fun buildStrip(): List<StripItem> {
        val items = stripItems()
        val style = textStyle ?: return items
        if (panel != Panel.NONE || searchPanel != null || translating || checking || finding) return items
        return listOf(StripItem("${style.sample} ✕", KeyAction.SetTextStyle(null), emphasized = true)) + items.take(2)
    }

    private fun stripItems(): List<StripItem> {
        searchPanel?.let { target ->
            // Search mode: cancel, the query (tap = search), and live emoji results.
            val query = searchBuffer.text
            val results = if (target == Panel.EMOJI && query.isNotBlank()) {
                emojiSearch(query.trim()).take(SEARCH_RESULTS).map { StripItem(it, KeyAction.InsertEmoji(it)) }
            } else {
                emptyList()
            }
            return listOf(
                StripItem("✕", KeyAction.EndSearch(keepQuery = false)),
                StripItem("🔍 ${query.ifEmpty { "Search…" }}", KeyAction.EndSearch(keepQuery = true), emphasized = true),
            ) + results
        }
        if (panel != Panel.NONE) return emptyList()
        selectedEntity?.let { return entityItems(it) }
        calculation?.let { c ->
            val insert = if (c.replace > 0) KeyAction.ReplaceBefore(c.replace, c.value) else KeyAction.PasteText(c.value)
            return listOf(StripItem("= ${c.value}", insert, emphasized = true))
        }
        if (amounts.isNotEmpty() && removeOffer == null) {
            return amounts.map { StripItem(it.text, KeyAction.ReplaceBefore(it.replace, it.text)) } + typingItems()
        }
        val words = typingItems()
        val paste = copiedItems()
        if (paste.isEmpty()) return words
        return paste + words.take(if (paste.size > 1) 1 else 2)
    }

    /** Whether WhatsApp is on this phone (the service knows). */
    var hasWhatsApp: () -> Boolean = { false }

    /** The phone number, link or email address selected in the app's text, or null. */
    private var selectedEntity: TextEntities.Entity? = null

    /** Looks at what is selected now. True when the strip has to change. */
    private fun readSelectedEntity(): Boolean {
        val length = editor.selectionEnd() - editor.selectionStart()
        val found = if (!settings.textActions || length !in 5..MAX_SELECTED_ENTITY) null else wholeSelection()?.let(TextEntities::whole)
        if (found == selectedEntity) return false
        selectedEntity = found
        return true
    }

    private fun entityItems(e: TextEntities.Entity): List<StripItem> = when (e.kind) {
        TextEntities.Kind.PHONE -> listOfNotNull(
            StripItem("📞 Call", KeyAction.OpenWith(OpenTarget.CALL, e.value), emphasized = true),
            StripItem("💬 Message", KeyAction.OpenWith(OpenTarget.MESSAGE, e.value)),
            TextEntities.whatsAppNumber(e.value)?.takeIf { hasWhatsApp() }
                ?.let { StripItem("WhatsApp", KeyAction.OpenWith(OpenTarget.WHATSAPP, it)) },
        )
        TextEntities.Kind.LINK -> listOf(StripItem("🔗 Open link", KeyAction.OpenWith(OpenTarget.LINK, e.value), emphasized = true))
        TextEntities.Kind.EMAIL -> listOf(StripItem("✉️ Write email", KeyAction.OpenWith(OpenTarget.EMAIL, e.value), emphasized = true))
        TextEntities.Kind.CODE -> emptyList()
    }

    /** What the strip holds for the text being typed: snippets, questions and word suggestions. */
    private fun typingItems(): List<StripItem> {
        val snippetItem = pendingSnippet?.let { shortcut ->
            snippetFor(shortcut)?.let { text ->
                val preview = text.replace('\n', ' ').let { if (it.length > 28) it.take(27) + "…" else it }
                StripItem("✎ $preview", KeyAction.ExpandSnippet(shortcut), emphasized = true)
            }
        }
        if (!suggestionsEnabled) return listOfNotNull(snippetItem)
        removeOffer?.let { (word, lang) -> return removeItems(word, lang) }
        offerToAdd?.let { (word, lang) ->
            return listOf(StripItem("+ Add “$word” to dictionary", KeyAction.AddToDictionary(word, lang), emphasized = true))
        }
        processor.composition?.let { c ->
            val emoji = emojiSuggestions(c.bangla).map { StripItem(it, KeyAction.InsertEmoji(it, afterWord = true)) }
            return listOfNotNull(snippetItem) + c.candidates.mapIndexed { i, text ->
                wordItem(text, KeyAction.CommitCandidate(text, verbatim = text == c.roman), emphasized = i == c.selected && snippetItem == null)
            } + emoji
        }
        if (snippetItem != null) return listOf(snippetItem)
        val typed = wordContext.current
        glided?.takeIf { it.word == typed }?.let { g ->
            return (listOf(g.word) + g.others).mapIndexed { i, w -> wordItem(w, KeyAction.CommitCandidate(w), emphasized = i == 0) }
        }
        if (typed.isEmpty()) {
            // At a sentence start (shift is on) the words are offered with a capital, as they'd be typed.
            val capital = activeLayout == LayoutId.ENGLISH && shift == ShiftState.ON
            val words = nextWords.map { if (capital) it.replaceFirstChar { c -> c.uppercaseChar() } else it }
            val emoji = nextEmoji.take(MAX_EMOJI)
            val phrase = nextPhrase?.let { if (capital) it.replaceFirstChar { c -> c.uppercaseChar() } else it }
            return words.take(if (emoji.isNotEmpty() || phrase != null) 2 else 3).map { wordItem(it, KeyAction.CommitCandidate(it)) } +
                listOfNotNull(phrase?.let { StripItem(it, KeyAction.CommitCandidate(it)) }) +
                emoji.map { StripItem(it, KeyAction.InsertEmoji(it, afterWord = false)) }
        }

        val s = wordSuggestions.takeIf { it.typed == typed }
        val auto = s?.autoCorrect
        val typedLabel = if (s != null && !s.typedIsKnown && auto != null) "“$typed”" else typed
        val items = ArrayList<StripItem>(3)
        items += wordItem(typed, KeyAction.CommitCandidate(typed, verbatim = true), emphasized = auto == null, label = typedLabel)
        val others = buildList {
            auto?.let { add(it) }
            (s ?: wordSuggestions).candidates.forEach { if (it != auto && it != typed) add(it) }
        }.distinct()
        // The typed word, the best suggestion, then the emoji that fit: the word's own, then the
        // ones that suit the sentence. The strip scrolls sideways when they don't all fit.
        val emoji = (emojiSuggestions(auto ?: typed) + (s?.emoji.orEmpty().takeIf { settings.emojiSuggestions } ?: emptyList()))
            .distinct().take(MAX_EMOJI)
        others.take(if (emoji.isNotEmpty()) 1 else 2).forEachIndexed { i, word ->
            items += wordItem(word, KeyAction.CommitCandidate(word), emphasized = auto != null && i == 0)
        }
        emoji.forEach { items += StripItem(it, KeyAction.InsertEmoji(it, afterWord = true)) }
        return items
    }

    /** A word in the strip: tap to use it, hold to remove it. */
    private fun wordItem(word: String, action: KeyAction, emphasized: Boolean = false, label: String = word) =
        StripItem(label, action, emphasized, longPress = KeyAction.AskRemoveSuggestion(word))

    /**
     * The strip while it asks about a held word. Only what the user taught the keyboard can be
     * removed; a word that is also in the dictionary stays there but loses what was learned.
     */
    private fun removeItems(word: String, language: Language): List<StripItem> {
        val s = suggester ?: return emptyList()
        if (!s.history.isLearned(language, word)) {
            val from = if (s.contacts.contains(word)) "is from your contacts" else "is a built-in word"
            return listOf(
                StripItem("“$word” $from", KeyAction.KeepSuggestion),
                StripItem("OK", KeyAction.KeepSuggestion, emphasized = true),
            )
        }
        val label = if (s.isBuiltIn(language, word) || s.contacts.contains(word)) "↺ Forget “$word”" else "🗑 Remove “$word”"
        return listOf(
            StripItem(label, KeyAction.RemoveSuggestion(word, language), emphasized = true),
            StripItem("Keep", KeyAction.KeepSuggestion),
        )
    }

    private fun emojiSuggestions(word: String): List<String> =
        if (settings.emojiSuggestions && word.length >= 2) emojiFor(word).take(2) else emptyList()

    // ------------------------------------------------------------------ layout, shift

    /** Selected text whose case Shift changed, to put back on Undo. */
    private class Recase(val original: String, val current: String)
    private var recase: Recase? = null

    /** The selected text when all of it can be read and replaced safely, or null. */
    private fun wholeSelection(): String? {
        if (typingInBox || editorField.isPassword || !editor.hasSelection() || editor.selectionStart() < 0) return null
        val text = editor.selectedText().toString()
        return text.takeIf { it.length == editor.selectionEnd() - editor.selectionStart() }
    }

    /** Shift with English text selected: the next case, still selected so it can be pressed again. */
    private fun recaseSelection(): Boolean {
        if (activeLayout != LayoutId.ENGLISH) return false
        val selected = wholeSelection() ?: return false
        val (text, case) = com.yeamin.jolpai.core.tools.LetterCase.next(selected) ?: return false
        val original = recase?.takeIf { it.current == selected }?.original ?: selected
        editor.replaceSelected(text)
        recase = Recase(original, text)
        // The key shows the new case, so a letter typed over the selection follows it.
        shift = if (case == com.yeamin.jolpai.core.tools.LetterCase.Case.LOWER) ShiftState.OFF else ShiftState.ON
        shiftIsAutomatic = false
        lastShiftTap = Long.MIN_VALUE
        return true
    }

    private fun undoRecase(): Boolean {
        val r = recase ?: return false
        if (wholeSelection() != r.current) return false
        editor.replaceSelected(r.original)
        recase = null
        shift = ShiftState.OFF
        shiftIsAutomatic = false
        return true
    }

    /** The selected text with [mark] around it, or null when typing [mark] should just replace it. */
    private fun wrapped(mark: String): String? {
        if (mark.length != 1 || mark[0].isLetterOrDigit() || editorField.kind != FieldKind.TEXT) return null
        return wholeSelection()?.let { com.yeamin.jolpai.core.tools.SelectionWrap.wrap(mark, it) }
    }

    private fun wrapSelection(mark: String): Boolean {
        val text = wrapped(mark) ?: return false
        endComposing()
        editor.commit(text) // the cursor goes after the closing mark, ready to type on
        return true
    }

    // ------------------------------------------------------------------ a layout for each app

    private val KeyboardSettings.layoutPerApp: Boolean get() = rememberLastLayout && rememberLayoutPerApp

    private fun layoutForApp(): LayoutId? =
        if (!settings.layoutPerApp) null else currentApp?.let { appLayouts[it] }?.takeIf { it in settings.enabledLayouts }

    /**
     * Remembers the layout being used in this app: when it is picked, and when something is typed
     * (so an app used without ever switching keeps its layout after a switch elsewhere). Not for
     * fields that open in English by themselves, the keyboard's own boxes or private fields.
     */
    private fun noteAppLayout() {
        val app = currentApp ?: return
        if (!settingsLoaded || !settings.layoutPerApp || typingInBox || editorField.isSensitive || editorField.kind != FieldKind.TEXT) return
        if (appLayouts[app] == activeLayout) return
        appLayouts[app] = activeLayout
        onAppLayoutChosen?.invoke(app, activeLayout)
    }

    private fun onShift() {
        if (recaseSelection()) return
        val now = clock()
        val doubleTap = lastShiftTap != Long.MIN_VALUE && now - lastShiftTap <= DOUBLE_TAP_MS
        shift = when {
            shift == ShiftState.LOCKED -> ShiftState.OFF
            shift == ShiftState.ON && !shiftIsAutomatic && doubleTap -> ShiftState.LOCKED
            shift == ShiftState.ON -> ShiftState.OFF
            else -> ShiftState.ON
        }
        shiftIsAutomatic = false
        lastShiftTap = now
    }

    private fun selectLayout(id: LayoutId) {
        val composition = processor.composition
        if (composition != null) {
            val previous = banglaContextBefore()
            processor.finishComposing(editor)
            learnAvro(composition, composition.bangla, previous)
        }
        processor.reset()
        if (id != userLayout) lastLayout = userLayout
        userLayout = id
        activeLayout = id
        page = KeyboardPage.LETTERS
        shift = ShiftState.OFF
        shiftIsAutomatic = false
        rejectedWord = null
        onLayoutChosen?.invoke(id)
        noteAppLayout()
        refreshSuggestions(force = true)
    }

    /** Email, URL and password fields expect Latin text, so they open in English. */
    private fun layoutForField(f: FieldInfo): LayoutId =
        if (f.isPassword || f.kind == FieldKind.EMAIL || f.kind == FieldKind.URI) LayoutId.ENGLISH else userLayout

    /**
     * Turns shift on at the start of a sentence (English letters only), and off again when
     * it no longer applies. Returns true if the shift state changed.
     *
     * Never for Avro: upper and lower case are different Bangla letters there (t ত, T ট).
     */
    private fun updateAutoShift(): Boolean {
        if (shift == ShiftState.LOCKED) return false
        if (shift == ShiftState.ON && !shiftIsAutomatic) return false
        val wanted = settings.autoCapitalize &&
            activeLayout == LayoutId.ENGLISH &&
            page == KeyboardPage.LETTERS &&
            !editorField.isPassword &&
            !editor.hasSelection() &&
            editor.isCapsModeAtCursor()
        val before = shift
        if (wanted) {
            shift = ShiftState.ON
            shiftIsAutomatic = true
        } else if (shiftIsAutomatic) {
            shift = ShiftState.OFF
            shiftIsAutomatic = false
        }
        return shift != before
    }

    private fun publish() {
        refreshNextChars()
        _state.value = buildState()
    }

    // Predictive touch: next-letter probabilities for the word being typed, computed in the
    // background and cached per word prefix. Off in password fields and on symbol pages.
    private var nextChars: NextChars? = null
    private var nextCharsKey: String? = null

    private fun refreshNextChars() {
        val predictor = suggester?.nextChars
        val allowed = predictor != null && settings.predictiveTouch && page == KeyboardPage.LETTERS &&
            panel == Panel.NONE && !typingInBox && policy.predictTouch
        if (!allowed) {
            nextChars = null
            nextCharsKey = null
            return
        }
        val script: TypingScript
        val prefix: String
        var sentence: List<String> = emptyList()
        when (activeLayout) {
            LayoutId.ENGLISH -> {
                script = TypingScript.ENGLISH
                val ctx = WordContext.english(editor.textBeforeCursor(CONTEXT_CHARS))
                prefix = ctx.current
                if (modelEnabled) sentence = ctx.sentence
            }
            LayoutId.AVRO -> {
                script = TypingScript.AVRO
                prefix = processor.composition?.roman.orEmpty()
            }
            LayoutId.NATIONAL, LayoutId.PROBHAT -> {
                script = TypingScript.NATIONAL
                prefix = WordContext.bangla(editor.textBeforeCursor(CONTEXT_CHARS)).current
            }
        }
        val useModel = script == TypingScript.ENGLISH && modelEnabled
        val key = "${script.name}:$prefix" + if (useModel) "|" + sentence.joinToString(" ") else ""
        if (key == nextCharsKey) return
        nextCharsKey = key
        nextChars = null // never use a prediction for a different prefix
        touchRunner.run(work = { predictor!!.predict(script, prefix, sentence, useModel) }) { result ->
            if (nextCharsKey == key) {
                nextChars = result
                _state.value = buildState()
            }
        }
    }

    private fun layoutFactory(s: KeyboardSettings) = LayoutFactory(s.enabledLayouts, s.numberRow, s.keyLook)

    private fun buildState() = KeyboardUiState(
        layout = layouts.build(activeLayout, page, shift != ShiftState.OFF, editorField),
        layoutId = activeLayout,
        page = page,
        shift = shift,
        field = editorField,
        composition = processor.composition,
        strip = buildStrip(),
        panel = panel,
        selecting = selecting,
        cursorSwipe = settings.cursorSwipe,
        spaceLanguageSwipe = settings.keyLook == com.yeamin.jolpai.core.settings.KeyLook.RIDMIK && settings.enabledLayouts.size > 1,
        enabledLayouts = settings.enabledLayouts,
        lastLayout = lastLayout?.takeIf { it != activeLayout && it in settings.enabledLayouts },
        trackpadVertical = settings.trackpadVertical,
        longPressMs = settings.longPressMs.toLong(),
        gestures = GestureDispatcher(settings.gestures, BuiltIns(settings.cursorSwipe, settings.doubleSpacePeriod)).takeIf { settings.gestures.enabled && !editorField.isPassword },
        enterHold = EnterHold.fromSettings(settings.gestures, settings.enterHoldEmoji, settings.enterHoldSelect, settings.enterHoldMs.toLong(), activeLayout)
            .takeIf { !editorField.isPassword && !typingInBox },
        emojiTab = emojiTab.takeIf { panel == Panel.EMOJI },
        nextChars = nextChars,
        glide = glideAllowed,
        touchCalibration = settings.touchCalibration && !editorField.isSensitive,
        search = searchPanel,
        searchQuery = if (searchPanel != null) searchBuffer.text else "",
        find = if (finding) findUi() else null,
        check = if (checking) CheckUi(checkIssues, checkStale, checkFixed, checkEmpty, checkText) else null,
        translate = if (translating) {
            val source = translateBuffer.text
            TranslateUi(source, translateToBangla, translatedText.takeIf { translatedSource == source }, translateIssues(source))
        } else {
            null
        },
        panelQuery = panelQueries[panel].orEmpty(),
        toolbar = settings.toolbar,
        panelsAbove = settings.panelPlacement == com.yeamin.jolpai.core.settings.PanelPlacement.ABOVE,
        voiceLanguageTag = when (settings.voiceLanguage) {
            VoiceLanguage.AUTO -> if (activeLayout == LayoutId.ENGLISH) "en-US" else "bn-BD"
            else -> settings.voiceLanguage.storageKey
        },
        emojiSkinTone = settings.emojiSkinTone,
        textStyle = textStyle,
    )

    private companion object {
        /** Panels that a second "open" closes again. */
        /** The swiped word and the other words offered for it. */
        const val GLIDE_CHOICES = 4
        const val TAKA = "টাকা"
        val AVRO_TAKA = setOf("tk", "taka")
        val TOGGLE_PANELS = setOf(Panel.EMOJI, Panel.CLIPBOARD)

        const val DOUBLE_TAP_MS = 350L
        const val CONTEXT_CHARS = 128
        /** Most emoji shown in the suggestion strip next to the words. */
        const val MAX_EMOJI = 3

        /** How long a copy stays on offer, and how much of it the chip shows. */
        const val COPIED_OFFER_MS = 60_000L
        const val COPIED_PREVIEW = 24
        val WHITESPACE = Regex("\\s+")

        /** Text read on each side of the cursor for the Enter slide (enough for several lines). */
        const val SLIDE_CHARS = 4000
        const val SEARCH_RESULTS = 16

        /** Characters read on each side of the cursor for find and replace. */
        const val FIND_WINDOW = 50_000

        /** A longer selection isn't taken as the word to find. */
        const val FIND_FROM_SELECTION = 60

        /** Selections longer than this are not looked at for a phone number or link. */
        const val MAX_SELECTED_ENTITY = 500

        /** Characters read on each side of the cursor for the Check card. */
        const val CHECK_WINDOW = 1500
    }
}
