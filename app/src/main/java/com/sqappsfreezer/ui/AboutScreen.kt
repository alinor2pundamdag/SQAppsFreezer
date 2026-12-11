package com.sqappsfreezer.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowBack
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

/** Small coloured info line: a bullet + label + body. */
@Composable
private fun InfoLine(
    marker: String,
    markerColor: Color,
    label: String?,
    body: String,
    fontSize: Int = 12
) {
    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
        Text(marker, color = markerColor, fontSize = fontSize.sp, fontWeight = FontWeight.Bold)
        Column(Modifier.weight(1f)) {
            if (label != null) {
                Text(label, color = markerColor, fontSize = (fontSize + 1).sp, fontWeight = FontWeight.SemiBold)
            }
            Text(body, color = TextPrimary, fontSize = fontSize.sp, lineHeight = (fontSize + 4).sp)
        }
    }
}

/** Glassy content card used by About / Help. */
@Composable
internal fun GlassCard(
    modifier: Modifier = Modifier,
    content: @Composable () -> Unit
) {
    Column(
        modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(14.dp))
            .background(Color.Transparent)
            .border(1.dp, NeonCyan.copy(alpha = 0.22f), RoundedCornerShape(14.dp))
            .padding(12.dp),
        verticalArrangement = Arrangement.spacedBy(7.dp)
    ) { content() }
}

