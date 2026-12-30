package com.example.calisthenicsprogress

import androidx.compose.ui.geometry.Offset
import org.junit.Assert.*
import org.junit.Test

class MapViewportTest {
    private val slots = listOf(MapSlot(-4f,0),MapSlot(0f,5),MapSlot(4f,12))
    private fun view()=MapViewport(386f,560f,1f,slots)
    private fun checkPoint(expected:Offset,actual:Offset) {
        assertEquals(expected.x,actual.x,.01f)
        assertEquals(expected.y,actual.y,.01f)
    }

    @Test fun zoomFollowsTheFingersAndPanAtEveryScale(){
        val v=view()
        val p=Offset(130f,225f)
        val point=Offset(-63f,225f)
        v.move(p,Offset(8f,-12f),1.4f)
        checkPoint(p+Offset(8f,-12f),v.project(point))
        v.move(p,Offset(15f,-22f),1f)
        checkPoint(p+Offset(23f,-34f),v.project(point))
    }

    @Test fun distantRowsAreSkippedAndTargetsReturnAfterPanning(){
        val v=view()
        assertFalse(v.nearby(slots.last().anchor))
        v.focusOn(slots[1])
        checkPoint(Offset(193f,280f),v.project(slots[1].anchor))
        v.focusOn(slots.last())
        assertTrue(v.nearby(slots.last().anchor))
        assertFalse(v.nearby(slots.first().anchor))
        v.focusOn(null)
        assertEquals(Offset.Zero,v.offset)
    }

    @Test fun limitsClampOverscrollAndDoNotDrift(){
        val v=view()
        v.move(Offset.Zero,Offset(5000f,5000f),30f)
        assertEquals(1.65f,v.zoom,0f)
        val first=v.project(slots.first().anchor)
        assertTrue(first.x>=54*v.step && first.y>=54*v.step)
        v.move(Offset.Zero,Offset(-5000f,-5000f),.01f)
        assertEquals(.45f,v.zoom,0f)
        val last=v.project(slots.last().anchor)
        assertTrue(last.y+68*v.step<=v.height && last.x+54*v.step<=v.width)
        val before=v.offset
        v.move(Offset.Zero,Offset.Unspecified,Float.NaN)
        assertEquals(before,v.offset)
    }

    @Test fun neighbouringButtonsRemainVisibleAtBothZoomLimits(){
        for(density in listOf(1f,2.75f,4f)){
            val v=MapViewport(380*density,450*density,density,slots)
            for(scale in listOf(.25f,8f)){
                v.move(Offset.Zero,Offset.Zero,scale)
                for(slot in slots) {
                    v.focusOn(slot)
                    v.move(v.project(slot.anchor),Offset.Zero,scale)
                    assertTrue(v.nearby(slot.anchor))
                }
            }
        }
    }

    @Test fun graphFitsSmallWorldAndEmptyPathsWithoutInvalidOffsets(){
        val v=MapViewport(800f,660f,1f,emptyList())
        v.move(Offset(10f,40f),Offset(999f,-999f),.1f)
        checkPoint(Offset.Zero,v.offset)
        assertEquals(0,v.last)
        assertTrue(v.nearby(MapSlot(0f,0).anchor))
    }
}
