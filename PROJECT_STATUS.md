# Calisthenics Path — Project Status

## Project overview
Calisthenics Path is an offline-first Android app for tracking progress through calisthenics skills.

## Product direction
- Visual style: minimalist black and dark purple with neon-purple accents, rounded cards, subtle glow, clear typography, and smooth animations.
- Main areas: Home, Skills Tree, Workout, Stats, AI Form, and Profile.
- Skill paths: Push, Pull, Core, and Legs.
- Version 0.2 scope excludes Challenges; that feature is deferred.

## Skill catalogue
Target catalogue: 125 skills.
- Push: 33
- Pull: 33
- Core: 30
- Legs: 29

## Planned systems
- Skill prerequisites and unlocks
- Mastery progression and XP/levels
- Workout generation, session history, statistics, and records
- Local Room persistence, migrations, and backup
- AI Form Checker for camera/live and recorded-video analysis
- Automated tests, Android build, device testing, and verified APK

## Current implementation boundaries
The existing offline MVP and separate prebuild modules are not yet a fully integrated, release-ready Android app. The AI Form Checker is currently a UI/data/evaluator foundation; real camera and video analysis still requires integration of CameraX and an on-device pose model.

## Important engineering constraints
- Preserve user progress across app updates; Room migrations must not erase existing data.
- Keep the default experience on-device and offline-first.
- Do not upload raw video by default; request permission before camera use or saving clips.
- Treat exercise feedback as training guidance, not medical advice.

## Next milestones
1. Review and finalize the skill prerequisite graph.
2. Integrate the skill engine with Room persistence.
3. Persist XP events safely and prevent duplicate milestone rewards.
4. Integrate workout generation, UI, and session history.
5. Complete Stats and Profile.
6. Add Room migrations and backup.
7. Complete the AI Form Checker pipeline and privacy controls.
8. Add app-level tests, build, and test on devices.
9. Produce and verify a debug APK.

> This document records project direction and known implementation boundaries; it does not claim that the remaining milestones are complete.
