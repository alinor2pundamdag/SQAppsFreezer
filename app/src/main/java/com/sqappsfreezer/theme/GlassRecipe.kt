package com.sqappsfreezer.theme

import android.os.Build
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

/**
 * Frosted-glass surface recipe.
 *
 * `Modifier.blur` / RenderEffect is Android 12 (API 31) only (verified in Android docs),
 * and Compose cannot sample the backdrop, so "glass" = layered translucent fills +
 * top sheen + hairline light border + soft drop shadow. This reads as frosted glass
 * over any background and works on every supported Android version.
 */
object GlassRecipe {

    val supported: Boolean get() = Build.VERSION.SDK_INT >= Build.VERSION_CODES.S

    /** Dark frosted glass used by V1/V2/V3. */
    fun darkGlass(
        shape: Shape = RoundedCornerShape(32.dp),
        reduced: Boolean = false,
        tint: Color = Color(0xFF0E0E14)
    ): Modifier = Modifier
        .shadow(elevation = 14.dp, shape = shape, ambientColor = Color.Black.copy(alpha = 0.5f), spotColor = Color.Black.copy(alpha = 0.5f))
        .clip(shape)
        .background(
            Brush.verticalGradient(
                0.0f to Color.White.copy(alpha = if (reduced) 0.05f else 0.10f),  // top sheen
                0.18f to tint.copy(alpha = if (reduced) 0.86f else 0.66f),
                1.0f to tint.copy(alpha = if (reduced) 0.92f else 0.80f)
            )
        )
        .border(1.dp, Color.White.copy(alpha = if (reduced) 0.12f else 0.18f), shape)

    /** Light/cream frosted glass used by V4 Frosted Light. */
    fun lightGlass(shape: Shape = RoundedCornerShape(30.dp)): Modifier = Modifier
        .shadow(elevation = 14.dp, shape = shape, ambientColor = Color(0x33000000), spotColor = Color(0x33000000))
        .clip(shape)
        .background(
            Brush.verticalGradient(
                0.0f to Color.White.copy(alpha = 0.95f),
                0.16f to Color(0xFFF7F3EA).copy(alpha = 0.88f),
                1.0f to Color(0xFFEAE2D2).copy(alpha = 0.86f)
            )
        )
        .border(1.dp, Color.White.copy(alpha = 0.70f), shape)

    /** Reusable glass card for screens. */
    fun card(
        mode: ThemeMode,
        shape: Shape = RoundedCornerShape(16.dp)
    ): Modifier = when (mode) {
        ThemeMode.GLASSY -> Modifier
            .clip(shape)
            .background(
                Brush.verticalGradient(
                    listOf(Color.White.copy(alpha = 0.09f), Color.White.copy(alpha = 0.04f))
                )
            )
            .border(1.dp, Color.White.copy(alpha = 0.14f), shape)
        ThemeMode.CLASSIC -> Modifier
            .clip(shape)
            .background(Color(0xFF1A1A24).copy(alpha = 0.78f))
            .border(1.dp, Color(0xFF00F0FF).copy(alpha = 0.35f), shape)
    }

    fun barHeight(variant: GlassyNavVariant): Dp = when (variant) {
        // Neon Wave reserves a bottom strip for the glowing baseline + arch.
        GlassyNavVariant.NEON_WAVE -> 72.dp
        GlassyNavVariant.SPOTLIGHT -> 62.dp
        GlassyNavVariant.BUBBLE_NOTCH -> 68.dp
        GlassyNavVariant.FROSTED_LIGHT -> 60.dp
    }

    fun barShape(variant: GlassyNavVariant): Shape = RoundedCornerShape(
        when (variant) {
            GlassyNavVariant.NEON_WAVE -> 32.dp
            GlassyNavVariant.SPOTLIGHT -> 31.dp
            GlassyNavVariant.BUBBLE_NOTCH -> 34.dp
            GlassyNavVariant.FROSTED_LIGHT -> 30.dp
        }
    )
}
