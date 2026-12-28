package com.example.digicam.filter

/**
 * Pushes bright values past [threshold] toward white, so highlights clip
 * instead of rolling off smoothly like modern phone output.
 */
object HighlightClip {

    fun apply(pixels: IntArray, threshold: Float = 0.85f, amount: Float = 0.5f) {
        val range = 1f - threshold
        for (i in pixels.indices) {
            val c = pixels[i]
            val a = c ushr 24
            pixels[i] = packArgb(
                a,
                push(((c shr 16) and 0xFF) / 255f, threshold, range, amount),
                push(((c shr 8) and 0xFF) / 255f, threshold, range, amount),
                push((c and 0xFF) / 255f, threshold, range, amount)
            )
        }
    }

    private fun push(v: Float, threshold: Float, range: Float, amount: Float): Float {
        if (v <= threshold) return v
        return v + (v - threshold) / range * amount
    }
}
