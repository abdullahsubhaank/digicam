package com.example.digicam.filter

import android.graphics.Bitmap
import kotlin.math.max

/**
 * Low-resolution softness: downscale, then upscale back to the original size.
 * [scale] 0.5 means half resolution. Lower values look softer.
 */
fun Bitmap.soften(scale: Float = 0.5f): Bitmap {
    val w = width
    val h = height
    val small = Bitmap.createScaledBitmap(
        this,
        max(1, (w * scale).toInt()),
        max(1, (h * scale).toInt()),
        true
    )
    return Bitmap.createScaledBitmap(small, w, h, true)
}
