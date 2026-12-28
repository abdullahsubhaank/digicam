package com.example.digicam.model

/**
 * All parameters of the early-2000s compact camera look.
 * These same values are passed as uniforms to the live GPU shader preview.
 */
data class EffectParams(
    val warmth: Float = 0f,          // -1..1, positive = amber/warm cast
    val contrast: Float = 1f,        // 0.8..1.3
    val saturation: Float = 1f,      // 0.6..1.2
    val lift: Float = 0f,            // 0..0.12, lifted blacks
    val flashColor: FlashColor = FlashColor.YELLOW,
    val flashStrength: Float = 0f,   // 0..1
    val grainStrength: Float = 0f,   // 0..1
    val aberration: Float = 0f,      // 0..1
    val softness: Float = 0f,        // 0..1
    val vignette: Float = 0f         // 0..1
)

enum class FlashColor(val label: String, val rgb: Int) {
    YELLOW("Yellow", 0xFFFFD24D.toInt()),
    RED("Red", 0xFFFF5A4E.toInt()),
    BLUE("Blue", 0xFF57C4FF.toInt()),
    GREEN("Green", 0xFF8BE86B.toInt()),
    WHITE("White", 0xFFFFFFFF.toInt())
}

enum class GridStyle(val label: String) {
    OFF("Off"),
    THIRDS("Thirds"),
    CROSSHAIR("Crosshair")
}

enum class Preset(val label: String, val defaults: EffectParams) {
    NORMAL(
        "Normal",
        EffectParams(
            warmth = 0.12f,
            contrast = 1.04f,
            saturation = 0.96f,
            lift = 0.02f,
            flashColor = FlashColor.YELLOW,
            flashStrength = 0.12f,
            grainStrength = 0.08f,
            aberration = 0.05f,
            softness = 0.05f,
            vignette = 0.10f
        )
    ),
    FLASH(
        "Flash",
        EffectParams(
            warmth = 0.18f,
            contrast = 1.10f,
            saturation = 0.98f,
            lift = 0.03f,
            flashColor = FlashColor.YELLOW,
            flashStrength = 0.75f,
            grainStrength = 0.12f,
            aberration = 0.10f,
            softness = 0.08f,
            vignette = 0.18f
        )
    ),
    WARM(
        "Warm",
        EffectParams(
            warmth = 0.62f,
            contrast = 1.06f,
            saturation = 0.90f,
            lift = 0.05f,
            flashColor = FlashColor.YELLOW,
            flashStrength = 0.10f,
            grainStrength = 0.14f,
            aberration = 0.08f,
            softness = 0.10f,
            vignette = 0.22f
        )
    ),
    GRAIN(
        "Grain",
        EffectParams(
            warmth = 0.20f,
            contrast = 1.08f,
            saturation = 0.82f,
            lift = 0.03f,
            flashColor = FlashColor.YELLOW,
            flashStrength = 0.15f,
            grainStrength = 0.78f,
            aberration = 0.45f,
            softness = 0.25f,
            vignette = 0.28f
        )
    )
}

data class CameraUiState(
    val preset: Preset = Preset.NORMAL,
    val effect: EffectParams = Preset.NORMAL.defaults,
    val autoFlash: Boolean = true,
    val autoFlashStrength: Float = 0f,
    val grid: GridStyle = GridStyle.OFF,
    val saveQuality: Int = 95,
    val zoomRatio: Float = 1f,
    val isCapturing: Boolean = false,
    val flashPulse: Long = 0L,
    val flashPulseColor: FlashColor = FlashColor.YELLOW,
    val flashPulseStrength: Float = 0f,
    val message: String? = null,
    val messageKey: Long = 0L,
    val showHint: Boolean = true
)
