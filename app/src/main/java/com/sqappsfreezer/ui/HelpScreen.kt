package com.sqappsfreezer.ui

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.slideInVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.delay

private data class TutorialStep(
    val title: String,
    val body: String,
    val accent: Color
)

private val QUICK_START = listOf(
    "Install the APK",
    "Activate Shizuku",
    "Grant + reliability",
    "Freeze your apps",
    "Watch the results"
)

private val STEPS = listOf(
    TutorialStep(
        "Install & open the app",
        "Tap the APK in Downloads, allow install from this source, then open SQAppsFreezer. Everything works offline — no account needed.",
        NeonCyan
    ),
    TutorialStep(
        "Activate Shizuku",
        "Install Shizuku, open it, tap \"Start via Wireless debugging\" and pair with the code Android shows. Keep Shizuku running before using the freezer.",
        NeonAqua
    ),
    TutorialStep(
        "Grant Shizuku permission",
        "In SQAppsFreezer go to Setup & Permissions → Grant Shizuku permission → Allow. Status should read \"LIVE — Shizuku connected\".",
        NeonPink
    ),
    TutorialStep(
        "Make it reliable (Honor / MagicOS)",
        "On the same Setup screen: exempt the app from battery optimization, allow notifications (watchdog needs them), then in system settings allow auto-launch and lock the app in Recents.",
        NeonGold
    ),
    TutorialStep(
        "First scan",
        "Open the Apps tab. It lists installed apps. Use the filters Installed / Non-system / System and the search box (with ×) to find what you want to freeze.",
        NeonCyan
    ),
    TutorialStep(
        "Freeze one app",
        "Pick a level box at the top (L3 Hard Freeze is the safe default), tap Freeze on the app row, and confirm. The app name turns red once it is frozen.",
        NeonRed
    ),
    TutorialStep(
        "Freeze a whole group",
        "On the Installed filter tap Freeze All. Star an app first to add it to the exception list if it must never be frozen.",
        NeonAqua
    ),
    TutorialStep(
        "Thaw or PANIC",
        "Tap Thaw on a frozen row to restore one app. On Home, PANIC — Unfreeze All restores everything immediately. L4 (Nuclear) needs a double confirm.",
        NeonPink
    ),
    TutorialStep(
        "Profiles",
        "Profiles tab: type a name, choose L1–L4, tap Create — it captures every currently frozen app. Apply a profile to re-freeze that exact set later. Export / import as JSON for backup.",
        NeonGreen
    ),
    TutorialStep(
        "Schedules",
        "Settings → Schedules. Create a rule that applies a profile when the screen turns off or at a fixed time. The watchdog service runs it.",
        NeonGold
    ),
    TutorialStep(
        "Clones / Dual Apps",
        "Apps → CLONES → Scan for clones. Copies that live in another Android user (Dual Apps, App Twin, work profile) are listed with a user badge and freeze per-user.",
        NeonAqua
    ),
    TutorialStep(
        "Monitor & RAM",
        "Monitor tab streams the event log and a compact RAM HUD. Tap the RAM box to open the full-screen per-app memory ranking, sorted by PSS.",
        NeonCyan
    ),
    TutorialStep(
        "Quick Settings tiles",
        "Edit the notification shade and add the SQAppsFreezer tiles (Freeze / Thaw / Gaming) for one-swipe control without opening the app.",
        NeonPink
    ),
    TutorialStep(
        "Themes & navigation",
        "Home → paint icon for theme mode, gear icon for settings, ⋮ for About. Settings → Glassy NavTab style to switch Neon Wave, Spotlight, Bubble Notch or Frosted Light.",
        NeonGreen
    ),
    TutorialStep(
        "Verify & update",
        "Setup & Permissions → Run integrity check re-syncs the real freeze state. Updates install over the old APK with the same signing key — data is kept.",
        NeonGold
    )
)

private val FAQ = listOf(
    "Nothing freezes → Setup shows Shizuku OFFLINE. Re-open Shizuku and re-start it via wireless debugging." to NeonGold,
    "App comes back after freezing → you used L2 (force-stop). Use L3 Hard Freeze for a durable freeze." to NeonRed,
    "Watchdog dies on Honor → allow auto-launch, exempt battery, lock in Recents; notifications must be allowed." to NeonGold,
    "Frozen app not in list anymore → you may have used L4. Reinstall it from the store or pm install-existing." to NeonRed,
    "Clones show nothing → needs a live Shizuku connection; Parallel Space clones are invisible by design." to NeonAqua,
    "A banking app refuses to open → disable Accessibility fallback and thaw anything system-critical." to NeonPink
)

