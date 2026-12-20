package com.yeamin.jolpai.ui

import android.content.Context
import android.graphics.Paint
import android.graphics.Typeface
import androidx.compose.ui.text.font.FontFamily
import androidx.core.content.res.ResourcesCompat
import androidx.core.graphics.PaintCompat
import java.util.concurrent.ConcurrentHashMap

/**
 * Which emoji can be shown, and with whose pictures. Each phone draws emoji with its own system
 * font, and an older Android lacks the newer ones (Android 10 has nothing after 2019). Those are
 * drawn from a small bundled font instead (noto_color_emoji_newer: Noto Color Emoji cut down to the
 * emoji added in Emoji 12.0 and later), so they can still be picked and seen. The phone's own
 * picture is always used when it has one, and the bundled font is not even loaded on a phone that
 * draws everything.
 *
 * The emoji is still typed as ordinary text: the app being typed into, and the phone of whoever
 * reads it, draw it with their own fonts.
 */
object EmojiFont {
    private val systemPaint = Paint()
    private val ownPaint = Paint()
    private val system = ConcurrentHashMap<String, Boolean>()
    private val own = ConcurrentHashMap<String, Boolean>()
    private var face: Typeface? = null
    private var family: FontFamily? = null
    private var tried = false

    /** The bundled font, loaded the first time an emoji is missing from the phone's font; null if it can't be loaded. */
    @Synchronized
    fun typeface(context: Context): Typeface? {
        if (!tried) {
            tried = true
            face = runCatching { ResourcesCompat.getFont(context.applicationContext, R.font.noto_color_emoji_newer) }.getOrNull()
            ownPaint.typeface = face
        }
        return face
    }

    /** The same font for Compose text. */
    @Synchronized
    fun family(context: Context): FontFamily? {
        family?.let { return it }
        return typeface(context)?.let { FontFamily(it) }?.also { family = it }
    }

    /** Whether the phone's own font has a picture for [emoji]. */
    fun systemCanDraw(emoji: String): Boolean = system.getOrPut(emoji) { PaintCompat.hasGlyph(systemPaint, emoji) }

    /** Whether the bundled font has a picture for [emoji] (only asked for what the phone lacks). */
    private fun ownCanDraw(context: Context, emoji: String): Boolean {
        if (typeface(context) == null) return false
        return own.getOrPut(emoji) { PaintCompat.hasGlyph(ownPaint, emoji) }
    }

    /**
     * Checks every emoji in [all] ahead of time, off the main thread, so the emoji panel opens
     * without first asking the font about thousands of emoji. Uses its own Paints (a Paint is
     * not safe to share between threads); the answers go into the same caches.
     */
    fun prewarm(context: Context, all: List<String>) {
        val sysPaint = Paint()
        var ownPaint: Paint? = null
        for (e in all) {
            if (system.getOrPut(e) { PaintCompat.hasGlyph(sysPaint, e) }) continue
            val face = typeface(context) ?: continue
            val p = ownPaint ?: Paint().apply { typeface = face }.also { ownPaint = it }
            own.getOrPut(e) { PaintCompat.hasGlyph(p, e) }
        }
    }

    /** True if [emoji] can be shown at all: by the phone, or by the bundled font. */
    fun canShow(context: Context, emoji: String): Boolean = systemCanDraw(emoji) || ownCanDraw(context, emoji)

    /** True if [emoji] has to be drawn from the bundled font because the phone has no picture for it. */
    fun needsOwn(context: Context, emoji: String): Boolean = !systemCanDraw(emoji) && ownCanDraw(context, emoji)

    /**
     * A quick test before asking about a strip label, so that ordinary words never reach the
     * glyph check: short, and holding a character from the symbol planes or the arrows and up.
     */
    fun mayBeEmoji(label: String): Boolean = label.length in 1..16 && label.any { it.isSurrogate() || it.code >= 0x2190 }
}
