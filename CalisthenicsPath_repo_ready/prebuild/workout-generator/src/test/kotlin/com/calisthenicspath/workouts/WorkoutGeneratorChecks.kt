package com.calisthenicspath.workouts

import com.calisthenicspath.skills.SkillCategory
import com.calisthenicspath.skills.SkillDefinition
import com.calisthenicspath.skills.SkillDifficulty

/** Lightweight executable checks; can later be moved into the app's JUnit test source set. */
fun main() {
    val skills = listOf(
        SkillDefinition("push_1", "Wall Push-up", SkillCategory.PUSH, 1, SkillDifficulty.BEGINNER, 10, "reps", 10, "None", emptyList(), false),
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
    check(workout.exercises.none { it.skillId == "push_not_auto" })
    check(workout.plannedDurationMinutes <= request.durationMinutes)
    check(workout.exercises.all { it.sets == 2 && it.restSeconds >= 60 })
    check(runCatching { WorkoutGenerator.generate(request.copy(durationMinutes = 5), skills, id = "bad") }.isFailure)
    println("WorkoutGenerator checks passed: ${workout.exercises.size} exercises, ${workout.plannedDurationMinutes} min")
}
