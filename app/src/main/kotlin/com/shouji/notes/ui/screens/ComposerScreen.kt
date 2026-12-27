package com.shouji.notes.ui.screens

import android.Manifest
import android.content.Context
import android.content.pm.PackageManager
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.CircularProgressIndicator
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
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import com.shouji.notes.ComposerStage
import com.shouji.notes.ComposerState
import com.shouji.notes.ShoujiUiState
import com.shouji.notes.ShoujiViewModel
import com.shouji.notes.core.Insight
import com.shouji.notes.core.Note
import com.shouji.notes.core.NoteImage
import com.shouji.notes.core.NoteIntelligence
import com.shouji.notes.core.NoteLayout
import com.shouji.notes.ui.components.AccentTag
import com.shouji.notes.ui.components.AmbientBackground
import com.shouji.notes.ui.components.GlassIconButton
import com.shouji.notes.ui.components.GlassPillButton
import com.shouji.notes.ui.components.GlassSheet
import com.shouji.notes.ui.components.GlassSurface
import com.shouji.notes.ui.components.ImageViewer
import com.shouji.notes.ui.components.NoteArtwork
import com.shouji.notes.ui.components.NotePaper
import com.shouji.notes.ui.components.PyramidTopVeil
import com.shouji.notes.ui.components.ShoujiIcons
import com.shouji.notes.ui.components.SmartImage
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
fun ComposerScreen(
    state: ShoujiUiState,
    viewModel: ShoujiViewModel,
) {
    val colors = ShoujiTheme.colors
    val composer = state.composer ?: return
    val backdrop = rememberLayerBackdrop()
    val insight = remember(composer.text, composer.images, composer.createdAt) { viewModel.insightFor(composer) }
    val accent = Color(insight.accent.toInt())
    val layout = viewModel.currentLayout(composer, insight)
    val title = viewModel.displayTitle(composer, insight)
    val draftNote = remember(
        composer.noteId, composer.createdAt, composer.text, composer.images, composer.manualTitle,
        composer.layoutOverride, composer.isFavorite, composer.locationName, composer.latitude, composer.longitude,
    ) { viewModel.previewNote(composer) }
    var showTitleEdit by remember { mutableStateOf(false) }
    var viewerIndex by remember { mutableStateOf<Int?>(null) }
    val context = LocalContext.current

    val photoPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickMultipleVisualMedia(ShoujiViewModel.MAX_IMAGES),
    ) { uris ->
        if (uris.isNotEmpty()) viewModel.addImages(uris)
    }
    val launchPicker: () -> Unit = {
        when {
            composer.processingImages -> Unit
            composer.images.size >= ShoujiViewModel.MAX_IMAGES ->
                viewModel.showSnackbar("一篇手记最多放 9 张照片，可以先移除一张")
            else -> photoPicker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
        }
    }
    val locationPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestMultiplePermissions(),
    ) { grants ->
        val granted = grants.values.any { it } || context.hasLocationPermission()
        if (granted) viewModel.locateCurrent()
        else viewModel.showSnackbar("需要定位权限，才能记下此刻的位置", error = true)
    }
    val requestLocation: () -> Unit = {
        when {
            composer.locating -> Unit
            context.hasLocationPermission() -> viewModel.locateCurrent()
            else -> locationPermissionLauncher.launch(
                arrayOf(
                    Manifest.permission.ACCESS_FINE_LOCATION,
                    Manifest.permission.ACCESS_COARSE_LOCATION,
                ),
            )
        }
    }

    Box(Modifier.fillMaxSize()) {
        Box(Modifier.fillMaxSize().layerBackdrop(backdrop)) {
            AmbientBackground(accent = accent)
            if (composer.stage == ComposerStage.EDIT) {
                EditorContent(
                    composer = composer,
                    insight = insight,
                    accent = accent,
                    layout = layout,
                    title = title,
                    onTextChange = viewModel::updateComposerText,
                    onAddPhoto = launchPicker,
                    onRemovePhoto = viewModel::removeComposerImage,
                    onLocate = requestLocation,
                    onClearLocation = viewModel::clearComposerLocation,
                    modifier = Modifier.fillMaxSize(),
                )
            } else {
                PreviewContent(
                    note = draftNote,
                    insight = insight,
                    accent = accent,
                    layout = layout,
                    onImageClick = { viewerIndex = it },
                    modifier = Modifier.fillMaxSize(),
                )
            }
        }

        PyramidTopVeil(
            backdrop = backdrop,
            height = TopVeilSingleRowHeight,
            modifier = Modifier.align(Alignment.TopCenter),
        )

        ComposerTopChrome(
            stage = composer.stage,
            editorLabel = when {
                composer.isEditingPublished -> "编辑手记"
                composer.noteId != null -> "继续写"
                else -> "随手记"
            },
            canSaveDraft = composer.hasContent && !composer.processingImages,
            onBack = viewModel::handleBack,
            onSaveDraft = viewModel::saveDraft,
            onEditTitle = { showTitleEdit = true },
            backdrop = backdrop,
            modifier = Modifier.align(Alignment.TopCenter),
        )

        ComposerBottomDock(
            composer = composer,
            accent = Color(insight.accent.toInt()),
            onGenerate = viewModel::enterPreview,
            onCycleLayout = viewModel::cycleLayout,
            onPublish = viewModel::publish,
            backdrop = backdrop,
            modifier = Modifier.align(Alignment.BottomCenter),
        )

        ComposerSnackbar(
            state = state,
            backdrop = backdrop,
            viewModel = viewModel,
            modifier = Modifier.align(Alignment.BottomCenter).navigationBarsPadding().imePadding().padding(bottom = 84.dp, start = 18.dp, end = 18.dp),
        )
    }

    if (composer.exitPrompt) {
        if (composer.isEditingPublished) {
            ConfirmExitPublished(
                backdrop = backdrop,
                onDiscard = viewModel::discardComposer,
                onContinue = viewModel::dismissExitPrompt,
                onDismiss = viewModel::dismissExitPrompt,
            )
        } else {
            ExitComposerSheet(
                backdrop = backdrop,
                onSaveDraft = viewModel::saveDraft,
                onDiscard = viewModel::discardComposer,
                onContinue = viewModel::dismissExitPrompt,
                onDismiss = viewModel::dismissExitPrompt,
            )
        }
    }
    if (showTitleEdit) {
        TitleEditSheet(
            backdrop = backdrop,
            currentTitle = title,
            suggestedTitle = insight.title,
            usingManualTitle = composer.manualTitle != null,
            onSave = {
                viewModel.setManualTitle(it)
                showTitleEdit = false
            },
            onUseAuto = {
                viewModel.setManualTitle(null)
                showTitleEdit = false
            },
            onDismiss = { showTitleEdit = false },
        )
    }
    val viewing = viewerIndex
    if (viewing != null && draftNote.images.isNotEmpty()) {
        ImageViewer(
            images = draftNote.images,
            initialIndex = viewing,
            onDismiss = { viewerIndex = null },
        )
    }
}

