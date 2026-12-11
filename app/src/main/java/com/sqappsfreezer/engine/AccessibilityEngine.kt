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
            val tapped = service.tapForceStop(timeoutMs = 4000)
            if (tapped) {
                FreezeResult(true, "Force-stopped (not durable — use Shizuku for L3)", level)
            } else {
                FreezeResult(false, "Force Stop button not found (OEM dialog?)", level)
            }
        }

    override suspend fun unfreeze(packageName: String, userId: Int): FreezeResult =
        withContext(Dispatchers.IO) {
            // Force-stopped apps revive on next manual launch; nothing to undo here.
            FreezeResult(true, "Nothing to undo — app revives on next launch")
        }

    override suspend fun isFrozen(packageName: String, userId: Int): Boolean =
        withContext(Dispatchers.IO) {
            val am = context.getSystemService(Context.ACTIVITY_SERVICE) as android.app.ActivityManager
            am.runningAppProcesses.none { it.processName == packageName }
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
            val root = rootInActiveWindow ?: continue
            val found = findClickable(root, label)
            if (found != null) {
                val ok = found.performAction(android.view.accessibility.AccessibilityNodeInfo.ACTION_CLICK)
                if (ok) return true
            }
            Thread.sleep(150)
        }
        return false
    }

    fun tapForceStop(timeoutMs: Long = 4000): Boolean {
        if (!tapByText("Force stop", timeoutMs)) return false
        // OEM confirmation dialog ("Force stop?" -> OK / Force stop)
        tapByText("OK", 1500)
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
