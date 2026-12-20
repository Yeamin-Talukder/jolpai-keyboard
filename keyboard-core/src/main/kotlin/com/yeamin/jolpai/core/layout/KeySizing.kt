package com.yeamin.jolpai.core.layout

/**
 * How much to scale Jolpai's whole interface for a phone, so it keeps the same proportions
 * everywhere (used by UniformScale in the keyboard module). Sizes are in dp, which are about the
 * same physical size on every phone, so on a narrow phone (an Infinix Hot 9 is 360 dp wide) the
 * same layout ran out of width: keys became tall, thin pills. The scale is the phone's width
 * against the phone Jolpai is designed on (411 dp wide), within limits so very small or very
 * large screens stay usable.
 */
object KeySizing {
    /** Screen width (dp) at which rows and labels have their designed size. */
    const val REFERENCE_WIDTH_DP = 411f
    const val MIN_SCALE = 0.84f
    const val MAX_SCALE = 1.12f

    /**
     * How much to scale rows and labels for a screen [screenWidthDp] wide. Landscape keeps its
     * own short rows (a wide screen would otherwise make them tall).
     */
    fun scale(screenWidthDp: Int, landscape: Boolean): Float {
        if (landscape || screenWidthDp <= 0) return 1f
        return (screenWidthDp / REFERENCE_WIDTH_DP).coerceIn(MIN_SCALE, MAX_SCALE)
    }
}
