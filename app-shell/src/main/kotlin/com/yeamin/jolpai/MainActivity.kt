package com.yeamin.jolpai

import android.content.Intent
import android.widget.EditText
import android.widget.Toast
import android.view.ViewGroup
import android.os.Build
import android.os.SystemClock
import android.view.View
import android.view.ViewTreeObserver
import android.view.animation.AnticipateInterpolator
import android.os.Bundle
import android.provider.Settings
import android.view.inputmethod.InputMethodManager
import androidx.activity.ComponentActivity
import androidx.activity.BackEventCompat
import androidx.activity.compose.PredictiveBackHandler
import androidx.compose.animation.SizeTransform
import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.FastOutLinearInEasing
import androidx.compose.animation.core.LinearOutSlowInEasing
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.ui.Modifier
import androidx.compose.foundation.background
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.unit.dp
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Snackbar
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.saveable.rememberSaveableStateHolder
import androidx.compose.runtime.setValue
import androidx.activity.compose.setContent
import androidx.activity.SystemBarStyle
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.runtime.getValue
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.yeamin.jolpai.ui.JolpaiImeService
import com.yeamin.jolpai.core.theme.ThemeRepository
import com.yeamin.jolpai.theme.KeyboardTheme
import com.yeamin.jolpai.theme.BuiltInThemes
import androidx.compose.runtime.remember
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.isImeVisible
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.ui.Alignment
import dagger.hilt.android.AndroidEntryPoint
import kotlinx.coroutines.delay

@AndroidEntryPoint
class MainActivity : ComponentActivity() {

    private val viewModel: MainViewModel by viewModels()

    /** Screen requested by the keyboard (e.g. "Manage" in the clipboard panel). */
    private val requestedScreen = mutableStateOf<Destination?>(null)

    // Same proportions on every phone (see UniformScale).
    override fun attachBaseContext(newBase: android.content.Context) {
        super.attachBaseContext(com.yeamin.jolpai.ui.UniformScale.wrap(newBase))
    }

