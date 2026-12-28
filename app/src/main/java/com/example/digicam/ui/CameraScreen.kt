package com.example.digicam.ui

import android.content.Context
import android.util.Log
import androidx.camera.core.AspectRatio
import androidx.camera.core.Camera
import androidx.camera.core.CameraSelector
import androidx.camera.core.FocusMeteringAction
import androidx.camera.core.ImageCapture
import androidx.camera.core.ImageCaptureException
import androidx.camera.core.Preview
import androidx.camera.lifecycle.ProcessCameraProvider
import androidx.camera.view.PreviewView
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.gestures.detectTransformGestures
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.LocalLifecycleOwner
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.concurrent.futures.await
import androidx.core.content.ContextCompat
import com.example.digicam.CameraViewModel
import com.example.digicam.export.PhotoSaver
import com.example.digicam.filter.DigicamFilter
import com.example.digicam.filter.Look
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import java.io.File

@Composable
fun CameraScreen(vm: CameraViewModel, onOpenSettings: () -> Unit) {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    val haptics = LocalHapticFeedback.current
    val scope = rememberCoroutineScope()

    val previewView = remember {
        PreviewView(context).apply {
            scaleType = PreviewView.ScaleType.FIT_CENTER
            implementationMode = PreviewView.ImplementationMode.COMPATIBLE
        }
    }
    var camera by remember { mutableStateOf<Camera?>(null) }
    var focusPoint by remember { mutableStateOf<Offset?>(null) }

    // Bind the camera once, then process capture requests from taps and volume keys
    LaunchedEffect(Unit) {
        val provider = ProcessCameraProvider.getInstance(context).await()

        val preview = Preview.Builder()
            .setTargetAspectRatio(AspectRatio.RATIO_4_3)
            .build()
            .also { it.surfaceProvider = previewView.surfaceProvider }

        val imageCapture = ImageCapture.Builder()
            .setTargetAspectRatio(AspectRatio.RATIO_4_3)
            .setCaptureMode(ImageCapture.CAPTURE_MODE_MINIMIZE_LATENCY)
            .build()

        provider.unbindAll()
        camera = provider.bindToLifecycle(
            lifecycleOwner,
            CameraSelector.DEFAULT_BACK_CAMERA,
            preview,
            imageCapture
        )

        for (unused in vm.captureRequests) {
            haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
            val look = Look(vm.preset, vm.flashColor, vm.flashStrength, vm.grainStrength)
            takePhoto(context, imageCapture, look, scope)
        }
    }

    // Apply pinch zoom whenever the value changes, clamped to what the lens supports
    LaunchedEffect(vm.zoomRatio, camera) {
        val cam = camera ?: return@LaunchedEffect
        val zoomState = cam.cameraInfo.zoomState.value
        val min = zoomState?.minZoomRatio ?: 1f
        val max = zoomState?.maxZoomRatio ?: 1f
        cam.cameraControl.setZoomRatio(vm.zoomRatio.coerceIn(min, max))
    }

    // Focus box shows for a moment after a long press
    LaunchedEffect(focusPoint) {
        if (focusPoint != null) {
            delay(1000)
            focusPoint = null
        }
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            // Tap captures, long press focuses at that point
            .pointerInput(Unit) {
                detectTapGestures(
                    onTap = { vm.requestCapture() },
                    onLongPress = { offset ->
                        focusPoint = offset
                        camera?.cameraControl?.startFocusAndMetering(
                            FocusMeteringAction.Builder(
                                previewView.meteringPointFactory.createPoint(offset.x, offset.y)
                            ).build()
                        )
                    }
                )
            }
            // Pinch to zoom
            .pointerInput(Unit) {
                detectTransformGestures { _, _, zoom, _ ->
                    vm.zoomRatio = (vm.zoomRatio * zoom).coerceIn(1f, 10f)
                }
            }
    ) {
        AndroidView(factory = { previewView }, modifier = Modifier.fillMaxSize())

        GridOverlay(style = vm.gridStyle, modifier = Modifier.fillMaxSize())

        // Focus box, drawn on the preview only
        Canvas(modifier = Modifier.fillMaxSize()) {
            focusPoint?.let { p ->
                val half = 40.dp.toPx()
                drawRect(
                    color = Color.White,
                    topLeft = Offset(p.x - half, p.y - half),
                    size = Size(half * 2, half * 2),
                    style = Stroke(width = 2.dp.toPx())
                )
            }
        }

        Column(
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .fillMaxWidth()
                .navigationBarsPadding()
                .padding(bottom = 16.dp)
        ) {
            BottomControls(vm = vm, onOpenSettings = onOpenSettings)
        }
    }
}

/**
 * Capture to a temp file, then process off the main thread, then save to the gallery.
 * The look is read at press time so changing presets mid-process doesn't affect this photo.
 */
private fun takePhoto(
    context: Context,
    imageCapture: ImageCapture,
    look: Look,
    scope: CoroutineScope
) {
    val raw = File(context.cacheDir, "raw_${System.currentTimeMillis()}.jpg")
    val options = ImageCapture.OutputFileOptions.Builder(raw).build()

    imageCapture.takePicture(
        options,
        ContextCompat.getMainExecutor(context),
        object : ImageCapture.OnImageSavedCallback {
            override fun onImageSaved(output: ImageCapture.OutputFileResults) {
                scope.launch(Dispatchers.Default) {
                    try {
                        val upright = PhotoSaver.decodeUpright(raw)
                        val processed = DigicamFilter.process(upright, look)
                        val bytes = PhotoSaver.encodeJpeg(processed, 80)
                        PhotoSaver.saveJpeg(context, bytes)
                    } catch (e: Exception) {
                        Log.e("Digicam", "Processing failed", e)
                    } finally {
                        raw.delete()
                    }
                }
            }

            override fun onError(exception: ImageCaptureException) {
                Log.e("Digicam", "Capture failed", exception)
            }
        }
    )
}
