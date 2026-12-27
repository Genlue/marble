package com.shouji.notes.ui.screens

import android.content.Intent
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.shouji.notes.ShoujiScreen
import com.shouji.notes.ShoujiUiState
import com.shouji.notes.ShoujiViewModel
import com.shouji.notes.core.Note
import com.shouji.notes.core.NoteIntelligence
import com.shouji.notes.ui.components.AmbientBackground
import com.shouji.notes.ui.components.ConfirmSheet
import com.shouji.notes.ui.components.GlassIconButton
import com.shouji.notes.ui.components.GlassPillButton
import com.shouji.notes.ui.components.GlassSheet
import com.shouji.notes.ui.components.GlassSurface
import com.shouji.notes.ui.components.ImageViewer
import com.shouji.notes.ui.components.NoteArtwork
import com.shouji.notes.ui.components.NotePaper
import com.shouji.notes.ui.components.PressableRow
import com.shouji.notes.ui.components.PyramidTopVeil
import com.shouji.notes.ui.components.ShoujiIcons
import com.shouji.notes.ui.components.SolidSheetButton
import com.shouji.notes.ui.components.TitleEditSheet
import com.shouji.notes.ui.components.TopVeilSingleRowHeight
import com.shouji.notes.ui.theme.ShoujiTheme
import com.shouji.notes.ui.theme.ShoujiType
import com.shouji.notes.ui.util.Formatters
import top.yukonga.miuix.kmp.blur.Backdrop
import top.yukonga.miuix.kmp.blur.layerBackdrop
import top.yukonga.miuix.kmp.blur.rememberLayerBackdrop

