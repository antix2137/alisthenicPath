# Calisthenics Path 0.2 — isolated feature modules

This folder preserves the isolated 0.2 feature prebuild. The corresponding skill engine, catalogue loader and workout generator have now also been integrated into the Android app source in `CalisthenicsPath/`.

## Included

### 1) Skill catalogue + skill models
- `skill-engine/catalogue.json` and `catalogue.csv`: 125 stable skill records with branching prerequisite groups.
- Distribution: PUSH 33, PULL 33, CORE 30, LEGS 29.
- Each record includes category, order, difficulty, benchmark target/unit, equipment note, prerequisite IDs, mastery thresholds, both-side requirement, technique-review flag, workout eligibility and safety/review labels.
- `skill-engine/src/main/kotlin/com/calisthenicspath/skills/SkillModels.kt`: Kotlin models, AND/OR prerequisite resolver, mastery enum, one-time milestone XP award guard, and account-level XP curve helper.
- `skill-engine/tools/validate_catalogue.py`: checks count, unique IDs, category distribution, valid prerequisite references, thresholds, workout eligibility and prerequisite cycles.

**Important:** prerequisite links now form a branching AND/OR scaffold, including one cross-category gate. They are structurally validated but are not a coach-validated progression plan. Movement-specific standards and advanced progressions should be reviewed by a qualified calisthenics coach before release. Mastery targets are catalogue benchmarks, not personalized training prescriptions.

### 2) Workout generator
- `workout-generator/src/main/kotlin/com/calisthenicspath/workouts/WorkoutGenerator.kt`
- Builds an editable session from unlocked catalogue skills and selected focus categories.
- Supports duration (10–60 min), training focus, difficulty preference, warm-up/cool-down estimates, sets, work labels, rest intervals and estimated duration.
- Returns a `GeneratedWorkout` and includes a `WorkoutSessionRecord` model for storing session history.
- Automatically selects only unlocked BEGINNER/INTERMEDIATE entries. ADVANCED/ELITE skills are never auto-selected, even if the request asks for ELITE.
- Does not turn mastery benchmarks into workout prescriptions; the generator uses conservative starter work labels.
- Pure Kotlin, with no Android/Compose dependency. The current Android app source now contains this engine and connects it to the Workout screen and local Room session history.

## XP rules already represented in SkillModels.kt
- PRACTICED +15 XP; ADVANCED +25 XP; MASTERED +50 XP, each milestone only once.
- Workout completion +20 XP; personal record +10 XP; completing a whole tree +100 XP. These event awards must be persisted with unique event IDs in Room transactions before production use.
- Account level threshold: 100 XP for level 1→2, then +50 XP per subsequent level.

## Verification performed

```bash
python skill-engine/tools/validate_catalogue.py
kotlinc skill-engine/src/main/kotlin/com/calisthenicspath/skills/SkillModels.kt \
  workout-generator/src/main/kotlin/com/calisthenicspath/workouts/WorkoutGenerator.kt \
  workout-generator/src/test/kotlin/com/calisthenicspath/workouts/WorkoutGeneratorChecks.kt \
  -include-runtime -d workout-generator/checks.jar
java -jar workout-generator/checks.jar
```

The catalogue validator and Kotlin compile/runtime checks pass in this prebuild. Additional checks cover OR alternatives and multi-parent AND gates. These checks do not replace integration tests in the original Android project or testing on a physical phone.

## Integration plan

1. The engine and 125-skill loader are integrated into the Android app source tree.
2. Room version 5 stores expanded skill metadata and local workout session history, with 2→3→4→5 migrations.
3. The Skills screen uses the AND/OR unlock resolver and the Workout screen consumes the same unlocked-skill set.
4. Pure Kotlin checks and catalogue validation pass; a full Android build and device test remain pending because this workspace has no Android SDK or complete Gradle wrapper.
5. Have a qualified calisthenics coach review the progression links and movement-specific standards before public release.

No APK is included: the original Android Gradle project and its build configuration were not present in this workspace.
