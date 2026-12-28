package com.shouji.notes.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.wrapContentWidth
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.RoundRect
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.Shadow
import androidx.compose.ui.graphics.drawscope.clipPath
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.shouji.notes.core.Note
import com.shouji.notes.core.NoteImage
import com.shouji.notes.core.NoteIntelligence
import com.shouji.notes.core.NoteLayout
import com.shouji.notes.ui.theme.ShoujiTheme
import com.shouji.notes.ui.theme.ShoujiType
import com.shouji.notes.ui.util.Formatters

/**
 * A solid paper sheet for a note. Following GlassUI's hierarchy, Glass is reserved
 * for floating chrome; editorial content lives on calm, opaque paper.
 */
@Composable
fun NotePaper(
    note: Note,
    modifier: Modifier = Modifier,
    detail: Boolean = false,
    cornerRadius: Dp? = null,
    shadowElevation: Dp? = null,
    content: @Composable BoxScope.() -> Unit,
) {
    val colors = ShoujiTheme.colors
    val accent = Color(note.accent.toInt())
    val shape = RoundedCornerShape(cornerRadius ?: if (detail) 32.dp else 28.dp)
    val base = colors.paper
    val shadowModifier = Modifier.shadow(
        elevation = shadowElevation ?: if (colors.isDark) 0.dp else if (detail) 10.dp else 7.dp,
        shape = shape,
        clip = false,
        ambientColor = accent.copy(alpha = 0.24f),
        spotColor = Color(0xFF2F241A).copy(alpha = 0.16f),
    )
    Box(
        modifier = modifier
            .then(shadowModifier)
            .clip(shape)
            .background(base)
            .border(
                width = 1.dp,
                color = if (colors.isDark) colors.hairline.copy(alpha = 0.9f) else Color.White.copy(alpha = 0.86f),
                shape = shape,
            ),
    ) {
        Canvas(Modifier.matchParentSize()) {
            val w = size.width
            val h = size.height
            val wash = if (colors.isDark) 0.15f else 0.12f
            drawRect(
                brush = Brush.radialGradient(
                    colors = listOf(accent.copy(alpha = wash), accent.copy(alpha = wash * 0.25f), Color.Transparent),
                    center = Offset(w * 0.96f, h * 0.01f),
                    radius = w * 0.95f,
                ),
            )
            drawRect(
                brush = Brush.radialGradient(
                    colors = listOf(
                        colors.sage.copy(alpha = if (colors.isDark) 0.10f else 0.075f),
                        Color.Transparent,
                    ),
                    center = Offset(w * 0.02f, h * 0.98f),
                    radius = w * 0.90f,
                ),
            )
        }
        content()
    }
}

@Composable
fun NoteArtwork(
    note: Note,
    modifier: Modifier = Modifier,
    compact: Boolean = true,
    onImageClick: ((Int) -> Unit)? = null,
) {
    val colors = ShoujiTheme.colors
    val accent = Color(note.accent.toInt())
    val detail = !compact
    when (note.layout) {
        NoteLayout.MAGAZINE -> MagazineArtwork(note, colors, accent, compact, detail, onImageClick, modifier)
        NoteLayout.POSTCARD -> if (note.images.isNotEmpty()) {
            PostcardArtwork(note, colors, accent, compact, detail, onImageClick, modifier)
        } else {
            MagazineArtwork(note, colors, accent, compact, detail, onImageClick, modifier)
        }
        NoteLayout.JOURNAL -> if (note.images.isNotEmpty()) {
            JournalArtwork(note, colors, accent, compact, detail, onImageClick, modifier)
        } else {
            QuoteArtwork(note, colors, accent, compact, detail, onImageClick, modifier)
        }
        NoteLayout.QUOTE -> QuoteArtwork(note, colors, accent, compact, detail, onImageClick, modifier)
    }
}

// ---- Magazine ----------------------------------------------------------------

