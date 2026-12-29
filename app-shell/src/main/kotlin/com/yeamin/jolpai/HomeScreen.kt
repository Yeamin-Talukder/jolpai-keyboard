package com.yeamin.jolpai

import androidx.annotation.DrawableRes
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.yeamin.jolpai.core.gesture.BuiltIns
import com.yeamin.jolpai.core.model.LayoutId
import com.yeamin.jolpai.core.settings.HapticLevel
import com.yeamin.jolpai.core.settings.KeyboardSettings
import com.yeamin.jolpai.theme.KeyboardTheme
import com.yeamin.jolpai.ui.R as UiR

/**
 * The settings home, kept simple: the app language at the top, setup status, What's new and
 * updates, four big tiles for what people change most, then three short groups. Trying the
 * keyboard is the floating button (MainActivity), so there's no text field here.
 */
@Composable
fun HomeScreen(
    setup: SetupStatus,
    settings: KeyboardSettings,
    learnedWordCount: Int,
    onOpenKeyboardSettings: () -> Unit,
    onPickKeyboard: () -> Unit,
    onOpen: (Destination) -> Unit,
    activeTheme: KeyboardTheme,
    themes: List<KeyboardTheme> = emptyList(),
    onSelectTheme: (KeyboardTheme) -> Unit = {},
) {
    val context = LocalContext.current
    val messages = LocalMessages.current
    val version = remember { deviceInfo(context).appVersion }
    var showNews by rememberSaveable { mutableStateOf(false) }
    // The update on offer whose changes "What's new" starts with; null when opened from its tile.
    var newsFor by remember { mutableStateOf<LatestRelease?>(null) }
    SettingsScaffold(
        tr("Jolpai Keyboard", "জলপাই কীবোর্ড"),
        onBack = null,
        actions = { LanguageSwitch(Modifier.padding(end = 12.dp)) },
    ) {
        // Until Jolpai is the keyboard, only the setup steps lead the page: updates and the
        // gesture lesson come after, so nobody has to look past them to finish.
        val setupDone = setup.enabled && setup.selected
        DevTools.openPerformance?.let { open -> // Jolpai Dev only
            SettingsGroup(tone = GroupTone.TERTIARY) {
                SettingsItem("Performance", "Speed, memory and crashes on this phone", UiR.drawable.ms_auto_awesome) { open(context) }
            }
        }
        SearchPill { onOpen(Destination.SEARCH) }
        SetupCard(setup, settings.enabledLayouts, onOpenKeyboardSettings, onPickKeyboard)
        if (setupDone) {
            val newsTile: @Composable (Modifier) -> Unit = { modifier ->
                WhatsNewTile(version, modifier) {
                    newsFor = null
                    showNews = true
                    HomeMemory.sawNews(context, version)
                }
            }
            if (DevTools.openPerformance == null) {
                UpdateSection(
                    version,
                    onNews = { release ->
                        // Without GitHub's API there are no notes to show here: open the release page.
                        if (release.notes.isEmpty()) {
                            openLink(context, release.pageUrl)
                        } else {
                            newsFor = release
                            showNews = true
                        }
                    },
                    newsTile = newsTile,
                )
            } else {
                // Jolpai Dev is built by hand; the release it would download is a different app.
                newsTile(Modifier.fillMaxWidth())
            }
            if (!HomeMemory.lessonHidden) {
                LearnGesturesBanner(
                    onClick = { onOpen(Destination.LEARN_GESTURES) },
                    onHide = {
                        HomeMemory.hideLesson(context, true)
                        messages.say(tr("Moved to Typing, below", "নিচে “টাইপিং” অংশে রাখা হলো")) { HomeMemory.hideLesson(context, false) }
                    },
                )
            }
        }

        // The four things people change most, as big tiles.
        Spacer(Modifier.height(2.dp))
        TileRow {
            HomeTile(
                tr("Languages", "ভাষা"),
                settings.enabledLayouts.joinToString(" · ") { shortName(it) },
                UiR.drawable.ms_language, GroupTone.PRIMARY,
            ) { onOpen(Destination.LANGUAGES) }
            HomeTile(tr("Themes", "থিম"), activeTheme.name, UiR.drawable.ms_palette, GroupTone.TERTIARY, theme = activeTheme) { onOpen(Destination.THEMES) }
        }
        TileRow {
            HomeTile(
                tr("Sound & vibration", "শব্দ ও ভাইব্রেশন"),
                listOf(
                    if (settings.keySound) tr("Sound on", "শব্দ চালু") else tr("Sound off", "শব্দ বন্ধ"),
                    if (settings.haptics == HapticLevel.OFF) tr("vibration off", "ভাইব্রেশন বন্ধ") else tr("vibration on", "ভাইব্রেশন চালু"),
                ).joinToString(" · "),
                UiR.drawable.ms_vibration, GroupTone.SECONDARY,
            ) { onOpen(Destination.SOUND) }
            HomeTile(
                tr("Size & layout", "আকার ও লেআউট"),
                listOfNotNull(
                    tr("Height ${settings.heightPortrait}%", "উচ্চতা ${num(settings.heightPortrait)}%"),
                    tr("number row", "সংখ্যার সারি").takeIf { settings.numberRow },
                ).joinToString(" · "),
                UiR.drawable.ms_height, GroupTone.SECONDARY,
            ) { onOpen(Destination.SIZE) }
        }

        if (themes.isNotEmpty()) QuickThemes(themes, activeTheme.id, { onOpen(Destination.THEMES) }, onSelectTheme)

        SettingsGroup(tr("Typing", "টাইপিং"), tone = GroupTone.PRIMARY) {
            HomeItem(
                tr("Easy setup", "সহজ সেটআপ"),
                tr("Like Ridmik or Gboard in one tap", "এক ট্যাপে রিদমিক বা জিবোর্ডের মতো"),
                UiR.drawable.ms_tune,
            ) { onOpen(Destination.QUICK_SETUP) }
            HomeItem(
                tr("Typing & gestures", "টাইপিং ও জেসচার"),
                tr("Capitals, full stop, swipe and hold", "বড় হাতের অক্ষর, দাঁড়ি, সোয়াইপ"),
                UiR.drawable.ms_keyboard,
            ) { onOpen(Destination.TYPING) }
            HomeItem(
                tr("Suggestions & spelling", "সাজেশন ও বানান"),
                when {
                    !settings.showSuggestions -> tr("Off", "বন্ধ")
                    settings.autoCorrect -> tr("Suggestions and autocorrect on", "সাজেশন ও অটোকারেক্ট চালু")
                    else -> tr("Suggestions on, autocorrect off", "সাজেশন চালু, অটোকারেক্ট বন্ধ")
                },
                UiR.drawable.ms_spellcheck,
            ) { onOpen(Destination.SUGGESTIONS) }
            // The lesson's banner is above until it is closed; from then on it is here.
            if (HomeMemory.lessonHidden || !setupDone) {
                HomeItem(
                    tr("Learn gestures", "জেসচার শিখুন"),
                    tr("Swipe, hold and double-tap", "সোয়াইপ, হোল্ড ও ডাবল-ট্যাপ"),
                    UiR.drawable.ms_gesture,
                ) { onOpen(Destination.LEARN_GESTURES) }
            }
        }

        SettingsGroup(tr("More features", "আরও সুবিধা"), tone = GroupTone.TERTIARY) {
            HomeItem(
                tr("Clipboard & snippets", "ক্লিপবোর্ড ও স্নিপেট"),
                if (settings.clipboardHistory) tr("Copy history on · ${settings.clipboardRetention.uiLabel}", "কপির ইতিহাস চালু · ${settings.clipboardRetention.uiLabel}")
                else tr("Copy history off", "কপির ইতিহাস বন্ধ"),
                UiR.drawable.ms_content_paste,
            ) { onOpen(Destination.CLIPBOARD_SETTINGS) }
            HomeItem(tr("Voice typing", "ভয়েস টাইপিং"), settings.voiceLanguage.uiLabel, UiR.drawable.ms_mic) { onOpen(Destination.VOICE) }
            HomeItem(
                tr("Emoji, GIFs & stickers", "ইমোজি, GIF ও স্টিকার"),
                if (com.yeamin.jolpai.ui.GifSources.name(settings) == null) tr("GIF search off", "GIF খোঁজা বন্ধ") else tr("GIF search on", "GIF খোঁজা চালু"),
                UiR.drawable.ms_add_reaction,
            ) { onOpen(Destination.MEDIA) }
            HomeItem(
                tr("Top bar & panels", "ওপরের বার ও প্যানেল"),
                settings.toolbar.joinToString(" · ") { toolbarName(it) }.ifEmpty { tr("None", "কিছু নেই") },
                UiR.drawable.ms_toolbar,
            ) { onOpen(Destination.TOOLBAR) }
            HomeItem(
                tr("Key font", "কী-এর ফন্ট"),
                settings.banglaKeyFont?.let { bn -> "${settings.keyFont.uiLabel} · ${bn.uiLabel}" } ?: settings.keyFont.uiLabel,
                UiR.drawable.ms_text_fields,
            ) { onOpen(Destination.KEY_FONT) }
            HomeItem(
                tr("Custom gestures", "নিজের মতো জেসচার"),
                if (!settings.gestures.enabled) {
                    tr("Off", "বন্ধ")
                } else {
                    val n = settings.gestures.activeCount(BuiltIns(settings.cursorSwipe, settings.doubleSpacePeriod))
                    tr("$n shortcut${if (n == 1) "" else "s"} on", "${num(n)}টি শর্টকাট চালু")
                },
                UiR.drawable.ms_gesture,
            ) { onOpen(Destination.GESTURES) }
            HomeItem(
                tr("Typing stats", "টাইপিংয়ের হিসাব"),
                tr("How much you type each day", "প্রতিদিন কত লেখেন"),
                UiR.drawable.ms_history,
            ) { onOpen(Destination.STATS) }
        }

        SettingsGroup(tr("Privacy & help", "গোপনীয়তা ও সাহায্য"), tone = GroupTone.PRIMARY) {
            HomeItem(
                tr("Privacy", "গোপনীয়তা"),
                if (settings.personalizedLearning) {
                    tr(
                        "Learning on · $learnedWordCount learned word${if (learnedWordCount == 1) "" else "s"}",
                        "শেখা চালু · ${num(learnedWordCount)}টি শেখা শব্দ",
                    )
                } else {
                    tr("Learning off", "শেখা বন্ধ")
                },
                UiR.drawable.ms_shield,
            ) { onOpen(Destination.PRIVACY) }
            HomeItem(
                tr("Backup & restore", "ব্যাকআপ ও রিস্টোর"),
                tr("Save settings and words to a file", "সেটিংস ও শব্দ ফাইলে রাখুন"),
                UiR.drawable.ms_backup,
            ) { onOpen(Destination.BACKUP) }
            HomeItem(
                tr("Report a problem", "সমস্যা জানান"),
                tr("Tell us what went wrong", "কী সমস্যা হলো জানান"),
                UiR.drawable.ms_bug_report,
            ) { onOpen(Destination.REPORT_BUG) }
            HomeItem(
                tr("About Jolpai", "জলপাই সম্পর্কে"),
                tr("Developer, permissions, credits", "ডেভেলপার, অনুমতি, কৃতজ্ঞতা"),
                UiR.drawable.ms_info,
            ) { onOpen(Destination.ABOUT) }
        }
    }

    if (showNews) WhatsNewSheet(version, newsFor) { showNews = false }
}

