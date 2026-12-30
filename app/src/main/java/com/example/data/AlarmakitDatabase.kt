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
        CalibrationPointEntity::class
    ],
    version = 3,
    exportSchema = false
)
abstract class AlarmakitDatabase : RoomDatabase() {
    abstract fun alarmDao(): AlarmDao
    abstract fun hearingProfileDao(): HearingProfileDao
    abstract fun calibrationDao(): CalibrationDao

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

        fun getInstance(context: Context): AlarmakitDatabase {
            return INSTANCE ?: synchronized(this) {
                INSTANCE ?: Room.databaseBuilder(
                    context.applicationContext,
                    AlarmakitDatabase::class.java,
                    "alarmakit.db"
                )
                    .addMigrations(MIGRATION_1_2, MIGRATION_2_3)
                    .fallbackToDestructiveMigration(dropAllTables = true)
                    .build()
                    .also { INSTANCE = it }
            }
        }
    }
}
