package com.yeamin.jolpai.platform

import kotlinx.cinterop.ExperimentalForeignApi
import kotlinx.cinterop.addressOf
import kotlinx.cinterop.usePinned
import platform.posix.SEEK_END
import platform.posix.SEEK_SET
import platform.posix.fclose
import platform.posix.fopen
import platform.posix.fread
import platform.posix.fseek
import platform.posix.ftell
import platform.posix.fwrite
import platform.posix.rename

actual fun readResourceBytes(path: String): ByteArray? {
    val dir = EngineResources.directory ?: return null
    return readFileBytes(dir.trimEnd('/') + "/" + path.trimStart('/'))
}

@OptIn(ExperimentalForeignApi::class)
actual fun readFileBytes(path: String): ByteArray? {
    val file = fopen(path, "rb") ?: return null
    try {
        if (fseek(file, 0, SEEK_END) != 0) return null
        val size = ftell(file)
        if (size < 0) return null
        fseek(file, 0, SEEK_SET)
        val bytes = ByteArray(size.toInt())
        if (bytes.isEmpty()) return bytes
        val read = bytes.usePinned { fread(it.addressOf(0), 1u, bytes.size.toULong(), file) }
        return if (read.toLong() == bytes.size.toLong()) bytes else null
    } finally {
        fclose(file)
    }
}

@OptIn(ExperimentalForeignApi::class)
private fun write(path: String, mode: String, text: String): Boolean {
    val bytes = text.encodeToByteArray()
    val file = fopen(path, mode) ?: return false
    try {
        if (bytes.isEmpty()) return true
        val written = bytes.usePinned { fwrite(it.addressOf(0), 1u, bytes.size.toULong(), file) }
        return written.toLong() == bytes.size.toLong()
    } finally {
        fclose(file)
    }
}

actual fun appendToFile(path: String, text: String): Boolean = write(path, "ab", text)

actual fun writeFile(path: String, text: String): Boolean {
    val tmp = "$path.tmp"
    return write(tmp, "wb", text) && rename(tmp, path) == 0
}
