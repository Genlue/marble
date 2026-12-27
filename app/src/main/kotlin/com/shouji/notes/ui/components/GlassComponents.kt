package com.shouji.notes.ui.components

import android.graphics.BlurMaskFilter
import android.graphics.Paint
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Outline
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.asAndroidPath
import androidx.compose.ui.graphics.drawscope.drawIntoCanvas
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.Text
import top.yukonga.miuix.kmp.blur.Backdrop
import top.yukonga.miuix.kmp.glass.GlassEffectContainer
import top.yukonga.miuix.kmp.glass.glassEffect
import top.yukonga.miuix.kmp.material.LiquidGlass
import com.shouji.notes.ui.theme.ShoujiTheme
import com.shouji.notes.ui.theme.ShoujiType
import com.shouji.notes.ui.theme.ensureWhiteTextContrast

/**
 * A Liquid Glass surface rendered by GlassUI's `Modifier.glassEffect` — GPU blur,
 * vibrancy, SDF lens refraction and dual-peak specular stroke all come from the
 * vendored GlassUI Android library. Falls back to crisp frosted fill if the
 * device cannot supply a backdrop or runtime shaders.
 */
@Composable
fun GlassSurface(
    backdrop: Backdrop?,
    modifier: Modifier = Modifier,
    shape: Shape = RoundedCornerShape(28.dp),
    tint: Color? = null,
    strong: Boolean = false,
    interactive: Boolean = false,
    onClick: (() -> Unit)? = null,
    onClickLabel: String? = null,
    contentPadding: PaddingValues = PaddingValues(0.dp),
    contentAlignment: Alignment = Alignment.Center,
    content: @Composable BoxScope.() -> Unit,
) {
    val colors = ShoujiTheme.colors
    val baseTint = tint ?: if (strong) colors.glassTintStrong else colors.glassTint
    val interactionSource = remember { MutableInteractionSource() }
    val glass = remember(baseTint, interactive) {
        // Keep GlassUI's blur, vibrancy, SDF refraction and interactive lens, but
        // turn off its additive bloom-stroke pass: on this Android/MuMu pipeline
        // that pass saturates to a pure-white, aliased fringe over photos. A crisp
        // anti-aliased rim below takes its place without any jagged highlight.
        LiquidGlass.Regular.tint(baseTint).stroke(false).let { if (interactive) it.interactive() else it }
    }
    // GlassUI's overlay still ships a 10dp/0.19 clipped dropShadow. We use
    // v1.0's airy 7.5–8dp language instead, painting the shadow outside the
    // glass bounds with a blur mask so it is never cropped top/bottom.
    val shadowColor = remember(baseTint, colors.isDark) {
        when {
            baseTint.alpha > 0.70f -> baseTint.copy(alpha = if (colors.isDark) 0.24f else 0.19f)
            colors.isDark -> Color.Black.copy(alpha = 0.20f)
            else -> Color(0xFF4A382D).copy(alpha = 0.09f)
        }
    }
    val shadowModifier = Modifier.drawWithCache {
        val radiusPx = 8.dp.toPx()
        val offsetYPx = 2.5.dp.toPx()
        val outline = shape.createOutline(size, layoutDirection, this)
        val paint = Paint().apply {
            isAntiAlias = true
            color = shadowColor.toArgb()
            maskFilter = BlurMaskFilter(radiusPx, BlurMaskFilter.Blur.NORMAL)
        }
        onDrawBehind {
            drawIntoCanvas { canvas ->
                val native = canvas.nativeCanvas
                val checkpoint = native.save()
                native.translate(0f, offsetYPx)
                when (outline) {
                    is Outline.Rounded -> {
                        val rr = outline.roundRect
                        native.drawRoundRect(rr.left, rr.top, rr.right, rr.bottom, rr.topLeftCornerRadius.x, rr.topLeftCornerRadius.x, paint)
                    }
                    is Outline.Rectangle -> {
                        val rect = outline.rect
                        native.drawRect(rect.left, rect.top, rect.right, rect.bottom, paint)
                    }
                    is Outline.Generic -> native.drawPath(outline.path.asAndroidPath(), paint)
                }
                native.restoreToCount(checkpoint)
            }
        }
    }
    val surfaceModifier = if (backdrop != null) {
        Modifier.glassEffect(
            glass = glass,
            shape = shape,
            backdrop = backdrop,
            showShadow = false,
            interactionSource = if (interactive || onClick != null) interactionSource else null,
        )
    } else {
        Modifier
            .clip(shape)
            .background(baseTint)
            .border(1.dp, colors.glassStroke, shape)
    }
    val rimColor = when {
        colors.isDark -> Color.White.copy(alpha = 0.15f)
        baseTint.alpha > 0.70f -> Color.White.copy(alpha = 0.24f)
        else -> Color.White.copy(alpha = 0.62f)
    }
    var result = modifier
        .then(shadowModifier)
        .then(surfaceModifier)
        .border(1.dp, rimColor, shape)
    if (onClick != null) {
        result = result.clickable(
            interactionSource = interactionSource,
            indication = null,
            role = Role.Button,
            onClickLabel = onClickLabel,
            onClick = onClick,
        )
    }
    Box(
        modifier = result.padding(contentPadding),
        contentAlignment = contentAlignment,
        content = content,
    )
}

