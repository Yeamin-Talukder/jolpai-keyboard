package com.yeamin.jolpai.theme

/** Colour maths for themes (plain Kotlin, so it is unit-tested on the PC). */
object ThemeColors {

    /** [top] (possibly translucent) drawn over the opaque [bottom]; the result is opaque. */
    fun over(top: Int, bottom: Int): Int {
        val a = (top ushr 24) / 255.0
        fun ch(shift: Int) = (((top shr shift) and 0xFF) * a + ((bottom shr shift) and 0xFF) * (1 - a)).toInt()
        return (0xFF shl 24) or (ch(16) shl 16) or (ch(8) shl 8) or ch(0)
    }

    /** Mixes opaque [a] towards [b] by [t] (0 = a, 1 = b). */
    fun mix(a: Int, b: Int, t: Float): Int {
        fun ch(shift: Int) = (((a shr shift) and 0xFF) * (1 - t) + ((b shr shift) and 0xFF) * t).toInt()
        return (0xFF shl 24) or (ch(16) shl 16) or (ch(8) shl 8) or ch(0)
    }

    /** Blends [a] towards [b] by [t] (0 = a, 1 = b), alpha included, for colours that may be see-through. */
    fun lerp(a: Int, b: Int, t: Float): Int {
        fun ch(shift: Int) = Math.round(((a ushr shift) and 0xFF) * (1 - t) + ((b ushr shift) and 0xFF) * t).coerceIn(0, 255)
        return (ch(24) shl 24) or (ch(16) shl 16) or (ch(8) shl 8) or ch(0)
    }

    /** Hue (0–360), saturation and lightness (0–1) of a colour; alpha is ignored. */
    fun toHsl(c: Int): FloatArray {
        val r = ((c shr 16) and 0xFF) / 255f
        val g = ((c shr 8) and 0xFF) / 255f
        val b = (c and 0xFF) / 255f
        val max = maxOf(r, g, b)
        val min = minOf(r, g, b)
        val l = (max + min) / 2
        val d = max - min
        if (d == 0f) return floatArrayOf(0f, 0f, l)
        val s = d / (1 - Math.abs(2 * l - 1))
        val h = when (max) {
            r -> 60 * (((g - b) / d) % 6)
            g -> 60 * ((b - r) / d + 2)
            else -> 60 * ((r - g) / d + 4)
        }
        return floatArrayOf((h + 360) % 360, s.coerceIn(0f, 1f), l)
    }

    /** An opaque colour from hue (any degrees), saturation and lightness (0–1). */
    fun fromHsl(h: Float, s: Float, l: Float, alpha: Int = 0xFF): Int {
        val hue = ((h % 360) + 360) % 360
        val sat = s.coerceIn(0f, 1f)
        val light = l.coerceIn(0f, 1f)
        val c = (1 - Math.abs(2 * light - 1)) * sat
        val x = c * (1 - Math.abs((hue / 60) % 2 - 1))
        val m = light - c / 2
        val (r, g, b) = when {
            hue < 60 -> Triple(c, x, 0f)
            hue < 120 -> Triple(x, c, 0f)
            hue < 180 -> Triple(0f, c, x)
            hue < 240 -> Triple(0f, x, c)
            hue < 300 -> Triple(x, 0f, c)
            else -> Triple(c, 0f, x)
        }
        fun ch(v: Float) = Math.round((v + m) * 255).coerceIn(0, 255)
        return (alpha.coerceIn(0, 255) shl 24) or (ch(r) shl 16) or (ch(g) shl 8) or ch(b)
    }

    /** WCAG relative luminance of an opaque colour. */
    fun luminance(c: Int): Double {
        fun lin(v: Int): Double = (v / 255.0).let { if (it <= 0.03928) it / 12.92 else Math.pow((it + 0.055) / 1.055, 2.4) }
        return 0.2126 * lin((c shr 16) and 0xFF) + 0.7152 * lin((c shr 8) and 0xFF) + 0.0722 * lin(c and 0xFF)
    }

    /** WCAG contrast ratio of two opaque colours (1 … 21). */
    fun contrast(a: Int, b: Int): Double {
        val l1 = luminance(a)
        val l2 = luminance(b)
        return (maxOf(l1, l2) + 0.05) / (minOf(l1, l2) + 0.05)
    }

