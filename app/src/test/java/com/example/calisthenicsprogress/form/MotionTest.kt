package com.example.calisthenicsprogress.form

import org.junit.Assert.*
import org.junit.Test

class MotionTest {
    private fun tracker(id:String)=Motion(Checks.all.getValue(id))
    private fun pt(x:Int,y:Int)=PosePoint(x/100f,y/100f,.95f)
    private fun pose(t:Long,down:Boolean=false)=PoseFrame(mapOf(
        Joint.LEFT_SHOULDER to pt(72,40),Joint.LEFT_HIP to pt(46,40),
        Joint.LEFT_KNEE to pt(30,40),Joint.LEFT_ANKLE to pt(12,40),
        Joint.LEFT_ELBOW to if(down)pt(55,56) else pt(72,56),
        Joint.LEFT_WRIST to pt(72,72)),t)
    @Test fun allFiftyRejectMissingAndDegenerateInput(){
        assertEquals(50,Checks.all.size)
        assertEquals(listOf(11,12,13,14),Checks.all.values.groupingBy{it.tree}.eachCount().values.toList())
        for(check in Checks.all.values){
            val tracker=Motion(check)
            assertFalse(tracker.update(PoseFrame(emptyMap(),0),1f).isUsable)
            assertFalse(tracker.update(PoseFrame(Joint.entries.associateWith{pt(1,1)},100),1f).isUsable)
            assertFalse(tracker.update(PoseFrame(Joint.entries.associateWith{PosePoint(.1f,.2f,.2f)},200),1f).isUsable)
        }
    }
    @Test fun fullCycleAndReset(){
        val m=tracker("push_004")
        assertEquals(0,m.update(pose(0,true),1f).repetitionCount)
        m.update(pose(200),1f)
        m.update(pose(500,true),1f)
        assertEquals(1,m.update(pose(800),1f).repetitionCount)
        m.update(pose(1100,true),1f)
        m.update(PoseFrame(emptyMap(),1200),1f)
        assertEquals(1,m.update(pose(1400),1f).repetitionCount)
    }
    @Test fun bestHoldExcludesVisibilityGaps(){
        val m=tracker("core_001")
        for(i in 0L..5L)m.update(pose(i*300),1f)
        assertEquals(1500L,m.update(pose(5000),1f).holdMs)
        assertEquals(1500L,m.update(pose(5200),1f).holdMs)
    }
    @Test fun squatsAndPressesAreDifferent(){
        val m=tracker("legs_001")
        fun leg(t:Long,down:Boolean):PoseFrame{
            val x=if(down)25 else 50
            return pose(t).copy(points=pose(t).points+mapOf(Joint.LEFT_SHOULDER to pt(x,18),
                Joint.LEFT_HIP to pt(x,if(down)64 else 40),Joint.LEFT_KNEE to pt(50,64),Joint.LEFT_ANKLE to pt(50,91)))
        }
        assertFalse(m.update(pose(10),1f).isUsable)
        m.update(leg(20,false),1f)
        m.update(leg(480,true),1f)
        assertEquals(1,m.update(leg(870,false),1f).repetitionCount)
    }
}
