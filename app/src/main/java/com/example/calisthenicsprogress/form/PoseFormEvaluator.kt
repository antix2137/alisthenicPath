package com.example.calisthenicsprogress.form

import kotlin.math.acos
import kotlin.math.sqrt

/** Normalized image-space landmark (0..1). Coordinates are supplied by a pose model adapter. */
data class PosePoint(val x: Float, val y: Float, val confidence: Float)

enum class Joint {
    LEFT_SHOULDER, RIGHT_SHOULDER,
    LEFT_ELBOW, RIGHT_ELBOW,
    LEFT_WRIST, RIGHT_WRIST,
    LEFT_HIP, RIGHT_HIP,
    LEFT_KNEE, RIGHT_KNEE,
    LEFT_ANKLE, RIGHT_ANKLE
}

data class PoseFrame(val points: Map<Joint, PosePoint>, val timestampMs: Long)

enum class FeedbackSeverity { GOOD, TIP, CAUTION }
data class FormFeedback(
    val title: String,
    val detail: String,
    val severity: FeedbackSeverity
)

data class FormAnalysis(
    val exercise: String,
    val feedback: List<FormFeedback>,
    val confidence: Float,
    val isUsable: Boolean,
    val disclaimer: String = "Automated feedback is an estimate, not a medical or coaching assessment. Stop if you feel pain or dizziness.",
    val repetitionCount: Int = 0
)

/**
 * Initial rule-based evaluator. It deliberately reports only broad, visible cues.
 * It is not a trained classifier and should not be presented as a definitive form score.
 */
object PoseFormEvaluator {
    fun evaluatePushUp(frame: PoseFrame): FormAnalysis {
        val required = listOf(Joint.LEFT_SHOULDER, Joint.LEFT_HIP, Joint.LEFT_ANKLE, Joint.LEFT_ELBOW)
        val points = required.mapNotNull { frame.points[it] }
        val confidence = if (points.isEmpty()) 0f else points.map { it.confidence }.average().toFloat()
        if (points.size != required.size || confidence < 0.55f) {
            return FormAnalysis(
                exercise = "Push-up",
                feedback = listOf(FormFeedback("Body not fully visible", "Move the phone farther away and use a side view with your shoulder, hip, elbow and ankle in frame.", FeedbackSeverity.CAUTION)),
                confidence = confidence,
                isUsable = false
            )
        }

        val shoulder = frame.points.getValue(Joint.LEFT_SHOULDER)
        val hip = frame.points.getValue(Joint.LEFT_HIP)
        val ankle = frame.points.getValue(Joint.LEFT_ANKLE)
        val elbow = frame.points.getValue(Joint.LEFT_ELBOW)
        val trunkAngle = angleDegrees(shoulder, hip, ankle)
        val feedback = mutableListOf<FormFeedback>()
        if (trunkAngle != null && trunkAngle < 155f) {
            feedback += FormFeedback("Check body alignment", "Your shoulder–hip–ankle line appears to bend. Try keeping your trunk steady.", FeedbackSeverity.TIP)
        } else {
            feedback += FormFeedback("Body line looks steady", "The visible shoulder–hip–ankle alignment looks consistent in this frame.", FeedbackSeverity.GOOD)
        }
        val elbowAngle = angleDegrees(shoulder, elbow, frame.points[Joint.LEFT_WRIST])
        if (elbowAngle != null && elbowAngle > 165f) {
            feedback += FormFeedback("Arm nearly straight", "This may be the top position of a repetition.", FeedbackSeverity.GOOD)
        } else if (elbowAngle != null) {
            feedback += FormFeedback("Arm is bent", "This may be part of the lowering or pushing phase. A single frame cannot judge the full repetition.", FeedbackSeverity.TIP)
        }
        return FormAnalysis("Push-up", feedback, confidence, true)
    }

    private fun angleDegrees(a: PosePoint, vertex: PosePoint, c: PosePoint?): Float? {
        if (c == null || minOf(a.confidence, vertex.confidence, c.confidence) < 0.4f) return null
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
