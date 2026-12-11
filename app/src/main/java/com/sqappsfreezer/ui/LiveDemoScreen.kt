package com.sqappsfreezer.ui

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.slideInVertically
import androidx.compose.foundation.Canvas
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowBack
import androidx.compose.material.icons.filled.ArrowForward
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.List
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.filled.Warning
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
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.delay

private data class DemoStep(
    val title: String,
    val subtitle: String,
    val bullets: List<String>,
    val icon: ImageVector,
    val accent: Color
)

private val demoSteps: List<DemoStep> = listOf(
    DemoStep(
        "Welcome to SQAppsFreezer",
        "Freeze background apps to save RAM, CPU and battery — no root required.",
        listOf("Shizuku-powered and 100% offline", "No cloud, no ads, no analytics"),
        Icons.Filled.Home, NeonCyan
    ),
    DemoStep(
        "Step 1 · Shizuku",
        "Shizuku lets the app run freeze commands with root-level power — without root.",
        listOf("Install & start Shizuku", "Open Setup and tap ‘Shizuku permission’"),
        Icons.Filled.Lock, NeonAqua
    ),
    DemoStep(
        "Step 2 · Permissions",
        "Grant the helpers so freezing is reliable on your phone.",
        listOf("Battery: exclude from optimisation", "Notifications: results + Panic Unfreeze All", "Usage Access: powers the Zombie Detector"),
        Icons.Filled.Settings, NeonGold
    ),
    DemoStep(
        "Step 3 · Apps tab",
        "Pick any app and freeze it at the level you want.",
        listOf("Levels L1 → L4 (deep → uninstall for user 0)", "Tap Freeze / Thaw on a row", "Frozen app names turn red"),
        Icons.Filled.List, NeonCyan
    ),
    DemoStep(
        "Step 4 · Bulk actions",
        "One tap to freeze or unfreeze everything at once.",
        listOf("FREEZE ALL / UNFREEZE ALL buttons", "Haptic buzz + a notification when finished"),
        Icons.Filled.Check, NeonGreen
    ),
    DemoStep(
        "Step 5 · Profiles",
        "Group apps and apply a freeze level in one tap.",
        listOf("Create a profile, add apps, choose a level", "Apply it whenever the moment needs it"),
        Icons.Filled.Person, NeonAqua
    ),
    DemoStep(
        "Step 6 · Monitor & RAM",
        "Watch live memory and drill into per-app usage.",
        listOf("Tap the RAM HUD for a per-app breakdown", "See the heaviest processes instantly"),
        Icons.Filled.Star, NeonGold
    ),
    DemoStep(
        "Step 7 · Zombie Detector",
        "Finds background apps you rarely open — the real memory hogs.",
        listOf("Needs Usage Access (Shizuku makes it sharper)", "Freeze the culprits right from the list"),
        Icons.Filled.Warning, NeonPink
    ),
    DemoStep(
        "Step 8 · Settings & Backdrop",
        "Make the console yours, including the live backdrop.",
        listOf("Background Animation: live SQAF neon backdrop", "Themes: four glassy nav styles"),
        Icons.Filled.Refresh, NeonCyan
    ),
    DemoStep(
        "You're ready",
        "Nothing is frozen automatically — you are always in control.",
        listOf("Start in Apps or Setup to begin", "Replay this demo anytime from Help"),
        Icons.Filled.PlayArrow, NeonGreen
    )
)

/**
 * Animated, self-playing walkthrough shown on the first launch and after every
 * update. It is a rendered "live demo" (Compose animation) that explains every
 * setup step and every tappable button — no network and no external video file.
 */
