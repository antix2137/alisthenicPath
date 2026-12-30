package com.example.calisthenicsprogress.data

import androidx.room.withTransaction
import com.example.calisthenicsprogress.workouts.AchievementCatalog
import com.example.calisthenicsprogress.workouts.Mastery
import com.example.calisthenicsprogress.workouts.ProgressionRules
import com.example.calisthenicsprogress.workouts.SkillXpRules
import org.json.JSONArray
import com.example.calisthenicsprogress.form.*
import com.example.calisthenicsprogress.workouts.*

/**
 * Coordinates progression changes in Room transactions.
 * Stable event keys ensure retrying a UI action never duplicates XP.
 */
class ProgressionRepository(
    private val database: AppDatabase,
    private val dao: ProgressDao
) {
    suspend fun ensureAccount() {
        database.withTransaction {
            if (dao.getAccountProgress() == null) {
                dao.saveAccountProgress(AccountProgressEntity())
            }
        }
    }

    /** Re-check the catalogue, prerequisites and measured result inside one write transaction. */
    internal suspend fun review(result:FormAnalysis, attempt:String, mode:String):String =
        database.withTransaction {
            val exercise=dao.getAllExercises().firstOrNull{it.id==result.exercise && it.id in Checks.all}
                ?: return@withTransaction "Unsupported skill"
            val value=result.measured(exercise)
            val review=Review(attempt,exercise.id,System.currentTimeMillis(),result.repetitionCount,
                result.rejected,result.totalHoldMs,result.commonIssue,result.quality,mode)
            if(dao.insertReview(review)==-1L) return@withTransaction "Already saved"
            val progress=dao.getAllProgress().associate { it.exerciseId to it.toSkillProgress() }
            if(!SkillUnlockEngine.isUnlocked(exercise.toSkillDefinition(),progress))
                return@withTransaction "Practice only · complete prerequisites first"
            if(value<=0) return@withTransaction "No qualifying movement"
            val old = dao.getProgress(exercise.id)
            val previousBest = old?.bestValue ?: 0
            val best = maxOf(previousBest, value)
            val previousMastery = runCatching { Mastery.valueOf(old?.masteryStage ?: "UNLEARNED") }
                .getOrDefault(if (old?.mastered == true) Mastery.MASTERED else if (previousBest > 0) Mastery.PRACTICED else Mastery.UNLEARNED)
            val nextMastery = ProgressionRules.masteryForResult(
                bestValue = best,
                targetValue = exercise.targetValue,
                thresholdsJson = exercise.masteryThresholdsJson,
                current = previousMastery
            )
            val awarded = runCatching {
                val json = JSONArray(old?.awardedMilestonesJson ?: "[]")
                buildSet { for (index in 0 until json.length()) add(json.getString(index)) }
            }.getOrDefault(emptySet())
            val newlyReached = ProgressionRules.newlyReachedMilestones(previousMastery, nextMastery)
                .filter { it.name !in awarded }

            val updatedAwarded = awarded + newlyReached.map { it.name }
            dao.saveProgress(
                UserProgress(
                    exerciseId = exercise.id,
                    bestValue = best,
                    mastered = nextMastery == Mastery.MASTERED,
                    updatedAt = System.currentTimeMillis(),
                    masteryStage = nextMastery.name,
                    awardedMilestonesJson = JSONArray(updatedAwarded.toList()).toString()
                )
            )
            dao.saveExerciseResult(
                ExerciseResultEntity(
                    id = "ai06-$attempt",
                    exerciseId = exercise.id,
                    exerciseName = exercise.name,
                    tree = exercise.tree,
                    resultValue = value,
                    targetValue = exercise.targetValue,
                    recordedAtEpochMillis = System.currentTimeMillis(),
                    wasPersonalRecord = value > previousBest
                )
            )

            newlyReached.forEach { milestone ->
                awardXpInternal(
                    eventKey = "skill:${exercise.id}:${milestone.name.lowercase()}",
                    amount = SkillXpRules.xpForMastery(milestone),
                    reason = "${exercise.name}: ${milestone.name.lowercase()}",
                    relatedId = exercise.id
                )
            }
            if (value > previousBest) {
                awardXpInternal(
                    eventKey = "personal-record:${exercise.id}",
                    amount = SkillXpRules.PERSONAL_RECORD_XP,
                    reason = "First personal record: ${exercise.name}",
                    relatedId = exercise.id
                )
            }
            awardCompletedTreeIfNeeded(exercise.tree)
            refreshAchievementsInternal()
            if(value>=exercise.targetValue) "Verified by AI" else "Saved · $value / ${exercise.targetValue}"
        }

    suspend fun saveSession(session:WorkoutSessionEntity) = database.withTransaction {
        dao.saveWorkoutSession(session)
        if(session.completedFully)awardWorkoutCompletion(session.id)
    }

    private suspend fun awardWorkoutCompletion(workoutId: String) {
        database.withTransaction {
            awardXpInternal(
                eventKey = "workout:$workoutId:complete",
                amount = SkillXpRules.WORKOUT_COMPLETION_XP,
                reason = "Workout completed",
                relatedId = workoutId
            )
            refreshAchievementsInternal()
        }
    }

    suspend fun refreshAchievements() {
        database.withTransaction { refreshAchievementsInternal() }
    }

    private suspend fun awardCompletedTreeIfNeeded(tree: String) {
        val items = dao.getAllExercises().filter { it.tree.equals(tree, ignoreCase = true) }
        if (items.isEmpty()) return
        val progress = dao.getAllProgress().associateBy { it.exerciseId }
        val completed = items.all { item ->
            val saved = progress[item.id]
            saved?.mastered == true || saved?.masteryStage == Mastery.MASTERED.name
        }
        if (completed) {
            awardXpInternal(
                eventKey = "tree-complete:${tree.lowercase()}",
                amount = SkillXpRules.TREE_COMPLETION_XP,
                reason = "$tree path completed",
                relatedId = tree
            )
        }
    }

    private suspend fun refreshAchievementsInternal() {
        val exercises = dao.getAllExercises()
        val progress = dao.getAllProgress().associateBy { it.exerciseId }
        val masteredIds = progress.filterValues {
            it.mastered || it.masteryStage == Mastery.MASTERED.name
        }.keys
        val masteredByTree = exercises.groupBy { it.tree }.mapValues { (_, entries) ->
            entries.count { it.id in masteredIds }
        }
        val alreadyUnlocked = dao.getAchievementUnlocks().toMutableSet()
        val completedWorkouts = dao.completedWorkoutCount()

        // Rewards can themselves cross the XP threshold for another achievement.
        // Re-evaluate until the catalogue reaches a fixed point.
        while (true) {
            val totalXp = dao.getAccountProgress()?.totalXp ?: 0
            val eligible = AchievementCatalog.eligibleIds(
                masteredByTree = masteredByTree,
                masteredCount = masteredIds.size,
                completedWorkouts = completedWorkouts,
                totalXp = totalXp
            )
            val pending = AchievementCatalog.all.filter {
                it.id in eligible && it.id !in alreadyUnlocked
            }
            if (pending.isEmpty()) break

            pending.forEach { achievement ->
                val inserted = dao.insertAchievementUnlock(
                    AchievementUnlockEntity(
                        achievementId = achievement.id,
                        unlockedAtEpochMillis = System.currentTimeMillis(),
                        rewardXp = achievement.rewardXp
                    )
                )
                if (inserted != -1L) {
                    alreadyUnlocked += achievement.id
                    awardXpInternal(
                        eventKey = "achievement:${achievement.id}",
                        amount = achievement.rewardXp,
                        reason = "Achievement unlocked: ${achievement.title}",
                        relatedId = achievement.id
                    )
                } else {
                    alreadyUnlocked += achievement.id
                }
            }
        }
    }

    private suspend fun awardXpInternal(
        eventKey: String,
        amount: Int,
        reason: String,
        relatedId: String
    ): Boolean {
        if (amount <= 0) return false
        val inserted = dao.insertXpEvent(
            XpEventEntity(
                eventKey = eventKey,
                amount = amount,
                reason = reason,
                relatedId = relatedId
            )
        )
        if (inserted == -1L) return false
        val current = dao.getAccountProgress() ?: AccountProgressEntity()
        val nextTotal = current.totalXp + amount
        val level = ProgressionRules.levelState(nextTotal).level
        dao.saveAccountProgress(
            current.copy(
                totalXp = nextTotal,
                level = level,
                updatedAtEpochMillis = System.currentTimeMillis()
            )
        )
        return true
    }
}
