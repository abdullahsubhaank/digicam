package com.example.digicam.ui

import android.Manifest
import android.content.pm.PackageManager
import android.util.Size
import android.view.HapticFeedbackConstants
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.core.FastOutLinearInEasing
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.systemBars
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.core.content.ContextCompat
import androidx.camera.core.CameraSelector
import androidx.camera.core.ImageAnalysis
import androidx.camera.core.ImageCapture
import androidx.camera.core.Preview
import androidx.camera.core.SurfaceRequest
import androidx.camera.core.resolutionselector.ResolutionSelector
import androidx.camera.core.resolutionselector.ResolutionStrategy
import androidx.camera.lifecycle.ProcessCameraProvider
import androidx.camera.view.PreviewView
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.digicam.CameraViewModel
import com.example.digicam.image.AutoFlash
import com.example.digicam.image.captureAndSave
import com.example.digicam.model.FlashColor
import com.example.digicam.model.GridStyle
import java.util.concurrent.Executors
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

private const val METERING_INTERVAL_MS = 300L

@Composable
fun CameraScreen(viewModel: CameraViewModel, modifier: Modifier = Modifier) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val context = LocalContext.current
    val view = LocalView.current
    val lifecycleOwner = LocalLifecycleOwner.current
    val scope = rememberCoroutineScope()

    var hasPermission by remember {
        mutableStateOf(
            ContextCompat.checkSelfPermission(context, Manifest.permission.CAMERA) ==
                PackageManager.PERMISSION_GRANTED
        )
    }
    val permissionLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { granted -> hasPermission = granted }

    LaunchedEffect(Unit) {
        if (!hasPermission) permissionLauncher.launch(Manifest.permission.CAMERA)
    }

    var useStandardPreview by remember { mutableStateOf(false) }
    val glView = remember {
        DigicamGLView(context) { error ->
            useStandardPreview = true
            viewModel.showMessage("GPU preview unavailable - using standard preview")
        }
    }
    val fallbackPreviewView = remember {
        PreviewView(context).apply {
            scaleType = PreviewView.ScaleType.FILL_CENTER
            implementationMode = PreviewView.ImplementationMode.PERFORMANCE
        }
    }
    val analysisExecutor = remember { Executors.newSingleThreadExecutor() }
    val mainExecutor = remember { ContextCompat.getMainExecutor(context) }
    var imageCapture by remember { mutableStateOf<ImageCapture?>(null) }
    var showSettings by remember { mutableStateOf(false) }

    DisposableEffect(Unit) {
        onDispose {
            analysisExecutor.shutdown()
            glView.release()
        }
    }

    DisposableEffect(hasPermission, lifecycleOwner, useStandardPreview) {
        var cameraProvider: ProcessCameraProvider? = null
        if (hasPermission) {
            val future = ProcessCameraProvider.getInstance(context)
            future.addListener(
                {
                    try {
                        val provider = future.get()
                        val preview = Preview.Builder()
                            .setResolutionSelector(
                                ResolutionSelector.Builder()
                                    .setResolutionStrategy(
                                        ResolutionStrategy(
                                            Size(1280, 720),
                                            ResolutionStrategy.FALLBACK_RULE_CLOSEST_HIGHER_THEN_LOWER
                                        )
                                    )
                                    .build()
                            )
                            .build()
                        if (useStandardPreview) {
                            preview.surfaceProvider = fallbackPreviewView.surfaceProvider
                        } else {
                            preview.surfaceProvider = Preview.SurfaceProvider { request ->
                                scope.launch {
                                    try {
                                        val surface = glView.surfaceReady.await()
                                        glView.setFrameFormat(
                                            request.resolution.width,
                                            request.resolution.height
                                        )
                                        request.provideSurface(surface, mainExecutor) { result ->
                                            if (result.resultCode !=
                                                SurfaceRequest.Result.RESULT_SURFACE_USED_SUCCESSFULLY
                                            ) {
                                                useStandardPreview = true
                                            }
                                        }
                                    } catch (_: Exception) {
                                        useStandardPreview = true
                                    }
                                }
                            }
                        }
                        val capture = ImageCapture.Builder()
                            .setCaptureMode(ImageCapture.CAPTURE_MODE_MINIMIZE_LATENCY)
                            .setTargetRotation(glView.display.rotation)
                            .setResolutionSelector(
                                ResolutionSelector.Builder()
                                    .setResolutionStrategy(
                                        ResolutionStrategy(
                                            Size(1920, 1080),
                                            ResolutionStrategy.FALLBACK_RULE_CLOSEST_LOWER_THEN_HIGHER
                                        )
                                    )
                                    .build()
                            )
                            .build()
                        var scratch = ByteArray(0)
                        var lastMetering = 0L
                        val analysis = ImageAnalysis.Builder()
                            .setBackpressureStrategy(ImageAnalysis.STRATEGY_KEEP_ONLY_LATEST)
                            .setResolutionSelector(
                                ResolutionSelector.Builder()
                                    .setResolutionStrategy(
                                        ResolutionStrategy(
                                            Size(160, 120),
                                            ResolutionStrategy.FALLBACK_RULE_CLOSEST_LOWER_THEN_HIGHER
                                        )
                                    )
                                    .build()
                            )
                            .build()
                            .apply {
                                setAnalyzer(analysisExecutor) { image ->
                                    try {
                                        val now = System.currentTimeMillis()
                                        if (now - lastMetering >= METERING_INTERVAL_MS) {
                                            lastMetering = now
                                            val plane = image.planes[0]
                                            val needed = plane.buffer.remaining()
                                            if (scratch.size < needed) scratch = ByteArray(needed)
                                            plane.buffer.get(scratch, 0, needed)
                                            val luminance = AutoFlash.meanLuminance(
                                                scratch, image.width, image.height, plane.rowStride
                                            )
                                            viewModel.onAmbientLuminance(luminance)
                                        }
                                    } catch (_: Exception) {
                                        // Metering is optional; keep the camera running.
                                    } finally {
                                        image.close()
                                    }
                                }
                            }
                        provider.unbindAll()
                        try {
                            provider.bindToLifecycle(
                                lifecycleOwner,
                                CameraSelector.DEFAULT_BACK_CAMERA,
                                preview,
                                capture,
                                analysis
                            )
                        } catch (_: Exception) {
                            // Some devices cannot run ImageAnalysis alongside preview/capture;
                            // retry without metering rather than failing the camera.
                            provider.unbindAll()
                            provider.bindToLifecycle(
                                lifecycleOwner,
                                CameraSelector.DEFAULT_BACK_CAMERA,
                                preview,
                                capture
                            )
                        }
                        cameraProvider = provider
                        imageCapture = capture
                    } catch (e: Exception) {
                        viewModel.showMessage("Camera unavailable: ${e.localizedMessage}")
                    }
                },
                mainExecutor
            )
        }
        onDispose {
            cameraProvider?.unbindAll()
            imageCapture = null
        }
    }

    // Keep the GPU preview uniforms in sync with the exact effect used for capture.
    SideEffect {
        glView.setEffectParams(viewModel.effectiveEffect())
    }

    fun shoot() {
        if (showSettings) return
        val capture = imageCapture
        if (capture == null) {
            viewModel.showMessage("Camera is not ready yet")
            return
        }
        view.performHapticFeedback(HapticFeedbackConstants.KEYBOARD_TAP)
        viewModel.requestCapture()
    }

    LaunchedEffect(Unit) {
        viewModel.captureRequests.collect {
            val capture = imageCapture
            if (capture == null) {
                viewModel.showMessage("Camera is not ready yet")
                viewModel.setCapturing(false)
                return@collect
            }
            val state = viewModel.uiState.value
            val effect = viewModel.effectiveEffect()
            viewModel.setCapturing(true)
            viewModel.triggerFlashPulse()
            val result = captureAndSave(capture, effect, state.saveQuality, context)
            viewModel.setCapturing(false)
            result.onSuccess {
                viewModel.showMessage("Saved to Pictures/Digicam")
            }.onFailure { error ->
                viewModel.showMessage("Save failed: ${error.localizedMessage}")
            }
        }
    }

    BackHandler(enabled = showSettings) { showSettings = false }

    Box(modifier.fillMaxSize().background(Color(0xFF14100C))) {
        if (!hasPermission) {
            Column(
                modifier = Modifier.fillMaxSize().padding(32.dp),
                verticalArrangement = Arrangement.Center,
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Text(
                    text = "Digicam needs camera access to take photos.",
                    color = Color(0xFFF5EDD8),
                    fontFamily = FontFamily.Monospace,
                    fontSize = 14.sp
                )
                Spacer(Modifier.height(20.dp))
                Button(onClick = { permissionLauncher.launch(Manifest.permission.CAMERA) }) {
                    Text("Grant camera permission")
                }
            }
        } else {
            AndroidView(
                factory = { if (useStandardPreview) fallbackPreviewView else glView },
                modifier = Modifier
                    .fillMaxSize()
                    .pointerInput(Unit) { detectTapGestures { shoot() } }
            )

            GridOverlay(uiState.grid, Modifier.fillMaxSize())
            FlashOverlay(uiState.flashPulse, uiState.flashPulseColor, uiState.flashPulseStrength)

            if (showSettings) {
                SettingsScreen(
                    saveQuality = uiState.saveQuality,
                    onSaveQualityChange = viewModel::setSaveQuality,
                    onBack = { showSettings = false },
                    modifier = Modifier
                        .fillMaxSize()
                        .windowInsetsPadding(WindowInsets.systemBars)
                )
            } else {
                Controls(
                    uiState = uiState,
                    onPresetSelect = viewModel::selectPreset,
                    onAutoFlashToggle = viewModel::setAutoFlash,
                    onFlashColorSelect = viewModel::setFlashColor,
                    onFlashStrengthChange = viewModel::setFlashStrength,
                    onGrainStrengthChange = viewModel::setGrainStrength,
                    onGridCycle = {
                        val next = when (uiState.grid) {
                            GridStyle.OFF -> GridStyle.THIRDS
                            GridStyle.THIRDS -> GridStyle.CROSSHAIR
                            GridStyle.CROSSHAIR -> GridStyle.OFF
                        }
                        viewModel.setGrid(next)
                    },
                    onShutterClick = ::shoot,
                    onSettingsClick = { showSettings = true },
                    hintVisible = uiState.showHint,
                    modifier = Modifier
                        .fillMaxSize()
                        .windowInsetsPadding(WindowInsets.systemBars)
                )
            }

            if (uiState.message != null) {
                MessageBanner(uiState.messageKey, uiState.message.orEmpty(), viewModel)
            }
        }
    }
}

