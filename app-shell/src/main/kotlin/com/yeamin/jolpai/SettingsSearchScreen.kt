package com.yeamin.jolpai

import androidx.compose.foundation.clickable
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
 * Type a word (or a similar one, a typo, Bangla or Banglish) and open the screen that has the
 * setting: "vibrate" → Sound & vibration.
 */
@Composable
fun SettingsSearchScreen(onOpen: (Destination) -> Unit, onBack: () -> Unit) {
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
        when {
            query.isBlank() -> SettingsNote(
                tr(
                    "Type what you are looking for. A similar word, a typo or Bangla in English letters works too.",
                    "যা খুঁজছেন তা লিখুন। কাছাকাছি শব্দ, বানান ভুল বা ইংরেজি হরফে বাংলাও চলবে।",
                ),
            )
            results.isEmpty() -> SettingsNote(
                tr("Nothing found for “${query.trim()}”. Try another word.", "“${query.trim()}” পাওয়া যায়নি। অন্য শব্দ লিখে দেখুন।"),
            )
            else -> SettingsGroup {
                results.forEach { e ->
                    SettingsItem(
                        title = if (AppLanguage.bangla) e.bn else e.en,
                        summary = if (e.isScreen) tr("Settings page", "সেটিংসের পাতা")
                        else (if (AppLanguage.bangla) e.sectionBn else e.sectionEn),
                        icon = UiR.drawable.ms_search,
                    ) {
                        keyboard?.hide()
                        onOpen(e.screen)
                    }
                }
            }
        }
    }
}