/** A row on the home page: its summary keeps to one line, so the list is quick to scan. */
@Composable
private fun HomeItem(title: String, summary: String, @DrawableRes icon: Int, onClick: () -> Unit) =
    SettingsItem(title, summary, icon, summaryLines = 1, onClick = onClick)

/** Two tiles side by side, both as tall as the taller one. */
@Composable
private fun TileRow(content: @Composable androidx.compose.foundation.layout.RowScope.() -> Unit) {
    Row(
        Modifier.fillMaxWidth().height(IntrinsicSize.Min),
        horizontalArrangement = Arrangement.spacedBy(10.dp),
        content = content,
    )
}

/** A big button: icon badge on top (beside a sketch of [theme], if given), then a name and what it's set to now. */
@Composable
private fun androidx.compose.foundation.layout.RowScope.HomeTile(
    title: String,
    summary: String,
    @DrawableRes icon: Int,
    tone: GroupTone,
    theme: KeyboardTheme? = null,
    onClick: () -> Unit,
) {
    val source = remember { MutableInteractionSource() }
    val pressed by source.collectIsPressedAsState()
    val scale by animateFloatAsState(
        if (pressed) 0.96f else 1f,
        spring(dampingRatio = 0.55f, stiffness = Spring.StiffnessMedium),
        label = "tilePress",
    )
    Surface(
        onClick = onClick,
        interactionSource = source,
        shape = RoundedCornerShape(24.dp),
        color = MaterialTheme.colorScheme.surfaceContainer,
        modifier = Modifier
            .weight(1f)
            .fillMaxHeight()
            .graphicsLayer { scaleX = scale; scaleY = scale },
    ) {
        Column(Modifier.padding(horizontal = 16.dp, vertical = 14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            // As tall as the sketch, so all four tiles' names line up.
            Row(Modifier.fillMaxWidth().heightIn(min = 48.dp), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                CompositionLocalProvider(LocalGroupTone provides tone) { IconBadge(icon, size = 44) }
                if (theme != null) SketchBody(theme)
            }
            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(title, style = MaterialTheme.typography.titleMedium, maxLines = 2, overflow = TextOverflow.Ellipsis)
                Text(
                    summary,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }
    }
}

/** "English" / "ইংরেজি" and the Bangla layouts' short names (অভ্র, জাতীয়, প্রভাত). */
private fun shortName(id: LayoutId): String = if (id == LayoutId.ENGLISH) tr("English", "ইংরেজি") else id.shortLabel

/**
 * A bold card that opens the gesture lessons: in the app's strongest colour so it stands out from
 * the soft cards. Its ✕ closes it for good; the lessons are then a row under Typing.
 */
@Composable
private fun LearnGesturesBanner(onClick: () -> Unit, onHide: () -> Unit) {
    val scheme = MaterialTheme.colorScheme
    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(26.dp),
        color = scheme.primary,
        contentColor = scheme.onPrimary,
        modifier = Modifier.fillMaxWidth(),
    ) {
        Row(Modifier.padding(start = 16.dp, end = 6.dp, top = 12.dp, bottom = 12.dp), verticalAlignment = Alignment.CenterVertically) {
            IconBadge(UiR.drawable.ms_gesture, container = scheme.onPrimary, tint = scheme.primary, size = 44)
            Spacer(Modifier.width(14.dp))
            Column(Modifier.weight(1f)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        tr("Learn gestures", "জেসচার শিখুন"),
                        Modifier.weight(1f, fill = false),
                        style = MaterialTheme.typography.titleMedium.copy(fontSize = 18.sp),
                        fontWeight = FontWeight.SemiBold,
                    )
                    Spacer(Modifier.width(8.dp))
                    Surface(shape = RoundedCornerShape(50), color = scheme.onPrimary) {
                        Text(
                            tr("NEW", "নতুন"),
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.Bold,
                            color = scheme.primary,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp),
                        )
                    }
                }
                Text(
                    tr("Swipe, hold and double-tap", "সোয়াইপ, হোল্ড ও ডাবল-ট্যাপ"),
                    style = MaterialTheme.typography.bodyMedium,
                )
            }
            IconButton(onClick = onHide) {
                MsIcon(UiR.drawable.ms_close, tr("Hide this", "লুকিয়ে রাখুন"), Modifier.size(22.dp), tint = scheme.onPrimary)
            }
        }
    }
}

