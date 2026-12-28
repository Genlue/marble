package com.shouji.notes.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.shouji.notes.core.Note
import com.shouji.notes.core.NoteCalendar
import com.shouji.notes.ui.theme.ShoujiTheme
import com.shouji.notes.ui.theme.ShoujiType
import com.shouji.notes.ui.theme.ensureWhiteTextContrast
import java.time.LocalDate
import java.time.YearMonth
import top.yukonga.miuix.kmp.blur.Backdrop

/**
 * Month calendar used to jump the home archive to one day. Days with notes carry a dot and
 * stay tappable; after picking a day the feed keeps scrolling continuously into its
 * neighbouring days, so the calendar never traps the reader on a single date.
 */
@Composable
fun NoteCalendarSheet(
    backdrop: Backdrop?,
    notes: List<Note>,
    initialDate: LocalDate,
    today: LocalDate,
    onPick: (LocalDate) -> Unit,
    onDismiss: () -> Unit,
) {
    val colors = ShoujiTheme.colors
    val counts = remember(notes) { NoteCalendar.countByDay(notes) }
    var month by remember(initialDate) { mutableStateOf(YearMonth.from(initialDate)) }
    val grid = remember(month) { NoteCalendar.monthGrid(month) }
    val monthDays = remember(month, counts) {
        counts.filterKeys { YearMonth.from(it) == month }
    }
    val monthTotal = monthDays.values.sum()
    GlassSheet(backdrop = backdrop, onDismiss = onDismiss) {
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f).padding(end = 10.dp)) {
                Text("翻到某一天", style = ShoujiType.sectionTitle.copy(fontSize = 22.sp), color = colors.ink)
                Spacer(Modifier.height(4.dp))
                Text(
                    text = "点选有圆点的日期，手记会直接落到那一天；接着上下滑，还能一路看相邻的日期。",
                    style = ShoujiType.caption.copy(lineHeight = 18.sp),
                    color = colors.ink.copy(alpha = 0.72f),
                )
            }
            val todaySource = remember { MutableInteractionSource() }
            val todayInk = if (colors.isDark) colors.accent else colors.accent.ensureWhiteTextContrast()
            Row(
                Modifier
                    .clip(CircleShape)
                    .background(colors.cardSoft)
                    .clickable(
                        interactionSource = todaySource,
                        indication = null,
                        role = Role.Button,
                        onClickLabel = "回到今天",
                    ) { month = YearMonth.from(today) }
                    .padding(horizontal = 11.dp, vertical = 7.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Icon(ShoujiIcons.Calendar, null, tint = todayInk, modifier = Modifier.size(13.dp))
                Spacer(Modifier.width(4.dp))
                Text("今天", style = ShoujiType.caption.copy(fontWeight = FontWeight.SemiBold), color = todayInk)
            }
        }
        Spacer(Modifier.height(14.dp))
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            MonthArrow(left = true, onClick = { month = month.minusMonths(1) })
            Column(Modifier.weight(1f), horizontalAlignment = Alignment.CenterHorizontally) {
                Text(NoteCalendar.monthLabel(month), style = ShoujiType.sectionTitle.copy(fontSize = 20.sp), color = colors.ink)
                Spacer(Modifier.height(2.dp))
                Text(
                    text = if (monthTotal > 0) "这个月 $monthTotal 篇 · ${monthDays.size} 天有手记" else "这个月还没有手记",
                    style = ShoujiType.caption,
                    color = colors.inkFaint,
                )
            }
            MonthArrow(left = false, onClick = { month = month.plusMonths(1) })
        }
        Spacer(Modifier.height(12.dp))
        Row(Modifier.fillMaxWidth()) {
            NoteCalendar.WEEKDAY_LABELS.forEach { label ->
                Text(
                    text = label,
                    modifier = Modifier.weight(1f),
                    textAlign = TextAlign.Center,
                    style = ShoujiType.caption.copy(fontWeight = FontWeight.SemiBold),
                    color = colors.inkFaint,
                )
            }
        }
        Spacer(Modifier.height(5.dp))
        Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
            grid.chunked(7).forEach { week ->
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(3.dp)) {
                    week.forEach { date ->
                        Box(Modifier.weight(1f).height(46.dp)) {
                            if (date != null) {
                                CalendarDayCell(
                                    date = date,
                                    count = counts[date] ?: 0,
                                    isToday = date == today,
                                    onPick = onPick,
                                )
                            }
                        }
                    }
                }
            }
        }
        Spacer(Modifier.height(10.dp))
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            Box(Modifier.size(5.dp).background(colors.accent, CircleShape))
            Spacer(Modifier.width(6.dp))
            Text(
                text = "圆点代表这一天有手记 · 全年可前后翻月",
                style = ShoujiType.caption.copy(lineHeight = 17.sp),
                color = colors.inkFaint,
                modifier = Modifier.weight(1f),
            )
        }
    }
}