@Composable
fun LiveDemoScreen(onDone: () -> Unit) {
    var step by remember { mutableStateOf(0) }
    val s = demoSteps[step]
    var revealed by remember(step) { mutableStateOf(0) }

    // Staggered reveal of the bullet points (the "live action" feel).
    LaunchedEffect(step) {
        revealed = 0
        repeat(s.bullets.size) { i -> delay(240); revealed = i + 1 }
    }
    // Auto-advance like a demo video.
    LaunchedEffect(step) {
        delay(7000)
        if (step < demoSteps.lastIndex) step++ else onDone()
    }

    val t = rememberInfiniteTransition(label = "demo")
    val rot by t.animateFloat(
        initialValue = 0f, targetValue = 360f,
        animationSpec = infiniteRepeatable(tween(8000, easing = LinearEasing), RepeatMode.Restart),
        label = "rot"
    )
    val pulse by t.animateFloat(
        initialValue = 0.86f, targetValue = 1f,
        animationSpec = infiniteRepeatable(tween(1500, easing = FastOutSlowInEasing), RepeatMode.Reverse),
        label = "pulse"
    )
    val sweep by t.animateFloat(
        initialValue = -0.4f, targetValue = 1.4f,
        animationSpec = infiniteRepeatable(tween(2600, easing = FastOutSlowInEasing), RepeatMode.Restart),
        label = "sweep"
    )

    Box(
        Modifier
            .fillMaxSize()
            .background(Brush.verticalGradient(listOf(Color(0xFF06070C), DeepSpace)))
    ) {
        Column(
            Modifier.fillMaxSize().padding(horizontal = 20.dp, vertical = 18.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                Box(Modifier.weight(1f)) { GradientTitle("AI LIVE DEMO", fontSize = 18.sp) }
                Box(
                    Modifier
                        .clip(RoundedCornerShape(50))
                        .border(1.dp, TextMuted.copy(alpha = 0.4f), RoundedCornerShape(50))
                        .clickable { onDone() }
                        .padding(horizontal = 12.dp, vertical = 5.dp)
                ) { Text("Skip ✕", color = TextMuted, fontSize = 11.sp) }
            }
            GradientRule()

            Spacer(Modifier.height(10.dp))

            // ---- Animated emblem ----
            Box(Modifier.size(210.dp), contentAlignment = Alignment.Center) {
                Canvas(Modifier.fillMaxSize()) {
                    val r = size.minDimension / 2f
                    // rotating neon arc ring
                    rotate(rot) {
                        drawArc(
                            brush = Brush.sweepGradient(
                                listOf(Color.Transparent, s.accent, Color.Transparent)
                            ),
                            startAngle = 0f, sweepAngle = 300f, useCenter = false,
                            topLeft = Offset(size.width / 2f - r, size.height / 2f - r),
                            size = Size(r * 2f, r * 2f),
                            style = Stroke(width = 3.dp.toPx(), cap = StrokeCap.Round)
                        )
                    }
                    // soft glow
                    drawCircle(
                        brush = Brush.radialGradient(
                            listOf(s.accent.copy(alpha = 0.28f * pulse), Color.Transparent),
                            center = Offset(size.width / 2f, size.height / 2f),
                            radius = r
                        ),
                        radius = r,
                        center = Offset(size.width / 2f, size.height / 2f)
                    )
                    // inner static ring
                    drawCircle(
                        color = s.accent.copy(alpha = 0.35f),
                        radius = r * 0.72f,
                        center = Offset(size.width / 2f, size.height / 2f),
                        style = Stroke(width = 1.dp.toPx())
                    )
                }
                Box(
                    Modifier
                        .size(96.dp)
                        .clip(CircleShape)
                        .background(s.accent.copy(alpha = 0.14f))
                        .border(1.5.dp, s.accent, CircleShape),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(s.icon, contentDescription = null, tint = s.accent, modifier = Modifier.size(46.dp))
                }
            }

            Spacer(Modifier.height(8.dp))

            GradientTitle(s.title, fontSize = 21.sp)
            Spacer(Modifier.height(4.dp))
            Text(
                s.subtitle,
                color = TextMuted, fontSize = 12.5.sp,
                textAlign = TextAlign.Center, lineHeight = 18.sp
            )

            Spacer(Modifier.height(14.dp))

            // ---- Bullets (staggered) ----
            Column(Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                s.bullets.forEachIndexed { i, b ->
                    AnimatedVisibility(
                        visible = i < revealed,
                        enter = fadeIn(tween(320)) + slideInVertically(tween(380)) { it / 3 }
                    ) {
                        Row(
                            Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(11.dp))
                                .border(1.dp, s.accent.copy(alpha = 0.28f), RoundedCornerShape(11.dp))
                                .padding(horizontal = 12.dp, vertical = 9.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Box(
                                Modifier.size(8.dp).clip(CircleShape).background(s.accent)
                            )
                            Spacer(Modifier.width(10.dp))
                            Text(b, color = TextPrimary, fontSize = 12.sp, lineHeight = 16.sp)
                        }
                    }
                }
            }

            Spacer(Modifier.weight(1f))

            // ---- Progress dots ----
            Row(horizontalArrangement = Arrangement.spacedBy(5.dp), verticalAlignment = Alignment.CenterVertically) {
                demoSteps.indices.forEach { i ->
                    val active = i == step
                    Box(
                        Modifier
                            .height(6.dp)
                            .width(if (active) 20.dp else 6.dp)
                            .clip(RoundedCornerShape(50))
                            .background(if (active) s.accent else TextMuted.copy(alpha = 0.3f))
                    )
                }
            }

            Spacer(Modifier.height(12.dp))

            // ---- Controls ----
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                if (step > 0) {
                    Row(
                        Modifier
                            .weight(1f)
                            .height(46.dp)
                            .clip(RoundedCornerShape(12.dp))
                            .border(1.dp, TextMuted.copy(alpha = 0.4f), RoundedCornerShape(12.dp))
                            .clickable { step-- },
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.Center
                    ) {
                        Icon(Icons.Filled.ArrowBack, null, tint = TextPrimary, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("Back", color = TextPrimary, fontSize = 13.sp)
                    }
                }
                Row(
                    Modifier
                        .weight(1.4f)
                        .height(46.dp)
                        .clip(RoundedCornerShape(12.dp))
                        .background(s.accent)
                        .clickable { if (step < demoSteps.lastIndex) step++ else onDone() },
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.Center
                ) {
                    Text(
                        if (step == demoSteps.lastIndex) "Start using the app" else "Next",
                        color = DeepSpace, fontSize = 13.sp, fontWeight = FontWeight.Bold
                    )
                    Spacer(Modifier.width(6.dp))
                    Icon(
                        if (step == demoSteps.lastIndex) Icons.Filled.Check else Icons.Filled.ArrowForward,
                        null, tint = DeepSpace, modifier = Modifier.size(18.dp)
                    )
                }
            }
            Spacer(Modifier.height(4.dp))
            Text("Autoplays · tap Next or Skip anytime", color = TextMuted.copy(alpha = 0.6f), fontSize = 9.sp)
        }

        // Moving sheen over the whole demo (subtle premium sweep).
        Canvas(Modifier.fillMaxSize()) {
            val bandW = size.width * 0.35f
            val x = size.width * sweep
            drawRect(
                brush = Brush.linearGradient(
                    listOf(Color.Transparent, Color.White.copy(alpha = 0.03f), Color.Transparent),
                    start = Offset(x - bandW, 0f), end = Offset(x + bandW, size.height)
                ),
                topLeft = Offset(x - bandW, 0f),
                size = Size(bandW * 2f, size.height)
            )
        }
    }
}
