package com.example.digicam.image

import kotlin.math.roundToInt

/**
 * Automatic flash metering from CameraX YUV frames.
 *
 * CameraX's ImageAnalysis Y plane is already approximately perceptual luma
 * (BT.601 limited range), so averaging a subsampled grid is cheap and good
 * enough for deciding how much colored flash a scene needs.
 */
object AutoFlash {

    private const val SAMPLE_STEP = 8
    private const val SMOOTHING = 0.20f

    /** Mean luma of the Y plane in 0..1, sampled every [SAMPLE_STEP] pixels. */
    fun meanLuminance(yPlane: ByteArray, width: Int, height: Int, rowStride: Int): Float {
        if (width <= 0 || height <= 0 || rowStride < width) return 1f
        var sum = 0L
        var count = 0L
        var y = 0
        while (y < height) {
            val row = y * rowStride
            var x = 0
            while (x < width) {
                val index = row + x
                if (index < yPlane.size) {
                    sum += (yPlane[index].toInt() and 0xFF)
                    count++
                }
                x += SAMPLE_STEP
            }
            y += SAMPLE_STEP
        }
        if (count == 0L) return 1f
        // CameraX Y values are 16..235 for black..white; stretch to 0..1.
        val normalized = (sum.toFloat() / count - 16f) / 219f
        return normalized.coerceIn(0f, 1f)
    }

    /** Maps mean scene luminance (0..1) to a flash strength (0..0.85). */
    fun suggestStrength(luminance: Float): Float {
        val l = luminance.coerceIn(0f, 1f)
        val t = ((0.62f - l) / 0.52f).coerceIn(0f, 1f)
        val eased = t * t * (3f - 2f * t)
        return (eased * 0.85f).coerceIn(0f, 0.85f)
    }

    /** Exponential moving average so the preview flash doesn't flicker. */
    fun smooth(previous: Float, target: Float, alpha: Float = SMOOTHING): Float {
        val a = alpha.coerceIn(0f, 1f)
        return (previous + (target - previous) * a).coerceIn(0f, 1f)
    }

    /** Estimated flash percentage for display in the UI. */
    fun percent(strength: Float): String = "${(strength * 100f).roundToInt()}%"
}
