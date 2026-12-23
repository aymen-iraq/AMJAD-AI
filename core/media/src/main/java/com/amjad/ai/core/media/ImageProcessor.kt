package com.amjad.ai.core.media

import android.content.ContentValues
import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Color
import android.net.Uri
import android.os.Build
import android.os.Environment
import android.provider.MediaStore
import com.amjad.ai.core.common.AmjadConstants
import com.amjad.ai.core.common.IoDispatcher
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.withContext
import javax.inject.Inject
import javax.inject.Singleton
import java.io.File
import java.io.FileOutputStream
import kotlin.math.abs

@Singleton
class ImageProcessor @Inject constructor(
    @ApplicationContext private val context: Context,
    @IoDispatcher private val ioDispatcher: CoroutineDispatcher
) {
    suspend fun loadBitmap(uri: Uri): Bitmap? = withContext(ioDispatcher) {
        context.contentResolver.openInputStream(uri)?.use { stream ->
            BitmapFactory.decodeStream(stream)
        }
    }

    suspend fun resize(source: Bitmap, targetWidth: Int, targetHeight: Int): Bitmap =
        withContext(ioDispatcher) {
            Bitmap.createScaledBitmap(
                source,
                targetWidth.coerceAtLeast(16),
                targetHeight.coerceAtLeast(16),
                true
            )
        }

    suspend fun cropCenterSquare(source: Bitmap): Bitmap = withContext(ioDispatcher) {
        val size = minOf(source.width, source.height)
        val x = (source.width - size) / 2
        val y = (source.height - size) / 2
        Bitmap.createBitmap(source, x, y, size, size)
    }

    /**
     * Local background removal helper based on corner color similarity (simple chroma/solid BG cutout).
     * Complex portraits should use an optional cloud segmentation provider.
     */
    suspend fun removeSolidBackground(source: Bitmap, tolerance: Int = 42): Bitmap =
        withContext(ioDispatcher) {
            val out = source.copy(Bitmap.Config.ARGB_8888, true)
            val corner = out.getPixel(0, 0)
            val cr = Color.red(corner)
            val cg = Color.green(corner)
            val cb = Color.blue(corner)
            for (y in 0 until out.height) {
                for (x in 0 until out.width) {
                    val p = out.getPixel(x, y)
                    val diff = abs(Color.red(p) - cr) + abs(Color.green(p) - cg) + abs(Color.blue(p) - cb)
                    if (diff <= tolerance * 3) {
                        out.setPixel(x, y, Color.TRANSPARENT)
                    }
                }
            }
            out
        }

    suspend fun exportPngToAmjadFolder(bitmap: Bitmap, fileName: String): Uri? =
        withContext(ioDispatcher) {
            val safeBaseName = fileName.substringAfterLast('/').substringAfterLast('\\')
                .replace(Regex("[^A-Za-z0-9._ -]"), "_")
                .trim()
                .ifBlank { "amjad_asset" }
            val cleanName = if (safeBaseName.endsWith(".png", ignoreCase = true)) safeBaseName else "$safeBaseName.png"
            if (Build.VERSION.SDK_INT < Build.VERSION_CODES.Q) {
                val directory = File(context.getExternalFilesDir(Environment.DIRECTORY_PICTURES), AmjadConstants.EXPORT_FOLDER_NAME)
                if (!directory.exists() && !directory.mkdirs()) return@withContext null
                val outputFile = File(directory, cleanName)
                val written = runCatching {
                    FileOutputStream(outputFile).use { out -> bitmap.compress(Bitmap.CompressFormat.PNG, 100, out) }
                }.getOrDefault(false)
                return@withContext if (written) Uri.fromFile(outputFile) else {
                    outputFile.delete()
                    null
                }
            }
            val values = ContentValues().apply {
                put(MediaStore.Images.Media.DISPLAY_NAME, cleanName)
                put(MediaStore.Images.Media.MIME_TYPE, "image/png")
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                    put(
                        MediaStore.Images.Media.RELATIVE_PATH,
                        "${Environment.DIRECTORY_PICTURES}/${AmjadConstants.EXPORT_FOLDER_NAME}"
                    )
                }
            }
            val uri = context.contentResolver.insert(MediaStore.Images.Media.EXTERNAL_CONTENT_URI, values)
                ?: return@withContext null
            val written = runCatching {
                val stream = context.contentResolver.openOutputStream(uri) ?: return@runCatching false
                stream.use { out -> bitmap.compress(Bitmap.CompressFormat.PNG, 100, out) }
            }.getOrDefault(false)
            if (written) uri else {
                context.contentResolver.delete(uri, null, null)
                null
            }
        }
}
