package com.sqappsfreezer.engine

import android.content.Context

/**
 * Detects duplicate / cloned apps (Dual Apps, App Twin, work profile, Parallel Space).
 * Clones live in a different Android user, so `getInstalledApplications` (user 0) misses them.
 * We enumerate users via Shizuku shell and compare package sets per user.
 *
 * Per user we issue exactly TWO queries (full package list + disabled list), so the
 * frozen state of every clone is known at scan time — no per-app shell round trips.
 */
object CloneScanner {

    data class CloneInfo(val pkg: String, val userId: Int, val userName: String, val frozen: Boolean = false)

    suspend fun detect(context: Context): List<CloneInfo> {
        val engine = ShizukuEngine(context)
        if (!engine.isAvailable()) return emptyList()

        val usersOut = engine.shell("pm list users")
        // UserInfo{0:Owner:c13} / UserInfo{999:Clone:...}
        val users = Regex("UserInfo\\{(\\d+):([^:]*):")
            .findAll(usersOut)
            .map { it.groupValues[1].toInt() to it.groupValues[2] }
            .toList()
        if (users.isEmpty()) return emptyList()

        val currentUser = 0
        val perUser = HashMap<Int, Set<String>>()
        val disabledPerUser = HashMap<Int, Set<String>>()
        users.forEach { (id, _) ->
            perUser[id] = packages(engine, "pm list packages --user $id")
            // The disabled set gives every clone's true frozen state in one query.
            disabledPerUser[id] = packages(engine, "pm list packages -d --user $id")
        }

        val current = perUser[currentUser] ?: emptySet()
        val result = ArrayList<CloneInfo>()
        for ((id, name) in users) {
            if (id == currentUser) continue
            val set = perUser[id] ?: continue
            val disabled = disabledPerUser[id] ?: emptySet()
            for (pkg in set) {
                if (pkg in current && !Blocklist.isBlocked(pkg)) {
                    result.add(CloneInfo(pkg, id, name.ifBlank { "user $id" }, pkg in disabled))
                }
            }
        }
        return result.distinctBy { it.pkg to it.userId }
    }

    private suspend fun packages(engine: ShizukuEngine, cmd: String): Set<String> =
        engine.shell(cmd).lineSequence()
            .map { it.removePrefix("package:").trim() }
            .filter { it.isNotBlank() }
            .toSet()
}
