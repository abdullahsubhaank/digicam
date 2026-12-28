package com.example.digicam.filter

/**
 * Unsharp mask: original + amount * (original - blurred).
 * Creates the crunchy edge halos typical of in-camera sharpening.
 */
object Sharpen {

    fun apply(pixels: IntArray, width: Int, height: Int, amount: Float) {
        if (amount <= 0f) return
        val blurred = boxBlur3(pixels, width, height)

        for (i in pixels.indices) {
            val c = pixels[i]
            val b = blurred[i]
            val a = c ushr 24

            val r = channel(c, 16)
            val g = channel(c, 8)
            val bl = channel(c, 0)
            val br = channel(b, 16)
            val bg = channel(b, 8)
            val bb = channel(b, 0)

            pixels[i] = packArgb(
                a,
                r + amount * (r - br),
                g + amount * (g - bg),
                bl + amount * (bl - bb)
            )
        }
    }

    private fun channel(c: Int, shift: Int): Float = ((c shr shift) and 0xFF) / 255f

    private fun boxBlur3(src: IntArray, width: Int, height: Int): IntArray {
        val out = IntArray(src.size)
        for (y in 0 until height) {
            for (x in 0 until width) {
                var sr = 0f
                var sg = 0f
                var sb = 0f
                var n = 0
                for (dy in -1..1) {
                    val yy = (y + dy).coerceIn(0, height - 1)
                    for (dx in -1..1) {
                        val xx = (x + dx).coerceIn(0, width - 1)
                        val c = src[yy * width + xx]
                        sr += channel(c, 16)
                        sg += channel(c, 8)
                        sb += channel(c, 0)
                        n++
                    }
                }
                out[y * width + x] = packArgb(
                    0xFF,
                    sr / n,
                    sg / n,
                    sb / n
                )
            }
        }
        return out
    }
}
