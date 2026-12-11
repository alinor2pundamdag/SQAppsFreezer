package com.sqappsfreezer.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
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
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.graphics.Color

data class RamAppEntry(
    val packageName: String,
    val label: String,
    val pssKb: Long,
    val isSystem: Boolean = false
)

private fun mb(kb: Long): String = "%.1f MB".format(kb / 1024.0)

@Composable
fun RamDetailScreen(
    apps: List<RamAppEntry>,
    totalKb: Long,
    onRefresh: () -> Unit,
    onBack: () -> Unit
) {
    Column(
        modifier = Modifier.fillMaxSize().background(Color.Transparent).padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            IconButton(onClick = onBack) { Icon(Icons.Filled.ArrowBack, "Back", tint = TextPrimary) }
            Text("RAM usage by app", color = NeonCyan, fontSize = 20.sp, fontWeight = FontWeight.Bold)
        }
        Text("Total PSS: ${mb(totalKb)} • ${apps.size} processes", color = TextMuted, fontSize = 12.sp)
        Text("Tap refresh to update (live).", color = TextMuted, fontSize = 10.sp)

        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            androidx.compose.material3.OutlinedButton(
                onClick = onRefresh,
                shape = RoundedCornerShape(8.dp),
                colors = androidx.compose.material3.ButtonDefaults.outlinedButtonColors(contentColor = NeonCyan)
            ) { Text("Refresh", fontSize = 11.sp) }
        }

        if (apps.isEmpty()) {
            Text("No data (needs a moment / running processes unavailable).", color = TextMuted, fontSize = 12.sp)
        }

        LazyColumn(verticalArrangement = Arrangement.spacedBy(6.dp)) {
            items(apps, key = { it.packageName }) { a ->
                val frac = if (totalKb > 0) (a.pssKb.toFloat() / totalKb) else 0f
                Column(
                    Modifier.fillMaxWidth()
                        .clip(RoundedCornerShape(10.dp))
                        .background(Color.Transparent)
                        .padding(10.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        Text(a.label, color = TextPrimary, fontSize = 13.sp, fontWeight = FontWeight.Medium, maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.weight(1f))
                        Text(mb(a.pssKb), color = NeonAqua, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                    }
                    Text(a.packageName, color = TextMuted, fontSize = 10.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    androidx.compose.foundation.Canvas(Modifier.fillMaxWidth().padding(top = 2.dp)) {
                        val h = 6.dp.toPx()
                        drawRoundRect(
                            color = androidx.compose.ui.graphics.Color(0xFF20202C),
                            size = androidx.compose.ui.geometry.Size(size.width, h),
                            cornerRadius = androidx.compose.ui.geometry.CornerRadius(h / 2)
                        )
                        if (frac > 0f) {
                            drawRoundRect(
                                color = NeonCyan,
                                size = androidx.compose.ui.geometry.Size(size.width * frac.coerceIn(0f, 1f), h),
                                cornerRadius = androidx.compose.ui.geometry.CornerRadius(h / 2)
                            )
                        }
                    }
                }
            }
        }
    }
}