@Composable
fun AboutScreen(onBack: () -> Unit) {
    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .background(Color.Transparent)
            .padding(horizontal = 14.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        item {
            Row(verticalAlignment = Alignment.CenterVertically) {
                IconButton(onClick = onBack) { Icon(Icons.Filled.ArrowBack, "Back", tint = TextPrimary) }
                GradientTitle("ABOUT SQAPPSFREEZER", fontSize = 19.sp)
            }
            GradientRule()
        }

        item {
            GlassCard {
                GradientTitle("SQAppsFreezer", fontSize = 26.sp, fontWeight = FontWeight.ExtraBold)
                Text(
                    "Absolute freeze console for Android — no root required.",
                    color = NeonAqua, fontSize = 13.sp, fontWeight = FontWeight.Medium
                )
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    Pill("v${com.sqappsfreezer.BuildConfig.VERSION_NAME}", NeonCyan)
                    Pill("build ${com.sqappsfreezer.BuildConfig.VERSION_CODE}", NeonAqua)
                    Pill("RELEASE", NeonGreen)
                    Pill("minSdk 29", NeonGold)
                }
                Text(
                    "Built for people who want a faster phone without buying a new one: freeze the apps you rarely use so they stop eating RAM, CPU and battery in the background.",
                    color = TextPrimary, fontSize = 12.sp, lineHeight = 17.sp
                )
            }
        }

        item { GradientTitle("WHAT IT DOES", fontSize = 15.sp) }
        item {
            GlassCard {
                InfoLine("▸", NeonCyan, "Freeze", "Disables a chosen app for your user so it cannot launch or run in the background until you thaw it.", 12)
                InfoLine("▸", NeonAqua, "Thaw", "One tap re-enables the app exactly as it was — data stays intact.", 12)
                InfoLine("▸", NeonPink, "Automate", "Profiles and schedules freeze whole groups automatically (screen-off, time of day, one tap).", 12)
                InfoLine("▸", NeonGold, "Protect", "A watchdog re-applies your intended state and a PANIC button unfreezes everything instantly.", 12)
                InfoLine("▸", NeonGreen, "Observe", "Live monitor, event log, RAM HUD and per-app memory breakdown.", 12)
            }
        }

        item { GradientTitle("FREEZE LEVELS L1 – L4", fontSize = 15.sp) }
        item {
            GlassCard {
                InfoLine("L1", NeonAqua, "Throttle", "am set-inactive — marks the app idle so the system can reclaim it. Lightest, fully reversible.", 12)
                InfoLine("L2", NeonCyan, "Suspend", "am force-stop — kills the app process right now. It can start again by itself.", 12)
                InfoLine("L3", NeonPink, "Hard Freeze  (default)", "force-stop + pm disable-user — durable freeze that survives reboots. This is the recommended level.", 12)
                InfoLine("L4", NeonRed, "Nuclear  (advanced)", "pm uninstall --user 0 — removes the app for your user only; reinstall via store or pm install-existing. Double-confirm armed.", 12)
            }
        }

        item { GradientTitle("CORE FEATURES", fontSize = 15.sp) }
        item {
            GlassCard {
                InfoLine("•", NeonCyan, "Apps tab", "Installed / Non-system / System / Clones filters, search, freeze-all with exception list, live busy state.", 12)
                InfoLine("•", NeonAqua, "Clone detection", "Finds Dual Apps / App Twin / work-profile copies in other Android users and freezes them per-user via Shizuku.", 12)
                InfoLine("•", NeonPink, "Profiles", "Save a set of apps + a freeze level as Gaming, Battery Saver or Custom; apply in one tap. Export / import JSON.", 12)
                InfoLine("•", NeonGold, "Schedules", "Freeze on screen-off or at a set time. Runs through the foreground watchdog service.", 12)
                InfoLine("•", NeonGreen, "Monitor", "Live RAM HUD (compact + tappable), per-app PSS ranking, event log stream.", 12)
                InfoLine("•", NeonCyan, "Quick Settings", "Freeze / Thaw / Gaming tiles for control from the notification shade.", 12)
                InfoLine("•", NeonAqua, "Glassy themes", "Neon Wave, Spotlight, Bubble Notch and Frosted Light nav styles + theme modes.", 12)
                InfoLine("•", NeonPink, "Setup & integrity", "Permission checklist, engine diagnosis, freeze-state reconciliation and crash log viewer.", 12)
            }
        }

        item { GradientTitle("HOW IT WORKS", fontSize = 15.sp) }
        item {
            GlassCard {
                InfoLine("1", NeonCyan, "Shizuku (primary)", "The app talks to the Android shell through Shizuku (UID 2000). No root, no custom ROM — just a one-time wireless-debugging pairing.", 12)
                InfoLine("2", NeonAqua, "Accessibility (fallback)", "If Shizuku is off, Accessibility can force-stop apps. Honest warning: this is not durable — the app may restart.", 12)
                InfoLine("3", NeonGold, "Watchdog", "A foreground service re-checks state and re-applies freezes after reboots or OEM cleanup.", 12)
            }
        }

        item { GradientTitle("PRIVACY", fontSize = 15.sp) }
        item {
            GlassCard {
                InfoLine("✓", NeonGreen, null, "100% on-device. No cloud, no account, no ads, no analytics, no telemetry.", 12)
                InfoLine("✓", NeonGreen, null, "App list, profiles, schedules and logs live in a local Room database.", 12)
                InfoLine("✓", NeonGreen, null, "The app never uploads your installed-app list anywhere.", 12)
            }
        }

        item { GradientTitle("HONEST LIMITS", fontSize = 15.sp) }
        item {
            GlassCard {
                InfoLine("!", NeonGold, null, "Nothing can block a user- or OEM-initiated Force Stop. Honor / MagicOS may kill the app; whitelist it in Battery → App launch management and lock it in Recents.", 12)
                InfoLine("!", NeonGold, null, "Shizuku must be re-activated after a reboot (wireless debugging pairing).", 12)
                InfoLine("!", NeonRed, null, "Banking / DRM apps can refuse to run while Accessibility is enabled or system components are disabled.", 12)
                InfoLine("!", NeonRed, null, "Parallel Space–style clones are not Android users and cannot be seen or frozen by this app.", 12)
                InfoLine("!", NeonRed, null, "L4 removes the app for the current user only — treat it as destructive and back up first.", 12)
            }
        }

        item { GradientTitle("UNDER THE HOOD", fontSize = 15.sp) }
        item {
            GlassCard {
                InfoLine("›", NeonCyan, null, "Kotlin + Jetpack Compose (Material 3), Room, coroutines / Flow.", 12)
                InfoLine("›", NeonAqua, null, "Shizuku API 13.1.5 (provider + binder), shell via reflected newProcess.", 12)
                InfoLine("›", NeonPink, null, "minSdk 29 · compileSdk / targetSdk 35 · signed release (v2), sideload only.", 12)
                InfoLine("›", NeonGold, null, "No Play Store distribution — install the APK directly and update with the same key.", 12)
            }
        }

        item {
            GlassCard {
                GradientTitle("Bannerism Vibecoding", fontSize = 16.sp, colors = listOf(NeonPink, NeonCyan, NeonAqua, NeonPink))
                Text("Design & build: BVC", color = TextMuted, fontSize = 11.sp)
                Text("SQAppsFreezer is a personal, offline tool. Use it on devices you own.", color = TextMuted, fontSize = 11.sp)
            }
        }

        item { Spacer(Modifier.height(14.dp)) }
    }
}

@Composable
private fun Pill(text: String, color: Color) {
    Text(
        text,
        color = color,
        fontSize = 9.sp,
        fontWeight = FontWeight.Bold,
        modifier = Modifier
            .clip(RoundedCornerShape(50))
            .border(1.dp, color.copy(alpha = 0.55f), RoundedCornerShape(50))
            .padding(horizontal = 7.dp, vertical = 3.dp)
    )
}