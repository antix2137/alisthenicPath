package com.example.calisthenicsprogress.data

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase

@Database(
    entities = [
        Exercise::class, Review::class,
        UserProgress::class,
        WorkoutSessionEntity::class,
        AccountProgressEntity::class,
        XpEventEntity::class,
        ExerciseResultEntity::class,
        AchievementUnlockEntity::class
    ],
    version = 7,
    exportSchema = false
)
abstract class AppDatabase : RoomDatabase() {
    abstract fun progressDao(): ProgressDao

    companion object {
        private val MIGRATION_2_3 = object : Migration(2, 3) {
            override fun migrate(database: SupportSQLiteDatabase) {
                database.execSQL("CREATE TABLE IF NOT EXISTS `workout_sessions` (`id` TEXT NOT NULL, `title` TEXT NOT NULL, `startedAtEpochMillis` INTEGER NOT NULL, `completedAtEpochMillis` INTEGER NOT NULL, `plannedDurationMinutes` INTEGER NOT NULL, `completedSkillIds` TEXT NOT NULL, PRIMARY KEY(`id`))")
            }
        }

        private val MIGRATION_3_4 = object : Migration(3, 4) {
            override fun migrate(database: SupportSQLiteDatabase) {
                database.execSQL("ALTER TABLE `exercises` ADD COLUMN `difficulty` TEXT NOT NULL DEFAULT 'BEGINNER'")
                database.execSQL("ALTER TABLE `exercises` ADD COLUMN `baseUnlockXp` INTEGER NOT NULL DEFAULT 10")
                database.execSQL("ALTER TABLE `exercises` ADD COLUMN `equipment` TEXT NOT NULL DEFAULT 'None'")
                database.execSQL("ALTER TABLE `exercises` ADD COLUMN `prerequisitesJson` TEXT NOT NULL DEFAULT '[]'")
                database.execSQL("ALTER TABLE `exercises` ADD COLUMN `prerequisiteGroupsJson` TEXT NOT NULL DEFAULT '[]'")
                database.execSQL("ALTER TABLE `exercises` ADD COLUMN `requiresBothSides` INTEGER NOT NULL DEFAULT 0")
                database.execSQL("ALTER TABLE `exercises` ADD COLUMN `requiresTechniqueReview` INTEGER NOT NULL DEFAULT 1")
                database.execSQL("ALTER TABLE `exercises` ADD COLUMN `trainingNote` TEXT NOT NULL DEFAULT ''")
            }
        }

        private val MIGRATION_4_5 = object : Migration(4, 5) {
            override fun migrate(database: SupportSQLiteDatabase) {
                database.execSQL("ALTER TABLE `exercises` ADD COLUMN `masteryThresholdsJson` TEXT NOT NULL DEFAULT '{\"PRACTICED\":0.5,\"ADVANCED\":0.75,\"MASTERED\":1.0}'")
                database.execSQL("ALTER TABLE `exercises` ADD COLUMN `targetIsMasteryBenchmark` INTEGER NOT NULL DEFAULT 1")
                database.execSQL("ALTER TABLE `exercises` ADD COLUMN `autoWorkoutEligible` INTEGER NOT NULL DEFAULT 1")
                database.execSQL("ALTER TABLE `exercises` ADD COLUMN `reviewLabel` TEXT NOT NULL DEFAULT 'GENERAL_FORM_AWARENESS'")
            }
        }

        private val MIGRATION_5_6 = object : Migration(5, 6) {
            override fun migrate(database: SupportSQLiteDatabase) {
                database.execSQL("ALTER TABLE `user_progress` ADD COLUMN `masteryStage` TEXT NOT NULL DEFAULT 'UNLEARNED'")
                database.execSQL("ALTER TABLE `user_progress` ADD COLUMN `awardedMilestonesJson` TEXT NOT NULL DEFAULT '[]'")
                database.execSQL("ALTER TABLE `workout_sessions` ADD COLUMN `completedFully` INTEGER NOT NULL DEFAULT 0")
                database.execSQL("UPDATE `user_progress` SET `masteryStage` = CASE WHEN `mastered` = 1 THEN 'MASTERED' WHEN `bestValue` > 0 THEN 'PRACTICED' ELSE 'UNLEARNED' END")
                database.execSQL("CREATE TABLE IF NOT EXISTS `account_progress` (`id` TEXT NOT NULL, `totalXp` INTEGER NOT NULL, `level` INTEGER NOT NULL, `displayName` TEXT NOT NULL, `createdAtEpochMillis` INTEGER NOT NULL, `updatedAtEpochMillis` INTEGER NOT NULL, PRIMARY KEY(`id`))")
                database.execSQL("CREATE TABLE IF NOT EXISTS `xp_events` (`eventKey` TEXT NOT NULL, `amount` INTEGER NOT NULL, `reason` TEXT NOT NULL, `relatedId` TEXT NOT NULL, `createdAtEpochMillis` INTEGER NOT NULL, PRIMARY KEY(`eventKey`))")
                database.execSQL("CREATE TABLE IF NOT EXISTS `exercise_result_history` (`id` TEXT NOT NULL, `exerciseId` TEXT NOT NULL, `exerciseName` TEXT NOT NULL, `tree` TEXT NOT NULL, `resultValue` INTEGER NOT NULL, `targetValue` INTEGER NOT NULL, `recordedAtEpochMillis` INTEGER NOT NULL, `wasPersonalRecord` INTEGER NOT NULL, PRIMARY KEY(`id`))")
                database.execSQL("CREATE TABLE IF NOT EXISTS `achievement_unlocks` (`achievementId` TEXT NOT NULL, `unlockedAtEpochMillis` INTEGER NOT NULL, `rewardXp` INTEGER NOT NULL, PRIMARY KEY(`achievementId`))")
            }
        }

        private val MIGRATION_6_7 = object : Migration(6,7) {
            override fun migrate(db:SupportSQLiteDatabase) {
                db.execSQL("CREATE TABLE IF NOT EXISTS reviews (id TEXT NOT NULL PRIMARY KEY, skill TEXT NOT NULL, time INTEGER NOT NULL, valid INTEGER NOT NULL, rejected INTEGER NOT NULL, held INTEGER NOT NULL, cue TEXT NOT NULL, score INTEGER NOT NULL, mode TEXT NOT NULL)")
            }
        }

        @Volatile private var INSTANCE: AppDatabase? = null
        fun get(context: Context): AppDatabase = INSTANCE ?: synchronized(this) {
            INSTANCE ?: Room.databaseBuilder(
                context.applicationContext,
                AppDatabase::class.java,
                "calisthenics-progress.db"
            ).addMigrations(MIGRATION_2_3, MIGRATION_3_4, MIGRATION_4_5, MIGRATION_5_6, MIGRATION_6_7).build().also { INSTANCE = it }
        }
    }
}
