package com.amjad.ai.core.media

import android.content.Context
import android.graphics.Bitmap
import android.graphics.Color
import android.media.MediaMetadataRetriever
import android.net.Uri
import com.amjad.ai.core.common.ConfidenceLevel
import com.amjad.ai.core.common.IoDispatcher
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.withContext
import kotlinx.serialization.Serializable
import javax.inject.Inject
import javax.inject.Singleton
import kotlin.math.abs

@Serializable
data class ExtractedStep(
    val order: Int,
    val timestampMs: Long,
    val title: String,
    val description: String,
    val isTransition: Boolean,
    val confidence: ConfidenceLevel
)

data class TutorialAnalysisResult(
    val durationMs: Long,
    val sampledFrames: List<Bitmap>,
    val detectedTransitions: Int,
    val overallConfidence: ConfidenceLevel,
    val steps: List<ExtractedStep>
)

@Singleton
class VideoTutorialProcessor @Inject constructor(
    @ApplicationContext private val context: Context,
    @IoDispatcher private val ioDispatcher: CoroutineDispatcher
) {
    suspend fun analyzeVideo(uri: Uri, maxFrames: Int = 10): TutorialAnalysisResult =
        withContext(ioDispatcher) {
            val retriever = MediaMetadataRetriever()
            try {
                retriever.setDataSource(context, uri)
                val durationMs = retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_DURATION)
                    ?.toLongOrNull() ?: 0L
                val safeCount = maxFrames.coerceIn(3, 20)
                val stepMs = if (durationMs > 0) durationMs / safeCount else 1000L

                val frames = mutableListOf<Bitmap>()
                val steps = mutableListOf<ExtractedStep>()
                var transitions = 0
                var prevLuma: Double? = null

                for (i in 0 until safeCount) {
                    val tMs = (i * stepMs).coerceAtMost((durationMs - 1).coerceAtLeast(0))
                    val raw = retriever.getFrameAtTime(tMs * 1000L, MediaMetadataRetriever.OPTION_CLOSEST_SYNC)
                        ?: continue
                    val scaled = Bitmap.createScaledBitmap(raw, 320, 180, true)
                    if (scaled !== raw) raw.recycle()
                    frames += scaled

                    val luma = averageLuma(scaled)
                    val isTransition = prevLuma != null && abs(luma - prevLuma) > 22.0
                    if (isTransition) transitions++
                    prevLuma = luma

                    val sec = tMs / 1000
                    steps += ExtractedStep(
                        order = steps.size + 1,
                        timestampMs = tMs,
                        title = if (isTransition) "Scene Transition at ${sec}s" else "Checkpoint at ${sec}s",
                        description = if (isTransition) {
                            "Visual brightness/scene shift detected — inspect transition or cut effect. Manual review recommended."
                        } else {
                            "Sampled frame for editing state verification at ${sec}s."
                        },
                        isTransition = isTransition,
                        confidence = if (isTransition) ConfidenceLevel.MEDIUM else ConfidenceLevel.LOW
                    )
                }

                TutorialAnalysisResult(
                    durationMs = durationMs,
                    sampledFrames = frames,
                    detectedTransitions = transitions,
                    overallConfidence = if (frames.size >= 4) ConfidenceLevel.MEDIUM else ConfidenceLevel.LOW,
                    steps = steps
                )
            } finally {
                retriever.release()
            }
        }

    private fun averageLuma(bitmap: Bitmap): Double {
        var sum = 0.0
        var count = 0
        for (y in 0 until bitmap.height step 8) {
            for (x in 0 until bitmap.width step 8) {
                val p = bitmap.getPixel(x, y)
                sum += 0.299 * Color.red(p) + 0.587 * Color.green(p) + 0.114 * Color.blue(p)
                count++
            }
        }
        return if (count > 0) sum / count else 0.0
    }
}