@Composable
private fun ComposerTopChrome(
    stage: ComposerStage,
    editorLabel: String,
    canSaveDraft: Boolean,
    onBack: () -> Unit,
    onSaveDraft: () -> Unit,
    onEditTitle: () -> Unit,
    backdrop: Backdrop,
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
            contentPadding = PaddingValues(horizontal = 17.dp),
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Box(Modifier.size(6.dp).background(colors.accent, CircleShape))
                Spacer(Modifier.width(7.dp))
                Text(
                    text = if (stage == ComposerStage.EDIT) editorLabel else "成稿预览",
                    style = ShoujiType.label.copy(fontWeight = FontWeight.SemiBold),
                    color = colors.glassInk,
                )
            }
        }
        if (stage == ComposerStage.EDIT) {
            GlassPillButton(
                text = "存草稿",
                onClick = onSaveDraft,
                backdrop = backdrop,
                modifier = Modifier.align(Alignment.CenterEnd),
                enabled = canSaveDraft,
                height = 42.dp,
                horizontalPadding = 15.dp,
                textStyle = ShoujiType.buttonSmall,
            )
        } else {
            GlassPillButton(
                text = "改标题",
                icon = ShoujiIcons.Pencil,
                onClick = onEditTitle,
                backdrop = backdrop,
                modifier = Modifier.align(Alignment.CenterEnd),
                height = 42.dp,
                horizontalPadding = 13.dp,
                textStyle = ShoujiType.buttonSmall,
            )
        }
    }
}

@Composable
private fun ComposerBottomDock(
    composer: ComposerState,
    accent: Color,
    onGenerate: () -> Unit,
    onCycleLayout: () -> Unit,
    onPublish: () -> Unit,
    backdrop: Backdrop,
    modifier: Modifier = Modifier,
) {
    val colors = ShoujiTheme.colors
    Box(
        modifier
            .fillMaxWidth()
            .navigationBarsPadding()
            .imePadding()
            .padding(bottom = 14.dp, start = 18.dp, end = 18.dp),
        contentAlignment = Alignment.Center,
    ) {
        if (composer.stage == ComposerStage.EDIT) {
            GlassPillButton(
                text = "一键成稿",
                icon = ShoujiIcons.Sparkles,
                onClick = onGenerate,
                backdrop = backdrop,
                enabled = composer.hasContent && !composer.processingImages,
                tint = colors.accent.copy(alpha = if (colors.isDark) 0.92f else 0.90f),
                contentColor = colors.onAccent,
                height = 56.dp,
                horizontalPadding = 29.dp,
                textStyle = ShoujiType.button.copy(fontSize = 15.5.sp, letterSpacing = 0.8.sp),
            )
        } else {
            Row(
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                GlassPillButton(
                    text = "换一种版式",
                    icon = ShoujiIcons.Refresh,
                    onClick = onCycleLayout,
                    backdrop = backdrop,
                    height = 54.dp,
                    horizontalPadding = 19.dp,
                    textStyle = ShoujiType.buttonSmall.copy(fontSize = 14.sp),
                )
                GlassPillButton(
                    text = if (composer.isEditingPublished) "保存修改" else "收进手记",
                    icon = ShoujiIcons.Check,
                    onClick = onPublish,
                    backdrop = backdrop,
                    tint = colors.accent.copy(alpha = if (colors.isDark) 0.92f else 0.90f),
                    contentColor = colors.onAccent,
                    height = 54.dp,
                    horizontalPadding = 21.dp,
                    textStyle = ShoujiType.buttonSmall.copy(fontSize = 14.sp, letterSpacing = 0.5.sp),
                )
            }
        }
    }
}