@Composable
private fun CalendarDayCell(
    date: LocalDate,
    count: Int,
    isToday: Boolean,
    onPick: (LocalDate) -> Unit,
) {
    val colors = ShoujiTheme.colors
    val hasNotes = count > 0
    val source = remember(date) { MutableInteractionSource() }
    val shape = RoundedCornerShape(14.dp)
    val bg = when {
        hasNotes && isToday -> colors.accent.copy(alpha = if (colors.isDark) 0.24f else 0.14f)
        hasNotes -> colors.cardSoft.copy(alpha = if (colors.isDark) 0.85f else 0.90f)
        isToday -> colors.accent.copy(alpha = if (colors.isDark) 0.12f else 0.07f)
        else -> Color.Transparent
    }
    val ink = when {
        hasNotes -> colors.ink
        isToday -> colors.accent
        else -> colors.inkFaint.copy(alpha = 0.50f)
    }
    val accent = if (colors.isDark) colors.accent else colors.accent.ensureWhiteTextContrast()
    Box(
        Modifier
            .fillMaxSize()
            .clip(shape)
            .background(bg)
            .then(
                if (isToday) Modifier.border(1.dp, accent.copy(alpha = 0.50f), shape) else Modifier,
            )
            .clickable(
                interactionSource = source,
                indication = null,
                enabled = hasNotes,
                role = Role.Button,
                onClickLabel = "查看 ${date.monthValue}月${date.dayOfMonth}日 的手记",
            ) { onPick(date) }
            .semantics {
                contentDescription = "${date.monthValue}月${date.dayOfMonth}日，" +
                    (if (hasNotes) "$count 篇手记" else "没有手记") +
                    if (isToday) "，今天" else ""
            },
        contentAlignment = Alignment.Center,
    ) {
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Text(
                text = date.dayOfMonth.toString(),
                style = ShoujiType.numeric.copy(fontSize = 16.sp, lineHeight = 18.sp),
                color = ink,
            )
            Spacer(Modifier.height(2.dp))
            if (hasNotes) {
                Box(Modifier.size(5.dp).background(accent, CircleShape))
            } else {
                Spacer(Modifier.height(5.dp))
            }
        }
    }
}

@Composable
private fun MonthArrow(left: Boolean, onClick: () -> Unit) {
    val colors = ShoujiTheme.colors
    val source = remember { MutableInteractionSource() }
    val label = if (left) "上个月" else "下个月"
    Box(
        Modifier
            .size(38.dp)
            .clip(CircleShape)
            .background(colors.cardSoft)
            .clickable(
                interactionSource = source,
                indication = null,
                role = Role.Button,
                onClickLabel = label,
                onClick = onClick,
            )
            .semantics { contentDescription = label },
        contentAlignment = Alignment.Center,
    ) {
        Icon(
            imageVector = ShoujiIcons.ChevronRight,
            contentDescription = null,
            tint = colors.inkSoft,
            modifier = Modifier.size(18.dp).rotate(if (left) 180f else 0f),
        )
    }
}
