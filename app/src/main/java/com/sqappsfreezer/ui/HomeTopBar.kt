package com.sqappsfreezer.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.List
import androidx.compose.material.icons.filled.Menu
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

/**
 * Home top bar with the upper-right hamburger (3-line) menu.
 * Items: Themes, Settings, About. Decision: DropdownMenu (anchored), not a drawer.
 */
@Composable
fun HomeTopBar(
    titleColor: androidx.compose.ui.graphics.Color,
    menuTextColor: androidx.compose.ui.graphics.Color,
    title: String = "",
    onThemes: () -> Unit,
    onSettings: () -> Unit,
    onAbout: () -> Unit
) {
    var open by remember { mutableStateOf(false) }

    Row(
        modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Text(title, color = titleColor, fontSize = 22.sp, fontWeight = FontWeight.Bold)

        androidx.compose.foundation.layout.Box {
            IconButton(onClick = { open = true }) {
                Icon(
                    imageVector = Icons.Filled.Menu,
                    contentDescription = "Menu",
                    tint = menuTextColor,
                    modifier = Modifier.size(26.dp)
                )
            }
            DropdownMenu(expanded = open, onDismissRequest = { open = false }) {
                DropdownMenuItem(
                    text = { Text("Themes", color = menuTextColor) },
                    leadingIcon = { Icon(Icons.Filled.List, null, tint = menuTextColor) },
                    onClick = { open = false; onThemes() }
                )
                DropdownMenuItem(
                    text = { Text("Settings", color = menuTextColor) },
                    leadingIcon = { Icon(Icons.Filled.Settings, null, tint = menuTextColor) },
                    onClick = { open = false; onSettings() }
                )
                DropdownMenuItem(
                    text = { Text("About", color = menuTextColor) },
                    leadingIcon = { Icon(Icons.Filled.Info, null, tint = menuTextColor) },
                    onClick = { open = false; onAbout() }
                )
            }
        }
    }
}
