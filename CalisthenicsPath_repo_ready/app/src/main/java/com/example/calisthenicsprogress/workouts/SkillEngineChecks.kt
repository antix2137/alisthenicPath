package com.example.calisthenicsprogress.workouts

/** Regression checks for AND/OR prerequisite groups and one-time XP milestones. */
fun main() {
    val rootA = SkillDefinition("a", "Root A", SkillCategory.PUSH, 1, SkillDifficulty.BEGINNER, 5, "reps", 10, "None", emptyList(), false)
    val rootB = SkillDefinition("b", "Root B", SkillCategory.PULL, 1, SkillDifficulty.BEGINNER, 5, "reps", 10, "Bar", emptyList(), false)
    val branch = SkillDefinition(
        "c", "Branch", SkillCategory.CORE, 1, SkillDifficulty.INTERMEDIATE, 5, "reps", 15, "None",
        listOf("a", "b"), false, prerequisiteGroups = listOf(listOf("a"), listOf("b"))
    )
    val combo = SkillDefinition(
        "d", "Combined", SkillCategory.LEGS, 1, SkillDifficulty.ADVANCED, 5, "reps", 20, "None",
        listOf("a", "b"), false, prerequisiteGroups = listOf(listOf("a", "b"))
    )
    check(SkillUnlockEngine.isUnlocked(rootA, emptyMap()))
    check(SkillUnlockEngine.isUnlocked(rootB, emptyMap()))
    check(SkillUnlockEngine.isUnlocked(branch, mapOf("a" to SkillProgress("a", mastery = Mastery.MASTERED))))
    check(SkillUnlockEngine.isUnlocked(branch, mapOf("b" to SkillProgress("b", mastery = Mastery.MASTERED))))
    check(!SkillUnlockEngine.isUnlocked(combo, mapOf("a" to SkillProgress("a", mastery = Mastery.MASTERED))))
    check(SkillUnlockEngine.isUnlocked(combo, mapOf(
        "a" to SkillProgress("a", mastery = Mastery.MASTERED),
        "b" to SkillProgress("b", mastery = Mastery.MASTERED)
    )))
    val initial = SkillProgress("a")
    val first = SkillXpRules.awardMilestoneOnce(initial, Mastery.PRACTICED)
    val second = SkillXpRules.awardMilestoneOnce(first.first, Mastery.PRACTICED)
    check(first.second == 15 && second.second == 0)
    println("SkillEngine checks passed: root, OR branch, AND gate, one-time XP")
}
