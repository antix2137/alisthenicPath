package com.example.calisthenicsprogress.form

import android.content.Context
import android.media.MediaMetadataRetriever
import android.net.Uri
import com.google.android.gms.tasks.Tasks
import com.google.mlkit.vision.common.InputImage
import com.google.mlkit.vision.pose.PoseDetection
import com.google.mlkit.vision.pose.defaults.PoseDetectorOptions
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/** Samples up to five frames locally; the video itself is never uploaded or copied elsewhere. */
object VideoPoseAnalyzer {
    suspend fun analyzePushUpVideo(context: Context, uri: Uri): FormAnalysis = withContext(Dispatchers.IO) {
        val retriever = MediaMetadataRetriever()
        val detector = PoseDetection.getClient(
            PoseDetectorOptions.Builder()
                .setDetectorMode(PoseDetectorOptions.SINGLE_IMAGE_MODE)
                .build()
        )
        try {
            retriever.setDataSource(context, uri)
            val durationMs = retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_DURATION)
                ?.toLongOrNull()?.coerceAtLeast(0L) ?: 0L
            val sampleTimes = if (durationMs <= 0L) listOf(0L) else
                (0..4).map { durationMs * it / 4 }.distinct()
            val analyses = sampleTimes.mapNotNull { timeMs ->
                val bitmap = retriever.getFrameAtTime(
                    timeMs * 1_000L,
                    MediaMetadataRetriever.OPTION_CLOSEST_SYNC
                ) ?: return@mapNotNull null
                try {
                    val image = InputImage.fromBitmap(bitmap, 0)
                    val pose = Tasks.await(detector.process(image))
                    val frame = PoseFrameMapper.fromPose(pose, bitmap.width, bitmap.height, timeMs)
                    PoseFormEvaluator.evaluatePushUp(frame)
                } finally {
                    bitmap.recycle()
                }
            }
            if (analyses.isEmpty()) {
                FormAnalysis(
                    exercise = "Push-up",
                    feedback = listOf(FormFeedback("No usable frames", "Choose a clear video with the full movement visible.", FeedbackSeverity.CAUTION)),
                    confidence = 0f,
                    isUsable = false
                )
            } else {
                val best = analyses.maxByOrNull { it.confidence }!!
                best.copy(
                    feedback = analyses.flatMap { it.feedback }.distinctBy { it.title }.take(4),
                    confidence = analyses.map { it.confidence }.average().toFloat(),
                    disclaimer = "${best.disclaimer} Analysis used ${analyses.size} sampled video frames."
                )
            }
        } finally {
            detector.close()
            retriever.release()
        }
    }
}
