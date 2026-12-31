package com.example.calisthenicsprogress

import com.example.calisthenicsprogress.data.WorkoutSessionEntity
import com.example.calisthenicsprogress.workouts.GeneratedWorkout

/** Activity needs a completed set. Completion XP requires every set of every exercise. */
internal fun GeneratedWorkout.record(
    sets: Map<String, Int>, started: Long, ended: Long
): WorkoutSessionEntity? {
    val trained = exercises.filter { (sets[it.skillId] ?: 0) > 0 }
    if (trained.isEmpty()) return null
    return WorkoutSessionEntity(
        id, title, started, maxOf(ended, started), plannedDurationMinutes,
        trained.joinToString(",") { it.skillId },
        exercises.all { (sets[it.skillId] ?: 0) >= it.sets }
    )
}

internal fun setCountLabel(n: Int, polish: Boolean): String {
    val word = when {
        !polish -> if (n == 1) "set" else "sets"
        n == 1 -> "seria"
        n % 10 in 2..4 && n % 100 !in 12..14 -> "serie"
        else -> "serii"
    }
    return "$n $word"
}
