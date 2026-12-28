package com.example.digicam.model

enum class Preset(val label: String) {
    NORMAL("Normal"),
    FLASH("Flash"),
    WARM("Warm"),
    GRAIN("Grain")
}

enum class FlashColor(val argb: Long) {
    YELLOW(0xFFFFD54F),
    RED(0xFFE53935),
    BLUE(0xFF42A5F5),
    GREEN(0xFF66BB6A),
    WHITE(0xFFFFFFFF)
}

enum class GridStyle(val label: String) {
    OFF("Off"),
    THIRDS("Thirds"),
    CROSSHAIR("Crosshair")
}
