package com.yeamin.jolpai.ui

import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow

/** F-Droid build: no translation (ML Kit is not open source). Nothing in the app opens it. */
class OfflineTranslator {
    val status: StateFlow<TranslateStatus> = MutableStateFlow(TranslateStatus.FAILED)

    fun refresh() = Unit
    fun download() = Unit
    fun translate(text: String, intoBangla: Boolean, result: (String?) -> Unit) = result(null)
    fun delete(done: () -> Unit = {}) = done()
    fun close() = Unit

    companion object {
        const val AVAILABLE = false
        const val PACK_SIZE_MB = 0
    }
}
