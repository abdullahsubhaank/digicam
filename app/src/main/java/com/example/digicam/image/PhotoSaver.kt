package com.example.digicam.image

import android.content.ContentValues
import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Matrix
import android.os.Environment
import android.provider.MediaStore
import androidx.camera.core.ImageCapture
import androidx.camera.core.ImageCaptureException
import androidx.exifinterface.media.ExifInterface
import com.example.digicam.model.EffectParams
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.withContext
import java.io.ByteArrayOutputStream
import java.io.File
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.concurrent.Executor
import java.util.concurrent.Executors
import kotlin.coroutines.resume
import kotlin.coroutines.resumeWithException

private val cameraExecutor: Executor = Executors.newSingleThreadExecutor()

/** Captures a JPEG, applies the digicam look, and saves it to Pictures/Digicam. */
suspend fun captureAndSave(
    imageCapture: ImageCapture,
    params: EffectParams,
    quality: Int,
    context: Context
): Result<String> = withContext(Dispatchers.IO) {
    val tempFile = try {
        File.createTempFile("digicam_", ".jpg", context.cacheDir)
    } catch (e: Exception) {
        return@withContext Result.failure(e)
    }

    try {
        takePictureToFile(imageCapture, tempFile)

        val raw = BitmapFactory.decodeFile(tempFile.absolutePath)
            ?: error("Could not decode the captured photo")
        val oriented = orientBitmap(raw, tempFile)
        val jpeg = ByteArrayOutputStream().use { output ->
            applyEffects(oriented, params, quality, output, seed = System.nanoTime())
            output.toByteArray()
        }
        if (oriented !== raw) oriented.recycle()
        raw.recycle()

        val name = displayName()
        saveToMediaStore(context, jpeg, name)
        Result.success(name)
    } catch (e: Exception) {
        Result.failure(e)
    } finally {
        tempFile.delete()
    }
}

private suspend fun takePictureToFile(imageCapture: ImageCapture, file: File) =
    suspendCancellableCoroutine<Unit> { cont ->
        val options = ImageCapture.OutputFileOptions.Builder(file).build()
        imageCapture.takePicture(
            options,
            cameraExecutor,
            object : ImageCapture.OnImageSavedCallback {
                override fun onImageSaved(output: ImageCapture.OutputFileResults) {
                    if (cont.isActive) cont.resume(Unit)
                }

                override fun onError(exception: ImageCaptureException) {
                    if (cont.isActive) cont.resumeWithException(exception)
                }
            }
        )
        cont.invokeOnCancellation { file.delete() }
    }

/** BitmapFactory ignores EXIF orientation, so rotate explicitly from the JPEG's EXIF tag. */
private fun orientBitmap(source: Bitmap, file: File): Bitmap {
    val orientation = ExifInterface(file.absolutePath).getAttributeInt(
        ExifInterface.TAG_ORIENTATION,
        ExifInterface.ORIENTATION_NORMAL
    )
    val degrees = when (orientation) {
        ExifInterface.ORIENTATION_ROTATE_90 -> 90f
        ExifInterface.ORIENTATION_ROTATE_180 -> 180f
        ExifInterface.ORIENTATION_ROTATE_270 -> 270f
        else -> 0f
    }
    if (degrees == 0f) return source
    val matrix = Matrix().apply { postRotate(degrees) }
    val rotated = Bitmap.createBitmap(source, 0, 0, source.width, source.height, matrix, true)
    return if (rotated !== source) rotated else source
}

private fun displayName(): String {
    val stamp = SimpleDateFormat("yyyyMMdd_HHmmss", Locale.US).format(Date())
    return "DIGICAM_$stamp.jpg"
}

private fun saveToMediaStore(context: Context, jpeg: ByteArray, displayName: String) {
    val values = ContentValues().apply {
        put(MediaStore.Images.Media.DISPLAY_NAME, displayName)
        put(MediaStore.Images.Media.MIME_TYPE, "image/jpeg")
        put(MediaStore.Images.Media.RELATIVE_PATH, "${Environment.DIRECTORY_PICTURES}/Digicam")
        put(MediaStore.Images.Media.IS_PENDING, 1)
    }
    val uri = context.contentResolver.insert(MediaStore.Images.Media.EXTERNAL_CONTENT_URI, values)
        ?: error("Could not create a gallery entry")
    try {
        context.contentResolver.openOutputStream(uri)?.use { it.write(jpeg) }
            ?: error("Could not open the gallery output stream")
        values.clear()
        values.put(MediaStore.Images.Media.IS_PENDING, 0)
        context.contentResolver.update(uri, values, null, null)
    } catch (e: Exception) {
        context.contentResolver.delete(uri, null, null)
        throw e
    }
}
