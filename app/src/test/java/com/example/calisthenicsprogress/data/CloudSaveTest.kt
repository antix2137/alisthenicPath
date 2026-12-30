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

    @Test fun importingTheSameResultDoesNotDoubleHistoryOrXp(){
        val live=ExerciseResultEntity("ai06-abc","push_001","Wall Push-up","Push",10,10,1L,true)
        val a=first.copy(results=listOf(live))
        val b=first.copy(results=listOf(live.copy(id="import-"+live.id)))
        assertEquals(a.merge(b),b.merge(a))
        assertEquals(listOf(live),a.merge(b).results)
        assertEquals(first.totalXp(),a.merge(b).totalXp())
    }

    @Test fun twoDevicesTrainingOfflineAndRestoringConverge(){
        val a=first.copy(events=first.events+XpEventEntity("workout:a:complete",20,"Workout","a",7))
        val b=first.copy(events=first.events+XpEventEntity("workout:b:complete",20,"Workout","b",9))
        val server=CloudSave.unpack(a.pack()).merge(CloudSave.unpack(b.pack()))
        val restored=CloudSave.unpack(server.pack())
        assertEquals(90,restored.totalXp())
        assertEquals(restored,b.merge(restored))
        assertEquals(restored,a.merge(restored))
    }
}
