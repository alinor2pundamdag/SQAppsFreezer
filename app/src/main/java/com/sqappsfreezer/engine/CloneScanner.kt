package com.sqappsfreezer.engine

import android.content.Context

/**
 * Detects duplicate / cloned apps (Dual Apps, App Twin, work profile, Parallel Space).
 * Clones live in a different Android user, so `getInstalledApplications` (user 0) misses them.
 * We enumerate users via Shizuku shell and compare package sets per user.
 */
object CloneScanner {

    data class CloneInfo(val pkg: String, val userId: Int, val userName: String)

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
        users.forEach { (id, _) ->
            val out = engine.shell("pm list packages --user $id")
            perUser[id] = out.lineSequence()
                .map { it.removePrefix("package:").trim() }
                .filter { it.isNotBlank() }
                .toSet()
        }

        val current = perUser[currentUser] ?: emptySet()
        val result = ArrayList<CloneInfo>()
        for ((id, name) in users) {
            if (id == currentUser) continue
            val set = perUser[id] ?: continue
            for (pkg in set) {
                if (pkg in current && !Blocklist.isBlocked(pkg)) {
                    result.add(CloneInfo(pkg, id, name.ifBlank { "user $id" }))
                }
            }
        }
        return result.distinctBy { it.pkg to it.userId }
    }
}