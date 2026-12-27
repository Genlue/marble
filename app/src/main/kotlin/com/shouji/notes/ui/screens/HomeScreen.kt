package com.shouji.notes.ui.screens

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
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
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.shouji.notes.R
import com.shouji.notes.HomeFilter
import com.shouji.notes.ShoujiUiState
import com.shouji.notes.ShoujiViewModel
import com.shouji.notes.SnackbarMessage
import com.shouji.notes.core.Note
import com.shouji.notes.ui.components.AccentTag
import com.shouji.notes.ui.components.AmbientBackground
import com.shouji.notes.ui.components.GlassFilterChip
import com.shouji.notes.ui.components.GlassIconButton
import com.shouji.notes.ui.components.GlassPillButton
import com.shouji.notes.ui.components.GlassSheet
import com.shouji.notes.ui.components.GlassSurface
import com.shouji.notes.ui.components.NoteArtwork
import com.shouji.notes.ui.components.NotePaper
import com.shouji.notes.ui.components.PressableRow
import com.shouji.notes.ui.components.PyramidTopVeil
import com.shouji.notes.ui.components.ShoujiIcons
import com.shouji.notes.ui.components.SnackbarHost
import com.shouji.notes.ui.components.TopVeilHomeHeight
import com.shouji.notes.ui.theme.ShoujiTheme
import com.shouji.notes.ui.theme.ShoujiType
import com.shouji.notes.ui.theme.ensureWhiteTextContrast
import com.shouji.notes.ui.util.Formatters
import top.yukonga.miuix.kmp.blur.layerBackdrop
import top.yukonga.miuix.kmp.blur.rememberLayerBackdrop

@Composable
fun HomeScreen(
    state: ShoujiUiState,
    viewModel: ShoujiViewModel,
) {
    val colors = ShoujiTheme.colors
    val backdrop = rememberLayerBackdrop()
    val now = remember { System.currentTimeMillis() }
    val published = state.published
    val drafts = state.drafts
    var showFilterSheet by remember { mutableStateOf(false) }
    val filtered = remember(published, state.filter) {
        when (state.filter) {
            HomeFilter.ALL -> published
            HomeFilter.FAVORITES -> published.filter { it.isFavorite }
            HomeFilter.PHOTO -> published.filter { it.images.isNotEmpty() }
            HomeFilter.TEXT -> published.filter { it.body.isNotBlank() }
        }
    }

    Box(Modifier.fillMaxSize()) {
        // Everything inside this layer is sampled by the GlassUI chrome above.
        Box(Modifier.fillMaxSize().layerBackdrop(backdrop)) {
            AmbientBackground()
            BoxWithConstraints(Modifier.fillMaxSize(), contentAlignment = Alignment.TopCenter) {
                val maxContentWidth = 312.dp
                Box(
                    Modifier
                        .fillMaxSize()
                        .statusBarsPadding()
                        .navigationBarsPadding()
                        .padding(horizontal = 18.dp),
                    contentAlignment = Alignment.TopCenter,
                ) {
                    LazyColumn(
                        modifier = Modifier.fillMaxSize().widthIn(max = 560.dp),
                        contentPadding = PaddingValues(top = 74.dp, bottom = 112.dp),
                        verticalArrangement = Arrangement.spacedBy(16.dp),
                    ) {
                        item(key = "hero") {
                            HomeHero(
                                now = now,
                                count = published.size,
                                imageCount = published.sumOf { it.images.size },
                                compact = published.isEmpty(),
                            )
                        }
                        if (state.filter == HomeFilter.ALL && drafts.isNotEmpty()) {
                            item(key = "drafts") {
                                DraftBanner(drafts = drafts, onClick = { viewModel.openDraft(drafts.maxByOrNull { it.updatedAt }!!.id) })
                            }
                        }
                        if (published.isEmpty()) {
                            item(key = "empty") {
                                EmptyHome(onStart = viewModel::openComposer)
                            }
                        } else if (filtered.isEmpty()) {
                            item(key = "filter-empty") {
                                FilterEmpty(filter = state.filter)
                            }
                        } else {
                            val grouped = filtered.groupBy { Formatters.monthKey(it.createdAt) }
                            grouped.forEach { (monthKey, notes) ->
                                item(key = "month-$monthKey") {
                                    MonthHeader(title = Formatters.monthTitle(notes.first().createdAt), count = notes.size)
                                }
                                items(notes, key = { it.id }) { note ->
                                    HomeNoteCard(note = note, onClick = { viewModel.openDetail(note.id) })
                                }
                            }
                            item(key = "closing") {
                                Text(
                                    text = "愿每一个普通的日子，都有迹可循。",
                                    style = TextStyleItalic,
                                    color = colors.inkFaint,
                                    textAlign = TextAlign.Center,
                                    modifier = Modifier.fillMaxWidth().padding(top = 10.dp, bottom = 12.dp),
                                )
                            }
                        }
                    }
                }
            }
        }

        PyramidTopVeil(
            backdrop = backdrop,
            height = TopVeilHomeHeight,
            modifier = Modifier.align(Alignment.TopCenter),
        )

        HomeTopChrome(
            state = state,
            backdrop = backdrop,
            onSearch = viewModel::openSearch,
            onSettings = viewModel::openSettings,
            onOpenFilter = { showFilterSheet = true },
            modifier = Modifier.align(Alignment.TopCenter),
        )

        GlassPillButton(
            text = "写手记",
            icon = ShoujiIcons.Plus,
            onClick = viewModel::openComposer,
            backdrop = backdrop,
            modifier = Modifier.align(Alignment.BottomCenter).navigationBarsPadding().padding(bottom = 16.dp),
            tint = colors.accent.copy(alpha = if (colors.isDark) 0.92f else 0.90f),
            contentColor = colors.onAccent,
            height = 56.dp,
            horizontalPadding = 25.dp,
            textStyle = ShoujiType.button.copy(fontSize = 15.5.sp, letterSpacing = 0.8.sp),
        )

        SnackbarMessageHost(
            message = state.snackbar,
            backdrop = backdrop,
            onDismiss = viewModel::dismissSnackbar,
            onAction = viewModel::onSnackbarAction,
            modifier = Modifier.align(Alignment.BottomCenter).navigationBarsPadding().padding(bottom = 82.dp, start = 18.dp, end = 18.dp),
        )
    }

    if (showFilterSheet) {
        HomeFilterSheet(
            selected = state.filter,
            backdrop = backdrop,
            onSelect = {
                viewModel.setFilter(it)
                showFilterSheet = false
            },
            onDismiss = { showFilterSheet = false },
        )
    }
}

