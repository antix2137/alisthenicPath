package com.example.calisthenicsprogress.data

import org.junit.Assert.*
import org.junit.Test

class CloudSaveTest {
    private val first = CloudSave(
        listOf(UserProgress("push", 10, true, 1, "MASTERED", """["MASTERED"]""")),
        listOf(WorkoutSessionEntity("w", "Workout", 1, 2, 10, "push", true)),
        emptyList(),
        listOf(XpEventEntity("skill:push:mastered", 50, "skill", "push", 1)),
        listOf(AchievementUnlockEntity("first", 1, 5))
    )

    @Test fun offlineBranchesConvergeWithoutDuplicateXp() {
        val second = first.copy(
            skills = listOf(UserProgress("push", 5, false, 9, "PRACTICED", """["PRACTICED"]""")),
            sessions = listOf(first.sessions.single().copy(completedFully = false, completedAtEpochMillis = 8)),
            events = listOf(first.events.single().copy(createdAtEpochMillis = 4), XpEventEntity("other", 5, "reward"))
        )
        val combined = first.merge(second)
        assertEquals(second.merge(first), combined)
        assertEquals(combined, combined.merge(second))
        assertEquals(55, combined.totalXp())
        assertEquals(10, combined.skills.single().bestValue)
        assertTrue(combined.skills.single().mastered)
        assertTrue(combined.sessions.single().completedFully)
        assertEquals(1, combined.badges.size)
        assertEquals("""["MASTERED","PRACTICED"]""", combined.skills.single().awardedMilestonesJson)
    }

    @Test fun reinstallRestoresMoreThanUiPage() {
        val empty = CloudSave(emptyList(), emptyList(), emptyList(), emptyList(), emptyList())
        val history = first.copy(results = (1..150).map {
            ExerciseResultEntity("r$it", "push", "Push", "Push", it, 10, it.toLong(), true)
        })
        val restored = empty.merge(CloudSave.unpack(history.pack()))
        assertEquals(150, restored.results.size)
        assertEquals(history.merge(empty), restored)
        assertEquals(restored, CloudSave.unpack(restored.pack()))
    }

    @Test fun malformedCloudDataIsRejected() {
        assertTrue(runCatching { CloudSave.unpack(byteArrayOf(1, 2)) }.isFailure)
        assertTrue(runCatching { first.merge(first.copy(events = listOf(XpEventEntity("x", -1, "bad")))) }.isFailure)
    }
}