@Composable
private fun ComposerSnackbar(
    state: ShoujiUiState,
    backdrop: Backdrop,
    viewModel: ShoujiViewModel,
    modifier: Modifier = Modifier,
) {
    SnackbarMessageHost(
        message = state.snackbar,
        backdrop = backdrop,
        onDismiss = viewModel::dismissSnackbar,
        onAction = viewModel::onSnackbarAction,
        modifier = modifier,
    )
}

@Composable
private fun EditorContent(
    composer: ComposerState,
    insight: Insight,
    accent: Color,
    layout: NoteLayout,
    title: String,
    onTextChange: (String) -> Unit,
    onAddPhoto: () -> Unit,
    onRemovePhoto: (Int) -> Unit,
    onLocate: () -> Unit,
    onClearLocation: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = ShoujiTheme.colors
    val scrollState = rememberScrollState()
    val textFocus = remember { FocusRequester() }
    Box(modifier.imePadding(), contentAlignment = Alignment.TopCenter) {
        Column(
            Modifier
                .fillMaxSize()
                .verticalScroll(scrollState)
                .statusBarsPadding()
                .navigationBarsPadding()
                .padding(horizontal = 18.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Column(
                Modifier
                    .fillMaxWidth()
                    .widthIn(max = 560.dp)
                    .padding(top = 84.dp, bottom = 130.dp),
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Box(Modifier.width(20.dp).height(1.5.dp).background(accent, CircleShape))
                    Spacer(Modifier.width(8.dp))
                    Text(
                        text = Formatters.dateLong(composer.createdAt),
                        style = ShoujiType.micro.copy(letterSpacing = 1.0.sp, fontSize = 10.sp),
                        color = colors.inkSoft,
                    )
                }
                Spacer(Modifier.height(12.dp))
                Text(
                    text = when {
                        composer.isEditingPublished -> "再添几笔，或换个说法。"
                        composer.noteId != null -> "接着把这一刻写完。"
                        else -> "此刻，想记下什么？"
                    },
                    style = ShoujiType.pageTitle.copy(fontSize = 26.sp, lineHeight = 34.sp),
                    color = colors.ink,
                )
                Spacer(Modifier.height(8.dp))
                Text(
                    text = "先放几张照片，再随手写几句。\n不用想排版，剩下的交给手记。",
                    style = ShoujiType.bodySmall.copy(lineHeight = 23.sp),
                    color = colors.inkSoft,
                )
                Spacer(Modifier.height(14.dp))
                LocationBar(
                    name = composer.locationName,
                    locating = composer.locating,
                    accent = accent,
                    onLocate = onLocate,
                    onClear = onClearLocation,
                )
                Spacer(Modifier.height(12.dp))

                PhotoEditorCard(
                    images = composer.images,
                    processing = composer.processingImages,
                    accent = accent,
                    onAdd = onAddPhoto,
                    onRemove = onRemovePhoto,
                )
                Spacer(Modifier.height(14.dp))
                WritingCard(
                    text = composer.text,
                    accent = accent,
                    focusRequester = textFocus,
                    onTextChange = onTextChange,
                )
                Spacer(Modifier.height(14.dp))
                LiveInsightCard(
                    insight = insight,
                    accent = accent,
                    layout = layout,
                    title = title,
                    hasContent = composer.hasContent,
                    hasManualTitle = composer.manualTitle != null,
                    hasImages = composer.images.isNotEmpty(),
                )
                Spacer(Modifier.height(8.dp))
                Text(
                    text = "怎么写都可以：一句话、一段碎碎念，或者只放照片。",
                    style = ShoujiType.caption,
                    color = colors.inkFaint,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.fillMaxWidth().padding(top = 4.dp),
                )
            }
        }
    }
}

private fun Context.hasLocationPermission(): Boolean {
    val fine = ContextCompat.checkSelfPermission(this, Manifest.permission.ACCESS_FINE_LOCATION) == PackageManager.PERMISSION_GRANTED
    val coarse = ContextCompat.checkSelfPermission(this, Manifest.permission.ACCESS_COARSE_LOCATION) == PackageManager.PERMISSION_GRANTED
    return fine || coarse
}

