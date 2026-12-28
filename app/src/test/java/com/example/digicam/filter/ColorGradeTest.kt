package com.example.digicam.filter

import org.junit.Assert.assertTrue
import org.junit.Test

class ColorGradeTest {

    @Test
    fun warmGradePushesRedUpAndBlueDown() {
        val px = intArrayOf(0xFF808080.toInt())
        ColorGrade.apply(px, ColorGrade.Params(warm = 1f, lift = 0f, saturation = 1f))
        val r = (px[0] shr 16) and 0xFF
        val b = px[0] and 0xFF
        assertTrue(r > b)
    }
}