@Composable
private fun MagazineArtwork(
    note: Note,
    colors: com.shouji.notes.ui.theme.ShoujiColors,
    accent: Color,
    compact: Boolean,
    detail: Boolean,
    onImageClick: ((Int) -> Unit)?,
    modifier: Modifier = Modifier,
) {
    val hasImages = note.images.isNotEmpty()
    Column(
        modifier
            .fillMaxWidth()
            .padding(
                horizontal = if (compact) 20.dp else 22.dp,
                vertical = if (compact) 18.dp else 24.dp,
            ),
    ) {
        Row(
            Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            AccentTag(note.moodLabel, accent)
            Text(
            text = if (hasImages) Formatters.dateWithTimeWord(note.createdAt) else "MARBLE  ·  Marble",
                style = ShoujiType.micro,
                color = colors.inkFaint,
            )
        }
        Spacer(Modifier.height(if (compact) 14.dp else 18.dp))
        if (hasImages) {
            MagazineMedia(note, compact, onImageClick)
        } else {
            Column {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Box(Modifier.width(30.dp).height(1.5.dp).background(accent, CircleShape))
                    Spacer(Modifier.width(8.dp))
                    Text(
                        text = Formatters.dateLong(note.createdAt),
                        style = ShoujiType.micro,
                        color = colors.inkFaint,
                    )
                }
                Spacer(Modifier.height(if (compact) 12.dp else 16.dp))
            }
        }
        val showBody = shouldShowBody(note)
        if (note.title.isNotBlank()) {
            Spacer(Modifier.height(if (compact) 16.dp else 21.dp))
            Text(
                text = note.title,
                style = if (compact) ShoujiType.artworkTitle else ShoujiType.artworkTitleLarge,
                color = colors.ink,
                maxLines = if (compact) 3 else 4,
                overflow = TextOverflow.Ellipsis,
            )
        }
        if (showBody) {
            Spacer(Modifier.height(if (compact) 12.dp else 16.dp))
            Row(Modifier.fillMaxWidth()) {
                Box(
                    Modifier
                        .padding(top = if (compact) 10.dp else 12.dp)
                        .width(24.dp)
                        .height(2.dp)
                        .background(accent.copy(alpha = 0.8f), CircleShape),
                )
                Spacer(Modifier.width(11.dp))
                Text(
                    text = note.body,
                    style = if (compact) {
                        ShoujiType.body.copy(fontSize = 14.5.sp, lineHeight = 26.sp)
                    } else {
                        ShoujiType.body.copy(fontSize = 16.sp, lineHeight = 30.sp)
                    },
                    color = colors.inkSoft,
                    maxLines = if (compact) 4 else Int.MAX_VALUE,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f),
                )
            }
        }
        if (detail) {
            Spacer(Modifier.height(4.dp))
            RemainingPhotos(note, accent, colors, onImageClick)
        }
        if (note.locationName != null) {
            Spacer(Modifier.height(if (compact) 10.dp else 12.dp))
            NoteLocationLine(note, colors, accent, compact)
        }
        Spacer(Modifier.height(if (compact) 16.dp else 22.dp))
        NoteFooter(note, colors, accent, compact)
    }
}

@Composable
private fun MagazineMedia(note: Note, compact: Boolean, onImageClick: ((Int) -> Unit)?) {
    val images = note.images
    if (images.size == 1) {
        val aspect = images[0].aspect.coerceIn(0.90f, 1.28f)
        SmartImage(
            image = images[0],
            modifier = Modifier
                .fillMaxWidth()
                .aspectRatio(aspect)
                .clip(RoundedCornerShape(20.dp))
                .photoTap(0, onImageClick),
            contentDescription = "手记照片 1 / ${images.size}",
        )
        return
    }
    Row(
        Modifier.fillMaxWidth().height(if (compact) 184.dp else 218.dp),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        Box(
            Modifier
                .weight(1.45f)
                .fillMaxHeight()
                .clip(RoundedCornerShape(19.dp))
                .photoTap(0, onImageClick),
        ) {
            SmartImage(images[0], Modifier.matchParentSize(), contentDescription = "手记照片 1 / ${images.size}")
        }
        Column(
            Modifier.weight(1f).fillMaxHeight(),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            if (images.size == 2) {
                Box(
                    Modifier
                        .fillMaxSize()
                        .clip(RoundedCornerShape(17.dp))
                        .photoTap(1, onImageClick),
                ) {
                    SmartImage(images[1], Modifier.matchParentSize(), contentDescription = "手记照片 2 / 2")
                }
            } else {
                for (index in 1..2) {
                    Box(
                        Modifier
                            .weight(1f)
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(16.dp))
                            .photoTap(index, onImageClick),
                    ) {
                        SmartImage(images[index], Modifier.matchParentSize(), contentDescription = "手记照片 ${index + 1} / ${images.size}")
                        if (index == 2 && images.size > 3) {
                            PhotoCountBadge("+${images.size - 3}", Modifier.align(Alignment.BottomEnd).padding(7.dp))
                        }
                    }
                }
            }
        }
    }
}

// ---- Postcard ----------------------------------------------------------------