@Composable
private fun LocationBar(
    name: String?,
    locating: Boolean,
    accent: Color,
    onLocate: () -> Unit,
    onClear: () -> Unit,
) {
    val colors = ShoujiTheme.colors
    val shape = RoundedCornerShape(22.dp)
    Row(
        Modifier
            .fillMaxWidth()
            .clip(shape)
            .background(colors.card.copy(alpha = if (colors.isDark) 0.86f else 0.88f))
            .border(1.dp, if (name != null) accent.copy(alpha = 0.24f) else colors.hairline.copy(alpha = 0.8f), shape)
            .padding(start = 12.dp, end = 8.dp, top = 8.dp, bottom = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(
            Modifier.size(34.dp).clip(CircleShape).background(accent.copy(alpha = 0.13f)),
            contentAlignment = Alignment.Center,
        ) {
            if (locating) {
                CircularProgressIndicator(color = accent, strokeWidth = 2.dp, modifier = Modifier.size(17.dp))
            } else {
                Icon(ShoujiIcons.MyLocation, null, tint = accent, modifier = Modifier.size(17.dp))
            }
        }
        Spacer(Modifier.width(9.dp))
        Column(Modifier.weight(1f)) {
            Text(
                text = if (locating) "正在定位…" else if (name != null) "此刻在" else "记下此刻的位置",
                style = ShoujiType.micro.copy(fontSize = 9.5.sp, letterSpacing = 0.9.sp),
                color = colors.inkFaint,
            )
            Spacer(Modifier.height(1.dp))
            Text(
                text = name ?: "让手记知道，这一刻在哪里",
                style = if (name != null) ShoujiType.label.copy(fontWeight = FontWeight.SemiBold, fontSize = 13.5.sp)
                else ShoujiType.caption.copy(fontSize = 12.sp),
                color = if (name != null) colors.ink else colors.inkSoft,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
        if (name != null && !locating) {
            Box(
                Modifier
                    .padding(start = 4.dp)
                    .size(28.dp)
                    .clip(CircleShape)
                    .background(colors.cardSoft.copy(alpha = 0.8f))
                    .clickable(
                        interactionSource = remember { MutableInteractionSource() },
                        indication = null,
                        onClickLabel = "移除定位",
                        onClick = onClear,
                    ),
                contentAlignment = Alignment.Center,
            ) {
                Icon(ShoujiIcons.Close, "移除定位", tint = colors.inkSoft, modifier = Modifier.size(12.dp))
            }
            Spacer(Modifier.width(5.dp))
        } else {
            Spacer(Modifier.width(6.dp))
        }
        Row(
            Modifier
                .height(36.dp)
                .clip(CircleShape)
                .background(accent.copy(alpha = if (locating) 0.08f else 0.14f))
                .clickable(
                    interactionSource = remember { MutableInteractionSource() },
                    indication = null,
                    enabled = !locating,
                    onClickLabel = if (name != null) "更新此刻定位" else "获取此刻定位",
                    onClick = onLocate,
                )
                .padding(horizontal = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                text = if (locating) "定位中" else if (name != null) "更新" else "获取定位",
                style = ShoujiType.label.copy(fontWeight = FontWeight.SemiBold, fontSize = 12.5.sp),
                color = accent.copy(alpha = if (locating) 0.55f else 1f),
                maxLines = 1,
            )
        }
    }
}

@Composable
private fun PhotoEditorCard(
    images: List<NoteImage>,
    processing: Boolean,
    accent: Color,
    onAdd: () -> Unit,
    onRemove: (Int) -> Unit,
) {
    EditorCard {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Icon(ShoujiIcons.Image, null, tint = accent, modifier = Modifier.size(18.dp))
            Spacer(Modifier.width(8.dp))
            Text("放入照片", style = ShoujiType.label.copy(fontWeight = FontWeight.SemiBold, fontSize = 14.sp), color = ShoujiTheme.colors.ink)
            Spacer(Modifier.weight(1f))
            Text(
                text = if (images.isEmpty()) "最多 9 张" else "${images.size} / 9 · 第一张作封面",
                style = ShoujiType.caption,
                color = ShoujiTheme.colors.inkFaint,
            )
        }
        Spacer(Modifier.height(13.dp))
        if (images.isEmpty()) {
            EmptyAddTile(processing = processing, accent = accent, onClick = onAdd)
        } else {
            Row(
                Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                images.forEachIndexed { index, image ->
                    PhotoEditorThumb(
                        image = image,
                        index = index,
                        accent = accent,
                        onRemove = { onRemove(index) },
                    )
                }
                if (images.size < ShoujiViewModel.MAX_IMAGES) {
                    CompactAddTile(processing = processing, accent = accent, onClick = onAdd)
                }
            }
            Spacer(Modifier.height(9.dp))
            Text(
                text = if (processing) "正在读取并分析照片，稍等一下…" else "轻点 × 可移除照片 · 想换顺序，移除后重新添加。",
                style = ShoujiType.caption.copy(lineHeight = 17.sp),
                color = ShoujiTheme.colors.inkFaint,
            )
        }
    }
}

@Composable
private fun EditorCard(
    modifier: Modifier = Modifier,
    content: @Composable ColumnScope.() -> Unit,
) {
    val colors = ShoujiTheme.colors
    val shape = RoundedCornerShape(28.dp)
    Column(
        modifier
            .fillMaxWidth()
            .clip(shape)
            .background(colors.card.copy(alpha = if (colors.isDark) 0.92f else 0.94f))
            .border(1.dp, if (colors.isDark) colors.hairline else Color.White.copy(alpha = 0.9f), shape)
            .padding(horizontal = 16.dp, vertical = 15.dp),
        content = content,
    )
}

@Composable
private fun EmptyAddTile(processing: Boolean, accent: Color, onClick: () -> Unit) {
    val colors = ShoujiTheme.colors
    val interaction = remember { MutableInteractionSource() }
    val shape = RoundedCornerShape(22.dp)
    Box(
        Modifier
            .fillMaxWidth()
            .height(152.dp)
            .clip(shape)
            .background(colors.cardSoft.copy(alpha = 0.54f))
            .clickable(interactionSource = interaction, indication = null, enabled = !processing, onClick = onClick)
            .padding(10.dp),
        contentAlignment = Alignment.Center,
    ) {
        Canvas(Modifier.fillMaxSize()) {
            drawRoundRect(
                color = accent.copy(alpha = if (processing) 0.28f else 0.46f),
                cornerRadius = CornerRadius(20.dp.toPx()),
                style = Stroke(
                    width = 1.5.dp.toPx(),
                    pathEffect = PathEffect.dashPathEffect(floatArrayOf(9.dp.toPx(), 7.dp.toPx()), 0f),
                ),
            )
        }
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            if (processing) {
                CircularProgressIndicator(color = accent, strokeWidth = 2.5.dp, modifier = Modifier.size(34.dp))
            } else {
                Box(
                    Modifier.size(48.dp).clip(CircleShape).background(accent.copy(alpha = 0.13f)),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(ShoujiIcons.Image, null, tint = accent, modifier = Modifier.size(23.dp))
                }
            }
            Spacer(Modifier.height(11.dp))
            Text(
                text = if (processing) "正在整理照片…" else "点这里，放几张照片进来",
                style = ShoujiType.label.copy(fontWeight = FontWeight.SemiBold, fontSize = 14.sp),
                color = colors.ink,
            )
            Spacer(Modifier.height(4.dp))
            Text(
                text = if (processing) "读取、取色、寻找视觉焦点" else "可一次选多张 · 最多 9 张 · 支持相册与文件",
                style = ShoujiType.caption,
                color = colors.inkFaint,
            )
        }
    }
}

@Composable
private fun CompactAddTile(processing: Boolean, accent: Color, onClick: () -> Unit) {
    val colors = ShoujiTheme.colors
    val interaction = remember { MutableInteractionSource() }
    val shape = RoundedCornerShape(20.dp)
    Column(
        Modifier
            .size(96.dp)
            .clip(shape)
            .background(colors.cardSoft.copy(alpha = 0.6f))
            .border(1.2.dp, accent.copy(alpha = 0.36f), shape)
            .clickable(interactionSource = interaction, indication = null, enabled = !processing, onClick = onClick),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
    ) {
        if (processing) {
            CircularProgressIndicator(color = accent, strokeWidth = 2.5.dp, modifier = Modifier.size(26.dp))
        } else {
            Icon(ShoujiIcons.Plus, null, tint = accent, modifier = Modifier.size(24.dp))
        }
        Spacer(Modifier.height(5.dp))
        Text(if (processing) "整理中" else "添加", style = ShoujiType.caption.copy(fontWeight = FontWeight.SemiBold), color = accent)
    }
}

@Composable
private fun PhotoEditorThumb(
    image: NoteImage,
    index: Int,
    accent: Color,
    onRemove: () -> Unit,
) {
    Box(Modifier.size(96.dp)) {
        SmartImage(
            image = image,
            modifier = Modifier.fillMaxSize(),
            useThumbnail = true,
            maxSide = 360,
            cornerRadius = 20,
            contentDescription = "已选照片 ${index + 1}",
        )
        if (index == 0) {
            Box(
                Modifier
                    .align(Alignment.BottomStart)
                    .padding(6.dp)
                    .clip(CircleShape)
                    .background(Color(0xFF25211E).copy(alpha = 0.68f))
                    .padding(horizontal = 7.dp, vertical = 3.dp),
            ) {
                Text("封面", style = ShoujiType.caption.copy(fontSize = 9.5.sp, fontWeight = FontWeight.SemiBold), color = Color.White)
            }
        }
        Box(
            Modifier
                .align(Alignment.TopEnd)
                .padding(5.dp)
                .size(25.dp)
                .clip(CircleShape)
                .background(Color(0xFF211D1A).copy(alpha = 0.72f))
                .border(1.dp, Color.White.copy(alpha = 0.34f), CircleShape)
                .clickable(
                    interactionSource = remember { MutableInteractionSource() },
                    indication = null,
                    onClickLabel = "移除第 ${index + 1} 张照片",
                    onClick = onRemove,
                ),
            contentAlignment = Alignment.Center,
        ) {
            Icon(ShoujiIcons.Close, "移除照片", tint = Color.White, modifier = Modifier.size(12.dp))
        }
        Box(
            Modifier
                .align(Alignment.TopStart)
                .padding(7.dp)
                .clip(CircleShape)
                .background(Color(0xFF211D1A).copy(alpha = 0.55f))
                .padding(horizontal = 6.dp, vertical = 2.dp),
        ) {
            Text("%02d".format(index + 1), style = ShoujiType.micro.copy(fontSize = 8.sp, letterSpacing = 0.6.sp), color = Color.White.copy(alpha = 0.95f))
        }
    }
}

@Composable
private fun WritingCard(
    text: String,
    accent: Color,
    focusRequester: FocusRequester,
    onTextChange: (String) -> Unit,
) {
    val colors = ShoujiTheme.colors
    EditorCard {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Icon(ShoujiIcons.Pencil, null, tint = accent, modifier = Modifier.size(18.dp))
            Spacer(Modifier.width(8.dp))
            Text("随手写", style = ShoujiType.label.copy(fontWeight = FontWeight.SemiBold, fontSize = 14.sp), color = colors.ink)
            Spacer(Modifier.weight(1f))
            Text("${text.length} / ${ShoujiViewModel.MAX_TEXT_LENGTH}", style = ShoujiType.caption, color = colors.inkFaint)
        }
        Spacer(Modifier.height(11.dp))
        Box(
            Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(18.dp))
                .background(colors.inputField)
                .border(1.dp, colors.hairline.copy(alpha = 0.72f), RoundedCornerShape(18.dp))
                .padding(horizontal = 14.dp, vertical = 13.dp),
        ) {
            if (text.isEmpty()) {
                Text(
                    text = "今天发生了什么？\n想到什么就写什么，不用在意文采，\n也不用想怎么分段…",
                    style = ShoujiType.body.copy(fontSize = 15.5.sp, lineHeight = 28.sp),
                    color = colors.inkFaint.copy(alpha = 0.85f),
                )
            }
            BasicTextField(
                value = text,
                onValueChange = { if (it.length <= ShoujiViewModel.MAX_TEXT_LENGTH) onTextChange(it) },
                textStyle = ShoujiType.body.copy(fontSize = 15.5.sp, lineHeight = 28.sp, color = colors.ink),
                cursorBrush = SolidColor(accent),
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 158.dp, max = 330.dp)
                    .focusRequester(focusRequester),
            )
        }
        Spacer(Modifier.height(9.dp))
        Text(
            text = "不必工整，像平时说话一样就好。标题和标点，手记会悄悄帮你理顺。",
            style = ShoujiType.caption.copy(lineHeight = 17.sp),
            color = colors.inkFaint,
        )
    }
}

