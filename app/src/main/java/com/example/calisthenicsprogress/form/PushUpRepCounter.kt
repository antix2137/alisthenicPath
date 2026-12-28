package com.example.calisthenicsprogress.form

import kotlin.math.acos
import kotlin.math.sqrt

/**
 * Counts a repetition only after a visible bent-elbow phase returns to an extended-arm phase.
 * Confidence and a short transition guard reduce noise from missing or jittery landmarks.
 * This is a simple movement counter, not a coaching score.
 */
class PushUpRepCounter(
    private val bottomAngleDegrees: Float = 100f,
    private val topAngleDegrees: Float = 150f,
    private val minimumRepIntervalMs: Long = 400L
) {
    var repetitions: Int = 0
        private set

    private var bottomReached = false
    private var lastCountedAtMs: Long = Long.MIN_VALUE

    fun update(frame: PoseFrame): Int {
        val visibleSides = listOf(
            Triple(
                frame.points[Joint.LEFT_SHOULDER],
                frame.points[Joint.LEFT_ELBOW],
                frame.points[Joint.LEFT_WRIST]
            ),
            Triple(
                frame.points[Joint.RIGHT_SHOULDER],
                frame.points[Joint.RIGHT_ELBOW],
                frame.points[Joint.RIGHT_WRIST]
            )
        ).mapNotNull { (shoulder, elbow, wrist) ->
            if (shoulder == null || elbow == null || wrist == null) null
            else Triple(shoulder, elbow, wrist)
        }
        val visible = visibleSides.maxByOrNull { (shoulder, elbow, wrist) ->
            minOf(shoulder.confidence, elbow.confidence, wrist.confidence)
        } ?: return repetitions
        val (shoulder, elbow, wrist) = visible
        if (minOf(shoulder.confidence, elbow.confidence, wrist.confidence) < 0.6f) return repetitions

        val angle = jointAngle(shoulder, elbow, wrist) ?: return repetitions
        when {
            angle <= bottomAngleDegrees -> bottomReached = true
            angle >= topAngleDegrees && bottomReached -> {
                val enoughTimePassed = lastCountedAtMs == Long.MIN_VALUE ||
                    frame.timestampMs - lastCountedAtMs >= minimumRepIntervalMs
                if (enoughTimePassed) {
                    repetitions += 1
                    lastCountedAtMs = frame.timestampMs
                }
                bottomReached = false
            }
        }
        return repetitions
    }

    private fun jointAngle(a: PosePoint, vertex: PosePoint, c: PosePoint): Float? {
        val ax = a.x - vertex.x
        val ay = a.y - vertex.y
        val cx = c.x - vertex.x
        val cy = c.y - vertex.y
        val denominator = sqrt(ax * ax + ay * ay) * sqrt(cx * cx + cy * cy)
        if (denominator < 0.0001f) return null
        val cosine = ((ax * cx + ay * cy) / denominator).coerceIn(-1f, 1f)
        return Math.toDegrees(acos(cosine).toDouble()).toFloat()
    }
}
