package com.yeamin.jolpai

import android.app.Application
import android.content.ClipData
import android.content.ClipboardManager
import android.net.Uri
import com.yeamin.jolpai.clipboard.ClipboardRepository
import com.yeamin.jolpai.core.model.ToolbarItem
import com.yeamin.jolpai.core.settings.VoiceLanguage
import com.yeamin.jolpai.core.settings.HapticLevel
import com.yeamin.jolpai.core.settings.OneHanded
import com.yeamin.jolpai.core.theme.ThemeRepository
import com.yeamin.jolpai.theme.KeyboardTheme
import com.yeamin.jolpai.media.Sticker
import com.yeamin.jolpai.media.StickerStore
import com.yeamin.jolpai.voice.VoiceAvailability
import com.yeamin.jolpai.voice.VoiceTyping
import com.yeamin.jolpai.data.ClipEntity
import com.yeamin.jolpai.data.ClipRetention
import com.yeamin.jolpai.data.SnippetEntity
import android.provider.Settings
import android.view.inputmethod.InputMethodManager
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.yeamin.jolpai.core.fonts.message
import com.yeamin.jolpai.core.model.LayoutId
import com.yeamin.jolpai.core.settings.KeyboardSettings
import com.yeamin.jolpai.core.settings.KeyboardSettingsRepository
import com.yeamin.jolpai.core.settings.WelcomeChoices
import com.yeamin.jolpai.core.suggest.SuggestionResources
import com.yeamin.jolpai.data.HistoryDao
import com.yeamin.jolpai.data.PersonalWordEntity
import com.yeamin.jolpai.suggest.Language
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/** Whether Jolpai is turned on in system settings, and whether it is the keyboard in use. */
data class SetupStatus(val enabled: Boolean = false, val selected: Boolean = false)

