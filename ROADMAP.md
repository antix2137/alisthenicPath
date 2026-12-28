# Calisthenics Path — Development Roadmap

This roadmap reflects the agreed version 0.2 scope. **Challenges are deferred** and are not part of this release.

## Stage 1 — Preserve and organize the foundation
- [x] Establish product direction and six-screen UI reference.
- [x] Create the original Android offline MVP.
- [x] Build the separate 125-skill catalogue and Skill Engine prebuild.
- [x] Build the separate Kotlin Workout Generator prebuild.
- [x] Run catalogue structural validation and lightweight Kotlin checks.
- [ ] Bring source archives and prebuild modules into one reproducible repository structure.

## Stage 2 — Finalize progression data
- [ ] Review all 125 entries for sensible, safe progression.
- [ ] Replace provisional linear prerequisites with a reviewed branching graph.
- [ ] Confirm equipment, target units, difficulty, and both-side requirements.
- [ ] Add catalogue regression tests.

## Stage 3 — Integrate Skill Engine and persistence
- [ ] Integrate skill models and catalogue into the Android app.
- [ ] Map domain data to Room entities and repositories.
- [ ] Persist mastery and progress separately from static catalogue data.
- [ ] Persist XP event IDs/transactions to prevent duplicate rewards.
- [ ] Add migration tests that prove existing progress is retained.

## Stage 4 — Workouts and history
- [ ] Connect Workout Generator to Android UI.
- [ ] Support duration, focus paths, unlocked skills, and difficulty preferences.
- [ ] Persist sessions, exercise results, and completion state.
- [ ] Add reliable pause/resume and session recovery behavior.
- [ ] Connect workout completion to XP and statistics.

## Stage 5 — Stats, profile, and visual polish
- [ ] Implement real Week/Month/Year/All Time statistics.
- [ ] Add records, streaks, and path progress from persisted data.
- [ ] Complete profile, preferences, and settings.
- [ ] Match the approved black/dark-purple/neon-violet design.
- [ ] Test accessibility, navigation, empty states, and smaller screens.

## Stage 6 — AI Form Checker
- [ ] Add CameraX permissions and preview.
- [ ] Add an on-device pose model adapter.
- [ ] Add recorded-video selection and frame analysis.
- [ ] Implement temporal smoothing and repetition segmentation.
- [ ] Add confidence thresholds and cautious feedback.
- [ ] Test privacy, lifecycle, performance, and supported exercises on devices.

## Stage 7 — Verification and APK
- [ ] Add app-level unit and integration tests.
- [ ] Run a complete Android Gradle build.
- [ ] Test install, update, persistence, and core flows on a physical Android device.
- [ ] Verify backup/export and restore behavior.
- [ ] Produce and verify a debug APK.
- [ ] Prepare release signing only when the app is ready.

## Verification notes
The 2026-12-28 checks apply only to the separate feature prebuild: 125 unique catalogue entries with valid references/no cycles, successful Kotlin compilation of the Skill Engine and Workout Generator checks, and a lightweight generator check producing 3 exercises / 19 minutes. They do not prove full Android integration, a successful app build, device behavior, or a finished APK.
