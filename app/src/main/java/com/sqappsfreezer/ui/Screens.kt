package com.sqappsfreezer.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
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
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.List
import androidx.compose.material.icons.filled.Menu
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.Star
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.sqappsfreezer.data.AppEntry
import com.sqappsfreezer.data.FreezeLevel
import com.sqappsfreezer.data.effectivePackage

@Composable
fun DashboardScreen(
    state: UiState,
    onPanic: () -> Unit,
    onOpenSetup: () -> Unit = {},
    onFreezeZombie: (String, FreezeLevel) -> Unit = { _, _ -> },
    onUnfreezeZombie: (String) -> Unit = {},
    onThemes: () -> Unit = {},
    onSettings: () -> Unit = {},
    onAbout: () -> Unit = {}
) {
    var menuOpen by remember { mutableStateOf(false) }
    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(Color.Transparent)
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 16.dp, vertical = 8.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        // Compact header: title + menu on ONE row (no wasted empty top bar).
        Row(verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f)) {
                GradientTitle("SQAPPSFREEZER", fontSize = 26.sp)
                Text("Absolute freeze console — no root", color = TextMuted, fontSize = 12.sp, maxLines = 1)
            }
            androidx.compose.foundation.layout.Box {
                IconButton(onClick = { menuOpen = true }) {
                    Icon(Icons.Filled.Menu, "Menu", tint = TextPrimary)
                }
                DropdownMenu(expanded = menuOpen, onDismissRequest = { menuOpen = false }) {
                    DropdownMenuItem(
                        text = { Text("Themes", color = TextPrimary) },
                        leadingIcon = { Icon(Icons.Filled.List, null, tint = TextPrimary) },
                        onClick = { menuOpen = false; onThemes() }
                    )
                    DropdownMenuItem(
                        text = { Text("Settings", color = TextPrimary) },
                        leadingIcon = { Icon(Icons.Filled.Settings, null, tint = TextPrimary) },
                        onClick = { menuOpen = false; onSettings() }
                    )
                    DropdownMenuItem(
                        text = { Text("About", color = TextPrimary) },
                        leadingIcon = { Icon(Icons.Filled.Info, null, tint = TextPrimary) },
                        onClick = { menuOpen = false; onAbout() }
                    )
                }
            }
        }
        GradientRule()

        // About strip — fully readable, compact, and tappable (opens the full About page).
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(12.dp))
                .background(Color.Transparent)
                .border(1.dp, NeonCyan.copy(alpha = 0.28f), RoundedCornerShape(12.dp))
                .clickable { onAbout() }
                .padding(horizontal = 10.dp, vertical = 7.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text("Freeze background apps — save RAM, CPU & battery.", color = TextPrimary, fontSize = 11.sp)
                Text("Shizuku L1–L4 · Profiles · Schedules · Watchdog · RAM.", color = NeonAqua, fontSize = 11.sp)
                Text("Offline · nothing auto-frozen · no cloud, no ads.", color = NeonGold, fontSize = 11.sp)
            }
            Text("›", color = NeonCyan, fontSize = 22.sp, fontWeight = FontWeight.Bold)
        }

        // Reliability banner — helps prevent OEM force-stops / weak freeze.
        val s = state.setup
        if (!s.shizukuPermitted || !s.batteryExempt || !s.notificationsGranted) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(12.dp))
                    .background(NeonGold.copy(alpha = 0.12f))
                    .border(1.dp, NeonGold.copy(alpha = 0.5f), RoundedCornerShape(12.dp))
                    .clickable { onOpenSetup() }
                    .padding(12.dp)
            ) {
                Text(
                    "⚠ Optimize for reliability → Setup & Permissions (Shizuku, battery, notifications)",
                    color = NeonGold, fontSize = 12.sp, maxLines = 2
                )
            }
        }

        // Engine status pill
        val live = state.engineStatus.startsWith("LIVE")
        val pillColor = if (live) NeonGreen else NeonGold
        Box(
            modifier = Modifier
                .clip(RoundedCornerShape(50))
                .border(1.dp, pillColor, RoundedCornerShape(50))
                .padding(horizontal = 14.dp, vertical = 6.dp)
        ) {
            Text(state.engineStatus, color = pillColor, fontSize = 13.sp, fontWeight = FontWeight.Medium)
        }

        // Stats row
        Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            StatCard("Frozen", "${state.frozenCount}", Modifier.weight(1f))
            StatCard("Installed", "${state.totalCount}", Modifier.weight(1f))
        }

        state.capabilities?.let { caps ->
            Card(
                colors = CardDefaults.cardColors(containerColor = Color.Transparent),
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier.fillMaxWidth().border(1.dp, NeonCyan.copy(alpha = 0.18f), RoundedCornerShape(12.dp))
            ) {
                Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text("Device capability scan", color = TextPrimary, fontWeight = FontWeight.SemiBold)
                    Text("Android ${caps.androidVersion} (API ${caps.sdkInt}) • ${caps.manufacturer} ${caps.model}", color = TextMuted, fontSize = 13.sp)
                    Text("Shizuku: ${if (caps.shizukuRunning) "running" else "not running"} • permitted: ${caps.shizukuPermitted}", color = TextMuted, fontSize = 13.sp)
                    Text("Accessibility: ${if (caps.accessibilityEnabled) "enabled" else "disabled"}", color = TextMuted, fontSize = 13.sp)
                    Text("Recommended engine: ${caps.recommendedEngine}", color = NeonCyan, fontSize = 13.sp)
                }
            }
        }

        OutlinedButton(
            onClick = onPanic,
            modifier = Modifier.fillMaxWidth().height(52.dp),
            shape = RoundedCornerShape(12.dp),
            colors = ButtonDefaults.outlinedButtonColors(contentColor = NeonRed)
        ) {
            Text("PANIC — Unfreeze All", fontWeight = FontWeight.Bold)
        }

        Text("Recent activity", color = TextPrimary, fontWeight = FontWeight.SemiBold)
        if (state.logs.isEmpty()) {
            Text("No freeze actions yet.", color = TextMuted, fontSize = 13.sp)
        } else {
            state.logs.take(5).forEach { log ->
                Text(
                    "${if (log.success) "✓" else "✗"} ${log.action} ${log.packageName} — ${log.message}",
                    color = if (log.success) NeonGreen else NeonRed,
                    fontSize = 12.sp
                )
            }
        }

        ZombieSuggestions(state, onFreezeZombie, onUnfreezeZombie)
        Spacer(Modifier.height(6.dp))
    }
}

