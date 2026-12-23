package com.amjad.ai.core.vision

import android.app.Activity
import android.content.Context
import android.content.Intent
import android.os.Build
import android.os.Handler
import android.os.Looper
import androidx.core.content.ContextCompat
import android.graphics.Bitmap
import android.graphics.Color
import android.graphics.PixelFormat
import android.hardware.display.DisplayManager
import android.hardware.display.VirtualDisplay
import android.media.ImageReader
import android.media.projection.MediaProjection
import android.media.projection.MediaProjectionManager
import android.util.DisplayMetrics
import android.view.WindowManager
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import javax.inject.Inject
import javax.inject.Singleton

data class VisualSummary(
    val width: Int,
    val height: Int,
    val dominantHex: String,
    val averageBrightness: Float,
    val capturedAtMillis: Long
)

@Singleton
class ScreenCaptureManager @Inject constructor(
    @ApplicationContext private val context: Context
) {
    private var mediaProjection: MediaProjection? = null
    private var virtualDisplay: VirtualDisplay? = null
    private var imageReader: ImageReader? = null

    private val _isCapturing = MutableStateFlow(false)
    val isCapturing: StateFlow<Boolean> = _isCapturing.asStateFlow()

    private val _latestFrame = MutableStateFlow<Bitmap?>(null)
    val latestFrame: StateFlow<Bitmap?> = _latestFrame.asStateFlow()

    private val _latestSummary = MutableStateFlow<VisualSummary?>(null)
    val latestSummary: StateFlow<VisualSummary?> = _latestSummary.asStateFlow()

    fun createCaptureIntent(): Intent {
        val manager = context.getSystemService(Context.MEDIA_PROJECTION_SERVICE) as MediaProjectionManager
        return manager.createScreenCaptureIntent()
    }

    /** Starts the required foreground service after the user grants MediaProjection consent. */
    fun requestProjection(resultCode: Int, data: Intent): Boolean {
        if (resultCode != Activity.RESULT_OK) return false
        val serviceIntent = Intent(context, ScreenCaptureForegroundService::class.java).apply {
            action = ScreenCaptureForegroundService.ACTION_START
            putExtra(ScreenCaptureForegroundService.EXTRA_RESULT_CODE, resultCode)
            putExtra(ScreenCaptureForegroundService.EXTRA_RESULT_DATA, data)
        }
        return runCatching {
            ContextCompat.startForegroundService(context, serviceIntent)
            true
        }.getOrDefault(false)
    }

    /** Called only by ScreenCaptureForegroundService after it enters foreground mode. */
    fun startProjectionFromService(resultCode: Int, data: Intent): Boolean {
        if (resultCode != Activity.RESULT_OK) return false
        releaseProjectionResources(stopProjection = true)
        val manager = context.getSystemService(Context.MEDIA_PROJECTION_SERVICE) as MediaProjectionManager
        val projection = manager.getMediaProjection(resultCode, data) ?: return false
        mediaProjection = projection
        projection.registerCallback(object : MediaProjection.Callback() {
            override fun onStop() {
                if (mediaProjection === projection) {
                    releaseProjectionResources(stopProjection = false)
                    context.stopService(Intent(context, ScreenCaptureForegroundService::class.java))
                }
            }
        }, Handler(Looper.getMainLooper()))

        val wm = context.getSystemService(Context.WINDOW_SERVICE) as WindowManager
        val metrics = DisplayMetrics()
        @Suppress("DEPRECATION")
        wm.defaultDisplay.getRealMetrics(metrics)
        val width = (metrics.widthPixels / 2).coerceAtLeast(360)
        val height = (metrics.heightPixels / 2).coerceAtLeast(640)

        val reader = ImageReader.newInstance(width, height, PixelFormat.RGBA_8888, 2)
        imageReader = reader
        virtualDisplay = projection.createVirtualDisplay(
            "AMJAD_AI_Capture",
            width,
            height,
            metrics.densityDpi,
            DisplayManager.VIRTUAL_DISPLAY_FLAG_AUTO_MIRROR,
            reader.surface,
            null,
            null
        )
        _isCapturing.value = true
        return true
    }

    fun grabLatestBitmap(): Bitmap? {
        val reader = imageReader ?: return null
        val image = reader.acquireLatestImage() ?: return _latestFrame.value
        return try {
            val plane = image.planes[0]
            val buffer = plane.buffer
            val pixelStride = plane.pixelStride
            val rowStride = plane.rowStride
            val rowPadding = rowStride - pixelStride * image.width
            val bitmap = Bitmap.createBitmap(
                image.width + rowPadding / pixelStride,
                image.height,
                Bitmap.Config.ARGB_8888
            )
            bitmap.copyPixelsFromBuffer(buffer)
            val cropped = Bitmap.createBitmap(bitmap, 0, 0, image.width, image.height)
            bitmap.recycle()
            _latestFrame.value = cropped
            _latestSummary.value = analyzeLocally(cropped)
            cropped
        } finally {
            image.close()
        }
    }

    fun analyzeLocally(bitmap: Bitmap): VisualSummary {
        var rSum = 0L; var gSum = 0L; var bSum = 0L; var count = 0L
        val step = (bitmap.width / 24).coerceAtLeast(1)
        for (y in 0 until bitmap.height step step) {
            for (x in 0 until bitmap.width step step) {
                val p = bitmap.getPixel(x, y)
                rSum += Color.red(p)
                gSum += Color.green(p)
                bSum += Color.blue(p)
                count++
            }
        }
        val r = (rSum / count.coerceAtLeast(1)).toInt()
        val g = (gSum / count.coerceAtLeast(1)).toInt()
        val b = (bSum / count.coerceAtLeast(1)).toInt()
        val brightness = (0.299f * r + 0.587f * g + 0.114f * b) / 255f
        return VisualSummary(
            width = bitmap.width,
            height = bitmap.height,
            dominantHex = String.format("#%02X%02X%02X", r, g, b),
            averageBrightness = brightness,
            capturedAtMillis = System.currentTimeMillis()
        )
    }

    fun stopProjection() {
        // Stop the foreground service as well as the capture resources.
        context.stopService(Intent(context, ScreenCaptureForegroundService::class.java))
        releaseProjectionResources(stopProjection = true)
    }

    internal fun releaseProjectionResources(stopProjection: Boolean) {
        virtualDisplay?.release()
        virtualDisplay = null
        imageReader?.close()
        imageReader = null
        val projection = mediaProjection
        mediaProjection = null
        _isCapturing.value = false
        if (stopProjection) projection?.stop()
    }
}