@Composable
private fun PostcardArtwork(
    note: Note,
    colors: com.shouji.notes.ui.theme.ShoujiColors,
    accent: Color,
    compact: Boolean,
    detail: Boolean,
    onImageClick: ((Int) -> Unit)?,
    modifier: Modifier = Modifier,
) {
    val images = note.images
    val topShape = RoundedCornerShape(topStart = if (detail) 32.dp else 28.dp, topEnd = if (detail) 32.dp else 28.dp, bottomStart = 26.dp, bottomEnd = 26.dp)
    Column(modifier.fillMaxWidth()) {
        Box(
            Modifier
                .fillMaxWidth()
                .aspectRatio(if (compact) 1.05f else 1.0f)
                .clip(topShape),
        ) {
            SmartImage(
                image = images[0],
                modifier = Modifier.matchParentSize().photoTap(0, onImageClick),
                contentDescription = "手记照片 1 / ${images.size}",
            )
            Box(
                Modifier
                    .matchParentSize()
                    .background(
                        Brush.verticalGradient(
                            0.0f to Color.Black.copy(alpha = 0.05f),
                            0.42f to Color.Transparent,
                            0.64f to Color.Black.copy(alpha = 0.24f),
                            1.0f to Color.Black.copy(alpha = 0.68f),
                        ),
                    ),
            )
            // top-left postal label
            Row(
                Modifier.align(Alignment.TopStart).padding(start = 16.dp, top = 16.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Box(
                    Modifier
                        .clip(CircleShape)
                        .background(Color.White.copy(alpha = 0.22f))
                        .border(1.dp, Color.White.copy(alpha = 0.30f), CircleShape)
                        .padding(horizontal = 10.dp, vertical = 5.dp),
                ) {
                    Text(
                        text = "POSTCARD  ·  ${Formatters.dateDot(note.createdAt)}",
                        style = ShoujiType.micro.copy(letterSpacing = 1.0.sp),
                        color = Color.White.copy(alpha = 0.92f),
                    )
                }
            }
            if (images.size > 1) {
                PostcardThumbnail(
                    image = images[1],
                    count = if (images.size > 2) images.size - 1 else 0,
                    onClick = { onImageClick?.invoke(1) },
                    modifier = Modifier.align(Alignment.TopEnd).padding(top = 14.dp, end = 14.dp),
                )
            } else {
                PostmarkBadge(
                    date = Formatters.dateDot(note.createdAt),
                    modifier = Modifier.align(Alignment.TopEnd).padding(top = 16.dp, end = 16.dp),
                )
            }
            Column(
                Modifier
                    .align(Alignment.BottomStart)
                    .fillMaxWidth()
                    .padding(start = 18.dp, end = 18.dp, bottom = if (compact) 18.dp else 22.dp),
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Box(
                        Modifier
                            .clip(CircleShape)
                            .background(Color.White.copy(alpha = 0.20f))
                            .border(1.dp, Color.White.copy(alpha = 0.26f), CircleShape)
                            .padding(horizontal = 9.dp, vertical = 4.dp),
                    ) {
                        Text(
                            text = note.moodLabel,
                            style = ShoujiType.caption.copy(fontWeight = FontWeight.SemiBold),
                            color = Color.White,
                        )
                    }
                    Spacer(Modifier.width(9.dp))
                    Text(
                        text = Formatters.dateShort(note.createdAt) + " · " + NoteIntelligence.timeWord(Formatters.hour(note.createdAt)),
                        style = ShoujiType.caption,
                        color = Color.White.copy(alpha = 0.82f),
                    )
                }
                if (note.title.isNotBlank()) {
                    Spacer(Modifier.height(9.dp))
                    Text(
                        text = note.title,
                        style = (if (compact) ShoujiType.artworkTitle else ShoujiType.artworkTitleLarge).copy(
                            shadow = Shadow(
                                color = Color.Black.copy(alpha = 0.30f),
                                offset = Offset(0f, 2.5f),
                                blurRadius = 12f,
                            ),
                        ),
                        color = Color.White,
                        maxLines = 3,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }
        }
        Column(Modifier.fillMaxWidth().padding(horizontal = if (compact) 20.dp else 22.dp, vertical = if (compact) 17.dp else 22.dp)) {
            if (shouldShowBody(note)) {
                Text(
                    text = note.body,
                    style = if (compact) {
                        ShoujiType.body.copy(fontSize = 14.5.sp, lineHeight = 26.sp)
                    } else {
                        ShoujiType.body.copy(fontSize = 16.sp, lineHeight = 30.sp)
                    },
                    color = colors.inkSoft,
                    maxLines = if (compact) 4 else Int.MAX_VALUE,
                    overflow = TextOverflow.Ellipsis,
                )
            } else {
                Text(
                    text = NoteIntelligence.moodLine(note.moodKey),
                    style = ShoujiType.italic,
                    color = colors.inkSoft,
                )
            }
            if (detail) {
                Spacer(Modifier.height(4.dp))
                RemainingPhotos(note, accent, colors, onImageClick)
            }
            if (note.locationName != null) {
                Spacer(Modifier.height(if (compact) 10.dp else 12.dp))
                NoteLocationLine(note, colors, accent, compact)
            }
            Spacer(Modifier.height(if (compact) 16.dp else 20.dp))
            NoteFooter(note, colors, accent, compact)
        }
    }
}

@Composable
private fun PostcardThumbnail(
    image: NoteImage,
    count: Int,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val interaction = remember { MutableInteractionSource() }
    Box(
        modifier
            .width(78.dp)
            .height(94.dp)
            .graphicsLayer { rotationZ = 4.5f }
            .shadow(8.dp, RoundedCornerShape(12.dp), ambientColor = Color.Black.copy(alpha = 0.25f), spotColor = Color.Black.copy(alpha = 0.3f))
            .clip(RoundedCornerShape(12.dp))
            .background(Color(0xFFFFFCF6))
            .border(3.dp, Color(0xFFFFFCF6), RoundedCornerShape(12.dp))
            .clickable(interaction, indication = null, role = Role.Button, onClickLabel = "查看大图", onClick = onClick),
    ) {
        SmartImage(image, Modifier.fillMaxSize(), useThumbnail = true, contentDescription = "手记照片 2", placeholderIconAlpha = 0.16f)
        if (count > 0) {
            PhotoCountBadge("+$count", Modifier.align(Alignment.BottomEnd).padding(5.dp))
        }
    }
}

@Composable
private fun PostmarkBadge(date: String, modifier: Modifier = Modifier) {
    Box(
        modifier
            .size(52.dp)
            .clip(CircleShape)
            .background(Color.White.copy(alpha = 0.17f))
            .border(1.dp, Color.White.copy(alpha = 0.55f), CircleShape)
            .padding(4.dp),
        contentAlignment = Alignment.Center,
    ) {
        Box(
            Modifier.fillMaxSize().border(1.dp, Color.White.copy(alpha = 0.38f), CircleShape),
            contentAlignment = Alignment.Center,
        ) {
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Text("Marble", style = ShoujiType.caption.copy(fontSize = 10.sp, fontWeight = FontWeight.Bold), color = Color.White.copy(alpha = 0.95f))
                Text(date, style = ShoujiType.micro.copy(fontSize = 7.5.sp, letterSpacing = 0.4.sp), color = Color.White.copy(alpha = 0.86f))
            }
        }
    }
}

// ---- Journal / scrapbook -----------------------------------------------------

@Composable
private fun JournalArtwork(
    note: Note,
    colors: com.shouji.notes.ui.theme.ShoujiColors,
    accent: Color,
    compact: Boolean,
    detail: Boolean,
    onImageClick: ((Int) -> Unit)?,
    modifier: Modifier = Modifier,
) {
    val images = note.images
    Column(
        modifier
            .fillMaxWidth()
            .padding(
                horizontal = if (compact) 20.dp else 22.dp,
                vertical = if (compact) 18.dp else 24.dp,
            ),
    ) {
        BoxWithConstraints(Modifier.fillMaxWidth()) {
            val single = images.size == 1
            val mainWidth = maxWidth * if (single) 0.68f else 0.62f
            val secondWidth = maxWidth * 0.49f
            val stackHeight = mainWidth + if (single) 48.dp else 58.dp
            Box(Modifier.fillMaxWidth().height(stackHeight)) {
                if (single) {
                    PolaroidCard(
                        image = images[0],
                        caption = "${Formatters.dateDot(note.createdAt)}  ·  ${NoteIntelligence.timeWord(Formatters.hour(note.createdAt))}",
                        accent = accent,
                        width = mainWidth,
                        rotation = -3.4f,
                        tapeRotation = -5f,
                        onClick = { onImageClick?.invoke(0) },
                        modifier = Modifier.align(Alignment.Center).offset(y = 4.dp),
                    )
                    Icon(
                        imageVector = ShoujiIcons.Sparkles,
                        contentDescription = null,
                        tint = accent.copy(alpha = 0.68f),
                        modifier = Modifier.align(Alignment.BottomStart).padding(start = 3.dp, bottom = 2.dp).size(25.dp),
                    )
                    Box(
                        Modifier
                            .align(Alignment.TopEnd)
                            .padding(end = 2.dp, top = 10.dp)
                            .size(8.dp)
                            .background(accent.copy(alpha = 0.55f), CircleShape),
                    )
                } else {
                    PolaroidCard(
                        image = images[0],
                        caption = "${Formatters.dateDot(note.createdAt)}  ·  此刻",
                        accent = accent,
                        width = mainWidth,
                        rotation = -4.3f,
                        tapeRotation = -6f,
                        onClick = { onImageClick?.invoke(0) },
                        modifier = Modifier.align(Alignment.TopStart).offset(x = 2.dp, y = 2.dp),
                    )
                    PolaroidCard(
                        image = images[1],
                        caption = "片刻  ·  02",
                        accent = accent,
                        width = secondWidth,
                        rotation = 5.2f,
                        tapeRotation = 6f,
                        countBadge = if (images.size > 2) images.size - 2 else 0,
                        onClick = { onImageClick?.invoke(1) },
                        modifier = Modifier.align(Alignment.TopEnd).offset(y = 42.dp),
                    )
                    Icon(
                        imageVector = ShoujiIcons.Sparkles,
                        contentDescription = null,
                        tint = accent.copy(alpha = 0.72f),
                        modifier = Modifier.align(Alignment.BottomStart).padding(start = 2.dp, bottom = 2.dp).size(23.dp),
                    )
                }
            }
        }
        Spacer(Modifier.height(if (compact) 16.dp else 20.dp))
        Row(
            Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            AccentTag(note.moodLabel, accent, icon = ShoujiIcons.Sparkles)
            Text(
                text = "生活碎片  ·  ${Formatters.dateShort(note.createdAt)}",
                style = ShoujiType.micro,
                color = colors.inkFaint,
            )
        }
        if (note.title.isNotBlank()) {
            Spacer(Modifier.height(if (compact) 12.dp else 15.dp))
            Text(
                text = note.title,
                style = if (compact) ShoujiType.artworkTitle else ShoujiType.artworkTitleLarge,
                color = colors.ink,
                maxLines = 3,
                overflow = TextOverflow.Ellipsis,
            )
        }
        if (shouldShowBody(note)) {
            Spacer(Modifier.height(if (compact) 9.dp else 13.dp))
            Text(
                text = note.body,
                style = if (compact) {
                    ShoujiType.body.copy(fontSize = 14.5.sp, lineHeight = 27.sp)
                } else {
                    ShoujiType.body.copy(fontSize = 16.sp, lineHeight = 30.sp)
                },
                color = colors.inkSoft,
                maxLines = if (compact) 4 else Int.MAX_VALUE,
                overflow = TextOverflow.Ellipsis,
            )
        }
        if (detail) {
            RemainingPhotos(note, accent, colors, onImageClick)
        }
        if (note.locationName != null) {
            Spacer(Modifier.height(if (compact) 10.dp else 12.dp))
            NoteLocationLine(note, colors, accent, compact)
        }
        Spacer(Modifier.height(if (compact) 16.dp else 21.dp))
        NoteFooter(note, colors, accent, compact)
    }
}

@Composable
private fun PolaroidCard(
    image: NoteImage,
    caption: String,
    accent: Color,
    width: Dp,
    rotation: Float,
    tapeRotation: Float,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    countBadge: Int = 0,
) {
    val interaction = remember { MutableInteractionSource() }
    val paper = Color(0xFFFFFCF7)
    val frameShape = RoundedCornerShape(5.dp)
    Box(
        modifier
            .width(width)
            .graphicsLayer { rotationZ = rotation },
    ) {
        Column(
            Modifier
                .fillMaxWidth()
                .padding(top = 10.dp)
                .shadow(11.dp, frameShape, ambientColor = Color(0xFF2B1F15).copy(alpha = 0.34f), spotColor = Color(0xFF2B1F15).copy(alpha = 0.32f))
                .clip(frameShape)
                .background(paper)
                .clickable(interaction, indication = null, role = Role.Button, onClickLabel = "查看大图", onClick = onClick),
        ) {
            Box(
                Modifier
                    .fillMaxWidth()
                    .padding(start = 7.dp, end = 7.dp, top = 7.dp)
                    .aspectRatio(1.02f)
                    .clip(RoundedCornerShape(2.dp))
                    .background(Color(0xFFEAE4DB)),
            ) {
                SmartImage(
                    image = image,
                    modifier = Modifier.matchParentSize(),
                    useThumbnail = false,
                    maxSide = 900,
                    contentDescription = "手记照片",
                    placeholderIconAlpha = 0.14f,
                )
                if (countBadge > 0) {
                    PhotoCountBadge("+$countBadge", Modifier.align(Alignment.BottomEnd).padding(8.dp))
                }
            }
            Row(
                Modifier.fillMaxWidth().height(41.dp).padding(horizontal = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Text(
                    text = caption,
                    style = TextStyle(
                        fontFamily = FontFamily.Serif,
                        fontStyle = FontStyle.Italic,
                        fontWeight = FontWeight.Normal,
                        fontSize = 11.5.sp,
                        lineHeight = 16.sp,
                        letterSpacing = 0.35.sp,
                    ),
                    color = Color(0xFF625B53),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f),
                )
                Spacer(Modifier.width(6.dp))
                Icon(
                    imageVector = ShoujiIcons.HeartFilled,
                    contentDescription = null,
                    tint = accent.copy(alpha = 0.88f),
                    modifier = Modifier.size(11.dp),
                )
            }
        }
        TapeStrip(
            modifier = Modifier
                .align(Alignment.TopCenter)
                .padding(top = 0.dp)
                .graphicsLayer { rotationZ = tapeRotation }
                .width(minOf(72.dp, width * 0.46f))
                .height(20.dp),
            color = accent,
        )
    }
}

@Composable
private fun TapeStrip(modifier: Modifier = Modifier, color: Color) {
    Canvas(modifier) {
        val corner = CornerRadius(3.dp.toPx())
        val clip = Path().apply { addRoundRect(RoundRect(0f, 0f, size.width, size.height, corner)) }
        clipPath(clip) {
            drawRect(color.copy(alpha = 0.57f))
            val step = 9.dp.toPx()
            var x = -size.height
            while (x < size.width + size.height) {
                drawLine(
                    color = Color.White.copy(alpha = 0.26f),
                    start = Offset(x, size.height),
                    end = Offset(x + size.height, 0f),
                    strokeWidth = 2.4.dp.toPx(),
                )
                x += step
            }
            drawLine(
                color = color.copy(alpha = 0.36f),
                start = Offset(0f, 1.2.dp.toPx()),
                end = Offset(size.width, 1.2.dp.toPx()),
                strokeWidth = 1.dp.toPx(),
            )
            drawLine(
                color = Color.Black.copy(alpha = 0.07f),
                start = Offset(0f, size.height - 1.dp.toPx()),
                end = Offset(size.width, size.height - 1.dp.toPx()),
                strokeWidth = 1.dp.toPx(),
            )
        }
    }
}

// ---- Quote / breathing space ------------------------------------------------

@Composable
private fun QuoteArtwork(
    note: Note,
    colors: com.shouji.notes.ui.theme.ShoujiColors,
    accent: Color,
    compact: Boolean,
    detail: Boolean,
    onImageClick: ((Int) -> Unit)?,
    modifier: Modifier = Modifier,
) {
    val hasImages = note.images.isNotEmpty()
    Column(
        modifier
            .fillMaxWidth()
            .padding(
                horizontal = if (compact) 20.dp else 23.dp,
                vertical = if (compact) 18.dp else 25.dp,
            ),
    ) {
        if (hasImages) {
            QuoteVisual(note, colors, accent, compact, onImageClick)
            Spacer(Modifier.height(if (compact) 17.dp else 24.dp))
        } else {
            Row(
                Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                AccentTag(note.moodLabel, accent)
                Text(
                    text = Formatters.dateWithTimeWord(note.createdAt),
                    style = ShoujiType.micro,
                    color = colors.inkFaint,
                )
            }
            Spacer(Modifier.height(if (compact) 2.dp else 4.dp))
            Text(
                text = "“",
                style = TextStyle(
                    fontFamily = FontFamily.Serif,
                    fontWeight = FontWeight.Bold,
                    fontSize = if (compact) 72.sp else 88.sp,
                    lineHeight = if (compact) 72.sp else 88.sp,
                ),
                color = accent.copy(alpha = 0.28f),
                modifier = Modifier.offset(x = (-5).dp, y = 5.dp),
            )
        }
        if (note.title.isNotBlank()) {
            Text(
                text = note.title,
                style = if (compact) {
                    ShoujiType.quoteTitle
                } else {
                    ShoujiType.quoteTitle.copy(fontSize = 33.sp, lineHeight = 47.sp)
                },
                color = colors.ink,
                maxLines = if (compact) 4 else 6,
                overflow = TextOverflow.Ellipsis,
            )
        }
        if (shouldShowBody(note)) {
            Spacer(Modifier.height(if (compact) 11.dp else 16.dp))
            Row(Modifier.fillMaxWidth()) {
                Box(
                    Modifier
                        .padding(top = if (compact) 10.dp else 12.dp)
                        .width(22.dp)
                        .height(2.dp)
                        .background(accent.copy(alpha = 0.78f), CircleShape),
                )
                Spacer(Modifier.width(11.dp))
                Text(
                    text = note.body,
                    style = if (compact) {
                        ShoujiType.body.copy(fontSize = 14.5.sp, lineHeight = 27.sp)
                    } else {
                        ShoujiType.body.copy(fontSize = 16.sp, lineHeight = 31.sp)
                    },
                    color = colors.inkSoft,
                    maxLines = if (compact) 5 else Int.MAX_VALUE,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f),
                )
            }
        }
        if (detail) {
            RemainingPhotos(note, accent, colors, onImageClick)
        }
        if (note.locationName != null) {
            Spacer(Modifier.height(if (compact) 10.dp else 12.dp))
            NoteLocationLine(note, colors, accent, compact)
        }
        Spacer(Modifier.height(if (compact) 17.dp else 23.dp))
        NoteFooter(note, colors, accent, compact)
    }
}

