package com.yeamin.jolpai.core

import com.yeamin.jolpai.core.layout.KeySizing
import org.junit.Assert.assertEquals
import org.junit.Test

class KeySizingTest {
    @Test fun `keys keep their designed size on the reference phone`() {
        assertEquals(1f, KeySizing.scale(411, landscape = false), 0.001f)
    }

    @Test fun `a narrow phone gets shorter rows instead of thin tall keys`() {
        // Infinix Hot 9: 360 dp wide, so rows are 360 / 411 of 56 dp ≈ 49 dp.
        assertEquals(360f / 411f, KeySizing.scale(360, landscape = false), 0.001f)
    }

    @Test fun `very small and very large screens stay within limits`() {
        assertEquals(KeySizing.MIN_SCALE, KeySizing.scale(280, landscape = false), 0.001f)
        assertEquals(KeySizing.MAX_SCALE, KeySizing.scale(800, landscape = false), 0.001f)
    }

    @Test fun `landscape and unknown widths are left alone`() {
        assertEquals(1f, KeySizing.scale(900, landscape = true), 0.001f)
        assertEquals(1f, KeySizing.scale(0, landscape = false), 0.001f)
    }
}
