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
import kotlinx.coroutines.ensureActive

/** Samples a bounded number of frames locally; the video itself is never uploaded or copied elsewhere. */
object VideoPoseAnalyzer {
    internal suspend fun analyze(context: Context, uri: Uri, check:Check, replay:MutableList<PoseFrame>): FormAnalysis = withContext(Dispatchers.IO) {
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
            require(durationMs>0){"Cannot read video duration."}
            val window=minOf(durationMs,60000L)
            val sampleCount=((window+149)/150).toInt().coerceIn(1,400)
            val sampleTimes = if (durationMs <= 0L) listOf(0L) else
                (0 until sampleCount).map { window * it / sampleCount }.distinct()
            val tracker=Motion(check)
            val analyses = sampleTimes.mapNotNull { timeMs ->
                ensureActive()
                val bitmap = (if(android.os.Build.VERSION.SDK_INT>=27) retriever.getScaledFrameAtTime(
                    timeMs * 1000L,MediaMetadataRetriever.OPTION_CLOSEST,720,720
                ) else retriever.getFrameAtTime(
                    timeMs * 1_000L,
                    MediaMetadataRetriever.OPTION_CLOSEST
                )) ?: return@mapNotNull null
                try {
                    val image = InputImage.fromBitmap(bitmap, 0)
                    val pose = Tasks.await(detector.process(image))
                    val frame = PoseFrameMapper.fromPose(pose, bitmap.width, bitmap.height, timeMs)
                    replay.add(frame)
                    tracker.update(frame,bitmap.width.toFloat()/bitmap.height)
                } finally {
                    bitmap.recycle()
                }
            }
            val visible=analyses.filter{it.isUsable}
            if (visible.size<3) {
                FormAnalysis(
                    exercise = check.id,
                    feedback = listOf(FormFeedback("No usable frames", "Choose a clear video with the full movement visible.", FeedbackSeverity.CAUTION)),
                    confidence = 0f,
                    isUsable = false
                )
            } else {
                val tips=visible.flatMap{it.feedback}.filter{it.severity==FeedbackSeverity.TIP}
                    .groupBy{it.detail}.values.sortedByDescending{it.size}.take(2)
                    .map{group->group.first().copy(title="Review · ${group.size} frames")}
                val result=visible.last()
                result.copy(
                    phase="${visible.size} / $sampleCount frames tracked",
                    feedback=tips.ifEmpty{listOf(FormFeedback("Tracking summary","No repeated alignment warning in the visible frames.",FeedbackSeverity.GOOD))},
                    confidence=visible.map{it.confidence}.average().toFloat(),
                    disclaimer="First ${window/1000f}s sampled. Gaps may affect totals. ${result.disclaimer}"
                )
            }
        } finally {
            detector.close()
            retriever.release()
        }
    }
}