@Composable
private fun StatCard(label: String, value: String, modifier: Modifier = Modifier) {
    Card(
        colors = CardDefaults.cardColors(containerColor = Color.Transparent),
        shape = RoundedCornerShape(12.dp),
        modifier = modifier
            .shadow(6.dp, RoundedCornerShape(12.dp), ambientColor = NeonCyan.copy(alpha = 0.25f))
            .border(1.dp, NeonCyan.copy(alpha = 0.2f), RoundedCornerShape(12.dp))
    ) {
        Column(Modifier.padding(14.dp)) {
            Text(value, color = NeonCyan, fontSize = 24.sp, fontWeight = FontWeight.Bold)
            Text(label, color = TextMuted, fontSize = 12.sp)
        }
    }
}

private enum class AppFilter(val title: String) {
    INSTALLED("INSTALLED"),
    NON_SYSTEM("NON-SYSTEM"),
    SYSTEM("SYSTEM"),
    CLONES("CLONES")
}

@Composable
fun AppListScreen(
    state: UiState,
    onFreeze: (String, FreezeLevel, Int) -> Unit,
    onUnfreeze: (String, Int) -> Unit,
    onFreezeAll: (FreezeLevel) -> Unit,
    onUnfreezeAll: () -> Unit,
    onToggleException: (String) -> Unit,
    onScanClones: () -> Unit
) {
    var query by remember { mutableStateOf("") }
    var selectedLevel by remember { mutableStateOf(FreezeLevel.HARD_FREEZE) }
    var confirmNuclearFor by remember { mutableStateOf<String?>(null) }
    var filter by remember { mutableStateOf(AppFilter.INSTALLED) }

    val byCategory = when (filter) {
        AppFilter.INSTALLED -> state.apps.filter { !it.isSystem && !it.isClone }
        AppFilter.NON_SYSTEM -> state.apps.filter { it.isSystem && it.hasLauncher }
        AppFilter.SYSTEM -> state.apps.filter { it.isSystem && !it.hasLauncher }
        AppFilter.CLONES -> state.cloneApps
    }
    val filtered = byCategory.filter {
        query.isBlank() || it.appName.contains(query, ignoreCase = true) || it.packageName.contains(query, ignoreCase = true)
    }
    val exceptionCount = state.apps.count { !it.isSystem && it.isException }
    val hap = LocalHapticFeedback.current

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(Color.Transparent)
            .padding(horizontal = 12.dp, vertical = 10.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        GradientTitle("APPS", fontSize = 20.sp)
        GradientRule()

        // Category filter — single-line chips
        Row(horizontalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.fillMaxWidth()) {
            AppFilter.entries.forEach { f ->
                val sel = f == filter
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .clip(RoundedCornerShape(8.dp))
                        .background(if (sel) NeonCyan.copy(alpha = 0.18f) else Color.Transparent)
                        .border(1.dp, if (sel) NeonCyan else TextMuted.copy(alpha = 0.4f), RoundedCornerShape(8.dp))
                        .clickable { filter = f }
                        .padding(vertical = 7.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        f.title,
                        color = if (sel) NeonCyan else TextMuted,
                        fontSize = 9.sp,
                        maxLines = 1,
                        softWrap = false,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
        }

        CompactTextField(
            value = query,
            onValueChange = { query = it },
            placeholder = "Search apps",
            heightDp = 38.dp,
            fontSize = 13
        )

        // Freeze level selector — 4 equal boxes, single-line sub-label (Hard Freeze never wraps)
        Row(horizontalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.fillMaxWidth()) {
            FreezeLevel.entries.forEach { lv ->
                LevelBox(lv, lv == selectedLevel, Modifier.weight(1f)) { selectedLevel = lv }
            }
        }

        if (selectedLevel == FreezeLevel.NUCLEAR) {
            Text(
                "⚠ L4 uninstalls for the user — double confirmation.",
                color = NeonGold, fontSize = 11.sp, maxLines = 1, overflow = TextOverflow.Ellipsis
            )
        }

        if (filter == AppFilter.CLONES) {
            Button(
                onClick = onScanClones,
                modifier = Modifier.fillMaxWidth().height(38.dp),
                colors = ButtonDefaults.buttonColors(containerColor = NeonAqua, contentColor = DeepSpace),
                shape = RoundedCornerShape(10.dp),
                contentPadding = PaddingValues(0.dp)
            ) { Text("Scan for clones (Dual Apps)", fontSize = 11.sp, fontWeight = FontWeight.Bold) }
            Text("Clones live in another Android user — freezing is per-user.", color = TextMuted, fontSize = 10.sp, maxLines = 1)
        }

        // Bulk actions on INSTALLED APPS only
        if (filter == AppFilter.INSTALLED) {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                Button(
                    onClick = { hap.performHapticFeedback(HapticFeedbackType.LongPress); onFreezeAll(selectedLevel) },
                    modifier = Modifier.weight(1f).height(38.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = NeonCyan, contentColor = DeepSpace),
                    shape = RoundedCornerShape(10.dp),
                    contentPadding = PaddingValues(0.dp)
                ) { Text("FREEZE ALL", fontSize = 11.sp, fontWeight = FontWeight.Bold, maxLines = 1) }
                Button(
                    onClick = { hap.performHapticFeedback(HapticFeedbackType.LongPress); onUnfreezeAll() },
                    modifier = Modifier.weight(1f).height(38.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = NeonPink, contentColor = Color.White),
                    shape = RoundedCornerShape(10.dp),
                    contentPadding = PaddingValues(0.dp)
                ) { Text("UNFREEZE ALL", fontSize = 11.sp, fontWeight = FontWeight.Bold, maxLines = 1) }
            }
            Text(
                "Exceptions: $exceptionCount (skipped by Freeze All) — tap ☆ to add/remove",
                color = TextMuted, fontSize = 10.sp, maxLines = 1, overflow = TextOverflow.Ellipsis
            )
        }

        if (filtered.isEmpty()) {
            Text("No apps in this list.", color = TextMuted, fontSize = 12.sp)
        }

        LazyColumn(verticalArrangement = Arrangement.spacedBy(6.dp)) {
            items(filtered, key = { it.packageName }) { app ->
                AppRow(
                    app = app,
                    busy = state.busyPackage == app.packageName,
                    nuclearArmed = confirmNuclearFor == app.packageName,
                    onFreeze = {
                        if (selectedLevel == FreezeLevel.NUCLEAR && confirmNuclearFor != app.packageName) {
                            confirmNuclearFor = app.packageName
                        } else {
                            confirmNuclearFor = null
                            onFreeze(app.effectivePackage(), selectedLevel, app.userId)
                        }
                    },
                    onUnfreeze = { onUnfreeze(app.effectivePackage(), app.userId) },
                    onToggleException = { onToggleException(app.packageName) }
                )
            }
        }
    }
}

/** Equal-width/height level box; title + single-line sub-label, both centred. */
@Composable
internal fun LevelBox(
    level: FreezeLevel,
    selected: Boolean,
    modifier: Modifier = Modifier,
    onClick: () -> Unit
) {
    Column(
        modifier = modifier
            .height(46.dp)
            .clip(RoundedCornerShape(9.dp))
            .background(if (selected) NeonCyan.copy(alpha = 0.18f) else Color.Transparent)
            .border(1.dp, if (selected) NeonCyan else TextMuted.copy(alpha = 0.4f), RoundedCornerShape(9.dp))
            .clickable(onClick = onClick)
            .padding(horizontal = 2.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        Text(level.num, color = if (selected) NeonCyan else TextPrimary, fontSize = 12.sp, fontWeight = FontWeight.Bold)
        Text(
            level.sub,
            color = if (selected) NeonCyan else TextMuted,
            fontSize = 9.sp,
            maxLines = 1,
            softWrap = false,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.padding(top = 1.dp)
        )
    }
}

@Composable
private fun AppRow(
    app: AppEntry,
    busy: Boolean,
    nuclearArmed: Boolean,
    onFreeze: () -> Unit,
    onUnfreeze: () -> Unit,
    onToggleException: () -> Unit
) {
    Card(
        colors = CardDefaults.cardColors(containerColor = Color.Transparent),
        shape = RoundedCornerShape(10.dp),
        modifier = Modifier.fillMaxWidth().border(1.dp, TextMuted.copy(alpha = 0.14f), RoundedCornerShape(10.dp))
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Column(Modifier.weight(1f)) {
                Text(
                    app.appName,
                    color = if (app.isFrozen) NeonRed else TextPrimary,
                    fontWeight = FontWeight.Medium,
                    fontSize = 14.sp,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(app.packageName, color = TextMuted, fontSize = 10.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                if (app.isClone) Text("Clone • user ${app.userId}", color = NeonAqua, fontSize = 10.sp)
            }
            if (!app.isBlocked) {
                IconButton(onClick = onToggleException, modifier = Modifier.size(30.dp)) {
                    Icon(
                        imageVector = Icons.Filled.Star,
                        contentDescription = "Exception",
                        tint = if (app.isException) NeonGold else TextMuted.copy(alpha = 0.55f),
                        modifier = Modifier.size(16.dp)
                    )
                }
            }
            when {
                busy -> CircularProgressIndicator(Modifier.size(18.dp), color = NeonCyan, strokeWidth = 2.dp)
                app.isFrozen -> Button(
                    onClick = onUnfreeze,
                    shape = RoundedCornerShape(8.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = NeonPink, contentColor = Color.White),
                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 0.dp),
                    modifier = Modifier.height(32.dp)
                ) { Text("Thaw", fontSize = 11.sp, maxLines = 1) }
                app.isBlocked -> Text("System", color = NeonGold, fontSize = 10.sp)
                else -> Button(
                    onClick = onFreeze,
                    shape = RoundedCornerShape(8.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = if (nuclearArmed) NeonRed else NeonCyan,
                        contentColor = DeepSpace
                    ),
                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 0.dp),
                    modifier = Modifier.height(32.dp)
                ) { Text(if (nuclearArmed) "CONFIRM L4" else "Freeze", fontSize = 11.sp, maxLines = 1) }
            }
        }
    }
}

@Composable
fun MonitorScreen(state: UiState, reduceMotion: Boolean = false, onOpenRamDetail: () -> Unit = {}) {
    // Single LazyColumn so the whole screen is swipeable (logs are always reachable).
    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .background(Color.Transparent)
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        item { GradientTitle("LIVE MONITOR", fontSize = 22.sp) }
        item { GradientRule() }
        item { Text(state.engineStatus, color = TextMuted, fontSize = 13.sp) }

        // Compact, tappable RAM HUD -> full-screen per-app RAM
        item { RamHud(state.ram, reduceMotion, compact = true, onTap = onOpenRamDetail) }

        item {
            Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                StatCard("Frozen", "${state.frozenCount}", Modifier.weight(1f))
                StatCard("Thawed", "${state.totalCount - state.frozenCount}", Modifier.weight(1f))
            }
        }
        item { Text("Live log stream", color = TextPrimary, fontWeight = FontWeight.SemiBold) }
        if (state.logs.isEmpty()) {
            item { Text("No events yet. Freeze an app to see live logs.", color = TextMuted, fontSize = 13.sp) }
        }
        items(state.logs, key = { it.id }) { log ->
            Text(
                "${log.timestamp} • ${log.action} ${log.packageName} • ${log.trigger} ${if (log.success) "✓" else "✗"}",
                color = if (log.success) NeonGreen else NeonRed,
                fontSize = 10.sp,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}


