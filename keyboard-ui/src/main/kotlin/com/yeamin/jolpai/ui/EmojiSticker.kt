package com.yeamin.jolpai.ui

import android.content.Context
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.Rect
import android.os.Build
import java.io.File

/**
 * An emoji drawn big as a picture, to send as a sticker. Drawn on the phone with its own emoji font
 * (or the bundled one for emoji it lacks), so it needs no internet.
 */
object EmojiSticker {
    /** The size WhatsApp asks of a sticker; other apps take any. */
    private const val SIZE = 512
    private const val MARGIN = 28

    /** Chat apps that show stickers without a bubble ask for this kind of WebP. */
    const val WHATSAPP_STICKER = "image/webp.wasticker"
    const val WEBP = "image/webp"
    const val PNG = "image/png"

    /** The drawn picture of [emoji] as a file to share. Call off the main thread. */
    fun file(context: Context, emoji: String, webp: Boolean): File {
        val dir = File(context.cacheDir, "emoji").apply { mkdirs() }
        val name = emoji.codePoints().toArray().joinToString("-") { it.toString(16) }
        val file = File(dir, "$name.${if (webp) "webp" else "png"}")
        if (file.length() > 0) return file
        // Written under another name first: a half-written picture is never sent.
        val part = File(dir, "${file.name}.part")
        val bitmap = draw(context, emoji)
        part.outputStream().use { out ->
            @Suppress("DEPRECATION")
            val format = when {
                !webp -> Bitmap.CompressFormat.PNG
                Build.VERSION.SDK_INT >= 30 -> Bitmap.CompressFormat.WEBP_LOSSY
                else -> Bitmap.CompressFormat.WEBP
            }
            bitmap.compress(format, if (webp) 90 else 100, out)
        }
        bitmap.recycle()
        check(part.renameTo(file)) { "couldn't save the picture" }
        return file
    }

    private fun draw(context: Context, emoji: String): Bitmap {
        val paint = Paint(Paint.ANTI_ALIAS_FLAG or Paint.FILTER_BITMAP_FLAG)
        if (EmojiFont.needsOwn(context, emoji)) paint.typeface = EmojiFont.typeface(context)
        // Measured once at a known size, then scaled so that the picture fills the square.
        paint.textSize = 200f
        val bounds = Rect()
        paint.getTextBounds(emoji, 0, emoji.length, bounds)
        val largest = maxOf(bounds.width(), bounds.height()).coerceAtLeast(1)
        paint.textSize = 200f * (SIZE - 2 * MARGIN) / largest
        paint.getTextBounds(emoji, 0, emoji.length, bounds)
        val bitmap = Bitmap.createBitmap(SIZE, SIZE, Bitmap.Config.ARGB_8888)
        Canvas(bitmap).drawText(emoji, SIZE / 2f - bounds.exactCenterX(), SIZE / 2f - bounds.exactCenterY(), paint)
        return bitmap
    }
}
