package com.shouji.notes.ui.components

import android.graphics.BitmapFactory
import android.util.LruCache
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.BiasAlignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import com.shouji.notes.core.NoteImage
import com.shouji.notes.ui.theme.ShoujiTheme
import java.io.File
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

private val photoCache = object : LruCache<String, ImageBitmap>(44 * 1024 * 1024) {
    override fun sizeOf(key: String, value: ImageBitmap): Int = value.width * value.height * 4
}

/** Loads private local JPEGs with memory sampling, cross-fade and a palette-aware placeholder. */
@Composable
fun SmartImage(
    image: NoteImage,
    modifier: Modifier = Modifier,
    contentScale: ContentScale = ContentScale.Crop,
    useThumbnail: Boolean = false,
    maxSide: Int = if (useThumbnail) 520 else 1400,
    cornerRadius: Int = 0,
    contentDescription: String? = "手记照片",
    placeholderIconAlpha: Float = 0.20f,
    placeholderBackground: Boolean = true,
) {
    val context = LocalContext.current
    val colors = ShoujiTheme.colors
    val file = remember(image.id, useThumbnail) {
        File(File(context.filesDir, "images"), if (useThumbnail) "${image.id}_thumb.jpg" else "${image.id}.jpg")
    }
    val cacheKey = remember(file.absolutePath, maxSide) { "${file.absolutePath}@$maxSide" }
    var bitmap by remember(cacheKey) { mutableStateOf(photoCache.get(cacheKey)) }
    LaunchedEffect(cacheKey) {
        if (bitmap == null && file.exists()) {
            val loaded = withContext(Dispatchers.IO) { decodeSampled(file, maxSide) }
            if (loaded != null) {
                photoCache.put(cacheKey, loaded)
                bitmap = loaded
            }
        }
    }
    val alpha by animateFloatAsState(
        targetValue = if (bitmap != null) 1f else 0f,
        animationSpec = tween(320),
        label = "photoFade",
    )
    val accent = remember(image.accent) {
        if (image.accent != 0L) Color(image.accent.toInt()) else colors.apricot
    }
    val swatches = remember(image.palette, accent) {
        image.palette.take(3).map { Color(it.toInt()) }.ifEmpty { listOf(accent, colors.sage, colors.lilac) }
    }
    val shape = remember(cornerRadius) { RoundedCornerShape(cornerRadius.dp) }
    val alignment = remember(image.focusX, image.focusY) {
        BiasAlignment(
            horizontalBias = (image.focusX.coerceIn(0f, 1f) * 2f - 1f),
            verticalBias = (image.focusY.coerceIn(0f, 1f) * 2f - 1f),
        )
    }
    val backgroundModifier = if (placeholderBackground) {
        Modifier.background(
            Brush.linearGradient(
                colors = listOf(
                    swatches.getOrElse(0) { accent }.copy(alpha = if (colors.isDark) 0.32f else 0.30f),
                    swatches.getOrElse(1) { colors.sage }.copy(alpha = if (colors.isDark) 0.24f else 0.26f),
                    colors.cardSoft,
                ),
            ),
        )
    } else {
        Modifier
    }
    Box(
        modifier = modifier.clip(shape).then(backgroundModifier),
        contentAlignment = Alignment.Center,
    ) {
        if (bitmap == null) {
            Icon(
                imageVector = ShoujiIcons.Image,
                contentDescription = null,
                tint = colors.ink.copy(alpha = placeholderIconAlpha),
                modifier = Modifier.size(30.dp),
            )
        } else {
            Image(
                bitmap = bitmap!!,
                contentDescription = contentDescription,
                contentScale = contentScale,
                alignment = alignment,
                modifier = Modifier
                    .fillMaxSize()
                    .graphicsLayer { this.alpha = alpha },
            )
        }
    }
}

private fun decodeSampled(file: File, maxSide: Int): ImageBitmap? {
    if (!file.exists()) return null
    return try {
        val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        BitmapFactory.decodeFile(file.absolutePath, bounds)
        if (bounds.outWidth <= 0 || bounds.outHeight <= 0) return null
        var sample = 1
        var longest = maxOf(bounds.outWidth, bounds.outHeight)
        while (longest / sample > maxSide) sample *= 2
        val opts = BitmapFactory.Options().apply {
            inSampleSize = sample
            inPreferredConfig = android.graphics.Bitmap.Config.ARGB_8888
        }
        val bitmap = BitmapFactory.decodeFile(file.absolutePath, opts) ?: return null
        bitmap.asImageBitmap()
    } catch (_: Throwable) {
        null
    }
}
