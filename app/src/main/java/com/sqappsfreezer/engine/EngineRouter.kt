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
        if (!PackageNames.isValid(packageName) || userId < 0) {
            return FreezeResult(false, "Invalid package name", level)
        }
        // Shizuku is the primary engine. If it is available but the freeze
        // fails, surface ITS error — never silently fall through to the
        // Accessibility engine, which would open the system App Info screen
        // for every app (Freeze All would hang the phone).
        if (shizuku.isAvailable()) {
            val result = shizuku.freeze(packageName, level, userId)
            return if (result.success) result
            else FreezeResult(false, "Shizuku freeze failed: ${result.message}", level)
        }
        // Shizuku offline: Accessibility is the only remaining option.
        if (accessibility.isAvailable()) {
            val result = accessibility.freeze(packageName, level, userId)
            if (result.success) return result
        }
        return FreezeResult(false, "No engine available (enable Shizuku or Accessibility)")
    }

    suspend fun unfreeze(packageName: String, userId: Int = 0): FreezeResult {
        if (!PackageNames.isValid(packageName) || userId < 0) {
            return FreezeResult(false, "Invalid package name")
        }
        // Accessibility cannot undo a durable disable — never let its
        // "nothing to undo" success mask a failed Shizuku unfreeze.
        val shizukuResult = if (shizuku.isAvailable()) shizuku.unfreeze(packageName, userId) else null
        if (shizukuResult != null && shizukuResult.success) return shizukuResult
        if (shizukuResult != null) {
            return FreezeResult(false, "Unfreeze failed: ${shizukuResult.message}")
        }
        return FreezeResult(false, "No engine available to unfreeze")
    }

    suspend fun isFrozen(packageName: String, userId: Int = 0): Boolean {
        // Prefer the Shizuku verdict (PackageManager enabled-state). The
        // Accessibility engine cannot reliably tell (runningAppProcesses only
        // lists our own processes), so it must never flip DB state.
        if (shizuku.isAvailable()) return shizuku.isFrozen(packageName, userId)
        return false
    }

    suspend fun statusText(): String {
        val primary = primaryAvailable()
        return primary?.statusText() ?: "OFFLINE — no engine"
    }
}
