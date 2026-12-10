package com.yeamin.jolpai.ui

import android.view.Window

/** What a performance recorder is told by the keyboard. Only the Jolpai Dev build sets one. */
interface PerfListener {
    /** A traced section ([name] starts with "Jolpai.") took [nanos]. Called on any thread. */
    fun onDuration(name: String, nanos: Long)

    /** A finger went down on the keys at [eventTimeMillis] (uptime clock). */
    fun onTouchDown(eventTimeMillis: Long)

    fun onKeyboardShown(window: Window?)

    fun onKeyboardHidden()
}

/** Where the keyboard reports to. Null, the normal case, costs one field read per section. */
object PerfProbe {
    @Volatile
    var listener: PerfListener? = null
}
