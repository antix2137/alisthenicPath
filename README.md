# Calisthenics Path

**Offline-first Android app for calisthenics skill progression, workout planning, and training history.**

Calisthenics Path organizes training into four skill paths — Push, Pull, Core, and Legs — and helps users track mastery over time.

> **Project status:** active development. The Android MVP and the separate version 0.2 feature prebuild are not yet fully integrated into one release-ready application. No verified APK is currently available.

## Product direction
- Polished minimalist interface: black, dark purple, and neon-violet accents.
- Six main areas: Home, Skills, Workout, Stats, AI Form, and Profile.
- Skill progression with prerequisites, mastery stages, XP, and levels.
- Offline-first data storage with Room.
- Workout generation and session history.
- On-device-first form feedback, with explicit camera/media permissions.

## Skill catalogue target
| Path | Skills |
|---|---:|
| Push | 33 |
| Pull | 33 |
| Core | 30 |
| Legs | 29 |
| **Total** | **125** |

The current prerequisite graph is provisional and requires review before it is treated as a final coaching progression.

## Repository documentation
- [Project specification](PROJECT_SPEC.md)
- [UI design](UI_DESIGN.md)
- [Skill database](SKILLS_DATABASE.md)
- [AI Form Checker](AI_SYSTEM.md)
- [Development roadmap](ROADMAP.md)
- [Current project status](PROJECT_STATUS.md)

## Development principles
1. Preserve existing user progress across app updates and database migrations.
2. Keep core features usable offline.
3. Do not upload raw training video by default.
4. Clearly distinguish implemented features from plans and mockups.
5. Keep version 0.2 focused; **Challenges are deferred** to a later version.

## Current implementation snapshot
The earlier Android MVP contains a Compose-based interface, 32 demonstration exercises, basic workout flow, Room progress storage, and an initial pose-feedback foundation. The separate 0.2 prebuild contains a 125-entry skill catalogue/model and a pure Kotlin workout generator. The prebuild has passed its own catalogue and lightweight Kotlin checks, but it has not yet been merged into the Android app.

See [PROJECT_STATUS.md](PROJECT_STATUS.md) and [ROADMAP.md](ROADMAP.md) for boundaries and next steps.