@Composable
private fun QuoteVisual(
    note: Note,
    colors: com.shouji.notes.ui.theme.ShoujiColors,
    accent: Color,
    compact: Boolean,
    onImageClick: ((Int) -> Unit)?,
) {
    val images = note.images
    BoxWithConstraints(Modifier.fillMaxWidth()) {
        val w = maxWidth
        val h = w * if (compact) 0.53f else 0.61f
        val single = images.size == 1
        val archShape = RoundedCornerShape(
            topStart = h * 0.44f,
            topEnd = 18.dp,
            bottomEnd = h * 0.34f,
            bottomStart = 18.dp,
        )
        Box(Modifier.fillMaxWidth().height(h)) {
            // soft accent sun behind the photograph
            Box(
                Modifier
                    .align(Alignment.BottomStart)
                    .offset(x = (-18).dp, y = 24.dp)
                    .size(w * 0.48f)
                    .background(accent.copy(alpha = if (colors.isDark) 0.22f else 0.14f), CircleShape),
            )
            Text(
                text = "“",
                style = TextStyle(
                    fontFamily = FontFamily.Serif,
                    fontWeight = FontWeight.Bold,
                    fontSize = if (compact) 88.sp else 104.sp,
                    lineHeight = if (compact) 82.sp else 98.sp,
                ),
                color = accent.copy(alpha = 0.26f),
                modifier = Modifier.align(Alignment.TopStart).offset(x = (-3).dp, y = (-14).dp),
            )
            Box(
                Modifier
                    .align(Alignment.CenterEnd)
                    .fillMaxHeight()
                    .fillMaxWidth(if (single) 0.69f else 0.63f)
                    .clip(archShape)
                    .photoTap(0, onImageClick),
            ) {
                SmartImage(
                    image = images[0],
                    modifier = Modifier.matchParentSize(),
                    contentDescription = "手记照片 1 / ${images.size}",
                )
            }
            if (!single) {
                val secondShape = RoundedCornerShape(22.dp)
                val secondSize = (w * 0.32f).coerceAtLeast(82.dp)
                Box(
                    Modifier
                        .align(Alignment.CenterStart)
                        .offset(x = 2.dp, y = 14.dp)
                        .graphicsLayer { rotationZ = -4.2f }
                        .size(secondSize)
                        .shadow(8.dp, secondShape, ambientColor = Color.Black.copy(alpha = 0.25f), spotColor = Color.Black.copy(alpha = 0.25f))
                        .clip(secondShape)
                        .background(colors.paper)
                        .border(4.dp, colors.paper, secondShape)
                        .photoTap(1, onImageClick),
                ) {
                    SmartImage(
                        image = images[1],
                        modifier = Modifier.matchParentSize(),
                        maxSide = 620,
                        contentDescription = "手记照片 2 / ${images.size}",
                        placeholderIconAlpha = 0.12f,
                    )
                    if (images.size > 2) {
                        PhotoCountBadge("+${images.size - 2}", Modifier.align(Alignment.BottomEnd).padding(6.dp))
                    }
                }
            }
            AccentTag(
                text = note.moodLabel,
                accent = accent,
                filled = true,
                modifier = Modifier.align(Alignment.BottomStart).offset(y = (-2).dp),
            )
        }
    }
}

