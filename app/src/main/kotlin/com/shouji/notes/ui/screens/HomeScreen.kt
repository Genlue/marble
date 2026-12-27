package com.shouji.notes.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.EnterTransition
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleOut
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.boundsInRoot
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.sp
import com.shouji.notes.R
import com.shouji.notes.HomeFilter
import com.shouji.notes.ShoujiUiState
import com.shouji.notes.ShoujiViewModel
import com.shouji.notes.SnackbarMessage
import com.shouji.notes.core.HomeCopyPresets
import com.shouji.notes.core.Note
import com.shouji.notes.core.NoteFeed
import com.shouji.notes.core.UpdateState
import com.shouji.notes.core.titleOrPlaceholder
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
import com.shouji.notes.ui.components.SolidSheetButton
import com.shouji.notes.ui.components.TopVeilHomeHeight
import com.shouji.notes.ui.theme.ShoujiTheme
import com.shouji.notes.ui.theme.ShoujiType
import com.shouji.notes.ui.theme.ensureWhiteTextContrast
import com.shouji.notes.ui.util.Formatters
import top.yukonga.miuix.kmp.blur.layerBackdrop
import top.yukonga.miuix.kmp.blur.rememberLayerBackdrop
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlin.math.roundToInt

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
    val pendingUpdate = state.update
    val pendingRelease = (pendingUpdate as? UpdateState.Available)?.release
        ?: (pendingUpdate as? UpdateState.ReadyToInstall)?.release
    val updateReady = pendingUpdate is UpdateState.ReadyToInstall
    var showCopySheet by remember { mutableStateOf(false) }
    var showFilterMenu by remember { mutableStateOf(false) }
    var filterBounds by remember { mutableStateOf<Rect?>(null) }
    val feedListState = rememberLazyListState()
    val filtered = remember(published, state.filter) {
        when (state.filter) {
            HomeFilter.ALL -> published
            HomeFilter.FAVORITES -> published.filter { it.isFavorite }
            HomeFilter.PHOTO -> published.filter { it.images.isNotEmpty() }
            HomeFilter.TEXT -> published.filter { it.body.isNotBlank() }
        }
    }
    // Reveal the archive a page at a time; changing the filter starts a fresh first page.
    var visibleLimit by rememberSaveable(state.filter) { mutableIntStateOf(NoteFeed.PAGE_SIZE) }
    val monthSections = remember(filtered, visibleLimit) {
        NoteFeed.sections(
            notes = filtered,
            limit = visibleLimit,
            monthKey = Formatters::monthKey,
            monthTitle = Formatters::monthTitle,
        )
    }
    val shownCount = remember(monthSections) { monthSections.sumOf { it.notes.size } }
    val hasMore = shownCount < filtered.size
    val nearFeedEnd by remember {
        derivedStateOf {
            val info = feedListState.layoutInfo
            val last = info.visibleItemsInfo.lastOrNull()?.index ?: -1
            info.totalItemsCount > 0 && last >= info.totalItemsCount - 3
        }
    }
    LaunchedEffect(nearFeedEnd, hasMore, state.filter, filtered.size, visibleLimit) {
        if (nearFeedEnd && hasMore) {
            visibleLimit = NoteFeed.nextLimit(visibleLimit, filtered.size)
        }
    }

    Box(Modifier.fillMaxSize()) {
        // Everything inside this layer is sampled by the GlassUI chrome above.
        Box(Modifier.fillMaxSize().layerBackdrop(backdrop)) {
            AmbientBackground()
            Box(
                Modifier
                    .fillMaxSize()
                    .statusBarsPadding()
                    .navigationBarsPadding()
                    .padding(horizontal = 18.dp),
                contentAlignment = Alignment.TopCenter,
            ) {
                    LazyColumn(
                        state = feedListState,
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
                                title = state.homeTitle,
                                subtitle = state.homeSubtitle,
                                onEditCopy = { showCopySheet = true },
                            )
                        }
                        if (pendingRelease != null) {
                            item(key = "update") {
                                UpdateBanner(
                                    versionName = pendingRelease.versionName,
                                    ready = updateReady,
                                    onClick = viewModel::openSettings,
                                )
                            }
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
                            monthSections.forEach { section ->
                                item(key = "month-${section.key}") {
                                    MonthHeader(title = section.title, count = section.total)
                                }
                                items(section.notes, key = { it.id }) { note ->
                                    HomeNoteCard(note = note, onClick = { viewModel.openDetail(note.id) })
                                }
                            }
                            if (hasMore) {
                                item(key = "load-more") {
                                    LoadMoreFooter(
                                        shown = shownCount,
                                        total = filtered.size,
                                        backdrop = backdrop,
                                        onLoadMore = { visibleLimit = NoteFeed.nextLimit(visibleLimit, filtered.size) },
                                    )
                                }
                            } else {
                                item(key = "closing") {
                                    Column(
                                        Modifier.fillMaxWidth().padding(top = 10.dp, bottom = 12.dp),
                                        horizontalAlignment = Alignment.CenterHorizontally,
                                    ) {
                                        Text(
                                            text = "愿每一个普通的日子，都有迹可循。",
                                            style = TextStyleItalic,
                                            color = colors.inkFaint,
                                            textAlign = TextAlign.Center,
                                        )
                                        if (filtered.size > NoteFeed.PAGE_SIZE) {
                                            Spacer(Modifier.height(6.dp))
                                            Text(
                                                text = "已按月份归档 ${filtered.size} 篇",
                                                style = ShoujiType.caption.copy(fontSize = 11.sp),
                                                color = colors.inkFaint,
                                                textAlign = TextAlign.Center,
                                            )
                                        }
                                    }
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
            filterOpen = showFilterMenu,
            onSearch = viewModel::openSearch,
            onSettings = viewModel::openSettings,
            onOpenFilter = { showFilterMenu = !showFilterMenu },
            onFilterBounds = { filterBounds = it },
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

        filterBounds?.let { anchor ->
            FilterCapsuleMenu(
                visible = showFilterMenu,
                selected = state.filter,
                backdrop = backdrop,
                anchor = anchor,
                onSelect = {
                    viewModel.setFilter(it)
                    showFilterMenu = false
                },
                onDismiss = { showFilterMenu = false },
            )
        }
    }

    if (showCopySheet) {
        HomeCopySheet(
            backdrop = backdrop,
            title = state.homeTitle,
            subtitle = state.homeSubtitle,
            onSave = { title, subtitle ->
                viewModel.setHomeCopy(title, subtitle)
                showCopySheet = false
            },
            onDismiss = { showCopySheet = false },
        )
    }
}

private val TextStyleItalic = ShoujiType.italic.copy(fontSize = 13.sp, lineHeight = 20.sp)

@Composable
private fun HomeTopChrome(
    state: ShoujiUiState,
    backdrop: top.yukonga.miuix.kmp.blur.Backdrop,
    filterOpen: Boolean,
    onSearch: () -> Unit,
    onSettings: () -> Unit,
    onOpenFilter: () -> Unit,
    onFilterBounds: (Rect) -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = ShoujiTheme.colors
    val selectedFilter = state.filter
    val filterSelected = selectedFilter != HomeFilter.ALL
    val chevronRotation by animateFloatAsState(
        targetValue = if (filterOpen) 180f else 0f,
        animationSpec = spring(dampingRatio = Spring.DampingRatioHighBouncy, stiffness = Spring.StiffnessMediumLow),
        label = "filterChevron",
    )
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
                    Text("Marble", style = ShoujiType.sectionTitle.copy(fontSize = 19.sp, fontWeight = FontWeight.Bold), color = colors.glassInk)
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
                // Same 44dp height as every other capsule in the top row.
                modifier = Modifier.height(44.dp).onGloballyPositioned { onFilterBounds(it.boundsInRoot()) },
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
                        modifier = Modifier.size(15.dp).graphicsLayer { rotationZ = chevronRotation },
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
private fun FilterCapsuleMenu(
    visible: Boolean,
    selected: HomeFilter,
    backdrop: top.yukonga.miuix.kmp.blur.Backdrop,
    anchor: Rect,
    onSelect: (HomeFilter) -> Unit,
    onDismiss: () -> Unit,
) {
    val colors = ShoujiTheme.colors
    val density = LocalDensity.current
    val configuration = LocalConfiguration.current
    val screenWidthPx = with(density) { configuration.screenWidthDp.dp.toPx() }
    val marginPx = with(density) { 16.dp.toPx() }
    val gapPx = with(density) { 8.dp.toPx() }
    val itemHeight = 44.dp
    val itemHeightPx = with(density) { itemHeight.toPx() }
    val minMenuWidthPx = with(density) { 104.dp.toPx() }
    val menuWidthPx = maxOf(anchor.width, minMenuWidthPx).coerceAtMost(screenWidthPx - marginPx * 2)
    val menuX = (anchor.center.x - menuWidthPx / 2f).coerceIn(marginPx, screenWidthPx - marginPx - menuWidthPx)
    val menuY = anchor.bottom + with(density) { 4.dp.toPx() }
    val items = HomeFilter.entries
    val scrimColor = colors.scrim.copy(alpha = if (colors.isDark) 0.34f else 0.20f)

    BackHandler(enabled = visible, onBack = onDismiss)

    // Anywhere outside the capsules closes the little menu.
    AnimatedVisibility(
        visible = visible,
        enter = fadeIn(tween(160)),
        exit = fadeOut(tween(140)),
        modifier = Modifier.fillMaxSize(),
    ) {
        Box(
            Modifier
                .fillMaxSize()
                .background(scrimColor)
                .clickable(
                    interactionSource = remember { MutableInteractionSource() },
                    indication = null,
                    onClick = onDismiss,
                ),
        )
    }

    Box(
        Modifier
            .offset { IntOffset(menuX.roundToInt(), menuY.roundToInt()) }
            .width(with(density) { menuWidthPx.toDp() }),
    ) {
        AnimatedVisibility(
            visible = visible,
            enter = EnterTransition.None,
            exit = fadeOut(tween(120)) + scaleOut(targetScale = 0.86f, transformOrigin = TransformOrigin(0.5f, 0f)),
        ) {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                items.forEachIndexed { index, filter ->
                    FilterMenuCapsule(
                        filter = filter,
                        selected = filter == selected,
                        index = index,
                        itemHeight = itemHeight,
                        // Every capsule starts at the pill's centre and springs down into place.
                        originOffsetPx = -(anchor.height / 2f + gapPx + itemHeightPx / 2f + index * (itemHeightPx + gapPx)),
                        backdrop = backdrop,
                        onClick = { onSelect(filter) },
                    )
                }
            }
        }
    }
}

@Composable
private fun FilterMenuCapsule(
    filter: HomeFilter,
    selected: Boolean,
    index: Int,
    itemHeight: androidx.compose.ui.unit.Dp,
    originOffsetPx: Float,
    backdrop: top.yukonga.miuix.kmp.blur.Backdrop?,
    onClick: () -> Unit,
) {
    val colors = ShoujiTheme.colors
    val progress = remember { Animatable(0f) }
    val scale = remember { Animatable(0.45f) }
    LaunchedEffect(Unit) {
        delay(index * 45L)
        coroutineScope {
            launch {
                progress.animateTo(
                    targetValue = 1f,
                    animationSpec = spring(dampingRatio = 0.42f, stiffness = 260f),
                )
            }
            launch {
                scale.animateTo(
                    targetValue = 1f,
                    animationSpec = spring(dampingRatio = 0.36f, stiffness = 380f),
                )
            }
        }
    }
    val tint = if (selected) colors.accent.ensureWhiteTextContrast().copy(alpha = 0.94f) else null
    Box(
        Modifier
            .fillMaxWidth()
            .height(itemHeight)
            .graphicsLayer {
                translationY = originOffsetPx * (1f - progress.value)
                scaleX = scale.value
                scaleY = scale.value
                alpha = progress.value.coerceIn(0f, 1f)
            },
    ) {
        GlassSurface(
            backdrop = backdrop,
            shape = CircleShape,
            tint = tint,
            strong = true,
            interactive = true,
            onClick = onClick,
            onClickLabel = "筛选：${filter.label}",
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(horizontal = 12.dp),
        ) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.Center) {
                if (selected) {
                    Icon(ShoujiIcons.Check, null, tint = colors.onAccent, modifier = Modifier.size(14.dp))
                    Spacer(Modifier.width(5.dp))
                }
                Text(
                    text = filter.label,
                    style = ShoujiType.label.copy(fontWeight = FontWeight.SemiBold, fontSize = 13.sp),
                    color = if (selected) colors.onAccent else colors.glassInk,
                    maxLines = 1,
                )
            }
        }
    }
}

@Composable
private fun LoadMoreFooter(
    shown: Int,
    total: Int,
    backdrop: top.yukonga.miuix.kmp.blur.Backdrop,
    onLoadMore: () -> Unit,
) {
    val colors = ShoujiTheme.colors
    Column(
        Modifier.fillMaxWidth().padding(top = 4.dp, bottom = 8.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Text(
            text = "已显示 $shown / $total 篇 · 按月份归档",
            style = ShoujiType.caption,
            color = colors.inkFaint,
            textAlign = TextAlign.Center,
        )
        Spacer(Modifier.height(10.dp))
        GlassPillButton(
            text = "再看 ${minOf(NoteFeed.PAGE_SIZE, total - shown)} 篇",
            icon = ShoujiIcons.ChevronDown,
            onClick = onLoadMore,
            backdrop = backdrop,
            height = 44.dp,
            horizontalPadding = 18.dp,
            textStyle = ShoujiType.buttonSmall,
        )
    }
}

@Composable
private fun HomeHero(
    now: Long,
    count: Int,
    imageCount: Int,
    compact: Boolean,
    title: String,
    subtitle: String,
    onEditCopy: () -> Unit,
) {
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
                Spacer(Modifier.weight(1f))
                val copySource = remember { MutableInteractionSource() }
                Row(
                    Modifier
                        .clip(CircleShape)
                        .background(colors.card.copy(alpha = if (colors.isDark) 0.66f else 0.72f))
                        .clickable(
                            interactionSource = copySource,
                            indication = null,
                            onClickLabel = "修改首页文字",
                            onClick = onEditCopy,
                        )
                        .padding(horizontal = 9.dp, vertical = 5.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Icon(ShoujiIcons.Pencil, null, tint = colors.inkSoft, modifier = Modifier.size(11.dp))
                    Spacer(Modifier.width(4.dp))
                    Text(
                        "改文字",
                        style = ShoujiType.caption.copy(fontSize = 10.5.sp, fontWeight = FontWeight.Medium),
                        color = colors.inkSoft,
                    )
                }
            }
            if (title.isNotBlank()) {
                Spacer(Modifier.height(if (compact) 9.dp else 14.dp))
                Text(
                    text = title,
                    style = if (compact) ShoujiType.display.copy(fontSize = 28.sp, lineHeight = 37.sp, letterSpacing = 0.sp) else ShoujiType.display,
                    color = colors.ink,
                    maxLines = 4,
                    overflow = TextOverflow.Ellipsis,
                )
            }
            if (subtitle.isNotBlank()) {
                Spacer(Modifier.height(if (compact) 9.dp else 13.dp))
                Text(
                    text = subtitle,
                    style = ShoujiType.bodySmall.copy(lineHeight = 23.sp),
                    color = colors.inkSoft,
                )
            }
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
private fun HomeCopySheet(
    backdrop: top.yukonga.miuix.kmp.blur.Backdrop,
    title: String,
    subtitle: String,
    onSave: (String, String) -> Unit,
    onDismiss: () -> Unit,
) {
    val colors = ShoujiTheme.colors
    var editTitle by remember(title, subtitle) { mutableStateOf(title) }
    var editSubtitle by remember(title, subtitle) { mutableStateOf(subtitle) }
    val keyboard = LocalSoftwareKeyboardController.current
    GlassSheet(backdrop = backdrop, onDismiss = onDismiss) {
        Text("首页文字", style = ShoujiType.sectionTitle.copy(fontSize = 22.sp), color = colors.ink)
        Spacer(Modifier.height(5.dp))
        Text(
            text = "换成你自己想看的。点预设可以直接套用，套用后还能接着改；全都留空也可以。",
            style = ShoujiType.caption.copy(lineHeight = 19.sp),
            color = colors.ink.copy(alpha = 0.72f),
        )
        Spacer(Modifier.height(13.dp))
        Row(
            Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            HomeCopyPresets.all.forEach { preset ->
                val selected = editTitle == preset.title && editSubtitle == preset.subtitle
                val source = remember { MutableInteractionSource() }
                val fill = if (selected) colors.accent.ensureWhiteTextContrast() else colors.cardSoft
                Row(
                    Modifier
                        .clip(CircleShape)
                        .background(fill)
                        .clickable(interactionSource = source, indication = null) {
                            editTitle = preset.title
                            editSubtitle = preset.subtitle
                        }
                        .padding(horizontal = 12.dp, vertical = 8.dp),
                ) {
                    Text(
                        text = preset.title.replace("\n", "").take(12),
                        style = ShoujiType.label.copy(fontSize = 12.5.sp, fontWeight = FontWeight.SemiBold),
                        color = if (selected) colors.onAccent else colors.ink,
                        maxLines = 1,
                    )
                }
            }
        }
        Spacer(Modifier.height(15.dp))
        HomeCopyLabel("大标题", "${editTitle.length} / ${HomeCopyPresets.MAX_TITLE_LENGTH}")
        Spacer(Modifier.height(5.dp))
        HomeCopyField(
            value = editTitle,
            onValueChange = { editTitle = it.take(HomeCopyPresets.MAX_TITLE_LENGTH) },
            placeholder = "留空就不显示这一行",
            style = ShoujiType.sectionTitle.copy(fontSize = 19.sp, lineHeight = 27.sp),
            minHeight = 50.dp,
        )
        Spacer(Modifier.height(12.dp))
        HomeCopyLabel("下面两行小字", "${editSubtitle.length} / ${HomeCopyPresets.MAX_SUBTITLE_LENGTH}")
        Spacer(Modifier.height(5.dp))
        HomeCopyField(
            value = editSubtitle,
            onValueChange = { editSubtitle = it.take(HomeCopyPresets.MAX_SUBTITLE_LENGTH) },
            placeholder = "写点想说的话，可以换行",
            style = ShoujiType.bodySmall.copy(fontSize = 14.sp, lineHeight = 23.sp),
            minHeight = 76.dp,
        )
        Spacer(Modifier.height(17.dp))
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            SolidSheetButton(
                text = "恢复默认",
                onClick = {
                    editTitle = HomeCopyPresets.Default.title
                    editSubtitle = HomeCopyPresets.Default.subtitle
                },
                modifier = Modifier.weight(1f),
                filled = false,
            )
            SolidSheetButton(
                text = "保存",
                icon = ShoujiIcons.Check,
                onClick = {
                    keyboard?.hide()
                    onSave(editTitle, editSubtitle)
                },
                modifier = Modifier.weight(1f),
                filled = true,
            )
        }
    }
}

@Composable
private fun HomeCopyLabel(title: String, counter: String) {
    val colors = ShoujiTheme.colors
    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
        Text(title, style = ShoujiType.micro.copy(fontSize = 10.sp, letterSpacing = 0.8.sp), color = colors.inkFaint)
        Spacer(Modifier.weight(1f))
        Text(counter, style = ShoujiType.caption.copy(fontSize = 10.5.sp), color = colors.inkFaint)
    }
}

@Composable
private fun HomeCopyField(
    value: String,
    onValueChange: (String) -> Unit,
    placeholder: String,
    style: androidx.compose.ui.text.TextStyle,
    minHeight: androidx.compose.ui.unit.Dp,
) {
    val colors = ShoujiTheme.colors
    val shape = RoundedCornerShape(18.dp)
    Box(
        Modifier
            .fillMaxWidth()
            .clip(shape)
            .background(colors.inputField)
            .border(1.dp, colors.hairline, shape)
            .padding(horizontal = 14.dp, vertical = 11.dp),
    ) {
        if (value.isEmpty()) {
            Text(placeholder, style = style, color = colors.inkFaint)
        }
        BasicTextField(
            value = value,
            onValueChange = onValueChange,
            textStyle = style.copy(color = colors.ink),
            cursorBrush = SolidColor(colors.accent),
            modifier = Modifier.fillMaxWidth().heightIn(min = minHeight),
        )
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
                text = "最近编辑 · ${latest.titleOrPlaceholder.take(16)}",
                style = ShoujiType.caption,
                color = colors.inkSoft,
                maxLines = 1,
            )
        }
        Icon(ShoujiIcons.ChevronRight, null, tint = colors.inkSoft, modifier = Modifier.size(18.dp))
    }
}

@Composable
private fun UpdateBanner(versionName: String, ready: Boolean, onClick: () -> Unit) {
    val colors = ShoujiTheme.colors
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
            Icon(ShoujiIcons.Import, null, tint = colors.accent, modifier = Modifier.size(18.dp))
        }
        Spacer(Modifier.width(12.dp))
        Column(Modifier.weight(1f)) {
            Text(
                text = if (ready) "新版本 v$versionName 已下载" else "发现新版本 v$versionName",
                style = ShoujiType.label.copy(fontWeight = FontWeight.SemiBold),
                color = colors.ink,
            )
            Spacer(Modifier.height(2.dp))
            Text(
                text = if (ready) "去设置里安装更新" else "去设置里查看更新内容",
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
                onClickLabel = "打开手记：${note.titleOrPlaceholder}",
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
                "放几张照片，随手写几句。\n标题、配色和版式，交给 Marble。",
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
            HomeFilter.FAVORITES -> Triple("还没有收藏的手记", "在 Marble 里点亮小红心，\n喜欢的片刻就会留在这里。", ShoujiIcons.Heart)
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
