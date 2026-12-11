package com.sqappsfreezer.ui

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

/** Live device RAM snapshot + short history (used-%). */
data class RamStats(
    val totalB: Long = 0L,
    val availB: Long = 0L,
    val usedB: Long = 0L,
    val cachedB: Long = 0L,
    val freeB: Long = 0L,
    val swapTotalB: Long = 0L,
    val swapUsedB: Long = 0L,
    val percent: Float = 0f,
    val lowMemory: Boolean = false,
    val history: List<Float> = emptyList()
)

private fun gib(bytes: Long): String = "%.2f".format(bytes / 1073741824.0) // GiB

@Composable
fun RamHud(
    ram: RamStats,
    reduceMotion: Boolean,
    compact: Boolean = false,
    onTap: () -> Unit = {},
    modifier: Modifier = Modifier
) {
    val critical = ram.lowMemory || ram.percent > 85f
    val elevated = ram.percent > 70f
    val accentTarget = when {
        critical -> NeonRed
        elevated -> NeonGold
        else -> NeonCyan
    }
    val accent by animateColorAsState(accentTarget, tween(500), label = "ramAccent")

    val card = modifier
        .fillMaxWidth()
        .clip(RoundedCornerShape(if (compact) 12.dp else 18.dp))
        .background(Color.White.copy(alpha = 0.05f))
        .border(1.dp, Color.White.copy(alpha = 0.12f), RoundedCornerShape(if (compact) 12.dp else 18.dp))
        .clickable { onTap() }

    if (compact) {
        Row(
            modifier = card.padding(horizontal = 10.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            ReactorRing(percent = ram.percent, accent = accent, critical = critical, reduceMotion = reduceMotion, sizeDp = 72.dp, compact = true)
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                    Text("RAM", color = TextMuted, fontSize = 10.sp, letterSpacing = 2.sp)
                    Text("${gib(ram.usedB)} / ${gib(ram.totalB)} GB", color = accent, fontSize = 11.sp, fontWeight = FontWeight.Medium)
                }
                Canvas(Modifier.fillMaxWidth().height(6.dp).clip(RoundedCornerShape(3.dp))) {
                    drawRoundRect(Color(0xFF20202C), cornerRadius = androidx.compose.ui.geometry.CornerRadius(3.dp.toPx()))
                    val frac = (ram.usedB.toFloat() / ram.totalB.coerceAtLeast(1)).coerceIn(0f, 1f)
                    drawRoundRect(
                        brush = Brush.horizontalGradient(listOf(accent.copy(alpha = 0.7f), accent)),
                        size = Size(size.width * frac, size.height),
                        cornerRadius = androidx.compose.ui.geometry.CornerRadius(3.dp.toPx())
                    )
                }
                Text(
                    if (ram.swapTotalB > 0) "Swap ${gib(ram.swapUsedB)} GB • tap for apps" else "Tap for per-app RAM",
                    color = TextMuted, fontSize = 9.sp, maxLines = 1
                )
            }
        }
        return
    }

    Column(modifier = card.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(14.dp)) {
            ReactorRing(percent = ram.percent, accent = accent, critical = critical, reduceMotion = reduceMotion)
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                StatBar("USED", ram.usedB, ram.totalB, NeonCyan)
                StatBar("CACHED", ram.cachedB, ram.totalB, NeonAqua)
                StatBar("FREE", ram.freeB, ram.totalB, TextMuted)
                StatBar(
                    "SWAP",
                    ram.swapUsedB,
                    if (ram.swapTotalB > 0) ram.swapTotalB else 1,
                    if (ram.swapTotalB > 0) NeonGold else TextMuted
                )
                Text(
                    if (ram.swapTotalB > 0) "Total ${gib(ram.totalB)} GB • Avail ${gib(ram.availB)} GB"
                    else "Total ${gib(ram.totalB)} GB • Swap N/A",
                    color = TextMuted, fontSize = 10.sp, maxLines = 1
                )
            }
        }
        Sparkline(history = ram.history, accent = accent, critical = critical, reduceMotion = reduceMotion)
    }
}