    @OptIn(ExperimentalLayoutApi::class)
    override fun onCreate(savedInstanceState: Bundle?) {
        // The app is always dark (Jolpai olive), so the system bars always get light icons.
        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.dark(android.graphics.Color.TRANSPARENT),
            navigationBarStyle = SystemBarStyle.dark(android.graphics.Color.TRANSPARENT),
        )
        super.onCreate(savedInstanceState)
        AppLanguage.load(this)
        HomeMemory.load(this)
        if (savedInstanceState == null) playLaunchAnimation()
        if (savedInstanceState == null) handleScreenExtra(intent)
        setContent {
            JolpaiTheme {
                val setup by viewModel.setup.collectAsStateWithLifecycle()
                val settings by viewModel.settings.collectAsStateWithLifecycle()
                val personalWords by viewModel.personalWords.collectAsStateWithLifecycle()
                val learnedCount by viewModel.learnedWordCount.collectAsStateWithLifecycle()
                val clips by viewModel.clips.collectAsStateWithLifecycle()
                val folders by viewModel.clipFolders.collectAsStateWithLifecycle()
                val snippets by viewModel.snippets.collectAsStateWithLifecycle()
                val stickers by viewModel.stickers.collectAsStateWithLifecycle()
                val voiceAvailability by viewModel.voiceAvailability.collectAsStateWithLifecycle()
                val customThemes by viewModel.customThemes.collectAsStateWithLifecycle()
                val systemDark = isSystemInDarkTheme()
                var editingTheme by remember { mutableStateOf<KeyboardTheme?>(null) }

                // A simple back stack of screen names (saveable across rotation).
                var stack by rememberSaveable { mutableStateOf(listOf(Destination.HOME.name)) }
                val screen = Destination.valueOf(stack.last())
                // Which way pages move: forward when opening, backward when going back.
                var popping by remember { mutableStateOf(false) }
                val open: (Destination) -> Unit = {
                    popping = false
                    stack = stack + it.name
                }
                // Each page on the stack keeps its saved UI state (scroll position, collapsed top
                // bar), so going back returns to exactly where you were; a page you leave by going
                // back forgets it, so opening it again starts at the top.
                val pageStates = rememberSaveableStateHolder()
                val back: () -> Unit = {
                    if (stack.size > 1) {
                        popping = true
                        val left = stack.last()
                        stack = stack.dropLast(1)
                        if (left !in stack) pageStates.removeState(left)
                    }
                }
                requestedScreen.value?.let {
                    stack = listOf(Destination.HOME.name, it.name)
                    requestedScreen.value = null
                }
                // Predictive back (Android 13+): the page shrinks and slides with the finger, and
                // springs back if the gesture is cancelled.
                var backProgress by remember { mutableFloatStateOf(0f) }
                var backFromLeft by remember { mutableStateOf(true) }
                PredictiveBackHandler(enabled = stack.size > 1) { events ->
                    try {
                        events.collect { e ->
                            backProgress = e.progress
                            backFromLeft = e.swipeEdge == BackEventCompat.EDGE_LEFT
                        }
                        back()
                    } finally {
                        backProgress = 0f
                    }
                }
                val peek by animateFloatAsState(backProgress, spring(stiffness = Spring.StiffnessMediumLow), label = "peek")
                val theme = ThemeRepository.resolve(settings.themeId, customThemes, systemDark)
                val showWelcome by viewModel.showWelcome.collectAsStateWithLifecycle()

                // First run: the welcome flow, then the settings home fades in. Nothing is drawn
                // until the flag has loaded (the launch screen is still up then).
                AnimatedContent(
                    targetState = showWelcome,
                    transitionSpec = { fadeIn(tween(360)) togetherWith fadeOut(tween(240)) },
                    label = "welcome",
                ) { welcome ->
                if (welcome == true) {
                    WelcomeFlow(
                        settings = settings,
                        theme = theme,
                        setup = setup,
                        onApply = viewModel::applyWelcome,
                        // Opened again from Quick setup, it returns there (the page stack is kept).
                        onFinish = viewModel::finishWelcome,
                        onOpenKeyboardSettings = { startFirst(Intent(Settings.ACTION_INPUT_METHOD_SETTINGS), Intent(Settings.ACTION_SETTINGS)) },
                        onPickKeyboard = ::pickKeyboard,
                    )
                } else if (welcome == false) {

                // The floating keyboard button and its "try the keyboard" panel sit over every page.
                var trying by rememberSaveable { mutableStateOf(false) }
                val snackbars = remember { SnackbarHostState() }
                val scope = rememberCoroutineScope()
                val messages = remember(scope) { Messages(snackbars, scope) }
                // The row search just opened stays tinted for a moment.
                val highlight = remember { Highlight() }
                LaunchedEffect(highlight.title) {
                    if (highlight.title != null) {
                        delay(HIGHLIGHT_MS)
                        highlight.title = null
                    }
                }
                CompositionLocalProvider(LocalMessages provides messages, LocalHighlight provides highlight) {
                Box(Modifier.fillMaxSize()) {
                AnimatedContent(
                    targetState = screen,
                    // Black behind the pages: a page that fades while covered reads as dimmed.
                    modifier = Modifier.background(Color.Black).graphicsLayer {
                        val scale = 1f - 0.08f * peek
                        scaleX = scale
                        scaleY = scale
                        translationX = (if (backFromLeft) 1f else -1f) * peek * 24.dp.toPx()
                        shape = RoundedCornerShape((28 * peek).dp)
                        clip = peek > 0f
                    },
                    transitionSpec = {
                        // A page push: the new page glides in over the old one from the right edge,
                        // while the old one drifts a quarter to the left and dims. Back is the exact
                        // reverse, with the leaving page on top sliding off to the right.
                        // The motion starts a few frames late on purpose: the first frame composes and
                        // measures the whole new page (20–55 ms on a Pixel 7 Pro), and starting the
                        // clock during that frame made the page jump halfway in at once.
                        val slide = tween<IntOffset>(PAGE_MS, PAGE_DELAY_MS, PageEasing)
                        if (!popping) {
                            (slideInHorizontally(slide) { w -> w } togetherWith
                                (slideOutHorizontally(slide) { w -> -w / 4 } +
                                    fadeOut(tween(PAGE_MS, PAGE_DELAY_MS, LinearOutSlowInEasing), targetAlpha = 0.35f)))
                                .apply { targetContentZIndex = 1f }
                        } else {
                            ((slideInHorizontally(slide) { w -> -w / 4 } +
                                fadeIn(tween(PAGE_MS, PAGE_DELAY_MS, FastOutLinearInEasing), initialAlpha = 0.35f)) togetherWith
                                slideOutHorizontally(slide) { w -> w })
                                .apply { targetContentZIndex = -1f }
                        }.using(SizeTransform(clip = false))
                    },
                    label = "screen",
                ) { s ->
                    pageStates.SaveableStateProvider(s.name) {
                    // The theme the keyboard shows: a festival's on its day, unless one was picked.
                    val inUse = com.yeamin.jolpai.theme.Festivals
                        .active(java.time.LocalDate.now(), settings.festivalThemes, settings.skippedFestivals)?.theme ?: theme
                    when (s) {
                        Destination.HOME -> HomeScreen(
                            setup = setup,
                            settings = settings,
                            activeTheme = inUse,
                            learnedWordCount = learnedCount,
                            onOpenKeyboardSettings = { startFirst(Intent(Settings.ACTION_INPUT_METHOD_SETTINGS), Intent(Settings.ACTION_SETTINGS)) },
                            onPickKeyboard = ::pickKeyboard,
                            onOpen = open,
                            themes = listOf(BuiltInThemes.forSystem(systemDark)) + BuiltInThemes.all.filter { it.id != BuiltInThemes.MATERIAL_YOU_LIGHT.id && it.id != BuiltInThemes.MATERIAL_YOU_DARK.id } + customThemes,
                            onSelectTheme = { t ->
                                if (t.id != inUse.id) {
                                    viewModel.selectTheme(t.id) { undo -> messages.say(tr("${t.name} is on", "${t.name} চালু হয়েছে"), undo) }
                                }
                            },
                        )
                        Destination.SEARCH -> SettingsSearchScreen(
                            onOpen = { entry ->
                                highlight.title = if (entry.isScreen) null else entry.row
                                if (entry.screen == Destination.HOME) back() else open(entry.screen)
                            },
                            onBack = back,
                        )
                        Destination.LANGUAGES -> LanguagesScreen(viewModel, settings, back)
                        Destination.TYPING -> TypingScreen(viewModel, settings, back)
                        Destination.GESTURES -> GestureScreen(viewModel, settings, back)
                        Destination.LEARN_GESTURES -> LearnGesturesScreen({ open(Destination.GESTURES) }, back)
                        Destination.SUGGESTIONS -> SuggestionsScreen(viewModel, settings, personalWords.size, { open(Destination.DICTIONARY) }, back)
                        Destination.DICTIONARY -> DictionaryScreen(
                            words = personalWords,
                            onAdd = viewModel::addPersonalWord,
                            onRemove = viewModel::removePersonalWord,
                            onBack = back,
                        )
                        Destination.CLIPBOARD_SETTINGS -> ClipboardSettingsScreen(
                            viewModel, settings,
                            onOpenClipboard = { open(Destination.CLIPBOARD) },
                            onOpenSnippets = { open(Destination.SNIPPETS) },
                            onBack = back,
                        )
                        Destination.CLIPBOARD -> ClipboardScreen(
                            clips = clips,
                            folders = folders,
                            historyEnabled = settings.clipboardHistory,
                            onCopy = viewModel::copyClip,
                            onPin = viewModel::setClipPinned,
                            onFolder = viewModel::setClipFolder,
                            onDelete = viewModel::deleteClip,
                            onClearUnpinned = viewModel::clearUnpinnedClips,
                            onBack = back,
                        )
                        Destination.SNIPPETS -> SnippetsScreen(
                            snippets = snippets,
                            onSave = viewModel::saveSnippet,
                            onDelete = viewModel::deleteSnippet,
                            onAddPack = viewModel::addSnippetPack,
                            onBack = back,
                        )
                        Destination.TOOLBAR -> ToolbarScreen(settings.toolbar, viewModel::setToolbar, back, settings.panelPlacement, viewModel::setPanelPlacement)
                        Destination.VOICE -> VoiceScreen(viewModel, settings, voiceAvailability, back)
                        Destination.MEDIA -> MediaScreen(viewModel, settings, stickers, back)
                        Destination.THEMES -> ThemesScreen(viewModel, settings, customThemes, systemDark, onEdit = { editingTheme = it; open(Destination.THEME_EDITOR) }, onBack = back)
                        Destination.THEME_EDITOR -> editingTheme?.let { ThemeEditorScreen(viewModel, settings, it, back) } ?: back()
                        Destination.SIZE -> SizeScreen(viewModel, settings, theme, back)
                        Destination.KEY_FONT -> KeyFontScreen(viewModel, settings, theme, back)
                        Destination.SOUND -> SoundScreen(viewModel, settings, back)
                        Destination.PRIVACY -> PrivacyScreen(viewModel, settings, learnedCount, back)
                        Destination.BACKUP -> BackupScreen(viewModel, back)
                        Destination.ABOUT -> AboutScreen(back, onReport = { open(Destination.REPORT_BUG) })
                        Destination.TEST_FIELDS -> TestFieldsScreen(back)
                        Destination.STATS -> TypingStatsScreen(back)
                        Destination.QUICK_SETUP -> QuickSetupScreen(viewModel, settings, theme, back)
                        Destination.REPORT_BUG -> BugReportScreen(settings, setup, back)
                    }
                    }
                }
                // Hidden while another page's text field has the keyboard up, and on the page
                // of test fields (it is the same thing, bigger).
                AnimatedVisibility(
                    visible = !trying && !WindowInsets.isImeVisible && screen != Destination.TEST_FIELDS,
                    enter = scaleIn(initialScale = 0.6f) + fadeIn(),
                    exit = scaleOut(targetScale = 0.6f) + fadeOut(),
                    modifier = Modifier
                        .align(Alignment.BottomEnd)
                        .navigationBarsPadding()
                        .padding(end = 16.dp, bottom = 16.dp),
                ) {
                    TryKeyboardButton(expanded = screen == Destination.HOME, onClick = { trying = true })
                }
                TryKeyboardSheet(
                    visible = trying,
                    keyboardReady = setup.enabled && setup.selected,
                    onPickKeyboard = ::pickKeyboard,
                    onMoreFields = { open(Destination.TEST_FIELDS) },
                    onClose = { trying = false },
                )
                SnackbarHost(
                    snackbars,
                    Modifier
                        .align(Alignment.BottomCenter)
                        .navigationBarsPadding()
                        .padding(bottom = 76.dp), // clear of the floating button
                ) { Snackbar(it, shape = RoundedCornerShape(16.dp)) }
                }
                }
                }
                }
            }
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        handleScreenExtra(intent)
    }

