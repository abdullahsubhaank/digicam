package com.example.digicam

import com.example.digicam.image.colorMatrixValues
import com.example.digicam.model.EffectParams
import com.example.digicam.model.FlashColor
import com.example.digicam.model.GridStyle
import com.example.digicam.model.Preset
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.yield
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class DigicamLogicTest {

    @Test
    fun `warmth increases red and decreases blue`() {
        val neutral = colorMatrixValues(EffectParams())
        val warm = colorMatrixValues(EffectParams(warmth = 0.8f))
        assertTrue(warm[0] > neutral[0])
        assertTrue(warm[12] < neutral[12])
        assertEquals(1f, neutral[0], 0.001f)
        assertEquals(1f, neutral[12], 0.001f)
    }

    @Test
    fun `minimum saturation weights channels toward luminance`() {
        val values = colorMatrixValues(EffectParams(saturation = 0f, contrast = 1f, lift = 0f))
        // saturation is clamped to 0.6; lr = 0.213 * 0.4, etc.
        assertEquals(0.6852f, values[0], 0.001f)
        assertEquals(0.286f, values[1], 0.001f)
        assertEquals(0.0288f, values[2], 0.001f)
    }

    @Test
    fun `lift adds an offset to all color channels`() {
        val values = colorMatrixValues(EffectParams(lift = 0.1f))
        assertEquals(values[4], values[9], 0.001f)
        assertEquals(values[9], values[14], 0.001f)
        assertTrue(values[4] > 0f)
    }

    @Test
    fun `viewModel applies presets and clamps sliders`() {
        val vm = CameraViewModel()
        vm.selectPreset(Preset.GRAIN)
        assertEquals(Preset.GRAIN, vm.uiState.value.preset)
        assertEquals(0.78f, vm.uiState.value.effect.grainStrength)

        vm.setFlashStrength(2.5f)
        vm.setGrainStrength(-1f)
        assertEquals(1f, vm.uiState.value.effect.flashStrength)
        assertEquals(0f, vm.uiState.value.effect.grainStrength)

        vm.setFlashColor(FlashColor.BLUE)
        assertEquals(FlashColor.BLUE, vm.uiState.value.effect.flashColor)
        vm.setGrid(GridStyle.CROSSHAIR)
        assertEquals(GridStyle.CROSSHAIR, vm.uiState.value.grid)
        vm.setSaveQuality(200)
        assertEquals(100, vm.uiState.value.saveQuality)
    }

    @Test
    fun `capture requests are emitted only when not capturing`() = runTest {
        val vm = CameraViewModel()
        val received = Channel<Unit>(Channel.UNLIMITED)
        val job = launch { vm.captureRequests.collect { received.send(it) } }
        yield()

        vm.requestCapture()
        assertEquals(Unit, received.receive())

        vm.setCapturing(true)
        vm.requestCapture()
        yield()
        assertTrue(received.isEmpty)

        vm.setCapturing(false)
        vm.requestCapture()
        assertEquals(Unit, received.receive())
        job.cancel()
    }
}
