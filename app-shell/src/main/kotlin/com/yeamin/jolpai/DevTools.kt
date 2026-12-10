package com.yeamin.jolpai

import android.content.Context

/** What the Jolpai Dev build (src/dev) adds to the app. Everything here is null in other builds. */
object DevTools {
    /** The name to look for in Android's keyboard list. */
    @Volatile
    var keyboardName: String = "Jolpai Keyboard"

    /** Opens the performance dashboard. */
    @Volatile
    var openPerformance: ((Context) -> Unit)? = null
}
