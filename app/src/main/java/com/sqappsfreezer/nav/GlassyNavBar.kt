package com.sqappsfreezer.nav

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.snap
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.List
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.Star
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Fill
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlin.math.PI
import kotlin.math.cos
import com.sqappsfreezer.theme.GlassRecipe
import com.sqappsfreezer.theme.GlassyNavVariant
import com.sqappsfreezer.theme.ThemeMode

val NeonGreenAccent = Color(0xFF39FF14)

data class NavItem(val label: String, val icon: ImageVector)

/** Bouncy slide used by the indicator + light beam. */
private fun <T> slideSpring() = spring<T>(
    dampingRatio = 0.58f,
    stiffness = Spring.StiffnessMediumLow
)

/**
 * Stateless glassy bottom navigation bar with smooth motion.
 * Pure chrome — it only reports taps via [onSelect]; nav state stays in MainActivity.
 */
@Composable
fun GlassyNavBar(
    items: List<NavItem>,
    currentIndex: Int,
    variant: GlassyNavVariant,
    mode: ThemeMode,
    reduceMotion: Boolean,
    onSelect: (Int) -> Unit,
    modifier: Modifier = Modifier
) {
    val barHeight = GlassRecipe.barHeight(variant)
    val shape = GlassRecipe.barShape(variant)

    // Animated fractional position -> drives ALL sliding motion (indicator + beam).
    val posAnim = remember { Animatable(currentIndex.toFloat()) }
    LaunchedEffect(currentIndex, reduceMotion) {
        if (reduceMotion) posAnim.snapTo(currentIndex.toFloat())
        else posAnim.animateTo(currentIndex.toFloat(), slideSpring())
    }
    val pos = posAnim.value

    BoxWithConstraints(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 12.dp, vertical = 8.dp)
    ) {
        // Neon Wave keeps an inner safe margin so Home/Help never touch the pill edge.
        // (No bottom strip: the tall bell encloses the active icon, like the reference.)
        val neon = variant == GlassyNavVariant.NEON_WAVE
        val hPad: Dp = if (neon) 12.dp else 0.dp
        val bottomInset: Dp = 0.dp
        val innerW: Dp = maxWidth - hPad * 2
        val slotW: Dp = innerW / items.size
        val centerX: Dp = hPad + slotW * (pos + 0.5f)
        val cxPx = with(LocalDensity.current) { centerX.toPx() }
        val slotPx = with(LocalDensity.current) { slotW.toPx() }

        Box(Modifier.fillMaxWidth().height(barHeight)) {
            // ---- Frosted glass container ----
            Box(
                Modifier.fillMaxSize().then(
                    if (variant == GlassyNavVariant.FROSTED_LIGHT) {
                        GlassRecipe.lightGlass(shape)
                    } else {
                        GlassRecipe.darkGlass(
                            shape = shape,
                            tint = if (mode == ThemeMode.CLASSIC) Color(0xFF11131C) else Color(0xFF0E0E14)
                        )
                    }
                )
            )

            // ---- Soft gloss sweep across the glass (premium sheen) ----
            ShineSweep(reduceMotion)

            // ---- Sliding light beam (subtle sheen following the active tab) ----
            LightBeam(cxPx, slotPx, variant)

            // ---- Per-variant active indicator ----
            when (variant) {
                GlassyNavVariant.NEON_WAVE -> NeonWaveIndicator(centerX, slotW, mode, reduceMotion)
                GlassyNavVariant.SPOTLIGHT -> SpotlightIndicator(centerX, slotW, mode, reduceMotion)
                GlassyNavVariant.BUBBLE_NOTCH -> BubbleNotchIndicator(centerX, slotW, mode, reduceMotion)
                GlassyNavVariant.FROSTED_LIGHT -> DotIndicator(centerX, slotW, reduceMotion)
            }

            // ---- Slots (inset to match the neon safe margin + wave strip) ----
            Row(
                Modifier
                    .fillMaxSize()
                    .padding(horizontal = hPad)
                    .padding(bottom = bottomInset)
            ) {
                items.forEachIndexed { i, item ->
                    NavSlot(
                        item = item,
                        active = i == currentIndex,
                        variant = variant,
                        mode = mode,
                        reduceMotion = reduceMotion,
                        modifier = Modifier.weight(1f).fillMaxHeight(),
                        onClick = { onSelect(i) }
                    )
                }
            }
        }
    }
}

