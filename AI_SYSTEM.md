# Calisthenics Path — AI Form Checker

## 1. Purpose
AI Form Checker is intended to provide basic visual technique feedback during selected calisthenics movements. It is a training-support feature, not a medical tool, injury detector, or guarantee that an exercise is safe.

## 2. Current implementation status
The Android MVP currently contains:
- An AI Form entry point and Live/Recorded mode UI.
- Pose landmark data structures.
- An initial rule-based push-up evaluator that expects pose points from a future model adapter.

It does **not** currently:
- Open the device camera for analysis.
- Import and analyze recorded videos.
- Run a pose-estimation model.
- Count repetitions from live or recorded movement.
- Provide real-time validated form analysis.

The UI must not imply that these capabilities are already working.

## 3. Planned architecture
1. **Permission and capture layer** — CameraX preview and explicit camera permission.
2. **Media input layer** — optional video picker for recorded analysis.
3. **Pose model adapter** — on-device pose estimation, for example MediaPipe Pose Landmarker.
4. **Temporal processing** — smooth landmark noise and handle missing/low-confidence points.
5. **Movement segmentation** — identify phases and repetitions for supported exercises.
6. **Rule evaluation** — evaluate only supported, defined movement cues.
7. **Feedback layer** — show concise observations, confidence, and limitations.

Keep capture, inference, temporal processing, and exercise-specific rules separated so they can be tested independently.

## 4. Confidence and limitations
- Do not show a definitive verdict when landmarks are missing or confidence is low.
- Explain when camera angle, lighting, occlusion, or framing prevents useful analysis.
- Start with a small set of supported exercises and expand only after validation.
- Avoid claims that the system diagnoses injuries or guarantees correct technique.

## 5. Privacy requirements
- On-device processing is the default.
- Do not upload raw video by default.
- Ask for camera permission before camera use.
- Ask separately before saving clips or analysis media.
- Make it clear when recording or analysis is active.
- Provide a straightforward way to stop and exit.
- Avoid retaining video longer than needed for the user-requested feature.

## 6. Testing plan
- Unit-test landmark transformations and exercise rules.
- Test missing landmarks, low confidence, occlusion, and unusual camera framing.
- Validate repetition segmentation across representative clips.
- Test camera lifecycle and permission denial on physical devices.
- Measure responsiveness and battery use on supported devices.
- Review feedback language to ensure it remains cautious and non-medical.

## 7. Integration boundary
The AI Form Checker is a planned subsystem. The current UI and evaluator foundation must not be described as a completed AI camera feature until the capture, pose model, temporal analysis, and device tests are implemented.
