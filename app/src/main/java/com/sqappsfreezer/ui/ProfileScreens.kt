package com.sqappsfreezer.ui

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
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
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowBack
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.sqappsfreezer.data.AppEntry
import com.sqappsfreezer.data.FreezeLevel
import com.sqappsfreezer.data.Profile
import com.sqappsfreezer.data.ProfileRepository
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

/** Profiles v2 — app picker, edit, apply/thaw, export/share/file, delete-confirm. */
@Composable
fun ProfilesScreen(
    state: UiState,
    onCreate: (String, FreezeLevel, List<String>) -> Unit,
    onUpdate: (Long, String, FreezeLevel, List<String>) -> Unit,
    onApply: (Long) -> Unit,
    onThaw: (Long) -> Unit,
    onDelete: (Long) -> Unit,
    onExport: (Long) -> String?,
    onImport: (String) -> Unit
) {
    val ctx = LocalContext.current
    val scope = rememberCoroutineScope()

    var editing by remember { mutableStateOf(false) }
    var editTarget by remember { mutableStateOf<Profile?>(null) }
    var deleteTarget by remember { mutableStateOf<Profile?>(null) }
    var importText by remember { mutableStateOf("") }
    var pendingExport by remember { mutableStateOf("") }

    val createDoc = rememberLauncherForActivityResult(
        ActivityResultContracts.CreateDocument("application/json")
    ) { uri ->
        if (uri != null && pendingExport.isNotBlank()) {
            val data = pendingExport
            scope.launch(Dispatchers.IO) {
                runCatching { ctx.contentResolver.openOutputStream(uri)?.use { it.write(data.toByteArray()) } }
            }
        }
    }
    val openDoc = rememberLauncherForActivityResult(
        ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri != null) {
            scope.launch(Dispatchers.IO) {
                val text = runCatching {
                    ctx.contentResolver.openInputStream(uri)?.bufferedReader()?.use { it.readText() }
                }.getOrNull()
                if (!text.isNullOrBlank()) withContext(Dispatchers.Main) { onImport(text) }
            }
        }
    }

    fun copyJson(json: String) {
        (ctx.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager)
            .setPrimaryClip(ClipData.newPlainText("SQAppsFreezer profile", json))
    }
    fun shareJson(json: String) {
        val send = Intent(Intent.ACTION_SEND).apply {
            type = "text/plain"
            putExtra(Intent.EXTRA_TEXT, json)
        }
        ctx.startActivity(Intent.createChooser(send, "Share profile"))
    }

    if (editing) {
        ProfileEditor(
            existing = editTarget,
            apps = state.apps,
            onCancel = { editing = false; editTarget = null },
            onSave = { name, level, packages ->
                val target = editTarget
                if (target == null) onCreate(name, level, packages)
                else onUpdate(target.id, name, level, packages)
                editing = false
                editTarget = null
            }
        )
        return
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(Color.Transparent)
            .padding(horizontal = 12.dp, vertical = 10.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        GradientTitle("PROFILES", fontSize = 20.sp)
        Text("Apply = freeze all · Thaw = unfreeze all · Edit = change members.", color = TextMuted, fontSize = 11.sp)
        GradientRule()

        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Text(
                if (state.profiles.isEmpty()) "No profiles yet" else "${state.profiles.size} profile(s)",
                color = TextMuted, fontSize = 11.sp, modifier = Modifier.weight(1f)
            )
            Button(
                onClick = { editTarget = null; editing = true },
                modifier = Modifier.height(36.dp),
                colors = ButtonDefaults.buttonColors(containerColor = NeonCyan, contentColor = DeepSpace),
                shape = RoundedCornerShape(10.dp),
                contentPadding = androidx.compose.foundation.layout.PaddingValues(horizontal = 14.dp, vertical = 0.dp)
            ) { Text("+ New profile", fontSize = 12.sp, fontWeight = FontWeight.Bold) }
        }

        LazyColumn(verticalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.weight(1f)) {
            if (state.profiles.isEmpty()) {
                item {
                    Column(
                        Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(12.dp))
                            .border(1.dp, NeonCyan.copy(alpha = 0.25f), RoundedCornerShape(12.dp))
                            .padding(16.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Text("Create your first profile", color = TextPrimary, fontSize = 14.sp, fontWeight = FontWeight.SemiBold)
                        Text(
                            "Tap “+ New profile”, pick the apps, choose a level and save. Then apply it in one tap — or schedule it.",
                            color = TextMuted, fontSize = 11.sp
                        )
                    }
                }
            }
            items(state.profiles, key = { it.id }) { profile ->
                ProfileCard(
                    profile = profile,
                    isActive = state.activeProfileId == profile.id,
                    busy = state.busyProfileId == profile.id,
                    scheduleCount = state.schedules.count { it.profileId == profile.id },
                    onApply = { onApply(profile.id) },
                    onThaw = { onThaw(profile.id) },
                    onEdit = { editTarget = profile; editing = true },
                    onCopy = { onExport(profile.id)?.let { copyJson(it) } },
                    onShare = { onExport(profile.id)?.let { shareJson(it) } },
                    onExportFile = {
                        onExport(profile.id)?.let {
                            pendingExport = it
                            createDoc.launch("SQAppsFreezer-${profile.name.replace(' ', '_')}.json")
                        }
                    },
                    onDelete = { deleteTarget = profile }
                )
            }
        }

        // ---- Import ----
        CompactTextField(
            value = importText,
            onValueChange = { importText = it },
            placeholder = "Paste profile JSON to import",
            heightDp = 36.dp,
            fontSize = 11
        )
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
            OutlinedButton(
                onClick = { if (importText.isNotBlank()) { onImport(importText); importText = "" } },
                modifier = Modifier.weight(1f).height(36.dp),
                shape = RoundedCornerShape(10.dp),
                colors = ButtonDefaults.outlinedButtonColors(contentColor = NeonCyan),
                contentPadding = androidx.compose.foundation.layout.PaddingValues(0.dp)
            ) { Text("Import paste", fontSize = 11.sp) }
            OutlinedButton(
                onClick = { openDoc.launch(arrayOf("application/json", "text/plain", "*/*")) },
                modifier = Modifier.weight(1f).height(36.dp),
                shape = RoundedCornerShape(10.dp),
                colors = ButtonDefaults.outlinedButtonColors(contentColor = NeonAqua),
                contentPadding = androidx.compose.foundation.layout.PaddingValues(0.dp)
            ) { Text("Import file", fontSize = 11.sp) }
        }
    }

    deleteTarget?.let { p ->
        AlertDialog(
            onDismissRequest = { deleteTarget = null },
            title = { Text("Delete profile?") },
            text = { Text("Remove “${p.name}”? The apps themselves stay as they are.") },
            confirmButton = {
                TextButton(onClick = { onDelete(p.id); deleteTarget = null }) {
                    Text("Delete", color = NeonRed, fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                TextButton(onClick = { deleteTarget = null }) { Text("Cancel") }
            }
        )
    }
}

@Composable
private fun ProfileCard(
    profile: Profile,
    isActive: Boolean,
    busy: Boolean,
    scheduleCount: Int,
    onApply: () -> Unit,
    onThaw: () -> Unit,
    onEdit: () -> Unit,
    onCopy: () -> Unit,
    onShare: () -> Unit,
    onExportFile: () -> Unit,
    onDelete: () -> Unit
) {
    var menu by remember { mutableStateOf(false) }
    val level = FreezeLevel.fromCode(profile.freezeLevel)
    val count = ProfileRepository.parsePackages(profile.packageNamesJson).size

    Card(
        colors = CardDefaults.cardColors(containerColor = Color.Transparent),
        shape = RoundedCornerShape(12.dp),
        modifier = Modifier.fillMaxWidth().border(
            1.dp,
            if (isActive) NeonGreen.copy(alpha = 0.5f) else NeonCyan.copy(alpha = 0.16f),
            RoundedCornerShape(12.dp)
        )
    ) {
        Column(Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Column(Modifier.weight(1f)) {
                    Text(profile.name, color = TextPrimary, fontWeight = FontWeight.SemiBold, fontSize = 14.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    Text(
                        "${level.num} ${level.sub} · $count app(s)" + if (scheduleCount > 0) " · $scheduleCount schedule(s)" else "",
                        color = TextMuted, fontSize = 10.sp, maxLines = 1
                    )
                }
                if (isActive) Text("ACTIVE", color = NeonGreen, fontSize = 10.sp, fontWeight = FontWeight.Bold)
                if (busy) {
                    Spacer(Modifier.width(6.dp))
                    CircularProgressIndicator(Modifier.size(16.dp), color = NeonCyan, strokeWidth = 2.dp)
                }
                Box {
                    IconButton(onClick = { menu = true }, modifier = Modifier.size(30.dp)) {
                        Icon(Icons.Filled.MoreVert, "More", tint = TextMuted, modifier = Modifier.size(18.dp))
                    }
                    DropdownMenu(expanded = menu, onDismissRequest = { menu = false }) {
                        DropdownMenuItem(text = { Text("Edit members") }, onClick = { menu = false; onEdit() })
                        DropdownMenuItem(text = { Text("Copy JSON") }, onClick = { menu = false; onCopy() })
                        DropdownMenuItem(text = { Text("Share JSON") }, onClick = { menu = false; onShare() })
                        DropdownMenuItem(text = { Text("Export to file") }, onClick = { menu = false; onExportFile() })
                        DropdownMenuItem(
                            text = { Text("Delete", color = NeonRed) },
                            onClick = { menu = false; onDelete() }
                        )
                    }
                }
            }
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Button(
                    onClick = onApply, enabled = !busy,
                    colors = ButtonDefaults.buttonColors(containerColor = NeonCyan, contentColor = DeepSpace),
                    shape = RoundedCornerShape(9.dp),
                    modifier = Modifier.weight(1f).height(34.dp),
                    contentPadding = androidx.compose.foundation.layout.PaddingValues(0.dp)
                ) { Text("Apply", fontSize = 11.sp, fontWeight = FontWeight.Bold) }
                OutlinedButton(
                    onClick = onThaw, enabled = !busy,
                    shape = RoundedCornerShape(9.dp),
                    colors = ButtonDefaults.outlinedButtonColors(contentColor = NeonPink),
                    modifier = Modifier.weight(1f).height(34.dp),
                    contentPadding = androidx.compose.foundation.layout.PaddingValues(0.dp)
                ) { Text("Thaw", fontSize = 11.sp, fontWeight = FontWeight.Bold) }
            }
        }
    }
}

