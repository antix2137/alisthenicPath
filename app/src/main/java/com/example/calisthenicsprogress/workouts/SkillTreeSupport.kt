package com.example.calisthenicsprogress.workouts

import com.example.calisthenicsprogress.data.Exercise
import com.example.calisthenicsprogress.data.UserProgress
import org.json.JSONArray

fun Exercise.toSkillDefinition(): SkillDefinition {
    val prerequisites = runCatching {
        val json = JSONArray(prerequisitesJson)
        List(json.length()) { index -> json.getString(index) }
    }.getOrDefault(listOfNotNull(prerequisiteId.takeIf { it.isNotBlank() }))
    val groups = runCatching {
        val json = JSONArray(prerequisiteGroupsJson)
        List(json.length()) { groupIndex ->
            val group = json.getJSONArray(groupIndex)
            List(group.length()) { index -> group.getString(index) }
        }
    }.getOrDefault(emptyList())
    val category = runCatching { SkillCategory.valueOf(tree.uppercase()) }.getOrDefault(SkillCategory.CORE)
    val level = runCatching { SkillDifficulty.valueOf(difficulty.uppercase()) }.getOrDefault(SkillDifficulty.BEGINNER)
    return SkillDefinition(
        id = id,
        name = name,
        category = category,
        order = orderIndex,
        difficulty = level,
        target = targetValue,
        targetUnit = targetUnit,
        baseUnlockXp = baseUnlockXp,
        equipment = equipment,
        prerequisites = prerequisites,
        requiresBothSides = requiresBothSides,
        requiresTechniqueReview = requiresTechniqueReview,
        prerequisiteGroups = groups,
        autoWorkoutEligible = autoWorkoutEligible,
        targetIsMasteryBenchmark = targetIsMasteryBenchmark
    )
}

fun UserProgress.toSkillProgress(): SkillProgress = SkillProgress(
    skillId = exerciseId,
    bestResult = bestValue,
    mastery = runCatching { Mastery.valueOf(masteryStage) }.getOrDefault(
        when {
            mastered -> Mastery.MASTERED
            bestValue > 0 -> Mastery.PRACTICED
            else -> Mastery.UNLEARNED
        }
    ),
    awardedMilestones = runCatching {
        val json = JSONArray(awardedMilestonesJson)
        buildSet { for (index in 0 until json.length()) add(Mastery.valueOf(json.getString(index))) }
    }.getOrDefault(emptySet()),
    unlocked = false
)

fun Exercise.prerequisiteGroups(): List<List<String>> = runCatching {
    val json = JSONArray(prerequisiteGroupsJson)
    List(json.length()) { groupIndex ->
        val group = json.getJSONArray(groupIndex)
        List(group.length()) { index -> group.getString(index) }
    }
}.getOrElse {
    val ids = runCatching {
        val json = JSONArray(prerequisitesJson)
        List(json.length()) { index -> json.getString(index) }
    }.getOrDefault(listOfNotNull(prerequisiteId.takeIf { it.isNotBlank() }))
    if (ids.isEmpty()) emptyList() else listOf(ids)
}

fun Exercise.prerequisiteDisplay(allExercises: List<Exercise>): String {
    val groups = runCatching {
        val json = JSONArray(prerequisiteGroupsJson)
        List(json.length()) { groupIndex ->
            val group = json.getJSONArray(groupIndex)
            List(group.length()) { index -> group.getString(index) }
        }
    }.getOrDefault(emptyList())
    if (groups.isEmpty()) return "Starting skill"
    val names = allExercises.associate { it.id to it.name }
    return groups.joinToString(" OR ") { group -> group.joinToString(" + ") { names[it] ?: it } }
}