private val TextStyleItalic = ShoujiType.italic.copy(fontSize = 13.sp, lineHeight = 20.sp)

@Composable
private fun HomeTopChrome(
    state: ShoujiUiState,
    backdrop: top.yukonga.miuix.kmp.blur.Backdrop,
    onSearch: () -> Unit,
    onSettings: () -> Unit,
    onOpenFilter: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = ShoujiTheme.colors
    val selectedFilter = state.filter
    val filterSelected = selectedFilter != HomeFilter.ALL
    Row(
        modifier
            .fillMaxWidth()
            .statusBarsPadding()
            .padding(horizontal = 16.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.Center,
    ) {
        Row(Modifier.weight(1f).widthIn(max = 560.dp), verticalAlignment = Alignment.CenterVertically) {
            GlassSurface(
                backdrop = backdrop,
                shape = CircleShape,
                strong = true,
                modifier = Modifier.height(44.dp),
                contentPadding = PaddingValues(horizontal = 10.dp),
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Image(
                        painter = painterResource(R.drawable.ic_app_mark),
                        contentDescription = null,
                        modifier = Modifier.size(26.dp).clip(RoundedCornerShape(8.dp)),
                    )
                    Spacer(Modifier.width(7.dp))
                    Text("手记", style = ShoujiType.sectionTitle.copy(fontSize = 19.sp, fontWeight = FontWeight.Bold), color = colors.glassInk)
                }
            }
            Spacer(Modifier.weight(1f))
            GlassSurface(
                backdrop = backdrop,
                shape = CircleShape,
                tint = if (filterSelected) colors.accent.ensureWhiteTextContrast().copy(alpha = 0.94f) else null,
                strong = true,
                interactive = true,
                onClick = onOpenFilter,
                onClickLabel = "筛选：${selectedFilter.label}",
                modifier = Modifier.height(42.dp),
                contentPadding = PaddingValues(horizontal = 12.dp),
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    if (!filterSelected) {
                        Box(Modifier.size(6.dp).background(colors.accent, CircleShape))
                        Spacer(Modifier.width(6.dp))
                    }
                    Text(
                        text = selectedFilter.label,
                        style = ShoujiType.label.copy(fontWeight = FontWeight.SemiBold, fontSize = 13.sp),
                        color = if (filterSelected) colors.onAccent else colors.glassInk,
                        maxLines = 1,
                    )
                    Spacer(Modifier.width(3.dp))
                    Icon(
                        imageVector = ShoujiIcons.ChevronDown,
                        contentDescription = null,
                        tint = if (filterSelected) colors.onAccent else colors.glassInkSoft,
                        modifier = Modifier.size(15.dp),
                    )
                }
            }
            Spacer(Modifier.width(8.dp))
            GlassIconButton(
                icon = ShoujiIcons.Search,
                contentDescription = "搜索手记",
                onClick = onSearch,
                backdrop = backdrop,
                size = 44.dp,
                iconSize = 20.dp,
            )
            Spacer(Modifier.width(8.dp))
            GlassIconButton(
                icon = ShoujiIcons.Tune,
                contentDescription = "设置",
                onClick = onSettings,
                backdrop = backdrop,
                size = 44.dp,
                iconSize = 20.dp,
            )
        }
    }
}

