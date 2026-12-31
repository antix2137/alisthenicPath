package com.example.calisthenicsprogress.workouts

import java.time.Instant

/** Inputs are deliberately explicit so the Android UI can collect them without coupling this engine to Compose. */
data class WorkoutRequest(
    val durationMinutes: Int = 20,
    val focus: Set<SkillCategory> = SkillCategory.entries.toSet(),
    val unlockedSkillIds: Set<String>,
    val preferredDifficulty: SkillDifficulty = SkillDifficulty.INTERMEDIATE,
    val includePracticedSkills: Boolean = true
)

data class WorkoutExercise(
    val skillId: String,
    val skillName: String,
    val category: SkillCategory,
    val sets: Int,
    val workLabel: String,
    val restSeconds: Int,
    val estimatedMinutes: Int
)

data class GeneratedWorkout(
    val id: String,
    val title: String,
    val plannedDurationMinutes: Int,
    val warmUpMinutes: Int,
    val coolDownMinutes: Int,
    val exercises: List<WorkoutExercise>,
    val createdAt: Instant = Instant.now()
)

data class WorkoutSessionRecord(
    val workoutId: String,
    val startedAt: Instant,
    val completedAt: Instant?,
    val completedExerciseIds: Set<String>,
    val notes: String? = null
)

object WorkoutGenerator {
    private const val WARM_UP_MINUTES = 3
    private const val COOL_DOWN_MINUTES = 2
    private const val DEFAULT_SETS = 2
    private const val DEFAULT_REST_SECONDS = 75

    /**
     * Generates a conservative, editable session from unlocked catalogue entries.
     * Elite skills are never selected automatically. Catalogue mastery targets are not
     * copied into a workout as prescriptions; this engine uses modest starter work ranges.
     */
    fun generate(
        request: WorkoutRequest,
        catalogue: List<SkillDefinition>,
        progress: Map<String, SkillProgress> = emptyMap(),
        id: String
    ): GeneratedWorkout {
        require(id.isNotBlank()) { "Workout id must not be blank" }
        require(request.durationMinutes in 10..60) { "Choose a duration between 10 and 60 minutes" }
        require(request.focus.isNotEmpty()) { "Choose at least one training focus" }

        val availableMinutes = request.durationMinutes - WARM_UP_MINUTES - COOL_DOWN_MINUTES
        require(availableMinutes >= 3) { "Session is too short for the standard warm-up and cool-down" }

        val maxDifficulty = request.preferredDifficulty.ordinal.coerceAtMost(SkillDifficulty.INTERMEDIATE.ordinal)
        val candidates = catalogue.asSequence()
            .filter { it.id in request.unlockedSkillIds }
            .filter { it.autoWorkoutEligible }
            .filter { it.category in request.focus }
            .filter { it.difficulty.ordinal <= maxDifficulty }
            .filter { !it.requiresTechniqueReview || it.difficulty == SkillDifficulty.BEGINNER || it.difficulty == SkillDifficulty.INTERMEDIATE }
            .filter { request.includePracticedSkills || progress[it.id]?.bestResult == null || progress[it.id]?.bestResult == 0 }
            .sortedWith(compareBy<SkillDefinition>({ it.difficulty.ordinal }, { it.order }, { it.name }))
            .toList()

        require(candidates.isNotEmpty()) { "No unlocked beginner/intermediate skills match this workout. Unlock or select another focus." }

        // One movement per selected category before a category gets a second slot.
        val selected = mutableListOf<SkillDefinition>()
        val remaining = candidates.toMutableList()
        val estimatedBudget = availableMinutes
        while (remaining.isNotEmpty()) {
            val next = request.focus
                .sortedBy { it.ordinal }
                .filter { category -> remaining.any { it.category == category } }
                .minWithOrNull(
                    compareBy<SkillCategory> { category -> selected.count { it.category == category } }
                        .thenBy { it.ordinal }
                )
                ?.let { category -> remaining.firstOrNull { it.category == category } }
                ?: remaining.first()
            val cost = estimateExerciseMinutes(next)
            if (selected.sumOf(::estimateExerciseMinutes) + cost > estimatedBudget) break
            selected += next
            remaining.remove(next)
            if (selected.size >= 6) break
        }

        require(selected.isNotEmpty()) { "Not enough time for a complete exercise block" }
        val exercises = selected.map { skill ->
            WorkoutExercise(
                skillId = skill.id,
                skillName = skill.name,
                category = skill.category,
                sets = DEFAULT_SETS,
                workLabel = starterWorkLabel(skill.targetUnit),
                restSeconds = DEFAULT_REST_SECONDS,
                estimatedMinutes = estimateExerciseMinutes(skill)
            )
        }
        val title = when {
            request.focus.size == 1 -> "${request.focus.first().name.lowercase().replaceFirstChar(Char::uppercase)} session"
            request.focus.size == SkillCategory.entries.size -> "Full body session"
            else -> request.focus.sortedBy { it.ordinal }.joinToString(" + ") { it.name.lowercase().replaceFirstChar(Char::uppercase) } + " session"
        }
        return GeneratedWorkout(
            id = id,
            title = title,
            plannedDurationMinutes = WARM_UP_MINUTES + exercises.sumOf { it.estimatedMinutes } + COOL_DOWN_MINUTES,
            warmUpMinutes = WARM_UP_MINUTES,
            coolDownMinutes = COOL_DOWN_MINUTES,
            exercises = exercises
        )
    }

    fun estimateExerciseMinutes(skill: SkillDefinition): Int = when (skill.targetUnit.lowercase()) {
        "seconds_per_side", "seconds_per_leg", "seconds", "second", "sec", "hold_seconds" -> 3
        else -> 4
    }

    fun starterWorkLabel(unit: String): String = when (unit.lowercase()) {
        "seconds_per_side", "seconds_per_leg" -> "2 sets · 10–20 sec per side, comfortable hold"
        "seconds", "second", "sec", "hold_seconds" -> "2 sets · 10–20 sec, comfortable hold"
        "per_leg", "per_side" -> "2 sets · 4–6 controlled reps per side"
        else -> "2 sets · 5–8 comfortable reps"
    }
}
