package com.example.calisthenicsprogress.form

import com.example.calisthenicsprogress.data.*
import org.junit.Assert.*
import org.junit.Test

class VerificationTest {
    private val ex=Exercise("core_002","Side Plank","Core",2,20,"seconds_per_side","",requiresBothSides=true)
    private val analysis=FormAnalysis(ex.id,emptyList(),.85f,true,holdMs=30000,left=30,right=0)
    @Test fun bothSidesRequired(){
        assertEquals(0,analysis.measured(ex))
        assertEquals(15,analysis.copy(right=15).measured(ex))
        assertEquals(20,analysis.copy(right=20).measured(ex))
    }
    @Test fun noCrossSkillCredit(){
        val result=analysis.copy(right=30)
        assertEquals(0,result.copy(exercise="core_001").measured(ex))
        assertEquals(0,result.copy(isUsable=false).measured(ex))
        assertEquals(0,result.copy(confidence=Float.NaN).measured(ex))
        assertEquals(0,result.measured(ex.copy(targetUnit="reps")))
        assertEquals(0,result.copy(exercise="push_028").measured(ex.copy(id="push_028")))
    }
    @Test fun oldResultsNeverLabeledVerified(){
        val old=ExerciseResultEntity("old",ex.id,ex.name,ex.tree,20,20,0L,true)
        assertFalse(old.verified())
        assertFalse(old.copy(id="ai06-test",resultValue=19).verified())
        assertTrue(old.copy(id="ai06-test").verified())
    }
}
