package com.yeamin.jolpai.platform

import kotlinx.cinterop.ExperimentalForeignApi
import kotlinx.cinterop.alloc
import kotlinx.cinterop.addressOf
import kotlinx.cinterop.convert
import kotlinx.cinterop.free
import kotlinx.cinterop.memScoped
import kotlinx.cinterop.nativeHeap
import kotlinx.cinterop.ptr
import kotlinx.cinterop.usePinned
import kotlinx.cinterop.value
import platform.windows.CREATE_ALWAYS
import platform.windows.CRITICAL_SECTION
import platform.windows.CloseHandle
import platform.windows.CreateFileW
import platform.windows.DWORDVar
import platform.windows.DeleteCriticalSection
import platform.windows.EnterCriticalSection
import platform.windows.FILE_APPEND_DATA
import platform.windows.FILE_ATTRIBUTE_NORMAL
import platform.windows.FILE_SHARE_READ
import platform.windows.FILETIME
import platform.windows.GENERIC_READ
import platform.windows.GENERIC_WRITE
import platform.windows.GetFileSizeEx
import platform.windows.GetSystemTimeAsFileTime
import platform.windows.INVALID_HANDLE_VALUE
import platform.windows.InitializeCriticalSection
import platform.windows.LARGE_INTEGER
import platform.windows.LeaveCriticalSection
import platform.windows.MOVEFILE_REPLACE_EXISTING
import platform.windows.MoveFileExW
import platform.windows.OPEN_ALWAYS
import platform.windows.OPEN_EXISTING
import platform.windows.ReadFile
import platform.windows.WriteFile
import kotlin.experimental.ExperimentalNativeApi
import kotlin.native.ref.createCleaner

// Files go through the wide Windows calls: a user folder may have a Bangla name, which the C
// library's fopen can't open. Paths may use / or \.

actual fun readResourceBytes(path: String): ByteArray? {
    val dir = EngineResources.directory ?: return null
    return readFileBytes(dir.trimEnd('/', '\\') + "/" + path.trimStart('/'))
}

@OptIn(ExperimentalForeignApi::class)
actual fun readFileBytes(path: String): ByteArray? = memScoped {
    val file = CreateFileW(path, GENERIC_READ, FILE_SHARE_READ.convert(), null, OPEN_EXISTING.convert(), FILE_ATTRIBUTE_NORMAL.convert(), null)
    if (file == INVALID_HANDLE_VALUE) return null
    try {
        val size = alloc<LARGE_INTEGER>()
        if (GetFileSizeEx(file, size.ptr) == 0 || size.QuadPart > Int.MAX_VALUE) return null
        val bytes = ByteArray(size.QuadPart.toInt())
        var done = 0
        val read = alloc<DWORDVar>()
        while (done < bytes.size) {
            val ok = bytes.usePinned { ReadFile(file, it.addressOf(done), (bytes.size - done).convert(), read.ptr, null) }
            if (ok == 0 || read.value == 0u) return null
            done += read.value.toInt()
        }
        bytes
    } finally {
        CloseHandle(file)
    }
}

@OptIn(ExperimentalForeignApi::class)
private fun write(path: String, access: UInt, disposition: Int, text: String): Boolean = memScoped {
    val bytes = text.encodeToByteArray()
    val file = CreateFileW(path, access, FILE_SHARE_READ.convert(), null, disposition.convert(), FILE_ATTRIBUTE_NORMAL.convert(), null)
    if (file == INVALID_HANDLE_VALUE) return false
    try {
        if (bytes.isEmpty()) return true
        val written = alloc<DWORDVar>()
        val ok = bytes.usePinned { WriteFile(file, it.addressOf(0), bytes.size.convert(), written.ptr, null) }
        ok != 0 && written.value.toInt() == bytes.size
    } finally {
        CloseHandle(file)
    }
}

actual fun appendToFile(path: String, text: String): Boolean = write(path, FILE_APPEND_DATA.toUInt(), OPEN_ALWAYS, text)

actual fun writeFile(path: String, text: String): Boolean {
    val tmp = "$path.tmp"
    // rename() on Windows refuses to replace a file; MoveFileEx does it.
    return write(tmp, GENERIC_WRITE.toUInt(), CREATE_ALWAYS, text) &&
        MoveFileExW(tmp, path, MOVEFILE_REPLACE_EXISTING.toUInt()) != 0
}

@OptIn(ExperimentalForeignApi::class)
actual fun currentTimeMillis(): Long = memScoped {
    val t = alloc<FILETIME>()
    GetSystemTimeAsFileTime(t.ptr)
    // 100 ns steps since 1601 → milliseconds since 1970
    ((t.dwHighDateTime.toLong() shl 32) or t.dwLowDateTime.toLong()) / 10_000 - 11_644_473_600_000L
}

/** A Windows critical section, which the same thread may enter again while inside it. */
@OptIn(ExperimentalForeignApi::class, ExperimentalNativeApi::class)
actual class EngineLock actual constructor() {
    private val section = nativeHeap.alloc<CRITICAL_SECTION>().also { InitializeCriticalSection(it.ptr) }

    @Suppress("unused")
    private val cleaner = createCleaner(section) {
        DeleteCriticalSection(it.ptr)
        nativeHeap.free(it)
    }

    actual fun lock() = EnterCriticalSection(section.ptr)

    actual fun unlock() = LeaveCriticalSection(section.ptr)
}