private enum class PickerFilter(val title: String) { ALL("ALL"), FROZEN("FROZEN"), SELECTED("SELECTED") }

@Composable
private fun ProfileEditor(
    existing: Profile?,
    apps: List<AppEntry>,
    onSave: (String, FreezeLevel, List<String>) -> Unit,
    onCancel: () -> Unit
) {
    val initial = remember(existing?.id) {
        existing?.let { ProfileRepository.parsePackages(it.packageNamesJson) }?.toSet() ?: emptySet()
    }
    var name by remember(existing?.id) { mutableStateOf(existing?.name ?: "") }
    var level by remember(existing?.id) { mutableStateOf(existing?.let { FreezeLevel.fromCode(it.freezeLevel) } ?: FreezeLevel.HARD_FREEZE) }
    val selected = remember(existing?.id) { mutableStateOf(LinkedHashSet(initial)) }
    var query by remember { mutableStateOf("") }
    var filter by remember { mutableStateOf(PickerFilter.ALL) }

    val shown = apps.filter { a ->
        val byFilter = when (filter) {
            PickerFilter.ALL -> true
            PickerFilter.FROZEN -> a.isFrozen
            PickerFilter.SELECTED -> selected.value.contains(a.packageName)
        }
        byFilter && (query.isBlank() || a.appName.contains(query, true) || a.packageName.contains(query, true))
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(Color.Transparent)
            .padding(horizontal = 12.dp, vertical = 10.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            IconButton(onClick = onCancel, modifier = Modifier.size(34.dp)) {
                Icon(Icons.Filled.ArrowBack, "Back", tint = TextPrimary)
            }
            Box(Modifier.weight(1f)) { GradientTitle(if (existing == null) "NEW PROFILE" else "EDIT PROFILE", fontSize = 18.sp) }
        }
        GradientRule()

        CompactTextField(
            value = name,
            onValueChange = { name = it },
            placeholder = "Profile name (e.g. Gaming)",
            heightDp = 38.dp,
            fontSize = 13
        )

        Row(horizontalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.fillMaxWidth()) {
            FreezeLevel.entries.forEach { lv ->
                LevelBox(lv, lv == level, Modifier.weight(1f)) { level = lv }
            }
        }

        CompactTextField(
            value = query,
            onValueChange = { query = it },
            placeholder = "Search apps…",
            heightDp = 36.dp,
            fontSize = 12
        )

        Row(horizontalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.fillMaxWidth()) {
            PickerFilter.entries.forEach { f ->
                val sel = f == filter
                Box(
                    Modifier
                        .weight(1f)
                        .clip(RoundedCornerShape(8.dp))
                        .background(if (sel) NeonCyan.copy(alpha = 0.18f) else Color.Transparent)
                        .border(1.dp, if (sel) NeonCyan else TextMuted.copy(alpha = 0.35f), RoundedCornerShape(8.dp))
                        .clickable { filter = f }
                        .padding(vertical = 6.dp),
                    contentAlignment = Alignment.Center
                ) { Text(f.title, color = if (sel) NeonCyan else TextMuted, fontSize = 10.sp, fontWeight = FontWeight.SemiBold) }
            }
        }

        LazyColumn(verticalArrangement = Arrangement.spacedBy(4.dp), modifier = Modifier.weight(1f)) {
            if (shown.isEmpty()) {
                item { Text("No matching apps.", color = TextMuted, fontSize = 12.sp) }
            }
            items(shown, key = { it.packageName }) { app ->
                val checked = selected.value.contains(app.packageName)
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(9.dp))
                        .border(
                            1.dp,
                            if (checked) NeonCyan.copy(alpha = 0.5f) else TextMuted.copy(alpha = 0.18f),
                            RoundedCornerShape(9.dp)
                        )
                        .clickable {
                            if (checked) selected.value.remove(app.packageName) else selected.value.add(app.packageName)
                        }
                        .padding(horizontal = 10.dp, vertical = 7.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(Modifier.weight(1f)) {
                        Text(
                            app.appName,
                            color = if (app.isFrozen) NeonRed else TextPrimary,
                            fontSize = 12.sp, fontWeight = FontWeight.Medium, maxLines = 1, overflow = TextOverflow.Ellipsis
                        )
                        Text(app.packageName, color = TextMuted, fontSize = 9.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    }
                    Box(
                        Modifier
                            .size(20.dp)
                            .clip(CircleShape)
                            .background(if (checked) NeonCyan else Color.Transparent)
                            .border(1.dp, if (checked) NeonCyan else TextMuted.copy(alpha = 0.5f), CircleShape),
                        contentAlignment = Alignment.Center
                    ) { if (checked) Icon(Icons.Filled.Check, null, tint = DeepSpace, modifier = Modifier.size(14.dp)) }
                }
            }
        }

        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
            OutlinedButton(
                onClick = onCancel,
                modifier = Modifier.weight(1f).height(42.dp),
                shape = RoundedCornerShape(11.dp),
                colors = ButtonDefaults.outlinedButtonColors(contentColor = TextMuted),
                contentPadding = androidx.compose.foundation.layout.PaddingValues(0.dp)
            ) { Text("Cancel", fontSize = 12.sp) }
            Button(
                onClick = { onSave(name, level, selected.value.toList()) },
                modifier = Modifier.weight(1.6f).height(42.dp),
                colors = ButtonDefaults.buttonColors(containerColor = NeonCyan, contentColor = DeepSpace),
                shape = RoundedCornerShape(11.dp),
                contentPadding = androidx.compose.foundation.layout.PaddingValues(0.dp)
            ) {
                Text(
                    "${if (existing == null) "Create" else "Save"} profile · ${selected.value.size}",
                    fontSize = 12.sp, fontWeight = FontWeight.Bold
                )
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