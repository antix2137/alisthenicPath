# Calisthenics Path 0.6.2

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

## What changed in 0.6.0

- Verify an available skill with the live camera or a local clip. The checker uses on-device pose estimates and 50 selected motion profiles (11 Push, 12 Pull, 13 Core, 14 Legs). New mastery requires a qualifying result and the prerequisites. Unsupported skills remain visible. Legacy progress and XP are retained.
- Search all 125 entries, filter the catalogue and follow a goal with the map controls. The 3D diagram highlights muscle groups. Selected movement families include simplified animated sketches.
- Choose equipment, plan recovery, save routines, build custom exercise blocks or swap a movement. Rest alerts are best-effort Android alarms. Android can delay or silence them.
- Explore activity history, technique trends, rank rewards and monthly share cards. Profile settings include themes, an AMOLED mode, reduced motion, language and reminder controls. Some text, including exercise names, remains in English.
- The check estimates movement against the chosen profile. Similar grips, left/right sides, equipment contact, depth and muscle activation can be ambiguous. The badge is an app milestone, not a certificate of technique. Do not rely on the checker for injury prevention.

## Requirements

- Android 8.0 (API 26) or newer.
- Android SDK Platform 36.
- JDK 17.
- Gradle 8.11.1 (the CI workflow installs this version).

## Build

Open the repository in Android Studio and allow Gradle sync to complete. The repository currently does not include Gradle wrapper scripts, so from the project root you can run the same tasks used by CI with a local Gradle 8.11.1 installation:

```bash
gradle --no-daemon -PlocalPreview=true testDebugUnitTest assembleDebug
```

The debug APK is generated at:

```
app/build/outputs/apk/debug/app-debug.apk
```

GitHub Actions also builds the debug APK and publishes it as the `CalisthenicsPath-debug-apk` workflow artifact.

Local preview builds have a separate application ID. The signed test workflow uses the existing Android package and verifies the certificate. To update a signed preview, install the signed APK over it. If Android refuses an update, keep the old installation while checking the signing certificate and version code.

## Data

Training works offline. Optional Google sign-in merges skills, results, workout history, XP and achievements with the owner's Firestore save. Files exported in Profile contain those training records and are private. Restore merges by ID. Imported results are marked as legacy. Local preferences, avatar, plans, calendar and detailed analysis diagnostics stay on the device. Videos are not uploaded or added to backups. Deleting the app can remove all local data.

## Version

- Version name 0.6.2
- Version code 10
- Android 8.0 (API 26) and above