@Composable
private fun NavSlot(
    item: NavItem,
    active: Boolean,
    variant: GlassyNavVariant,
    mode: ThemeMode,
    reduceMotion: Boolean,
    modifier: Modifier,
    onClick: () -> Unit
) {
    val light = variant == GlassyNavVariant.FROSTED_LIGHT
    val activeColor = when {
        light -> Color(0xFF15151A)
        // Neon Wave: the bell/line is the indicator, so the active icon stays bright white (like the reference).
        variant == GlassyNavVariant.NEON_WAVE -> Color(0xFFFFFFFF)
        mode == ThemeMode.CLASSIC -> Color(0xFF00F0FF)
        else -> NeonGreenAccent
    }
    val inactiveColor = if (light) Color(0xFF15151A).copy(alpha = 0.55f) else Color.White.copy(alpha = 0.60f)

    // Smooth colour crossfade (never a hard swap).
    val tint by animateColorAsState(
        targetValue = if (active) activeColor else inactiveColor,
        animationSpec = tween(if (reduceMotion) 0 else 240, easing = FastOutSlowInEasing),
        label = "tint"
    )
    val iconScale by animateFloatAsState(
        targetValue = if (active) 1.14f else 1f,
        animationSpec = if (reduceMotion) snap() else spring(dampingRatio = 0.5f, stiffness = Spring.StiffnessMedium),
        label = "iconScale"
    )

    // Press feedback.
    val interaction = remember { MutableInteractionSource() }
    val pressed by interaction.collectIsPressedAsState()
    val pressScale by animateFloatAsState(
        targetValue = if (pressed) 0.88f else 1f,
        animationSpec = if (reduceMotion) snap() else spring(dampingRatio = 0.45f, stiffness = Spring.StiffnessHigh),
        label = "pressScale"
    )
    val scale = iconScale * pressScale

    Column(
        modifier = modifier
            .clickable(
                interactionSource = interaction,
                indication = null,
                role = Role.Tab,
                onClick = onClick
            )
            .padding(vertical = 8.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        Icon(
            imageVector = item.icon,
            contentDescription = item.label,
            tint = tint,
            modifier = Modifier.size(20.dp).graphicsLayer {
                scaleX = scale
                scaleY = scale
            }
        )
        Text(
            text = item.label,
            color = tint,
            fontSize = 10.sp,
            fontWeight = if (active) FontWeight.Bold else FontWeight.Medium,
            maxLines = 1,
            softWrap = false,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.padding(top = 2.dp).graphicsLayer {
                val t = (scale - 0.88f).coerceIn(0f, 1f)
                alpha = 0.7f + 0.3f * t
            }
        )
    }
}

/* ---------------- Overlays & indicators ---------------- */

/** Soft animated gloss band sweeping across the glass pill (premium sheen). */
@Composable
private fun ShineSweep(reduceMotion: Boolean) {
    if (reduceMotion) return
    val t = rememberInfiniteTransition(label = "shine")
    val p by t.animateFloat(
        initialValue = -0.4f, targetValue = 1.4f,
        animationSpec = infiniteRepeatable(tween(3400, easing = FastOutSlowInEasing), RepeatMode.Restart),
        label = "shineP"
    )
    Canvas(Modifier.fillMaxSize()) {
        val bandW = size.width * 0.26f
        val x = size.width * p
        drawRect(
            brush = Brush.linearGradient(
                colors = listOf(Color.Transparent, Color.White.copy(alpha = 0.055f), Color.Transparent),
                start = androidx.compose.ui.geometry.Offset(x - bandW, 0f),
                end = androidx.compose.ui.geometry.Offset(x + bandW, size.height)
            ),
            topLeft = androidx.compose.ui.geometry.Offset(x - bandW, 0f),
            size = androidx.compose.ui.geometry.Size(bandW * 2f, size.height)
        )
    }
}

@Composable
private fun LightBeam(cxPx: Float, slotPx: Float, variant: GlassyNavVariant) {
    val beamColor = Color.White
    val alpha = if (variant == GlassyNavVariant.FROSTED_LIGHT) 0.35f else 0.07f
    Canvas(Modifier.fillMaxSize()) {
        val bandW = slotPx * 0.92f
        val left = cxPx - bandW / 2f
        drawRect(
            brush = Brush.horizontalGradient(
                colors = listOf(Color.Transparent, beamColor.copy(alpha = alpha), Color.Transparent),
                startX = left,
                endX = left + bandW
            ),
            topLeft = androidx.compose.ui.geometry.Offset(left, 0f),
            size = androidx.compose.ui.geometry.Size(bandW, size.height)
        )
    }
}

/**
 * "Neon Wave": one continuous glowing baseline near the bottom of the dark glass bar,
 * with a smooth arch/bundok that rises under the active tab. The arch slides (spring)
 * with the tab change because [x] already comes from the animated position in GlassyNavBar.
 * Geometry is clamped inside [0, width] so the hump never clips at the left/right ends.
 */
@Composable
private fun NeonWaveIndicator(x: Dp, slotW: Dp, mode: ThemeMode, reduceMotion: Boolean) {
    val density = LocalDensity.current
    val w = with(density) { slotW.toPx() }

    // Neon Wave identity: cyan -> mint/aqua glow (independent of theme mode).
    val cyan = Color(0xFF21D0FF)
    val aqua = Color(0xFF5CEBC8)
    val core = Color(0xFFE8FFFB)

    // Bounded x so the arch stays centred under any tab without edge clipping.
    val xcRaw = with(density) { x.toPx() }

    // Gentle glow breathing (skipped when motion is reduced).
    val glow = if (reduceMotion) 0.85f else {
        val t = rememberInfiniteTransition(label = "neonGlow")
        val a by t.animateFloat(
            initialValue = 0.75f, targetValue = 1f,
            animationSpec = infiniteRepeatable(tween(1400, easing = FastOutSlowInEasing), RepeatMode.Reverse),
            label = "glow"
        )
        a
    }

    Canvas(Modifier.fillMaxSize()) {
        // Baseline hugs the bottom of the pill; the bell rises to near the top edge.
        val baselineY = size.height - 6.dp.toPx()
        val topY = size.height * 0.17f
        val rise = baselineY - topY
        // Wide bell (a bit over one slot) for a gentle S-flare at the feet like the reference.
        val archHalf = w * 0.58f
        val guard = 7.dp.toPx()
        val xc = xcRaw.coerceIn(guard + archHalf, size.width - guard - archHalf)
        val left = xc - archHalf
        val right = xc + archHalf

        // Single continuous glowing line: flat baseline -> smooth bell -> flat baseline.
        // Raised-cosine bell = zero slope at the feet AND at the top, giving the smooth
        // S-flare shoulders + rounded crest seen in the reference (no pointy peak).
        val steps = 96
        val line = Path().apply {
            moveTo(0f, baselineY)
            lineTo(left, baselineY)
            for (i in 0..steps) {
                val u = -1f + 2f * i / steps
                val base = 0.5f * (1f + cos(PI * u).toFloat())
                lineTo(xc + archHalf * u, baselineY - rise * base)
            }
            lineTo(size.width, baselineY)
        }

        // Soft aura inside the bell (subtle bloom, brighter at the crest).
        val auraR = archHalf * 1.25f
        drawCircle(
            brush = Brush.radialGradient(
                colors = listOf(aqua.copy(alpha = 0.15f * glow), Color.Transparent),
                center = androidx.compose.ui.geometry.Offset(xc, (topY + baselineY) / 2f),
                radius = auraR
            ),
            radius = auraR,
            center = androidx.compose.ui.geometry.Offset(xc, (topY + baselineY) / 2f)
        )

        // Multi-layer neon: wide soft glow -> cyan -> mint -> crisp bright core.
        drawPath(line, color = cyan.copy(alpha = 0.07f * glow), style = Stroke(width = 14.dp.toPx(), cap = StrokeCap.Round))
        drawPath(line, color = cyan.copy(alpha = 0.14f * glow), style = Stroke(width = 8.dp.toPx(), cap = StrokeCap.Round))
        drawPath(line, color = aqua.copy(alpha = 0.38f * glow), style = Stroke(width = 4.dp.toPx(), cap = StrokeCap.Round))
        drawPath(line, color = core.copy(alpha = 1f), style = Stroke(width = 1.6.dp.toPx(), cap = StrokeCap.Round))
    }
}

@Composable
private fun SpotlightIndicator(x: Dp, slotW: Dp, mode: ThemeMode, reduceMotion: Boolean) {
    val density = LocalDensity.current
    val xc = with(density) { x.toPx() }
    val hue = if (mode == ThemeMode.CLASSIC) Color(0xFF00F0FF) else NeonGreenAccent

    val alpha = if (reduceMotion) 0.95f else {
        val t = rememberInfiniteTransition(label = "spot")
        val a by t.animateFloat(
            initialValue = 0.72f, targetValue = 1f,
            animationSpec = infiniteRepeatable(tween(950, easing = FastOutSlowInEasing), RepeatMode.Reverse),
            label = "a"
        )
        a
    }

    Canvas(Modifier.fillMaxSize()) {
        val radius = size.height * 0.98f
        drawCircle(
            brush = Brush.radialGradient(
                colors = listOf(hue.copy(alpha = 0.55f * alpha), Color.Transparent),
                center = androidx.compose.ui.geometry.Offset(xc, size.height),
                radius = radius
            ),
            radius = radius,
            center = androidx.compose.ui.geometry.Offset(xc, size.height)
        )
    }
}

@Composable
private fun BubbleNotchIndicator(x: Dp, slotW: Dp, mode: ThemeMode, reduceMotion: Boolean) {
    val density = LocalDensity.current
    val xc = with(density) { x.toPx() }
    val hue = if (mode == ThemeMode.CLASSIC) Color(0xFF00F0FF) else NeonGreenAccent

    val rise by animateFloatAsState(
        targetValue = 1f,
        animationSpec = if (reduceMotion) snap() else spring(dampingRatio = 0.5f, stiffness = Spring.StiffnessMediumLow),
        label = "rise"
    )

    Canvas(Modifier.fillMaxSize()) {
        val r = size.height * 0.52f
        val cy = -10.dp.toPx() * rise + r * 0.15f
        // soft shadow
        drawCircle(color = Color.Black.copy(alpha = 0.35f), radius = r + 2f, center = androidx.compose.ui.geometry.Offset(xc, cy + 3f))
        // bubble
        drawCircle(
            brush = Brush.verticalGradient(
                colors = listOf(Color(0xFF26263A), Color(0xFF12121A)),
                startY = cy - r, endY = cy + r
            ),
            radius = r, center = androidx.compose.ui.geometry.Offset(xc, cy)
        )
        drawCircle(color = hue.copy(alpha = 0.9f), radius = r, center = androidx.compose.ui.geometry.Offset(xc, cy), style = Stroke(width = 1.7.dp.toPx()))
    }
}

@Composable
private fun DotIndicator(x: Dp, slotW: Dp, reduceMotion: Boolean) {
    val density = LocalDensity.current
    val xc = with(density) { x.toPx() }
    val pop by animateFloatAsState(
        targetValue = 1f,
        animationSpec = if (reduceMotion) snap() else spring(dampingRatio = 0.42f, stiffness = Spring.StiffnessMedium),
        label = "dot"
    )
    Canvas(Modifier.fillMaxSize()) {
        drawCircle(
            color = Color(0xFF15151A),
            radius = 3.dp.toPx() * pop,
            center = androidx.compose.ui.geometry.Offset(xc, size.height - 6.dp.toPx())
        )
    }
}
