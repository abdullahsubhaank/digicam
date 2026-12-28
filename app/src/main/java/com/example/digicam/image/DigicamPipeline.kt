package com.example.digicam.image

import android.graphics.Bitmap
import android.graphics.BlendMode
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.ColorMatrix
import android.graphics.ColorMatrixColorFilter
import android.graphics.Paint
import android.graphics.RadialGradient
import android.graphics.Shader
import com.example.digicam.model.EffectParams
import java.io.OutputStream
import kotlin.math.hypot
import kotlin.math.max
import kotlin.math.min
import kotlin.math.roundToInt

/** 4x5 color matrix (20 floats, row-major), matching android.graphics.ColorMatrix. */
fun colorMatrixValues(params: EffectParams): FloatArray {
    val warmth = params.warmth.coerceIn(-1f, 1f)
    val contrast = params.contrast.coerceIn(0.8f, 1.3f)
    val saturation = params.saturation.coerceIn(0.6f, 1.2f)
    val lift = params.lift.coerceIn(0f, 0.12f)

    val warmMatrix = floatArrayOf(
        1f + 0.28f * warmth, 0f, 0f, 0f, 0f,
        0f, 1f + 0.06f * warmth, 0f, 0f, 0f,
        0f, 0f, (1f - 0.26f * warmth).coerceAtLeast(0.5f), 0f, 0f,
        0f, 0f, 0f, 1f, 0f
    )

    val invSat = 1f - saturation
    val lr = 0.213f * invSat
    val lg = 0.715f * invSat
    val lb = 0.072f * invSat
    val satMatrix = floatArrayOf(
        lr + saturation, lg, lb, 0f, 0f,
        lr, lg + saturation, lb, 0f, 0f,
        lr, lg, lb + saturation, 0f, 0f,
        0f, 0f, 0f, 1f, 0f
    )

    val offset = 127.5f * (1f - contrast)
    val contrastMatrix = floatArrayOf(
        contrast, 0f, 0f, 0f, offset,
        0f, contrast, 0f, 0f, offset,
        0f, 0f, contrast, 0f, offset,
        0f, 0f, 0f, 1f, 0f
    )

    val values = multiplyMatrices(warmMatrix, multiplyMatrices(satMatrix, contrastMatrix))
    val liftOffset = lift * 255f * 0.55f
    values[4] += liftOffset
    values[9] += liftOffset
    values[14] += liftOffset
    return values
}

private fun multiplyMatrices(a: FloatArray, b: FloatArray): FloatArray {
    val out = FloatArray(20)
    for (row in 0..3) {
        for (col in 0..4) {
            var sum = if (col == 4) a[row * 5 + 4] else 0f
            for (k in 0..3) {
                sum += a[row * 5 + k] * b[k * 5 + col]
            }
            out[row * 5 + col] = sum
        }
    }
    return out
}

private fun applyColorGrade(source: Bitmap, params: EffectParams): Bitmap {
    val result = Bitmap.createBitmap(source.width, source.height, Bitmap.Config.ARGB_8888)
    val paint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        colorFilter = ColorMatrixColorFilter(ColorMatrix(colorMatrixValues(params)))
    }
    Canvas(result).drawBitmap(source, 0f, 0f, paint)
    return result
}

private fun applyFlash(bitmap: Bitmap, params: EffectParams) {
    val strength = params.flashStrength.coerceIn(0f, 1f)
    if (strength <= 0.001f) return

    val rgb = params.flashColor.rgb
    val r = Color.red(rgb)
    val g = Color.green(rgb)
    val b = Color.blue(rgb)
    val w = bitmap.width
    val h = bitmap.height
    val centerAlpha = (0.92f * strength * 255f).roundToInt().coerceIn(0, 255)
    val midAlpha = (0.42f * strength * 255f).roundToInt().coerceIn(0, 255)
    val radius = max(w, h) * 0.78f

    val canvas = Canvas(bitmap)
    val radial = Paint().apply {
        blendMode = BlendMode.SCREEN
        shader = RadialGradient(
            w * 0.5f, h * 0.45f, radius,
            intArrayOf(
                Color.argb(centerAlpha, r, g, b),
                Color.argb(midAlpha, r, g, b),
                Color.argb(0, r, g, b)
            ),
            floatArrayOf(0f, 0.45f, 1f),
            Shader.TileMode.CLAMP
        )
    }
    canvas.drawRect(0f, 0f, w.toFloat(), h.toFloat(), radial)

    // A slight overall colored wash gives direct on-camera flash its characteristic cast.
    val washAlpha = (0.16f * strength * 255f).roundToInt().coerceIn(0, 255)
    canvas.drawColor(Color.argb(washAlpha, r, g, b), BlendMode.SCREEN)
}

