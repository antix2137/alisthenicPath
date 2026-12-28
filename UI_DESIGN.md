# Calisthenics Path — UI Design

## 1. Visual direction
The approved direction is minimalist, polished, and high-contrast:
- Base: near-black and charcoal surfaces.
- Primary accent: deep purple through neon violet.
- Text: white for primary information; muted gray for secondary labels.
- Components: rounded cards, restrained glow, subtle gradients, clean sans-serif typography.
- Motion: short, purposeful transitions; avoid distracting continuous effects.

The six-screen concept image in the project archive is the primary visual reference. It is a concept, not a screenshot of completed functionality.

## 2. Navigation
Use a consistent bottom navigation with five destinations:
- Home
- Skills
- Stats
- AI Form
- Profile

Workout is a focused task flow opened from Home or a generated session, rather than a sixth bottom-navigation destination.

## 3. Screen specifications

### Home
- Greeting and compact profile/level indicator.
- Main progress card with XP progress.
- Weekly activity visualization.
- Prominent Start Workout action.
- Four category cards for Push, Pull, Core, and Legs.
- Do not display sample mockup statistics as actual user records.

### Skills
- Four path tabs.
- Connected skill nodes with clear available, completed, and locked states.
- Show mastery and prerequisite information without relying on color alone.
- Selecting a node opens a detail panel with target, requirements, and progress.

### Workout
- Exercise title and concise target.
- Set/repetition or hold-duration progress.
- Rest timer with pause/skip controls.
- Clear finish-set and finish-session actions.
- Confirm before discarding an active session.

### Stats
- Time filters: Week, Month, Year, All Time.
- Training-time and workout summaries.
- Records, streaks, and path-level progress.
- Empty states for users with no recorded sessions.

### AI Form
- Clearly distinguish Live and Recorded modes.
- Show camera/analysis status and confidence.
- Feedback cards should be short, actionable, and non-medical.
- Provide permission explanations and a clear way to stop analysis.

### Profile
- User level and progress.
- Achievements.
- Training preferences and settings.
- About and support entries.

## 4. Interaction rules
- Keep primary actions visually obvious.
- Use consistent spacing, card radii, icon style, and button hierarchy.
- Provide loading, empty, error, and permission-denied states.
- Never communicate a locked state through color alone.
- Respect Android back navigation and system font scaling.

## 5. Design accuracy
The reference mockup includes illustrative values, sample profile content, and visual AI feedback. These are placeholders. Real statistics must come from persisted records, and AI feedback must only appear when an actual analysis result is available.
