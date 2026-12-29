package com.yeamin.jolpai

import androidx.compose.material3.SnackbarDuration
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.SnackbarResult
import androidx.compose.runtime.staticCompositionLocalOf
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.launch

/**
 * Short messages at the bottom of any settings page, with Undo where a tap changed something
 * ("Marina is on · Undo"). A new message replaces the one on screen.
 */
class Messages(val host: SnackbarHostState, private val scope: CoroutineScope) {
    fun say(text: String, undo: (() -> Unit)? = null) {
        host.currentSnackbarData?.dismiss()
        scope.launch {
            val result = host.showSnackbar(
                message = text,
                actionLabel = if (undo != null) tr("Undo", "ফেরান") else null,
                duration = SnackbarDuration.Short,
            )
            if (result == SnackbarResult.ActionPerformed) undo?.invoke()
        }
    }
}

/** The app's [Messages], shown by MainActivity above the floating keyboard button. */
val LocalMessages = staticCompositionLocalOf<Messages> { error("No Messages here") }
