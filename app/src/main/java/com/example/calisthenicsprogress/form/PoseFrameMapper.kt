package com.example.calisthenicsprogress.form

import com.google.mlkit.vision.pose.Pose
import com.google.mlkit.vision.pose.PoseLandmark

/** Converts ML Kit image-space landmarks into the evaluator's normalized coordinate model. */
object PoseFrameMapper {
    fun fromPose(pose: Pose, imageWidth: Int, imageHeight: Int, timestampMs: Long): PoseFrame {
        val width = imageWidth.coerceAtLeast(1).toFloat()
        val height = imageHeight.coerceAtLeast(1).toFloat()
        val points = mutableMapOf<Joint, PosePoint>()

        fun put(joint: Joint, landmarkType: Int) {
            val landmark = pose.getPoseLandmark(landmarkType) ?: return
            if (landmark.position.x !in 0f..width || landmark.position.y !in 0f..height) return
            points[joint] = PosePoint(
                x = (landmark.position.x / width).coerceIn(0f, 1f),
                y = (landmark.position.y / height).coerceIn(0f, 1f),
                confidence = landmark.inFrameLikelihood.coerceIn(0f, 1f)
            )
        }

        put(Joint.LEFT_SHOULDER, PoseLandmark.LEFT_SHOULDER)
        put(Joint.RIGHT_SHOULDER, PoseLandmark.RIGHT_SHOULDER)
        put(Joint.LEFT_ELBOW, PoseLandmark.LEFT_ELBOW)
        put(Joint.RIGHT_ELBOW, PoseLandmark.RIGHT_ELBOW)
        put(Joint.LEFT_WRIST, PoseLandmark.LEFT_WRIST)
        put(Joint.RIGHT_WRIST, PoseLandmark.RIGHT_WRIST)
        put(Joint.LEFT_HIP, PoseLandmark.LEFT_HIP)
        put(Joint.RIGHT_HIP, PoseLandmark.RIGHT_HIP)
        put(Joint.LEFT_KNEE, PoseLandmark.LEFT_KNEE)
        put(Joint.RIGHT_KNEE, PoseLandmark.RIGHT_KNEE)
        put(Joint.LEFT_ANKLE, PoseLandmark.LEFT_ANKLE)
        put(Joint.RIGHT_ANKLE, PoseLandmark.RIGHT_ANKLE)

        put(Joint.LEFT_HEEL, PoseLandmark.LEFT_HEEL)
        put(Joint.RIGHT_HEEL, PoseLandmark.RIGHT_HEEL)
        put(Joint.LEFT_TOE, PoseLandmark.LEFT_FOOT_INDEX)
        put(Joint.RIGHT_TOE, PoseLandmark.RIGHT_FOOT_INDEX)
        return PoseFrame(points = points, timestampMs = timestampMs)
    }
}

