# CALISTHENICS PATH — MASTER PROJECT INDEX

Snapshot: 2026-12-28

## Product decisions

- App: **Calisthenics Path**, offline-first Android calisthenics skill tracker.
- Visual direction: polished minimalist black/dark-purple UI with violet accents.
- Main skill paths: PUSH, PULL, CORE, LEGS.
- Version 0.2 catalogue: **125 skills** — PUSH 33, PULL 33, CORE 30, LEGS 29.
- Challenges are deferred; do not add them to 0.2.
- Preserve progress during updates; do not use destructive Room migrations.

## Current source layout

- `CalisthenicsPath/` — Android app source, containing the integrated skill engine, catalogue loader and workout generator.
- `CalisthenicsPath_0.2_Prebuild/` — standalone pure-Kotlin feature source and executable checks.
- `design/` — approved UI concept images.
- `source_archives/` — original MVP and prebuild ZIP snapshots for provenance/recovery.
- `STATUS.md` — current implementation and verification status.

## Task 4 — workout system

Implemented in source:
- Workout generation from selected categories, unlocked skills and selected duration (10–60 minutes).
- Deterministic category-balanced selection, only eligible BEGINNER / INTERMEDIATE skills auto-selected.
- Warm-up/cool-down estimates, sets, work labels, rest intervals and countdown timer.
- Local Room session history, including partial sessions.
- Workout UI consumes the same skill unlock engine used by the Skills screen.

## Task 2 — skill tree system

Implemented in source:
- Full 125-skill offline catalogue and metadata loader.
- Branching prerequisite graph. A prerequisite group is AND; multiple groups are OR alternatives.
- 19 skills have alternative OR branches; one core skill includes a cross-tree requirement.
- Kotlin `SkillUnlockEngine` resolves unlocked skills, missing prerequisite groups and roots.
- Skills UI shows node status, benchmark target, difficulty, equipment, prerequisite branches, training note and technique-review label.
- Locked skills cannot be logged or manually marked mastered.
- First catalogue import maps previous prototype IDs to stable 0.2 IDs and preserves matching progress.

The branching progression is structurally validated but **not coach-certified**. Advanced skill standards should be reviewed before public release.

## Persistence

- Room database version 5.
- Migrations: 2→3 adds workout history; 3→4 adds skill metadata and prerequisite groups; 4→5 adds mastery thresholds and workout/review flags.
- Catalogue refresh uses stable IDs and does not overwrite the separate `user_progress` table.
- Local-only storage; uninstalling without backup can still remove user data.

## Verification

Passed:
- `skill-engine/tools/validate_catalogue.py`: 125 unique skills, category distribution correct, no missing links or cycles, all nodes reachable from roots.
- Kotlin Skill Engine checks: root unlock, OR alternatives, AND gates and one-time XP milestone guard.
- Kotlin Workout Generator checks: duration validation, category balancing, deterministic selection, advanced/elite exclusion and `autoWorkoutEligible` filtering.
- SQLite migration smoke test and Kotlin source parsing check.

Not verified:
- Full Android Gradle build, emulator/device testing and APK output. The available environment has no Android SDK or Gradle installation, and the supplied source project does not include wrapper scripts/JAR.

## Remaining 0.2 work

1. Review the branching graph and movement benchmarks with a qualified calisthenics coach.
2. Add a persisted XP event ledger and atomic Room transactions for milestone awards.
3. Finish stats, personal records, streaks, profile and settings flows.
4. Complete black/violet UI polish and test accessibility/layout on a real Android device.
5. Integrate live and recorded AI Form Checker with an on-device pose model and privacy permissions.
6. Complete Android build/device testing and produce a verified APK.

No APK is included in this archive.
