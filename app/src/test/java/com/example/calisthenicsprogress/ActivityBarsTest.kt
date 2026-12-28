package com.example.calisthenicsprogress

import com.example.calisthenicsprogress.data.WorkoutSessionEntity
import java.time.LocalDate
import java.time.ZoneId
import org.junit.Assert.assertEquals
import org.junit.Test

class ActivityBarsTest {
    private val today=LocalDate.of(2026,1,2)
    private fun session(days:Long,seconds:Long):WorkoutSessionEntity {
        val end=today.minusDays(days).atTime(12,0).atZone(ZoneId.systemDefault()).toInstant().toEpochMilli()
        return WorkoutSessionEntity(days.toString(),"Test",end-seconds*1000,end,30,"",false)
    }
    @Test fun rollingWeekIncludesPartialSessionsAndDropsOlderDays(){
        val series=activityBars(listOf(session(0,34),session(0,20),session(6,61),session(7,50)),"Week",today)
        assertEquals(7,series.size)
        assertEquals(61L,series.first().seconds)
        assertEquals(54L,series.last().seconds)
        assertEquals("54 s",timeLabel(series.last().seconds))
    }
    @Test fun monthAndYearUseCalendarBoundaries(){
        val data=listOf(session(0,20),session(2,30),session(29,40),session(30,50))
        assertEquals(90L,activityBars(data,"Month",today).sumOf{it.seconds})
        assertEquals(120L,activityBars(data,"Year",today)[10].seconds)
        assertEquals(20L,activityBars(data,"Year",today).last().seconds)
        assertEquals(2,activityBars(data,"All",today).size)
    }
    @Test fun emptyAndInvalidSessionsNeverShowInventedTime(){
        assertEquals(0L,activityBars(emptyList(),"All",today).sumOf{it.seconds})
        assertEquals(0L,activityBars(listOf(session(0,-1)),"Week",today).sumOf{it.seconds})
    }
}
