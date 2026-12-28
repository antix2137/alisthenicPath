package com.example.calisthenicsprogress.data

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase

@Database(entities = [Exercise::class, UserProgress::class, WorkoutSessionEntity::class], version = 5, exportSchema = false)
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

        @Volatile private var INSTANCE: AppDatabase? = null
        fun get(context: Context): AppDatabase = INSTANCE ?: synchronized(this) {
            INSTANCE ?: Room.databaseBuilder(
                context.applicationContext,
                AppDatabase::class.java,
                "calisthenics-progress.db"
            ).addMigrations(MIGRATION_2_3, MIGRATION_3_4, MIGRATION_4_5).build().also { INSTANCE = it }
        }
    }
}
