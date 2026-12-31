package com.example.data

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase

@Database(
    entities = [
        AlarmEntity::class,
        HearingProfileEntity::class,
        CalibrationPointEntity::class,
        AudiometryRecordEntity::class
    ],
    version = 4,
    exportSchema = false
)
abstract class AlarmakitDatabase : RoomDatabase() {
    abstract fun alarmDao(): AlarmDao
    abstract fun hearingProfileDao(): HearingProfileDao
    abstract fun calibrationDao(): CalibrationDao
    abstract fun audiometryHistoryDao(): AudiometryHistoryDao

    companion object {
        @Volatile
        private var INSTANCE: AlarmakitDatabase? = null

        private val MIGRATION_1_2 = object : Migration(1, 2) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE alarms ADD COLUMN melodyName TEXT NOT NULL DEFAULT 'CLASSIC_PULSE'")
                db.execSQL("ALTER TABLE alarms ADD COLUMN tuningModeName TEXT NOT NULL DEFAULT 'MUSICAL_CENTERED'")
                db.execSQL("ALTER TABLE alarms ADD COLUMN escalateAfter30s INTEGER NOT NULL DEFAULT 1")
                db.execSQL("ALTER TABLE hearing_profiles ADD COLUMN melodyName TEXT NOT NULL DEFAULT 'CLASSIC_PULSE'")
                db.execSQL("ALTER TABLE hearing_profiles ADD COLUMN tuningModeName TEXT NOT NULL DEFAULT 'MUSICAL_CENTERED'")
            }
        }

        private val MIGRATION_2_3 = object : Migration(2, 3) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE alarms ADD COLUMN highPowerBoost INTEGER NOT NULL DEFAULT 0")
                db.execSQL("ALTER TABLE hearing_profiles ADD COLUMN highPowerBoost INTEGER NOT NULL DEFAULT 0")
            }
        }

        private val MIGRATION_3_4 = object : Migration(3, 4) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE alarms ADD COLUMN dismissChallengeName TEXT NOT NULL DEFAULT 'HOLD'")
                db.execSQL("ALTER TABLE alarms ADD COLUMN wakeUpCheckEnabled INTEGER NOT NULL DEFAULT 0")
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS `audiometry_history` (
                        `id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                        `title` TEXT NOT NULL,
                        `sourceType` TEXT NOT NULL,
                        `rightPtaDb` INTEGER NOT NULL,
                        `leftPtaDb` INTEGER NOT NULL,
                        `recommendedHz` INTEGER NOT NULL,
                        `secondaryHz` INTEGER NOT NULL,
                        `highPowerRecommended` INTEGER NOT NULL,
                        `isDeafOptimized` INTEGER NOT NULL,
                        `plainSummary` TEXT NOT NULL,
                        `rightEarSerialized` TEXT NOT NULL,
                        `leftEarSerialized` TEXT NOT NULL,
                        `recordedAt` INTEGER NOT NULL
                    )
                    """.trimIndent()
                )
            }
        }

        fun getInstance(context: Context): AlarmakitDatabase {
            return INSTANCE ?: synchronized(this) {
                INSTANCE ?: Room.databaseBuilder(
                    context.applicationContext,
                    AlarmakitDatabase::class.java,
                    "alarmakit.db"
                )
                    .addMigrations(MIGRATION_1_2, MIGRATION_2_3, MIGRATION_3_4)
                    .fallbackToDestructiveMigration(dropAllTables = true)
                    .build()
                    .also { INSTANCE = it }
            }
        }
    }
}
