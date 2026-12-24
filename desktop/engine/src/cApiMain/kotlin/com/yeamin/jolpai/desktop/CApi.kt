@file:OptIn(ExperimentalForeignApi::class, ExperimentalNativeApi::class)

package com.yeamin.jolpai.desktop

import com.yeamin.jolpai.platform.EngineLock
import com.yeamin.jolpai.platform.withLock
import kotlinx.cinterop.ByteVar
import kotlinx.cinterop.CPointer
import kotlinx.cinterop.ExperimentalForeignApi
import kotlinx.cinterop.set
import kotlinx.cinterop.toKStringFromUtf8
import kotlin.concurrent.Volatile
import kotlin.experimental.ExperimentalNativeApi
import kotlin.native.CName

// The C functions of the engine library: JolpaiEngine.dll, called by Jolpai.exe
// (desktop/windows/app/Engine.cpp), and libJolpaiEngine.so (desktop/linux/core/Engine.cpp).
// Text is UTF-8, ending in a zero byte. Functions that give text write it to `out` (up to
// `capacity` bytes) and return its length in bytes, or -1 when it doesn't fit or something failed;
// no Kotlin exception ever reaches the C++ side. Any thread may call them.

private val lock = EngineLock()
@Volatile private var engine: MacEngine? = null
private val sessions = HashMap<Int, TypingSession>()
private var nextSession = 1
private var showChoices = true

/** Starts the engine on [data] (the folder with avro/, bn/, lm/), remembering words in [history]. */
@CName("jolpai_start")
fun start(data: CPointer<ByteVar>, history: CPointer<ByteVar>?): Int = guarded(0) {
    if (engine == null) engine = MacEngine(data.toKStringFromUtf8(), history?.toKStringFromUtf8())
    1
}

/** Loads the dictionary and the AI model: slow, so call it on a thread of its own. 1 when ready. */
@CName("jolpai_load")
fun load(): Int = try { // not under the lock: typing works (by the rules alone) while this runs
    engine?.load()
    if (engine?.isReady == true) 1 else 0
} catch (_: Throwable) {
    0
}

/** `ai`, `learning` or `choices`, on (1) or off (0). */
@CName("jolpai_set")
fun set(name: CPointer<ByteVar>, on: Int): Unit = guarded(Unit) {
    when (name.toKStringFromUtf8()) {
        "ai" -> engine?.useModel = on != 0
        "learning" -> engine?.learning = on != 0
        "choices" -> {
            showChoices = on != 0
            sessions.values.forEach { it.showChoices = showChoices }
        }
    }
}

@CName("jolpai_forget")
fun forget(): Unit = guarded(Unit) { engine?.forgetLearned() }

/** A session for one app's text fields; 0 if the engine isn't started. */
@CName("jolpai_open")
fun open(): Int = guarded(0) {
    val e = engine ?: return@guarded 0
    val id = nextSession++
    sessions[id] = TypingSession(e).also { it.showChoices = showChoices }
    id
}

@CName("jolpai_close")
fun close(session: Int): Unit = guarded(Unit) { sessions.remove(session) }

/** Answers one [TypingProtocol] request. */
@CName("jolpai_request")
fun request(session: Int, text: CPointer<ByteVar>, out: CPointer<ByteVar>, capacity: Int): Int = guarded(-1) {
    val s = sessions[session] ?: return@guarded -1
    put(TypingProtocol.answer(s, text.toKStringFromUtf8()), out, capacity)
}

/** [text] by the Avro rules alone, without the dictionary (for the Avro guide). */
@CName("jolpai_convert")
fun convert(text: CPointer<ByteVar>, out: CPointer<ByteVar>, capacity: Int): Int = guarded(-1) {
    val e = engine ?: return@guarded -1
    val words = text.toKStringFromUtf8().split(' ')
    put(words.joinToString(" ") { if (it.isEmpty()) "" else e.avroPhonetic(it) }, out, capacity)
}

/** What Bijoy types for the key [key], as on a US keyboard; empty when it has nothing. */
@CName("jolpai_bijoy_key")
fun bijoyKey(key: Int, out: CPointer<ByteVar>, capacity: Int): Int = guarded(-1) {
    put(engine?.bijoyKeys()?.get(key.toChar().toString()).orEmpty(), out, capacity)
}

private fun put(text: String, out: CPointer<ByteVar>, capacity: Int): Int {
    val bytes = text.encodeToByteArray()
    if (bytes.size >= capacity) return -1
    for (i in bytes.indices) out[i] = bytes[i]
    out[bytes.size] = 0
    return bytes.size
}

private inline fun <T> guarded(failed: T, block: () -> T): T = try {
    lock.withLock(block)
} catch (_: Throwable) {
    failed
}
