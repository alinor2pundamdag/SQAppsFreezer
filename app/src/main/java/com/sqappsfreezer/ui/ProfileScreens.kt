package com.sqappsfreezer.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.Alignment
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.sqappsfreezer.data.FreezeLevel
import com.sqappsfreezer.data.Profile
import androidx.compose.ui.graphics.Color

/** Phase 3: Profiles screen — create/apply/delete + Phase 7 JSON import/export. */
@Composable
fun ProfilesScreen(
    state: UiState,
    onCreate: (String, FreezeLevel, List<String>) -> Unit,
    onApply: (Long) -> Unit,
    onDelete: (Long) -> Unit,
    onExport: (Long) -> String?,
    onImport: (String) -> Unit
) {
    var name by remember { mutableStateOf("") }
    var level by remember { mutableStateOf(FreezeLevel.HARD_FREEZE) }
    var importText by remember { mutableStateOf("") }
    var exportedText by remember { mutableStateOf("") }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(Color.Transparent)
            .padding(horizontal = 12.dp, vertical = 10.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        GradientTitle("PROFILES", fontSize = 20.sp)
        Text("Apply a profile = freeze every app in it.", color = TextMuted, fontSize = 11.sp)
        GradientRule()

        CompactTextField(
            value = name,
            onValueChange = { name = it },
            placeholder = "New profile name (e.g. Gaming)",
            heightDp = 38.dp,
            fontSize = 13
        )

        // Same compact L1–L4 boxes as the Apps tab (single-line sub-labels).
        Row(horizontalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.fillMaxWidth()) {
            FreezeLevel.entries.forEach { lv ->
                LevelBox(lv, lv == level, Modifier.weight(1f)) { level = lv }
            }
        }

        Button(
            onClick = {
                if (name.isNotBlank()) {
                    // Default: all currently frozen apps become the profile members.
                    val members = state.apps.filter { it.isFrozen }.map { it.packageName }
                    onCreate(name.trim(), level, members)
                    name = ""
                }
            },
            modifier = Modifier.fillMaxWidth().height(38.dp),
            colors = ButtonDefaults.buttonColors(containerColor = NeonCyan, contentColor = DeepSpace),
            shape = RoundedCornerShape(10.dp),
            contentPadding = androidx.compose.foundation.layout.PaddingValues(0.dp)
        ) { Text("Create profile from frozen apps", fontWeight = FontWeight.Bold, fontSize = 12.sp) }

        LazyColumn(verticalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.weight(1f)) {
            items(state.profiles, key = { it.id }) { profile ->
                ProfileRow(
                    profile = profile,
                    isActive = state.activeProfileId == profile.id,
                    onApply = { onApply(profile.id) },
                    onDelete = { onDelete(profile.id) },
                    onExport = { exportedText = onExport(profile.id) ?: "" }
                )
            }
        }

        if (exportedText.isNotBlank()) {
            Text("Exported JSON:", color = NeonGreen, fontSize = 12.sp)
            Text(exportedText, color = TextMuted, fontSize = 11.sp)
        }

        CompactTextField(
            value = importText,
            onValueChange = { importText = it },
            placeholder = "Paste profile JSON to import",
            heightDp = 36.dp,
            fontSize = 11
        )
        OutlinedButton(
            onClick = { if (importText.isNotBlank()) onImport(importText) },
            modifier = Modifier.fillMaxWidth().height(34.dp),
            shape = RoundedCornerShape(10.dp),
            colors = ButtonDefaults.outlinedButtonColors(contentColor = NeonCyan),
            contentPadding = androidx.compose.foundation.layout.PaddingValues(0.dp)
        ) { Text("Import profile", fontSize = 11.sp) }
    }
}

