package com.sqappsfreezer.engine

import android.app.usage.UsageEvents
import android.app.usage.UsageStatsManager
import android.content.Context
import android.content.pm.ApplicationInfo

/**
 * A "zombie" = an app that is still resident in RAM in the background even
 * though the user rarely (or never) opens it. Freezing it reclaims RAM with
 * no real loss of functionality.
 */
data class ZombieCandidate(
    val packageName: String,
    val appName: String,
    val ramKb: Long = 0,
    val lastUsedAgoMs: Long = Long.MAX_VALUE,
    val reason: String = ""
)

/**
 * Finds real background RAM hogs instead of just "most used apps".
 *
 * Primary signal : per-app PSS from `dumpsys meminfo` (via Shizuku).
 * Secondary      : UsageStats last-used time.
 *
 * Only user (non-system) apps are considered. Blocked packages (launchers,
 * GMS, SystemUI, Shizuku, self, …), the current foreground app, and apps the
 * user actually opened recently are skipped.
 */
object ZombieDetector {

    private const val MIN_RAM_KB = 50_000L              // ~50 MB resident in RAM
    private const val STALE_MS = 3L * 3600 * 1000       // not opened in the last 3h
    private const val RARE_MS = 7L * 24 * 3600 * 1000   // no-Shizuku fallback: 7 days

    suspend fun scan(context: Context): List<ZombieCandidate> {
        val now = System.currentTimeMillis()
        val pm = context.packageManager

        // 1) Resident RAM per package (Shizuku, best effort).
        val ramByPkg = HashMap<String, Long>()
        try {
            val engine = ShizukuEngine(context)
            if (engine.isAvailable()) {
                val out = engine.shell("dumpsys meminfo")
                var inSection = false
                val rx = Regex("^\\s*([\\d,]+)\\s*[kK][bB]?\\s*:\\s*(\\S+)")
                out.lineSequence().forEach { line ->
                    if (line.contains("Total PSS by process", ignoreCase = true)) {
                        inSection = true
                        return@forEach
                    }
                    if (inSection) {
                        if (line.isBlank() || !line.contains(":")) {
                            inSection = false
                            return@forEach
                        }
                        val m = rx.find(line) ?: return@forEach
                        val kb = m.groupValues[1].replace(",", "").toLongOrNull() ?: return@forEach
                        val pkg = m.groupValues[2].substringBefore(":")
                        ramByPkg[pkg] = (ramByPkg[pkg] ?: 0L) + kb
                    }
                }
            }
        } catch (e: Exception) { /* Shizuku gone — fall back to usage-only */ }

        // 2) Last-used time + foreground time (Usage Access, best effort).
        val lastUsed = HashMap<String, Long>()
        val fgTime = HashMap<String, Long>()
        try {
            val usm = context.getSystemService(Context.USAGE_STATS_SERVICE) as? UsageStatsManager
            usm?.queryUsageStats(UsageStatsManager.INTERVAL_DAILY, now - 30L * 24 * 3600 * 1000, now)
                ?.forEach { s ->
                    lastUsed[s.packageName] = maxOf(lastUsed[s.packageName] ?: 0L, s.lastTimeUsed)
                    fgTime[s.packageName] = (fgTime[s.packageName] ?: 0L) + s.totalTimeInForeground
                }
        } catch (e: Exception) { }

        // Without Usage Access we cannot tell what is "rarely used" — skip rather than guess.
        if (lastUsed.isEmpty()) return emptyList()

        val currentFg = currentForegroundPackage(context)
        val self = context.packageName
        val result = ArrayList<ZombieCandidate>()

        val candidates = HashSet<String>(ramByPkg.keys).apply { addAll(lastUsed.keys) }
        candidates.forEach { pkg ->
            if (pkg == self || pkg == currentFg) return@forEach
            if (Blocklist.isBlocked(pkg)) return@forEach

            val ai = try { pm.getApplicationInfo(pkg, 0) } catch (e: Exception) { null } ?: return@forEach
            // User apps only — never suggest freezing system packages.
            if ((ai.flags and ApplicationInfo.FLAG_SYSTEM) != 0) return@forEach

            val ram = ramByPkg[pkg] ?: 0L
            val last = lastUsed[pkg] ?: 0L
            val ago = if (last <= 0L) Long.MAX_VALUE else now - last
            val fg = fgTime[pkg] ?: 0L

            val ramZombie = ram >= MIN_RAM_KB && (ago == Long.MAX_VALUE || ago >= STALE_MS)
            val rareZombie = ram == 0L && ago >= RARE_MS && fg > 120_000L
            if (!ramZombie && !rareZombie) return@forEach

            val label = try { pm.getApplicationLabel(ai).toString() } catch (e: Exception) { pkg }
            val reason = if (ram > 0L) {
                buildString {
                    append(fmtMb(ram)); append(" RAM")
                    if (ago == Long.MAX_VALUE) append(" · never opened") else { append(" · "); append(fmtAgo(ago)) }
                }
            } else {
                "Rarely used · ${fmtAgo(ago)}"
            }

            result.add(ZombieCandidate(pkg, label, ram, ago, reason))
        }

        return result
            .sortedWith(compareByDescending<ZombieCandidate> { it.ramKb }.thenByDescending { it.lastUsedAgoMs })
            .take(8)
    }

    private fun currentForegroundPackage(context: Context): String? {
        return try {
            val usm = context.getSystemService(Context.USAGE_STATS_SERVICE) as? UsageStatsManager ?: return null
            val now = System.currentTimeMillis()
            val events = usm.queryEvents(now - 2 * 60_000L, now) ?: return null
            val e = UsageEvents.Event()
            var last: String? = null
            while (events.hasNextEvent()) {
                events.getNextEvent(e)
                if (e.eventType == UsageEvents.Event.ACTIVITY_RESUMED ||
                    e.eventType == UsageEvents.Event.MOVE_TO_FOREGROUND
                ) {
                    last = e.packageName
                }
            }
            last
        } catch (e: Exception) { null }
    }

    private fun fmtMb(kb: Long): String =
        if (kb >= 1024L) String.format(java.util.Locale.US, "%.0f MB", kb / 1024.0) else "$kb KB"

    private fun fmtAgo(ms: Long): String {
        val h = ms / 3_600_000L
        return when {
            h < 1L -> "just now"
            h < 24L -> "${h}h ago"
            else -> "${h / 24L}d ago"
        }
    }
}