@Composable
private fun HomeFilterSheet(
    selected: HomeFilter,
    backdrop: top.yukonga.miuix.kmp.blur.Backdrop,
    onSelect: (HomeFilter) -> Unit,
    onDismiss: () -> Unit,
) {
    val colors = ShoujiTheme.colors
    val accentInk = if (colors.isDark) colors.accent else colors.accent.ensureWhiteTextContrast()
    GlassSheet(backdrop = backdrop, onDismiss = onDismiss) {
        Text("此刻想看哪些手记？", style = ShoujiType.sectionTitle.copy(fontSize = 22.sp), color = colors.ink)
        Spacer(Modifier.height(5.dp))
        Text("只看你此刻想翻的那一部分，其余的都还在。", style = ShoujiType.bodySmall, color = colors.inkSoft)
        Spacer(Modifier.height(14.dp))
        HomeFilter.entries.forEach { filter ->
            val isSelected = filter == selected
            val (description, icon) = when (filter) {
                HomeFilter.ALL -> "所有已经收进手记的片刻" to ShoujiIcons.Bookmark
                HomeFilter.FAVORITES -> "点亮过小红心的手记" to ShoujiIcons.HeartFilled
                HomeFilter.PHOTO -> "有照片陪你说话的手记" to ShoujiIcons.Image
                HomeFilter.TEXT -> "至少写下一段文字的手记" to ShoujiIcons.Pencil
            }
            PressableRow(
                onClick = { onSelect(filter) },
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = 3.dp)
                    .clip(RoundedCornerShape(20.dp))
                    .background(if (isSelected) colors.accent.copy(alpha = if (colors.isDark) 0.20f else 0.11f) else Color.Transparent)
                    .padding(horizontal = 12.dp, vertical = 10.dp),
            ) {
                Box(
                    Modifier
                        .size(38.dp)
                        .clip(CircleShape)
                        .background(if (isSelected) colors.accent.copy(alpha = 0.18f) else colors.cardSoft.copy(alpha = 0.72f)),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(icon, null, tint = if (isSelected) accentInk else colors.inkSoft, modifier = Modifier.size(18.dp))
                }
                Spacer(Modifier.width(11.dp))
                Column(Modifier.weight(1f)) {
                    Text(
                        filter.label,
                        style = ShoujiType.label.copy(fontWeight = FontWeight.SemiBold, fontSize = 14.5.sp),
                        color = if (isSelected) accentInk else colors.ink,
                    )
                    Spacer(Modifier.height(2.dp))
                    Text(description, style = ShoujiType.caption.copy(lineHeight = 17.sp), color = colors.ink.copy(alpha = 0.70f))
                }
                if (isSelected) {
                    Box(
                        Modifier.size(24.dp).clip(CircleShape).background(colors.accent.copy(alpha = 0.16f)),
                        contentAlignment = Alignment.Center,
                    ) {
                        Icon(ShoujiIcons.Check, "已选择", tint = accentInk, modifier = Modifier.size(14.dp))
                    }
                } else {
                    Icon(ShoujiIcons.ChevronRight, null, tint = colors.inkFaint, modifier = Modifier.size(17.dp))
                }
            }
        }
        Spacer(Modifier.height(4.dp))
    }
}

