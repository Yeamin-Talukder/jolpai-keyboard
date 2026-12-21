package com.yeamin.jolpai.platform

/**
 * Where the engines' data files live on platforms without Java resources (the desktop apps).
 * Set it once, before loading anything, to the folder that holds `avro/`, `bn/`, `lm/` and so on.
 * On Android (the JVM) files are read from the app's Java resources and this is ignored.
 */
object EngineResources {
    var directory: String? = null
}

/** The bytes of a bundled data file such as `/bn/bangla-words.txt`, or null if it is missing. */
expect fun readResourceBytes(path: String): ByteArray?

/** A bundled text file's non-empty lines (UTF-8). Throws if the file is missing. */
fun readResourceLines(path: String): List<String> =
    readResourceText(path).lines().filter { it.isNotEmpty() }

/** A bundled text file (UTF-8). Throws if the file is missing. */
fun readResourceText(path: String): String =
    (readResourceBytes(path) ?: error("Missing resource $path")).decodeToString()

/** The bytes of the file at [path], or null if it can't be read. */
expect fun readFileBytes(path: String): ByteArray?

/** Adds [text] (UTF-8) to the end of the file at [path], creating it. False if it can't be written. */
expect fun appendToFile(path: String, text: String): Boolean

/** Replaces the file at [path] with [text] (UTF-8), through a temporary file. False if it fails. */
expect fun writeFile(path: String, text: String): Boolean

/** Milliseconds since 1970, like `System.currentTimeMillis()`. */
expect fun currentTimeMillis(): Long

/** A re-entrant lock, like `synchronized`: the same thread may take it again while holding it. */
expect class EngineLock() {
    fun lock()
    fun unlock()
}

inline fun <T> EngineLock.withLock(block: () -> T): T {
    lock()
    try {
        return block()
    } finally {
        unlock()
    }
}

/** The Unicode code point at [index], joining a surrogate pair (like `String.codePointAt`). */
fun CharSequence.codePointAt(index: Int): Int {
    val high = this[index]
    if (high.isHighSurrogate() && index + 1 < length) {
        val low = this[index + 1]
        if (low.isLowSurrogate()) return ((high.code - 0xD800) shl 10) + (low.code - 0xDC00) + 0x10000
    }
    return high.code
}

/** How many UTF-16 chars [codePoint] takes (like `Character.charCount`). */
fun charCount(codePoint: Int): Int = if (codePoint >= 0x10000) 2 else 1

/** A fixed-size set of flags, one bit each (a small stand-in for `java.util.BitSet`). */
class BitFlags(size: Int) {
    private val bits = LongArray((size + 63) / 64)

    operator fun get(i: Int): Boolean = bits[i ushr 6] and (1L shl (i and 63)) != 0L

    fun set(i: Int) {
        bits[i ushr 6] = bits[i ushr 6] or (1L shl (i and 63))
    }
}

/** Reads little-endian numbers from [bytes], starting at [position] (like a little-endian `ByteBuffer`). */
class LittleEndianReader(private val bytes: ByteArray, var position: Int = 0) {
    fun int(): Int {
        val p = position
        position += 4
        return (bytes[p].toInt() and 0xFF) or
            ((bytes[p + 1].toInt() and 0xFF) shl 8) or
            ((bytes[p + 2].toInt() and 0xFF) shl 16) or
            ((bytes[p + 3].toInt() and 0xFF) shl 24)
    }

    fun float(): Float = Float.fromBits(int())
}

/**
 * A map that keeps only the [maxSize] most recently used entries, like a `LinkedHashMap` in
 * access order with `removeEldestEntry`. Not thread-safe on its own.
 */
class LruCache<K, V : Any>(private val maxSize: Int) {
    private val map = LinkedHashMap<K, V>()

    val size: Int get() = map.size

    /** The value for [key], which then counts as the most recently used. */
    operator fun get(key: K): V? {
        val value = map.remove(key) ?: return null
        map[key] = value
        return value
    }

    operator fun set(key: K, value: V) {
        map.remove(key)
        map[key] = value
        if (map.size > maxSize) {
            val eldest = map.keys.iterator()
            eldest.next()
            eldest.remove()
        }
    }

    inline fun getOrPut(key: K, compute: () -> V): V = get(key) ?: compute().also { set(key, it) }

    fun clear() = map.clear()
}

/** Appends [codePoint] as one or two UTF-16 chars (like `StringBuilder.appendCodePoint`). */
fun StringBuilder.appendCodePointCompat(codePoint: Int): StringBuilder {
    if (codePoint < 0x10000) return append(codePoint.toChar())
    val v = codePoint - 0x10000
    append((0xD800 + (v ushr 10)).toChar())
    return append((0xDC00 + (v and 0x3FF)).toChar())
}
