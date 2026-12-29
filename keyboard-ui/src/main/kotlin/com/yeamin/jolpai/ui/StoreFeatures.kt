package com.yeamin.jolpai.ui

import com.yeamin.jolpai.core.model.ToolbarItem

// Offline translation and AI proofreading need Google's ML Kit, which is not open source. The
// "full" flavor has them (src/full); the "fdroid" flavor has stand-ins that do nothing (src/fdroid).

/** Whether offline Bangla translation can run yet. */
enum class TranslateStatus { CHECKING, NOT_DOWNLOADED, DOWNLOADING, READY, FAILED }

/** Whether on-device AI proofreading can run on this phone. */
enum class AiStatus { UNAVAILABLE, DOWNLOADABLE, DOWNLOADING, AVAILABLE }

/** The tools this build has: all of them, or all but Translate in the F-Droid build. */
fun List<ToolbarItem>.inThisBuild(): List<ToolbarItem> =
    if (OfflineTranslator.AVAILABLE) this else filter { it != ToolbarItem.TRANSLATE }
