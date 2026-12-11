package com.sqappsfreezer.ui

import androidx.compose.foundation.Image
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
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowBack
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.List
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.Star
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.sqappsfreezer.R
import com.sqappsfreezer.nav.GlassyNavBar
import com.sqappsfreezer.nav.NavItem
import com.sqappsfreezer.theme.GlassyNavVariant
import com.sqappsfreezer.theme.ThemeMode

/** Premium themes hub: mode, nav style gallery, BVC backdrop showcase. */
@Composable
fun ThemesScreen(
    onBack: () -> Unit,
    onOpenGlassyNavTab: () -> Unit,
    mode: ThemeMode,
    onSetMode: (ThemeMode) -> Unit,
    variant: GlassyNavVariant,
    onPickVariant: (GlassyNavVariant) -> Unit
) {
    val previewItems = rememberNavItems()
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
                GradientTitle("THEMES", fontSize = 22.sp)
            }
            GradientRule()
            Text("Personalise the console — colours, glass and motion.", color = TextMuted, fontSize = 11.sp)
        }

        item { GradientTitle("THEME MODE", fontSize = 15.sp) }
        items(ThemeMode.entries.toList()) { m ->
            val active = m == mode
            val accent = if (m == ThemeMode.GLASSY) NeonCyan else NeonPink
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(52.dp)
                    .clip(RoundedCornerShape(13.dp))
                    .background(
                        if (active) accent.copy(alpha = 0.14f)
                        else SurfaceDark.copy(alpha = 0.68f)
                    )
                    .border(1.dp, if (active) accent else TextMuted.copy(alpha = 0.35f), RoundedCornerShape(13.dp))
                    .clickable { onSetMode(m) }
                    .padding(horizontal = 12.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Box(
                    Modifier
                        .size(10.dp)
                        .clip(CircleShape)
                        .background(accent)
                )
                Column(Modifier.weight(1f)) {
                    Text(m.title, color = TextPrimary, fontSize = 14.sp, fontWeight = FontWeight.SemiBold)
                    Text(
                        if (m == ThemeMode.GLASSY) "Frosted dark glass everywhere (recommended)"
                        else "Same glass depth with sharper sci-fi accents",
                        color = TextMuted, fontSize = 10.sp
                    )
                }
                if (active) Icon(Icons.Filled.Check, null, tint = accent, modifier = Modifier.size(18.dp))
            }
        }

        item { GradientTitle("BOTTOM NAVIGATION", fontSize = 15.sp) }
        item {
            Column(
                Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(15.dp))
                    .background(Color.Transparent)
                    .border(1.dp, NeonCyan.copy(alpha = 0.3f), RoundedCornerShape(15.dp))
                    .clickable { onOpenGlassyNavTab() }
                    .padding(12.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Column(Modifier.weight(1f)) {
                        Text("Glassy NavTab", color = TextPrimary, fontSize = 15.sp, fontWeight = FontWeight.SemiBold)
                        Text("Current: ${variant.title} — tap for all four styles", color = NeonAqua, fontSize = 10.sp)
                    }
                    Icon(Icons.Filled.KeyboardArrowRight, null, tint = NeonCyan)
                }
                Box(Modifier.fillMaxWidth().height(82.dp), contentAlignment = Alignment.Center) {
                    GlassyNavBar(
                        items = previewItems,
                        currentIndex = 0,
                        variant = variant,
                        mode = mode,
                        reduceMotion = true,
                        onSelect = {}
                    )
                }
            }
        }

        item { GradientTitle("STYLE GALLERY", fontSize = 15.sp) }
        items(GlassyNavVariant.entries.toList(), key = { it.id }) { v ->
            val selected = v == variant
            Column(
                Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(14.dp))
                    .background(Color.Transparent)
                    .border(
                        1.dp,
                        if (selected) NeonAqua else TextMuted.copy(alpha = 0.3f),
                        RoundedCornerShape(14.dp)
                    )
                    .clickable { onPickVariant(v) }
                    .padding(10.dp),
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(v.title, color = if (selected) NeonAqua else TextPrimary, fontSize = 13.sp, fontWeight = FontWeight.SemiBold, modifier = Modifier.weight(1f))
                    if (selected) Text("ACTIVE", color = NeonGreen, fontSize = 9.sp, fontWeight = FontWeight.Bold)
                }
                Text(v.blurb, color = TextMuted, fontSize = 10.sp, lineHeight = 14.sp)
                Box(Modifier.fillMaxWidth().height(74.dp), contentAlignment = Alignment.Center) {
                    GlassyNavBar(
                        items = previewItems,
                        currentIndex = when (v) {
                            GlassyNavVariant.NEON_WAVE -> 0
                            GlassyNavVariant.SPOTLIGHT -> 2
                            GlassyNavVariant.BUBBLE_NOTCH -> 1
                            GlassyNavVariant.FROSTED_LIGHT -> 3
                        },
                        variant = v,
                        mode = mode,
                        reduceMotion = true,
                        onSelect = {}
                    )
                }
            }
        }

        item { GradientTitle("BACKDROP", fontSize = 15.sp) }
        item {
            Column(
                Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(15.dp))
                    .background(Color.Transparent)
                    .border(1.dp, NeonPink.copy(alpha = 0.25f), RoundedCornerShape(15.dp))
                    .padding(10.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Image(
                    painter = painterResource(R.drawable.bvc_bg),
                    contentDescription = "BVC backdrop",
                    contentScale = ContentScale.Crop,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(120.dp)
                        .clip(RoundedCornerShape(12.dp))
                )
                Text("Bannerism Vibecoding backdrop", color = NeonPink, fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
                Text(
                    "The BVC neon logo sits behind every screen at low opacity, so content stays readable while the console keeps its identity.",
                    color = TextMuted, fontSize = 10.sp, lineHeight = 14.sp
                )
            }
        }

        item { Spacer(Modifier.height(14.dp)) }
    }
}

