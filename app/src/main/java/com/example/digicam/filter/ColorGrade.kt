package com.example.digicam.filter

/**
 * Warm/yellow cast, lifted blacks, and a slight saturation boost.
 * Works on an ARGB pixel array in place.
 */
object ColorGrade {

    data class Params(
        val warm: Float = 0.5f,        // 0 = neutral, 1 = strong yellow cast
        val lift: Float = 0.05f,       // raises black level, faded-film feel
        val saturation: Float = 1.1f   // 1 = unchanged
    )

    fun apply(pixels: IntArray, params: Params = Params()) {
        val warmR = 1f + params.warm * 0.08f
        val warmG = 1f + params.warm * 0.03f
        val warmB = 1f - params.warm * 0.10f

        for (i in pixels.indices) {
            val c = pixels[i]
            val a = c ushr 24
            var r = ((c shr 16) and 0xFF) / 255f
            var g = ((c shr 8) and 0xFF) / 255f
            var b = (c and 0xFF) / 255f

            // Color cast: push red and green up, pull blue down
            r *= warmR
            g *= warmG
            b *= warmB

            // Lift blacks
            r = params.lift + r * (1f - params.lift)
            g = params.lift + g * (1f - params.lift)
            b = params.lift + b * (1f - params.lift)

            // Saturation around luma
            val luma = 0.299f * r + 0.587f * g + 0.114f * b
            r = luma + (r - luma) * params.saturation
            g = luma + (g - luma) * params.saturation
            b = luma + (b - luma) * params.saturation

            pixels[i] = packArgb(a, r, g, b)
        }
    }
}
