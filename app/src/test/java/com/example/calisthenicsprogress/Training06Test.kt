package com.example.calisthenicsprogress

import org.junit.Assert.*
import org.junit.Test
import com.example.calisthenicsprogress.data.*
import com.example.calisthenicsprogress.workouts.*
import java.time.LocalDate

class Training06Test {
    private val today=LocalDate.of(2026,12,30)
    @Test fun plannedRecoveryBridgesDaysWithoutInflatingStreak(){
        val active=setOf(today,today.minusDays(2),today.minusDays(3))
        assertEquals(1,streak(active,emptySet(),today))
        assertEquals(3,streak(active,setOf(today.minusDays(1)),today))
        assertEquals(0,streak(emptySet(),setOf(today.minusDays(1)),today))
        assertEquals(2,streak(active-today,setOf(today.minusDays(1)),today))
    }
    @Test fun equipmentIsNotImplicitlyGranted(){
        val ex=Exercise("pull_001","Hang","Pull",1,15,"seconds","",equipment="Bar")
        assertFalse(matchesGear(ex,emptySet()))
        assertTrue(matchesGear(ex,setOf("Bar")))
        assertTrue(matchesGear(ex.copy(equipment="None"),emptySet()))
    }
    @Test fun goalsFindAvailablePredecessors(){
        val a=Exercise("a","A","Push",1,10,"reps","")
        val b=a.copy(id="b",prerequisiteId="a")
        val c=a.copy(id="c",prerequisiteId="b")
        assertEquals(setOf("a"),targets("c",listOf(a,b,c),setOf("a")))
        assertEquals(setOf("b"),targets("c",listOf(a,b,c),setOf("a","b")))
        assertTrue(targets("a",listOf(a.copy(prerequisiteId="a")),emptySet()).isEmpty())
    }
    @Test fun replayingAPlanStartsANewSession(){
        val block=Block("s","A","LEGS",3,"3 sets",45,5)
        val r=Routine("Test",listOf(block))
        assertNotEquals(r.start().id,r.start().id)
        assertEquals(block,r.start().exercises.first().block())
        assertTrue(WorkoutGenerator.starterWorkLabel("seconds_per_side").contains("sec"))
    }
    @Test fun ranksAreMonotone(){
        assertEquals(ranks,(0..100).map{rankFor(it)}.distinct())
    }
}
