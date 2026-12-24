package com.yeamin.jolpai.ui

import android.os.Build
import com.yeamin.jolpai.suggest.ContactNames
import android.content.ClipData
import android.content.ClipDescription
import android.content.ClipboardManager
import android.content.Intent
import android.content.res.Configuration
import android.graphics.Bitmap
import android.inputmethodservice.InputMethodService
import android.net.Uri
import android.os.SystemClock
import android.view.View
import android.view.inputmethod.EditorInfo
import android.view.inputmethod.InputMethodManager
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.core.view.inputmethod.EditorInfoCompat
import androidx.core.view.inputmethod.InputConnectionCompat
import androidx.core.view.inputmethod.InputContentInfoCompat
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleOwner
import androidx.lifecycle.LifecycleRegistry
import androidx.lifecycle.ViewModelStore
import androidx.lifecycle.ViewModelStoreOwner
import androidx.lifecycle.setViewTreeLifecycleOwner
import androidx.lifecycle.setViewTreeViewModelStoreOwner
import androidx.savedstate.SavedStateRegistry
import androidx.savedstate.SavedStateRegistryController
import androidx.savedstate.SavedStateRegistryOwner
import androidx.savedstate.setViewTreeSavedStateRegistryOwner
import com.yeamin.jolpai.clipboard.ClipboardPanel
import com.yeamin.jolpai.clipboard.ClipboardPanelActions
import com.yeamin.jolpai.clipboard.ClipboardRepository
import com.yeamin.jolpai.clipboard.ClipboardWatcher
import com.yeamin.jolpai.clipboard.PanelColors
import com.yeamin.jolpai.core.BackgroundWork
import com.yeamin.jolpai.core.KeyboardController
import com.yeamin.jolpai.core.touch.TouchCalibration
import androidx.core.content.edit
import com.yeamin.jolpai.core.KeyboardUiState
import com.yeamin.jolpai.core.TranslateUi
import com.yeamin.jolpai.core.SuggestionRunner
import com.yeamin.jolpai.core.editor.EditorSession
import com.yeamin.jolpai.core.field.FieldClassifier
import com.yeamin.jolpai.core.model.EditCommand
import com.yeamin.jolpai.core.model.HostCommand
import com.yeamin.jolpai.core.model.KeyAction
import com.yeamin.jolpai.core.model.OpenTarget
import com.yeamin.jolpai.core.model.Panel
import com.yeamin.jolpai.core.settings.KeyboardSettings
import com.yeamin.jolpai.core.settings.OneHanded
import com.yeamin.jolpai.core.settings.KeyboardSettingsRepository
import com.yeamin.jolpai.core.settings.VoiceLanguage
import com.yeamin.jolpai.core.suggest.SuggestionResources
import com.yeamin.jolpai.core.theme.ThemeRepository
import com.yeamin.jolpai.theme.KeyboardTheme
import com.yeamin.jolpai.data.ClipEntity
import com.yeamin.jolpai.data.EmojiDao
import com.yeamin.jolpai.data.EmojiUsageEntity
import com.yeamin.jolpai.emoji.EmojiData
import com.yeamin.jolpai.media.Gif
import com.yeamin.jolpai.media.GifCache
import com.yeamin.jolpai.media.GifException
import com.yeamin.jolpai.media.Sticker
import com.yeamin.jolpai.media.StickerStore
import com.yeamin.jolpai.voice.VoiceAvailability
import com.yeamin.jolpai.voice.VoiceState
import com.yeamin.jolpai.voice.VoiceTyping
import dagger.hilt.android.AndroidEntryPoint
import javax.inject.Inject
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

/**
 * The system keyboard. Android binds to this service when Jolpai is the selected input method.
 *
 * It owns the glue between Android and the pure-Kotlin [KeyboardController]:
 * field info in, key actions in, UI state out. Typing never waits on storage or dictionaries:
 * settings and dictionaries load in the background, English/National suggestions are
 * computed off the main thread, and learning is written to disk asynchronously.
 *
 * It is also the lifecycle owner for the Compose panels shown inside the keyboard window
 * (an input method service is not an Activity, so it provides these itself), and it
 * runs the parts that need Android: clipboard capture, voice, image sending, emoji fonts.
 */
@AndroidEntryPoint
class JolpaiImeService : InputMethodService(), LifecycleOwner, SavedStateRegistryOwner, ViewModelStoreOwner {

