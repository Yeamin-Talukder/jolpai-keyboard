package com.yeamin.jolpai.ui

import android.Manifest
import android.content.Context
import android.content.pm.PackageManager
import android.provider.ContactsContract
import com.yeamin.jolpai.suggest.ContactNames

/** Reads contact names for suggestions. Only the display name is asked for: no numbers or emails. */
internal object ContactsReader {
    fun isAllowed(context: Context): Boolean =
        context.checkSelfPermission(Manifest.permission.READ_CONTACTS) == PackageManager.PERMISSION_GRANTED

    /** Call off the main thread. Empty if contacts can't be read. */
    fun read(context: Context): ContactNames = runCatching {
        val names = ArrayList<String>()
        context.contentResolver.query(
            ContactsContract.Contacts.CONTENT_URI,
            arrayOf(ContactsContract.Contacts.DISPLAY_NAME_PRIMARY),
            null,
            null,
            null,
        )?.use { cursor ->
            while (cursor.moveToNext()) cursor.getString(0)?.let(names::add)
        }
        ContactNames(names)
    }.getOrDefault(ContactNames.EMPTY)
}
