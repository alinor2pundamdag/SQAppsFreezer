package com.sqappsfreezer.ui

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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowBack
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.KeyboardArrowRight
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.sqappsfreezer.theme.ThemeMode

@Composable
fun SettingsScreen(
    mode: ThemeMode,
    reduceMotion: Boolean,
    backgroundAnimation: Boolean,
    onSetMode: (ThemeMode) -> Unit,
    onToggleReduceMotion: (Boolean) -> Unit,
    onToggleBackgroundAnimation: (Boolean) -> Unit,
    onOpenNavPicker: () -> Unit,
    onOpenSetup: () -> Unit,
    onOpenSchedules: () -> Unit,
    onReset: () -> Unit,
    onBack: () -> Unit
) {
    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .background(Color.Transparent)
            .padding(horizontal = 14.dp),
        verticalArrangement = Arrangement.spacedBy(9.dp)
    ) {
        item {
            Row(verticalAlignment = Alignment.CenterVertically) {
                IconButton(onClick = onBack) { Icon(Icons.Filled.ArrowBack, "Back", tint = TextPrimary) }
                GradientTitle("SETTINGS", fontSize = 22.sp)
            }
            GradientRule()
            Text("Tune the console — appearance, automation and motion.", color = TextMuted, fontSize = 11.sp)
        }

        item { GradientTitle("APPEARANCE", fontSize = 15.sp) }
        item {
            GlassCard {
                Text("Theme mode", color = TextPrimary, fontSize = 13.sp, fontWeight = FontWeight.SemiBold)
                ThemeMode.entries.forEach { m ->
                    val active = m == mode
                    val accent = if (m == ThemeMode.GLASSY) NeonCyan else NeonPink
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(42.dp)
                            .clip(RoundedCornerShape(11.dp))
                            .background(if (active) accent.copy(alpha = 0.14f) else Color.Transparent)
                            .border(
                                1.dp,
                                if (active) accent.copy(alpha = 0.75f) else TextMuted.copy(alpha = 0.25f),
                                RoundedCornerShape(11.dp)
                            )
                            .clickable { onSetMode(m) }
                            .padding(horizontal = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Box(Modifier.size(8.dp).clip(CircleShape).background(accent))
                        Text(m.title, color = TextPrimary, fontSize = 12.sp, modifier = Modifier.weight(1f))
                        if (active) Text("ACTIVE", color = accent, fontSize = 9.sp, fontWeight = FontWeight.Bold)
                    }
                }
            }
        }

        item { GradientTitle("BACKGROUND ANIMATION", fontSize = 15.sp) }
        item {
            GlassCard {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Column(Modifier.weight(1f)) {
                        Text("Background Animation", color = TextPrimary, fontSize = 13.sp, fontWeight = FontWeight.SemiBold)
                        Text(
                            "ON: live SQAF neon animation on every screen · OFF: static BVC logo.",
                            color = TextMuted, fontSize = 10.sp, lineHeight = 13.sp
                        )
                    }
                    Switch(
                        checked = backgroundAnimation,
                        onCheckedChange = onToggleBackgroundAnimation,
                        colors = SwitchDefaults.colors(
                            checkedThumbColor = DeepSpace,
                            checkedTrackColor = NeonGreen,
                            uncheckedThumbColor = Color.White,
                            uncheckedTrackColor = NeonRed
                        )
                    )
                }
            }
        }

        item { GradientTitle("NAVIGATION", fontSize = 15.sp) }
        item {
            SettingsRow(
                title = "Glassy NavTab style",
                subtitle = "Neon Wave · Spotlight · Bubble Notch · Frosted Light",
                accent = NeonCyan,
                onClick = onOpenNavPicker
            )
        }

        item { GradientTitle("SYSTEM & AUTOMATION", fontSize = 15.sp) }
        item {
            SettingsRow(
                title = "Permissions & Setup",
                subtitle = "Shizuku, battery exemption, notifications, diagnostics",
                accent = NeonGold,
                onClick = onOpenSetup
            )
        }
        item {
            SettingsRow(
                title = "Schedules",
                subtitle = "Freeze automatically on screen-off or at a set time",
                accent = NeonAqua,
                onClick = onOpenSchedules
            )
        }

        item { GradientTitle("MOTION", fontSize = 15.sp) }
        item {
            GlassCard {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Column(Modifier.weight(1f)) {
                        Text("Reduce motion", color = TextPrimary, fontSize = 13.sp, fontWeight = FontWeight.SemiBold)
                        Text(
                            "Turns off nav indicator animation for low-end devices.",
                            color = TextMuted, fontSize = 10.sp
                        )
                    }
                    Switch(
                        checked = reduceMotion,
                        onCheckedChange = onToggleReduceMotion,
                        colors = SwitchDefaults.colors(
                            checkedThumbColor = DeepSpace,
                            checkedTrackColor = NeonCyan,
                            uncheckedThumbColor = TextMuted,
                            uncheckedTrackColor = SurfaceDark
                        )
                    )
                }
            }
        }

        item { GradientTitle("RESET", fontSize = 15.sp) }
        item {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(44.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .background(NeonRed.copy(alpha = 0.10f))
                    .border(1.dp, NeonRed.copy(alpha = 0.55f), RoundedCornerShape(12.dp))
                    .clickable { onReset() }
                    .padding(horizontal = 12.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text("Reset theme & navigation to defaults", color = NeonRed, fontSize = 12.sp, fontWeight = FontWeight.Medium)
            }
        }

        item {
            Column(Modifier.fillMaxWidth().padding(top = 4.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                Text(
                    "SQAppsFreezer v${com.sqappsfreezer.BuildConfig.VERSION_NAME} · build ${com.sqappsfreezer.BuildConfig.VERSION_CODE}",
                    color = TextMuted, fontSize = 9.sp
                )
                Text("Bannerism Vibecoding · offline & private", color = TextMuted.copy(alpha = 0.7f), fontSize = 9.sp)
            }
        }

        item { Spacer(Modifier.height(14.dp)) }
    }
}

@Composable
private fun SettingsRow(
    title: String,
    subtitle: String,
    accent: Color,
    onClick: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(12.dp))
            .background(Color.Transparent)
            .border(1.dp, accent.copy(alpha = 0.28f), RoundedCornerShape(12.dp))
            .clickable { onClick() }
            .padding(horizontal = 12.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Box(
            Modifier
                .size(30.dp)
                .clip(RoundedCornerShape(9.dp))
                .background(accent.copy(alpha = 0.16f))
                .border(1.dp, accent.copy(alpha = 0.5f), RoundedCornerShape(9.dp)),
            contentAlignment = Alignment.Center
        ) { Text("›", color = accent, fontSize = 16.sp, fontWeight = FontWeight.Bold) }
        Column(Modifier.weight(1f)) {
            Text(title, color = TextPrimary, fontSize = 13.sp, fontWeight = FontWeight.SemiBold)
            Text(subtitle, color = TextMuted, fontSize = 10.sp, lineHeight = 13.sp)
        }
        Icon(Icons.Filled.KeyboardArrowRight, null, tint = accent, modifier = Modifier.size(18.dp))
    }
}