package com.example.digicam.filter

import java.util.Random

/**
 * Luma grain, stronger in shadows than highlights.
 * Seeded so the same input always gives the same output (good for tests).
 */
object Grain {

    fun apply(pixels: IntArray, strength: Float, seed: Long = 1234L) {
        if (strength <= 0f) return
        val rnd = Random(seed)

        for (i in pixels.indices) {
            val c = pixels[i]
            val a = c ushr 24
            val r = ((c shr 16) and 0xFF) / 255f
            val g = ((c shr 8) and 0xFF) / 255f
            val b = (c and 0xFF) / 255f

            val luma = 0.299f * r + 0.587f * g + 0.114f * b
            val shadowWeight = 0.4f + 0.6f * (1f - luma)
            val noise = (rnd.nextFloat() * 2f - 1f) * strength * shadowWeight * 0.12f

            pixels[i] = packArgb(a, r + noise, g + noise, b + noise)
        }
    }
}
