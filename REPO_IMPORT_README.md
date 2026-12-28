# Repository import and build notes

The integrated Android 0.2 source snapshot is available in the repository-ready archive linked from the project handoff. Its intended layout is the repository root: app/, build.gradle.kts, settings.gradle.kts, gradle.properties, prebuild/, and .github/.

## Build
Open the repository root in Android Studio and run :app:assembleDebug after Gradle sync. CI uses JDK 17 and Gradle 8.11.1 and uploads the debug APK as a workflow artifact.

## Feature status
- The integrated 0.2 snapshot includes the Compose app, Room persistence, skill catalogue, Skill Engine and Workout Generator.
- AI Form Checker is groundwork (pose data/evaluation), not a finished live camera/video inference pipeline.
- CloudSync is a placeholder interface, not a working remote sync service.
- A successful CI build and device testing are still required before calling the APK release-ready.
