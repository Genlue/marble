package com.shouji.notes.ui.components

import android.graphics.BlendMode
import android.graphics.RenderEffect
import android.graphics.RuntimeShader
import android.graphics.Shader
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.statusBars
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.RenderEffect as ComposeRenderEffect
import androidx.compose.ui.graphics.asComposeRenderEffect
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.layer.drawLayer
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.shouji.notes.ui.theme.ShoujiTheme
import top.yukonga.miuix.kmp.blur.LayerBackdrop

/**
 * GlassUI's Android top "pyramid blur" from LiquidTopBlur.android.kt.
 *
 * Five Gaussian levels [32, 18, 8, 2, 0] dp are weighted by a smoothstep tent partition
 * of unity and combined with BlendMode.PLUS, so the top is softly frosted while the
 * lower edge returns to pixel-crisp content. We draw the already-captured page layer
 * through that chain and lay a faint paper-tinted scrim above it.
 *
 * The effect lives above the captured content layer and below the floating chrome,
 * so scrolling notes pass through the pyramid veil rather than merely sitting behind
 * a transparent button.
 */
@Composable
fun PyramidTopVeil(
    backdrop: LayerBackdrop,
    height: Dp,
    modifier: Modifier = Modifier,
) {
    val colors = ShoujiTheme.colors
    val density = LocalDensity.current.density
    val heightPx = with(LocalDensity.current) { height.toPx() }.coerceAtLeast(1f)
    val effect = rememberTopPyramidBlurEffect(heightPx, density)
    val scrim = remember(colors.isDark) {
        if (colors.isDark) {
            Brush.verticalGradient(
                0f to Color(0xFF171615).copy(alpha = 0.40f),
                0.42f to Color(0xFF171615).copy(alpha = 0.24f),
                0.78f to Color(0xFF171615).copy(alpha = 0.07f),
                1f to Color.Transparent,
            )
        } else {
            Brush.verticalGradient(
                0f to Color(0xFFFFFCF7).copy(alpha = 0.36f),
                0.42f to Color(0xFFFFFCF7).copy(alpha = 0.22f),
                0.78f to Color(0xFFFFFCF7).copy(alpha = 0.06f),
                1f to Color.Transparent,
            )
        }
    }
    Box(modifier.fillMaxWidth().height(height)) {
        Box(
            Modifier
                .fillMaxSize()
                .graphicsLayer {
                    renderEffect = effect
                    clip = true
                }
                .drawBehind {
                    // The captured page layer shares this root's top-left origin.
                    drawLayer(backdrop.graphicsLayer)
                },
        )
        Box(Modifier.fillMaxSize().background(scrim))
    }
}

private const val LEVEL_MASK = """
uniform shader content;
uniform float veilHeight;
uniform float level;
half4 main(float2 coord) {
    float t = clamp(coord.y / max(veilHeight, 1.0), 0.0, 1.0);
    float position = smoothstep(0.0, 1.0, t) * 4.0;
    float weight = max(1.0 - abs(position - level), 0.0);
    return content.eval(coord) * half(weight);
}
"""

/** Top veil height for screens with a single floating chrome row (content starts at status + 84dp). */
val TopVeilSingleRowHeight: Dp
    @Composable get() = with(LocalDensity.current) {
        WindowInsets.statusBars.getTop(this).toDp() + 86.dp
    }

/** Top veil height for Home's single chrome row and the breathing gap above the hero. */
val TopVeilHomeHeight: Dp
    @Composable get() = with(LocalDensity.current) {
        WindowInsets.statusBars.getTop(this).toDp() + 74.dp
    }

@Composable
private fun rememberTopPyramidBlurEffect(veilHeightPx: Float, density: Float): ComposeRenderEffect? =
    remember(veilHeightPx, density) { buildTopPyramidEffect(veilHeightPx, density) }

private fun buildTopPyramidEffect(veilHeightPx: Float, density: Float): ComposeRenderEffect? {
    return runCatching {
        val radii = floatArrayOf(32f, 18f, 8f, 2f, 0f)
        var accumulated: RenderEffect? = null
        radii.forEachIndexed { index, radiusDp ->
            val mask = RuntimeShader(LEVEL_MASK)
            mask.setFloatUniform("veilHeight", veilHeightPx)
            mask.setFloatUniform("level", index.toFloat())
            val masking = RenderEffect.createRuntimeShaderEffect(mask, "content")
            val levelEffect = if (radiusDp == 0f) {
                masking
            } else {
                val radiusPx = radiusDp * density
                RenderEffect.createChainEffect(
                    masking,
                    RenderEffect.createBlurEffect(radiusPx, radiusPx, Shader.TileMode.MIRROR),
                )
            }
            accumulated = accumulated?.let { previous ->
                RenderEffect.createBlendModeEffect(previous, levelEffect, BlendMode.PLUS)
            } ?: levelEffect
        }
        accumulated?.asComposeRenderEffect()
    }.getOrNull()
}
