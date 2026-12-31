package com.example.data

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Transaction
import kotlinx.coroutines.flow.Flow

@Dao
interface AlarmDao {
    @Query("SELECT * FROM alarms ORDER BY hour ASC, minute ASC, id ASC")
    fun observeAll(): Flow<List<AlarmEntity>>

    @Query("SELECT * FROM alarms WHERE isEnabled = 1")
    suspend fun getEnabledAlarms(): List<AlarmEntity>

    @Query("SELECT * FROM alarms WHERE id = :id LIMIT 1")
    suspend fun getById(id: Long): AlarmEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(alarm: AlarmEntity): Long

    @Query("UPDATE alarms SET isEnabled = :enabled WHERE id = :id")
    suspend fun setEnabled(id: Long, enabled: Boolean)

    @Query("DELETE FROM alarms WHERE id = :id")
    suspend fun deleteById(id: Long)
}

@Dao
interface HearingProfileDao {
    @Query("SELECT * FROM hearing_profiles ORDER BY isActive DESC, createdAt DESC")
    fun observeAll(): Flow<List<HearingProfileEntity>>

    @Query("SELECT * FROM hearing_profiles WHERE isActive = 1 LIMIT 1")
    fun observeActive(): Flow<HearingProfileEntity?>

    @Query("SELECT * FROM hearing_profiles WHERE isActive = 1 LIMIT 1")
    suspend fun getActive(): HearingProfileEntity?

    @Query("SELECT * FROM hearing_profiles ORDER BY createdAt DESC LIMIT 1")
    suspend fun getFirstRemaining(): HearingProfileEntity?

    @Query("SELECT COUNT(*) FROM hearing_profiles")
    suspend fun count(): Int

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(profile: HearingProfileEntity): Long

    @Query("UPDATE hearing_profiles SET isActive = 0")
    suspend fun clearActiveFlags()

    @Query("UPDATE hearing_profiles SET isActive = 1 WHERE id = :id")
    suspend fun markActive(id: Long)

    @Transaction
    suspend fun setActiveProfile(id: Long) {
        clearActiveFlags()
        markActive(id)
    }

    @Query("DELETE FROM hearing_profiles WHERE id = :id")
    suspend fun deleteById(id: Long)
}

@Dao
interface CalibrationDao {
    @Query("SELECT * FROM calibration_points ORDER BY frequencyHz ASC")
    fun observeAll(): Flow<List<CalibrationPointEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertAll(points: List<CalibrationPointEntity>)

    @Query("DELETE FROM calibration_points")
    suspend fun clearAll()
}

@Dao
interface AudiometryHistoryDao {
    @Query("SELECT * FROM audiometry_history ORDER BY recordedAt DESC")
    fun observeAll(): Flow<List<AudiometryRecordEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(record: AudiometryRecordEntity): Long

    @Query("DELETE FROM audiometry_history WHERE id = :id")
    suspend fun deleteById(id: Long)
}
