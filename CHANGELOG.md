# Changelog

## 0.6.2 · signed test build

- Require at least one set to save a workout. A single completed set counts towards daily activity. Only a fully completed workout earns completion XP.
- Keep a paused break paused when adding 30 seconds. Preserve the running deadline when extending a break.
- Show hold times per side and handle a failed workout save without clearing the session.
- Test all 125 entries, camera profile prerequisites, timing gaps, workout generation and partial sessions.

## 0.6.1 · signed test build

- Pan and pinch the skill tree without measuring every visible skill name again. Links reuse their curves and the map prepares nearby tiles before they enter view.
- Reuse the loaded skill artwork on return visits.

## 0.6.0 · signed test build

- Full Planche launcher, dark launch screen, skill search, optional minimap, goal focus and muscle view.
- AI-only new mastery on 50 movement profiles with per-side checks, local reviews and video overlay. Existing achievements remain.
- New training planner, equipment filters, workout swaps, recovery calendar, reminders and widget.
- Player ranks, avatar, profile settings, activity heatmap, records and shareable monthly summaries.
- Optional Google cloud save and portable training backup. Added Room migration 6 to 7 for local analysis history.
- Skips version 0.5. Social features, watches, Health Connect, 125-profile coverage and measured accuracy are deferred.

## 0.3.0

### Added
- Complete 125-skill catalogue across Push, Pull, Core and Legs.
- Workout generation, session controls and local workout history.
- XP and level progression, achievements and milestone rewards.
- Statistics, progress charts, personal records and XP history.
- Profile progress overview.
- AI Form live pose detection, push-up repetition tracking and recorded-video analysis.

### Improved
- AI Form Live and Recorded Video modes are separated so the camera preview does not obstruct video selection.
- Added front/back camera switching for live analysis.
- Improved camera preview sizing, scrollable feedback and status visibility.
- Clarified recorded-video frame sampling information.

### Verified
- GitHub Actions unit tests and debug APK build passed for the AI Form usability changes.
- Project owner completed device testing of the 0.3 checklist.

### Known limitations
- AI Form is experimental and focused on push-ups; broader exercise support and deeper technique analysis are planned for 0.4.
- Training data is stored locally; backup/export and cloud sync are not included.