@Composable
fun HelpScreen(onOpenDemo: () -> Unit = {}) {
    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .background(Color.Transparent)
            .padding(horizontal = 14.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        item {
            Spacer(Modifier.height(6.dp))
            GradientTitle("HELP & TUTORIAL", fontSize = 22.sp)
            Text(
                "Complete step-by-step guide — from install to advanced automation.",
                color = NeonAqua, fontSize = 11.sp
            )
            GradientRule()
        }

        item {
            Row(
                Modifier
                    .fillMaxWidth()
                    .height(48.dp)
                    .clip(RoundedCornerShape(13.dp))
                    .background(NeonCyan)
                    .clickable { onOpenDemo() },
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.Center
            ) {
                Icon(Icons.Filled.PlayArrow, null, tint = DeepSpace, modifier = Modifier.size(20.dp))
                Spacer(Modifier.width(8.dp))
                Text("Play AI Live Demo", color = DeepSpace, fontSize = 14.sp, fontWeight = FontWeight.Bold)
            }
        }

        item { GradientTitle("QUICK START", fontSize = 15.sp) }
        item {
            GlassCard {
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                    QUICK_START.forEachIndexed { i, label ->
                        Column(
                            Modifier.weight(1f),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Box(
                                Modifier
                                    .size(24.dp)
                                    .clip(CircleShape)
                                    .background(NeonCyan.copy(alpha = 0.16f))
                                    .border(1.dp, NeonCyan.copy(alpha = 0.6f), CircleShape),
                                contentAlignment = Alignment.Center
                            ) { Text("${i + 1}", color = NeonCyan, fontSize = 11.sp, fontWeight = FontWeight.Bold) }
                            Text(label, color = TextMuted, fontSize = 8.sp, maxLines = 2, lineHeight = 10.sp)
                        }
                    }
                }
            }
        }

        item { GradientTitle("STEP BY STEP", fontSize = 15.sp) }
        itemsIndexed(STEPS) { index, step ->
            TutorialCard(index + 1, step)
        }

        item { GradientTitle("TROUBLESHOOTING", fontSize = 15.sp) }
        item {
            GlassCard {
                FAQ.forEach { (q, c) ->
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        Text("?", color = c, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                        Text(q, color = TextPrimary, fontSize = 11.sp, lineHeight = 15.sp)
                    }
                }
            }
        }

        item { GradientTitle("LIMITS TO KNOW", fontSize = 15.sp) }
        item {
            GlassCard {
                Text(
                    "True Force Stop (user or OEM) cannot be blocked by any app. This tool prevents app-initiated background running, not system kills.",
                    color = TextPrimary, fontSize = 11.sp, lineHeight = 15.sp
                )
                Text(
                    "Shizuku must be re-activated after every reboot. Accessibility fallback only force-stops — it is not durable.",
                    color = NeonGold, fontSize = 11.sp, lineHeight = 15.sp
                )
                Text(
                    "L4 Nuclear uninstalls for the current user only. Back up first.",
                    color = NeonRed, fontSize = 11.sp, lineHeight = 15.sp
                )
            }
        }

        item {
            GlassCard {
                GradientTitle("You're ready.", fontSize = 16.sp, colors = listOf(NeonAqua, NeonCyan, NeonPink, NeonAqua))
                Text(
                    "Freeze smart: keep messaging, alarms, banking and accessibility-critical apps in the exception list, and use L3 for everything else.",
                    color = TextMuted, fontSize = 11.sp, lineHeight = 15.sp
                )
                Spacer(Modifier.height(6.dp))
                val ctx = androidx.compose.ui.platform.LocalContext.current
                val repoUrl = "https://github.com/alinor2pundamdag/SQAppsFreezer"
                Text(
                    "⬇ Updates & downloads: $repoUrl/releases",
                    color = NeonCyan, fontSize = 11.sp, fontWeight = FontWeight.SemiBold,
                    modifier = Modifier.clickable {
                        try {
                            ctx.startActivity(android.content.Intent(android.content.Intent.ACTION_VIEW, android.net.Uri.parse("$repoUrl/releases")))
                        } catch (e: Exception) { }
                    }
                )
            }
        }

        item { Spacer(Modifier.height(14.dp)) }
    }
}

/** A numbered tutorial card with staggered reveal + animated accent progress. */
@Composable
private fun TutorialCard(number: Int, step: TutorialStep) {
    var shown by remember { mutableStateOf(false) }
    LaunchedEffect(Unit) {
        delay((number.coerceAtMost(8) * 45).toLong())
        shown = true
    }
    val progress by animateFloatAsState(
        targetValue = if (shown) 1f else 0f,
        animationSpec = tween(650),
        label = "stepProgress"
    )

    val t = rememberInfiniteTransition(label = "stepPulse$number")
    val glow by t.animateFloat(
        initialValue = 0.35f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(tween(1500, easing = LinearEasing), RepeatMode.Reverse),
        label = "stepGlow"
    )

    AnimatedVisibility(
        visible = shown,
        enter = fadeIn(tween(300)) + slideInVertically(tween(300)) { it / 3 }
    ) {
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            // Number badge + progress rail
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Box(
                    Modifier
                        .size(28.dp)
                        .scale(if (shown) 1f else 0.9f)
                        .clip(CircleShape)
                        .background(
                            Brush.linearGradient(
                                listOf(step.accent.copy(alpha = 0.25f), step.accent.copy(alpha = 0.08f))
                            )
                        )
                        .border(1.dp, step.accent.copy(alpha = glow), CircleShape),
                    contentAlignment = Alignment.Center
                ) { Text("$number", color = step.accent, fontSize = 12.sp, fontWeight = FontWeight.Bold) }
                Box(
                    Modifier
                        .width(2.dp)
                        .height((44 * progress).dp)
                        .background(
                            Brush.verticalGradient(
                                listOf(step.accent.copy(alpha = 0.65f), Color.Transparent)
                            )
                        )
                )
            }

            Column(
                Modifier
                    .weight(1f)
                    .clip(RoundedCornerShape(12.dp))
                    .background(Color.Transparent)
                    .border(1.dp, step.accent.copy(alpha = 0.2f), RoundedCornerShape(12.dp))
                    .padding(10.dp),
                verticalArrangement = Arrangement.spacedBy(3.dp)
            ) {
                Text(step.title, color = step.accent, fontSize = 13.sp, fontWeight = FontWeight.SemiBold)
                Text(step.body, color = TextPrimary, fontSize = 11.sp, lineHeight = 15.sp)
            }
        }
    }
}