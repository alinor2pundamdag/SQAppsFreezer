package com.sqappsfreezer.ui

import android.content.Intent
import android.net.Uri
import android.os.Build
import android.provider.Settings
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowBack
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.sqappsfreezer.watchdog.GamingTile
import com.sqappsfreezer.watchdog.PanicTile
import rikka.shizuku.Shizuku
import androidx.compose.ui.graphics.Color

@Composable
fun SetupScreen(
    setup: SetupStatus,
    onRefresh: () -> Unit,
    onIntegrityCheck: () -> Unit,
    onBack: () -> Unit
) {
    val context = LocalContext.current

    val notifLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { onRefresh() }

    // Shizuku permission result listener
    DisposableEffect(Unit) {
        val listener = Shizuku.OnRequestPermissionResultListener { _, _ -> onRefresh() }
        try { Shizuku.addRequestPermissionResultListener(listener) } catch (e: Exception) {}
        onDispose { try { Shizuku.removeRequestPermissionResultListener(listener) } catch (e: Exception) {} }
    }

    Column(
        modifier = Modifier.fillMaxSize().background(Color.Transparent).padding(16.dp)
            .verticalScroll(rememberScrollState()),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            IconButton(onClick = onBack) { Icon(Icons.Filled.ArrowBack, "Back", tint = TextPrimary) }
            Text("Setup & Permissions", color = NeonCyan, fontSize = 20.sp, fontWeight = FontWeight.Bold)
        }
        Text("Grant these so freeze can work reliably. Each step is optional but improves coverage.", color = TextMuted, fontSize = 12.sp)

        // Shizuku
        if (!setup.shizukuPermitted) {
            SetupRow(
                title = "Shizuku (primary engine)",
                status = if (setup.shizukuRunning) "Permission needed" else "Not running",
                ok = false,
                actionLabel = if (setup.shizukuRunning) "Grant" else "Request",
                onAction = {
                    try {
                        if (!setup.shizukuRunning) {
                            context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse("https://shizuku.rikka.app/download/")))
                        } else {
                            Shizuku.requestPermission(0)
                        }
                    } catch (e: Exception) {}
                }
            )
            Text(
                "Shizuku: install from Play Store → open → activate via Wireless debugging → return here and tap Grant. Needs re-activation after reboot.",
                color = TextMuted, fontSize = 10.sp
            )
        } else {
            SetupRow("Shizuku (primary engine)", "Granted", true, null, {})
        }

        // Notifications
        SetupRow(
            title = "Notifications",
            status = if (setup.notificationsGranted) "Granted" else "Not granted",
            ok = setup.notificationsGranted,
            actionLabel = if (setup.notificationsGranted) null else "Allow",
            onAction = {
                if (Build.VERSION.SDK_INT >= 33) notifLauncher.launch(android.Manifest.permission.POST_NOTIFICATIONS)
            }
        )

        // Battery optimization
        SetupRow(
            title = "Ignore battery optimization",
            status = if (setup.batteryExempt) "Exempt" else "Optimized (may be killed)",
            ok = setup.batteryExempt,
            actionLabel = if (setup.batteryExempt) null else "Allow",
            onAction = {
                try {
                    context.startActivity(
                        Intent(Settings.ACTION_REQUEST_IGNORE_BATTERY_OPTIMIZATIONS, Uri.parse("package:${context.packageName}"))
                    )
                } catch (e: Exception) {}
            }
        )

        // Usage access
        SetupRow(
            title = "Usage access",
            status = if (setup.usageAccess) "Granted" else "Not granted",
            ok = setup.usageAccess,
            actionLabel = if (setup.usageAccess) null else "Open",
            onAction = { try { context.startActivity(Intent(Settings.ACTION_USAGE_ACCESS_SETTINGS)) } catch (e: Exception) {} }
        )

        // Accessibility (fallback)
        SetupRow(
            title = "Accessibility (fallback engine)",
            status = if (setup.accessibilityEnabled) "Enabled" else "Disabled",
            ok = setup.accessibilityEnabled,
            actionLabel = if (setup.accessibilityEnabled) null else "Open",
            onAction = { try { context.startActivity(Intent(Settings.ACTION_ACCESSIBILITY_SETTINGS)) } catch (e: Exception) {} }
        )

        // Exact alarms
        SetupRow(
            title = "Exact alarms (time schedules)",
            status = if (setup.exactAlarmAllowed) "Allowed" else "Inexact fallback",
            ok = setup.exactAlarmAllowed,
            actionLabel = if (setup.exactAlarmAllowed) null else "Open",
            onAction = {
                try {
                    if (Build.VERSION.SDK_INT >= 31) {
                        context.startActivity(Intent(Settings.ACTION_REQUEST_SCHEDULE_EXACT_ALARM, Uri.parse("package:${context.packageName}")))
                    }
                } catch (e: Exception) {}
            }
        )

        // Quick Settings tiles
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
            Button(
                onClick = { PanicTile.requestAdd(context) },
                modifier = Modifier.weight(1f),
                colors = ButtonDefaults.buttonColors(containerColor = NeonCyan, contentColor = DeepSpace),
                shape = RoundedCornerShape(10.dp)
            ) { Text("Add Panic tile", fontSize = 11.sp) }
            Button(
                onClick = { GamingTile.requestAdd(context) },
                modifier = Modifier.weight(1f),
                colors = ButtonDefaults.buttonColors(containerColor = NeonAqua, contentColor = DeepSpace),
                shape = RoundedCornerShape(10.dp)
            ) { Text("Add Gaming tile", fontSize = 11.sp) }
        }

        // Integrity
        Button(
            onClick = onIntegrityCheck,
            modifier = Modifier.fillMaxWidth(),
            colors = ButtonDefaults.buttonColors(containerColor = SurfaceDark, contentColor = NeonCyan),
            shape = RoundedCornerShape(10.dp)
        ) { Text("Run integrity check & repair", fontSize = 12.sp) }

        Button(
            onClick = onRefresh,
            modifier = Modifier.fillMaxWidth(),
            colors = ButtonDefaults.buttonColors(containerColor = SurfaceDark, contentColor = TextMuted),
            shape = RoundedCornerShape(10.dp)
        ) { Text("Refresh status", fontSize = 12.sp) }

        Text(
            "OEM tip (Honor/MagicOS): Settings → Battery → App launch management → SQAppsFreezer → Manage manually (all ON), then lock it in Recents.",
            color = TextMuted, fontSize = 10.sp
        )

        // Diagnostics: last crash (if any) — proves/disproves "force-stop" cause.
        // Loaded off the main thread (file IO in composition can jank/ANR on
        // a large log) and refreshed whenever this screen is shown.
        var crashLog by remember { mutableStateOf<String?>(null) }
        LaunchedEffect(Unit) {
            crashLog = kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.IO) {
                runCatching {
                    java.io.File(context.filesDir, "crash.log").takeIf { it.exists() }?.readText()?.takeLast(1400)
                }.getOrNull()
            }
        }
        if (!crashLog.isNullOrBlank()) {
            Text("Last crash (diagnostics)", color = NeonRed, fontSize = 12.sp, fontWeight = FontWeight.Medium)
            Text(crashLog ?: "", color = TextMuted, fontSize = 9.sp)
        }
    }
}

@Composable
private fun SetupRow(
    title: String,
    status: String,
    ok: Boolean,
    actionLabel: String?,
    onAction: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(12.dp))
            .background(Color.Transparent)
            .border(1.dp, if (ok) NeonGreen.copy(alpha = 0.5f) else TextMuted.copy(alpha = 0.35f), RoundedCornerShape(12.dp))
            .padding(12.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Column(Modifier.weight(1f)) {
            Text(title, color = TextPrimary, fontSize = 13.sp, fontWeight = FontWeight.Medium)
            Text(status, color = if (ok) NeonGreen else NeonGold, fontSize = 11.sp)
        }
        if (actionLabel != null) {
            Button(
                onClick = onAction,
                colors = ButtonDefaults.buttonColors(containerColor = NeonCyan, contentColor = DeepSpace),
                shape = RoundedCornerShape(8.dp)
            ) { Text(actionLabel, fontSize = 11.sp) }
        }
    }
}