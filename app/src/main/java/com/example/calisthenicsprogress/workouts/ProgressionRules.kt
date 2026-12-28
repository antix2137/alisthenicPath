package com.example.calisthenicsprogress.workouts

import org.json.JSONObject

/** All XP and level calculations live here so the UI cannot invent reward values. */
data class LevelState(
    val level: Int,
    val xpIntoLevel: Int,
    val xpToNextLevel: Int,
    val totalXp: Int
) {
    val progress: Float
        get() = if (xpToNextLevel <= 0) 0f else (xpIntoLevel.toFloat() / xpToNextLevel).coerceIn(0f, 1f)
}

object ProgressionRules {
    fun levelState(totalXp: Int): LevelState {
        var remaining = totalXp.coerceAtLeast(0)
        var level = 1
        var next = AccountLevelRules.xpToNextLevel(level)
        while (remaining >= next) {
            remaining -= next
            level += 1
            next = AccountLevelRules.xpToNextLevel(level)
        }
        return LevelState(level, remaining, next, totalXp.coerceAtLeast(0))
    }

    /** Uses per-skill catalogue thresholds when valid, otherwise the agreed 50/75/100% defaults. */
    fun masteryForResult(
        bestValue: Int,
        targetValue: Int,
        thresholdsJson: String,
        current: Mastery
    ): Mastery {
        if (bestValue <= 0 || targetValue <= 0) return current
        val thresholds = runCatching { JSONObject(thresholdsJson) }.getOrNull()
        val practiced = thresholds?.optDouble("PRACTICED", 0.5)?.toFloat() ?: 0.5f
        val advanced = thresholds?.optDouble("ADVANCED", 0.75)?.toFloat() ?: 0.75f
        val mastered = thresholds?.optDouble("MASTERED", 1.0)?.toFloat() ?: 1f
        val ratio = bestValue.toFloat() / targetValue.toFloat()
        val calculated = when {
            ratio >= mastered -> Mastery.MASTERED
            ratio >= advanced -> Mastery.ADVANCED
            ratio >= practiced -> Mastery.PRACTICED
            else -> Mastery.LEARNING
        }
        return if (calculated.ordinal > current.ordinal) calculated else current
    }

    /** Returns each newly crossed reward milestone in order, never lower milestones twice. */
    fun newlyReachedMilestones(previous: Mastery, current: Mastery): List<Mastery> {
        val rewards = listOf(Mastery.PRACTICED, Mastery.ADVANCED, Mastery.MASTERED)
        return rewards.filter { it.ordinal > previous.ordinal && it.ordinal <= current.ordinal }
    }
}

/** Achievement criteria are based on persisted user records, never placeholder/mock values. */
data class AchievementDefinition(
    val id: String,
    val title: String,
    val description: String,
    val rewardXp: Int
)

object AchievementCatalog {
    val all = listOf(
        AchievementDefinition("first_skill", "First Steps", "Master your first skill.", 25),
        AchievementDefinition("first_workout", "Training Day", "Complete your first workout.", 25),
        AchievementDefinition("all_paths", "All-Rounder", "Master at least one skill in all four paths.", 50),
        AchievementDefinition("ten_skills", "Skill Collector", "Master 10 skills.", 50),
        AchievementDefinition("twenty_five_skills", "Dedicated", "Master 25 skills.", 100),
        AchievementDefinition("hundred_xp", "Getting Started", "Earn 100 total XP.", 25)
    )

    fun eligibleIds(
        masteredByTree: Map<String, Int>,
        masteredCount: Int,
        completedWorkouts: Int,
        totalXp: Int
    ): Set<String> = buildSet {
        if (masteredCount >= 1) add("first_skill")
        if (completedWorkouts >= 1) add("first_workout")
        if (listOf("Push", "Pull", "Core", "Legs").all { (masteredByTree[it] ?: 0) > 0 }) add("all_paths")
        if (masteredCount >= 10) add("ten_skills")
        if (masteredCount >= 25) add("twenty_five_skills")
        if (totalXp >= 100) add("hundred_xp")
    }
}
