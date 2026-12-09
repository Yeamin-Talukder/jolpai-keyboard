package com.yeamin.jolpai.theme

import org.junit.Assert.assertTrue
import org.junit.Test

/** iPhone and glass themes stay readable over any app: a white, black or grey page behind a see-through panel. */
class GlassAuditTest {
    private val backdrops = listOf(0xFFFFFFFF.toInt(), 0xFF000000.toInt(), 0xFF808080.toInt())

    @Test fun `iPhone and glass themes keep every label readable over any backdrop`() {
        (BuiltInThemes.iphone + BuiltInThemes.classicGlass).forEach { t ->
            fun check(what: String, ratio: Double, min: Double) = assertTrue("${t.name}: $what %.2f".format(ratio), ratio >= min)
            check("Enter label", ThemeColors.contrast(t.onAccent, t.accent), 4.5)
            backdrops.forEach { back ->
                listOfNotNull(t.background, t.backgroundEnd).forEach { bg ->
                    val panel = ThemeColors.over(bg, back)
                    check("panel text", ThemeColors.contrast(t.text, panel), 4.5)
                    check("letter keys", ThemeColors.contrast(t.text, ThemeColors.over(t.key, panel)), 4.5)
                    check("other keys", ThemeColors.contrast(t.text, ThemeColors.over(t.functionKey, panel)), 4.5)
                    check("hints", ThemeColors.contrast(t.hint, ThemeColors.over(t.key, panel)), 3.0)
                }
            }
        }
    }
}
