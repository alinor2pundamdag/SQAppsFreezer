package com.sqappsfreezer.watchdog

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import com.sqappsfreezer.data.SQDatabase
import com.sqappsfreezer.data.effectivePackage
import com.sqappsfreezer.engine.EngineRouter
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch

/** On boot: restart the watchdog and reconcile frozen state from Room. */
class BootReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent?) {
        if (intent?.action != Intent.ACTION_BOOT_COMPLETED) return
        // Ask the next cold start to play the loading animation once.
        try {
            context.getSharedPreferences("sq_launch", Context.MODE_PRIVATE)
                .edit().putBoolean("loader_after_boot", true).apply()
        } catch (e: Exception) { }
        // Starting an FGS from BOOT_COMPLETED is restricted on Android 12+; never crash here.
        try { WatchdogService.start(context) } catch (e: Exception) { }
        CoroutineScope(Dispatchers.IO).launch {
            try {
                val db = SQDatabase.get(context)
                com.sqappsfreezer.watchdog.ScheduleAlarmScheduler.rescheduleAll(context, db.scheduleDao().getAll())
            } catch (e: Exception) { }
        }
        CoroutineScope(Dispatchers.IO).launch {
            try {
                val db = SQDatabase.get(context)
                val router = EngineRouter(context)
                // One-shot read — never collect an infinite Room Flow here.
                db.appDao().observeFrozen().first().forEach { app ->
                    // L1 Throttle is not a durable disable; don't flip its state.
                    if (app.freezeLevel == com.sqappsfreezer.data.FreezeLevel.THROTTLE.code) return@forEach
                    val actuallyFrozen = router.isFrozen(app.effectivePackage(), app.userId)
                    if (actuallyFrozen != app.isFrozen) {
                        db.appDao().upsert(app.copy(isFrozen = actuallyFrozen))
                    }
                }
            } catch (e: Exception) { }
        }
    }
}

/** Handles the "Panic Unfreeze All" notification action. */
class PanicReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent?) {
        if (intent?.action != WatchdogService.ACTION_PANIC_UNFREEZE) return
        CoroutineScope(Dispatchers.IO).launch {
            try {
                val db = SQDatabase.get(context)
                val router = EngineRouter(context)
                db.appDao().observeFrozen().first().forEach { app ->
                    val result = router.unfreeze(app.packageName)
                    db.appDao().upsert(app.copy(isFrozen = !result.success, lastActionTime = System.currentTimeMillis()))
                    db.logDao().insert(
                        com.sqappsfreezer.data.FreezeLog(
                            packageName = app.packageName,
                            action = "UNFREEZE",
                            level = app.freezeLevel,
                            engine = "PANIC",
                            trigger = "PANIC",
                            success = result.success,
                            message = result.message
                        )
                    )
                }
            } catch (e: Exception) { }
        }
    }
}