/** Setup steps while Jolpai isn't the keyboard yet; afterwards a small "ready" card. */
@Composable
private fun SetupCard(setup: SetupStatus, layouts: List<LayoutId>, onOpenKeyboardSettings: () -> Unit, onPickKeyboard: () -> Unit) {
    val ready = setup.enabled && setup.selected
    // A soft gradient from the theme's primary to tertiary container colours.
    val gradient = Brush.linearGradient(
        listOf(MaterialTheme.colorScheme.primaryContainer, MaterialTheme.colorScheme.tertiaryContainer),
    )
    Surface(
        shape = RoundedCornerShape(26.dp),
        color = Color.Transparent,
        // A transparent surface would otherwise keep the page's text colour (white in dark mode),
        // which vanished on the light card.
        contentColor = MaterialTheme.colorScheme.onPrimaryContainer,
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column(Modifier.background(gradient).padding(start = 16.dp, end = 14.dp, top = 14.dp, bottom = 14.dp), verticalArrangement = Arrangement.spacedBy(14.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                IconBadge(
                    if (ready) UiR.drawable.ms_check_circle_fill else UiR.drawable.ms_keyboard,
                    container = MaterialTheme.colorScheme.primary,
                    tint = MaterialTheme.colorScheme.onPrimary,
                    size = 44,
                )
                Spacer(Modifier.width(14.dp))
                Column(Modifier.weight(1f)) {
                    Text(
                        if (ready) tr("Jolpai is ready", "জলপাই তৈরি") else tr("Finish setting up", "সেটআপ শেষ করুন"),
                        style = MaterialTheme.typography.titleMedium.copy(fontSize = 18.sp),
                    )
                    Text(
                        if (ready) layoutList(layouts)
                        else tr("Two quick steps and you can type", "দুটি সহজ ধাপ, তারপরই টাইপ করুন"),
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.8f),
                    )
                }
                if (ready) {
                    val label = tr("Switch keyboard", "কীবোর্ড বদলান")
                    Spacer(Modifier.width(8.dp))
                    FilledTonalButton(
                        onClick = onPickKeyboard,
                        contentPadding = PaddingValues(horizontal = 16.dp),
                        modifier = Modifier.semantics { contentDescription = label },
                    ) { Text(tr("Switch", "বদলান")) }
                }
            }
            if (!ready) {
                SetupStep(
                    1,
                    tr("Turn on Jolpai Keyboard", "জলপাই কীবোর্ড চালু করুন"),
                    tr(
                        "Switch on “${DevTools.keyboardName}” in the list. Android shows a warning; Jolpai keeps everything on your phone.",
                        "তালিকায় “${DevTools.keyboardName}” চালু করুন। অ্যান্ড্রয়েড একটা সতর্কবার্তা দেখাবে; জলপাই সব কিছু আপনার ফোনেই রাখে।",
                    ),
                    setup.enabled,
                    tr("Open keyboard list", "কীবোর্ডের তালিকা খুলুন"),
                    onOpenKeyboardSettings,
                    enabled = true,
                )
                SetupStep(
                    2,
                    tr("Choose Jolpai", "জলপাই বেছে নিন"),
                    tr("Pick “${DevTools.keyboardName}” in the keyboard chooser.", "কীবোর্ডের তালিকা থেকে “${DevTools.keyboardName}” বেছে নিন।"),
                    setup.selected,
                    tr("Choose keyboard", "কীবোর্ড বেছে নিন"),
                    onPickKeyboard,
                    enabled = setup.enabled,
                    help = tr("List empty? Set it in keyboard settings", "তালিকা খালি? কীবোর্ড সেটিংস থেকে বেছে নিন") to onOpenKeyboardSettings,
                )
            }
        }
    }
}

