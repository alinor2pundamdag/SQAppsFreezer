package com.sqappsfreezer.data

import androidx.room.Entity
import androidx.room.PrimaryKey

/** Freeze intensity levels. L3 is the default durable freeze. */
enum class FreezeLevel(val code: Int, val label: String, val num: String, val sub: String) {
    THROTTLE(1, "L1 Throttle", "L1", "Throttle"),
    SUSPEND(2, "L2 Suspend", "L2", "Suspend"),
    HARD_FREEZE(3, "L3 Hard Freeze", "L3", "Hard Freeze"),
    NUCLEAR(4, "L4 Nuclear", "L4", "Nuclear");

    companion object {
        fun fromCode(code: Int): FreezeLevel = entries.firstOrNull { it.code == code } ?: HARD_FREEZE
    }
}

enum class EngineType { SHIZUKU, ACCESSIBILITY, DEVICE_OWNER }

@Entity(tableName = "apps")
data class AppEntry(
    @PrimaryKey val packageName: String,
    val appName: String,
    val isFrozen: Boolean = false,
    val freezeLevel: Int = FreezeLevel.HARD_FREEZE.code,
    val engine: String = EngineType.SHIZUKU.name,
    val profileId: Long? = null,
    val lastFrozenTime: Long = 0L,
    val lastActionTime: Long = 0L,
    val isBlocked: Boolean = false,
    val isSystem: Boolean = false,
    val hasLauncher: Boolean = false,
    val isException: Boolean = false,
    // Clone/dual-app support: synthetic key stays in packageName; realPackage is the true pkg.
    val realPackage: String = "",
    val userId: Int = 0,
    val isClone: Boolean = false
)

/** True package name for freeze commands (clones carry a synthetic primary key). */
fun AppEntry.effectivePackage(): String = realPackage.ifBlank { packageName }

@Entity(tableName = "profiles")
data class Profile(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val name: String,
    val freezeLevel: Int = FreezeLevel.HARD_FREEZE.code,
    val packageNamesJson: String = "[]",
    val createdAt: Long = System.currentTimeMillis()
)

@Entity(tableName = "freeze_logs")
data class FreezeLog(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val packageName: String,
    val action: String, // FREEZE / UNFREEZE / THAW
    val level: Int,
    val engine: String,
    val trigger: String, // MANUAL / SCHEDULE / WATCHDOG / PANIC
    val success: Boolean,
    val message: String = "",
    val timestamp: Long = System.currentTimeMillis()
)

@Entity(tableName = "schedules")
data class Schedule(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val name: String,
    val triggerType: String, // SCREEN_OFF / APP_LAUNCH / TIME
    val profileId: Long,
    val conditionJson: String = "{}",
    val isActive: Boolean = true,
    val lastRunTime: Long = 0L
)

@Entity(tableName = "settings")
data class Setting(
    @PrimaryKey val key: String,
    val value: String
)
