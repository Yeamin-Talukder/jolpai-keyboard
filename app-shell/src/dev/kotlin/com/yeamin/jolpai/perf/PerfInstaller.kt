package com.yeamin.jolpai.perf

import android.content.ContentProvider
import android.content.ContentValues
import android.content.Intent
import android.database.Cursor
import android.net.Uri
import androidx.core.content.FileProvider
import com.yeamin.jolpai.DevTools
import com.yeamin.jolpai.ui.PerfProbe

/**
 * Switches the recorder on as the app's process starts, before the keyboard service exists. A
 * provider is only used because Android creates providers first; it serves no data.
 */
class PerfInstaller : ContentProvider() {

    override fun onCreate(): Boolean {
        val context = context ?: return false
        val recorder = PerfRecorder.get(context)
        PerfProbe.listener = recorder
        DevTools.keyboardName = "Jolpai Dev"
        DevTools.openPerformance = { from -> from.startActivity(Intent(from, PerfActivity::class.java)) }
        val previous = Thread.getDefaultUncaughtExceptionHandler()
        Thread.setDefaultUncaughtExceptionHandler { thread, error ->
            runCatching { recorder.recordCrash(error) }
            previous?.uncaughtException(thread, error)
        }
        return true
    }

    override fun query(uri: Uri, projection: Array<out String>?, selection: String?, selectionArgs: Array<out String>?, sortOrder: String?): Cursor? = null
    override fun getType(uri: Uri): String? = null
    override fun insert(uri: Uri, values: ContentValues?): Uri? = null
    override fun delete(uri: Uri, selection: String?, selectionArgs: Array<out String>?): Int = 0
    override fun update(uri: Uri, values: ContentValues?, selection: String?, selectionArgs: Array<out String>?): Int = 0
}

/** A name of its own, so it doesn't clash with the clipboard's FileProvider in the manifest. */
class PerfFileProvider : FileProvider()
