package com.example.calisthenicsprogress.data

import androidx.room.ColumnInfo
import androidx.room.Entity
import androidx.room.PrimaryKey

/** A compact, local-only workout history record. No exercise progress is overwritten. */
@Entity(tableName = "workout_sessions")
data class WorkoutSessionEntity(
    @PrimaryKey val id: String,
    val title: String,
    val startedAtEpochMillis: Long,
    val completedAtEpochMillis: Long,
    val plannedDurationMinutes: Int,
    /** Comma-separated stable skill IDs completed during this session. */
    val completedSkillIds: String,
    @ColumnInfo(defaultValue = "0") val completedFully: Boolean = false
)
