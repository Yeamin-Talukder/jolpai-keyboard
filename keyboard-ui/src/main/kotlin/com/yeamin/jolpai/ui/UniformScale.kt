package com.yeamin.jolpai.ui

import android.content.Context
import android.content.res.Configuration
import com.yeamin.jolpai.core.layout.KeySizing
import kotlin.math.abs
import kotlin.math.roundToInt

/**
 * Makes Jolpai look the same on every phone: the keyboard, its panels and the settings app.
 *
 * Android sizes everything in dp, and a dp is about the same physical size everywhere, so on a
 * narrow phone (an Infinix Hot 9 is 360 dp wide, a Pixel 7 Pro 411 dp) the same layout ran out
 * of width: keys turned into tall, thin pills and screens looked crowded. Here every activity and
 * the keyboard service get a display density scaled by the phone's width against the phone
 * Jolpai is designed on ([KeySizing.REFERENCE_WIDTH_DP]), so all dp and sp values (sizes,
 * padding, text) shrink or grow together and every screen keeps its proportions.
 *
 * - The shortest side is measured, so portrait and landscape get the same scale.
 * - The scale is kept within [KeySizing.MIN_SCALE]..[KeySizing.MAX_SCALE], so a tiny phone keeps
 *   touch targets big enough and a tablet doesn't get giant controls.
 * - Only the density is overridden: the system keeps everything else (orientation, size, the
 *   user's font size) up to date, and the user's text size setting still applies on top.
 */
object UniformScale {

    /** The scale for a phone whose shortest side is [smallestWidthDp] (in the system's own dp). */
    fun factor(smallestWidthDp: Int): Float = KeySizing.scale(smallestWidthDp, landscape = false)

    /**
     * Scaled resources that follow the system's: for something that lives through configuration
     * changes (the keyboard service), where a context made once by [wrap] would keep the old
     * density after a fold, unfold or Display size change.
     */
    class Follower {
        private var source: Configuration? = null
        private var scaled: android.content.res.Resources? = null

        fun resourcesFor(system: android.content.res.Resources, create: (Configuration) -> Context): android.content.res.Resources {
            val config = system.configuration
            val scale = factor(config.smallestScreenWidthDp)
            if (abs(scale - 1f) < 0.01f || config.densityDpi == Configuration.DENSITY_DPI_UNDEFINED) return system
            scaled?.let { if (config == source) return it }
            val override = Configuration(config).apply { densityDpi = (config.densityDpi * scale).roundToInt() }
            return create(override).resources.also {
                source = Configuration(config)
                scaled = it
            }
        }
    }

    /** [base], or a context with the scaled density when this phone isn't the reference width. */
    fun wrap(base: Context): Context {
        val config = base.resources.configuration
        val scale = factor(config.smallestScreenWidthDp)
        if (abs(scale - 1f) < 0.01f || config.densityDpi == Configuration.DENSITY_DPI_UNDEFINED) return base
        val override = Configuration().apply { densityDpi = (config.densityDpi * scale).roundToInt() }
        return base.createConfigurationContext(override)
    }
}