    @Inject lateinit var settingsRepository: KeyboardSettingsRepository
    @Inject lateinit var suggestionResources: SuggestionResources
    @Inject lateinit var clipboardRepository: ClipboardRepository
    @Inject lateinit var emojiDao: EmojiDao
    @Inject lateinit var themeRepository: ThemeRepository

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)
    private val editor = EditorSession(connection = { currentInputConnection })
    private lateinit var controller: KeyboardController
    private lateinit var clipboardWatcher: ClipboardWatcher
    private lateinit var voice: VoiceTyping

    private var container: KeyboardContainer? = null
    private var renderJob: Job? = null
    private var suggestionJob: Job? = null
    private var lastPanel = Panel.NONE

    @Volatile private var settings = KeyboardSettings()
    @Volatile private var snippets: Map<String, String> = emptyMap()
    @Volatile private var emojiData: EmojiData? = null
    @Volatile private var customThemes: List<KeyboardTheme> = emptyList()
    private var builtAppearance: Any? = null
    private val feedback by lazy { KeyFeedback(this) { settings } }

    private val voiceAvailability = MutableStateFlow<VoiceAvailability?>(null)
    private val stickerStore by lazy { StickerStore(this) }
    private val gifCache by lazy { GifCache(this) }
    private val recentGifs by lazy { RecentGifs(this) }

    /** The search that led to the GIFs on screen ("" for trending), sent with a share. */
    private var lastGifQuery = ""
    private lateinit var recentEmoji: StateFlow<List<String>>
    private lateinit var favoriteEmoji: StateFlow<List<String>>

    /** Counts each time the keyboard comes on screen, so the emoji panel's Recent row refreshes then. */
    private val timesShown = mutableIntStateOf(0)

    // ------------------------------------------------------------------ lifecycle for Compose

    private val lifecycleRegistry = LifecycleRegistry(this)
    private val savedStateController = SavedStateRegistryController.create(this)
    override val lifecycle: Lifecycle get() = lifecycleRegistry
    override val savedStateRegistry: SavedStateRegistry get() = savedStateController.savedStateRegistry
    override val viewModelStore = ViewModelStore()

    /** Computes suggestions on a background thread; only the newest request is delivered. */
    private val backgroundRunner = SuggestionRunner { work, deliver ->
        suggestionJob?.cancel()
        suggestionJob = scope.launch {
            val result = withContext(Dispatchers.Default) { traced("Jolpai.suggest") { work() } }
            deliver(result)
        }
    }

    // Predictive touch: next-letter predictions run here, apart from suggestions, newest only.
    private var touchJob: Job? = null
    private val touchRunner = object : BackgroundWork {
        override fun <T> run(work: () -> T, deliver: (T) -> Unit) {
            touchJob?.cancel()
            touchJob = scope.launch {
                val result = withContext(Dispatchers.Default) { work() }
                deliver(result)
            }
        }
    }

    // The check card's next-word-model pass: its own job, so touch predictions never cancel it.
    private var checkJob: Job? = null
    private val checkRunner = object : BackgroundWork {
        override fun <T> run(work: () -> T, deliver: (T) -> Unit) {
            checkJob?.cancel()
            checkJob = scope.launch {
                val result = withContext(Dispatchers.Default) { work() }
                deliver(result)
            }
        }
    }

    /** Emoji by meaning; built once both the next-word model and the emoji data are loaded. */
    @Volatile private var emojiPredictor: com.yeamin.jolpai.suggest.EmojiPredictor? = null

    private fun buildEmojiPredictor() {
        val model = suggestionResources.englishModel ?: return
        val data = emojiData ?: return
        val usable = data.all.filter { it.group != com.yeamin.jolpai.emoji.EmojiGroup.FLAGS }.map { it.value }.toSet()
        emojiPredictor = com.yeamin.jolpai.suggest.EmojiPredictor(model, data.englishKeywords.filterKeys { it in usable }.toList())
    }

    /** Where this user touches each key; kept in a private preferences file, never backed up. */
    private val touchCalibration = TouchCalibration()
    private val touchPrefs by lazy { getSharedPreferences(TOUCH_PREFS, MODE_PRIVATE) }

    private fun saveTouchCalibration() {
        touchPrefs.edit { putString(KEY_CALIBRATION, touchCalibration.encode()) }
    }

    // ------------------------------------------------------------------ emoji fonts

    /**
     * Whether [emoji] can be shown: this phone's font draws it, or (on an older phone that lacks
     * the newer emoji) the small bundled font does.
     */
    private fun canDraw(emoji: String): Boolean = EmojiFont.canShow(this, emoji)

    // The keyboard, its panels and popups keep the same proportions on every phone (see UniformScale).
    // The service lives through folds, rotations and Display size changes, so the scaled resources
    // follow the system's current ones instead of being fixed once at start.
    private val scaledResources = UniformScale.Follower()

    override fun getResources(): android.content.res.Resources =
        scaledResources.resourcesFor(super.getResources()) { createConfigurationContext(it) }

    override fun onCreate() = traced("Jolpai.imeCreate") { createService() }

    private fun createService() {
        super.onCreate() // Hilt injects here
        scope.launch { clipboardRepository.addPacksOnce() } // ready-made snippet packs, once
        savedStateController.performAttach()
        savedStateController.performRestore(null)
        lifecycleRegistry.handleLifecycleEvent(Lifecycle.Event.ON_RESUME)

        controller = KeyboardController(
            appEditor = editor,
            clock = SystemClock::uptimeMillis,
            suggester = suggestionResources.suggester,
            runner = backgroundRunner,
            touchRunner = touchRunner,
            checkRunner = checkRunner,
            avroEngine = suggestionResources.phonetic,
            snippetFor = { shortcut -> snippets[shortcut] },
            emojiFor = { word ->
                emojiData?.suggestionsFor(word).orEmpty().filter { canDraw(it.value) }.map { it.withTone(settings.emojiSkinTone) }
            },
            emojiSearch = { query ->
                emojiData?.search(query).orEmpty().filter { canDraw(it.value) }.map { it.withTone(settings.emojiSkinTone) }
            },
            emojiHint = { words ->
                com.yeamin.jolpai.suggest.EmojiHints.forWords(words).filter { canDraw(it) }
                    .map { e -> emojiData?.find(e)?.withTone(settings.emojiSkinTone) ?: e }
            },
            emojiMeaning = { words ->
                suggestionResources.suggester.banglaEmoji(words).filter { canDraw(it) }
                    .map { e -> emojiData?.find(e)?.withTone(settings.emojiSkinTone) ?: e }
            },
            emojiPredict = { words ->
                emojiPredictor?.predict(words, limit = 3).orEmpty().filter { canDraw(it) }
                    .map { e -> emojiData?.find(e)?.withTone(settings.emojiSkinTone) ?: e }
            },
        )
        touchCalibration.decode(touchPrefs.getString(KEY_CALIBRATION, "").orEmpty())
        controller.onLayoutChosen = { id -> scope.launch { settingsRepository.setLastLayout(id) } }
        controller.onAppLayoutChosen = { app, id -> scope.launch { settingsRepository.setAppLayout(app, id) } }
        controller.onEmojiUsed = ::recordEmoji
        controller.stats = com.yeamin.jolpai.core.stats.TypingStats(this) // counts only, shown in Typing stats
        // Cut / copy / paste inside the translate and search boxes use the phone's clipboard directly.
        controller.boxClipboard = object : com.yeamin.jolpai.core.BoxClipboard {
            private val clipboard get() = getSystemService(android.content.ClipboardManager::class.java)
            override fun copy(text: String) {
                clipboard?.setPrimaryClip(android.content.ClipData.newPlainText("Jolpai", text))
            }
            override fun paste(): String? = runCatching {
                clipboard?.primaryClip?.takeIf { it.itemCount > 0 }?.getItemAt(0)?.coerceToText(this@JolpaiImeService)?.toString()
            }.getOrNull()
        }
        controller.onHostCommand = ::handleHost
        controller.hasWhatsApp = { whatsAppPackage() != null }
        scope.launch {
            settingsRepository.settings.collect {
                settings = it
                if (it.touchCalibrationReset != touchPrefs.getLong(KEY_RESET_SEEN, 0L)) {
                    touchCalibration.clear()
                    touchPrefs.edit { putLong(KEY_RESET_SEEN, it.touchCalibrationReset).putString(KEY_CALIBRATION, "") }
                }
                controller.updateSettings(it)
                refreshContactNames()
                noteTypingApp(typingPackage) // a Chameleon theme just chosen needs the app's colour
                rebuildIfAppearanceChanged()
            }
        }
        scope.launch {
            themeRepository.customThemes.collect {
                customThemes = it
                rebuildIfAppearanceChanged()
            }
        }
        scope.launch {
            clipboardRepository.snippets.collect { list ->
                snippets = list.mapNotNull { s -> s.shortcut?.let { it to s.text } }.toMap()
            }
        }
        recentEmoji = emojiDao.observeRecent(RECENT_EMOJI).map { l -> l.map { it.emoji } }
            .stateIn(scope, SharingStarted.Eagerly, emptyList())
        favoriteEmoji = emojiDao.observeFavorites().map { l -> l.map { it.emoji } }
            .stateIn(scope, SharingStarted.Eagerly, emptyList())

        // Avro rules first (needed for the first Bangla key press), then history, dictionaries, emoji.
        scope.launch(Dispatchers.Default) {
            beginAsyncTrace("Jolpai.loadDictionaries", 0)
            traced("Jolpai.loadAvro") { controller.preloadAvro() }
            suggestionResources.loadAll { scope.launch { controller.onSuggestionDataLoaded() } }
            emojiData = traced("Jolpai.loadEmoji") { EmojiData.load() }
            buildEmojiPredictor()
            // So the first opening of the emoji panel doesn't stop to check each emoji's picture.
            emojiData?.let { d -> traced("Jolpai.prewarmEmoji") { EmojiFont.prewarm(this@JolpaiImeService, d.all.map { it.value }) } }
            endAsyncTrace("Jolpai.loadDictionaries", 0)
            scope.launch { controller.onSuggestionDataLoaded() }
        }

        clipboardWatcher = ClipboardWatcher(this, clipboardRepository, scope) {
            ClipboardWatcher.Policy(
                enabled = settings.clipboardHistory,
                saveImages = settings.clipboardImages,
                retention = settings.clipboardRetention,
                inSensitiveField = controller.state.value.field.isSensitive,
            )
        }
        clipboardWatcher.start()
        clipboard?.addPrimaryClipChangedListener(copiedListener)
        scope.launch { clipboardRepository.prune(settings.clipboardRetention) }

        voice = VoiceTyping(
            context = this,
            onPartial = { controller.onKey(KeyAction.VoicePartial(it)) },
            onFinal = { controller.onKey(KeyAction.VoiceFinal(it)) },
        )
        // Keep the voice bar in step with the recogniser (listening, words, level, errors).
        scope.launch { voice.state.collect { if (inlineVoice) renderVoiceBar() } }
    }

    private val clipboard get() = getSystemService(android.content.ClipboardManager::class.java)
    private val copiedListener = android.content.ClipboardManager.OnPrimaryClipChangedListener { offerCopiedText(justCopied = true) }

    /**
     * Hands the clipboard's text to the suggestion bar's paste chip. Apps that mark a copy
     * sensitive (password managers, banking apps) are left out. Before Android 8 a copy's age
     * isn't known, so only copies seen as they happen are offered.
     */
    private fun offerCopiedText(justCopied: Boolean) {
        if (!settings.suggestCopiedText) return
        val clip = runCatching { clipboard?.primaryClip }.getOrNull()
        val copiedAt = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) clip?.description?.timestamp ?: 0L else 0L
        if (copiedAt == 0L && !justCopied && clip != null) return
        val text = clip?.takeIf { it.itemCount > 0 && !ClipboardWatcher.isSensitive(it.description) }
            ?.getItemAt(0)?.text?.toString()
        val now = System.currentTimeMillis()
        controller.onCopiedText(text, id = if (copiedAt != 0L) copiedAt else now, ageMs = if (copiedAt != 0L) now - copiedAt else 0L)
    }

    private var contactsJob: Job? = null
    private var contactsReadAt = 0L

    /**
     * Keeps contact names in step with the setting and the permission: read when first wanted and
     * again after a while (new contacts), dropped as soon as they are no longer wanted.
     */
    private fun refreshContactNames() {
        val suggester = suggestionResources.suggester
        if (!settings.contactNames || !ContactsReader.isAllowed(this)) {
            contactsJob?.cancel()
            contactsReadAt = 0L
            if (suggester.contacts !== ContactNames.EMPTY) {
                suggester.contacts = ContactNames.EMPTY
                controller.onSuggestionDataLoaded()
            }
            return
        }
        val now = SystemClock.elapsedRealtime()
        if (contactsJob?.isActive == true || (contactsReadAt != 0L && now - contactsReadAt < CONTACTS_REREAD_MS)) return
        contactsJob = scope.launch {
            suggester.contacts = withContext(Dispatchers.IO) { ContactsReader.read(this@JolpaiImeService) }
            contactsReadAt = now
            controller.onSuggestionDataLoaded()
        }
    }

    override fun onCreateInputView(): View = traced("Jolpai.createInputView") { createInputView() }

    private fun createInputView(): View {
        window.window?.decorView?.let { decor ->
            decor.setViewTreeLifecycleOwner(this)
            decor.setViewTreeSavedStateRegistryOwner(this)
            decor.setViewTreeViewModelStoreOwner(this)
        }
        val palette = KeyboardPalette.from(this, currentTheme())
        tintNavigationBar(palette)
        val view = KeyboardContainer(
            context = this,
            onAction = ::handleAction,
            servicePanel = { panel, colors, state -> ServicePanel(panel, colors, state) },
            palette = palette,
            options = layoutOptions(),
            feedback = feedback,
            onModeChange = ::onModeChange,
            touchCalibration = touchCalibration,
            onVoice = ::onVoiceCommand,
            onTranslateDownload = { translator().download() },
            onAiCheck = ::runAiCheck,
        )
        container = view
        if (inlineViews.isNotEmpty()) view.showInline(inlineViews)
        translateWatch?.let { view.setTranslateStatus(translator().status.value) }
        if (inlineVoice) renderVoiceBar()
        builtAppearance = appearanceKey()
        renderJob?.cancel()
        renderJob = scope.launch {
            controller.state.collect { s ->
                traced("Jolpai.render") { view.render(s) }
                onPanelShown(s)
                onTranslateState(s.translate)
                onCheckState(s.check)
            }
        }
        return view
    }

    // ------------------------------------------------------------------ on-device AI proofreading

    private var aiProofreader: AiProofreader? = null
    private var aiStatus: AiStatus? = null
    private var checkOpen = false

    private fun ai(): AiProofreader = aiProofreader ?: AiProofreader(this).also { aiProofreader = it }

    /** When the Check card opens, offer ✨ AI if this phone has on-device AI and the text is English. */
    private fun onCheckState(check: com.yeamin.jolpai.core.CheckUi?) {
        val open = check != null
        if (open == checkOpen) return
        checkOpen = open
        if (!open) {
            container?.setAi(CheckCardView.Ai.Hidden)
            return
        }
        if (!mostlyEnglish(check?.text.orEmpty())) return
        ai().status { st ->
            aiStatus = st
            if (!checkOpen) return@status
            container?.setAi(
                when (st) {
                    AiStatus.AVAILABLE -> CheckCardView.Ai.Ready(needsDownload = false)
                    AiStatus.DOWNLOADABLE, AiStatus.DOWNLOADING -> CheckCardView.Ai.Ready(needsDownload = true)
                    AiStatus.UNAVAILABLE -> CheckCardView.Ai.Hidden
                },
            )
        }
    }

    /** Proofreads the end of [text] (the model takes ~256 tokens); downloads the model first if needed. */
    private fun runAiCheck(text: String) {
        val part = text.takeLast(AiProofreader.MAX_CHARS).let { t ->
            if (t.length < text.length) t.substring((t.indexOfFirst { it in ".!?\n" } + 1).coerceAtMost(t.length)) else t
        }.trim()
        if (part.isEmpty()) return
        container?.setAi(CheckCardView.Ai.Working)
        val run = {
            ai().proofread(part) { result ->
                if (!checkOpen) return@proofread
                container?.setAi(
                    when {
                        result == null -> CheckCardView.Ai.Failed
                        result.trim() == part -> CheckCardView.Ai.NothingToChange
                        else -> CheckCardView.Ai.Suggestion(part, result.trim())
                    },
                )
            }
        }
        if (aiStatus == AiStatus.AVAILABLE) run() else ai().download { ok -> if (ok) { aiStatus = AiStatus.AVAILABLE; run() } else container?.setAi(CheckCardView.Ai.Failed) }
    }

    private fun mostlyEnglish(text: String): Boolean {
        val latin = text.count { it in 'a'..'z' || it in 'A'..'Z' }
        val bangla = text.count { it in '\u0980'..'\u09FF' }
        return latin >= 3 && latin > bangla
    }

    // ------------------------------------------------------------------ translate

    private var offlineTranslator: OfflineTranslator? = null
    private var translateWatch: kotlinx.coroutines.Job? = null
    private val translateHandler = android.os.Handler(android.os.Looper.getMainLooper())
    private var translateKey: String? = null
    private var translateSeq = 0

    private fun translator(): OfflineTranslator = offlineTranslator ?: OfflineTranslator().also { offlineTranslator = it }

    /** Keeps the translate card's status current and translates the typed text as it changes. */
    private fun onTranslateState(t: TranslateUi?) {
        if (t == null) {
            translateHandler.removeCallbacksAndMessages(null)
            translateKey = null
            container?.setTranslateBusy(false)
            return
        }
        if (translateWatch == null) {
            val tr = translator()
            tr.refresh()
            translateWatch = scope.launch {
                tr.status.collect { st ->
                    container?.setTranslateStatus(st)
                    if (st == TranslateStatus.READY) requestTranslation(force = true)
                }
            }
        }
        requestTranslation(force = false)
    }

    /**
     * Translates the box's text a moment after typing pauses (220 ms), so fast typing isn't
     * translated letter by letter; an older answer that arrives late is ignored.
     */
    private fun requestTranslation(force: Boolean) {
        val t = controller.state.value.translate ?: return
        val key = "${t.toBangla}|${t.source}"
        if (!force && key == translateKey) return
        translateKey = key
        translateHandler.removeCallbacksAndMessages(null)
        val seq = ++translateSeq
        if (t.source.isBlank()) {
            container?.setTranslateBusy(false)
            return
        }
        if (t.translation != null && !force) return
        container?.setTranslateBusy(true)
        translateHandler.postDelayed({
            translator().translate(t.source, t.toBangla) { result ->
                if (seq != translateSeq) return@translate
                container?.setTranslateBusy(false)
                controller.setTranslation(t.source, result)
            }
        }, TRANSLATE_PAUSE_MS)
    }

    // ------------------------------------------------------------------ appearance

    /**
     * The chosen theme, or on a festival day (with "Festival themes" on, and no theme picked
     * since it began) that day's theme. A
     * time-of-day theme comes with the colours of this moment, so [appearanceKey] changes (and the
     * keyboard is rebuilt when it next opens) as the day goes on.
     */
    private fun currentTheme(): KeyboardTheme {
        com.yeamin.jolpai.theme.Festivals.active(java.time.LocalDate.now(), settings.festivalThemes, settings.skippedFestivals)
            ?.let { return it.theme }
        val chosen = ThemeRepository.resolve(settings.themeId, customThemes, KeyboardPalette.isNight(this))
        val now = com.yeamin.jolpai.theme.LiveThemes.at(chosen, java.time.LocalTime.now())
        if (now.live !is com.yeamin.jolpai.theme.LiveStyle.AppColour) return now
        // Chameleon: the colour of the app being typed in. Until a new app's colour is worked out,
        // the last one stays, so the keyboard doesn't flash grey in between.
        val pkg = typingPackage
        if (pkg != null && AppColours.known(pkg)) lastAppColour = AppColours.cached(pkg)
        return com.yeamin.jolpai.theme.AppTint.apply(now, lastAppColour)
    }

    /** The app the keyboard is typing into, for Chameleon themes. */
    private var typingPackage: String? = null
    private var lastAppColour: Int? = null

    /**
     * Notes the app being typed in. With a Chameleon theme, an app seen for the first time has its
     * icon colour worked out off the main thread (a few ms), then the keyboard takes it on.
     */
    private fun noteTypingApp(pkg: String?) {
        typingPackage = pkg
        if (pkg == null || AppColours.known(pkg)) return
        if (ThemeRepository.resolve(settings.themeId, customThemes, false).live !is com.yeamin.jolpai.theme.LiveStyle.AppColour) return
        scope.launch {
            withContext(Dispatchers.Default) { AppColours.colourNow(this@JolpaiImeService, pkg) }
            if (typingPackage == pkg) rebuildIfAppearanceChanged()
        }
    }

    private fun layoutOptions(): KeyboardContainer.LayoutOptions {
        val landscape = resources.configuration.orientation == Configuration.ORIENTATION_LANDSCAPE
        val percent = if (landscape) settings.heightLandscape else settings.heightPortrait
        return KeyboardContainer.LayoutOptions(
            heightScale = percent / 100f,
            oneHanded = settings.oneHanded,
            floating = settings.floating,
            floatX = settings.floatX,
            floatY = settings.floatY,
            keyFont = settings.keyFont,
            banglaKeyFont = settings.banglaKeyFont,
            customFontVersion = settings.customKeyFontVersion,
            split = when (settings.splitKeys) {
                com.yeamin.jolpai.core.settings.SplitKeys.OFF -> false
                com.yeamin.jolpai.core.settings.SplitKeys.LANDSCAPE -> landscape
                com.yeamin.jolpai.core.settings.SplitKeys.ALWAYS -> true
            },
        )
    }

    /** What the input view was built with; the position of a floating keyboard is left out. */
    private fun appearanceKey(): Any = listOf(currentTheme(), layoutOptions().copy(floatX = 0f, floatY = 0f))

    /** Rebuilds the keyboard right away when the theme, size or mode changes. */
    private fun rebuildIfAppearanceChanged() {
        feedback.prepareSounds() // a newly chosen sound pack is ready for the next key press
        if (container == null || builtAppearance == appearanceKey()) return
        setInputView(onCreateInputView())
    }

    private fun onModeChange(change: KeyboardContainer.ModeChange) {
        scope.launch {
            when (change) {
                is KeyboardContainer.ModeChange.SetOneHanded -> settingsRepository.setOneHanded(change.mode)
                is KeyboardContainer.ModeChange.SetFloating -> settingsRepository.setFloating(change.floating)
                is KeyboardContainer.ModeChange.MoveFloating -> settingsRepository.setFloatPosition(change.x, change.y)
            }
        }
    }

    /**
     * Paint the system's bar under the keyboard in the keyboard's bottom colour, with matching
     * icons. Where the system lays the keyboard out above an opaque bar (Android 14 and older,
     * e.g. Xiaomi HyperOS) the bar was plain black; from Android 15 the keyboard draws edge to
     * edge behind a see-through bar and this has no effect.
     */
    private fun tintNavigationBar(palette: KeyboardPalette) {
        val w = window.window ?: return
        // A floating card leaves the bottom of the screen to the app: keep the bar see-through.
        val floating = layoutOptions().floating
        val bottom = palette.backgroundEnd ?: palette.background
        // A see-through theme (glass) leaves the bar see-through too.
        val color = if (floating || (bottom ushr 24) < 0xFF) android.graphics.Color.TRANSPARENT
        else bottom or 0xFF000000.toInt()
        w.addFlags(android.view.WindowManager.LayoutParams.FLAG_DRAWS_SYSTEM_BAR_BACKGROUNDS)
        // Frosted glass: blur the app behind the see-through keyboard (Android 12+, where the phone allows it).
        if (android.os.Build.VERSION.SDK_INT >= 31) {
            w.setBackgroundBlurRadius((palette.blurDp * resources.displayMetrics.density).toInt())
        }
        @Suppress("DEPRECATION")
        w.navigationBarColor = color
        if (android.os.Build.VERSION.SDK_INT >= 29) w.isNavigationBarContrastEnforced = false
        if (!floating) {
            androidx.core.view.WindowCompat.getInsetsController(w, w.decorView).isAppearanceLightNavigationBars =
                androidx.core.graphics.ColorUtils.calculateLuminance(bottom or 0xFF000000.toInt()) > 0.5
        }
    }

    /**
     * Floating keyboard: the app keeps its full size, and only touches on the floating card
     * go to the keyboard; everywhere else they reach the app.
     */
    override fun onComputeInsets(outInsets: Insets) {
        super.onComputeInsets(outInsets)
        val c = container ?: return
        // Floating card, or the voice pill shrunk to one side: the app keeps its full size and only
        // touches on the card / pill go to the keyboard.
        val card = (if (c.isFloating) c.cardRectInWindow() else c.voicePillRectInWindow()) ?: return
        val decorHeight = window.window?.decorView?.height ?: return
        outInsets.contentTopInsets = decorHeight
        outInsets.visibleTopInsets = decorHeight
        outInsets.touchableInsets = Insets.TOUCHABLE_INSETS_REGION
        outInsets.touchableRegion.set(card)
    }

    @Composable
    private fun ServicePanel(panel: Panel, colors: PanelColors, state: KeyboardUiState) {
        /** The way back for a panel that covers the keys; emoji and clipboard opened above them need none. */
        fun backToKeys(close: () -> Unit): (@Composable () -> Unit)? =
            if (state.panelsAbove) null else {
                { BackToKeysButton(state.layoutId.isFixedBangla, colors, close) }
            }
        when (panel) {
            Panel.CLIPBOARD -> ClipboardPanel(
                repository = clipboardRepository,
                captureEnabled = settings.clipboardHistory,
                colors = colors,
                actions = clipboardActions,
                query = state.panelQuery,
                back = backToKeys(clipboardActions::close),
            )
            Panel.EMOJI -> {
                val live by recentEmoji.collectAsState()
                // Recent stays as it was from the first emoji you tap until the panel or keyboard
                // is opened again: reordering it live moved every emoji under your finger, so
                // tapping ❤️ twice sent ❤️ and then whatever had slid into its place.
                val shown = timesShown.intValue
                var frozen by remember(shown) { mutableStateOf<List<String>?>(null) }
                val recents = frozen ?: live
                val actions = remember(shown) {
                    object : EmojiPanelActions by emojiActions {
                        override fun insert(text: String) {
                            if (frozen == null) frozen = recentEmoji.value
                            emojiActions.insert(text)
                        }
                    }
                }
                val favorites by favoriteEmoji.collectAsState()
                val stickers by stickerStore.stickers.collectAsState()
                val data = EmojiPanelData(
                    emoji = emojiData,
                    canDraw = ::canDraw,
                    recents = recents,
                    favorites = favorites,
                    stickers = stickers,
                    skinTone = state.emojiSkinTone,
                    gifSource = GifSources.name(settings),
                    startTab = state.emojiTab,
                )
                // While the keys type a search, the panel steps aside for a search bar with live
                // results above the keys (KeyboardContainer's search section).
                if (state.search == Panel.EMOJI) {
                    EmojiSearchBar(data, state.searchQuery, colors, actions)
                } else {
                    EmojiPanel(data = data, query = state.panelQuery, colors = colors, actions = actions, back = backToKeys(emojiActions::close))
                }
            }
            Panel.VOICE -> {
                val voiceState by voice.state.collectAsState()
                val availability by voiceAvailability.collectAsState()
                val blocked = MicPermissionActivity.isBlocked(this@JolpaiImeService)
                VoicePanel(voiceState, state.voiceLanguageTag, availability, blocked, state.layoutId.isFixedBangla, colors, voiceActions)
            }
            else -> Unit
        }
    }

    /** Starts and stops voice and refreshes stickers when panels open and close. */
    private fun onPanelShown(s: KeyboardUiState) {
        if (s.panel == lastPanel) return
        val previous = lastPanel
        lastPanel = s.panel
        if (previous == Panel.VOICE) voice.stop()
        when (s.panel) {
            Panel.VOICE -> {
                startVoice(s.voiceLanguageTag)
                // First use: ask straight away (like Google voice typing) instead of sending the user elsewhere.
                if (!voice.hasPermission() && !MicPermissionActivity.isBlocked(this)) {
                    voiceInBar = false
                    askForMicrophone()
                }
            }
            Panel.EMOJI -> scope.launch { stickerStore.refresh() }
            else -> Unit
        }
    }

    /** Android's "Allow microphone?" dialog over the current app; listening starts once allowed. */
    private fun askForMicrophone() {
        runCatching { startActivity(MicPermissionActivity.intent(this)) }
    }

    /** The language just picked with the language button, until the saved setting catches up. */
    private var pickedVoiceTag: String? = null

    /** The voice language to use now: the one just picked, else the setting (or the layout's). */
    private fun voiceTag(): String {
        val setting = controller.state.value.voiceLanguageTag
        val picked = pickedVoiceTag ?: return setting
        if (picked == setting) pickedVoiceTag = null
        return picked
    }

    private fun startVoice(languageTag: String) {
        voice.start(languageTag)
        voiceAvailability.value = null
        voice.checkAvailability(languageTag) { voiceAvailability.value = it }
    }

    override fun onStartInput(attribute: EditorInfo?, restarting: Boolean) {
        super.onStartInput(attribute, restarting)
        editor.onStartInput(attribute)
    }

    override fun onStartInputView(info: EditorInfo, restarting: Boolean) =
        traced("Jolpai.startInputView") { startInputView(info, restarting) }

    private fun startInputView(info: EditorInfo, restarting: Boolean) {
        super.onStartInputView(info, restarting)
        // A time-of-day theme may have moved on since the keyboard was last shown, or a Chameleon
        // theme may need another app's colour (rebuilds only if the look changed).
        if (!restarting) {
            noteTypingApp(info.packageName)
            rebuildIfAppearanceChanged()
        }
        controller.onStartInput(FieldClassifier.classify(info.inputType, info.imeOptions), restarting, app = info.packageName)
        if (!restarting) refreshContactNames()
        offerCopiedText(justCopied = false)
        // Back from the microphone dialog with permission: carry on where voice typing was asked for.
        if (MicPermissionActivity.consumeStartAfterGrant(this) && voice.hasPermission()) {
            val s = controller.state.value
            when {
                voiceInBar -> startInlineVoice()
                s.panel == Panel.VOICE -> startVoice(s.voiceLanguageTag)
                else -> controller.onKey(KeyAction.ShowPanel(Panel.VOICE))
            }
        }
    }

    override fun onFinishInputView(finishingInput: Boolean) {
        clearInline()
        container?.dismissPopups()
        saveTouchCalibration()
        stopInlineVoice()
        if (lastPanel == Panel.VOICE) voice.stop()
        super.onFinishInputView(finishingInput)
    }

    override fun onFinishInput() {
        suggestionJob?.cancel()
        controller.onFinishInput()
        super.onFinishInput()
    }

    override fun onUpdateSelection(
        oldSelStart: Int, oldSelEnd: Int,
        newSelStart: Int, newSelEnd: Int,
        candidatesStart: Int, candidatesEnd: Int,
    ) {
        super.onUpdateSelection(oldSelStart, oldSelEnd, newSelStart, newSelEnd, candidatesStart, candidatesEnd)
        editor.onSelectionChanged(newSelStart, newSelEnd)
        controller.onSelectionChanged(newSelStart, newSelEnd, candidatesStart, candidatesEnd)
    }

    override fun onWindowShown() {
        super.onWindowShown()
        timesShown.intValue++
        PerfProbe.listener?.onKeyboardShown(window.window)
    }

    override fun onWindowHidden() {
        PerfProbe.listener?.onKeyboardHidden()
        super.onWindowHidden()
    }

    /** A full-screen extract view would hide the app; modern keyboards keep the app visible. */
    override fun onEvaluateFullscreenMode(): Boolean = false

    private fun handleAction(action: KeyAction) = traced("Jolpai.key") { handleKey(action) }

    private fun handleKey(action: KeyAction) {
        // Typing while dictating in the top bar ends the dictation first (what was heard is kept),
        // so typed and spoken text never interleave. Shift, pages, layouts and cursor moves don't.
        if (inlineVoice && stopsDictation(action)) stopInlineVoice()
        if (action is KeyAction.Host) {
            handleHost(action.command)
        } else if (action is KeyAction.OpenWith) {
            openWith(action)
        } else {
            controller.onKey(action)
        }
    }

    // ------------------------------------------------------------------ actions on selected text

    /** Opens the dialler, messages, WhatsApp, the browser or the mail app; the user takes it from there. */
    private fun openWith(action: KeyAction.OpenWith) {
        val v = action.value
        val intent = when (action.target) {
            OpenTarget.CALL -> Intent(Intent.ACTION_DIAL, Uri.fromParts("tel", v, null))
            OpenTarget.MESSAGE -> Intent(Intent.ACTION_SENDTO, Uri.fromParts("smsto", v, null))
            OpenTarget.WHATSAPP -> Intent(Intent.ACTION_VIEW, Uri.parse("https://wa.me/$v")).setPackage(whatsAppPackage() ?: return)
            OpenTarget.LINK -> Intent(Intent.ACTION_VIEW, Uri.parse(v)).addCategory(Intent.CATEGORY_BROWSABLE)
            OpenTarget.EMAIL -> Intent(Intent.ACTION_SENDTO, Uri.fromParts("mailto", v, null))
        }
        val opened = runCatching { startActivity(intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)) }.isSuccess
        if (opened) requestHideSelf(0)
        else android.widget.Toast.makeText(this, "No app on this phone can open that.", android.widget.Toast.LENGTH_SHORT).show()
    }

    private fun whatsAppPackage(): String? = listOf("com.whatsapp", "com.whatsapp.w4b").firstOrNull {
        runCatching { packageManager.getPackageInfo(it, 0) }.isSuccess
    }

    // ------------------------------------------------------------------ the password manager's suggestions

    /** What is shown now, kept for a keyboard rebuilt meanwhile (a theme change). */
    private var inlineViews: List<View> = emptyList()
    private var inlineRequest = 0

    @androidx.annotation.RequiresApi(30)
    override fun onCreateInlineSuggestionsRequest(uiExtras: android.os.Bundle): android.view.inputmethod.InlineSuggestionsRequest? {
        if (!settings.autofillSuggestions) return null
        return runCatching { InlineAutofill.request(this, KeyboardPalette.from(this, currentTheme())) }.getOrNull()
    }

    @androidx.annotation.RequiresApi(30)
    override fun onInlineSuggestionsResponse(response: android.view.inputmethod.InlineSuggestionsResponse): Boolean {
        val request = ++inlineRequest
        InlineAutofill.inflate(this, response) { views -> if (request == inlineRequest) showInline(views) }
        return true
    }

    private fun showInline(views: List<View>) {
        inlineViews = views
        container?.showInline(views)
    }

    private fun clearInline() {
        inlineRequest++
        if (inlineViews.isNotEmpty()) showInline(emptyList())
    }

    // ------------------------------------------------------------------ voice typing in the top bar

    /** True while dictating in the top bar (the voice bar is showing; the keys stay usable). */
    private var inlineVoice = false

    /** Set while the microphone dialog is up: start in the bar (true) or the voice panel. */
    private var voiceInBar = false

    private fun onVoiceCommand(command: KeyboardContainer.VoiceCommand) {
        when (command) {
            KeyboardContainer.VoiceCommand.START -> startInlineVoice()
            KeyboardContainer.VoiceCommand.OPEN_PANEL -> {
                stopInlineVoice()
                controller.onKey(KeyAction.ShowPanel(Panel.VOICE))
            }
            KeyboardContainer.VoiceCommand.MIC -> {
                val s = voice.state.value
                when {
                    s is VoiceState.Listening || s is VoiceState.Starting -> voice.stop()
                    s == VoiceState.NoPermission -> askForMicrophoneOrSettings(inBar = true)
                    else -> startVoice(voiceTag())
                }
            }
            KeyboardContainer.VoiceCommand.LANGUAGE -> voiceActions.switchLanguage()
            KeyboardContainer.VoiceCommand.CLOSE -> stopInlineVoice()
            KeyboardContainer.VoiceCommand.BACKSPACE -> {
                // Fix a mistake without leaving voice typing: keep what was heard, delete, and carry on
                // listening shortly after the last delete (holding backspace repeats).
                val listening = voice.state.value.let { it is VoiceState.Listening || it is VoiceState.Starting }
                if (listening) {
                    voice.stop()
                    resumeAfterDelete = true
                }
                controller.onKey(KeyAction.Delete)
                voiceHandler.removeCallbacks(resumeListening)
                if (resumeAfterDelete) voiceHandler.postDelayed(resumeListening, 700)
            }
        }
    }

    private val voiceHandler = android.os.Handler(android.os.Looper.getMainLooper())
    private var resumeAfterDelete = false
    private val resumeListening = Runnable {
        resumeAfterDelete = false
        if (inlineVoice) startVoice(voiceTag())
    }

    private fun startInlineVoice() {
        if (controller.state.value.panel != Panel.NONE) controller.onKey(KeyAction.ShowPanel(Panel.NONE))
        inlineVoice = true
        if (voice.hasPermission()) startVoice(voiceTag()) else askForMicrophoneOrSettings(inBar = true)
        renderVoiceBar()
    }

    private fun stopInlineVoice() {
        if (!inlineVoice) return
        voiceHandler.removeCallbacks(resumeListening)
        resumeAfterDelete = false
        inlineVoice = false
        voice.stop()
        container?.renderVoice(null)
    }

    private fun askForMicrophoneOrSettings(inBar: Boolean) {
        voiceInBar = inBar
        if (MicPermissionActivity.isBlocked(this)) voiceActions.openPermissionSettings() else askForMicrophone()
    }

    private fun stopsDictation(action: KeyAction): Boolean = when (action) {
        is KeyAction.Text, is KeyAction.Glide, KeyAction.Delete, KeyAction.Space, KeyAction.Enter, is KeyAction.CommitCandidate,
        is KeyAction.PasteText, is KeyAction.ReplaceBefore, is KeyAction.ExpandSnippet, is KeyAction.InsertEmoji,
        KeyAction.StartFind, is KeyAction.ShowPanel, is KeyAction.OpenEmojiTab, is KeyAction.Edit, is KeyAction.Shortcut -> true
        else -> false
    }

    /** What the voice bar shows for the recogniser's state. */
    private fun renderVoiceBar() {
        val c = container ?: return
        if (!inlineVoice) {
            c.renderVoice(null)
            return
        }
        val bangla = voiceTag().startsWith("bn")
        val s = voice.state.value
        val model = when (s) {
            VoiceState.Starting -> VoiceBarModel(true, if (bangla) "শুনছি…" else "Listening…", false, 0f, bangla)
            is VoiceState.Listening -> VoiceBarModel(true, s.partial.ifEmpty { if (bangla) "বলুন…" else "Speak now" }, s.partial.isNotEmpty(), s.level, bangla)
            VoiceState.Idle -> VoiceBarModel(false, "Paused · tap the mic to go on", false, 0f, bangla)
            VoiceState.NoPermission -> VoiceBarModel(
                false,
                if (MicPermissionActivity.isBlocked(this)) "Microphone blocked · tap the mic for settings" else "Tap the mic to allow the microphone",
                false, 0f, bangla,
            )
            VoiceState.Unavailable -> VoiceBarModel(false, "No speech service on this phone", false, 0f, bangla)
            is VoiceState.Error -> VoiceBarModel(false, s.message, false, 0f, bangla)
        }
        c.renderVoice(model)
    }

    /** Commands only the service can carry out (also used by gesture shortcuts). */
    private fun handleHost(command: HostCommand) {
        when (command) {
            HostCommand.SYSTEM_KEYBOARD_PICKER -> showKeyboardPicker()
            HostCommand.OPEN_SETTINGS -> openApp(null)
            HostCommand.HIDE_KEYBOARD -> requestHideSelf(0)
            HostCommand.TOGGLE_NUMBER_ROW -> scope.launch { settingsRepository.toggleNumberRow() }
            HostCommand.TOGGLE_ONE_HANDED -> scope.launch {
                settingsRepository.setOneHanded(if (settings.oneHanded == OneHanded.OFF) OneHanded.RIGHT else OneHanded.OFF)
            }
            HostCommand.TOGGLE_FLOATING -> scope.launch { settingsRepository.setFloating(!settings.floating) }
            HostCommand.START_VOICE -> startInlineVoice()
        }
    }

    // ------------------------------------------------------------------ images (clipboard, stickers, GIFs)

    /**
     * Sends an image to the app with `commitContent` and a one-time read grant.
     * Returns an error message, or null when it was sent.
     */
    private fun commitImage(uri: Uri, mimeType: String): String? {
        val info = currentInputEditorInfo ?: return "No text field is active."
        val ic = currentInputConnection ?: return "No text field is active."
        if (!accepts(info, mimeType)) return "This app doesn't accept pictures from the keyboard."
        val content = InputContentInfoCompat(uri, ClipDescription("Image", arrayOf(mimeType)), null)
        val sent = InputConnectionCompat.commitContent(ic, info, content, InputConnectionCompat.INPUT_CONTENT_GRANT_READ_URI_PERMISSION, null)
        editor.forget()
        return if (sent) null else "The app didn't accept the picture."
    }

    private fun accepts(info: EditorInfo, mimeType: String): Boolean =
        EditorInfoCompat.getContentMimeTypes(info).any { ClipDescription.compareMimeTypes(mimeType, it) }

    /** The emoji as a big picture: a real sticker where the app takes those, else a see-through picture. */
    private suspend fun commitEmojiSticker(emoji: String): String? {
        val info = currentInputEditorInfo ?: return "No text field is active."
        val mime = listOf(EmojiSticker.WHATSAPP_STICKER, EmojiSticker.PNG, EmojiSticker.WEBP).firstOrNull { accepts(info, it) }
            ?: return "This app doesn't accept pictures from the keyboard."
        val file = withContext(Dispatchers.IO) { runCatching { EmojiSticker.file(this@JolpaiImeService, emoji, webp = mime != EmojiSticker.PNG) }.getOrNull() }
            ?: return "Couldn't make the sticker."
        return commitImage(androidx.core.content.FileProvider.getUriForFile(this, authority, file), mime)
    }

    private val authority: String get() = ClipboardRepository.authority(this)

    // ------------------------------------------------------------------ panel actions

    private val clipboardActions = object : ClipboardPanelActions {
        override fun pasteText(text: String) = controller.onKey(KeyAction.PasteText(text))
        override fun insertSnippet(text: String) = controller.onKey(KeyAction.InsertSnippet(text))

        override fun pasteImage(clip: ClipEntity): Boolean {
            val uri = clipboardRepository.contentUri(clip) ?: return false
            return commitImage(uri, clip.mimeType) == null
        }

        override fun copyToClipboard(clip: ClipEntity) {
            val cm = getSystemService(ClipboardManager::class.java) ?: return
            val data = when {
                clip.text != null -> ClipData.newPlainText("Jolpai", clip.text)
                else -> clipboardRepository.contentUri(clip)?.let { ClipData.newUri(contentResolver, "Jolpai", it) }
            } ?: return
            cm.setPrimaryClip(data)
        }

        override fun openManager() = openApp("clipboard")
        override fun close() = controller.onKey(KeyAction.ShowPanel(Panel.NONE))
        override fun startSearch() = controller.onKey(KeyAction.StartSearch(Panel.CLIPBOARD))
        override fun clearSearch() = controller.onKey(KeyAction.EndSearch(keepQuery = false))
    }

    private val emojiActions = object : EmojiPanelActions {
        override fun insert(text: String) = controller.onKey(KeyAction.InsertEmoji(text))

        override fun toggleFavorite(emoji: String) {
            scope.launch(Dispatchers.IO) {
                val current = emojiDao.get(emoji)
                val now = System.currentTimeMillis()
                emojiDao.upsert((current ?: EmojiUsageEntity(emoji, 0, now)).copy(favorite = current?.favorite != true))
            }
        }

        override fun setSkinTone(tone: Int) {
            scope.launch { settingsRepository.setEmojiSkinTone(tone) }
        }

        override fun startSearch() = controller.onKey(KeyAction.StartSearch(Panel.EMOJI))
        override fun clearSearch() = controller.onKey(KeyAction.EndSearch(keepQuery = false))
        override fun backspace() = controller.onKey(KeyAction.Delete)
        override fun close() = controller.onKey(KeyAction.ShowPanel(Panel.NONE))

        override fun sendSticker(sticker: Sticker): String? =
            commitImage(stickerStore.contentUri(sticker, authority), sticker.mimeType)

        override suspend fun sendEmojiSticker(emoji: String): String? {
            val problem = commitEmojiSticker(emoji)
            if (problem == null) recordEmoji(emoji)
            return problem
        }

        override suspend fun loadGifs(query: String): Result<List<Gif>> = runCatching {
            val provider = GifSources.provider(this@JolpaiImeService, settings) ?: throw GifException("GIF search is off.")
            lastGifQuery = query
            if (query.isBlank()) provider.trending() else provider.search(query)
        }

        override suspend fun gifPreview(gif: Gif): Bitmap? = gifCache.preview(gif)

        override suspend fun gifAnimation(gif: Gif): android.graphics.drawable.Drawable? = gifCache.animation(gif)

        override suspend fun sendGif(gif: Gif): String? = runCatching {
            val problem = commitImage(gifCache.file(gif, authority), "image/gif")
            if (problem == null) {
                // Kept for the Recent chip, except in private (incognito) fields.
                if (!controller.state.value.field.isSensitive) recentGifs.add(gif)
                // Counted as a share (KLIPY tailors results by it) only once it really went into
                // the app; in the background, so "Sent" doesn't wait for it.
                val provider = GifSources.provider(this@JolpaiImeService, settings)
                val query = lastGifQuery
                if (provider != null) kotlinx.coroutines.CoroutineScope(kotlinx.coroutines.Dispatchers.IO).launch { provider.shared(gif, query) }
            }
            problem
        }.getOrElse { it.message ?: "Couldn't send the GIF." }

        override fun recentGifs(): List<Gif> = recentGifs.all()

        override fun finishSearch() = controller.onKey(KeyAction.EndSearch(keepQuery = true))

        override fun openSettings(screen: String) = openApp(screen)
    }

    private val voiceActions = object : VoicePanelActions {
        override fun toggleListening() {
            val s = voice.state.value
            if (s is VoiceState.Listening || s is VoiceState.Starting) voice.stop() else startVoice(voiceTag())
        }

        override fun switchLanguage() {
            val next = if (voiceTag().startsWith("bn")) VoiceLanguage.ENGLISH else VoiceLanguage.BANGLA
            // Remember the pick at once: the saved setting reaches the keyboard a moment later, and
            // quick repeated taps used to read the old value and pick the same language again.
            pickedVoiceTag = next.storageKey
            voice.switchLanguage(next.storageKey)
            voiceAvailability.value = null
            voice.checkAvailability(next.storageKey) { voiceAvailability.value = it }
            scope.launch { settingsRepository.setVoiceLanguage(next) }
            renderVoiceBar()
        }

        override fun deleteLastWord() = controller.onKey(KeyAction.Edit(EditCommand.DELETE_WORD))
        override fun close() = controller.onKey(KeyAction.ShowPanel(Panel.NONE))
        override fun requestPermission() = askForMicrophone()

        override fun openPermissionSettings() {
            val intent = Intent(android.provider.Settings.ACTION_APPLICATION_DETAILS_SETTINGS, android.net.Uri.fromParts("package", packageName, null))
                .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            MicPermissionActivity.clearBlocked(this@JolpaiImeService)
            requestHideSelf(0)
            startFirst(intent, Intent(android.provider.Settings.ACTION_SETTINGS))
        }
    }

    private fun recordEmoji(emoji: String) {
        scope.launch(Dispatchers.IO) {
            val now = System.currentTimeMillis()
            val current = emojiDao.get(emoji)
            emojiDao.upsert(EmojiUsageEntity(emoji, (current?.count ?: 0) + 1, now, current?.favorite ?: false))
        }
    }

    /** Opens the Jolpai app, optionally at a [screen] ("clipboard", "voice", "gifs", "stickers"). */
    private fun openApp(screen: String?) {
        val intent = packageManager.getLaunchIntentForPackage(packageName) ?: return
        intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP or Intent.FLAG_ACTIVITY_SINGLE_TOP)
        if (screen != null) intent.putExtra(EXTRA_SCREEN, screen)
        requestHideSelf(0)
        startFirst(intent)
    }

    /**
     * The system keyboard chooser. The current keyboard may always ask for it, but if a phone's
     * skin refuses, switch to the next keyboard instead, so the key still does something.
     */
    private fun showKeyboardPicker() {
        val imm = getSystemService(INPUT_METHOD_SERVICE) as InputMethodManager
        val shown = runCatching { imm.showInputMethodPicker() }.isSuccess
        if (!shown && android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.P) runCatching { switchToNextInputMethod(false) }
    }

    /** Starts the first of [intents] the phone can open (some phones leave out system screens). */
    private fun startFirst(vararg intents: Intent): Boolean = intents.any { intent ->
        runCatching { startActivity(intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)) }.isSuccess
    }

    override fun onDestroy() {
        PerfProbe.listener?.onKeyboardHidden() // not always preceded by onWindowHidden
        translateHandler.removeCallbacksAndMessages(null)
        offlineTranslator?.close()
        aiProofreader?.close()
        clipboardWatcher.stop()
        clipboard?.removePrimaryClipChangedListener(copiedListener)
        voice.destroy()
        lifecycleRegistry.handleLifecycleEvent(Lifecycle.Event.ON_DESTROY)
        viewModelStore.clear()
        scope.cancel()
        super.onDestroy()
    }

    companion object {
        /** Intent extra naming the app screen to open. */
        const val EXTRA_SCREEN = "com.yeamin.jolpai.SCREEN"
        private const val RECENT_EMOJI = 32

        /** Pause after typing before the translate box is translated. */
        private const val TRANSLATE_PAUSE_MS = 220L
        private const val TOUCH_PREFS = "touch"
        private const val KEY_CALIBRATION = "calibration"
        /** Contacts are read again this long after the last read. */
        private const val CONTACTS_REREAD_MS = 10 * 60_000L
        private const val KEY_RESET_SEEN = "reset_seen"
    }
}
