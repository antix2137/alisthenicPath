package com.example.calisthenicsprogress

import com.example.calisthenicsprogress.data.*
import com.example.calisthenicsprogress.form.*
import com.example.calisthenicsprogress.workouts.*
import java.io.File
import kotlinx.serialization.json.*
import org.junit.Assert.*
import org.junit.Test

/** Check the asset shipped in the APK, including entries without a camera profile. */
class CatalogueAuditTest {
    private val skills = Json.parseToJsonElement(File("src/main/assets/skill_catalogue_0_2.json").readText())
        .jsonObject.getValue("skills").jsonArray.map { row ->
            val x=row.jsonObject
            fun field(key:String)=x.getValue(key).jsonPrimitive.content
            SkillDefinition(
                id=field("id"), name=field("name"), category=SkillCategory.valueOf(field("category")),
                order=field("order").toInt(), difficulty=SkillDifficulty.valueOf(field("difficulty").uppercase()),
                target=field("target").toInt(), targetUnit=field("target_unit"),
                baseUnlockXp=field("base_unlock_xp").toInt(), equipment=field("equipment"),
                prerequisites=x.getValue("prerequisites").jsonArray.map{it.jsonPrimitive.content},
                requiresBothSides=field("requires_both_sides").toBooleanStrict(),
                prerequisiteGroups=x["prerequisite_groups"]?.jsonArray.orEmpty().map { group ->
                    group.jsonArray.map { it.jsonPrimitive.content }
                },
                autoWorkoutEligible=field("auto_workout_eligible").toBooleanStrict()
            )
        }
    private val ids=skills.map{it.id}.toSet()

    @Test fun allTilesHaveUniqueNamesPicturesAndNonOverlappingSlots() {
        assertEquals(125,skills.size)
        assertEquals(125,ids.size)
        assertEquals(125,skills.map{it.name}.toSet().size)
        assertEquals(125,ids.map{requireNotNull(pictureOrigin(it))}.toSet().size)
        val totals=mapOf("PUSH" to 33,"PULL" to 33,"CORE" to 30,"LEGS" to 29)
        for ((category,n) in totals) {
            val path=skills.filter{it.category.name==category}
            assertEquals((1..n).toList(),path.map{it.order}.sorted())
            val slots=displayLayout(skillLayout(path.associate{it.id to it.prerequisiteGroups.flatten().ifEmpty{it.prerequisites}}))
            assertEquals(n,slots.values.toSet().size)
            val view=MapViewport(360f,420f,1f,slots.values)
            for(slot in slots.values){
                view.focusOn(slot)
                val p=view.project(slot.anchor)
                assertTrue(category,p.x in 0f..360f && p.y in 0f..420f)
            }
        }
    }

    @Test fun everyAlternativeUnlocksAndPartialMasteryCannotOpenTheNextNode(){
        for(s in skills){
            val groups=s.prerequisiteGroups.ifEmpty{listOf(s.prerequisites)}
            val all=groups.flatten().toSet()
            assertTrue(s.id,all.all{it in ids && it!=s.id})
            assertEquals(s.id,all.isEmpty(),SkillUnlockEngine.isUnlocked(s,emptyMap()))
            for(group in groups) {
                val mastered=group.associateWith{SkillProgress(it,mastery=Mastery.MASTERED)}
                assertTrue(s.id,SkillUnlockEngine.isUnlocked(s,mastered))
                for(key in group){
                    val partial=mastered+(key to SkillProgress(key,mastery=Mastery.ADVANCED))
                    val alternative=groups.any{g->g.all{it in group && it!=key}}
                    assertEquals(s.id,alternative,SkillUnlockEngine.isUnlocked(s,partial))
                }
            }
        }
    }

    @Test fun allProfilesAreReachableWithoutManualCredit(){
        for(allowed in listOf(ids,Checks.all.keys)){
            val progress=mutableMapOf<String,SkillProgress>()
            while(progress.size<allowed.size) {
                val next=SkillUnlockEngine.unlockedSkills(skills,progress).filter{it.id in allowed && it.id !in progress}
                assertTrue("Unreachable: "+(allowed-progress.keys),next.isNotEmpty())
                next.forEach{progress[it.id]=SkillProgress(it.id,mastery=Mastery.MASTERED)}
            }
        }
    }

    @Test fun cameraCreditsOnlyMatchingUnitsAndBothSidesWhenRequired(){
        for(s in skills) {
            val e=Exercise(s.id,s.name,s.category.name,s.order,s.target,s.targetUnit,"",requiresBothSides=s.requiresBothSides)
            val n=s.target
            assertTrue(n>0)
            assertEquals(s.id,s.targetUnit.contains("per_"),s.requiresBothSides)
            val result=FormAnalysis(s.id,emptyList(),.97f,true,repetitionCount=n,holdMs=n*1000L,left=n,right=n)
            assertEquals(s.id,if(s.id in Checks.all)n else 0,result.measured(e))
            if(s.requiresBothSides){
                assertEquals(0,result.copy(left=0).measured(e))
                assertEquals(0,result.copy(right=0).measured(e))
            }
            assertEquals(0,result.copy(isUsable=false).measured(e))
        }
    }

    @Test fun generatedWorkoutsRespectAllFocusAndTimeCombinations(){
        val categories=SkillCategory.entries
        val initial=SkillUnlockEngine.unlockedSkills(skills,emptyMap()).map{it.id}.toSet()
        for(mask in 1 until (1 shl categories.size)){
            val focus=categories.filter{mask and (1 shl it.ordinal)!=0}.toSet()
            for(duration in listOf(10,15,20,30,45,60)) for(unlocked in listOf(initial,ids)) {
                val request=WorkoutRequest(duration,focus,unlocked)
                val plan=WorkoutGenerator.generate(request,skills,id="test")
                assertTrue(plan.plannedDurationMinutes<=duration)
                assertEquals(plan.plannedDurationMinutes,plan.warmUpMinutes+plan.coolDownMinutes+plan.exercises.sumOf{it.estimatedMinutes})
                assertTrue(plan.exercises.size in 1..6)
                assertEquals(plan.exercises.size,plan.exercises.distinctBy{it.skillId}.size)
                for(block in plan.exercises){
                    val skill=skills.single{it.id==block.skillId}
                    assertTrue(skill.id in unlocked && skill.category in focus && skill.autoWorkoutEligible)
                    assertTrue(skill.difficulty<=SkillDifficulty.INTERMEDIATE)
                }
            }
        }
    }
}