@Composable
private fun rememberNavItems(): List<NavItem> = listOf(
    NavItem("Home", Icons.Filled.Home),
    NavItem("Apps", Icons.Filled.List),
    NavItem("Profiles", Icons.Filled.Person),
    NavItem("Monitor", Icons.Filled.Star),
    NavItem("Help", Icons.Filled.Info)
)

/** The 4-variant picker with live previews. */
@Composable
fun GlassyNavTabScreen(
    variant: GlassyNavVariant,
    mode: ThemeMode,
    reduceMotion: Boolean,
    onPick: (GlassyNavVariant) -> Unit,
    onBack: () -> Unit
) {
    val previewItems = rememberNavItems()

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
                GradientTitle("GLASSY NAVTAB", fontSize = 20.sp)
            }
            GradientRule()
            Text("Live previews — tap a card to apply instantly.", color = TextMuted, fontSize = 11.sp)
        }
        items(GlassyNavVariant.entries.toList(), key = { it.id }) { v ->
            val selected = v == variant
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(16.dp))
                    .background(Color.Transparent)
                    .border(
                        1.dp,
                        if (selected) NeonCyan else TextMuted.copy(alpha = 0.35f),
                        RoundedCornerShape(16.dp)
                    )
                    .clickable { onPick(v) }
                    .padding(12.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween) {
                    Text(v.title, color = if (selected) NeonCyan else TextPrimary, fontWeight = FontWeight.SemiBold, fontSize = 15.sp)
                    if (selected) Icon(Icons.Filled.Check, null, tint = NeonGreen)
                }
                Text(v.blurb, color = TextMuted, fontSize = 12.sp)
                Box(Modifier.fillMaxWidth().height(88.dp), contentAlignment = Alignment.Center) {
                    GlassyNavBar(
                        items = previewItems,
                        currentIndex = when (v) {
                            GlassyNavVariant.NEON_WAVE -> 0
                            GlassyNavVariant.SPOTLIGHT -> 2
                            GlassyNavVariant.BUBBLE_NOTCH -> 1
                            GlassyNavVariant.FROSTED_LIGHT -> 3
                        },
                        variant = v,
                        mode = mode,
                        reduceMotion = reduceMotion,
                        onSelect = {}
                    )
                }
            }
        }
        item { Spacer(Modifier.height(14.dp)) }
    }
}