package com.example.digicam.filter

import android.graphics.Bitmap
import com.example.digicam.model.FlashColor
import com.example.digicam.model.Preset
import kotlin.math.max

/** Everything the filter needs, captured at the moment of the shutter press. */
data class Look(
    val preset: Preset,
    val flashColor: FlashColor,
    val flashStrength: Float,
    val grainStrength: Float
)

/**
 * Runs the full digicam pipeline in order. Returns a new bitmap; the source is not modified.
 * Call this on Dispatchers.Default, never on the main thread.
 */
object DigicamFilter {

    fun process(source: Bitmap, look: Look): Bitmap {
        // Normal means no processing at all
        if (look.preset == Preset.NORMAL) return source

        val isWarm = look.preset == Preset.WARM
        val isGrain = look.preset == Preset.GRAIN

        // 1. Color grade
        var out = source.processPixels { px, _, _ ->
            ColorGrade.apply(px, ColorGrade.Params(warm = if (isWarm) 0.8f else 0.5f))
        }

        // 2. Flash hotspot (Flash preset only)
        if (look.preset == Preset.FLASH && look.flashStrength > 0f) {
            out = out.processPixels { px, w, h ->
                FlashEffect.apply(
                    px, w, h,
                    FlashEffect.Params(
                        tintArgb = look.flashColor.argb.toInt(),
                        strength = look.flashStrength
                    )
                )
            }
        }

        // 3. Grain (grain slider, boosted on the Grain preset)
        val grain = (look.grainStrength * (if (isGrain) 1.5f else 1f)).coerceAtMost(1f)
        if (grain > 0f) {
            out = out.processPixels { px, _, _ -> Grain.apply(px, grain) }
        }

        // 4. Chromatic aberration (scales with resolution so it looks the same on any photo size)
        out = out.processPixels { px, w, h ->
            ChromaticAberration.apply(px, w, h, shift = max(1, w / 1000))
        }

        // 5. Softness
        out = out.soften(0.5f)

        // 6. Sharpening
        out = out.processPixels { px, w, h -> Sharpen.apply(px, w, h, amount = 0.6f) }

        // 7. Vignette
        out = out.processPixels { px, w, h -> Vignette.apply(px, w, h, strength = 0.35f) }

        // 8. Highlight clipping
        out = out.processPixels { px, _, _ -> HighlightClip.apply(px) }

        return out
    }
}