private fun applySoftness(source: Bitmap, params: EffectParams): Bitmap {
    val strength = params.softness.coerceIn(0f, 1f)
    if (strength <= 0.02f) return source

    val w = source.width
    val h = source.height
    val scale = 1f - 0.35f * strength
    val smallW = max(1, (w * scale).roundToInt())
    val smallH = max(1, (h * scale).roundToInt())
    val small = Bitmap.createScaledBitmap(source, smallW, smallH, true)
    val blurred = Bitmap.createScaledBitmap(small, w, h, true)
    small.recycle()

    val result = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
    val canvas = Canvas(result)
    canvas.drawBitmap(source, 0f, 0f, null)
    canvas.drawBitmap(blurred, 0f, 0f, Paint().apply {
        alpha = (strength * 255f).roundToInt().coerceIn(0, 255)
    })
    blurred.recycle()
    return result
}

private fun clampByte(value: Float): Int = value.roundToInt().coerceIn(0, 255)

/** Single pass for chromatic aberration (R/B channel shift) and deterministic luminance grain. */
fun applyAberrationAndGrain(bitmap: Bitmap, params: EffectParams, seed: Long) {
    val w = bitmap.width
    val h = bitmap.height
    val size = w * h
    val src = IntArray(size)
    val dst = IntArray(size)
    bitmap.getPixels(src, 0, w, 0, 0, w, h)

    val shift = (params.aberration.coerceIn(0f, 1f) * min(w, h) * 0.004f)
        .roundToInt()
        .coerceIn(0, 6)
    val noiseAmp = params.grainStrength.coerceIn(0f, 1f) * 52f
    if (shift == 0 && noiseAmp <= 0f) return

    // Fast xorshift32 noise avoids allocating/advancing a Kotlin Random per pixel.
    var rng = (seed xor 0x9E3779B9L).toInt()
    if (rng == 0) rng = 1

    for (y in 0 until h) {
        val row = y * w
        for (x in 0 until w) {
            val i = row + x
            val pixel = src[i]
            val a = (pixel ushr 24) and 0xFF
            var r = (pixel shr 16) and 0xFF
            var g = (pixel shr 8) and 0xFF
            var b = pixel and 0xFF

            if (shift > 0) {
                r = (src[row + (x + shift).coerceAtMost(w - 1)] shr 16) and 0xFF
                b = src[row + (x - shift).coerceAtLeast(0)] and 0xFF
            }
            if (noiseAmp > 0f) {
                rng = rng xor (rng shl 13)
                rng = rng xor (rng ushr 17)
                rng = rng xor (rng shl 5)
                val noise = ((rng ushr 8).toFloat() / 8388608f - 1f) * noiseAmp
                r = clampByte(r + noise)
                g = clampByte(g + noise)
                b = clampByte(b + noise)
            }
            dst[i] = (a shl 24) or (r shl 16) or (g shl 8) or b
        }
    }
    bitmap.setPixels(dst, 0, w, 0, 0, w, h)
}

private fun applyVignette(bitmap: Bitmap, params: EffectParams) {
    val strength = params.vignette.coerceIn(0f, 1f)
    if (strength <= 0.001f) return

    val w = bitmap.width
    val h = bitmap.height
    val radius = hypot(w / 2f, h / 2f)
    val maxAlpha = (strength * 0.68f * 255f).roundToInt().coerceIn(0, 255)
    val midAlpha = (maxAlpha * 0.35f).roundToInt().coerceIn(0, 255)

    val paint = Paint().apply {
        blendMode = BlendMode.MULTIPLY
        shader = RadialGradient(
            w / 2f, h / 2f, radius,
            intArrayOf(
                Color.argb(0, 0, 0, 0),
                Color.argb(midAlpha, 0, 0, 0),
                Color.argb(maxAlpha, 0, 0, 0)
            ),
            floatArrayOf(0.35f, 0.72f, 1f),
            Shader.TileMode.CLAMP
        )
    }
    Canvas(bitmap).drawRect(0f, 0f, w.toFloat(), h.toFloat(), paint)
}

/** Applies the full digicam look to [source] (never mutated) and writes a JPEG to [output]. */
fun applyEffects(
    source: Bitmap,
    params: EffectParams,
    quality: Int,
    output: OutputStream,
    seed: Long = System.currentTimeMillis()
) {
    var working = applyColorGrade(source, params)
    applyFlash(working, params)
    val softened = applySoftness(working, params)
    if (softened !== working) {
        working.recycle()
        working = softened
    }
    applyAberrationAndGrain(working, params, seed)
    applyVignette(working, params)
    try {
        check(working.compress(Bitmap.CompressFormat.JPEG, quality.coerceIn(60, 100), output)) {
            "JPEG encoding failed"
        }
    } finally {
        if (working !== source) working.recycle()
    }
}
