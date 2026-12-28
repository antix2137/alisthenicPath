package com.example.calisthenicsprogress.data

import androidx.room.Entity
import androidx.room.ColumnInfo
import androidx.room.PrimaryKey

@Entity(tableName = "exercises")
data class Exercise(
    @PrimaryKey val id: String,
    val name: String,
    val tree: String,
    val orderIndex: Int,
    val targetValue: Int,
    val targetUnit: String,
    val description: String,
    val prerequisiteId: String = "",
    val crossTreeRequirement: String = "",
    @ColumnInfo(defaultValue = "'BEGINNER'") val difficulty: String = "BEGINNER",
    @ColumnInfo(defaultValue = "10") val baseUnlockXp: Int = 10,
    @ColumnInfo(defaultValue = "'None'") val equipment: String = "None",
    @ColumnInfo(defaultValue = "'[]'") val prerequisitesJson: String = "[]",
    @ColumnInfo(defaultValue = "'[]'") val prerequisiteGroupsJson: String = "[]",
    @ColumnInfo(defaultValue = "0") val requiresBothSides: Boolean = false,
    @ColumnInfo(defaultValue = "1") val requiresTechniqueReview: Boolean = true,
    @ColumnInfo(defaultValue = "''") val trainingNote: String = "",
    @ColumnInfo(defaultValue = "'{\"PRACTICED\":0.5,\"ADVANCED\":0.75,\"MASTERED\":1.0}'") val masteryThresholdsJson: String = "{\"PRACTICED\":0.5,\"ADVANCED\":0.75,\"MASTERED\":1.0}",
    @ColumnInfo(defaultValue = "1") val targetIsMasteryBenchmark: Boolean = true,
    @ColumnInfo(defaultValue = "1") val autoWorkoutEligible: Boolean = true,
    @ColumnInfo(defaultValue = "'GENERAL_FORM_AWARENESS'") val reviewLabel: String = "GENERAL_FORM_AWARENESS"
)

@Entity(tableName = "user_progress")
@kotlinx.serialization.Serializable
data class UserProgress(
    @PrimaryKey val exerciseId: String,
    val bestValue: Int = 0,
    val mastered: Boolean = false,
    val updatedAt: Long = System.currentTimeMillis(),
    @ColumnInfo(defaultValue = "'UNLEARNED'") val masteryStage: String = "UNLEARNED",
    @ColumnInfo(defaultValue = "'[]'") val awardedMilestonesJson: String = "[]"
)