@Composable
private fun HomeHero(now: Long, count: Int, imageCount: Int, compact: Boolean) {
    val colors = ShoujiTheme.colors
    Box(Modifier.fillMaxWidth().padding(top = if (compact) 0.dp else 6.dp, bottom = 2.dp)) {
        Column(Modifier.fillMaxWidth().padding(end = 64.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Box(Modifier.width(20.dp).height(1.5.dp).background(colors.accent, CircleShape))
                Spacer(Modifier.width(8.dp))
                Text(
                    text = Formatters.dateLong(now),
                    style = ShoujiType.micro.copy(fontSize = 10.sp, letterSpacing = 1.0.sp),
                    color = colors.inkSoft,
                )
            }
            Spacer(Modifier.height(if (compact) 9.dp else 14.dp))
            Text(
                text = if (compact) "把日子记成故事。" else "把日子，\n记成故事。",
                style = if (compact) ShoujiType.display.copy(fontSize = 28.sp, lineHeight = 37.sp, letterSpacing = 0.sp) else ShoujiType.display,
                color = colors.ink,
            )
            Spacer(Modifier.height(if (compact) 9.dp else 13.dp))
            Text(
                text = if (count == 0) {
                    "照片不必完美，文字也不用工整。\n你只管随手记，排版交给手记。"
                } else {
                    "照片不必完美，文字也不用工整。\n手记替你，把此刻排得刚刚好。"
                },
                style = ShoujiType.bodySmall.copy(lineHeight = 23.sp),
                color = colors.inkSoft,
            )
            if (count > 0) {
                Spacer(Modifier.height(15.dp))
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Box(Modifier.clip(CircleShape).background(colors.accent.copy(alpha = 0.11f)).padding(horizontal = 10.dp, vertical = 5.dp)) {
                        Text("已收录 $count 篇", style = ShoujiType.caption.copy(fontWeight = FontWeight.SemiBold), color = colors.accent)
                    }
                    Spacer(Modifier.width(8.dp))
                    Text("$imageCount 张照片 · 都在本机", style = ShoujiType.caption, color = colors.inkFaint)
                }
            }
        }
        SealMark(Modifier.align(Alignment.TopEnd).padding(top = if (compact) 28.dp else 34.dp, end = 2.dp))
    }
}

@Composable
private fun SealMark(modifier: Modifier = Modifier) {
    val colors = ShoujiTheme.colors
    Box(modifier.size(58.dp), contentAlignment = Alignment.Center) {
        Box(
            Modifier
                .size(54.dp)
                .rotate(-7f)
                .clip(RoundedCornerShape(16.dp))
                .background(colors.accent.copy(alpha = if (colors.isDark) 0.24f else 0.12f))
                .border(1.2.dp, colors.accent.copy(alpha = 0.42f), RoundedCornerShape(16.dp)),
            contentAlignment = Alignment.Center,
        ) {
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Text(
                    "记",
                    style = androidx.compose.ui.text.TextStyle(
                        fontFamily = FontFamily.Serif,
                        fontWeight = FontWeight.Bold,
                        fontSize = 23.sp,
                        lineHeight = 26.sp,
                    ),
                    color = colors.accent,
                )
                Text("SJ", style = ShoujiType.micro.copy(fontSize = 7.sp, letterSpacing = 1.4.sp), color = colors.accent.copy(alpha = 0.78f))
            }
        }
        Icon(
            imageVector = ShoujiIcons.Sparkles,
            contentDescription = null,
            tint = colors.accent.copy(alpha = 0.8f),
            modifier = Modifier.align(Alignment.BottomEnd).size(19.dp).rotate(8f),
        )
    }
}

