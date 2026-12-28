package com.example.digicam.filter

import org.junit.Assert.assertArrayEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class FlashEffectTest {

    @Test
    fun zeroStrengthLeavesPixelsUnchanged() {
        val px = IntArray(16) { 0xFF808080.toInt() }
        val before = px.copyOf()
        FlashEffect.apply(
            px, 4, 4,
            FlashEffect.Params(tintArgb = 0xFFFFD54F.toInt(), strength = 0f)
        )
        assertArrayEquals(before, px)
    }

    @Test
    fun centerIsBrighterThanCorner() {
        val px = IntArray(100) { 0xFF404040.toInt() }
        FlashEffect.apply(
            px, 10, 10,
            FlashEffect.Params(tintArgb = 0xFFFFD54F.toInt(), strength = 1f)
        )
        val center = px[5 * 10 + 5] and 0xFF
        val corner = px[0] and 0xFF
        assertTrue(center > corner)
    }
}