@Composable
private fun ProfileRow(
    profile: Profile,
    isActive: Boolean,
    onApply: () -> Unit,
    onDelete: () -> Unit,
    onExport: () -> Unit
) {
    Card(
        colors = CardDefaults.cardColors(containerColor = Color.Transparent),
        shape = RoundedCornerShape(12.dp),
        modifier = Modifier.fillMaxWidth().border(1.dp, NeonCyan.copy(alpha = 0.16f), RoundedCornerShape(12.dp))
    ) {
        Column(Modifier.padding(8.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(profile.name, color = TextPrimary, fontWeight = FontWeight.SemiBold, fontSize = 13.sp, modifier = Modifier.weight(1f))
                if (isActive) Text("ACTIVE", color = NeonGreen, fontSize = 10.sp, fontWeight = FontWeight.Bold)
            }
            Text(
                "${FreezeLevel.fromCode(profile.freezeLevel).num} • ${com.sqappsfreezer.data.ProfileRepository.parsePackages(profile.packageNamesJson).size} apps",
                color = TextMuted, fontSize = 10.sp
            )
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                Button(onClick = onApply, colors = ButtonDefaults.buttonColors(containerColor = NeonCyan, contentColor = DeepSpace), shape = RoundedCornerShape(8.dp), modifier = Modifier.height(30.dp), contentPadding = androidx.compose.foundation.layout.PaddingValues(horizontal = 12.dp, vertical = 0.dp)) {
                    Text("Apply", fontSize = 10.sp)
                }
                OutlinedButton(onClick = onExport, shape = RoundedCornerShape(8.dp), colors = ButtonDefaults.outlinedButtonColors(contentColor = NeonCyan), modifier = Modifier.height(30.dp), contentPadding = androidx.compose.foundation.layout.PaddingValues(horizontal = 12.dp, vertical = 0.dp)) {
                    Text("Export", fontSize = 10.sp)
                }
                OutlinedButton(onClick = onDelete, shape = RoundedCornerShape(8.dp), colors = ButtonDefaults.outlinedButtonColors(contentColor = NeonRed), modifier = Modifier.height(30.dp), contentPadding = androidx.compose.foundation.layout.PaddingValues(horizontal = 12.dp, vertical = 0.dp)) {
                    Text("Delete", fontSize = 10.sp)
                }
            }
        }
    }
}

/** Phase 6: Zombie suggestions shown on Dashboard. */
@Composable
fun ZombieSuggestions(
    state: UiState,
    onFreeze: (String, FreezeLevel) -> Unit,
    onUnfreeze: (String) -> Unit = {}
) {
    val canScan = state.setup.usageAccess
    val frozenPkgs = remember(state.apps) {
        state.apps.filter { it.isFrozen }.map { it.packageName }.toSet()
    }
    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Box(Modifier.weight(1f)) {
                GradientTitle("ZOMBIE DETECTOR", fontSize = 16.sp)
            }
            if (state.zombies.isNotEmpty()) {
                Text("${state.zombies.size} found", color = NeonGold, fontSize = 11.sp, fontWeight = FontWeight.Bold)
            }
        }
        GradientRule()
        Text(
            "Background apps still in RAM that you rarely open — freeze to free memory.",
            color = TextMuted, fontSize = 10.sp
        )
        if (state.zombies.isEmpty()) {
            Text(
                if (!canScan) "Grant Usage Access in Setup to scan (Shizuku makes it sharper)."
                else "✔ No heavy background apps right now.",
                color = if (canScan) NeonGreen else NeonGold, fontSize = 11.sp
            )
        } else {
            state.zombies.take(6).forEach { z ->
                val frozen = z.packageName in frozenPkgs
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(10.dp))
                        .background(Color.Transparent)
                        .border(
                            1.dp,
                            (if (frozen) NeonRed else NeonGold).copy(alpha = 0.3f),
                            RoundedCornerShape(10.dp)
                        )
                        .padding(horizontal = 10.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(Modifier.weight(1f)) {
                        Text(
                            z.appName,
                            color = if (frozen) NeonRed else TextPrimary,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.SemiBold,
                            maxLines = 1
                        )
                        Text(
                            z.reason,
                            color = if (frozen) NeonRed.copy(alpha = 0.75f) else NeonGold,
                            fontSize = 10.sp, maxLines = 1
                        )
                    }
                    if (frozen) {
                        Button(
                            onClick = { onUnfreeze(z.packageName) },
                            colors = ButtonDefaults.buttonColors(containerColor = NeonPink, contentColor = Color.White),
                            shape = RoundedCornerShape(8.dp),
                            contentPadding = androidx.compose.foundation.layout.PaddingValues(horizontal = 12.dp, vertical = 4.dp),
                            modifier = Modifier.height(32.dp)
                        ) { Text("Thaw", fontSize = 11.sp, fontWeight = FontWeight.Bold) }
                    } else {
                        Button(
                            onClick = { onFreeze(z.packageName, FreezeLevel.HARD_FREEZE) },
                            colors = ButtonDefaults.buttonColors(containerColor = NeonCyan, contentColor = DeepSpace),
                            shape = RoundedCornerShape(8.dp),
                            contentPadding = androidx.compose.foundation.layout.PaddingValues(horizontal = 12.dp, vertical = 4.dp),
                            modifier = Modifier.height(32.dp)
                        ) { Text("Freeze", fontSize = 11.sp, fontWeight = FontWeight.Bold) }
                    }
                }
            }
        }
    }
}