@Composable
fun GlassIconButton(
    icon: ImageVector,
    contentDescription: String,
    onClick: () -> Unit,
    backdrop: Backdrop?,
    modifier: Modifier = Modifier,
    size: Dp = 46.dp,
    iconSize: Dp = 21.dp,
    tint: Color? = null,
    iconTint: Color? = null,
    enabled: Boolean = true,
    strong: Boolean = true,
) {
    val colors = ShoujiTheme.colors
    GlassSurface(
        backdrop = backdrop,
        modifier = modifier.size(size).semantics { this.contentDescription = contentDescription },
        shape = CircleShape,
        tint = tint,
        strong = strong,
        interactive = enabled,
        onClick = if (enabled) onClick else null,
        onClickLabel = contentDescription,
        contentAlignment = Alignment.Center,
    ) {
        androidx.compose.material3.Icon(
            imageVector = icon,
            contentDescription = null,
            tint = (iconTint ?: colors.glassInk).copy(alpha = if (enabled) 1f else 0.38f),
            modifier = Modifier.size(iconSize),
        )
    }
}

@Composable
fun GlassPillButton(
    text: String,
    onClick: () -> Unit,
    backdrop: Backdrop?,
    modifier: Modifier = Modifier,
    icon: ImageVector? = null,
    tint: Color? = null,
    contentColor: Color? = null,
    enabled: Boolean = true,
    height: Dp = 48.dp,
    horizontalPadding: Dp = 20.dp,
    textStyle: TextStyle = ShoujiType.button,
    strong: Boolean = true,
) {
    val colors = ShoujiTheme.colors
    val wantsWhiteLabel = tint != null && (contentColor == null || contentColor == Color.White || contentColor == colors.onAccent)
    val readableTint = if (tint != null && wantsWhiteLabel) tint.ensureWhiteTextContrast() else tint
    val resolvedTint = when {
        !enabled -> if (tint != null) colors.glassTintStrong.copy(alpha = 0.90f) else colors.glassTint.copy(alpha = 0.56f)
        readableTint != null -> readableTint
        else -> colors.glassTintStrong
    }
    val resolvedContent = (contentColor ?: if (tint != null) colors.onAccent else colors.glassInk)
        .let { base -> if (enabled) base else if (tint != null) colors.glassInk.copy(alpha = 0.72f) else base.copy(alpha = 0.62f) }
    GlassSurface(
        backdrop = backdrop,
        // Keep the modifier chain free of outer graphicsLayer wrappers: GlassUI's
        // interactive lens needs to own the layer so its shadow/refraction clip
        // stays shape-accurate (otherwise a rectangular shader halo leaks out).
        modifier = modifier
            .height(height)
            .semantics { contentDescription = text },
        shape = CircleShape,
        tint = resolvedTint,
        strong = strong,
        interactive = enabled,
        onClick = if (enabled) onClick else null,
        onClickLabel = text,
        contentPadding = PaddingValues(horizontal = horizontalPadding),
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.Center,
        ) {
            if (icon != null) {
                androidx.compose.material3.Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = resolvedContent,
                    modifier = Modifier.size(if (height >= 52.dp) 21.dp else 18.dp),
                )
                Spacer(Modifier.width(7.dp))
            }
            Text(
                text = text,
                style = textStyle,
                color = resolvedContent,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}

@Composable
fun GlassFilterChip(
    label: String,
    selected: Boolean,
    onClick: () -> Unit,
    backdrop: Backdrop?,
    modifier: Modifier = Modifier,
    accent: Color? = null,
) {
    val colors = ShoujiTheme.colors
    val accentColor = accent ?: colors.accent
    val selectedTint = accentColor.ensureWhiteTextContrast().copy(alpha = 0.94f)
    val tint by animateColorAsState(
        targetValue = if (selected) selectedTint else colors.glassTint.copy(alpha = if (colors.isDark) 0.52f else 0.42f),
        label = "chipTint",
    )
    val textColor by animateColorAsState(
        targetValue = if (selected) Color.White else colors.glassInkSoft,
        label = "chipText",
    )
    GlassSurface(
        backdrop = backdrop,
        modifier = modifier
            .height(38.dp)
            .defaultMinSize(minWidth = 58.dp)
            .semantics { this.selected = selected },
        shape = CircleShape,
        tint = tint,
        interactive = true,
        onClick = onClick,
        onClickLabel = label,
        contentPadding = PaddingValues(horizontal = 15.dp),
    ) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.Center) {
            if (selected) {
                androidx.compose.material3.Icon(
                    imageVector = ShoujiIcons.Check,
                    contentDescription = null,
                    tint = textColor,
                    modifier = Modifier.size(13.dp),
                )
                Spacer(Modifier.width(4.dp))
            }
            Text(label, style = ShoujiType.label, color = textColor, maxLines = 1)
        }
    }
}

