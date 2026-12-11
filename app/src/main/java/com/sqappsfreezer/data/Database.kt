package com.sqappsfreezer.data

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase

@Database(
    entities = [AppEntry::class, Profile::class, FreezeLog::class, Schedule::class, Setting::class],
    version = 4,
    exportSchema = false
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
                ).fallbackToDestructiveMigration().build().also { instance = it }
            }
    }
}