    /**
     * Android 12+: keeps the launch screen up until its logo animation (splash_logo, 1 s) has
     * played, then lifts the mark and fades the screen into the app.
     */
    private fun playLaunchAnimation() {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.S) return
        val start = SystemClock.uptimeMillis()
        val content = findViewById<View>(android.R.id.content)
        content.viewTreeObserver.addOnPreDrawListener(object : ViewTreeObserver.OnPreDrawListener {
            override fun onPreDraw(): Boolean {
                if (SystemClock.uptimeMillis() - start < LAUNCH_HOLD_MS) return false
                content.viewTreeObserver.removeOnPreDrawListener(this)
                return true
            }
        })
        splashScreen.setOnExitAnimationListener { splash ->
            splash.iconView?.animate()
                ?.scaleX(1.25f)?.scaleY(1.25f)?.alpha(0f)
                ?.setInterpolator(AnticipateInterpolator(1.2f))
                ?.setDuration(320)
                ?.start()
            splash.animate().alpha(0f).setStartDelay(120).setDuration(260)
                .withEndAction { splash.remove() }
                .start()
        }
    }

    private fun handleScreenExtra(intent: Intent?) {
        when (intent?.getStringExtra(JolpaiImeService.EXTRA_SCREEN)) {
            "clipboard" -> requestedScreen.value = Destination.CLIPBOARD
            "voice" -> requestedScreen.value = Destination.VOICE
            "gifs", "stickers" -> requestedScreen.value = Destination.MEDIA
            "themes" -> requestedScreen.value = Destination.THEMES
        }
    }

    override fun onResume() {
        super.onResume()
        viewModel.refreshSetup()
    }

    /** The keyboard picker is a dialog over this screen, so focus returns here when it closes. */
    override fun onWindowFocusChanged(hasFocus: Boolean) {
        super.onWindowFocusChanged(hasFocus)
        if (!hasFocus) pickerPending = false // the chooser opened over this screen
        if (hasFocus) {
            dropPickerAnchor()
            viewModel.refreshSetup()
        }
    }

    /** An invisible text field focused while the chooser is asked for (see [pickKeyboard]). */
    private var pickerAnchor: EditText? = null

    private fun dropPickerAnchor() {
        val anchor = pickerAnchor ?: return
        if (pickerPending) return // still waiting for the chooser
        pickerAnchor = null
        getSystemService(InputMethodManager::class.java).hideSoftInputFromWindow(anchor.windowToken, 0)
        (anchor.parent as? ViewGroup)?.removeView(anchor)
    }

    /** True from asking for the keyboard chooser until it takes focus from this screen. */
    private var pickerPending = false

    /**
     * Opens the system keyboard chooser.
     *
     * Some phones build the chooser's list from the keyboard connected to a text field: with no
     * field focused, vivo OriginOS 6 (Android 16) shows "Select input method" with an empty list.
     * So an invisible text field takes focus first (connecting the current keyboard, without
     * showing it), and the chooser is asked for a moment later. Other skins ignore the request
     * entirely: if the chooser hasn't taken focus shortly after, the keyboard settings open instead.
     */
    private fun pickKeyboard() {
        val imm = getSystemService(InputMethodManager::class.java)
        val content = findViewById<ViewGroup>(android.R.id.content)
        val anchor = pickerAnchor ?: EditText(this).apply {
            alpha = 0f
            isFocusableInTouchMode = true
            showSoftInputOnFocus = false
            importantForAccessibility = View.IMPORTANT_FOR_ACCESSIBILITY_NO
            layoutParams = ViewGroup.LayoutParams(1, 1)
            content.addView(this)
            pickerAnchor = this
        }
        anchor.requestFocus()
        pickerPending = true
        anchor.postDelayed({
            runCatching { imm.showInputMethodPicker() }
            anchor.postDelayed({
                if (pickerPending && !isFinishing) {
                    pickerPending = false
                    dropPickerAnchor()
                    openDefaultKeyboardSettings()
                }
            }, PICKER_WAIT_MS)
        }, ANCHOR_SETTLE_MS)
    }

    private fun openDefaultKeyboardSettings() {
        Toast.makeText(this, tr("Choose “${DevTools.keyboardName}” as the default or current keyboard", "ডিফল্ট বা বর্তমান কীবোর্ড হিসেবে “${DevTools.keyboardName}” বেছে নিন"), Toast.LENGTH_LONG).show()
        startFirst(Intent(Settings.ACTION_INPUT_METHOD_SETTINGS), Intent(Settings.ACTION_SETTINGS))
    }
}