@Composable
private fun LiveInsightCard(
    insight: Insight,
    accent: Color,
    layout: NoteLayout,
    title: String,
    hasContent: Boolean,
    hasManualTitle: Boolean,
    hasImages: Boolean,
) {
    val colors = ShoujiTheme.colors
    val shape = RoundedCornerShape(28.dp)
    Column(
        Modifier
            .fillMaxWidth()
            .clip(shape)
            .background(colors.card.copy(alpha = if (colors.isDark) 0.93f else 0.95f))
            .border(1.dp, accent.copy(alpha = 0.20f), shape)
            .padding(horizontal = 17.dp, vertical = 16.dp),
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Box(
                Modifier.size(31.dp).clip(CircleShape).background(accent.copy(alpha = 0.14f)),
                contentAlignment = Alignment.Center,
            ) {
                Icon(ShoujiIcons.Sparkles, null, tint = accent, modifier = Modifier.size(17.dp))
            }
            Spacer(Modifier.width(9.dp))
            Column(Modifier.weight(1f)) {
                Text("手记会这样读", style = ShoujiType.label.copy(fontWeight = FontWeight.SemiBold, fontSize = 14.sp), color = colors.ink)
                Text("边写边看，端侧实时分析", style = ShoujiType.caption.copy(fontSize = 10.5.sp), color = colors.inkFaint)
            }
            Box(
                Modifier.clip(CircleShape).background(accent.copy(alpha = 0.11f)).padding(horizontal = 9.dp, vertical = 4.dp),
            ) {
                Text("端侧智能", style = ShoujiType.caption.copy(fontSize = 10.5.sp, fontWeight = FontWeight.SemiBold), color = accent)
            }
        }
        Spacer(Modifier.height(14.dp))
        if (!hasContent) {
            Text(
                text = "先放一张照片，或随手写几句。\n标题、心情、配色和版式会自动出现在这里。",
                style = ShoujiType.bodySmall.copy(lineHeight = 23.sp),
                color = colors.inkSoft,
            )
        } else {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    text = if (hasManualTitle) "你起的标题" else "替你拟好的标题",
                    style = ShoujiType.micro.copy(letterSpacing = 1.0.sp),
                    color = colors.inkFaint,
                )
                Spacer(Modifier.width(6.dp))
                Box(Modifier.width(16.dp).height(1.dp).background(colors.inkFaint.copy(alpha = 0.45f)))
            }
            Spacer(Modifier.height(6.dp))
            Text(
                text = title,
                style = ShoujiType.sectionTitle.copy(fontSize = 21.sp, lineHeight = 29.sp),
                color = colors.ink,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
            )
            Spacer(Modifier.height(12.dp))
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(7.dp),
            ) {
                AccentTag(text = insight.moodLabel, accent = accent, filled = true)
                insight.tags.take(3).forEach { tag ->
                    Text("#$tag", style = ShoujiType.caption.copy(fontWeight = FontWeight.Medium), color = colors.inkSoft, maxLines = 1)
                }
            }
            Spacer(Modifier.height(13.dp))
            Box(Modifier.fillMaxWidth().height(1.dp).background(colors.hairline.copy(alpha = 0.72f)))
            Spacer(Modifier.height(11.dp))
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(ShoujiIcons.Refresh, null, tint = accent, modifier = Modifier.size(14.dp))
                Spacer(Modifier.width(6.dp))
                Text(
                    text = "${NoteIntelligence.layoutTitle(layout)} · ${NoteIntelligence.layoutCaption(layout)}",
                    style = ShoujiType.caption.copy(fontSize = 12.sp, fontWeight = FontWeight.Medium),
                    color = colors.inkSoft,
                    modifier = Modifier.weight(1f),
                )
            }
            Spacer(Modifier.height(10.dp))
            Row(verticalAlignment = Alignment.CenterVertically) {
                val swatches = buildList {
                    add(insight.accent)
                    addAll(if (hasImages) emptyList() else listOf(colors.sage.toArgbLong(), colors.lilac.toArgbLong()))
                }
                swatches.distinct().forEach { value ->
                    Box(
                        Modifier
                            .size(14.dp)
                            .clip(CircleShape)
                            .background(Color(value.toInt()))
                            .border(1.dp, colors.card.copy(alpha = 0.65f), CircleShape),
                    )
                    Spacer(Modifier.width(5.dp))
                }
                Spacer(Modifier.width(3.dp))
                Text(
                    text = "${insight.accentName}${if (hasImages) " · 取自照片" else " · 由心情选的色"}",
                    style = ShoujiType.caption.copy(fontSize = 10.5.sp),
                    color = colors.inkFaint,
                )
                Spacer(Modifier.weight(1f))
                Icon(ShoujiIcons.Shield, null, tint = colors.inkFaint, modifier = Modifier.size(11.dp))
                Spacer(Modifier.width(3.dp))
                Text("不联网", style = ShoujiType.caption.copy(fontSize = 10.5.sp), color = colors.inkFaint)
            }
        }
        if (!hasContent) {
            Spacer(Modifier.height(12.dp))
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(ShoujiIcons.Shield, null, tint = colors.inkFaint, modifier = Modifier.size(12.dp))
                Spacer(Modifier.width(5.dp))
                Text("本地分析 · 不联网 · 不上传任何内容", style = ShoujiType.caption.copy(fontSize = 10.5.sp), color = colors.inkFaint)
            }
        }
    }
}

