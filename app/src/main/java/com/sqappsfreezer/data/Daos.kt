package com.sqappsfreezer.data

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Update
import kotlinx.coroutines.flow.Flow

@Dao
interface AppDao {
    @Query("SELECT * FROM apps ORDER BY appName ASC")
    fun observeAll(): Flow<List<AppEntry>>

    @Query("SELECT * FROM apps WHERE packageName = :pkg")
    suspend fun get(pkg: String): AppEntry?

    @Query("SELECT * FROM apps WHERE isFrozen = 1")
    fun observeFrozen(): Flow<List<AppEntry>>

    @Query("SELECT * FROM apps WHERE isClone = 1 ORDER BY appName ASC")
    fun observeClones(): Flow<List<AppEntry>>

    @Query("SELECT * FROM apps WHERE isClone = 1")
    suspend fun cloneRows(): List<AppEntry>

    @Query("SELECT COUNT(*) FROM apps WHERE isFrozen = 1")
    fun observeFrozenCount(): Flow<Int>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(app: AppEntry)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertAll(apps: List<AppEntry>)

    /** Used on scan so existing rows keep their freezeLevel / isException / frozen state. */
    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insertIgnore(apps: List<AppEntry>)

    @Update
    suspend fun update(app: AppEntry)

    @Query("DELETE FROM apps WHERE packageName = :pkg")
    suspend fun delete(pkg: String)

    @Query("SELECT packageName FROM apps")
    suspend fun allPackageNames(): List<String>

    @Query("UPDATE apps SET profileId = NULL WHERE profileId = :profileId")
    suspend fun clearProfileId(profileId: Long)
}

@Dao
interface ProfileDao {
    @Query("SELECT * FROM profiles ORDER BY name ASC")
    fun observeAll(): Flow<List<Profile>>

    @Query("SELECT * FROM profiles WHERE id = :id")
    suspend fun get(id: Long): Profile?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(profile: Profile): Long

    @Query("DELETE FROM profiles WHERE id = :id")
    suspend fun delete(id: Long)
}

@Dao
interface LogDao {
    @Query("SELECT * FROM freeze_logs ORDER BY timestamp DESC LIMIT :limit")
    fun observeRecent(limit: Int = 200): Flow<List<FreezeLog>>

    @Insert
    suspend fun insert(log: FreezeLog)

    @Query("DELETE FROM freeze_logs WHERE timestamp < :before")
    suspend fun pruneOlderThan(before: Long)
}

@Dao
interface ScheduleDao {
    @Query("SELECT * FROM schedules ORDER BY name ASC")
    fun observeAll(): Flow<List<Schedule>>

    @Query("SELECT * FROM schedules WHERE isActive = 1")
    suspend fun getActive(): List<Schedule>

    @Query("SELECT * FROM schedules WHERE id = :id")
    suspend fun getById(id: Long): Schedule?

    @Query("SELECT * FROM schedules WHERE isActive = 1 AND triggerType = :type")
    suspend fun getActiveByTrigger(type: String): List<Schedule>

    @Query("SELECT * FROM schedules")
    suspend fun getAll(): List<Schedule>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(schedule: Schedule): Long

    @Query("DELETE FROM schedules WHERE id = :id")
    suspend fun delete(id: Long)

    @Query("SELECT * FROM schedules WHERE profileId = :profileId")
    suspend fun getByProfile(profileId: Long): List<Schedule>

    @Query("DELETE FROM schedules WHERE profileId = :profileId")
    suspend fun deleteByProfile(profileId: Long)
}

@Dao
interface SettingsDao {
    @Query("SELECT value FROM settings WHERE key = :key")
    suspend fun get(key: String): String?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun put(setting: Setting)
}
