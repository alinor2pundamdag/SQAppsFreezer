package com.sqappsfreezer.watchdog

import android.app.AlarmManager
import android.app.PendingIntent
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.os.Build
import com.sqappsfreezer.data.FreezeLevel
import com.sqappsfreezer.data.FreezeLog
import com.sqappsfreezer.data.ProfileRepository
import com.sqappsfreezer.data.SQDatabase
import com.sqappsfreezer.data.Schedule
import com.sqappsfreezer.data.effectivePackage
import com.sqappsfreezer.engine.EngineRouter
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import org.json.JSONObject
import java.util.Calendar

/** Applies a schedule's profile (batch freeze) — used by timers and the screen-off trigger. */
object ScheduleRunner {

    suspend fun applySchedule(context: Context, schedule: Schedule): Int {
        val db = SQDatabase.get(context)
        val profile = db.profileDao().get(schedule.profileId) ?: return 0
        val level = FreezeLevel.fromCode(profile.freezeLevel)
        val pkgs = ProfileRepository.parsePackages(profile.packageNamesJson)
        val router = EngineRouter(context)
        val now = System.currentTimeMillis()
        var frozen = 0
        pkgs.forEach { pkg ->
            val entry = db.appDao().get(pkg) ?: return@forEach
            if (entry.isBlocked || entry.isException || entry.isFrozen) return@forEach
            val result = router.freeze(entry.effectivePackage(), level, entry.userId)
            db.appDao().update(
                entry.copy(
                    isFrozen = result.success,
                    freezeLevel = level.code,
                    lastFrozenTime = if (result.success) now else entry.lastFrozenTime,
                    lastActionTime = now
                )
            )
            db.logDao().insert(
                FreezeLog(
                    packageName = pkg, action = "FREEZE", level = level.code,
                    engine = "SCHEDULE", trigger = "SCHEDULE", success = result.success, message = result.message
                )
            )
            if (result.success) frozen++
        }
        db.scheduleDao().upsert(schedule.copy(lastRunTime = now))
        return frozen
    }
}

/** AlarmManager scheduling for TIME schedules (exact when allowed, inexact otherwise). */
object ScheduleAlarmScheduler {

    private const val REQ_BASE = 7000

    fun canScheduleExact(context: Context): Boolean =
        Build.VERSION.SDK_INT < Build.VERSION_CODES.S ||
            (context.getSystemService(AlarmManager::class.java)?.canScheduleExactAlarms() ?: false)

    fun nextTriggerMillis(hour: Int, minute: Int): Long {
        val target = Calendar.getInstance().apply {
            set(Calendar.HOUR_OF_DAY, hour)
            set(Calendar.MINUTE, minute)
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
        }
        if (target.timeInMillis <= System.currentTimeMillis()) {
            target.add(Calendar.DAY_OF_YEAR, 1)
        }
        return target.timeInMillis
    }

    fun schedule(context: Context, schedule: Schedule) {
        if (schedule.triggerType != "TIME") return
        val obj = try { JSONObject(schedule.conditionJson) } catch (e: Exception) { JSONObject() }
        val hour = obj.optInt("hour", 3)
        val minute = obj.optInt("minute", 0)
        val am = context.getSystemService(AlarmManager::class.java) ?: return
        val pi = pendingIntent(context, schedule.id)
        val at = nextTriggerMillis(hour, minute)
        try {
            if (canScheduleExact(context)) {
                am.setExactAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, at, pi)
            } else {
                am.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, at, pi)
            }
        } catch (e: SecurityException) {
            am.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, at, pi)
        }
    }

    fun cancel(context: Context, scheduleId: Long) {
        val am = context.getSystemService(AlarmManager::class.java) ?: return
        am.cancel(pendingIntent(context, scheduleId))
    }

    fun rescheduleAll(context: Context, schedules: List<Schedule>) {
        schedules.forEach { cancel(context, it.id) }
        schedules.filter { it.isActive && it.triggerType == "TIME" }.forEach { schedule(context, it) }
    }

    private fun pendingIntent(context: Context, scheduleId: Long): PendingIntent {
        val intent = Intent(context, TimeAlarmReceiver::class.java)
            .putExtra("schedule_id", scheduleId)
        return PendingIntent.getBroadcast(
            context,
            REQ_BASE + scheduleId.toInt(),
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
    }
}

/** Fired at the scheduled time: apply the profile, then schedule the next occurrence. */
class TimeAlarmReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent?) {
        val id = intent?.getLongExtra("schedule_id", -1L) ?: -1L
        if (id <= 0) return
        val pending = goAsync()
        CoroutineScope(Dispatchers.IO).launch {
            try {
                val db = SQDatabase.get(context)
                val schedule = db.scheduleDao().getById(id)
                if (schedule != null && schedule.isActive) {
                    ScheduleRunner.applySchedule(context, schedule)
                    ScheduleAlarmScheduler.schedule(context, schedule) // next occurrence
                }
            } finally {
                pending.finish()
            }
        }
    }
}

/** Registered dynamically by the WatchdogService; applies SCREEN_OFF schedules. */
class ScreenStateReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent?) {
        if (intent?.action != Intent.ACTION_SCREEN_OFF) return
        val pending = goAsync()
        CoroutineScope(Dispatchers.IO).launch {
            try {
                val db = SQDatabase.get(context)
                db.scheduleDao().getActiveByTrigger("SCREEN_OFF").forEach { schedule ->
                    ScheduleRunner.applySchedule(context, schedule)
                }
            } finally {
                pending.finish()
            }
        }
    }
}
