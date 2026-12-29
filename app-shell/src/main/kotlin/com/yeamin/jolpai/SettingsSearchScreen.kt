package com.yeamin.jolpai

import androidx.annotation.DrawableRes
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.unit.dp
import com.yeamin.jolpai.ui.R as UiR

/** The pill at the top of Home that opens settings search. */
@Composable
fun SearchPill(onClick: () -> Unit) {
    Surface(
        onClick = onClick,
        modifier = Modifier.fillMaxWidth().heightIn(min = 52.dp),
        shape = RoundedCornerShape(26.dp),
        color = MaterialTheme.colorScheme.surfaceContainerHigh,
    ) {
        Row(Modifier.padding(horizontal = 18.dp), verticalAlignment = Alignment.CenterVertically) {
            MsIcon(UiR.drawable.ms_search, null, tint = MaterialTheme.colorScheme.onSurfaceVariant)
            Spacer(Modifier.width(12.dp))
            Text(
                tr("Search settings", "সেটিংস খুঁজুন"),
                style = MaterialTheme.typography.bodyLarge,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}

/**
 * Type a word (or a similar one, a typo, Bangla or Banglish) and open the page that has the
 * setting, scrolled to it: "vibrate" → Sound & vibration. Before typing, the settings people look
 * for most are one tap away.
 */
@Composable
fun SettingsSearchScreen(onOpen: (SettingEntry) -> Unit, onBack: () -> Unit) {
    var query by rememberSaveable { mutableStateOf("") }
    val focus = remember { FocusRequester() }
    val keyboard = LocalSoftwareKeyboardController.current
    LaunchedEffect(Unit) { focus.requestFocus() }
    val results = remember(query) { SettingsIndex.search(query) }

    SettingsScaffold(tr("Search settings", "সেটিংস খুঁজুন"), onBack) {
        OutlinedTextField(
            value = query,
            onValueChange = { query = it },
            modifier = Modifier.fillMaxWidth().focusRequester(focus),
            singleLine = true,
            shape = RoundedCornerShape(26.dp),
            placeholder = { Text(tr("e.g. vibrate, dark, spelling, ভাষা", "যেমন: ভাইব্রেশন, থিম, বানান, vibrate")) },
            leadingIcon = { MsIcon(UiR.drawable.ms_search, null) },
            trailingIcon = {
                if (query.isNotEmpty()) {
                    IconButton(onClick = { query = "" }) { MsIcon(UiR.drawable.ms_close, tr("Clear", "মুছুন")) }
                }
            },
            keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
            keyboardActions = KeyboardActions(onSearch = { keyboard?.hide() }),
        )
        val open: (SettingEntry) -> Unit = {
            keyboard?.hide()
            onOpen(it)
        }
        when {
            query.isBlank() -> {
                Results(tr("People often look for", "অনেকে যা খোঁজেন"), SettingsIndex.popular, open)
                SettingsNote(
                    tr(
                        "A similar word, a typo or Bangla in English letters works too.",
                        "কাছাকাছি শব্দ, বানান ভুল বা ইংরেজি হরফে বাংলাও চলবে।",
                    ),
                )
            }
            results.isEmpty() -> SettingsNote(
                tr("Nothing found for “${query.trim()}”. Try another word.", "“${query.trim()}” পাওয়া যায়নি। অন্য শব্দ লিখে দেখুন।"),
            )
            else -> Results(null, results, open)
        }
    }
}

/** Found settings, each with its page's icon and name. */
@Composable
private fun Results(title: String?, entries: List<SettingEntry>, onOpen: (SettingEntry) -> Unit) {
    // Its own highlight: the row being opened is pointed out on its page, not here.
    CompositionLocalProvider(LocalHighlight provides remember { Highlight() }) {
        SettingsGroup(title) {
            entries.forEach { e ->
                SettingsItem(
                    title = tr(e.en, e.bn),
                    summary = if (e.isScreen) tr("Settings page", "সেটিংসের পাতা") else tr(e.sectionEn, e.sectionBn),
                    icon = pageIcon(e.screen),
                ) { onOpen(e) }
            }
        }
    }
}

/** A page's icon, as on the home page. */
@DrawableRes
private fun pageIcon(page: Destination): Int = when (page) {
    Destination.LANGUAGES -> UiR.drawable.ms_language
    Destination.TYPING -> UiR.drawable.ms_keyboard
    Destination.GESTURES, Destination.LEARN_GESTURES -> UiR.drawable.ms_gesture
    Destination.SUGGESTIONS -> UiR.drawable.ms_spellcheck
    Destination.DICTIONARY -> UiR.drawable.ms_menu_book
    Destination.THEMES, Destination.THEME_EDITOR -> UiR.drawable.ms_palette
    Destination.SIZE -> UiR.drawable.ms_height
    Destination.KEY_FONT -> UiR.drawable.ms_text_fields
    Destination.SOUND -> UiR.drawable.ms_vibration
    Destination.CLIPBOARD_SETTINGS, Destination.CLIPBOARD -> UiR.drawable.ms_content_paste
    Destination.SNIPPETS -> UiR.drawable.ms_short_text
    Destination.TOOLBAR -> UiR.drawable.ms_toolbar
    Destination.VOICE -> UiR.drawable.ms_mic
    Destination.MEDIA -> UiR.drawable.ms_add_reaction
    Destination.PRIVACY -> UiR.drawable.ms_shield
    Destination.BACKUP -> UiR.drawable.ms_backup
    Destination.ABOUT -> UiR.drawable.ms_info
    Destination.STATS -> UiR.drawable.ms_history
    Destination.QUICK_SETUP -> UiR.drawable.ms_tune
    Destination.REPORT_BUG -> UiR.drawable.ms_bug_report
    Destination.HOME -> UiR.drawable.ms_new_releases
    Destination.SEARCH, Destination.TEST_FIELDS -> UiR.drawable.ms_search
}
