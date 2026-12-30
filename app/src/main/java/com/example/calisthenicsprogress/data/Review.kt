package com.example.calisthenicsprogress.data

import androidx.room.Entity
import androidx.room.PrimaryKey
import com.example.calisthenicsprogress.form.*

/** Local diagnostics. Never store frames or clip URIs in Room or in cloud saves. */
@Entity(tableName="reviews")
data class Review(
    @PrimaryKey val id:String, val skill:String, val time:Long, val valid:Int,
    val rejected:Int, val held:Long, val cue:String, val score:Int, val mode:String
)

internal fun FormAnalysis.measured(ex:Exercise):Int {
    val profile=Checks.all[ex.id] ?: return 0
    if(!isUsable || exercise!=ex.id || confidence !in .60f..1f ||
        profile.hold!=ex.targetUnit.startsWith("second")) return 0
    return when {
        ex.requiresBothSides -> minOf(left,right)
        profile.hold -> (holdMs/1000).toInt()
        else -> repetitionCount
    }.coerceAtLeast(0)
}

internal fun ExerciseResultEntity.verified()=id.startsWith("ai06-") && resultValue>=targetValue && exerciseId in Checks.all
