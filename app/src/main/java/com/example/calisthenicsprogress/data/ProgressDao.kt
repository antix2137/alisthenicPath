package com.example.calisthenicsprogress.data

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import kotlinx.coroutines.flow.Flow

@Dao
interface ProgressDao {
    @Query("SELECT * FROM exercises ORDER BY tree, orderIndex")
    fun observeExercises(): Flow<List<Exercise>>

    @Query("SELECT * FROM user_progress")
    fun observeProgress(): Flow<List<UserProgress>>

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

    @Query("SELECT * FROM workout_sessions ORDER BY completedAtEpochMillis DESC LIMIT 20")
    fun observeWorkoutSessions(): Flow<List<WorkoutSessionEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun saveWorkoutSession(session: WorkoutSessionEntity)

    @Query("SELECT COUNT(*) FROM workout_sessions")
    fun observeWorkoutSessionCount(): Flow<Int>
}