@Composable
private fun FlashOverlay(pulse: Long, color: FlashColor, strength: Float) {
    if (pulse == 0L) return
    val alpha = remember { Animatable(0f) }
    LaunchedEffect(pulse) {
        alpha.snapTo((0.30f + 0.62f * strength).coerceIn(0f, 0.95f))
        alpha.animateTo(0f, animationSpec = tween(260, easing = FastOutLinearInEasing))
    }
    Box(
        Modifier
            .fillMaxSize()
            .background(Color(color.rgb).copy(alpha = alpha.value))
    )
}

@Composable
private fun MessageBanner(key: Long, message: String, viewModel: CameraViewModel) {
    LaunchedEffect(key) {
        delay(2200)
        viewModel.clearMessage()
    }
    Box(
        modifier = Modifier
            .fillMaxSize()
            .padding(top = 72.dp)
            .padding(horizontal = 24.dp),
        contentAlignment = Alignment.TopCenter
    ) {
        Text(
            text = message,
            color = Color(0xFFF5EDD8),
            fontFamily = FontFamily.Monospace,
            fontSize = 12.sp,
            modifier = Modifier
                .background(Color(0xCC14100C), RoundedCornerShape(8.dp))
                .padding(horizontal = 14.dp, vertical = 8.dp)
        )
    }
}
