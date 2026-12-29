package com.yeamin.jolpai

import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier

/** F-Droid build: the F-Droid app updates Jolpai, so it has no updater of its own. */
const val IN_APP_UPDATES = false

/** Only "What's new": there is nothing to check for here. */
@Composable
@Suppress("UNUSED_PARAMETER")
fun UpdateSection(version: String, onNews: (LatestRelease) -> Unit, newsTile: @Composable (Modifier) -> Unit) =
    newsTile(Modifier.fillMaxWidth())