    /**
     * The opaque colour of the key preview bubble and long-press menu. It looks like a slightly
     * raised key, and is always readable under the theme's [KeyboardTheme.text]: see-through
     * keys are first composited over the background (treating a translucent white key as opaque
     * made the bubble white under white text), then darkened or lightened until the text has at
     * least 4.5:1 contrast.
     */
    fun popup(t: KeyboardTheme): Int {
        val keySeen = over(t.key, t.background or OPAQUE)
        var popup = if (t.dark) mix(keySeen, WHITE, 0.10f) else mix(keySeen, WHITE, 0.6f)
        val textLight = luminance(t.text or OPAQUE) > 0.5
        var step = 0
        while (contrast(t.text or OPAQUE, popup) < MIN_POPUP_CONTRAST && step < 20) {
            popup = mix(popup, if (textLight) BLACK else WHITE, 0.15f)
            step++
        }
        return popup
    }

    const val MIN_POPUP_CONTRAST = 4.5

    /** What an app might show behind a see-through keyboard: the extremes, plus a mid grey. */
    private val BACKDROPS = intArrayOf(WHITE, BLACK, 0xFF808080.toInt())

    /**
     * The theme with its colours nudged until every text on it reads clearly (4.5:1; hints 3:1),
     * whatever the app behind a see-through panel looks like: Enter's label on Enter, labels
     * on the panel, on letter keys and on the other keys, and the small hints.
     */
    fun accessible(t: KeyboardTheme): KeyboardTheme {
        var th = t
        // Enter's label on the accent.
        if (contrast(th.onAccent, th.accent) < 4.5) {
            val onAccent = if (contrast(WHITE, th.accent) >= contrast(BLACK, th.accent)) WHITE else BLACK
            var accent = th.accent
            var step = 0
            while (contrast(onAccent, accent) < 4.5 && step < 20) {
                accent = mix(accent, if (onAccent == WHITE) BLACK else WHITE, 0.08f)
                step++
            }
            th = th.copy(accent = accent, onAccent = onAccent)
        }
        // A see-through panel gets just solid enough for its labels to read over any app.
        if ((th.background ushr 24) < 0xFF) {
            var a = th.background ushr 24
            val ends = listOfNotNull(th.background, th.backgroundEnd)
            while (a < 0xF0 && ends.any { c ->
                    val c2 = (c and 0x00FFFFFF) or (minOf(a, if (c == th.background) a else (c ushr 24)) shl 24)
                    BACKDROPS.any { b -> val p = over(c2, b); contrast(th.text, p) < 4.5 || contrast(th.text, over(th.key, p)) < 4.5 }
                }) a += 4
            th = th.copy(background = (th.background and 0x00FFFFFF) or (a shl 24))
        }
        // Letter keys and the other keys keep enough body for their labels over that panel.
        fun solidify(pick: (KeyboardTheme) -> Int, set: (KeyboardTheme, Int) -> KeyboardTheme) {
            var guard = 0
            fun low() = BACKDROPS.any { back ->
                listOfNotNull(th.background, th.backgroundEnd).any { bg -> contrast(th.text, over(pick(th), over(bg, back))) < 4.5 }
            }
            // Only when more body helps (a white key under white text only gets worse).
            val helps = BACKDROPS.all { back -> listOfNotNull(th.background, th.backgroundEnd).all { bg -> contrast(th.text, over((pick(th) and 0x00FFFFFF) or (0xFF shl 24), over(bg, back))) >= 4.5 } }
            if (!helps) return
            while (low() && guard < 60) {
                val c = pick(th)
                th = set(th, (c and 0x00FFFFFF) or (minOf(0xFF, (c ushr 24) + 6) shl 24))
                guard++
            }
        }
        solidify({ it.key }, { x, c -> x.copy(key = c) })
        solidify({ it.functionKey }, { x, c -> x.copy(functionKey = c) })
        // Small hints on a key, however the panel under it looks.
        var step = 0
        fun hintLow(): Boolean = BACKDROPS.any { back ->
            listOfNotNull(th.background, th.backgroundEnd).any { bg ->
                val panel = over(bg, back)
                // Under the brightest glow too, and through the shine across the top of a glass key.
                (listOf(panel) + th.glows.map { over(it.color, panel) }).any { p ->
                    val key = over(th.key, p)
                    contrast(th.hint, if (th.glass) over(GLASS_SHINE, key) else key) < 3.0
                }
            }
        }
        while (hintLow() && step < 12) {
            th = th.copy(hint = mix(th.hint, th.text or OPAQUE, 0.12f))
            step++
        }
        return th
    }

    /** About how much white the shine of a glass key adds where the small hints sit. */
    private const val GLASS_SHINE = 0x33FFFFFF
    private const val OPAQUE = 0xFF shl 24
    private const val WHITE = -1
    private const val BLACK = OPAQUE
}
