package com.yeamin.jolpai.ui

import android.content.Context

/**
 * F-Droid build: no Gemini Nano proofreading (ML Kit is not open source). Always UNAVAILABLE, so
 * the Check card doesn't offer it; Jolpai's own offline checker works as usual.
 */
class AiProofreader(@Suppress("UNUSED_PARAMETER") context: Context) {
    fun status(result: (AiStatus) -> Unit) = result(AiStatus.UNAVAILABLE)
    fun download(done: (Boolean) -> Unit) = done(false)
    fun proofread(text: String, result: (String?) -> Unit) = result(null)
    fun close() = Unit

    companion object {
        const val MAX_CHARS = 800
    }
}
