package com.sqappsfreezer.data

import kotlinx.coroutines.flow.Flow
import org.json.JSONArray
import org.json.JSONObject

/** Profile CRUD + JSON export/import (Phase 3 + Phase 7). */
class ProfileRepository(private val db: SQDatabase) {

    fun observeProfiles(): Flow<List<Profile>> = db.profileDao().observeAll()

    suspend fun create(name: String, level: FreezeLevel, packages: List<String>): Long {
        val clean = packages.map { it.trim() }.filter { com.sqappsfreezer.engine.PackageNames.isValid(it) }.distinct()
        val json = JSONArray(clean).toString()
        return db.profileDao().upsert(
            Profile(name = name, freezeLevel = level.code, packageNamesJson = json)
        )
    }

    suspend fun update(profile: Profile): Long = db.profileDao().upsert(profile)

    suspend fun delete(id: Long) = db.profileDao().delete(id)

    suspend fun get(id: Long): Profile? = db.profileDao().get(id)

    fun packagesOf(profile: Profile): List<String> = parsePackages(profile.packageNamesJson)

    /** Export one profile as JSON text (for backup/sharing). */
    fun exportJson(profile: Profile): String {
        val obj = JSONObject().apply {
            put("name", profile.name)
            put("freezeLevel", profile.freezeLevel)
            put("packages", JSONArray(parsePackages(profile.packageNamesJson)))
        }
        return obj.toString(2)
    }

    /** Import from JSON text produced by [exportJson]. Returns new profile id or -1. */
    suspend fun importJson(text: String): Long {
        return try {
            val obj = JSONObject(text)
            val name = obj.optString("name", "Imported profile")
            val level = obj.optInt("freezeLevel", FreezeLevel.HARD_FREEZE.code)
            val arr = obj.optJSONArray("packages") ?: JSONArray()
            // Imported JSON is untrusted: drop anything that is not a plain
            // dotted package name (it later reaches `sh -c` via Shizuku).
            val pkgs = (0 until arr.length()).map { arr.optString(it).trim() }
                .filter { com.sqappsfreezer.engine.PackageNames.isValid(it) }
                .distinct()
            if (pkgs.isEmpty()) return -1L
            create(name, FreezeLevel.fromCode(level), pkgs)
        } catch (e: Exception) {
            -1L
        }
    }

    companion object {
        fun parsePackages(json: String): List<String> = try {
            val arr = JSONArray(json)
            (0 until arr.length()).map { arr.optString(it) }.filter { it.isNotBlank() }
        } catch (e: Exception) {
            emptyList()
        }
    }
}
