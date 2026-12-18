package com.sqappsfreezer.data

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase

@Database(
    entities = [AppEntry::class, Profile::class, FreezeLog::class, Schedule::class, Setting::class],
    version = 4,
    exportSchema = true
)
abstract class SQDatabase : RoomDatabase() {
    abstract fun appDao(): AppDao
    abstract fun profileDao(): ProfileDao
    abstract fun logDao(): LogDao
    abstract fun scheduleDao(): ScheduleDao
    abstract fun settingsDao(): SettingsDao

    companion object {
        @Volatile private var instance: SQDatabase? = null

        fun get(context: Context): SQDatabase =
            instance ?: synchronized(this) {
                instance ?: Room.databaseBuilder(
                    context.applicationContext,
                    SQDatabase::class.java,
                    "sqappsfreezer.db"
                )
                // NOTE: no destructive fallback. Any future schema bump MUST
                // ship a real Migration (schemas are exported to app/schemas).
                // fallbackToDestructiveMigration() would silently wipe
                // profiles/schedules/frozen-state on upgrade.
                .build().also { instance = it }
            }
    }
}
