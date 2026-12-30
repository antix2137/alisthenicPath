package com.example.calisthenicsprogress.data

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import kotlinx.coroutines.flow.Flow

@Dao
interface ProgressDao {
    @Query("DELETE FROM exercise_result_history WHERE id=:key AND id LIKE 'import-ai06-%'")
    suspend fun deleteImportedDuplicate(key:String)

    @Query("UPDATE account_progress SET displayName=:name WHERE id='default'")
    suspend fun rename(name:String)

    @Insert(onConflict=OnConflictStrategy.IGNORE)
    suspend fun insertReview(item:Review):Long

    @Query("SELECT * FROM reviews ORDER BY time DESC")
    fun reviews():Flow<List<Review>>

    // Sync must include older rows omitted from the paged UI.
    @Query("SELECT * FROM workout_sessions")
    suspend fun allSessions(): List<WorkoutSessionEntity>

    @Query("SELECT * FROM exercise_result_history")
    suspend fun allResults(): List<ExerciseResultEntity>

    @Query("SELECT * FROM xp_events")
    suspend fun allEvents(): List<XpEventEntity>

    @Query("SELECT * FROM achievement_unlocks")
    suspend fun allUnlocks(): List<AchievementUnlockEntity>

    @Query("SELECT * FROM exercises ORDER BY tree, orderIndex")
    fun observeExercises(): Flow<List<Exercise>>

    @Query("SELECT * FROM exercises ORDER BY tree, orderIndex")
    suspend fun getAllExercises(): List<Exercise>

    @Query("SELECT * FROM user_progress")
    fun observeProgress(): Flow<List<UserProgress>>

    @Query("SELECT * FROM user_progress")
    suspend fun getAllProgress(): List<UserProgress>

    @Query("SELECT COUNT(*) FROM exercises")
    suspend fun exerciseCount(): Int

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertExercises(items: List<Exercise>)

    @Query("DELETE FROM exercises")
    suspend fun deleteAllExercises()

    @Query("DELETE FROM user_progress WHERE exerciseId NOT IN (SELECT id FROM exercises)")
    suspend fun deleteOrphanProgress()

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun saveProgress(progress: UserProgress)

    @Query("SELECT * FROM user_progress WHERE exerciseId = :id LIMIT 1")
    suspend fun getProgress(id: String): UserProgress?

    @Query("SELECT * FROM workout_sessions ORDER BY completedAtEpochMillis DESC")
    fun observeWorkoutSessions(): Flow<List<WorkoutSessionEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun saveWorkoutSession(session: WorkoutSessionEntity)

    @Query("SELECT COUNT(*) FROM workout_sessions")
    fun observeWorkoutSessionCount(): Flow<Int>

    @Query("SELECT COUNT(*) FROM workout_sessions WHERE completedFully = 1")
    suspend fun completedWorkoutCount(): Int

    @Query("SELECT * FROM account_progress WHERE id = 'default' LIMIT 1")
    fun observeAccountProgress(): Flow<AccountProgressEntity?>

    @Query("SELECT * FROM account_progress WHERE id = 'default' LIMIT 1")
    suspend fun getAccountProgress(): AccountProgressEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun saveAccountProgress(account: AccountProgressEntity)

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insertXpEvent(event: XpEventEntity): Long

    @Query("SELECT * FROM xp_events ORDER BY createdAtEpochMillis DESC")
    fun observeXpEvents(): Flow<List<XpEventEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun saveExerciseResult(result: ExerciseResultEntity)

    @Query("SELECT * FROM exercise_result_history ORDER BY recordedAtEpochMillis DESC")
    fun observeExerciseResults(): Flow<List<ExerciseResultEntity>>

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insertAchievementUnlock(unlock: AchievementUnlockEntity): Long

    @Query("SELECT * FROM achievement_unlocks ORDER BY unlockedAtEpochMillis DESC")
    fun observeAchievementUnlocks(): Flow<List<AchievementUnlockEntity>>

    @Query("SELECT achievementId FROM achievement_unlocks")
    suspend fun getAchievementUnlocks(): List<String>
}

