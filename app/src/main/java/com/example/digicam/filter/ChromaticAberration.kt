package com.example.digicam.filter

/**
 * Shifts red right and blue left by [shift] pixels, so high-contrast edges get colored fringes.
 */
object ChromaticAberration {

    fun apply(pixels: IntArray, width: Int, height: Int, shift: Int) {
        if (shift <= 0) return
        val src = pixels.copyOf()

        for (y in 0 until height) {
            for (x in 0 until width) {
                val idx = y * width + x
                val rx = (x + shift).coerceIn(0, width - 1)
                val bx = (x - shift).coerceIn(0, width - 1)

                val red = (src[y * width + rx] shr 16) and 0xFF
                val green = (src[idx] shr 8) and 0xFF
                val blue = src[y * width + bx] and 0xFF
                val alpha = src[idx] ushr 24

                pixels[idx] = (alpha shl 24) or (red shl 16) or (green shl 8) or blue
            }
        }
    }
}
