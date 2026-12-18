package com.sqappsfreezer.engine

import android.content.Context
import android.content.pm.PackageManager
import com.sqappsfreezer.data.FreezeLevel
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import rikka.shizuku.Shizuku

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
            if (!PackageNames.isValid(packageName) || userId < 0) {
                return@withContext FreezeResult(false, "Invalid package name", level)
            }
            if (Blocklist.isProtected(context, packageName)) {
                return@withContext FreezeResult(false, "Protected: critical app — not frozen", level)
            }
            if (!isAvailable()) {
                return@withContext FreezeResult(false, "Shizuku unavailable", level)
            }
            val u = userId
            val q = PackageNames.quote(packageName)
            val cmd = when (level) {
                FreezeLevel.THROTTLE -> "am set-inactive $q true"
                FreezeLevel.SUSPEND -> "am force-stop --user $u $q"
                FreezeLevel.HARD_FREEZE -> "am force-stop --user $u $q; pm disable-user --user $u $q"
                FreezeLevel.NUCLEAR -> "pm uninstall --user $u $q"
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
            if (!PackageNames.isValid(packageName) || userId < 0) {
                return@withContext FreezeResult(false, "Invalid package name")
            }
            if (!isAvailable()) return@withContext FreezeResult(false, "Shizuku unavailable")
            val u = userId
            val q = PackageNames.quote(packageName)
            val cmd = if (u == 0) {
                "pm enable --user 0 $q; pm install-existing --user 0 $q; am set-inactive $q false"
            } else {
                "pm enable --user $u $q; pm install-existing --user $u $q"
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
                    // Throttle (set-inactive) never disables the package, so
                    // enabled-state cannot verify it. Report "not frozen" so
                    // integrity checks never flip a throttled app's state.
                    FreezeLevel.THROTTLE -> false
                    // Force-stop does not disable either; enabled-state stays
                    // true. Only the shell exit code verifies SUSPEND.
                    FreezeLevel.SUSPEND -> false
                    FreezeLevel.HARD_FREEZE, FreezeLevel.NUCLEAR -> !info.enabled
                }
            } else {
                // Clone / other user: verify via shell (PackageManager only sees user 0).
                when (level) {
                    FreezeLevel.HARD_FREEZE -> {
                        // Targeted query: only this package, disabled set.
                        val (_, out) = runShell("pm list packages -d --user $userId ${PackageNames.quote(packageName)}")
                        out.lineSequence().any { it.trim() == "package:$packageName" }
                    }
                    FreezeLevel.NUCLEAR -> {
                        // Uninstalled-for-user = frozen. Absent from the enabled list.
                        val (_, out) = runShell("pm list packages --user $userId ${PackageNames.quote(packageName)}")
                        out.lineSequence().none { it.trim() == "package:$packageName" }
                    }
                    // Force-stop keeps the package enabled; cannot verify here.
                    FreezeLevel.SUSPEND -> false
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
        var process: Process? = null
        return try {
            val method = Shizuku::class.java.getDeclaredMethod(
                "newProcess",
                Array<String>::class.java,
                Array<String>::class.java,
                String::class.java
            ).apply { isAccessible = true }
            @Suppress("UNCHECKED_CAST")
            val p = method.invoke(null, arrayOf("sh", "-c", command), null, null) as Process
            process = p
            // Drain stdout AND stderr concurrently: reading only stdout while
            // stderr fills its pipe (>64KB) deadlocks the child forever.
            val outBuf = StringBuilder()
            val errBuf = StringBuilder()
            // Daemon threads: on a timeout the Shizuku remote process may not
            // close its streams, and non-daemon threads would leak forever.
            val tOut = Thread { try { p.inputStream.bufferedReader().forEachLine { outBuf.append(it).append("\n") } } catch (e: Exception) { } }
            val tErr = Thread { try { p.errorStream.bufferedReader().forEachLine { errBuf.append(it).append("\n") } } catch (e: Exception) { } }
            tOut.isDaemon = true; tErr.isDaemon = true
            tOut.start(); tErr.start()
            val waiter = Thread { try { p.waitFor() } catch (e: Exception) { } }
            waiter.isDaemon = true
            waiter.start()
            waiter.join(60_000)
            if (waiter.isAlive) {
                p.destroyForcibly()
                return -1 to "shell timeout: $command"
            }
            tOut.join(2000); tErr.join(2000)
            val exit = p.exitValue()
            val combined = buildString {
                append(outBuf)
                if (errBuf.isNotEmpty()) {
                    if (isNotEmpty()) append("\n")
                    append(errBuf)
                }
            }
            exit to combined
        } catch (e: Exception) {
            try { process?.destroyForcibly() } catch (ignored: Exception) { }
            -1 to (e.message ?: "shell error")
        }
    }
}