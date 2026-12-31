package com.example.calisthenicsprogress

import com.example.calisthenicsprogress.data.CloudSave
import com.example.calisthenicsprogress.workouts.*
import org.junit.Assert.*
import org.junit.Test

class WorkoutSessionTest {
    private val first=WorkoutExercise("push_001","Wall Push-up",SkillCategory.PUSH,2,"2 sets",75,4)
    private val second=first.copy(skillId="core_001",skillName="Basic Plank",category=SkillCategory.CORE)
    private val plan=GeneratedWorkout("plan","Full body",13,3,2,listOf(first,second))

    @Test fun noHistoryWithoutACompletedSet(){
        assertNull(plan.record(emptyMap(),100,200))
        assertNull(plan.record(mapOf(first.skillId to 0,"absent" to 3),100,200))
    }

    @Test fun oneSetSurvivesBackupWithoutCountingAsFullCompletion(){
        val partial=checkNotNull(plan.record(mapOf(first.skillId to 1),100,200))
        assertFalse(partial.completedFully)
        assertEquals(first.skillId,partial.completedSkillIds)
        val data=CloudSave(emptyList(),listOf(partial),emptyList(),emptyList(),emptyList())
        val restored=data.merge(CloudSave.unpack(data.pack()))
        assertEquals(partial,restored.sessions.single())
        assertEquals(0,restored.totalXp())
        assertTrue(restored.skills.isEmpty())
    }

    @Test fun everyBlockMustBeFinishedToGetCompletionCredit(){
        val counts=mapOf(first.skillId to 2,second.skillId to 1)
        val partial=checkNotNull(plan.record(counts,100,200))
        assertFalse(partial.completedFully)
        val finished=checkNotNull(plan.record(counts+(second.skillId to 2),100,300))
        assertTrue(finished.completedFully)
        assertEquals("push_001,core_001",finished.completedSkillIds)
        assertEquals(300L,finished.completedAtEpochMillis)
    }

    @Test fun extendingPausedRestNeverStartsTheClock(){
        val s=SessionState()
        s.rest(75,1000L)
        s.togglePause(11000L)
        s.extendRest(90000L)
        assertEquals(95,s.paused)
        assertEquals(95,s.left(190000L))
        s.togglePause(190000L)
        assertEquals(0,s.paused)
        assertEquals(94,s.left(191000L))
        assertEquals(0,s.left(285000L))
    }

    @Test fun extendingRunningRestPreservesSubsecondDeadlineAndSkipClearsPause(){
        val s=SessionState()
        s.rest(60,0)
        s.extendRest(4500)
        assertEquals(90000L,s.until)
        assertEquals(86,s.left(4500))
        s.togglePause(5000)
        s.rest(0,6000)
        assertEquals(0,s.left(6000))
        assertEquals(0,s.paused)
    }

    @Test fun unilateralHoldsShowTheUnitAndSide(){
        for(unit in listOf("seconds_per_side","seconds_per_leg")){
            val label=WorkoutGenerator.starterWorkLabel(unit)
            assertTrue("sec" in label && "per side" in label)
        }
        assertFalse("per side" in WorkoutGenerator.starterWorkLabel("seconds"))
    }

    @Test fun summaryLabelsIncludeTheActualNumberOfSets(){
        assertEquals("1 set",setCountLabel(1,false))
        assertEquals("2 sets",setCountLabel(2,false))
        assertEquals("1 seria",setCountLabel(1,true))
        assertEquals("3 serie",setCountLabel(3,true))
        assertEquals("12 serii",setCountLabel(12,true))
        assertEquals("22 serie",setCountLabel(22,true))
    }
}
