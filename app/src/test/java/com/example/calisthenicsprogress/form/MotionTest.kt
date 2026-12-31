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
    // Synthetic joint tracks test thresholds and state transitions, not real-world accuracy.
    private fun sample(c:Check,t:Long,mid:Boolean):PoseFrame{
        var s=pt(65,40);var h=pt(42,40);var k=pt(26,40);var a=pt(9,40)
        var e=pt(65,55);var w=pt(65,70)
        val m=c.move
        when(m){
            Move.PRESS,Move.PIKE,Move.NEGATIVE->{
                if(mid)e=pt(48,55)
                when(c.id){
                    "push_001"->{h=pt(65,61);k=pt(65,73);a=pt(65,90);w=pt(95,40);e=pt(80,if(mid)56 else 40)}
                    "push_002"->{h=pt(42,48);k=pt(26,55);a=pt(9,62)}
                    "push_008"->a=pt(9,29)
                    "push_009"->h=pt(42,17)
                }
            }
            Move.TAP->if(mid)w=pt(76,40)
            Move.HANG,Move.PULL,Move.SCAPULA,Move.LOWER,Move.ROW,Move.KNEE_UP,Move.LEG_UP,Move.L_HANG->{
                if(m!=Move.ROW){h=pt(65,62);k=pt(65,77);a=pt(65,93)}
                w=pt(65,10);e=pt(65,25)
                if(mid && m==Move.SCAPULA)w=pt(65,15)
                if((mid && m in listOf(Move.PULL,Move.ROW)) || (!mid && m==Move.LOWER))e=pt(46,25)
                if(m==Move.L_HANG || (mid && m in listOf(Move.LEG_UP,Move.KNEE_UP))){
                    k=pt(45,62);a=if(m==Move.KNEE_UP)pt(45,80) else pt(25,62)
                }
            }
            Move.HOLLOW->{e=pt(75,35);w=pt(85,30);k=pt(28,33);a=pt(14,26)}
            Move.PLANK->Unit
            Move.TUCK,Move.V_TUCK->{h=pt(65,62);k=pt(47,60);a=pt(47,72)}
            Move.LEG_RAISE,Move.CRUNCH,Move.CLIMBER->if(mid){k=pt(56,24);a=pt(70,8)}
            Move.BIRD,Move.DEAD_BUG->if(!mid){k=pt(42,57);a=pt(25,58)}
            Move.BRIDGE->{k=pt(23,if(mid)40 else 22);a=pt(14,60)}
            else->{
                val seated=if(m==Move.STEP)!mid else m==Move.SIT || (mid && m!=Move.CALF)
                s=pt(40,20);h=pt(40,if(seated)55 else 40)
                k=pt(if(seated)63 else 40,55);a=pt(if(seated)63 else 40,85)
            }
        }
        val points=mutableMapOf(Joint.LEFT_SHOULDER to s,Joint.LEFT_ELBOW to e,Joint.LEFT_WRIST to w,Joint.LEFT_HIP to h,
            Joint.LEFT_KNEE to k,Joint.LEFT_ANKLE to a, Joint.LEFT_HEEL to pt(40,if(mid)80 else 90),Joint.LEFT_TOE to pt(52,90))
        if(m in listOf(Move.TAP,Move.BIRD,Move.DEAD_BUG,Move.CLIMBER,Move.LUNGE,Move.SINGLE,Move.BRIDGE,Move.CALF) || c.front){
            points.putAll(mapOf(Joint.RIGHT_SHOULDER to pt(76,40),Joint.RIGHT_HIP to pt(56,40),
                Joint.RIGHT_ELBOW to pt(76,57),Joint.RIGHT_WRIST to pt(76,70),
                Joint.RIGHT_KNEE to pt(56,53),Joint.RIGHT_ANKLE to pt(37,52)))
            if(m==Move.CLIMBER || m==Move.LUNGE){points[Joint.RIGHT_KNEE]=pt(37,40);points[Joint.RIGHT_ANKLE]=pt(18,40)}
        }
        // Wrist spacing is defined relative to shoulder width.
        when(c.id){
            "push_005" -> points[Joint.RIGHT_WRIST]=pt(86,70)
            "push_006","push_007" -> points[Joint.RIGHT_WRIST]=pt(69,70)
            "pull_008" -> points[Joint.RIGHT_WRIST]=pt(70,10)
            "core_003","core_006" -> if(mid)points[Joint.RIGHT_WRIST]=pt(96,40)
            "core_008" -> if(mid)points[Joint.LEFT_ANKLE]=pt(40,12)
            "legs_013" -> {points[Joint.RIGHT_KNEE]=pt(39,51);points[Joint.RIGHT_ANKLE]=pt(22,62)}
        }
        return PoseFrame(points,t)
    }
    @Test fun allProfilesTrackAMatchingCycle(){
        val failures=mutableListOf<String>()
        for(c in Checks.all.values){
            val tracker=Motion(c)
            var result=tracker.update(sample(c,0,false),1f)
            assertTrue(c.id,result.isUsable)
            for(i in 1..6){
                result=tracker.update(sample(c,i*(if(c.move in listOf(Move.NEGATIVE,Move.LOWER))600L else 250L),i in 2..4),1f)
                assertTrue(c.id,result.isUsable)
            }
            if(c.hold){if(result.holdMs!=1500L) failures+=c.id}
            else if(result.repetitionCount!=1) failures+=c.id
        }
        println("Cycle failures $failures")
        assertTrue(failures.toString(),failures.isEmpty())
    }

    @Test fun narrowHandsCannotCountAsWide(){
        val m=tracker("push_005")
        val narrow=Checks.all.getValue("push_007")
        m.update(sample(narrow,0,false),1f)
        m.update(sample(narrow,450,true),1f)
        val r=m.update(sample(narrow,900,false),1f)
        assertEquals(0,r.repetitionCount)
        assertEquals(1,r.rejected)
    }
    @Test fun shortNegativeDoesNotCount(){
        val c=Checks.all.getValue("push_011")
        val m=Motion(c)
        m.update(sample(c,100,false),1f)
        assertEquals(0,m.update(sample(c,310,true),1f).repetitionCount)
    }
    @Test fun invalidAlignmentMidCycleRejectsTheRep(){
        val m=tracker("push_004")
        m.update(pose(100),1f)
        m.update(pose(400,true).copy(points=pose(400,true).points+(Joint.LEFT_HIP to pt(48,68))),1f)
        assertEquals(0,m.update(pose(800),1f).repetitionCount)
    }

    @Test fun noProfileCombinesDisconnectedFramesIntoCredit() {
        for (c in Checks.all.values) {
            for (step in listOf(0L, 1200L)) {
                val m=Motion(c)
                for(i in 0..6){
                    val result=m.update(sample(c,step*i,i in 2..4),1f)
                    assertEquals(c.id,0,result.repetitionCount)
                    assertEquals(c.id,0L,result.holdMs)
                    assertEquals(c.id,0L,result.totalHoldMs)
                }
            }
        }
    }

    @Test fun invalidScaleAndOffScreenJointsNeverStartTracking(){
        for(c in Checks.all.values) {
            val m=Motion(c)
            val frame=sample(c,100,false)
            for(aspect in listOf(Float.NaN,0f,-1f,Float.POSITIVE_INFINITY)){
                assertFalse(c.id,m.update(frame,aspect).isUsable)
            }
            val outside=frame.copy(points=frame.points.mapValues{it.value.copy(y=1.1f)},timestampMs=500L)
            assertFalse(c.id,m.update(outside,1f).isUsable)
        }
    }
}
