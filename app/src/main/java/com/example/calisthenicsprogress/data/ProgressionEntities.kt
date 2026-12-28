package com.example.calisthenicsprogress.data

import androidx.room.Entity
import androidx.room.PrimaryKey

/** Single local player account. The row with id="default" is created on first launch. */
@Entity(tableName = "account_progress")
@kotlinx.serialization.Serializable
data class AccountProgressEntity(
    @PrimaryKey val id: String = "default",
    val totalXp: Int = 0,
    val level: Int = 1,
    val displayName: String = "Athlete",
    val createdAtEpochMillis: Long = System.currentTimeMillis(),
    val updatedAtEpochMillis: Long = System.currentTimeMillis()
)

/** The stable event key is the primary key, making reward retries idempotent. */
@Entity(tableName = "xp_events")
@kotlinx.serialization.Serializable
data class XpEventEntity(
    @PrimaryKey val eventKey: String,
    val amount: Int,
    val reason: String,
    val relatedId: String = "",
    val createdAtEpochMillis: Long = System.currentTimeMillis()
)

@Entity(tableName = "exercise_result_history")
@kotlinx.serialization.Serializable
data class ExerciseResultEntity(
    @PrimaryKey val id: String,
    val exerciseId: String,
    val exerciseName: String,
    val tree: String,
    val resultValue: Int,
    val targetValue: Int,
    val recordedAtEpochMillis: Long,
    val wasPersonalRecord: Boolean
)

@Entity(tableName = "achievement_unlocks")
@kotlinx.serialization.Serializable
data class AchievementUnlockEntity(
    @PrimaryKey val achievementId: String,
    val unlockedAtEpochMillis: Long,
    val rewardXp: Int
)