@Composable
internal fun SetupStep(
    number: Int, title: String, detail: String, done: Boolean, action: String, onAction: () -> Unit, enabled: Boolean,
    help: Pair<String, () -> Unit>? = null,
) {
    Row(verticalAlignment = Alignment.Top) {
        Surface(
            shape = RoundedCornerShape(50),
            color = if (done) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surface,
            modifier = Modifier.size(28.dp),
        ) {
            Row(horizontalArrangement = Arrangement.Center, verticalAlignment = Alignment.CenterVertically) {
                if (done) {
                    MsIcon(UiR.drawable.ms_check, tr("Done", "হয়ে গেছে"), Modifier.size(18.dp), MaterialTheme.colorScheme.onPrimary)
                } else {
                    Text(num(number), style = MaterialTheme.typography.labelLarge)
                }
            }
        }
        Spacer(Modifier.width(14.dp))
        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Text(title, style = MaterialTheme.typography.titleMedium)
            if (!done) {
                Text(detail, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                Button(onClick = onAction, enabled = enabled) { Text(action) }
                if (help != null) TextButton(onClick = help.second, enabled = enabled) { Text(help.first) }
            }
        }
    }
}

/** A row of theme sketches: tap to use one straight away, or see them all. */
@Composable
private fun QuickThemes(themes: List<KeyboardTheme>, activeId: String, onSeeAll: () -> Unit, onSelect: (KeyboardTheme) -> Unit) {
    Column(Modifier.fillMaxWidth()) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(
                tr("Quick themes", "এক ট্যাপে থিম"),
                style = MaterialTheme.typography.labelLarge,
                color = MaterialTheme.colorScheme.primary,
                modifier = Modifier.weight(1f).padding(start = 16.dp),
            )
            TextButton(onClick = onSeeAll) { Text(tr("See all", "সব দেখুন")) }
        }
        LazyRow(horizontalArrangement = Arrangement.spacedBy(10.dp), contentPadding = PaddingValues(horizontal = 4.dp)) {
            items(themes, key = { it.id }) { t ->
                val selected = t.id == activeId
                Column(
                    Modifier
                        .clip(RoundedCornerShape(18.dp))
                        .clickable { onSelect(t) }
                        .padding(6.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    ThemeSketch(t, selected)
                    Text(
                        t.name,
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Normal,
                        color = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                    )
                }
            }
        }
    }
}

/** The layouts that are on, as the space bar names them: "English, অভ্র and জাতীয়". */
private fun layoutList(layouts: List<LayoutId>): String {
    val names = layouts.map { shortName(it) }
    return if (names.size < 2) names.joinToString() else names.dropLast(1).joinToString(", ") + tr(" and ", " ও ") + names.last()
}

fun layoutBadge(id: LayoutId): String = when (id) {
    LayoutId.ENGLISH -> "En"
    LayoutId.AVRO -> "অ"
    LayoutId.NATIONAL -> "জা"
    LayoutId.PROBHAT -> "প্র"
}
