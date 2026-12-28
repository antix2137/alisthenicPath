package com.example.calisthenicsprogress.workouts

/** Executable regression checks for the pure Kotlin workout engine. */
fun main() {
    val skills = listOf(
        SkillDefinition("push_1", "Wall Push-up", SkillCategory.PUSH, 1, SkillDifficulty.BEGINNER, 10, "reps", 10, "None", emptyList(), false),
        SkillDefinition("push_2", "Incline Push-up", SkillCategory.PUSH, 2, SkillDifficulty.BEGINNER, 8, "reps", 10, "Bench", listOf("push_1"), false),
        SkillDefinition("pull_1", "Scapular Pull", SkillCategory.PULL, 1, SkillDifficulty.BEGINNER, 8, "reps", 10, "Bar", emptyList(), false),
        SkillDefinition("core_1", "Dead Bug", SkillCategory.CORE, 1, SkillDifficulty.BEGINNER, 10, "per_side", 10, "None", emptyList(), true),
        SkillDefinition("legs_1", "Bodyweight Squat", SkillCategory.LEGS, 1, SkillDifficulty.BEGINNER, 12, "reps", 10, "None", emptyList(), false),
        SkillDefinition("push_elite", "Planche", SkillCategory.PUSH, 99, SkillDifficulty.ELITE, 1, "seconds", 30, "Coaching", emptyList(), false),
        SkillDefinition("push_not_auto", "Review-only push", SkillCategory.PUSH, 98, SkillDifficulty.BEGINNER, 1, "reps", 10, "None", emptyList(), false, autoWorkoutEligible = false)
    )
    val request = WorkoutRequest(
        durationMinutes = 20,
        focus = setOf(SkillCategory.PUSH, SkillCategory.PULL, SkillCategory.CORE, SkillCategory.LEGS),
        unlockedSkillIds = skills.map { it.id }.toSet(),
        preferredDifficulty = SkillDifficulty.ELITE
    )
    val workout = WorkoutGenerator.generate(request, skills, id = "test-workout")
    check(workout.exercises.isNotEmpty())
    check(workout.exercises.none { it.skillId == "push_elite" })
    check(workout.exercises.none { it.skillId == "push_not_auto" }) { "Elite skills must never be auto-selected" }
    check(workout.plannedDurationMinutes <= request.durationMinutes)
    check(workout.exercises.all { it.sets == 2 && it.restSeconds >= 60 })
    check(workout.exercises.map { it.category }.distinct().size == workout.exercises.size) { "Generator should balance categories before repeating one" }
    val repeated = WorkoutGenerator.generate(request, skills, id = "test-workout")
    check(workout.exercises.map { it.skillId } == repeated.exercises.map { it.skillId }) { "Same inputs should produce a deterministic exercise selection" }
    check(workout.plannedDurationMinutes == repeated.plannedDurationMinutes)
    check(WorkoutGenerator.generate(request.copy(durationMinutes = 10), skills, id = "short").plannedDurationMinutes <= 10)
    check(runCatching { WorkoutGenerator.generate(request.copy(durationMinutes = 5), skills, id = "bad") }.isFailure)
    check(runCatching { WorkoutGenerator.generate(request.copy(focus = emptySet()), skills, id = "bad-focus") }.isFailure)
    check(runCatching { WorkoutGenerator.generate(request.copy(unlockedSkillIds = emptySet()), skills, id = "none") }.isFailure)
    check(WorkoutGenerator.starterWorkLabel("sec").contains("sec"))
    println("WorkoutGenerator checks passed: ${workout.exercises.size} exercises, ${workout.plannedDurationMinutes} min")
}
