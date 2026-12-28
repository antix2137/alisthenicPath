# Calisthenics Path 0.2 — development status

Updated: 2026-12-28

## Implemented in source

- Workout generator integrated into the Android app's Workout screen.
- Session generation from selected focus categories, unlocked skills and duration (10–60 min).
- Category-balanced, deterministic selection; only unlocked and `autoWorkoutEligible` BEGINNER / INTERMEDIATE skills are auto-selected.
- Warm-up/cool-down estimates, sets, work labels, rest intervals and countdown timer.
- Local workout session history in Room, including partial sessions.
- Full offline catalogue of 125 skills: PUSH 33, PULL 33, CORE 30, LEGS 29.
- Branching prerequisite groups: alternatives (OR) and combined requirements (AND), including a cross-tree gate.
- Skill unlock engine, prerequisite display and locked / available / mastered states in the Skills screen.
- Catalogue metadata stored in Room: difficulty, equipment, benchmark target, mastery thresholds, both-side flag, technique review, XP unlock value and workout/review flags.
- Legacy 32-item prototype IDs are mapped to stable 0.2 IDs before replacing the old catalogue rows; matching progress is merged and retained.
- Room migrations 2→3→4→5 are included.

## Checks that passed

- Catalogue validation: 125 unique IDs, correct category distribution, no missing prerequisites, no cycles, and all nodes reachable from roots.
- Kotlin Skill Engine executable checks: root unlock, OR alternatives, AND gates and one-time mastery XP guard.
- Kotlin Workout Generator executable checks: duration bounds, category balancing, deterministic selection, advanced/elite exclusion and `autoWorkoutEligible` filtering.
- SQLite migration smoke test: migration SQL chain creates the session table and adds all skill metadata columns while preserving a sample progress row.
- Kotlin source parsing check: no Kotlin parser/syntax diagnostics in the edited app sources; Android/Compose symbols could not be resolved without the SDK/dependencies.

## Not yet verified / still pending

- Full Android Gradle build and physical-device testing. This workspace has no Android SDK, no installed Gradle command, and the supplied project has no Gradle wrapper JAR/scripts.
- APK generation.
- Coach review of the proposed branching progressions and movement-specific mastery benchmarks. The graph is a structured draft, not certified training guidance.
- Persisted XP event ledger / atomic Room award transactions and complete stats, records, profile and settings flows.
- Live camera and recorded-video AI Form Checker. Current screen remains a placeholder; no camera pose model is integrated.

No existing user progress is intentionally reset by the included migrations. The first 0.2 catalogue import maps the previous prototype IDs and retains matching progress. Local app data can still be lost if the app is uninstalled without a backup.