@Composable
private fun DraftBanner(drafts: List<Note>, onClick: () -> Unit) {
    val colors = ShoujiTheme.colors
    val latest = drafts.maxByOrNull { it.updatedAt } ?: return
    val shape = RoundedCornerShape(22.dp)
    PressableRow(
        onClick = onClick,
        modifier = Modifier
            .fillMaxWidth()
            .clip(shape)
            .background(colors.accent.copy(alpha = if (colors.isDark) 0.18f else 0.11f))
            .border(1.dp, colors.accent.copy(alpha = 0.20f), shape)
            .padding(horizontal = 15.dp, vertical = 13.dp),
    ) {
        Box(
            Modifier.size(40.dp).clip(CircleShape).background(colors.accent.copy(alpha = 0.16f)),
            contentAlignment = Alignment.Center,
        ) {
            Icon(ShoujiIcons.Pencil, null, tint = colors.accent, modifier = Modifier.size(18.dp))
        }
        Spacer(Modifier.width(12.dp))
        Column(Modifier.weight(1f)) {
            Text(
                text = if (drafts.size == 1) "有一篇草稿还没写完" else "有 ${drafts.size} 篇草稿还没写完",
                style = ShoujiType.label.copy(fontWeight = FontWeight.SemiBold),
                color = colors.ink,
            )
            Spacer(Modifier.height(2.dp))
            Text(
                text = "最近编辑 · ${latest.title.take(16)}",
                style = ShoujiType.caption,
                color = colors.inkSoft,
                maxLines = 1,
            )
        }
        Icon(ShoujiIcons.ChevronRight, null, tint = colors.inkSoft, modifier = Modifier.size(18.dp))
    }
}

