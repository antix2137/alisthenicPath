package com.example.calisthenicsprogress.workouts

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class ProgressionRulesTest {
    @Test
    fun levelThresholdsGrowByFiftyXpPerLevel() {
        assertEquals(LevelState(1, 0, 100, 0), ProgressionRules.levelState(0))
        assertEquals(LevelState(2, 0, 150, 100), ProgressionRules.levelState(100))
        assertEquals(LevelState(2, 149, 150, 249), ProgressionRules.levelState(249))
        assertEquals(LevelState(3, 0, 200, 250), ProgressionRules.levelState(250))
    }

    @Test
    fun masteryMilestonesAreAwardedOnlyWhenCrossed() {
        assertEquals(
            listOf(Mastery.PRACTICED, Mastery.ADVANCED, Mastery.MASTERED),
            ProgressionRules.newlyReachedMilestones(Mastery.UNLEARNED, Mastery.MASTERED)
        )
        assertTrue(
            ProgressionRules.newlyReachedMilestones(Mastery.MASTERED, Mastery.MASTERED).isEmpty()
        )
        assertEquals(
            listOf(Mastery.ADVANCED, Mastery.MASTERED),
            ProgressionRules.newlyReachedMilestones(Mastery.PRACTICED, Mastery.MASTERED)
        )
    }

    @Test
    fun achievementCriteriaUsePersistedMilestones() {
        val earned = AchievementCatalog.eligibleIds(
            masteredByTree = mapOf("Push" to 1, "Pull" to 1, "Core" to 1, "Legs" to 1),
            masteredCount = 10,
            completedWorkouts = 1,
            totalXp = 100
        )
        assertTrue("first_skill" in earned)
        assertTrue("first_workout" in earned)
        assertTrue("all_paths" in earned)
        assertTrue("ten_skills" in earned)
        assertTrue("hundred_xp" in earned)
        assertTrue("twenty_five_skills" !in earned)
    }
}
