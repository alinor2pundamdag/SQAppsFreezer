package com.sqappsfreezer.engine

import android.content.Context
import com.sqappsfreezer.data.FreezeLevel

/**
 * Capability-based engine selection with fallback chain:
 * Shizuku (primary, durable) -> Accessibility (fallback, force-stop only).
 * Device Owner is an optional power mode, probed but not auto-used.
 */
class EngineRouter(context: Context) {
    private val shizuku = ShizukuEngine(context.applicationContext)
    private val accessibility = AccessibilityEngine(context.applicationContext)

    val engines: List<FreezeEngine> = listOf(shizuku, accessibility)

    suspend fun primaryAvailable(): FreezeEngine? =
        engines.firstOrNull { it.isAvailable() }

    suspend fun freeze(packageName: String, level: FreezeLevel, userId: Int = 0): FreezeResult {
        for (engine in engines) {
            if (engine.isAvailable()) {
                val result = engine.freeze(packageName, level, userId)
                if (result.success) return result
            }
        }
        return FreezeResult(false, "No engine available (enable Shizuku or Accessibility)")
    }

    suspend fun unfreeze(packageName: String, userId: Int = 0): FreezeResult {
        for (engine in engines) {
            if (engine.isAvailable()) {
                val result = engine.unfreeze(packageName, userId)
                if (result.success) return result
            }
        }
        return FreezeResult(false, "No engine available to unfreeze")
    }

    suspend fun isFrozen(packageName: String, userId: Int = 0): Boolean =
        engines.any { it.isAvailable() && it.isFrozen(packageName, userId) }

    suspend fun statusText(): String {
        val primary = primaryAvailable()
        return primary?.statusText() ?: "OFFLINE — no engine"
    }
}