/** How long the keyboard chooser may take to appear before falling back to keyboard settings. */
private const val PICKER_WAIT_MS = 900L

/** Time for the invisible text field to connect to the keyboard before the chooser is asked for. */
private const val ANCHOR_SETTLE_MS = 250L

/** How long the launch screen stays up after onCreate, so its 1 s logo animation can finish. */
private const val LAUNCH_HOLD_MS = 850L

/** Page push timing: long enough to see, short enough not to wait for. */
internal const val PAGE_MS = 380

/** Lets the new page's heavy first frame pass before anything moves. */
internal const val PAGE_DELAY_MS = 50

/** A quick start that settles gently (iOS/Material page-push feel), no overshoot. */
internal val PageEasing = CubicBezierEasing(0.2f, 0.9f, 0.25f, 1f)

/** The app's screens. */

enum class Destination {
    HOME, LANGUAGES, TYPING, GESTURES, SUGGESTIONS, DICTIONARY, THEMES, THEME_EDITOR, SIZE, KEY_FONT, SOUND,
    CLIPBOARD_SETTINGS, CLIPBOARD, SNIPPETS, TOOLBAR, VOICE, MEDIA, PRIVACY, BACKUP, ABOUT, TEST_FIELDS, STATS, QUICK_SETUP, REPORT_BUG,
    LEARN_GESTURES, SEARCH,
}
