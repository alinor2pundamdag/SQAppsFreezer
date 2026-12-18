package com.sqappsfreezer.engine

import com.sqappsfreezer.data.FreezeLevel

data class FreezeResult(
    val success: Boolean,
    val message: String = "",
    val level: FreezeLevel? = null
)

/**
 * Contract for every freeze backend.
 * Implementations: ShizukuEngine (primary), AccessibilityEngine (fallback),
 * DeviceOwnerEngine (optional power mode).
 */
interface FreezeEngine {
    val name: String

    /** True when this engine can actually perform freeze operations right now. */
    suspend fun isAvailable(): Boolean

    suspend fun freeze(packageName: String, level: FreezeLevel, userId: Int = 0): FreezeResult
    suspend fun unfreeze(packageName: String, userId: Int = 0): FreezeResult
    suspend fun isFrozen(packageName: String, userId: Int = 0): Boolean

    /** Human-readable status for the dashboard pill (LIVE / DEGRADED / OFFLINE). */
    suspend fun statusText(): String
}

/**
 * Package-name validation + shell quoting. Package names come from the package
 * manager (safe) but ALSO from imported profile JSON (untrusted) — they are
 * interpolated into `sh -c` commands, so anything that is not a plain dotted
 * package name must be rejected before it reaches the shell.
 */
object PackageNames {
    private val REGEX = Regex("^[A-Za-z0-9_]+(\\.[A-Za-z0-9_]+)+$")

    fun isValid(pkg: String): Boolean = REGEX.matches(pkg)

    /** Single-quote for POSIX sh; embedded quotes are escaped. */
    fun quote(pkg: String): String = "'" + pkg.replace("'", "'\\''") + "'"
}

/**
 * Critical packages that must NEVER be frozen. Freezing these can brick the device or
 * break the freeze engine itself — the #1 cause of "the app freezes itself / force-stops".
 */
object Blocklist {
    val packages: Set<String> = setOf(
        "android",
        "com.android.systemui",
        "com.android.settings",
        "com.android.phone",
        "com.android.providers.media",
        "com.android.providers.contacts",
        "com.android.providers.telephony",
        "com.google.android.gms",
        "com.google.android.gsf",
        "com.google.android.packageinstaller",
        "com.android.vending",
        "com.android.permissioncontroller",
        "com.google.android.permissioncontroller",
        // Shizuku (our primary engine) + its helper
        "moe.shizuku.manager",
        "moe.shizuku.privileged.api",
        // Self
        "com.sqappsfreezer",
        // Common launchers (freezing the home app bricks navigation)
        "com.android.launcher",
        "com.android.launcher3",
        "com.google.android.apps.nexuslauncher",
        "com.hihonor.android.launcher",
        "com.huawei.android.launcher",
        "com.miui.home",
        "com.sec.android.app.launcher",
        "com.oppo.launcher",
        "com.vivo.launcher",
        "com.bbk.launcher2",
        "com.onepluslauncher",
        // Common keyboards (freezing the IME makes typing impossible)
        "com.google.android.inputmethod.latin",
        "com.android.inputmethod.latin",
        "com.huawei.inputmethod",
        "com.baidu.input",
        "com.sohu.inputmethod.sogou",
        "com.iflytek.inputmethod"
    )

    fun isBlocked(pkg: String): Boolean = pkg in packages

    /**
     * Dynamic protection: self, static blocklist, the current default HOME launcher,
     * and any enabled input method. Checked before every freeze.
     */
    fun isProtected(context: android.content.Context, pkg: String): Boolean {
        if (pkg == context.packageName) return true
        if (pkg in packages) return true
        try {
            val pm = context.packageManager
            val home = pm.resolveActivity(
                android.content.Intent(android.content.Intent.ACTION_MAIN)
                    .addCategory(android.content.Intent.CATEGORY_HOME),
                android.content.pm.PackageManager.MATCH_DEFAULT_ONLY
            )?.activityInfo?.packageName
            if (pkg == home) return true
        } catch (e: Exception) { }
        try {
            val imm = context.getSystemService(android.view.inputmethod.InputMethodManager::class.java)
            if (imm != null && imm.enabledInputMethodList.any { it.packageName == pkg }) return true
        } catch (e: Exception) { }
        return false
    }
}