@Composable
fun DetailScreen(
    screen: ShoujiScreen.Detail,
    state: ShoujiUiState,
    viewModel: ShoujiViewModel,
) {
    val colors = ShoujiTheme.colors
    val note = state.notes.firstOrNull { it.id == screen.noteId }
    if (note == null) {
        Box(Modifier.fillMaxSize().background(colors.canvas), contentAlignment = Alignment.Center) {
            Text("这篇手记已经不在了", style = ShoujiType.body, color = colors.inkSoft)
        }
        return
    }
    val backdrop = rememberLayerBackdrop()
    val accent = Color(note.accent.toInt())
    var viewerIndex by remember { mutableStateOf<Int?>(null) }
    var showMore by remember { mutableStateOf(false) }
    var showDeleteConfirm by remember { mutableStateOf(false) }
    var showTitleEdit by remember { mutableStateOf(false) }
    val context = LocalContext.current
    val suggestedTitle = remember(note.body, note.images, note.createdAt) {
        NoteIntelligence.analyze(
            body = note.body,
            images = note.images,
            hour = Formatters.hour(note.createdAt),
            nowMillis = note.createdAt,
        ).title
    }
    val shareNote: () -> Unit = {
        val text = buildString {
            append(note.title).append("\n\n")
            if (note.body.isNotBlank()) append(note.body).append("\n\n")
            if (note.tags.isNotEmpty()) append(note.tags.joinToString(" ") { "#$it" }).append("\n")
            if (!note.locationName.isNullOrBlank()) append("此刻在：${note.locationName}\n")
            append(Formatters.dateLong(note.createdAt)).append(" · 来自「手记」")
        }
        val intent = Intent(Intent.ACTION_SEND).apply {
            type = "text/plain"
            putExtra(Intent.EXTRA_SUBJECT, note.title)
            putExtra(Intent.EXTRA_TEXT, text)
        }
        runCatching { context.startActivity(Intent.createChooser(intent, "分享这篇手记")) }
            .onFailure { viewModel.showSnackbar("没有找到可以分享的应用", error = true) }
    }

    Box(Modifier.fillMaxSize()) {
        Box(Modifier.fillMaxSize().layerBackdrop(backdrop)) {
            AmbientBackground(accent = accent)
            Box(
                Modifier.fillMaxSize().verticalScroll(rememberScrollState()).statusBarsPadding().navigationBarsPadding().padding(horizontal = 18.dp),
                contentAlignment = Alignment.TopCenter,
            ) {
                Column(
                    Modifier.fillMaxWidth().widthIn(max = 560.dp).padding(top = 82.dp, bottom = 136.dp),
                ) {
                    Row(
                        Modifier.fillMaxWidth().padding(horizontal = 3.dp, vertical = 9.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Row(Modifier.weight(1f), verticalAlignment = Alignment.CenterVertically) {
                            Box(Modifier.size(6.dp).background(accent, CircleShape))
                            Spacer(Modifier.width(7.dp))
                            Text(Formatters.dateLong(note.createdAt), style = ShoujiType.micro.copy(fontSize = 10.sp, letterSpacing = 0.9.sp), color = colors.inkSoft, maxLines = 1)
                        }
                        Text(
                            text = "${Formatters.clock(note.createdAt)} · ${Formatters.readingLabel(note.body)}",
                            style = ShoujiType.caption,
                            color = colors.inkSoft,
                        )
                    }
                    Spacer(Modifier.height(8.dp))
                    NotePaper(note = note, detail = true, modifier = Modifier.fillMaxWidth()) {
                        NoteArtwork(
                            note = note,
                            compact = false,
                            onImageClick = { viewerIndex = it },
                        )
                    }
                    Spacer(Modifier.height(14.dp))
                    Row(
                        Modifier.fillMaxWidth().padding(horizontal = 8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.Center,
                    ) {
                        Icon(
                            imageVector = if (note.images.isNotEmpty()) ShoujiIcons.Image else ShoujiIcons.Sparkles,
                            contentDescription = null,
                            tint = colors.inkFaint,
                            modifier = Modifier.size(13.dp),
                        )
                        Spacer(Modifier.width(6.dp))
                        Text(
                            text = if (note.images.isNotEmpty()) "轻点照片可以全屏放大 · 双指缩放查看细节" else "由手记端侧智能拟题与排版 · 所有内容仅保存在本机",
                            style = ShoujiType.caption,
                            color = colors.inkFaint,
                            textAlign = TextAlign.Center,
                        )
                    }
                }
            }
        }

        PyramidTopVeil(
            backdrop = backdrop,
            height = TopVeilSingleRowHeight,
            modifier = Modifier.align(Alignment.TopCenter),
        )

        DetailTopChrome(
            note = note,
            accent = accent,
            backdrop = backdrop,
            onBack = viewModel::goHome,
            onFavorite = { viewModel.toggleFavorite(note.id) },
            onMore = { showMore = true },
            modifier = Modifier.align(Alignment.TopCenter),
        )

        Row(
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .navigationBarsPadding()
                .padding(bottom = 14.dp)
                .then(Modifier),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            GlassPillButton(
                text = "编辑手记",
                icon = ShoujiIcons.Pencil,
                onClick = { viewModel.editNote(note.id) },
                backdrop = backdrop,
                tint = accent.copy(alpha = if (colors.isDark) 0.92f else 0.90f),
                contentColor = Color.White,
                height = 54.dp,
                horizontalPadding = 23.dp,
                textStyle = ShoujiType.button.copy(fontSize = 14.5.sp),
            )
            GlassIconButton(
                icon = ShoujiIcons.Share,
                contentDescription = "分享为文字",
                onClick = shareNote,
                backdrop = backdrop,
                size = 54.dp,
                iconSize = 21.dp,
            )
        }

        SnackbarMessageHost(
            message = state.snackbar,
            backdrop = backdrop,
            onDismiss = viewModel::dismissSnackbar,
            onAction = viewModel::onSnackbarAction,
            modifier = Modifier.align(Alignment.BottomCenter).navigationBarsPadding().padding(bottom = 82.dp, start = 18.dp, end = 18.dp),
        )
    }

    if (showMore) {
        DetailMoreSheet(
            note = note,
            accent = accent,
            backdrop = backdrop,
            onDismiss = { showMore = false },
            onEditTitle = {
                showMore = false
                showTitleEdit = true
            },
            onCycleLayout = {
                showMore = false
                viewModel.cycleNoteLayout(note.id)
            },
            onShare = {
                showMore = false
                shareNote()
            },
            onExportBackup = {
                showMore = false
                viewModel.openSettings()
            },
            onDelete = {
                showMore = false
                showDeleteConfirm = true
            },
        )
    }
    if (showDeleteConfirm) {
        ConfirmSheet(
            backdrop = backdrop,
            title = "删除这篇手记？",
            message = "《${note.title}》将被移出本机手记。删除后的一小会儿内，可以在底部提示里点「撤销」找回。",
            primaryLabel = "删除手记",
            onPrimary = {
                showDeleteConfirm = false
                viewModel.deleteNote(note.id)
            },
            secondaryLabel = "留着它",
            onSecondary = { showDeleteConfirm = false },
            onDismiss = { showDeleteConfirm = false },
            danger = true,
        )
    }
    if (showTitleEdit) {
        TitleEditSheet(
            backdrop = backdrop,
            currentTitle = note.title,
            suggestedTitle = suggestedTitle,
            usingManualTitle = note.titleEdited,
            onSave = {
                viewModel.updateNoteTitle(note.id, it)
                showTitleEdit = false
            },
            onUseAuto = {
                viewModel.useAutoTitle(note.id)
                showTitleEdit = false
            },
            onDismiss = { showTitleEdit = false },
        )
    }
    val viewing = viewerIndex
    if (viewing != null && note.images.isNotEmpty()) {
        ImageViewer(
            images = note.images,
            initialIndex = viewing,
            onDismiss = { viewerIndex = null },
        )
    }
}

@Composable
private fun DetailTopChrome(
    note: Note,
    accent: Color,
    backdrop: Backdrop,
    onBack: () -> Unit,
    onFavorite: () -> Unit,
    onMore: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = ShoujiTheme.colors
    Box(
        modifier
            .fillMaxWidth()
            .statusBarsPadding()
            .padding(horizontal = 16.dp, vertical = 8.dp),
    ) {
        GlassIconButton(
            icon = ShoujiIcons.ArrowLeft,
            contentDescription = "返回",
            onClick = onBack,
            backdrop = backdrop,
            modifier = Modifier.align(Alignment.CenterStart),
        )
        GlassSurface(
            backdrop = backdrop,
            shape = CircleShape,
            strong = true,
            modifier = Modifier.align(Alignment.Center).height(42.dp),
            contentPadding = PaddingValues(horizontal = 14.dp),
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Box(Modifier.size(6.dp).background(accent, CircleShape))
                Spacer(Modifier.width(7.dp))
                Text(
                    text = NoteIntelligence.layoutTitle(note.layout),
                    style = ShoujiType.label.copy(fontWeight = FontWeight.SemiBold, fontSize = 12.sp),
                    color = colors.glassInk,
                )
            }
        }
        Row(Modifier.align(Alignment.CenterEnd), verticalAlignment = Alignment.CenterVertically) {
            GlassIconButton(
                icon = if (note.isFavorite) ShoujiIcons.HeartFilled else ShoujiIcons.Heart,
                contentDescription = if (note.isFavorite) "取消收藏" else "收藏这篇手记",
                onClick = onFavorite,
                backdrop = backdrop,
                tint = if (note.isFavorite) accent.copy(alpha = 0.93f) else null,
                iconTint = if (note.isFavorite) Color.White else null,
            )
            Spacer(Modifier.width(9.dp))
            GlassIconButton(
                icon = ShoujiIcons.More,
                contentDescription = "更多操作",
                onClick = onMore,
                backdrop = backdrop,
            )
        }
    }
}

@Composable
private fun DetailMoreSheet(
    note: Note,
    accent: Color,
    backdrop: Backdrop,
    onDismiss: () -> Unit,
    onEditTitle: () -> Unit,
    onCycleLayout: () -> Unit,
    onShare: () -> Unit,
    onExportBackup: () -> Unit,
    onDelete: () -> Unit,
) {
    val colors = ShoujiTheme.colors
    val danger = Color(0xFFC85747).let { if (colors.isDark) Color(0xFFF08C7B) else it }
    GlassSheet(backdrop = backdrop, onDismiss = onDismiss) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Box(Modifier.size(36.dp).clip(CircleShape).background(accent.copy(alpha = 0.14f)), contentAlignment = Alignment.Center) {
                Icon(ShoujiIcons.Bookmark, null, tint = accent, modifier = Modifier.size(18.dp))
            }
            Spacer(Modifier.width(11.dp))
            Column(Modifier.weight(1f)) {
                Text(note.title, style = ShoujiType.sectionTitle.copy(fontSize = 20.sp), color = colors.ink, maxLines = 1, overflow = TextOverflow.Ellipsis)
                Spacer(Modifier.height(2.dp))
                Text(
                    "${Formatters.dateLong(note.createdAt)} · ${NoteIntelligence.layoutTitle(note.layout)} · ${note.images.size} 张照片",
                    style = ShoujiType.caption,
                    color = colors.inkSoft,
                    maxLines = 1,
                )
            }
        }
        Spacer(Modifier.height(14.dp))
        Box(Modifier.fillMaxWidth().height(1.dp).background(colors.hairline.copy(alpha = 0.85f)))
        Spacer(Modifier.height(6.dp))
        MoreActionRow(ShoujiIcons.Pencil, "改个标题", "换个更贴近此刻的说法，也可以交给手记重拟", onClick = onEditTitle)
        MoreActionRow(ShoujiIcons.Refresh, "换一种版式", "在杂志感、明信片、手账拼贴和留白札记间轮换", onClick = onCycleLayout)
        MoreActionRow(ShoujiIcons.Share, "分享为文字", "通过系统分享面板发给朋友", onClick = onShare)
        MoreActionRow(ShoujiIcons.Export, "前往导入导出", "备份或恢复全部手记与照片", onClick = onExportBackup)
        Spacer(Modifier.height(4.dp))
        Box(Modifier.fillMaxWidth().height(1.dp).background(colors.hairline.copy(alpha = 0.7f)))
        Spacer(Modifier.height(10.dp))
        PressableRow(
            onClick = onDelete,
            modifier = Modifier.fillMaxWidth().clip(RoundedCornerShape(16.dp)).padding(horizontal = 4.dp, vertical = 10.dp),
        ) {
            Icon(ShoujiIcons.Trash, null, tint = danger, modifier = Modifier.size(18.dp))
            Spacer(Modifier.width(11.dp))
            Text("删除这篇手记", style = ShoujiType.label.copy(fontWeight = FontWeight.SemiBold), color = danger)
        }
    }
}

