# Calisthenics Path 0.3.0

Calisthenics Path is an offline-first Android app for tracking calisthenics skills, planning workouts and reviewing training progress.

## Features

- Four skill paths: PUSH, PULL, CORE and LEGS.
- Offline catalogue of 125 skills: 33 PUSH, 33 PULL, 30 CORE and 29 LEGS.
- Skill prerequisites, difficulty and equipment details, locked / available / mastered states, and local progress tracking.
- Workout generator with sets, work labels, warm-up and cool-down estimates, rest intervals and countdown timer.
- Workout history, including partially completed sessions.
- XP, levels, achievements and progress milestones.
- Stats with progress charts, date filters, personal records and XP history.
- Profile overview with level, achievements and progress across the four paths.
- AI Form Checker with on-device pose detection, live camera mode, front/back camera switching, push-up rep tracking and recorded-video analysis.
- Local Room database for offline persistence.

## AI Form scope in 0.3

AI Form is an experimental feature and currently focuses on push-ups. It is not a universal technique coach and does not support full multi-exercise analysis yet. Broader exercise coverage, deeper technique evaluation and additional device refinement are planned for 0.4.

## Requirements

- Android 8.0 (API 26) or newer.
- Android SDK Platform 36.
- JDK 17.
- Gradle 8.11.1 (the CI workflow installs this version).

## Build

Open the repository in Android Studio and allow Gradle sync to complete. The repository currently does not include Gradle wrapper scripts, so from the project root you can run the same tasks used by CI with a local Gradle 8.11.1 installation:

```bash
gradle --no-daemon testDebugUnitTest assembleDebug
```

The debug APK is generated at:

```
app/build/outputs/apk/debug/app-debug.apk
```

GitHub Actions also builds the debug APK and publishes it as the `CalisthenicsPath-debug-apk` workflow artifact.

## Data and limitations

- Training data is stored locally on the device; there is no cloud sync or account backup in this version.
- Uninstalling the app can remove locally stored progress. Export/restore is not currently available.
- Skill benchmarks and progression relationships are structured guidance, not a substitute for qualified coaching.
- AI Form results are experimental and should be treated as feedback assistance, not medical or professional coaching advice.

## Version

- Version name: 0.3.0
- Version code: 2
- Minimum Android version: 8.0 (API 26)
