package com.sqappsfreezer.ui

import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

/**
 * Compact single-line text field with a circular "×" clear button.
 * Much shorter than OutlinedTextField so it doesn't waste screen space.
 */
@Composable
fun CompactTextField(
    value: String,
    onValueChange: (String) -> Unit,
    placeholder: String,
    modifier: Modifier = Modifier,
    heightDp: Dp = 40.dp,
    fontSize: Int = 13,
    showClear: Boolean = true
) {
    Row(
        modifier = modifier
            .fillMaxWidth()
            .height(heightDp)
            .clip(RoundedCornerShape(10.dp))
            .background(Color.Transparent)
            .border(1.dp, TextMuted.copy(alpha = 0.4f), RoundedCornerShape(10.dp))
            .padding(horizontal = 10.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(Modifier.weight(1f)) {
            if (value.isEmpty()) Text(placeholder, color = TextMuted, fontSize = fontSize.sp)
            BasicTextField(
                value = value,
                onValueChange = onValueChange,
                singleLine = true,
                textStyle = TextStyle(color = TextPrimary, fontSize = fontSize.sp),
                cursorBrush = SolidColor(NeonCyan),
                modifier = Modifier.fillMaxWidth()
            )
        }
        if (showClear && value.isNotEmpty()) {
            Box(
                modifier = Modifier
                    .size(18.dp)
                    .clip(CircleShape)
                    .background(TextMuted.copy(alpha = 0.35f))
                    .clickable { onValueChange("") },
                contentAlignment = Alignment.Center
            ) { Text("×", color = DeepSpace, fontSize = 13.sp) }
        }
    }
}

/**
 * Premium header text with an infinite looping colour wave that travels from the
 * edges to the middle (mirrored gradient sweep). Used by About / Help headers.
 */
@Composable
fun GradientTitle(
    text: String,
    modifier: Modifier = Modifier,
    fontSize: TextUnit = 22.sp,
    fontWeight: FontWeight = FontWeight.Bold,
    colors: List<Color> = listOf(NeonCyan, NeonAqua, Color.White, NeonPink, NeonCyan),
    periodMs: Int = 2600
) {
    var widthPx by remember { mutableIntStateOf(1) }
    val t = rememberInfiniteTransition(label = "gradHeader")
    val p by t.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(tween(periodMs, easing = LinearEasing), RepeatMode.Restart),
        label = "gradPhase"
    )
    val w = widthPx.toFloat().coerceAtLeast(1f)
    // Sweep runs from fully left to fully right; the symmetric palette means the
    // bright band appears to converge into the middle on every pass.
    val startX = -w + (3f * w) * p
    Text(
        text = text,
        modifier = modifier.onSizeChanged { widthPx = it.width },
        maxLines = 1,
        style = TextStyle(
            fontSize = fontSize,
            fontWeight = fontWeight,
            brush = Brush.linearGradient(
                colors = colors,
                start = Offset(startX, 0f),
                end = Offset(startX + w, 0f)
            )
        )
    )
}

/** Thin animated accent line used under About / Help headers. */
@Composable
fun GradientRule(modifier: Modifier = Modifier) {
    val t = rememberInfiniteTransition(label = "gradRule")
    val p by t.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(tween(2200, easing = LinearEasing), RepeatMode.Restart),
        label = "rulePhase"
    )
    Box(
        modifier
            .fillMaxWidth()
            .height(2.dp)
            .clip(RoundedCornerShape(2.dp))
            .background(
                Brush.linearGradient(
                    colors = listOf(
                        Color.Transparent,
                        NeonCyan.copy(alpha = 0.15f),
                        NeonCyan,
                        NeonPink,
                        NeonAqua.copy(alpha = 0.15f),
                        Color.Transparent
                    ),
                    start = Offset(1400f * p - 700f, 0f),
                    end = Offset(1400f * p + 700f, 0f)
                )
            )
    )
}