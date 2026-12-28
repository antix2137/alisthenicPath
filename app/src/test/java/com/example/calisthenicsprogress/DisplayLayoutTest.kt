package com.example.calisthenicsprogress

import org.junit.Assert.*
import org.junit.Test

class DisplayLayoutTest {
    @Test fun chainsWrapBeforeTheFirstForkWithoutLosingSkills(){
        for(length in 1..8){
            val parents=(0 until length).associate { it.toString() to if(it==0) emptyList() else listOf((it-1).toString()) }+
                mapOf("a" to listOf((length-1).toString()),"b" to listOf((length-1).toString()))
            val slots=displayLayout(skillLayout(parents))
            assertEquals(parents.keys,slots.keys)
            assertEquals(parents.size,slots.values.toSet().size)
            assertEquals(if(length<3)length else (length+2)/3,slots.getValue("a").row)
            assertEquals(slots.getValue("a").row,slots.getValue("b").row)
            parents.forEach{(id,ps)->ps.forEach{p->assertTrue(slots.getValue(p).row<=slots.getValue(id).row)}}
        }
    }
}
