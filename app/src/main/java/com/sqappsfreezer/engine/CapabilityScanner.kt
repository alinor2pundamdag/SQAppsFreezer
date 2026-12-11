package com.sqappsfreezer.engine

import android.app.admin.DevicePolicyManager
import android.content.Context
import android.content.pm.PackageManager
import android.os.Build
import rikka.shizuku.Shizuku

data class DeviceCapabilities(
    val androidVersion: String,
    val sdkInt: Int,
    val manufacturer: String,
    val model: String,
    val shizukuRunning: Boolean,
    val shizukuPermitted: Boolean,
    val accessibilityEnabled: Boolean,
    val isDeviceOwnerPossible: Boolean,
    val recommendedEngine: String
)

/** Probes the device at onboarding/splash to pick the right engine tier. */
object CapabilityScanner {

    fun scan(context: Context): DeviceCapabilities {
        val shizukuRunning = try { Shizuku.pingBinder() } catch (e: Exception) { false }
        val shizukuPermitted = try {
            shizukuRunning && Shizuku.checkSelfPermission() == PackageManager.PERMISSION_GRANTED
        } catch (e: Exception) {
            false
        }

        val accessibilityEnabled = try {
            val enabled = SettingsAccessibility.isEnabled(context)
            enabled
        } catch (e: Exception) {
            false
        }

        val dpm = context.getSystemService(Context.DEVICE_POLICY_SERVICE) as DevicePolicyManager
        val doPossible = try {
            // Device Owner provisioning requires a fresh device (no accounts) — we only probe.
            // Constant is hidden in SDK stubs, so use the literal action string.
            dpm.isProvisioningAllowed("android.app.action.PROVISION_DEVICE_OWNER")
        } catch (e: Exception) {
            false
        }

        val recommended = when {
            shizukuPermitted -> "SHIZUKU"
            shizukuRunning -> "SHIZUKU (needs permission)"
            accessibilityEnabled -> "ACCESSIBILITY"
            else -> "NONE — enable Shizuku or Accessibility"
        }

        return DeviceCapabilities(
            androidVersion = Build.VERSION.RELEASE ?: "?",
            sdkInt = Build.VERSION.SDK_INT,
            manufacturer = Build.MANUFACTURER ?: "?",
            model = Build.MODEL ?: "?",
            shizukuRunning = shizukuRunning,
            shizukuPermitted = shizukuPermitted,
            accessibilityEnabled = accessibilityEnabled,
            isDeviceOwnerPossible = doPossible,
            recommendedEngine = recommended
        )
    }
}

private object SettingsAccessibility {
    fun isEnabled(context: Context): Boolean {
        val value = android.provider.Settings.Secure.getString(
            context.contentResolver,
            android.provider.Settings.Secure.ENABLED_ACCESSIBILITY_SERVICES
        ) ?: return false
        return value.contains(context.packageName)
    }
}
