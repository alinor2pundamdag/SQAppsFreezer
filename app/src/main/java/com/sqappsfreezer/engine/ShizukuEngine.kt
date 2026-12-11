package com.sqappsfreezer.engine

import android.content.Context
import android.content.pm.PackageManager
import com.sqappsfreezer.data.FreezeLevel
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import rikka.shizuku.Shizuku
import java.io.BufferedReader
import java.io.InputStreamReader

/**
 * Primary engine: runs shell commands through the Shizuku binder (UID 2000).
 *
 * Levels:
 *  L1 Throttle    -> am set-inactive <pkg> true
 *  L2 Suspend     -> am force-stop --user <uid> <pkg>
 *  L3 Hard Freeze -> am force-stop + pm disable-user --user <uid> <pkg>   (DEFAULT, durable)
 *  L4 Nuclear     -> pm uninstall --user <uid> <pkg>                      (advanced, double-confirm)
 *
 * userId supports clone/dual-app profiles (per-user freeze).
 */
class ShizukuEngine(private val context: Context) : FreezeEngine {

    override val name: String = "SHIZUKU"

    override suspend fun isAvailable(): Boolean = withContext(Dispatchers.IO) {
        try {
            Shizuku.pingBinder() && Shizuku.checkSelfPermission() == PackageManager.PERMISSION_GRANTED
        } catch (e: Exception) {
            false
        }
    }

    override suspend fun statusText(): String = try {
        when {
            !pingBinderSafe() -> "OFFLINE — Shizuku not running"
            Shizuku.checkSelfPermission() != PackageManager.PERMISSION_GRANTED -> "DEGRADED — permission needed"
            else -> "LIVE — Shizuku connected"
        }
    } catch (e: Exception) {
        "OFFLINE — Shizuku unavailable"
    }

    private fun pingBinderSafe(): Boolean = try {
        Shizuku.pingBinder()
    } catch (e: Exception) {
        false
    }

    override suspend fun freeze(packageName: String, level: FreezeLevel, userId: Int): FreezeResult =
        withContext(Dispatchers.IO) {
            if (Blocklist.isProtected(context, packageName)) {
                return@withContext FreezeResult(false, "Protected: critical app — not frozen", level)
            }
            if (!isAvailable()) {
                return@withContext FreezeResult(false, "Shizuku unavailable", level)
            }
            val u = userId
            val cmd = when (level) {
                FreezeLevel.THROTTLE -> "am set-inactive $packageName true"
                FreezeLevel.SUSPEND -> "am force-stop --user $u $packageName"
                FreezeLevel.HARD_FREEZE -> "am force-stop --user $u $packageName; pm disable-user --user $u $packageName"
                FreezeLevel.NUCLEAR -> "pm uninstall --user $u $packageName"
            }
            val (exit, out) = runShell(cmd)
            val ok = when (level) {
                // set-inactive / force-stop cannot be reliably re-read; trust the shell exit code.
                FreezeLevel.THROTTLE, FreezeLevel.SUSPEND -> exit == 0
                FreezeLevel.HARD_FREEZE, FreezeLevel.NUCLEAR -> exit == 0 && isFrozenInternal(packageName, level, u)
            }
            FreezeResult(
                success = ok,
                message = if (ok) "Frozen (${level.label})" else "Failed: $out".trim(),
                level = level
            )
        }

    override suspend fun unfreeze(packageName: String, userId: Int): FreezeResult =
        withContext(Dispatchers.IO) {
            if (!isAvailable()) return@withContext FreezeResult(false, "Shizuku unavailable")
            val u = userId
            val cmd = if (u == 0) {
                "pm enable --user 0 $packageName; pm install-existing --user 0 $packageName; am set-inactive $packageName false"
            } else {
                "pm enable --user $u $packageName; pm install-existing --user $u $packageName"
            }
            val (exit, out) = runShell(cmd)
            val ok = exit == 0 && !isFrozenInternal(packageName, FreezeLevel.HARD_FREEZE, u)
            FreezeResult(ok, if (ok) "Unfrozen" else "Unfreeze failed: $out".trim())
        }

    override suspend fun isFrozen(packageName: String, userId: Int): Boolean =
        withContext(Dispatchers.IO) { isFrozenInternal(packageName, FreezeLevel.HARD_FREEZE, userId) }

    private fun isFrozenInternal(packageName: String, level: FreezeLevel, userId: Int): Boolean {
        return try {
            if (userId == 0) {
                val info = context.packageManager.getApplicationInfo(packageName, 0)
                when (level) {
                    FreezeLevel.THROTTLE -> !info.enabled
                    FreezeLevel.SUSPEND -> {
                        val am = context.getSystemService(Context.ACTIVITY_SERVICE) as android.app.ActivityManager
                        am.runningAppProcesses.none { it.processName == packageName }
                    }
                    FreezeLevel.HARD_FREEZE, FreezeLevel.NUCLEAR -> !info.enabled
                }
            } else {
                // Clone / other user: verify via shell (PackageManager only sees user 0).
                when (level) {
                    FreezeLevel.HARD_FREEZE, FreezeLevel.NUCLEAR -> {
                        val (_, out) = runShell("pm list packages -d --user $userId")
                        out.lineSequence().any { it.trim() == "package:$packageName" }
                    }
                    FreezeLevel.SUSPEND -> {
                        val (_, out) = runShell("pm list packages -e --user $userId")
                        !out.lineSequence().any { it.trim() == "package:$packageName" }
                    }
                    FreezeLevel.THROTTLE -> false
                }
            }
        } catch (e: PackageManager.NameNotFoundException) {
            level == FreezeLevel.NUCLEAR
        } catch (e: Exception) {
            false
        }
    }

    /** Public shell helper for feature scanners (clone detection, meminfo). */
    suspend fun shell(command: String): String = withContext(Dispatchers.IO) { runShell(command).second }

    /**
     * Runs a shell command via Shizuku. `Shizuku.newProcess` is private in 13.1.5,
     * so we invoke it reflectively (same signature the library uses internally).
     * Returns (exitCode, combinedOutput).
     */
    private fun runShell(command: String): Pair<Int, String> {
        return try {
            val method = Shizuku::class.java.getDeclaredMethod(
                "newProcess",
                Array<String>::class.java,
                Array<String>::class.java,
                String::class.java
            ).apply { isAccessible = true }
            @Suppress("UNCHECKED_CAST")
            val process = method.invoke(null, arrayOf("sh", "-c", command), null, null) as Process
            val reader = BufferedReader(InputStreamReader(process.inputStream))
            val out = reader.readLines().joinToString("\n")
            val exit = process.waitFor()
            exit to out
        } catch (e: Exception) {
            -1 to (e.message ?: "shell error")
        }
    }
}