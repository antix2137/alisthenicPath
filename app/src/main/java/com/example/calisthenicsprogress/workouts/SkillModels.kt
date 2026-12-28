package com.example.calisthenicsprogress.workouts

/** Stable catalogue model for Calisthenics Path 0.2. */
data class SkillDefinition(
    val id: String,
    val name: String,
    val category: SkillCategory,
    val order: Int,
    val difficulty: SkillDifficulty,
    val target: Int,
    val targetUnit: String,
    val baseUnlockXp: Int,
    val equipment: String,
    val prerequisites: List<String>,
    val requiresBothSides: Boolean,
    val requiresTechniqueReview: Boolean = true,
    /** Each inner list is an AND group; separate groups are OR alternatives. */
    val prerequisiteGroups: List<List<String>> = emptyList(),
    val autoWorkoutEligible: Boolean = true,
    val targetIsMasteryBenchmark: Boolean = true
)

enum class SkillCategory { PUSH, PULL, CORE, LEGS }
enum class SkillDifficulty { BEGINNER, INTERMEDIATE, ADVANCED, ELITE }
enum class Mastery { UNLEARNED, LEARNING, PRACTICED, ADVANCED, MASTERED }

data class SkillProgress(
    val skillId: String,
    val bestResult: Int = 0,
    val mastery: Mastery = Mastery.UNLEARNED,
    val awardedMilestones: Set<Mastery> = emptySet(),
    val unlocked: Boolean = false
)

object SkillXpRules {
    const val PRACTICED_XP = 15
    const val ADVANCED_XP = 25
    const val MASTERED_XP = 50
    const val WORKOUT_COMPLETION_XP = 20
    const val PERSONAL_RECORD_XP = 10
    const val TREE_COMPLETION_XP = 100

    fun xpForMastery(mastery: Mastery): Int = when (mastery) {
        Mastery.PRACTICED -> PRACTICED_XP
        Mastery.ADVANCED -> ADVANCED_XP
        Mastery.MASTERED -> MASTERED_XP
        else -> 0
    }

    /** Prevents duplicate XP awards when the same milestone is submitted again. */
    fun awardMilestoneOnce(progress: SkillProgress, milestone: Mastery): Pair<SkillProgress, Int> {
        if (milestone !in setOf(Mastery.PRACTICED, Mastery.ADVANCED, Mastery.MASTERED)) return progress to 0
        if (milestone in progress.awardedMilestones) return progress to 0
        val updated = progress.copy(
            mastery = if (milestone.ordinal > progress.mastery.ordinal) milestone else progress.mastery,
            awardedMilestones = progress.awardedMilestones + milestone
        )
        return updated to xpForMastery(milestone)
    }
}

object AccountLevelRules {
    /** XP required to move from current level L to L+1. */
    fun xpToNextLevel(level: Int): Int = (100 + (level.coerceAtLeast(1) - 1) * 50)
}


/** Resolves branching skill paths without forcing users through unrelated linear steps. */
object SkillUnlockEngine {
    fun isUnlocked(skill: SkillDefinition, progress: Map<String, SkillProgress>): Boolean {
        val groups = skill.prerequisiteGroups.ifEmpty {
            if (skill.prerequisites.isEmpty()) emptyList() else listOf(skill.prerequisites)
        }
        if (groups.isEmpty()) return true
        return groups.any { group -> group.all { prerequisiteId -> progress[prerequisiteId]?.mastery == Mastery.MASTERED } }
    }

    fun unlockedSkills(
        catalogue: List<SkillDefinition>,
        progress: Map<String, SkillProgress>
    ): List<SkillDefinition> = catalogue.filter { isUnlocked(it, progress) }

    fun unmetPrerequisiteGroups(
        skill: SkillDefinition,
        progress: Map<String, SkillProgress>
    ): List<List<String>> {
        val groups = skill.prerequisiteGroups.ifEmpty {
            if (skill.prerequisites.isEmpty()) emptyList() else listOf(skill.prerequisites)
        }
        if (groups.isEmpty() || isUnlocked(skill, progress)) return emptyList()
        return groups.map { group -> group.filter { progress[it]?.mastery != Mastery.MASTERED } }
    }
}
