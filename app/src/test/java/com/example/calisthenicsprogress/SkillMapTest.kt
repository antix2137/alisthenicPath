package com.example.calisthenicsprogress

import org.junit.Assert.*
import org.junit.Test

class SkillMapTest {
    @Test fun all125PicturesAreUniqueAndInBounds() {
        val groups = mapOf("push" to 33, "pull" to 33, "core" to 30, "legs" to 29)
        val offsets = groups.flatMap { (prefix, count) ->
            (1..count).map { checkNotNull(pictureOrigin(prefix + "_" + it.toString().padStart(3,'0'))) }
        }
        assertEquals(125, offsets.toSet().size)
        assertTrue(offsets.all { it.x in 0..1728 && it.y in 0..2304 })
        assertNull(pictureOrigin("legs_030"))
        assertNull(pictureOrigin("push_000"))
    }

    @Test fun parallelBranchesJoinBelowBothParents() {
        val slots = skillLayout(linkedMapOf(
            "end" to listOf("a","b"), "root" to listOf("other_tree"),
            "a" to listOf("root"), "b" to listOf("root")
        ))
        assertEquals(0, slots.getValue("root").row)
        assertEquals(1, slots.getValue("a").row)
        assertEquals(1, slots.getValue("b").row)
        assertNotEquals(slots["a"], slots["b"])
        assertEquals(2, slots.getValue("end").row)
    }
}