/** Small frosted tag used on paper cards; drawn with a fallback fill (no nested glass). */
@Composable
fun AccentTag(
    text: String,
    accent: Color,
    modifier: Modifier = Modifier,
    filled: Boolean = false,
    icon: ImageVector? = null,
) {
    val colors = ShoujiTheme.colors
    val readableAccent = if (colors.isDark) accent else accent.ensureWhiteTextContrast()
    val bg = if (filled) readableAccent.copy(alpha = 0.98f) else accent.copy(alpha = if (colors.isDark) 0.20f else 0.11f)
    val fg = if (filled) Color.White else readableAccent
    Row(
        modifier = modifier
            .clip(CircleShape)
            .background(bg)
            .padding(horizontal = 10.dp, vertical = 5.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.Center,
    ) {
        if (icon != null) {
            androidx.compose.material3.Icon(icon, null, tint = fg, modifier = Modifier.size(12.dp))
            Spacer(Modifier.width(4.dp))
        }
        Text(text, style = ShoujiType.caption.copy(fontSize = 11.sp, fontWeight = androidx.compose.ui.text.font.FontWeight.SemiBold), color = fg, maxLines = 1)
    }
}

@Composable
fun PressableRow(
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    role: Role = Role.Button,
    content: @Composable RowScope.() -> Unit,
) {
    val source = remember { MutableInteractionSource() }
    val pressed by source.collectIsPressedAsState()
    val scale by animateFloatAsState(if (pressed) 0.985f else 1f, spring(0.75f, 500f), label = "rowPress")
    Row(
        modifier = modifier
            .graphicsLayer { scaleX = scale; scaleY = scale }
            .clickable(
                interactionSource = source,
                indication = null,
                enabled = enabled,
                role = role,
                onClick = onClick,
            ),
        verticalAlignment = Alignment.CenterVertically,
        content = content,
    )
}
