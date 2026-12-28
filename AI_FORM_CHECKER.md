# AI Form Checker — implementation plan

## Chosen modes
- Live guidance while a camera stream is running.
- Recorded-video review after a set.

## Privacy-first design
- Pose landmarks should be extracted on-device.
- Raw video should not be uploaded by default.
- Save only user-approved summaries (exercise, timestamp, cues, confidence) in the local database.
- Ask permission before camera access or saving a clip.

## Current code in this milestone
`form/PoseFormEvaluator.kt` defines pose landmark data structures and an initial push-up cue evaluator. It accepts pose points from a future model adapter and returns cautious, explainable feedback. It does not yet open the camera, decode video, count repetitions, or run a pose-estimation model.

## Next implementation steps
1. Add CameraX preview and camera permission flow for live mode.
2. Integrate an on-device pose landmark model (for example, MediaPipe Pose Landmarker) and map its output to `PoseFrame`.
3. Add a video picker and frame-by-frame analysis for recorded mode.
4. Add exercise-specific rule sets, smoothing across multiple frames, rep segmentation, and confidence thresholds.
5. Test across camera angles, lighting, clothing, mobility differences, and device performance.
6. Clearly label uncertain results; never present the score as medical advice or a guarantee of safe technique.

## Limitations
A 2D camera view cannot reliably assess every movement or joint position. Some exercises require a different camera angle or cannot be evaluated accurately from one view. Feedback should be treated as coaching hints, not a definitive judgment.
