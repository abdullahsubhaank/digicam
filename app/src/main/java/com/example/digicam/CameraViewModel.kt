package com.example.digicam

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.ViewModel
import com.example.digicam.model.FlashColor
import com.example.digicam.model.GridStyle
import com.example.digicam.model.Preset
import kotlinx.coroutines.channels.Channel

class CameraViewModel : ViewModel() {
    var preset by mutableStateOf(Preset.NORMAL)
    var flashColor by mutableStateOf(FlashColor.YELLOW)
    var flashStrength by mutableFloatStateOf(0.6f)
    var grainStrength by mutableFloatStateOf(0.3f)
    var gridStyle by mutableStateOf(GridStyle.OFF)
    var zoomRatio by mutableFloatStateOf(1f)

    // Conflated: rapid taps or key presses collapse into one pending capture
    val captureRequests = Channel<Unit>(Channel.CONFLATED)

    fun requestCapture() {
        captureRequests.trySend(Unit)
    }
}
