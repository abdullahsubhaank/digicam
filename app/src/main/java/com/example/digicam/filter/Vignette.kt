package com.example.digicam.filter

import kotlin.math.sqrt

/** Darkens the corners. [strength] 0 = none, 1 = corners go black. */
object Vignette {

    fun apply(pixels: IntArray, width: Int, height: Int, strength: Float) {
        if (strength <= 0f) return
        val cx = width / 2f
        val cy = height / 2f

        for (y in 0 until height) {
            for (x in 0 until width) {
                val idx = y * width + x
                val c = pixels[idx]
                val a = c ushr 24

                val dx = (x - cx) / cx
                val dy = (y - cy) / cy
                val d = clamp01(sqrt(dx * dx + dy * dy) / 1.414f)

                // Smooth falloff that starts around 40% of the way to the corner
                val t = clamp01((d - 0.4f) / 0.6f)
                val smooth = t * t * (3f - 2f * t)
                val factor = 1f - strength * smooth

                val r = ((c shr 16) and 0xFF) / 255f * factor
                val g = ((c shr 8) and 0xFF) / 255f * factor
                val b = (c and 0xFF) / 255f * factor

                pixels[idx] = packArgb(a, r, g, b)
            }
        }
    }
}
