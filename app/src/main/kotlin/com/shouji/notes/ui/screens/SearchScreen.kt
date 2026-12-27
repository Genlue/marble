package com.shouji.notes.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.shouji.notes.ShoujiUiState
import com.shouji.notes.ShoujiViewModel
import com.shouji.notes.core.Note
import com.shouji.notes.ui.components.AmbientBackground
import com.shouji.notes.ui.components.GlassPillButton
import com.shouji.notes.ui.components.GlassSurface
import com.shouji.notes.ui.components.NoteArtwork
import com.shouji.notes.ui.components.NotePaper
import com.shouji.notes.ui.components.PyramidTopVeil
import com.shouji.notes.ui.components.ShoujiIcons
import com.shouji.notes.ui.components.TopVeilSingleRowHeight
import com.shouji.notes.ui.theme.ShoujiTheme
import com.shouji.notes.ui.theme.ShoujiType
import kotlinx.coroutines.delay
import top.yukonga.miuix.kmp.blur.Backdrop
import top.yukonga.miuix.kmp.blur.layerBackdrop
import top.yukonga.miuix.kmp.blur.rememberLayerBackdrop

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun SearchScreen(
    state: ShoujiUiState,
    viewModel: ShoujiViewModel,
) {
    val colors = ShoujiTheme.colors
    val backdrop = rememberLayerBackdrop()
    var query by remember { mutableStateOf("") }
    val notes = state.published
    val normalized = query.trim()
    val results = remember(notes, normalized) {
        if (normalized.isBlank()) emptyList() else notes.filter { note ->
            note.title.contains(normalized, ignoreCase = true) ||
                note.body.contains(normalized, ignoreCase = true) ||
                note.moodLabel.contains(normalized, ignoreCase = true) ||
                note.tags.any { it.contains(normalized, ignoreCase = true) }
        }
    }
    val popularTags = remember(notes) {
        notes.flatMap { it.tags }.groupingBy { it }.eachCount().entries
            .sortedByDescending { it.value }.map { it.key }.take(8)
    }

    Box(Modifier.fillMaxSize()) {
        Box(Modifier.fillMaxSize().layerBackdrop(backdrop)) {
            AmbientBackground()
            Box(
                Modifier
                    .fillMaxSize()
                    .statusBarsPadding()
                    .navigationBarsPadding()
                    .imePadding()
                    .padding(horizontal = 18.dp),
                contentAlignment = Alignment.TopCenter,
            ) {
                LazyColumn(
                    modifier = Modifier.fillMaxSize().widthIn(max = 560.dp),
                    contentPadding = PaddingValues(top = 96.dp, bottom = 96.dp),
                    verticalArrangement = Arrangement.spacedBy(16.dp),
                ) {
                    if (normalized.isBlank()) {
                        item {
                            Column(Modifier.fillMaxWidth().padding(top = 10.dp)) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Box(Modifier.size(8.dp).background(colors.accent, CircleShape))
                                    Spacer(Modifier.width(8.dp))
                                    Text("找一段时光", style = ShoujiType.micro.copy(letterSpacing = 1.2.sp), color = colors.inkSoft)
                                }
                                Spacer(Modifier.height(12.dp))
                                Text("想找哪一段时光？", style = ShoujiType.pageTitle, color = colors.ink)
                                Spacer(Modifier.height(8.dp))
                                Text(
                                    "可以搜索标题、正文、心情或标签。\n所有内容只在本机检索，不会上传。",
                                    style = ShoujiType.bodySmall.copy(lineHeight = 23.sp),
                                    color = colors.inkSoft,
                                )
                            }
                        }
                        if (popularTags.isNotEmpty()) {
                            item {
                                Column(
                                    Modifier
                                        .fillMaxWidth()
                                        .clip(RoundedCornerShape(24.dp))
                                        .background(colors.card.copy(alpha = 0.82f))
                                        .border(1.dp, colors.hairline.copy(alpha = 0.8f), RoundedCornerShape(24.dp))
                                        .padding(horizontal = 18.dp, vertical = 16.dp),
                                ) {
                                    Text("你常写下的词", style = ShoujiType.label.copy(fontWeight = FontWeight.SemiBold), color = colors.ink)
                                    Spacer(Modifier.height(12.dp))
                                    FlowRow(
                                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                                        verticalArrangement = Arrangement.spacedBy(8.dp),
                                    ) {
                                        popularTags.forEach { tag ->
                                            val source = remember(tag) { MutableInteractionSource() }
                                            Text(
                                                text = "# $tag",
                                                style = ShoujiType.label,
                                                color = colors.inkSoft,
                                                modifier = Modifier
                                                    .clip(CircleShape)
                                                    .background(colors.cardSoft)
                                                    .clickable(interactionSource = source, indication = null, role = Role.Button) { query = tag }
                                                    .padding(horizontal = 13.dp, vertical = 8.dp),
                                            )
                                        }
                                    }
                                }
                            }
                        }
                        if (notes.isNotEmpty()) {
                            item {
                                Text(
                                    text = "最近写下",
                                    style = ShoujiType.sectionTitle.copy(fontSize = 19.sp),
                                    color = colors.ink,
                                    modifier = Modifier.padding(top = 8.dp, start = 2.dp),
                                )
                            }
                            items(notes.take(3), key = { "recent-${it.id}" }) { note ->
                                SearchResultCard(note) { viewModel.openDetail(note.id) }
                            }
                        }
                    } else if (results.isEmpty()) {
                        item {
                            Column(
                                Modifier.fillMaxWidth().padding(top = 48.dp),
                                horizontalAlignment = Alignment.CenterHorizontally,
                            ) {
                                Box(
                                    Modifier.size(72.dp).clip(CircleShape).background(colors.card.copy(alpha = 0.78f)).border(1.dp, colors.hairline, CircleShape),
                                    contentAlignment = Alignment.Center,
                                ) {
                                    Icon(ShoujiIcons.Search, null, tint = colors.accent, modifier = Modifier.size(30.dp))
                                }
                                Spacer(Modifier.height(18.dp))
                                Text("没有找到「${normalized.take(16)}」", style = ShoujiType.sectionTitle, color = colors.ink, textAlign = TextAlign.Center)
                                Spacer(Modifier.height(8.dp))
                                Text("换一个更短的词试试，\n或者，去写下此刻的心情。", style = ShoujiType.bodySmall, color = colors.inkSoft, textAlign = TextAlign.Center)
                            }
                        }
                    } else {
                        item {
                            Row(
                                Modifier.fillMaxWidth().padding(top = 4.dp, start = 2.dp),
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Text("找到 ${results.size} 篇", style = ShoujiType.sectionTitle.copy(fontSize = 19.sp), color = colors.ink)
                                Spacer(Modifier.width(8.dp))
                                Text("关于「${normalized.take(14)}」", style = ShoujiType.caption, color = colors.inkFaint)
                            }
                        }
                        items(results, key = { it.id }) { note ->
                            SearchResultCard(note) { viewModel.openDetail(note.id) }
                        }
                    }
                }
            }
        }

        PyramidTopVeil(
            backdrop = backdrop,
            height = TopVeilSingleRowHeight,
            modifier = Modifier.align(Alignment.TopCenter),
        )

        SearchTopChrome(
            query = query,
            onQueryChange = { query = it.take(40) },
            onCancel = viewModel::goHome,
            backdrop = backdrop,
            modifier = Modifier.align(Alignment.TopCenter),
        )

        SnackbarMessageHost(
            message = state.snackbar,
            backdrop = backdrop,
            onDismiss = viewModel::dismissSnackbar,
            onAction = viewModel::onSnackbarAction,
            modifier = Modifier.align(Alignment.BottomCenter).navigationBarsPadding().imePadding().padding(bottom = 20.dp, start = 18.dp, end = 18.dp),
        )
    }
}

