# Calisthenics Path 0.2 — repository import

This folder is the repository-ready Android project extracted from the integrated 2026-12-28 project archive.

## Layout
- `app/` — Android application source, Room persistence, Compose UI, pose evaluator and embedded skill catalogue.
- `prebuild/skill-engine/` — standalone 125-skill catalogue, validator and Skill Engine source/checks.
- `prebuild/workout-generator/` — standalone workout generator and checks.
- `.github/workflows/android-build.yml` — CI build using Gradle 8.11.1 and JDK 17.

## Build
Open the repository root in Android Studio (a recent version with Android Gradle Plugin 8.9.2 support), allow Gradle sync, then run `:app:assembleDebug`.

GitHub Actions also runs `gradle assembleDebug` on pushes and pull requests. It uploads the debug APK as the `CalisthenicsPath-debug-apk` workflow artifact.

## Important status notes
- This is the integrated 0.2 source snapshot, not a claim that every planned feature is complete.
- AI Form Checker currently contains pose data/evaluation groundwork; it is not yet a complete live camera/video inference pipeline.
- Cloud sync is a placeholder interface, not a working remote sync service.
- Review and run the project build before treating an APK as release-ready.

## One-step import into the existing GitHub repository (Windows)
1. Clone `https://github.com/antix2137/alisthenicPath` with GitHub Desktop (or `git clone`).
2. Extract this archive directly inside the cloned repository folder. Keep the `CalisthenicsPath_repo_ready` folder.
3. Open PowerShell in the repository folder and run:
   `powershell -ExecutionPolicy Bypass -File .\CalisthenicsPath_repo_ready\Apply-To-Repo.ps1`
4. The script checks the Git remote and `main` branch, copies the Android project files, creates a commit and pushes using your existing Git authentication. It does not ask for or handle passwords/tokens.
