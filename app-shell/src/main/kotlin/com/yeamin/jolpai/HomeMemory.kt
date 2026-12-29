package com.yeamin.jolpai

import android.content.Context
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue

/**
 * What the home page remembers for itself (not a keyboard setting, so not in backups): which
 * version's "What's new" was opened, and whether the gesture lesson's banner was closed.
 */
object HomeMemory {
    private const val PREFS = "app_ui"
    private const val NEWS_SEEN = "news_seen"
    private const val LESSON_HIDDEN = "lesson_hidden"

    /** The version whose changes were opened last; "What's new" has a dot until it is this one. */
    var newsSeen by mutableStateOf<String?>(null)
        private set

    var lessonHidden by mutableStateOf(false)
        private set

    fun load(context: Context) {
        val prefs = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
        newsSeen = prefs.getString(NEWS_SEEN, null)
        lessonHidden = prefs.getBoolean(LESSON_HIDDEN, false)
    }

    fun sawNews(context: Context, version: String) {
        newsSeen = version
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE).edit().putString(NEWS_SEEN, version).apply()
    }

    fun hideLesson(context: Context, hidden: Boolean) {
        lessonHidden = hidden
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE).edit().putBoolean(LESSON_HIDDEN, hidden).apply()
    }
}
