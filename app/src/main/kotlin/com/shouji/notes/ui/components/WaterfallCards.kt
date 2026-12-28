package com.shouji.notes.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.shouji.notes.core.Note
import com.shouji.notes.core.titleOrPlaceholder
import com.shouji.notes.ui.theme.ShoujiColors
import com.shouji.notes.ui.theme.ShoujiTheme
import com.shouji.notes.ui.theme.ShoujiType
import com.shouji.notes.ui.util.Formatters

/**
 * Cards for the two- and three-column waterfalls. Each column count has its own editorial
 * rules: two columns keep a photo-led card with a short title and excerpt, while three
 * columns shrink to a square cover, a two-line title and the time — built for speed.
 * One column keeps using the original full [NoteArtwork] card.
 */
@Composable
fun WaterfallNoteCard(
    note: Note,
    columns: Int,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    if (columns >= 3) ThreeColumnNoteCard(note, onClick, modifier) else TwoColumnNoteCard(note, onClick, modifier)
}

@Composable
private fun TwoColumnNoteCard(note: Note, onClick: () -> Unit, modifier: Modifier = Modifier) {
    val colors = ShoujiTheme.colors
    val accent = remember(note.accent) { Color(note.accent.toInt()) }
    val source = remember { MutableInteractionSource() }
    val cover = note.images.firstOrNull()
    NotePaper(
        note = note,
        modifier = modifier
            .fillMaxWidth()
            .clickable(
                interactionSource = source,
                indication = null,
                onClickLabel = "打开手记：${note.titleOrPlaceholder}",
                onClick = onClick,
            ),
        cornerRadius = 22.dp,
        shadowElevation = if (colors.isDark) 0.dp else 5.dp,
    ) {
        Column(Modifier.fillMaxWidth()) {
            if (cover != null) {
                Box(Modifier.fillMaxWidth().aspectRatio(cover.aspect.takeIf { it > 0f }?.coerceIn(0.80f, 1.36f) ?: 1f)) {
                    SmartImage(
                        image = cover,
                        modifier = Modifier.matchParentSize(),
                        useThumbnail = true,
                        contentDescription = "手记照片 1 / ${note.images.size}",
                    )
                    Box(
                        Modifier.matchParentSize().background(
                            Brush.verticalGradient(
                                0f to Color.Black.copy(alpha = 0.20f),
                                0.42f to Color.Transparent,
                            ),
                        ),
                    )
                    MoodPill(note.moodLabel, Modifier.align(Alignment.TopStart).padding(9.dp))
                    if (note.isFavorite) {
                        FavoriteBadge(Modifier.align(Alignment.TopEnd).padding(8.dp), small = false)
                    }
                    if (note.images.size > 1) {
                        WaterfallCountBadge("${note.images.size} 图", Modifier.align(Alignment.BottomEnd).padding(8.dp), tiny = false)
                    }
                }
            } else {
                TextOnlyCover(note, accent, colors, Modifier.fillMaxWidth().height(58.dp))
            }
            Column(Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 11.dp)) {
                if (note.title.isNotBlank()) {
                    Text(
                        text = note.title,
                        style = ShoujiType.sectionTitle.copy(fontSize = 16.sp, lineHeight = 22.sp, letterSpacing = 0.1.sp),
                        color = colors.ink,
                        maxLines = 3,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
                if (showWaterfallBody(note)) {
                    Spacer(Modifier.height(5.dp))
                    Text(
                        text = note.body.trim(),
                        style = ShoujiType.bodySmall.copy(fontSize = 12.sp, lineHeight = 19.sp, letterSpacing = 0.1.sp),
                        color = colors.inkSoft,
                        maxLines = if (cover == null) 4 else 3,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
                Spacer(Modifier.height(8.dp))
                Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        text = Formatters.clock(note.createdAt),
                        style = ShoujiType.caption.copy(fontSize = 10.5.sp),
                        color = colors.inkFaint,
                        maxLines = 1,
                    )
                    Spacer(Modifier.weight(1f))
                    val place = note.locationName
                    if (place != null) {
                        Icon(ShoujiIcons.MapPin, null, tint = colors.inkFaint, modifier = Modifier.size(10.dp))
                        Spacer(Modifier.width(2.dp))
                        Text(
                            text = place,
                            style = ShoujiType.caption.copy(fontSize = 10.sp),
                            color = colors.inkFaint,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.widthIn(max = 86.dp),
                        )
                        if (note.isFavorite) Spacer(Modifier.width(4.dp))
                    }
                    if (note.isFavorite && place == null) {
                        Icon(ShoujiIcons.HeartFilled, null, tint = accent, modifier = Modifier.size(11.dp))
                        Spacer(Modifier.width(3.dp))
                        Text(note.moodLabel, style = ShoujiType.caption.copy(fontSize = 10.sp), color = colors.inkFaint, maxLines = 1)
                    } else if (note.isFavorite) {
                        Icon(ShoujiIcons.HeartFilled, null, tint = accent, modifier = Modifier.size(11.dp))
                    } else if (place == null && cover == null) {
                        Text(note.moodLabel, style = ShoujiType.caption.copy(fontSize = 10.sp), color = colors.inkFaint, maxLines = 1)
                    }
                }
            }
        }
    }
}

@Composable
private fun ThreeColumnNoteCard(note: Note, onClick: () -> Unit, modifier: Modifier = Modifier) {
    val colors = ShoujiTheme.colors
    val accent = remember(note.accent) { Color(note.accent.toInt()) }
    val source = remember { MutableInteractionSource() }
    val cover = note.images.firstOrNull()
    NotePaper(
        note = note,
        modifier = modifier
            .fillMaxWidth()
            .clickable(
                interactionSource = source,
                indication = null,
                onClickLabel = "打开手记：${note.titleOrPlaceholder}",
                onClick = onClick,
            ),
        cornerRadius = 16.dp,
        shadowElevation = if (colors.isDark) 0.dp else 3.dp,
    ) {
        Column(Modifier.fillMaxWidth()) {
            Box(Modifier.fillMaxWidth().aspectRatio(1f)) {
                if (cover != null) {
                    SmartImage(
                        image = cover,
                        modifier = Modifier.matchParentSize(),
                        useThumbnail = true,
                        contentDescription = "手记照片 1 / ${note.images.size}",
                    )
                } else {
                    Box(
                        Modifier.matchParentSize().background(
                            Brush.linearGradient(
                                listOf(
                                    accent.copy(alpha = if (colors.isDark) 0.40f else 0.28f),
                                    accent.copy(alpha = if (colors.isDark) 0.14f else 0.08f),
                                ),
                            ),
                        ),
                    )
                    Text(
                        text = "“",
                        style = TextStyle(
                            fontFamily = FontFamily.Serif,
                            fontWeight = FontWeight.Bold,
                            fontSize = 40.sp,
                            lineHeight = 40.sp,
                        ),
                        color = accent.copy(alpha = 0.58f),
                        modifier = Modifier.align(Alignment.Center),
                    )
                    MoodPill(note.moodLabel, Modifier.align(Alignment.BottomStart).padding(6.dp))
                }
                if (note.isFavorite) {
                    FavoriteBadge(Modifier.align(Alignment.TopEnd).padding(5.dp), small = true)
                }
                if (note.images.size > 1) {
                    WaterfallCountBadge("${note.images.size}", Modifier.align(Alignment.BottomEnd).padding(5.dp), tiny = true)
                }
            }
            Column(Modifier.fillMaxWidth().padding(horizontal = 8.dp, vertical = 7.dp)) {
                Text(
                    text = note.title.ifBlank { "未命名手记" },
                    style = ShoujiType.sectionTitle.copy(fontSize = 13.sp, lineHeight = 18.sp, letterSpacing = 0.1.sp),
                    color = colors.ink,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                )
                Spacer(Modifier.height(3.dp))
                Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        text = Formatters.clock(note.createdAt),
                        style = ShoujiType.caption.copy(fontSize = 9.5.sp),
                        color = colors.inkFaint,
                        maxLines = 1,
                    )
                    val place = note.locationName
                    if (place != null) {
                        Spacer(Modifier.width(3.dp))
                        Icon(ShoujiIcons.MapPin, null, tint = colors.inkFaint, modifier = Modifier.size(9.dp))
                        Spacer(Modifier.width(1.dp))
                        Text(
                            text = place,
                            style = ShoujiType.caption.copy(fontSize = 9.5.sp),
                            color = colors.inkFaint,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f),
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun TextOnlyCover(note: Note, accent: Color, colors: ShoujiColors, modifier: Modifier = Modifier) {
    Box(modifier) {
        Box(
            Modifier.matchParentSize().background(
                Brush.linearGradient(
                    listOf(
                        accent.copy(alpha = if (colors.isDark) 0.34f else 0.24f),
                        accent.copy(alpha = if (colors.isDark) 0.10f else 0.06f),
                    ),
                ),
            ),
        )
        Text(
            text = "“",
            style = TextStyle(
                fontFamily = FontFamily.Serif,
                fontWeight = FontWeight.Bold,
                fontSize = 42.sp,
                lineHeight = 42.sp,
            ),
            color = accent.copy(alpha = 0.52f),
            modifier = Modifier.align(Alignment.BottomEnd).padding(end = 8.dp, bottom = 2.dp),
        )
        MoodPill(note.moodLabel, Modifier.align(Alignment.TopStart).padding(9.dp))
        if (note.isFavorite) FavoriteBadge(Modifier.align(Alignment.TopEnd).padding(8.dp), small = false)
    }
}

@Composable
private fun MoodPill(text: String, modifier: Modifier = Modifier) {
    Box(
        modifier
            .clip(CircleShape)
            .background(Color.Black.copy(alpha = 0.42f))
            .padding(horizontal = 7.dp, vertical = 3.dp),
        contentAlignment = Alignment.Center,
    ) {
        Text(
            text = text,
            style = ShoujiType.caption.copy(fontSize = 9.5.sp, fontWeight = FontWeight.SemiBold),
            color = Color.White,
            maxLines = 1,
        )
    }
}

@Composable
private fun FavoriteBadge(modifier: Modifier = Modifier, small: Boolean) {
    val size = if (small) 18.dp else 22.dp
    Box(
        modifier.size(size).clip(CircleShape).background(Color.Black.copy(alpha = 0.40f)),
        contentAlignment = Alignment.Center,
    ) {
        Icon(
            imageVector = ShoujiIcons.HeartFilled,
            contentDescription = null,
            tint = Color(0xFFFFE1D6),
            modifier = Modifier.size(if (small) 10.dp else 12.dp),
        )
    }
}

@Composable
private fun WaterfallCountBadge(text: String, modifier: Modifier = Modifier, tiny: Boolean) {
    Box(
        modifier
            .clip(CircleShape)
            .background(Color(0xFF24211E).copy(alpha = 0.68f))
            .padding(horizontal = if (tiny) 5.dp else 7.dp, vertical = if (tiny) 2.dp else 3.dp),
        contentAlignment = Alignment.Center,
    ) {
        Text(
            text = text,
            style = ShoujiType.caption.copy(fontSize = if (tiny) 8.5.sp else 9.5.sp, fontWeight = FontWeight.SemiBold),
            color = Color.White,
            maxLines = 1,
        )
    }
}

private fun showWaterfallBody(note: Note): Boolean {
    val body = note.body.trim()
    if (body.isBlank()) return false
    fun String.bare() = trim().trim('。', '.', '！', '!', '？', '?', '，', ',', ' ', '\n')
    return !(note.images.isEmpty() && body.bare() == note.title.bare())
}
