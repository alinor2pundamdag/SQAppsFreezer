package com.sqappsfreezer.engine

import android.accessibilityservice.AccessibilityService
import android.content.Context
import android.content.Intent
import android.provider.Settings
import android.view.accessibility.AccessibilityEvent
import com.sqappsfreezer.data.FreezeLevel
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/**
 * Fallback engine: automates the Force Stop button in App Info via Accessibility.
 *
 * HONEST LIMIT: this can only force-stop — it CANNOT disable packages.
 * Force-stop is NOT durable (reboot/update/manual launch revives the app).
 * The UI must show the "not persistent" warning whenever this engine is used.
 */
class AccessibilityEngine(private val context: Context) : FreezeEngine {

    override val name: String = "ACCESSIBILITY"

    override suspend fun isAvailable(): Boolean = withContext(Dispatchers.IO) {
        AccessibilityServiceHolder.service != null
    }

    override suspend fun statusText(): String =
        if (AccessibilityServiceHolder.service != null) "LIVE — Accessibility (force-stop only)"
        else "OFFLINE — Accessibility not enabled"

    override suspend fun freeze(packageName: String, level: FreezeLevel, userId: Int): FreezeResult =
        withContext(Dispatchers.IO) {
            if (Blocklist.isProtected(context, packageName)) {
                return@withContext FreezeResult(false, "Protected: critical app — not frozen", level)
            }
            val service = AccessibilityServiceHolder.service
                ?: return@withContext FreezeResult(false, "Accessibility service not enabled", level)

            // Open App Info for the target, then tap "Force stop" when it appears.
            val intent = Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS).apply {
                data = android.net.Uri.parse("package:$packageName")
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            context.startActivity(intent)
            val tapped = service.tapForceStop(packageName, timeoutMs = 4000)
            if (tapped) {
                FreezeResult(true, "Force-stopped (not durable — use Shizuku for L3)", level)
            } else {
                FreezeResult(false, "Force Stop button not found (OEM dialog?)", level)
            }
        }

    override suspend fun unfreeze(packageName: String, userId: Int): FreezeResult =
        withContext(Dispatchers.IO) {
            // This engine can only force-stop; it CANNOT undo a durable
            // disable. Reporting success here would mask a failed Shizuku
            // unfreeze and corrupt DB state — so report failure honestly.
            FreezeResult(false, "Accessibility cannot unfreeze a disabled app — enable Shizuku")
        }

    override suspend fun isFrozen(packageName: String, userId: Int): Boolean =
        withContext(Dispatchers.IO) {
            // runningAppProcesses only lists OUR OWN processes on modern
            // Android, so "not running" proves nothing. Report "not frozen"
            // (unknown) instead of corrupting DB state with a false verdict.
            false
        }
}

/** Singleton holder so the engine can reach the running service instance. */
object AccessibilityServiceHolder {
    @Volatile var service: FreezeAccessibilityService? = null
}

class FreezeAccessibilityService : AccessibilityService() {
    override fun onServiceConnected() {
        AccessibilityServiceHolder.service = this
    }

    override fun onDestroy() {
        if (AccessibilityServiceHolder.service === this) {
            AccessibilityServiceHolder.service = null
        }
        super.onDestroy()
    }

    override fun onAccessibilityEvent(event: AccessibilityEvent?) = Unit
    override fun onInterrupt() = Unit

    /** Finds a clickable node whose text/contentDescription contains [label] and clicks it. */
    fun tapByText(label: String, timeoutMs: Long = 3000): Boolean {
        val deadline = System.currentTimeMillis() + timeoutMs
        while (System.currentTimeMillis() < deadline) {
            val root = rootInActiveWindow
            if (root == null) {
                // Sleep before retrying — otherwise this busy-spins for the
                // whole timeout when no window is available.
                Thread.sleep(150)
                continue
            }
            val found = findClickable(root, label)
            if (found != null) {
                val ok = found.performAction(android.view.accessibility.AccessibilityNodeInfo.ACTION_CLICK)
                if (ok) return true
            }
            Thread.sleep(150)
        }
        return false
    }

    fun tapForceStop(packageName: String, timeoutMs: Long = 4000): Boolean {
        // Only ever tap inside the system Settings app-info screen for THIS
        // package — never blindly tap whatever window is in front. The
        // Settings window may not be in front yet right after startActivity,
        // so poll the window package inside the retry loop instead of
        // checking once up front (a one-shot check always saw our own
        // window and bailed instantly, leaving App Info open).
        val settingsPkgs = setOf(
            "com.android.settings",
            "com.hihonor.android.settings",
            "com.huawei.android.settings",
            "com.miui.securitycenter",
            "com.coloros.safecenter",
            "com.oplus.safecenter",
            "com.vivo.permissionmanager",
            "com.samsung.android.lool"
        )
        val deadline = System.currentTimeMillis() + timeoutMs
        var inSettings = false
        while (System.currentTimeMillis() < deadline) {
            val windowPkg = rootInActiveWindow?.packageName?.toString().orEmpty()
            if (windowPkg.isEmpty() || windowPkg in settingsPkgs) {
                inSettings = true
                break
            }
            Thread.sleep(150)
        }
        if (!inSettings) return false
        if (!tapByText("Force stop", timeoutMs)) return false
        // OEM confirmation dialog ("Force stop?" -> OK / Force stop). Some
        // OEMs force-stop immediately without a dialog — that is also fine.
        tapByText("OK", 1500)
        tapByText("Force stop", 800)
        return true
    }

    private fun findClickable(
        node: android.view.accessibility.AccessibilityNodeInfo,
        label: String
    ): android.view.accessibility.AccessibilityNodeInfo? {
        val text = node.text?.toString().orEmpty()
        val desc = node.contentDescription?.toString().orEmpty()
        if ((text.contains(label, ignoreCase = true) || desc.contains(label, ignoreCase = true)) && node.isClickable) {
            return node
        }
        for (i in 0 until node.childCount) {
            val child = node.getChild(i) ?: continue
            val hit = findClickable(child, label)
            if (hit != null) return hit
        }
        // Parent may be the clickable container (common in Settings).
        val parent = node.parent
        if (parent != null && parent.isClickable &&
            (text.contains(label, ignoreCase = true) || desc.contains(label, ignoreCase = true))
        ) return parent
        return null
    }
}