private fun Color.toArgbLong(): Long =
    (0xFFL shl 24) or (red * 255).toInt().toLong().shl(16) or (green * 255).toInt().toLong().shl(8) or (blue * 255).toInt().toLong()

@Composable
private fun PreviewContent(
    note: Note,
    insight: Insight,
    accent: Color,
    layout: NoteLayout,
    onImageClick: (Int) -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = ShoujiTheme.colors
    val scroll = rememberScrollState()
    Box(modifier, contentAlignment = Alignment.TopCenter) {
        Column(
            Modifier
                .fillMaxSize()
                .verticalScroll(scroll)
                .statusBarsPadding()
                .navigationBarsPadding()
                .padding(horizontal = 18.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Column(
                Modifier
                    .fillMaxWidth()
                    .widthIn(max = 560.dp)
                    .padding(top = 82.dp, bottom = 142.dp),
            ) {
                Row(
                    Modifier.fillMaxWidth().padding(horizontal = 3.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Box(Modifier.size(6.dp).background(accent, CircleShape))
                    Spacer(Modifier.width(7.dp))
                    Text("已为你排好", style = ShoujiType.micro.copy(letterSpacing = 1.1.sp, fontSize = 10.sp), color = colors.inkSoft)
                    Spacer(Modifier.weight(1f))
                    Text(
                        text = "${NoteIntelligence.layoutTitle(layout)} · ${insight.accentName}",
                        style = ShoujiType.caption,
                        color = colors.inkSoft,
                    )
                }
                Spacer(Modifier.height(8.dp))
                NotePaper(note = note, detail = true, modifier = Modifier.fillMaxWidth()) {
                    NoteArtwork(
                        note = note,
                        compact = false,
                        onImageClick = onImageClick,
                    )
                }
                Spacer(Modifier.height(16.dp))
                Column(
                    Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(26.dp))
                        .background(colors.card.copy(alpha = if (colors.isDark) 0.86f else 0.88f))
                        .border(1.dp, colors.hairline.copy(alpha = 0.75f), RoundedCornerShape(26.dp))
                        .padding(horizontal = 18.dp, vertical = 17.dp),
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Box(
                            Modifier.size(28.dp).clip(CircleShape).background(accent.copy(alpha = 0.13f)),
                            contentAlignment = Alignment.Center,
                        ) {
                            Icon(ShoujiIcons.Sparkles, null, tint = accent, modifier = Modifier.size(15.dp))
                        }
                        Spacer(Modifier.width(8.dp))
                        Text(
                            "这一刻，手记读到了",
                            style = ShoujiType.label.copy(fontWeight = FontWeight.SemiBold, fontSize = 13.sp),
                            color = colors.ink,
                            modifier = Modifier.weight(1f),
                        )
                        AccentTag(text = note.moodLabel, accent = accent, filled = true)
                    }
                    Spacer(Modifier.height(12.dp))
                    Text(
                        text = insight.moodLine,
                        style = ShoujiType.italic.copy(fontSize = 18.sp, lineHeight = 29.sp),
                        color = colors.ink,
                    )
                    Spacer(Modifier.height(9.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(7.dp), verticalAlignment = Alignment.CenterVertically) {
                        note.tags.take(3).forEach { tag ->
                            Box(
                                Modifier.clip(CircleShape).background(accent.copy(alpha = 0.10f)).padding(horizontal = 9.dp, vertical = 4.dp),
                            ) {
                                Text("#$tag", style = ShoujiType.caption.copy(fontWeight = FontWeight.Medium), color = accent)
                            }
                        }
                    }
                    Spacer(Modifier.height(13.dp))
                    Box(Modifier.fillMaxWidth().height(1.dp).background(colors.hairline.copy(alpha = 0.72f)))
                    Spacer(Modifier.height(11.dp))
                    Text(
                        text = "${NoteIntelligence.layoutTitle(layout)}：${NoteIntelligence.layoutCaption(layout)}。配色取自${if (note.images.isNotEmpty()) "照片里的主色" else "此刻的心情"}，标题提炼自你的随手记录。",
                        style = ShoujiType.caption.copy(lineHeight = 19.sp),
                        color = colors.inkSoft,
                    )
                }
                Spacer(Modifier.height(10.dp))
                Text(
                    text = "不喜欢这一版？点下面的「换一种版式」，\n或返回上一页继续修改图文。",
                    style = ShoujiType.caption.copy(lineHeight = 18.sp),
                    color = colors.inkFaint,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.fillMaxWidth().padding(top = 5.dp),
                )
            }
        }
    }
}

@Composable
private fun ExitComposerSheet(
    backdrop: Backdrop,
    onSaveDraft: () -> Unit,
    onDiscard: () -> Unit,
    onContinue: () -> Unit,
    onDismiss: () -> Unit,
) {
    val colors = ShoujiTheme.colors
    GlassSheet(backdrop = backdrop, onDismiss = onDismiss) {
        Text("要留下这些内容吗？", style = ShoujiType.sectionTitle.copy(fontSize = 22.sp), color = colors.ink)
        Spacer(Modifier.height(8.dp))
        Text(
            "这篇手记还没保存。可以先存为草稿，之后随时回来继续写。",
            style = ShoujiType.bodySmall.copy(lineHeight = 22.sp),
            color = colors.inkSoft,
        )
        Spacer(Modifier.height(20.dp))
        SolidSheetButton(
            text = "存为草稿",
            icon = ShoujiIcons.Bookmark,
            onClick = onSaveDraft,
            modifier = Modifier.fillMaxWidth(),
        )
        Spacer(Modifier.height(9.dp))
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(9.dp)) {
            SolidSheetButton(
                text = "继续写",
                onClick = onContinue,
                modifier = Modifier.weight(1f),
                filled = false,
            )
            SolidSheetButton(
                text = "不保存",
                onClick = onDiscard,
                modifier = Modifier.weight(1f),
                filled = false,
                fill = Color(0xFFC85747),
                icon = ShoujiIcons.Trash,
            )
        }
    }
}

@Composable
private fun ConfirmExitPublished(
    backdrop: Backdrop,
    onDiscard: () -> Unit,
    onContinue: () -> Unit,
    onDismiss: () -> Unit,
) {
    val colors = ShoujiTheme.colors
    GlassSheet(backdrop = backdrop, onDismiss = onDismiss) {
        Text("放弃本次修改？", style = ShoujiType.sectionTitle.copy(fontSize = 22.sp), color = colors.ink)
        Spacer(Modifier.height(8.dp))
        Text(
            "刚才的修改还没保存。返回之后，这篇手记会保持原来的样子。",
            style = ShoujiType.bodySmall.copy(lineHeight = 22.sp),
            color = colors.inkSoft,
        )
        Spacer(Modifier.height(20.dp))
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            SolidSheetButton(
                text = "继续编辑",
                onClick = onContinue,
                modifier = Modifier.weight(1f),
                filled = false,
            )
            SolidSheetButton(
                text = "放弃修改",
                onClick = onDiscard,
                modifier = Modifier.weight(1f),
                filled = true,
                fill = Color(0xFFC85747),
            )
        }
    }
}
