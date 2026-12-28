package com.example.digicam.filter

import kotlin.math.sqrt

/**
 * Flash hotspot: a colored glow at the center that falls off toward the edges,
 * with the rest of the frame dimmed slightly, like a compact flash in a dark room.
 */
object FlashEffect {

    data class Params(
        val tintArgb: Int,              // flash color, ARGB
        val strength: Float = 0.6f,     // 0 = off, 1 = full
        val centerX: Float = 0.5f,      // 0..1 across the frame
        val centerY: Float = 0.5f,      // 0..1 down the frame
        val radius: Float = 0.6f,       // falloff radius, 0..1 of half the long side
        val falloff: Float = 2.2f       // higher = sharper edge of the hotspot
    )

    fun apply(pixels: IntArray, width: Int, height: Int, params: Params) {
        if (params.strength <= 0f) return

        val tintR = ((params.tintArgb shr 16) and 0xFF) / 255f
        val tintG = ((params.tintArgb shr 8) and 0xFF) / 255f
        val tintB = (params.tintArgb and 0xFF) / 255f

        val cx = params.centerX * width
        val cy = params.centerY * height
        val half = maxOf(width, height) / 2f

        for (y in 0 until height) {
            for (x in 0 until width) {
                val idx = y * width + x
                val c = pixels[idx]
                val a = c ushr 24

                // Normalized distance from the flash center (0 at center)
                val dx = (x - cx) / half
                val dy = (y - cy) / half
                val d = sqrt(dx * dx + dy * dy)

                // t: 1 at the center, 0 at the radius and beyond
                val t = clamp01(1f - d / params.radius)
                val hot = Math.pow(t.toDouble(), params.falloff.toDouble()).toFloat() * params.strength

                var r = ((c shr 16) and 0xFF) / 255f
                var g = ((c shr 8) and 0xFF) / 255f
                var b = (c and 0xFF) / 255f

                // Screen-blend the tint in the hot zone: brightens and colors
                // without flattening skin tones the way a plain overlay would
                val glowAmount = hot * 0.6f
                r = screen(r, tintR * glowAmount)
                g = screen(g, tintG * glowAmount)
                b = screen(b, tintB * glowAmount)

                // Dim the outer area so the subject pops
                val dim = 1f - params.strength * 0.25f * (1f - t)
                r *= dim
                g *= dim
                b *= dim

                pixels[idx] = packArgb(a, r, g, b)
            }
        }
    }

    private fun screen(base: Float, layer: Float): Float = 1f - (1f - base) * (1f - layer)
}
