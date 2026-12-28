# Calisthenics Path 0.2 — Android source

An original offline-first Android calisthenics skill tracker. The project is inspired by the general idea of skill-tree fitness apps; it does not contain proprietary Awaken source code, artwork, videos or verified official exercise standards.

## Included in this source snapshot

- Four skill paths: PUSH, PULL, CORE and LEGS.
- Bundled offline catalogue of 125 stable skill IDs: 33 PUSH, 33 PULL, 30 CORE and 29 LEGS.
- Branching prerequisite groups: all prerequisites inside one group are required (AND); separate groups are alternatives (OR).
- Cross-tree prerequisites where a movement reasonably depends on another path.
- Skill detail metadata: difficulty, benchmark target, equipment, mastery thresholds, both-side flag, technique-review label and training note.
- Locked / available / mastered states, progress logging and local persistence.
- Workout generator using unlocked, workout-eligible BEGINNER / INTERMEDIATE skills; advanced and elite skills are not automatically selected.
- Session controls: warm-up/cool-down estimates, sets, work labels, rest intervals and countdown timer.
- Local workout session history, including partial sessions.
- Room migrations 2→3→4→5 and a first-import mapping from the previous 32-skill prototype IDs to stable 0.2 IDs.
- Existing progress is stored separately from catalogue metadata and is not intentionally cleared by the included migrations.

## Build environment

- Android Studio with JDK 17
- Android SDK Platform 35
- Minimum Android version: Android 8.0 (API 26)

Open the `CalisthenicsPath` folder in Android Studio and allow it to configure/sync Gradle. This source snapshot does not include Gradle wrapper scripts or the wrapper JAR, so the build has not been verified in this workspace. No APK is included.

## Verification

Pure Kotlin checks and the Python catalogue validator are in the sibling `CalisthenicsPath_0.2_Prebuild/` folder. They pass for the catalogue, skill unlock engine and workout generator. These checks do not replace a full Android build or physical-device testing.

## Known limitations

- The branching graph and mastery benchmarks are structured draft data, not a coach-certified progression plan. Advanced skills and movement-specific standards need qualified review before public release.
- XP milestone rules exist in the Kotlin model, but a persisted XP event ledger and atomic Room award transactions are still pending.
- Stats, streaks, personal records, profile and settings are not complete.
- AI Form Checker is still a placeholder UI plus an initial rule evaluator; live camera access, video import and a real on-device pose model are not integrated.
- Local data can still be lost if the app is uninstalled without a backup/export.
