package com.example.digicam.filter

import android.graphics.Bitmap

/**
 * Copies the bitmap, runs [block] on its ARGB pixels in place, and returns the copy.
 * Each step copies the bitmap. Merge steps into one pass later if it gets slow.
 */
internal inline fun Bitmap.processPixels(
    block: (pixels: IntArray, width: Int, height: Int) -> Unit
): Bitmap {
    val copy = copy(Bitmap.Config.ARGB_8888, true)
    val w = copy.width
    val h = copy.height
    val pixels = IntArray(w * h)
    copy.getPixels(pixels, 0, w, 0, 0, w, h)
    block(pixels, w, h)
    copy.setPixels(pixels, 0, w, 0, 0, w, h)
    return copy
}

internal fun clamp01(v: Float): Float = if (v < 0f) 0f else if (v > 1f) 1f else v

internal fun packArgb(alpha: Int, r: Float, g: Float, b: Float): Int {
    val ri = (clamp01(r) * 255f + 0.5f).toInt()
    val gi = (clamp01(g) * 255f + 0.5f).toInt()
    val bi = (clamp01(b) * 255f + 0.5f).toInt()
    return (alpha shl 24) or (ri shl 16) or (gi shl 8) or bi
}