@HiltViewModel
class MainViewModel @Inject constructor(
    private val app: Application,
    private val repository: KeyboardSettingsRepository,
    private val suggestionResources: SuggestionResources,
    historyDao: HistoryDao,
    val clipboard: ClipboardRepository,
    private val themes: ThemeRepository,
    private val backup: BackupManager,
) : AndroidViewModel(app) {

    val settings: StateFlow<KeyboardSettings> =
        repository.settings.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), KeyboardSettings())

    val clips: StateFlow<List<ClipEntity>> =
        clipboard.clips.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())
    val clipFolders: StateFlow<List<String>> =
        clipboard.folders.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())
    val snippets: StateFlow<List<SnippetEntity>> =
        clipboard.snippets.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    init {
        // The ready-made snippet packs (Islamic greetings, everyday messages), added once.
        viewModelScope.launch { clipboard.addPacksOnce() }
    }

    fun setClipboardHistory(v: Boolean) {
        viewModelScope.launch { repository.setClipboardHistory(v) }
    }

    fun setClipboardImages(v: Boolean) {
        viewModelScope.launch { repository.setClipboardImages(v) }
    }

    fun setClipboardRetention(v: ClipRetention) {
        viewModelScope.launch {
            repository.setClipboardRetention(v)
            clipboard.prune(v)
        }
    }

    fun setCursorSwipe(v: Boolean) {
        viewModelScope.launch { repository.setCursorSwipe(v) }
    }

    fun setLongPressMs(v: Int) {
        viewModelScope.launch { repository.setLongPressMs(v) }
    }

    fun setTrackpadVertical(v: Boolean) {
        viewModelScope.launch { repository.setTrackpadVertical(v) }
    }

    /**
     * "Hold Enter" on or off. Kept in step with the Enter key's row in Custom gestures, which
     * says what the hold opens: switching it here switches that row too.
     */
    fun setEnterHoldEmoji(v: Boolean) {
        viewModelScope.launch {
            repository.setEnterHoldEmoji(v)
            val config = repository.settings.first().gestures
            val z = com.yeamin.jolpai.core.gesture.GestureZone.ENTER
            val t = com.yeamin.jolpai.core.gesture.GestureType.LONG_PRESS
            val b = config.binding(z, t)
            if (b != null && b.enabled != v) repository.setGestures(config.with(b.copy(enabled = v)))
        }
    }

    fun setEnterHoldMs(v: Int) {
        viewModelScope.launch { repository.setEnterHoldMs(v) }
    }

    fun setEnterHoldSelect(v: Boolean) {
        viewModelScope.launch { repository.setEnterHoldSelect(v) }
    }

    fun setGlideTyping(v: Boolean) {
        viewModelScope.launch { repository.setGlideTyping(v) }
    }
    fun setPredictiveTouch(v: Boolean) {
        viewModelScope.launch { repository.setPredictiveTouch(v) }
    }

    fun setTouchCalibration(v: Boolean) {
        viewModelScope.launch { repository.setTouchCalibration(v) }
    }

    fun resetTouchCalibration() {
        viewModelScope.launch { repository.resetTouchCalibration() }
    }

    fun setGestures(config: com.yeamin.jolpai.core.gesture.GestureConfig) {
        viewModelScope.launch { repository.setGestures(config) }
    }

    // ------------------------------------------------------------------ toolbar, emoji, GIFs, stickers, voice

    fun setToolbar(items: List<ToolbarItem>) {
        viewModelScope.launch { repository.setToolbar(items) }
    }

    fun setPanelPlacement(value: com.yeamin.jolpai.core.settings.PanelPlacement) {
        viewModelScope.launch { repository.setPanelPlacement(value) }
    }

    fun setEmojiSkinTone(tone: Int) {
        viewModelScope.launch { repository.setEmojiSkinTone(tone) }
    }

    fun setTextActions(v: Boolean) {
        viewModelScope.launch { repository.setTextActions(v) }
    }

    fun setAutofillSuggestions(v: Boolean) {
        viewModelScope.launch { repository.setAutofillSuggestions(v) }
    }

    fun setSuggestCopiedText(v: Boolean) {
        viewModelScope.launch { repository.setSuggestCopiedText(v) }
    }

    fun setContactNames(v: Boolean) {
        viewModelScope.launch { repository.setContactNames(v) }
    }

    fun setEmojiSuggestions(v: Boolean) {
        viewModelScope.launch { repository.setEmojiSuggestions(v) }
    }

    fun setSmartPredictions(v: Boolean) {
        viewModelScope.launch { repository.setSmartPredictions(v) }
    }

    fun setEnglishModel(v: Boolean) {
        viewModelScope.launch { repository.setEnglishModel(v) }
    }

    fun setBanglaModel(v: Boolean) {
        viewModelScope.launch { repository.setBanglaModel(v) }
    }

    fun setBanglishModel(v: Boolean) {
        viewModelScope.launch { repository.setBanglishModel(v) }
    }

    fun setBanglishSuggestions(v: Boolean) {
        viewModelScope.launch { repository.setBanglishSuggestions(v) }
    }

    fun setGifSearch(on: Boolean) {
        viewModelScope.launch { repository.setGifSearch(on) }
    }

    fun setGiphyApiKey(key: String) {
        viewModelScope.launch { repository.setGiphyApiKey(key) }
    }

    fun setVoiceLanguage(v: VoiceLanguage) {
        viewModelScope.launch { repository.setVoiceLanguage(v) }
    }

    val stickerStore = StickerStore(app)
    val stickers: StateFlow<List<Sticker>> = stickerStore.stickers

    fun refreshStickers() {
        viewModelScope.launch { stickerStore.refresh() }
    }

    /** Imports picked images as stickers; returns how many could not be used, via [onDone]. */
    fun importStickers(uris: List<Uri>, onDone: (failed: Int) -> Unit) {
        viewModelScope.launch {
            val failed = uris.count { !stickerStore.import(it) }
            onDone(failed)
        }
    }

    fun deleteSticker(s: Sticker) {
        viewModelScope.launch { stickerStore.delete(s) }
    }

    /** Only used to ask the speech service about offline support; never listens. */
    private val voiceProbe = VoiceTyping(app, onPartial = {}, onFinal = {})

    private val _voiceAvailability = MutableStateFlow<Map<String, VoiceAvailability>>(emptyMap())
    val voiceAvailability: StateFlow<Map<String, VoiceAvailability>> = _voiceAvailability.asStateFlow()

    fun checkVoice() {
        listOf("bn-BD", "en-US").forEach { tag ->
            voiceProbe.checkAvailability(tag) { a -> _voiceAvailability.value = _voiceAvailability.value + (tag to a) }
        }
    }

    fun downloadOfflineVoice(tag: String) {
        voiceProbe.downloadOffline(tag)
        _voiceAvailability.value = _voiceAvailability.value + (tag to VoiceAvailability.DOWNLOADING)
    }

    fun hasMicPermission(): Boolean = voiceProbe.hasPermission()

    // ------------------------------------------------------------------ appearance, size, feedback

    val customThemes: StateFlow<List<KeyboardTheme>> =
        themes.customThemes.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    /** Uses a theme; [onChanged] gets a function that goes back to the one before. */
    fun selectTheme(id: String, onChanged: (undo: () -> Unit) -> Unit = {}) {
        viewModelScope.launch { onChanged(undoable { useTheme(id) }) }
    }

    private suspend fun undoable(change: suspend () -> Unit): () -> Unit {
        val putBack = repository.undoable(change)
        return { viewModelScope.launch { putBack() } }
    }

    /** The user's own pick: it replaces a festival theme that is showing today. */
    private suspend fun useTheme(id: String) {
        repository.chooseTheme(id, com.yeamin.jolpai.theme.Festivals.keysOn(java.time.LocalDate.now()))
    }

    /** Saves [theme] and makes it the active theme. */
    fun saveTheme(theme: KeyboardTheme) {
        viewModelScope.launch { useTheme(themes.save(theme)) }
    }

    /** Copies a theme (built-in or custom) into a new custom theme and returns it for editing. */
    fun duplicateTheme(theme: KeyboardTheme, onReady: (KeyboardTheme) -> Unit) {
        viewModelScope.launch {
            val id = themes.duplicate(theme)
            onReady(theme.copy(id = id, name = (theme.name + " copy").take(40)))
        }
    }

    fun deleteTheme(theme: KeyboardTheme, activeId: String) {
        viewModelScope.launch {
            themes.delete(theme)
            if (activeId == theme.id) repository.setThemeId(KeyboardTheme.DEFAULT_ID)
        }
    }

    fun exportTheme(theme: KeyboardTheme) {
        val cm = app.getSystemService(ClipboardManager::class.java) ?: return
        cm.setPrimaryClip(ClipData.newPlainText("Jolpai theme", themes.export(theme)))
    }

    /** Imports a theme from JSON; [onResult] gets an error message, or null on success. */
    fun importTheme(json: String, onResult: (String?) -> Unit) {
        viewModelScope.launch {
            val error = runCatching { useTheme(themes.import(json)) }.exceptionOrNull()
            // Worded now, when the screen shows it. The theme reader's reasons are in English only.
            onResult(
                error?.let {
                    tr(it.message ?: "Couldn't import the theme.", "থিমটি আনা গেল না। পুরো থিমের লেখাটি পেস্ট করেছেন কি না দেখুন।")
                },
            )
        }
    }

    fun pickThemeBackground(uri: Uri, onResult: (String?) -> Unit) {
        viewModelScope.launch { onResult(themes.importBackground(uri)) }
    }

    fun setHeight(portrait: Boolean, percent: Int) {
        viewModelScope.launch { repository.setHeight(portrait, percent) }
    }

    fun setNumberRow(v: Boolean) {
        viewModelScope.launch { repository.setNumberRow(v) }
    }

    fun setKeyFont(v: com.yeamin.jolpai.core.settings.KeyFont) {
        viewModelScope.launch { repository.setKeyFont(v) }
    }

    /** A separate font for Bangla letters ("Mix fonts"), or null for one font for both. */
    fun setBanglaKeyFont(v: com.yeamin.jolpai.core.settings.KeyFont?) {
        viewModelScope.launch { repository.setBanglaKeyFont(v) }
    }

    /**
     * Checks and saves a font file the user picked for the keys, and selects it (for Bangla
     * letters when [forBangla]). [onResult] gets a note to show (a problem, or which letters the
     * phone's font fills in), or null.
     */
    fun pickCustomKeyFont(uri: Uri, forBangla: Boolean, onResult: (String?) -> Unit) {
        viewModelScope.launch {
            val imported = kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.IO) {
                com.yeamin.jolpai.ui.CustomKeyFont.import(app, uri)
            }
            if (imported.check is com.yeamin.jolpai.core.fonts.KeyFontCheck.Ok) repository.setCustomKeyFont(imported.name, forBangla)
            onResult(imported.check.message())
        }
    }

    /** Deletes the picked key font; the keys go back to the phone's font if it was in use. */
    fun removeCustomKeyFont() {
        viewModelScope.launch {
            kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.IO) { com.yeamin.jolpai.ui.CustomKeyFont.remove(app) }
            repository.clearCustomKeyFont()
        }
    }

    fun setSoundPack(v: com.yeamin.jolpai.core.settings.SoundPack) {
        viewModelScope.launch { repository.setSoundPack(v) }
    }

    fun setSplitKeys(v: com.yeamin.jolpai.core.settings.SplitKeys) {
        viewModelScope.launch { repository.setSplitKeys(v) }
    }

    fun setOneHanded(v: OneHanded) {
        viewModelScope.launch { repository.setOneHanded(v) }
    }

    fun setFloating(v: Boolean) {
        viewModelScope.launch { repository.setFloating(v) }
    }

    fun resetFloatPosition() {
        viewModelScope.launch { repository.setFloatPosition(0.5f, 0f) }
    }

    fun setHaptics(v: HapticLevel) {
        viewModelScope.launch { repository.setHaptics(v) }
    }

    fun setKeySound(v: Boolean) {
        viewModelScope.launch { repository.setKeySound(v) }
    }

    fun setSoundVolume(v: Float) {
        viewModelScope.launch { repository.setSoundVolume(v) }
    }

    // ------------------------------------------------------------------ backup

    /** [onResult] gets how it went; the screen words it in the app's language. */
    fun exportBackup(uri: Uri, includeLearned: Boolean, onResult: (BackupResult) -> Unit) {
        viewModelScope.launch {
            val result = runCatching {
                val json = backup.export(includeLearned)
                withContext(Dispatchers.IO) {
                    app.contentResolver.openOutputStream(uri, "wt")?.use { it.write(json.toByteArray()) }
                        ?: error("Couldn't write the file.")
                }
            }
            onResult(result.fold({ BackupResult.Saved }, { BackupResult.SaveFailed }))
        }
    }

    fun restoreBackup(uri: Uri, onResult: (BackupResult) -> Unit) {
        viewModelScope.launch {
            val result = runCatching {
                val json = withContext(Dispatchers.IO) {
                    app.contentResolver.openInputStream(uri)?.use { it.readBytes().decodeToString() } ?: error("Couldn't read the file.")
                }
                backup.restore(json)
            }
            onResult(
                result.fold(
                    { s -> BackupResult.Restored(s) },
                    { if (it is NotABackupException) BackupResult.NotABackup else BackupResult.RestoreFailed },
                ),
            )
        }
    }

    fun deleteClip(clip: ClipEntity) {
        viewModelScope.launch { clipboard.delete(clip) }
    }

    fun setClipPinned(clip: ClipEntity, pinned: Boolean) {
        viewModelScope.launch { clipboard.setPinned(clip, pinned) }
    }

    fun setClipFolder(clip: ClipEntity, folder: String?) {
        viewModelScope.launch { clipboard.setFolder(clip, folder) }
    }

    fun clearUnpinnedClips() {
        viewModelScope.launch { clipboard.clearUnpinned() }
    }

    /** Puts a history entry back on the system clipboard (allowed: this app is in the foreground). */
    fun copyClip(clip: ClipEntity) {
        val cm = app.getSystemService(ClipboardManager::class.java) ?: return
        val data = clip.text?.let { ClipData.newPlainText("Jolpai", it) }
            ?: clipboard.contentUri(clip)?.let { ClipData.newUri(app.contentResolver, "Jolpai", it) }
            ?: return
        cm.setPrimaryClip(data)
    }

    fun saveSnippet(title: String, shortcut: String, text: String, id: Long, category: com.yeamin.jolpai.data.SnippetCategory) {
        viewModelScope.launch { clipboard.saveSnippet(title, shortcut, text, id, category) }
    }

    fun deleteSnippet(snippet: SnippetEntity) {
        viewModelScope.launch { clipboard.deleteSnippet(snippet) }
    }

    /** Adds a ready-made pack's snippets that aren't saved yet; [done] gets how many were added. */
    fun addSnippetPack(pack: com.yeamin.jolpai.clipboard.SnippetPack, done: (Int) -> Unit) {
        viewModelScope.launch { done(clipboard.addSnippets(pack.items)) }
    }

    val personalWords: StateFlow<List<PersonalWordEntity>> =
        historyDao.observePersonal().stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    val learnedWordCount: StateFlow<Int> =
        historyDao.observeLearnedCount().stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), 0)

    private val _setup = MutableStateFlow(SetupStatus())
    val setup: StateFlow<SetupStatus> = _setup.asStateFlow()

    /**
     * Whether to show the welcome flow: null while loading. It shows on a fresh install, and
     * on an install from before it existed only while Jolpai isn't the keyboard in use yet
     * (someone already typing with Jolpai doesn't need to be welcomed).
     */
    val showWelcome: StateFlow<Boolean?> = repository.welcomeDone
        .map { done ->
            when (done) {
                true -> false
                false -> true
                null -> {
                    refreshSetup()
                    if (_setup.value.selected) {
                        repository.setWelcomeDone(true)
                        false
                    } else {
                        true
                    }
                }
            }
        }
        .stateIn(viewModelScope, SharingStarted.Eagerly, null)

    /** Saves the welcome answers; the keyboard picks them up straight away. */
    fun applyWelcome(choices: WelcomeChoices, onChanged: (undo: () -> Unit) -> Unit = {}) {
        viewModelScope.launch { onChanged(undoable { repository.applyWelcome(choices) }) }
    }

    /** Switches between the Classic (Ridmik-like) and Modern toolbar and panels. */
    fun applyStyle(style: com.yeamin.jolpai.core.settings.KeyboardStyle) {
        viewModelScope.launch { repository.applyStyle(style) }
    }

    /** Ends the welcome flow (finished or skipped). */
    fun finishWelcome() {
        viewModelScope.launch { repository.setWelcomeDone(true) }
    }

    /** Shows the welcome flow again (from About). */
    fun restartWelcome() {
        viewModelScope.launch { repository.setWelcomeDone(false) }
    }

    /** Re-reads the system state; called when the screen resumes or regains focus. */
    fun refreshSetup() {
        val imm = app.getSystemService(InputMethodManager::class.java)
        val enabled = imm.enabledInputMethodList.any { it.packageName == app.packageName }
        // Android 14+ says which keyboard is in use directly. Reading the secure setting came back
        // empty on a Pixel 7 Pro (Android 17), so the app thought Jolpai wasn't chosen.
        val fromImm = if (android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.UPSIDE_DOWN_CAKE) {
            runCatching { imm.currentInputMethodInfo?.packageName }.getOrNull()
        } else {
            null
        }
        val current = fromImm
            ?: Settings.Secure.getString(app.contentResolver, Settings.Secure.DEFAULT_INPUT_METHOD).orEmpty().substringBefore('/')
        _setup.value = SetupStatus(enabled = enabled, selected = current == app.packageName)
    }

    fun setAutoCapitalize(v: Boolean) {
        viewModelScope.launch { repository.setAutoCapitalize(v) }
    }
    fun setBanglaAutoVowels(v: Boolean) {
        viewModelScope.launch { repository.setBanglaAutoVowels(v) }
    }

    fun setDoubleSpacePeriod(v: Boolean) {
        viewModelScope.launch { repository.setDoubleSpacePeriod(v) }
    }
    fun setFestivalThemes(v: Boolean) {
        viewModelScope.launch { repository.setFestivalThemes(v) }
    }
    fun setRememberLastLayout(v: Boolean) {
        viewModelScope.launch { repository.setRememberLastLayout(v) }
    }
    fun setRememberLayoutPerApp(v: Boolean) {
        viewModelScope.launch { repository.setRememberLayoutPerApp(v) }
    }
    fun setDefaultLayout(v: LayoutId) {
        viewModelScope.launch { repository.setDefaultLayout(v) }
    }
    fun setLayoutEnabled(layout: LayoutId, enabled: Boolean) {
        viewModelScope.launch { repository.setLayoutEnabled(layout, enabled) }
    }
    fun setShowSuggestions(v: Boolean) {
        viewModelScope.launch { repository.setShowSuggestions(v) }
    }
    fun setAutoCorrect(v: Boolean) {
        viewModelScope.launch { repository.setAutoCorrect(v) }
    }
    fun setNextWordPrediction(v: Boolean) {
        viewModelScope.launch { repository.setNextWordPrediction(v) }
    }
    fun setPersonalizedLearning(v: Boolean) {
        viewModelScope.launch { repository.setPersonalizedLearning(v) }
    }
    fun setBlockOffensiveWords(v: Boolean) {
        viewModelScope.launch { repository.setBlockOffensiveWords(v) }
    }

    /** Adds a word to the personal dictionary. Bangla script is detected automatically. */
    fun addPersonalWord(word: String) {
        val w = word.trim()
        if (w.isEmpty()) return
        val language = if (w.any { it in 'ঀ'..'৿' }) Language.BANGLA else Language.ENGLISH
        suggestionResources.history.addPersonal(language, w)
    }

    fun removePersonalWord(entity: PersonalWordEntity) {
        val language = Language.fromStorageKey(entity.language) ?: return
        suggestionResources.history.removePersonal(language, entity.word)
    }

    /** Deletes learned words, word pairs and Avro picks. The personal dictionary is kept. */
    /** Forgets the learned words; [onCleared] gets a function that puts them back. */
    fun clearLearnedData(onCleared: (undo: () -> Unit) -> Unit) {
        viewModelScope.launch {
            val putBack = backup.clearLearned()
            onCleared { viewModelScope.launch { putBack() } }
        }
    }
}