@Composable
private fun SearchTopChrome(
    query: String,
    onQueryChange: (String) -> Unit,
    onCancel: () -> Unit,
    backdrop: Backdrop,
    modifier: Modifier = Modifier,
) {
    val colors = ShoujiTheme.colors
    val focusRequester = remember { FocusRequester() }
    val keyboard = LocalSoftwareKeyboardController.current
    LaunchedEffect(Unit) {
        delay(260)
        runCatching { focusRequester.requestFocus() }
        keyboard?.show()
    }
    Row(
        modifier
            .fillMaxWidth()
            .statusBarsPadding()
            .padding(horizontal = 16.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.Center,
    ) {
        Row(
            Modifier.weight(1f).widthIn(max = 520.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            GlassSurface(
                backdrop = backdrop,
                shape = CircleShape,
                strong = true,
                modifier = Modifier.weight(1f).height(48.dp),
                contentPadding = PaddingValues(horizontal = 15.dp),
            ) {
                Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                    Icon(ShoujiIcons.Search, null, tint = colors.glassInkSoft, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(9.dp))
                    Box(Modifier.weight(1f), contentAlignment = Alignment.CenterStart) {
                        if (query.isEmpty()) {
                            Text("搜索标题、正文、心情或标签", style = ShoujiType.label.copy(fontSize = 14.sp), color = colors.glassInkSoft.copy(alpha = 0.78f), maxLines = 1)
                        }
                        BasicTextField(
                            value = query,
                            onValueChange = onQueryChange,
                            singleLine = true,
                            textStyle = ShoujiType.bodySmall.copy(fontSize = 15.sp, color = colors.glassInk),
                            cursorBrush = SolidColor(colors.accent),
                            keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
                            keyboardActions = KeyboardActions(onSearch = { keyboard?.hide() }),
                            modifier = Modifier.fillMaxWidth().focusRequester(focusRequester),
                        )
                    }
                    if (query.isNotEmpty()) {
                        Spacer(Modifier.width(6.dp))
                        Icon(
                            imageVector = ShoujiIcons.Close,
                            contentDescription = "清空搜索",
                            tint = colors.glassInkSoft,
                            modifier = Modifier
                                .size(24.dp)
                                .clip(CircleShape)
                                .clickable(
                                    interactionSource = remember { MutableInteractionSource() },
                                    indication = null,
                                    role = Role.Button,
                                ) { onQueryChange("") }
                                .padding(4.dp),
                        )
                    }
                }
            }
            Spacer(Modifier.width(9.dp))
            GlassPillButton(
                text = "取消",
                onClick = {
                    keyboard?.hide()
                    onCancel()
                },
                backdrop = backdrop,
                height = 48.dp,
                horizontalPadding = 15.dp,
                textStyle = ShoujiType.buttonSmall,
            )
        }
    }
}

@Composable
private fun SearchResultCard(note: Note, onClick: () -> Unit) {
    val source = remember { MutableInteractionSource() }
    NotePaper(
        note = note,
        modifier = Modifier
            .fillMaxWidth()
            .clickable(interactionSource = source, indication = null, onClickLabel = "打开手记：${note.title}", onClick = onClick),
    ) {
        NoteArtwork(note = note, compact = true, onImageClick = { onClick() })
    }
}
