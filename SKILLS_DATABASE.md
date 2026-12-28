# Calisthenics Path — Skills Database

## 1. Catalogue target
Version 0.2 contains 125 planned skill records distributed across four paths:

| Path | Count |
|---|---:|
| PUSH | 33 |
| PULL | 33 |
| CORE | 30 |
| LEGS | 29 |
| **Total** | **125** |

The machine-readable catalogue in the separate 0.2 feature prebuild is the data source of truth. This document describes its structure and rules; it is not a replacement for the JSON/CSV catalogue.

## 2. Record concepts
Catalogue records include fields for:
- Stable skill identifier.
- Path/category and ordering.
- Difficulty.
- Target value and target unit.
- Base unlock XP.
- Required equipment.
- Prerequisite skill identifiers.
- Mastery thresholds.
- Whether both sides must be completed.
- Technique-review status and notes.
- Workout eligibility and review labels.

Keep identifiers stable when names or display text change so stored progress remains attached to the correct skill.

## 3. Mastery states
The current model defines:
1. UNLEARNED
2. LEARNING
3. PRACTICED
4. ADVANCED
5. MASTERED

State transitions must be deterministic and validated. A user must not be granted a higher mastery state solely because a UI animation or local screen state changed.

## 4. XP events in the current prebuild
| Event | XP |
|---|---:|
| Reach PRACTICED | +15 |
| Reach ADVANCED | +25 |
| Reach MASTERED | +50 |
| Complete workout | +20 |
| Set personal record | +10 |
| Complete a full path | +100 |

The current model includes a duplicate milestone reward guard. Android integration must persist event identifiers transactionally so the same event cannot award XP twice after retries, app restarts, or synchronization.

Level thresholds currently start at 100 XP for level 1→2 and increase by 50 XP for each subsequent level.

## 5. Prerequisite graph status
The current catalogue validator confirmed:
- 125 unique skill records.
- Expected path distribution.
- No missing prerequisite references.
- No cycles in the current graph.

**Important:** the current prerequisite structure is explicitly provisional and largely linear. Passing structural validation does not mean the progressions are biomechanically or pedagogically approved. Review and replace it with a sensible branching graph before presenting it as authoritative coaching guidance.

## 6. Validation requirements
Every catalogue update should verify:
- Unique, stable IDs.
- Valid category and difficulty values.
- Valid target and unit combinations.
- Existing prerequisite references.
- No prerequisite cycles.
- Valid mastery thresholds.
- Reasonable equipment requirements.
- Workout eligibility consistency.
- Expected category totals.

## 7. Integration requirements
- Map catalogue models to app/domain models and Room entities without losing stable IDs.
- Keep catalogue loading deterministic and testable.
- Do not store user mastery directly in the static catalogue.
- Store user progress separately and join it to catalogue records.
- Migrate schema without clearing existing progress.

## 8. Source and verification boundary
The 125-entry JSON/CSV catalogue and Kotlin models are currently in the separate 0.2 feature prebuild, not yet integrated into the Android MVP. On 2026-12-28, the catalogue validator passed the structural checks above. This does not constitute expert review of the exercise progressions.