// ---- Shared pieces -----------------------------------------------------------

@Composable
private fun NoteLocationLine(
    note: Note,
    colors: com.shouji.notes.ui.theme.ShoujiColors,
    accent: Color,
    compact: Boolean,
) {
    val place = note.locationName ?: return
    Row(
        Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(
            Modifier.size(22.dp).clip(CircleShape).background(accent.copy(alpha = 0.12f)),
            contentAlignment = Alignment.Center,
        ) {
            Icon(ShoujiIcons.MapPin, null, tint = accent, modifier = Modifier.size(12.dp))
        }
        Spacer(Modifier.width(7.dp))
        Text(
            text = place,
            style = ShoujiType.caption.copy(fontWeight = FontWeight.Medium, fontSize = 12.sp),
            color = colors.inkSoft,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.weight(1f),
        )
        if (!compact) {
            Text("此刻定位", style = ShoujiType.micro.copy(fontSize = 8.5.sp, letterSpacing = 1.0.sp), color = colors.inkFaint)
        }
    }
}

@Composable
private fun NoteFooter(
    note: Note,
    colors: com.shouji.notes.ui.theme.ShoujiColors,
    accent: Color,
    compact: Boolean,
) {
    Row(
        Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
    ) {
        if (compact) {
            Text(
                text = Formatters.dateShort(note.createdAt),
                style = ShoujiType.caption,
                color = colors.inkFaint,
                maxLines = 1,
            )
            Spacer(Modifier.width(8.dp))
            Row(verticalAlignment = Alignment.CenterVertically) {
                if (note.isFavorite) {
                    Icon(ShoujiIcons.HeartFilled, null, tint = accent, modifier = Modifier.size(11.dp))
                    Spacer(Modifier.width(4.dp))
                }
                if (note.images.size > 1) {
                    Icon(ShoujiIcons.Image, null, tint = colors.inkFaint, modifier = Modifier.size(12.dp))
                    Spacer(Modifier.width(3.dp))
                    Text("${note.images.size}", style = ShoujiType.caption, color = colors.inkFaint)
                } else {
                Text("Marble", style = TextStyle(fontFamily = FontFamily.Serif, fontStyle = FontStyle.Italic, fontSize = 12.sp), color = colors.inkFaint)
                }
            }
        } else {
            Text(
                text = "${Formatters.readingLabel(note.body)}  ·  ${Formatters.dateShort(note.createdAt)}",
                style = ShoujiType.caption,
                color = colors.inkFaint,
                maxLines = 1,
            )
        }
    }
}

