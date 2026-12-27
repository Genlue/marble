package com.shouji.notes.ui.components

import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.lerp
import com.shouji.notes.ui.theme.ShoujiTheme
import kotlin.math.max
import kotlin.random.Random

/**
 * Warm paper canvas washed with slow, low-saturation colour fields. These
 * underlying lights are what the floating GlassUI chrome refracts and blurs.
 */
@Composable
fun AmbientBackground(
    modifier: Modifier = Modifier,
    accent: Color? = null,
    saturate: Boolean = true,
) {
    val colors = ShoujiTheme.colors
    val transition = rememberInfiniteTransition(label = "ambientDrift")
    val drift by transition.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 22000, easing = LinearEasing),
            repeatMode = RepeatMode.Reverse,
        ),
        label = "drift",
    )
    val grainOffsets = androidx.compose.runtime.remember {
        val rnd = Random(20261227)
        List(120) { Triple(rnd.nextFloat(), rnd.nextFloat(), 0.5f + rnd.nextFloat() * 0.9f) }
    }
    Canvas(modifier.fillMaxSize()) {
        drawRect(
            brush = Brush.verticalGradient(
                0f to colors.canvas,
                0.56f to lerp(colors.canvas, colors.canvasAlt, 0.45f),
                1f to colors.canvasAlt,
            ),
        )
        val w = size.width
        val h = size.height
        val short = minOf(w, h)
        val big = max(w, h)
        val a = if (colors.isDark) 0.32f else 0.72f
        val primary = accent ?: colors.apricot
        val d = (drift - 0.5f) * 2f

        orb(
            center = Offset(w * 0.02f + d * 12f, h * 0.045f - d * 7f),
            radius = big * 0.52f,
            colors = listOf(
                lerp(primary, colors.apricot, 0.45f).copy(alpha = a * 0.76f),
                lerp(primary, colors.apricot, 0.45f).copy(alpha = a * 0.25f),
                Color.Transparent,
            ),
        )
        orb(
            center = Offset(w * 1.02f - d * 10f, h * 0.12f + d * 8f),
            radius = big * 0.43f,
            colors = listOf(
                colors.sky.copy(alpha = a * 0.60f),
                colors.sky.copy(alpha = a * 0.18f),
                Color.Transparent,
            ),
        )
        orb(
            center = Offset(w * 0.84f + d * 15f, h * 0.47f),
            radius = short * 0.68f,
            colors = listOf(
                colors.lilac.copy(alpha = a * 0.42f),
                colors.lilac.copy(alpha = a * 0.12f),
                Color.Transparent,
            ),
        )
        if (accent != null) {
            orb(
                center = Offset(w * 0.14f, h * 0.70f - d * 18f),
                radius = big * 0.55f,
                colors = listOf(
                    accent.copy(alpha = a * 0.34f),
                    accent.copy(alpha = a * 0.10f),
                    Color.Transparent,
                ),
            )
        } else {
            orb(
                center = Offset(w * 0.10f - d * 14f, h * 0.92f),
                radius = big * 0.55f,
                colors = listOf(
                    colors.sage.copy(alpha = a * 0.34f),
                    colors.sage.copy(alpha = a * 0.10f),
                    Color.Transparent,
                ),
            )
            orb(
                center = Offset(w * 0.82f, h * 0.97f + d * 8f),
                radius = big * 0.44f,
                colors = listOf(
                    colors.apricot.copy(alpha = a * 0.32f),
                    colors.apricot.copy(alpha = a * 0.08f),
                    Color.Transparent,
                ),
            )
        }
        // A soft top-edge light veil gives the glass bar a bright horizon.
        drawRect(
            brush = Brush.verticalGradient(
                0f to Color.White.copy(alpha = if (colors.isDark) 0.025f else 0.18f),
                0.24f to Color.Transparent,
            ),
        )
        // Paper grain: quiet, deterministic pin-pricks instead of heavy noise.
        val grainColor = if (colors.isDark) Color.White else colors.ink
        for ((fx, fy, fr) in grainOffsets) {
            drawCircle(
                color = grainColor.copy(alpha = if (colors.isDark) 0.028f else 0.022f),
                radius = fr * density,
                center = Offset(fx * w, fy * h),
            )
        }
    }
}

private fun DrawScope.orb(center: Offset, radius: Float, colors: List<Color>) {
    drawCircle(
        brush = Brush.radialGradient(
            colors = colors,
            center = center,
            radius = radius,
        ),
        radius = radius,
        center = center,
    )
}
