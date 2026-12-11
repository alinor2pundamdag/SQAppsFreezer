package com.sqappsfreezer.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowBack
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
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
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.sqappsfreezer.data.Profile
import com.sqappsfreezer.data.Schedule
import androidx.compose.ui.graphics.Color

@Composable
fun SchedulesScreen(
    schedules: List<Schedule>,
    profiles: List<Profile>,
    onCreate: (String, String, Long, Int, Int) -> Unit,
    onToggle: (Schedule) -> Unit,
    onDelete: (Long) -> Unit,
    onRunNow: (Long) -> Unit,
    onBack: () -> Unit
) {
    var name by remember { mutableStateOf("") }
    var trigger by remember { mutableStateOf("SCREEN_OFF") }
    var profileId by remember { mutableStateOf(profiles.firstOrNull()?.id ?: -1L) }
    LaunchedEffect(profiles) {
        if (profiles.isEmpty()) profileId = -1L
        else if (profileId <= 0L || profiles.none { it.id == profileId }) profileId = profiles.first().id
    }
    var hour by remember { mutableStateOf("22") }
    var minute by remember { mutableStateOf("0") }

    Column(
        modifier = Modifier.fillMaxSize().background(Color.Transparent).padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            IconButton(onClick = onBack) { Icon(Icons.Filled.ArrowBack, "Back", tint = TextPrimary) }
            Box(Modifier.weight(1f)) { GradientTitle("SCHEDULES", fontSize = 20.sp) }
        }
        GradientRule()

        Text("Create a schedule that freezes a profile automatically.", color = TextMuted, fontSize = 12.sp)

        if (profiles.isEmpty()) {
            Text("Create a Profile first (Profiles tab) before adding schedules.", color = NeonGold, fontSize = 12.sp)
        }

        OutlinedTextField(
            value = name, onValueChange = { name = it }, label = { Text("Schedule name") },
            singleLine = true, modifier = Modifier.fillMaxWidth(),
            colors = OutlinedTextFieldDefaults.colors(
                focusedBorderColor = NeonCyan, unfocusedBorderColor = TextMuted,
                focusedLabelColor = NeonCyan, unfocusedLabelColor = TextMuted
            )
        )

        // Trigger chips
        Row(horizontalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.fillMaxWidth()) {
            listOf("SCREEN_OFF" to "Screen off", "TIME" to "Time of day").forEach { (key, label) ->
                val sel = trigger == key
                Box(
                    modifier = Modifier.weight(1f)
                        .clip(RoundedCornerShape(9.dp))
                        .background(if (sel) NeonCyan.copy(alpha = 0.18f) else Color.Transparent)
                        .border(1.dp, if (sel) NeonCyan else TextMuted.copy(alpha = 0.4f), RoundedCornerShape(9.dp))
                        .clickable { trigger = key }
                        .padding(vertical = 9.dp),
                    contentAlignment = Alignment.Center
                ) { Text(label, color = if (sel) NeonCyan else TextMuted, fontSize = 11.sp) }
            }
        }

        // Profile chips
        if (profiles.isNotEmpty()) {
            Text("Profile", color = TextMuted, fontSize = 11.sp)
            Row(
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                modifier = Modifier.horizontalScroll(rememberScrollState())
            ) {
                profiles.forEach { p ->
                    val sel = p.id == profileId
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(8.dp))
                            .background(if (sel) NeonAqua.copy(alpha = 0.2f) else Color.Transparent)
                            .border(1.dp, if (sel) NeonAqua else TextMuted.copy(alpha = 0.4f), RoundedCornerShape(8.dp))
                            .clickable { profileId = p.id }
                            .padding(horizontal = 10.dp, vertical = 6.dp)
                    ) { Text(p.name, color = if (sel) NeonAqua else TextMuted, fontSize = 11.sp, maxLines = 1, overflow = TextOverflow.Ellipsis) }
                }
            }
        }

        if (trigger == "TIME") {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(
                    value = hour, onValueChange = { hour = it.filter { c -> c.isDigit() }.take(2) },
                    label = { Text("Hour") }, singleLine = true, modifier = Modifier.width(110.dp),
                    colors = OutlinedTextFieldDefaults.colors(focusedBorderColor = NeonCyan, unfocusedBorderColor = TextMuted)
                )
                OutlinedTextField(
                    value = minute, onValueChange = { minute = it.filter { c -> c.isDigit() }.take(2) },
                    label = { Text("Min") }, singleLine = true, modifier = Modifier.width(110.dp),
                    colors = OutlinedTextFieldDefaults.colors(focusedBorderColor = NeonCyan, unfocusedBorderColor = TextMuted)
                )
            }
        }

        Button(
            onClick = {
                if (name.isNotBlank() && profileId > 0) {
                    onCreate(name.trim(), trigger, profileId, hour.toIntOrNull()?.coerceIn(0, 23) ?: 22, minute.toIntOrNull()?.coerceIn(0, 59) ?: 0)
                    name = ""
                }
            },
            enabled = profiles.isNotEmpty(),
            modifier = Modifier.fillMaxWidth(),
            colors = ButtonDefaults.buttonColors(containerColor = NeonCyan, contentColor = DeepSpace, disabledContainerColor = SurfaceDark),
            shape = RoundedCornerShape(10.dp)
        ) { Text("Create schedule", fontWeight = FontWeight.Bold) }

        Text("Saved schedules", color = TextPrimary, fontWeight = FontWeight.SemiBold, fontSize = 13.sp)
        if (schedules.isEmpty()) {
            Text("No schedules yet.", color = TextMuted, fontSize = 12.sp)
        }
        LazyColumn(verticalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.weight(1f)) {
            items(schedules, key = { it.id }) { s ->
                Column(
                    Modifier.fillMaxWidth()
                        .clip(RoundedCornerShape(12.dp))
                        .background(Color.Transparent)
                        .border(1.dp, if (s.isActive) NeonCyan.copy(alpha = 0.4f) else TextMuted.copy(alpha = 0.3f), RoundedCornerShape(12.dp))
                        .padding(12.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween) {
                        Text(s.name, color = TextPrimary, fontWeight = FontWeight.Medium, modifier = Modifier.weight(1f))
                        Switch(
                            checked = s.isActive, onCheckedChange = { onToggle(s) },
                            colors = SwitchDefaults.colors(checkedThumbColor = NeonCyan, checkedTrackColor = NeonCyan.copy(alpha = 0.4f))
                        )
                    }
                    Text(
                        "${s.triggerType} • ${if (s.triggerType == "TIME") s.conditionJson else "on screen off"}",
                        color = TextMuted, fontSize = 11.sp, maxLines = 1, overflow = TextOverflow.Ellipsis
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedButton(
                            onClick = { onRunNow(s.id) },
                            shape = RoundedCornerShape(8.dp),
                            colors = ButtonDefaults.outlinedButtonColors(contentColor = NeonCyan),
                            modifier = Modifier.height(34.dp)
                        ) { Text("Run now", fontSize = 11.sp) }
                        OutlinedButton(
                            onClick = { onDelete(s.id) },
                            shape = RoundedCornerShape(8.dp),
                            colors = ButtonDefaults.outlinedButtonColors(contentColor = NeonRed),
                            modifier = Modifier.height(34.dp)
                        ) { Text("Delete", fontSize = 11.sp) }
                    }
                }
            }
        }
    }
}