@Composable
private fun MoreActionRow(
    icon: ImageVector,
    title: String,
    subtitle: String,
    onClick: () -> Unit,
) {
    val colors = ShoujiTheme.colors
    PressableRow(
        onClick = onClick,
        modifier = Modifier.fillMaxWidth().padding(vertical = 3.dp),
    ) {
        Box(
            Modifier.size(38.dp).clip(CircleShape).background(colors.cardSoft.copy(alpha = 0.86f)),
            contentAlignment = Alignment.Center,
        ) {
            Icon(icon, null, tint = colors.inkSoft, modifier = Modifier.size(18.dp))
        }
        Spacer(Modifier.width(11.dp))
        Column(Modifier.weight(1f).padding(vertical = 7.dp)) {
            Text(title, style = ShoujiType.label.copy(fontWeight = FontWeight.SemiBold, fontSize = 14.sp), color = colors.ink)
            Spacer(Modifier.height(2.dp))
            // Subtitles sit directly on refracting glass: keep them darker than faint meta text.
            Text(subtitle, style = ShoujiType.caption.copy(lineHeight = 17.sp), color = colors.ink.copy(alpha = 0.68f))
        }
        Icon(ShoujiIcons.ChevronRight, null, tint = colors.inkFaint, modifier = Modifier.size(17.dp))
    }
}