@Composable
private fun BoxScope.PhotoCountBadge(text: String, modifier: Modifier = Modifier) {
    Box(
        modifier
            .clip(CircleShape)
            .background(Color(0xFF24211E).copy(alpha = 0.68f))
            .border(1.dp, Color.White.copy(alpha = 0.28f), CircleShape)
            .padding(horizontal = 8.dp, vertical = 4.dp),
        contentAlignment = Alignment.Center,
    ) {
        Text(text, style = ShoujiType.caption.copy(fontWeight = FontWeight.SemiBold), color = Color.White)
    }
}

@Composable
private fun RemainingPhotos(
    note: Note,
    accent: Color,
    colors: com.shouji.notes.ui.theme.ShoujiColors,
    onImageClick: ((Int) -> Unit)?,
) {
    val shown = when (note.layout) {
        NoteLayout.MAGAZINE -> 3
        NoteLayout.POSTCARD -> 2
        NoteLayout.JOURNAL -> 2
        NoteLayout.QUOTE -> 2
    }
    if (note.images.size <= shown) return
    val remaining = note.images.drop(shown)
    Spacer(Modifier.height(14.dp))
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        remaining.chunked(2).forEachIndexed { rowIndex, pair ->
            Row(
                Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                pair.forEachIndexed { columnIndex, image ->
                    val realIndex = shown + rowIndex * 2 + columnIndex
                    SmartImage(
                        image = image,
                        useThumbnail = false,
                        maxSide = 760,
                        modifier = Modifier
                            .weight(1f)
                            .aspectRatio(1f)
                            .clip(RoundedCornerShape(16.dp))
                            .photoTap(realIndex, onImageClick),
                        contentDescription = "手记照片 ${realIndex + 1} / ${note.images.size}",
                    )
                }
                if (pair.size == 1) {
                    Spacer(Modifier.weight(1f).aspectRatio(1f))
                }
            }
        }
    }
}

private fun shouldShowBody(note: Note): Boolean {
    val body = note.body.trim()
    if (body.isBlank()) return false
    fun String.bare() = trim().trim('。', '.', '！', '!', '？', '?', '，', ',', ' ', '\n')
    return !(note.images.isEmpty() && body.bare() == note.title.bare())
}

@Composable
private fun Modifier.photoTap(index: Int, onImageClick: ((Int) -> Unit)?): Modifier {
    val source = remember { MutableInteractionSource() }
    if (onImageClick == null) return this
    return this.clickable(
        interactionSource = source,
        indication = null,
        role = Role.Image,
        onClickLabel = "查看大图",
        onClick = { onImageClick(index) },
    )
}
