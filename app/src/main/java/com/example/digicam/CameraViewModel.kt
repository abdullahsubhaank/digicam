package com.example.digicam

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.digicam.image.AutoFlash
import com.example.digicam.model.CameraUiState
import com.example.digicam.model.EffectParams
import com.example.digicam.model.FlashColor
import com.example.digicam.model.GridStyle
import com.example.digicam.model.Preset
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

class CameraViewModel : ViewModel() {

    private val _uiState = MutableStateFlow(CameraUiState())
    val uiState: StateFlow<CameraUiState> = _uiState.asStateFlow()

    private val _captureRequests = MutableSharedFlow<Unit>(extraBufferCapacity = 1)
    val captureRequests: SharedFlow<Unit> = _captureRequests.asSharedFlow()

    private var ambientLuminance = 1f

    /** Effect used by both the live GPU preview and the saved photo. */
    fun effectiveEffect(): EffectParams {
        val state = _uiState.value
        return if (state.autoFlash) {
            state.effect.copy(flashStrength = state.autoFlashStrength)
        } else {
            state.effect
        }
    }

    fun selectPreset(preset: Preset) {
        _uiState.update { it.copy(preset = preset, effect = preset.defaults) }
    }

    fun setAutoFlash(enabled: Boolean) {
        _uiState.update {
            it.copy(
                autoFlash = enabled,
                autoFlashStrength = if (enabled) AutoFlash.suggestStrength(ambientLuminance) else it.autoFlashStrength
            )
        }
    }

    /** Called by ImageAnalysis with the latest mean scene luminance (0..1). */
    fun onAmbientLuminance(luminance: Float) {
        ambientLuminance = luminance.coerceIn(0f, 1f)
        if (!_uiState.value.autoFlash) return
        val target = AutoFlash.suggestStrength(ambientLuminance)
        _uiState.update { state ->
            val smoothed = AutoFlash.smooth(state.autoFlashStrength, target)
            if (kotlin.math.abs(smoothed - state.autoFlashStrength) < 0.004f) state
            else state.copy(autoFlashStrength = smoothed)
        }
    }

    fun setFlashColor(color: FlashColor) {
        _uiState.update { it.copy(effect = it.effect.copy(flashColor = color)) }
    }

    /** Manual flash adjustment switches off auto flash. */
    fun setFlashStrength(strength: Float) {
        val value = strength.coerceIn(0f, 1f)
        _uiState.update { it.copy(autoFlash = false, effect = it.effect.copy(flashStrength = value)) }
    }

    fun setGrainStrength(strength: Float) {
        val value = strength.coerceIn(0f, 1f)
        _uiState.update { it.copy(effect = it.effect.copy(grainStrength = value)) }
    }

    fun setGrid(grid: GridStyle) {
        _uiState.update { it.copy(grid = grid) }
    }

    fun setZoomRatio(ratio: Float) {
        val value = ratio.coerceAtLeast(1f)
        if (kotlin.math.abs(value - _uiState.value.zoomRatio) > 0.001f) {
            _uiState.update { it.copy(zoomRatio = value) }
        }
    }

    fun setSaveQuality(quality: Int) {
        _uiState.update { it.copy(saveQuality = quality.coerceIn(60, 100)) }
    }

    fun requestCapture() {
        if (!_uiState.value.isCapturing) {
            _captureRequests.tryEmit(Unit)
        }
    }

    fun setCapturing(capturing: Boolean) {
        _uiState.update { it.copy(isCapturing = capturing) }
    }

    fun triggerFlashPulse() {
        val effect = effectiveEffect()
        _uiState.update {
            it.copy(
                flashPulse = System.currentTimeMillis(),
                flashPulseColor = effect.flashColor,
                flashPulseStrength = effect.flashStrength,
                showHint = false
            )
        }
    }

    fun showMessage(message: String) {
        viewModelScope.launch {
            _uiState.update { it.copy(message = message, messageKey = System.currentTimeMillis()) }
        }
    }

    fun clearMessage() {
        _uiState.update { it.copy(message = null) }
    }
}