@Composable
private fun MonthHeader(title: String, count: Int) {
    val colors = ShoujiTheme.colors
    Row(
        Modifier.fillMaxWidth().padding(top = 6.dp, start = 2.dp, end = 2.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(title, style = ShoujiType.sectionTitle.copy(fontSize = 20.sp), color = colors.ink)
        Spacer(Modifier.width(9.dp))
        Box(Modifier.width(22.dp).height(1.dp).background(colors.inkFaint.copy(alpha = 0.45f)))
        Spacer(Modifier.weight(1f))
        Text("$count 篇", style = ShoujiType.caption, color = colors.inkFaint)
    }
}

@Composable
private fun HomeNoteCard(note: Note, onClick: () -> Unit) {
    val source = remember { MutableInteractionSource() }
    NotePaper(
        note = note,
        modifier = Modifier
            .fillMaxWidth()
            .clickable(
                interactionSource = source,
                indication = null,
                onClickLabel = "打开手记：${note.title}",
                onClick = onClick,
            ),
    ) {
        NoteArtwork(
            note = note,
            compact = true,
            onImageClick = { onClick() },
        )
    }
}

@Composable
private fun EmptyHome(onStart: () -> Unit) {
    val colors = ShoujiTheme.colors
    val shape = RoundedCornerShape(28.dp)
    Column(
        Modifier
            .fillMaxWidth()
            .clip(shape)
            .background(colors.card.copy(alpha = if (colors.isDark) 0.72f else 0.76f))
            .border(1.dp, colors.hairline.copy(alpha = 0.8f), shape)
            .padding(horizontal = 22.dp, vertical = 20.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        EmptyIllustration()
        Spacer(Modifier.height(13.dp))
        Text("第一张照片，会是什么颜色？", style = ShoujiType.sectionTitle.copy(fontSize = 20.sp, lineHeight = 28.sp, fontWeight = FontWeight.SemiBold), color = colors.ink, textAlign = TextAlign.Center)
        Spacer(Modifier.height(7.dp))
        Text(
            "放几张照片，随手写几句。\n标题、配色和版式，交给手记。",
            style = ShoujiType.bodySmall.copy(fontSize = 13.sp, lineHeight = 22.sp),
            color = colors.inkSoft,
            textAlign = TextAlign.Center,
        )
        Spacer(Modifier.height(12.dp))
        Row(
            Modifier
                .clip(CircleShape)
                .background(colors.accent.copy(alpha = 0.11f))
                .clickable(interactionSource = remember { MutableInteractionSource() }, indication = null, onClick = onStart)
                .padding(horizontal = 13.dp, vertical = 7.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Icon(ShoujiIcons.Plus, null, tint = colors.accent, modifier = Modifier.size(14.dp))
            Spacer(Modifier.width(5.dp))
            Text("写下第一篇", style = ShoujiType.caption.copy(fontWeight = FontWeight.SemiBold, fontSize = 12.sp), color = colors.accent)
        }
    }
}

@Composable
private fun EmptyIllustration() {
    val colors = ShoujiTheme.colors
    // Two layered paper cards + washi tape, a tiny still-life for the blank page.
    Box(Modifier.width(142.dp).height(98.dp), contentAlignment = Alignment.Center) {
        Box(
            Modifier
                .align(Alignment.Center)
                .offset(x = 11.dp, y = 4.dp)
                .rotate(7f)
                .size(72.dp, 82.dp)
                .clip(RoundedCornerShape(10.dp))
                .background(colors.sage.copy(alpha = if (colors.isDark) 0.35f else 0.32f)),
        )
        Box(
            Modifier
                .align(Alignment.Center)
                .offset(x = (-9).dp, y = 1.dp)
                .rotate(-5f)
                .size(76.dp, 86.dp)
                .clip(RoundedCornerShape(10.dp))
                .background(Color(0xFFFFFBF5))
                .border(2.dp, Color.White, RoundedCornerShape(10.dp))
                .padding(5.dp),
        ) {
            Box(
                Modifier
                    .fillMaxSize()
                    .clip(RoundedCornerShape(6.dp))
                    .background(
                        Brush.linearGradient(
                            listOf(
                                colors.apricot.copy(alpha = 0.90f),
                                colors.accent.copy(alpha = 0.78f),
                                colors.lilac.copy(alpha = 0.76f),
                            ),
                        ),
                    ),
                contentAlignment = Alignment.Center,
            ) {
                Icon(ShoujiIcons.Image, null, tint = Color.White.copy(alpha = 0.94f), modifier = Modifier.size(22.dp))
            }
        }
        Box(
            Modifier
                .align(Alignment.TopCenter)
                .offset(x = 1.dp, y = 2.dp)
                .rotate(-9f)
                .width(40.dp)
                .height(11.dp)
                .clip(RoundedCornerShape(2.dp))
                .background(colors.sage.copy(alpha = 0.64f)),
        )
        Box(
            Modifier
                .align(Alignment.BottomEnd)
                .offset(x = (-5).dp, y = (-4).dp)
                .size(30.dp)
                .clip(CircleShape)
                .background(colors.accent)
                .border(2.dp, colors.canvas, CircleShape),
            contentAlignment = Alignment.Center,
        ) {
            Icon(ShoujiIcons.Pencil, null, tint = Color.White, modifier = Modifier.size(13.dp))
        }
        Icon(
            ShoujiIcons.Sparkles,
            null,
            tint = colors.accent.copy(alpha = 0.85f),
            modifier = Modifier.align(Alignment.TopStart).offset(x = 8.dp, y = 9.dp).size(18.dp).rotate(-7f),
        )
    }
}

@Composable
private fun FilterEmpty(filter: HomeFilter) {
    val colors = ShoujiTheme.colors
    val (title, caption, icon) = when (filter) {
        HomeFilter.FAVORITES -> Triple("还没有收藏的手记", "在手记里点亮小红心，\n喜欢的片刻就会留在这里。", ShoujiIcons.Heart)
        HomeFilter.PHOTO -> Triple("还没有带照片的手记", "把一张照片放进来，\n让画面替你说话。", ShoujiIcons.Image)
        HomeFilter.TEXT -> Triple("还没有纯文字手记", "不配图也可以，\n随手写下此刻的心情。", ShoujiIcons.Pencil)
        HomeFilter.ALL -> Triple("这里还空着", "写下第一篇手记吧。", ShoujiIcons.Bookmark)
    }
    Column(
        Modifier.fillMaxWidth().padding(top = 28.dp, bottom = 28.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Box(
            Modifier.size(66.dp).clip(CircleShape).background(colors.card.copy(alpha = 0.72f)).border(1.dp, colors.hairline, CircleShape),
            contentAlignment = Alignment.Center,
        ) {
            Icon(icon, null, tint = colors.accent.copy(alpha = 0.85f), modifier = Modifier.size(28.dp))
        }
        Spacer(Modifier.height(16.dp))
        Text(title, style = ShoujiType.sectionTitle.copy(fontSize = 20.sp), color = colors.ink)
        Spacer(Modifier.height(8.dp))
        Text(caption, style = ShoujiType.bodySmall, color = colors.inkSoft, textAlign = TextAlign.Center)
    }
}

@Composable
internal fun SnackbarMessageHost(
    message: SnackbarMessage?,
    backdrop: top.yukonga.miuix.kmp.blur.Backdrop?,
    onDismiss: (Long) -> Unit,
    onAction: (SnackbarMessage) -> Unit,
    modifier: Modifier = Modifier,
) {
    SnackbarHost(
        message = message,
        backdrop = backdrop,
        onDismiss = onDismiss,
        onAction = onAction,
        modifier = modifier,
    )
}
