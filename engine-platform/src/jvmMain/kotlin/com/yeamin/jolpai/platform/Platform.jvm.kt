package com.yeamin.jolpai.platform

import java.io.File
import java.util.concurrent.locks.ReentrantLock

actual fun readResourceBytes(path: String): ByteArray? =
    EngineResources::class.java.getResourceAsStream(path)?.use { it.readBytes() }

actual fun readFileBytes(path: String): ByteArray? = runCatching { File(path).readBytes() }.getOrNull()

actual fun appendToFile(path: String, text: String): Boolean = runCatching { File(path).appendText(text) }.isSuccess

actual fun writeFile(path: String, text: String): Boolean = runCatching {
    val tmp = File("$path.tmp")
    tmp.writeText(text)
    check(tmp.renameTo(File(path)))
}.isSuccess

actual fun currentTimeMillis(): Long = System.currentTimeMillis()

actual class EngineLock actual constructor() {
    private val lock = ReentrantLock()

    actual fun lock() = lock.lock()

    actual fun unlock() = lock.unlock()
}