@Composable
private fun ReactorRing(
    percent: Float,
    accent: Color,
    critical: Boolean,
    reduceMotion: Boolean,
    sizeDp: Dp = 160.dp,
    compact: Boolean = false
) {
    val sweepAngle = (percent.coerceIn(0f, 100f)) * 3.6f
    val rotateStart by if (reduceMotion) {
        remember { androidx.compose.runtime.mutableFloatStateOf(-90f) }
    } else {
        val t = rememberInfiniteTransition(label = "ramSweep")
        t.animateFloat(
            initialValue = -90f, targetValue = 270f,
            animationSpec = infiniteRepeatable(tween(3000, easing = LinearEasing), RepeatMode.Restart),
            label = "rot"
        )
    }
    val pulse by if (reduceMotion || !critical) {
        remember { androidx.compose.runtime.mutableFloatStateOf(0f) }
    } else {
        val t = rememberInfiniteTransition(label = "ramPulse")
        t.animateFloat(
            initialValue = 0.4f, targetValue = 1f,
            animationSpec = infiniteRepeatable(tween(800, easing = FastOutSlowInEasing), RepeatMode.Reverse),
            label = "pulse"
        )
    }
    val glowMul = 0.25f + 0.6f * pulse
    val sw = if (compact) 6.dp else 12.dp

    Box(Modifier.size(sizeDp), contentAlignment = Alignment.Center) {
        Canvas(Modifier.size(sizeDp)) {
            val swPx = sw.toPx()
            val inset = swPx / 2f + 4.dp.toPx()
            val d = size.minDimension - inset * 2f
            val tl = Offset(inset, inset)
            val sz = Size(d, d)
            drawArc(Color(0xFF1A1A24), -90f, 360f, false, tl, sz, style = Stroke(swPx, cap = StrokeCap.Round))
            drawArc(accent.copy(alpha = 0.08f * glowMul), -90f, sweepAngle, false, tl, sz, style = Stroke(swPx * 1.8f, cap = StrokeCap.Round))
            drawArc(accent.copy(alpha = 0.16f * glowMul), -90f, sweepAngle, false, tl, sz, style = Stroke(swPx * 1.4f, cap = StrokeCap.Round))
            drawArc(
                brush = Brush.sweepGradient(listOf(NeonCyan, NeonAqua, accent)),
                startAngle = -90f, sweepAngle = sweepAngle, useCenter = false,
                topLeft = tl, size = sz, style = Stroke(swPx, cap = StrokeCap.Round)
            )
            drawArc(accent.copy(alpha = 0.45f), rotateStart, 60f, false, tl, sz, style = Stroke(swPx, cap = StrokeCap.Round))
        }
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Text("${percent.toInt()}%", color = accent, fontSize = if (compact) 15.sp else 40.sp, fontWeight = FontWeight.Bold)
            if (!compact) Text("RAM USED", color = TextMuted, fontSize = 10.sp, letterSpacing = 2.sp)
        }
    }
}

@Composable
private fun StatBar(label: String, usedB: Long, totalB: Long, color: Color) {
    val frac = if (totalB > 0) (usedB.toFloat() / totalB).coerceIn(0f, 1f) else 0f
    Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
            Text(label, color = TextMuted, fontSize = 9.sp, letterSpacing = 1.sp)
            Text("${gib(usedB)} GB", color = color, fontSize = 10.sp, fontWeight = FontWeight.Medium)
        }
        Canvas(
            Modifier.fillMaxWidth().height(8.dp).clip(RoundedCornerShape(4.dp))
        ) {
            drawRoundRect(Color(0xFF20202C), cornerRadius = androidx.compose.ui.geometry.CornerRadius(4.dp.toPx()))
            if (frac > 0f) {
                drawRoundRect(
                    brush = Brush.horizontalGradient(listOf(color.copy(alpha = 0.7f), color)),
                    size = Size(size.width * frac, size.height),
                    cornerRadius = androidx.compose.ui.geometry.CornerRadius(4.dp.toPx())
                )
            }
        }
    }
}

@Composable
private fun Sparkline(history: List<Float>, accent: Color, critical: Boolean, reduceMotion: Boolean) {
    val endPulse by if (reduceMotion || !critical) {
        remember { androidx.compose.runtime.mutableFloatStateOf(1f) }
    } else {
        val t = rememberInfiniteTransition(label = "sparkPulse")
        t.animateFloat(
            initialValue = 0.6f, targetValue = 1f,
            animationSpec = infiniteRepeatable(tween(700, easing = FastOutSlowInEasing), RepeatMode.Reverse),
            label = "sp"
        )
    }
    Canvas(
        Modifier.fillMaxWidth().height(54.dp).clip(RoundedCornerShape(10.dp)).background(Color(0xFF101018))
    ) {
        if (history.size < 2) return@Canvas
        val maxV = 100f
        val stepX = size.width / (history.size - 1).coerceAtLeast(1)
        val path = Path()
        history.forEachIndexed { i, v ->
            val x = i * stepX
            val y = size.height - (v.coerceIn(0f, maxV) / maxV) * size.height
            if (i == 0) path.moveTo(x, y) else path.lineTo(x, y)
        }
        val fill = Path().apply {
            addPath(path)
            lineTo(size.width, size.height)
            lineTo(0f, size.height)
            close()
        }
        drawPath(fill, Brush.verticalGradient(listOf(accent.copy(alpha = 0.22f), Color.Transparent)))
        drawPath(path, accent.copy(alpha = 0.35f), style = Stroke(4.dp.toPx(), cap = StrokeCap.Round))
        drawPath(path, accent, style = Stroke(1.6.dp.toPx(), cap = StrokeCap.Round))
        val lastY = size.height - (history.last().coerceIn(0f, maxV) / maxV) * size.height
        drawCircle(accent, radius = 3.dp.toPx() * endPulse, center = Offset(size.width - 2.dp.toPx(), lastY))
    }
}