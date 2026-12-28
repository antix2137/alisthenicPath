# Calisthenics Path — Project Specification

## 1. Purpose
Calisthenics Path is an original Android application for tracking calisthenics skill development. It combines a structured skill tree, mastery progression, workout planning, training history, and form-feedback tools in an offline-first experience.

The product is inspired by the general concept of skill-tree fitness applications. It must use its own implementation, content, and visual assets.

## 2. Target platform and architecture
- Platform: Android.
- UI: Jetpack Compose in the existing MVP.
- Persistence: Room database with DAO/repository boundaries.
- Core behavior: offline-first; network access must not be required for ordinary progress tracking.
- Feature modules: skill engine and workout generator should remain testable independently of Android UI where practical.

## 3. Main navigation and screens
1. **Home** — level/progress overview, weekly activity, start-workout action, and four skill-path shortcuts.
2. **Skills** — Push, Pull, Core, and Legs trees with prerequisites, locked states, and mastery progress.
3. **Workout** — generated or selected session, exercise targets, sets, rest, pause/skip, and completion.
4. **Stats** — activity filters, training summaries, records, streaks, and path-level progress.
5. **AI Form** — live-camera or recorded-video analysis when the full analysis pipeline is implemented.
6. **Profile** — user progress, achievements, preferences, settings, app information, and support.

Mockup values are illustrative only; they must never be treated as real user data.

## 4. Skill progression
- Four paths: PUSH, PULL, CORE, LEGS.
- Version 0.2 catalogue target: 125 entries (33 / 33 / 30 / 29).
- Mastery stages: UNLEARNED, LEARNING, PRACTICED, ADVANCED, MASTERED.
- Skills may have prerequisites and unlock conditions.
- Progress must be based on explicit user records and defined validation rules.
- The current prerequisite links are a provisional scaffold, not a coach-reviewed final progression graph.

## 5. XP and levels
Current prebuild reward values:
- PRACTICED milestone: +15 XP
- ADVANCED milestone: +25 XP
- MASTERED milestone: +50 XP
- Workout completion: +20 XP
- Personal record: +10 XP
- Completing a full path: +100 XP

The prebuild level helper uses 100 XP for level 1→2, then increases the next threshold by 50 XP per subsequent level. These values should be centralized and covered by tests. Persisted event IDs/transactions must prevent duplicate rewards after retries or restarts.

## 6. Workout generation
The separate Kotlin prebuild accepts:
- Duration from 10 to 60 minutes.
- One or more focus paths.
- Unlocked skill IDs.
- Difficulty preference.
- Whether practiced skills may be included.

It builds an editable session with warm-up/cool-down estimates, work targets, sets, rest, and estimated duration. Automatic selection is currently capped at INTERMEDIATE. The generator is not yet wired to Android UI or Room.

## 7. Data and persistence requirements
- Store progress locally using Room.
- Use explicit schema migrations.
- Never solve a schema change by clearing the user's database.
- Persist completed workouts, exercise results, mastery changes, and XP events.
- Provide a considered backup/export/restore path.
- Explain that uninstalling the app can remove local-only data if no backup exists.

## 8. Safety, privacy, and accessibility
- Form feedback is coaching guidance, not medical advice or a guarantee of safe technique.
- Ask permission before camera access and before saving media.
- On-device processing is the default privacy direction; raw video must not be uploaded by default.
- Communicate low-confidence or unavailable analysis clearly.
- Provide readable contrast, scalable text, and accessible control labels.

## 9. Version scope
Version 0.2 includes the 125-skill catalogue, skill engine, workout generator, persistence integration, statistics/profile work, and the agreed UI and AI foundations. **Challenges are explicitly deferred** and must not be added to the 0.2 scope.

## 10. Definition of done
A release candidate requires an integrated Android project, passing automated tests, successful Gradle build, device testing, verified persistence/migrations, and a generated APK whose installation and core flows have been checked.
