package com.example.calisthenicsprogress.data

import androidx.room.withTransaction
import com.example.calisthenicsprogress.workouts.Mastery
import com.example.calisthenicsprogress.workouts.ProgressionRules
import kotlinx.serialization.Serializable
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import java.io.ByteArrayOutputStream
import java.util.zip.GZIPInputStream
import java.util.zip.GZIPOutputStream

/** Schema 1 only contains persisted training data. No camera media or credentials. */
@Serializable
internal data class CloudSave(
    val skills: List<UserProgress>,
    val sessions: List<WorkoutSessionEntity>,
    val results: List<ExerciseResultEntity>,
    val events: List<XpEventEntity>,
    val badges: List<AchievementUnlockEntity>
) {
    fun totalXp(): Int {
        val sum = events.sumOf { it.amount.toLong() }
        require(events.all { it.amount > 0 } && sum <= Int.MAX_VALUE)
        return sum.toInt()
    }

    // One entry per stable key. Never use a device clock to discard a higher record.
    fun merge(other: CloudSave): CloudSave {
        val progress = (skills + other.skills).groupBy { it.exerciseId }.toSortedMap().values.map { rows ->
            val stage = rows.maxOf { if (it.mastered) Mastery.MASTERED else Mastery.valueOf(it.masteryStage) }
            val awards = rows.flatMap { Json.decodeFromString<List<String>>(it.awardedMilestonesJson) }
            UserProgress(rows.first().exerciseId, rows.maxOf { it.bestValue }, stage == Mastery.MASTERED,
                rows.maxOf { it.updatedAt }, stage.name, Json.encodeToString(awards.toSortedSet().toList()))
        }
        return CloudSave(
            progress,
            (sessions + other.sessions).sortedWith(compareByDescending<WorkoutSessionEntity> { it.completedFully }
                .thenByDescending { it.completedAtEpochMillis }.thenBy { it.toString() })
                .distinctBy { it.id }.sortedBy { it.id },
            (results + other.results).sortedWith(compareBy<ExerciseResultEntity>{it.id.startsWith("import-ai06-")}.thenBy{it.toString()})
                .distinctBy { if(it.id.startsWith("import-ai06-"))it.id.removePrefix("import-") else it.id }.sortedBy { it.id },
            (events + other.events).sortedWith(compareBy<XpEventEntity> { it.createdAtEpochMillis }.thenBy { it.toString() })
                .distinctBy { it.eventKey }.sortedBy { it.eventKey },
            (badges + other.badges).sortedWith(compareBy<AchievementUnlockEntity> { it.unlockedAtEpochMillis }.thenBy { it.toString() })
                .distinctBy { it.achievementId }.sortedBy { it.achievementId }
        ).also { it.totalXp() }
    }

    fun pack(): ByteArray {
        val bytes = Json.encodeToString(this).encodeToByteArray()
        if (bytes.size > MAX_RAW) throw SaveTooLarge()
        val out = ByteArrayOutputStream()
        GZIPOutputStream(out).use { it.write(bytes) }
        if (out.size() > 900000) throw SaveTooLarge()
        return out.toByteArray()
    }

    companion object {
        private const val MAX_RAW = 12_000_000
        fun unpack(bytes: ByteArray): CloudSave {
            val out = ByteArrayOutputStream()
            GZIPInputStream(bytes.inputStream()).use { input ->
                val buffer = ByteArray(8192)
                while (true) {
                    val count = input.read(buffer)
                    if (count < 0) break
                    if (out.size() + count > MAX_RAW) throw SaveTooLarge()
                    out.write(buffer, 0, count)
                }
            }
            return Json.decodeFromString(out.toString("UTF-8"))
        }
    }
}

internal class SaveTooLarge : Exception()

internal suspend fun ProgressDao.snapshot() = CloudSave(
    getAllProgress(), allSessions(), allResults(), allEvents(), allUnlocks()
)

// Re-read inside the write transaction: the user may have finished a workout during upload.
internal suspend fun AppDatabase.restore(save: CloudSave) = withTransaction {
    val dao = progressDao()
    val current = dao.snapshot()
    val merged = current.merge(save)
    val existingSkills = current.skills.associateBy { it.exerciseId }
    val existingSessions = current.sessions.associateBy { it.id }
    val resultIds = current.results.mapTo(hashSetOf()) { it.id }
    val eventKeys = current.events.mapTo(hashSetOf()) { it.eventKey }
    val badgeIds = current.badges.mapTo(hashSetOf()) { it.achievementId }
    merged.skills.filter { it != existingSkills[it.exerciseId] }.forEach { dao.saveProgress(it) }
    merged.sessions.filter { it != existingSessions[it.id] }.forEach { dao.saveWorkoutSession(it) }
    merged.results.filter { it.id !in resultIds }.forEach {
        if(it.id.startsWith("ai06-"))dao.deleteImportedDuplicate("import-"+it.id)
        dao.saveExerciseResult(it)
    }
    merged.events.filter { it.eventKey !in eventKeys }.forEach { dao.insertXpEvent(it) }
    merged.badges.filter { it.achievementId !in badgeIds }.forEach { dao.insertAchievementUnlock(it) }
    val account = dao.getAccountProgress() ?: AccountProgressEntity()
    val xp = dao.allEvents().sumOf { it.amount }
    if (account.totalXp != xp) {
        require(xp >= account.totalXp)
        dao.saveAccountProgress(account.copy(totalXp = xp, level = ProgressionRules.levelState(xp).level,
            updatedAtEpochMillis = System.currentTimeMillis()))
    }
    ProgressionRepository(this@restore, dao).refreshAchievements()
}
