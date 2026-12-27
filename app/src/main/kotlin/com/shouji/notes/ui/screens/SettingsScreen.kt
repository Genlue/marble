package com.shouji.notes.ui.screens

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.CircularProgressIndicator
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
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.shouji.notes.BusyKind
import com.shouji.notes.R
import com.shouji.notes.ShoujiUiState
import com.shouji.notes.ShoujiViewModel
import com.shouji.notes.core.UpdateRelease
import com.shouji.notes.core.UpdateState
import com.shouji.notes.data.ThemeMode
import com.shouji.notes.ui.components.AmbientBackground
import com.shouji.notes.ui.components.ConfirmSheet
import com.shouji.notes.ui.components.GlassBusyOverlay
import com.shouji.notes.ui.components.GlassIconButton
import com.shouji.notes.ui.components.GlassPillButton
import com.shouji.notes.ui.components.GlassSheet
import com.shouji.notes.ui.components.GlassSurface
import com.shouji.notes.ui.components.PressableRow
import com.shouji.notes.ui.components.PyramidTopVeil
import com.shouji.notes.ui.components.ShoujiIcons
import com.shouji.notes.ui.components.SolidSheetButton
import com.shouji.notes.ui.components.TopVeilSingleRowHeight
import com.shouji.notes.ui.theme.ShoujiTheme
import com.shouji.notes.ui.theme.ShoujiType
import com.shouji.notes.ui.theme.ensureWhiteTextContrast
import com.shouji.notes.ui.util.Formatters
import top.yukonga.miuix.kmp.blur.layerBackdrop
import top.yukonga.miuix.kmp.blur.rememberLayerBackdrop

@Composable
fun SettingsScreen(
    state: ShoujiUiState,
    viewModel: ShoujiViewModel,
) {
    val colors = ShoujiTheme.colors
    val backdrop = rememberLayerBackdrop()
    val context = LocalContext.current
    val versionName = remember {
        runCatching {
            context.packageManager.getPackageInfo(context.packageName, 0).versionName
        }.getOrNull().orEmpty().ifBlank { "1.1.0" }
    }
    var showClearConfirm by remember { mutableStateOf(false) }
    var showLicenses by remember { mutableStateOf(false) }
    val exportLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("application/zip"),
    ) { uri ->
        if (uri != null) viewModel.exportBackup(uri)
    }
    val importLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument(),
    ) { uri ->
        if (uri != null) viewModel.importBackup(uri)
    }
    val installPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.StartActivityForResult(),
    ) {
        if (viewModel.canInstallPackages()) {
            viewModel.installDownloadedUpdate()
        } else {
            viewModel.showSnackbar("需要先允许「安装未知应用」，再点一次安装", error = true)
        }
    }
    val notes = state.notes
    val imageCount = notes.sumOf { it.images.size }
    val totalWords = notes.sumOf { it.body.count { ch -> !ch.isWhitespace() } }

    Box(Modifier.fillMaxSize()) {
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
                    modifier = Modifier.fillMaxSize().widthIn(max = 560.dp),
                    contentPadding = PaddingValues(top = 92.dp, bottom = 44.dp),
                    verticalArrangement = Arrangement.spacedBy(16.dp),
                ) {
                    item {
                        Column(Modifier.fillMaxWidth().padding(top = 2.dp, start = 3.dp)) {
                            Text("把自己的手记，安放好。", style = ShoujiType.pageTitle.copy(fontSize = 25.sp), color = colors.ink)
                            Spacer(Modifier.height(6.dp))
                            Text("没有账号，没有云端。一切只留在你的设备上。", style = ShoujiType.bodySmall, color = colors.inkSoft)
                        }
                    }
                    item { AppearanceCard(mode = state.themeMode, onMode = viewModel::setThemeMode) }
                    item {
                        UpdateCard(
                            update = state.update,
                            versionName = versionName,
                            backdrop = backdrop,
                            onCheck = { viewModel.checkForUpdate(manual = true) },
                            onDownload = viewModel::downloadUpdate,
                            onInstall = {
                                if (viewModel.canInstallPackages()) {
                                    viewModel.installDownloadedUpdate()
                                } else {
                                    installPermissionLauncher.launch(viewModel.installPermissionIntent())
                                }
                            },
                            onOpenRelease = viewModel::openReleasePage,
                        )
                    }
                    item {
                        DataCard(
                            notes = notes.size,
                            photos = imageCount,
                            drafts = notes.count { it.isDraft },
                            words = totalWords,
                            enabled = state.busy == null,
                            onExport = {
                                if (notes.isEmpty()) viewModel.showSnackbar("还没有可以导出的手记")
                                else exportLauncher.launch(Formatters.backupName())
                            },
                            onImport = { importLauncher.launch(arrayOf("*/*")) },
                        )
                    }
                    item { AboutCard(versionName = versionName, onShowLicenses = { showLicenses = true }) }
                    item {
                        SolidDangerRow(onClick = { if (notes.isNotEmpty()) showClearConfirm = true }, enabled = notes.isNotEmpty())
                    }
                    item {
                        Text(
                            "手记 $versionName  ·  纯本地存储 · 新建时自动定位",
                            style = ShoujiType.caption.copy(letterSpacing = 0.5.sp),
                            color = colors.inkFaint,
                            textAlign = TextAlign.Center,
                            modifier = Modifier.fillMaxWidth().padding(top = 4.dp),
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

        Row(
            Modifier
                .align(Alignment.TopCenter)
                .fillMaxWidth()
                .statusBarsPadding()
                .padding(horizontal = 16.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            GlassIconButton(
                icon = ShoujiIcons.ArrowLeft,
                contentDescription = "返回",
                onClick = viewModel::goHome,
                backdrop = backdrop,
            )
            Spacer(Modifier.weight(1f))
            GlassSurface(
                backdrop = backdrop,
                shape = CircleShape,
                strong = true,
                modifier = Modifier.height(44.dp),
                contentPadding = PaddingValues(horizontal = 19.dp),
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(ShoujiIcons.Tune, null, tint = colors.glassInk, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(7.dp))
                    Text("设置与数据", style = ShoujiType.label.copy(fontWeight = FontWeight.SemiBold), color = colors.glassInk)
                }
            }
            Spacer(Modifier.weight(1f))
            Spacer(Modifier.size(46.dp))
        }

        GlassBusyOverlay(state.busy, backdrop, Modifier.align(Alignment.Center))

        if (showClearConfirm) {
            ConfirmSheet(
                backdrop = backdrop,
                title = "清空全部手记？",
                message = "将删除本机的 ${notes.size} 篇手记、$imageCount 张照片和全部排版记录，且无法恢复。\n建议先导出一份备份。",
                primaryLabel = "清空全部",
                onPrimary = {
                    showClearConfirm = false
                    viewModel.clearAllData()
                },
                secondaryLabel = "再想想",
                onSecondary = { showClearConfirm = false },
                onDismiss = { showClearConfirm = false },
                danger = true,
            )
        }
        if (showLicenses) {
            LicenseSheet(backdrop = backdrop, onDismiss = { showLicenses = false })
        }

        SnackbarMessageHost(
            message = state.snackbar,
            backdrop = backdrop,
            onDismiss = viewModel::dismissSnackbar,
            onAction = viewModel::onSnackbarAction,
            modifier = Modifier.align(Alignment.BottomCenter).navigationBarsPadding().padding(bottom = 20.dp, start = 18.dp, end = 18.dp),
        )
    }
}

@Composable
private fun SettingsCard(
    modifier: Modifier = Modifier,
    content: @Composable ColumnScope.() -> Unit,
) {
    val colors = ShoujiTheme.colors
    val shape = RoundedCornerShape(28.dp)
    Column(
        modifier
            .fillMaxWidth()
            .clip(shape)
            .background(colors.card.copy(alpha = if (colors.isDark) 0.94f else 0.96f))
            .border(1.dp, if (colors.isDark) colors.hairline else Color.White.copy(alpha = 0.90f), shape)
            .padding(horizontal = 18.dp, vertical = 18.dp),
        content = content,
    )
}

@Composable
private fun SectionEyebrow(icon: ImageVector, title: String) {
    val colors = ShoujiTheme.colors
    Row(verticalAlignment = Alignment.CenterVertically) {
        Box(
            Modifier.size(26.dp).clip(CircleShape).background(colors.accent.copy(alpha = 0.12f)),
            contentAlignment = Alignment.Center,
        ) {
            Icon(icon, null, tint = colors.accent, modifier = Modifier.size(14.dp))
        }
        Spacer(Modifier.width(9.dp))
        Text(title, style = ShoujiType.label.copy(fontWeight = FontWeight.SemiBold, letterSpacing = 0.6.sp), color = colors.inkSoft)
    }
}

@Composable
private fun AppearanceCard(mode: ThemeMode, onMode: (ThemeMode) -> Unit) {
    val colors = ShoujiTheme.colors
    SettingsCard {
        SectionEyebrow(ShoujiIcons.Sun, "外观")
        Spacer(Modifier.height(15.dp))
        Row(Modifier.fillMaxWidth(), Arrangement.spacedBy(8.dp)) {
            ThemeMode.entries.forEach { option ->
                val selected = option == mode
                val (label, icon) = when (option) {
                    ThemeMode.SYSTEM -> "跟随系统" to ShoujiIcons.Phone
                    ThemeMode.LIGHT -> "浅色" to ShoujiIcons.Sun
                    ThemeMode.DARK -> "深色" to ShoujiIcons.Moon
                }
                val source = remember { MutableInteractionSource() }
                val selectedFill = if (colors.isDark) colors.accent else colors.accent.ensureWhiteTextContrast()
                val selectedInk = if (colors.isDark) Color(0xFF2A1B16) else colors.onAccent
                Column(
                    Modifier
                        .weight(1f)
                        .clip(RoundedCornerShape(18.dp))
                        .background(if (selected) selectedFill else colors.cardSoft)
                        .clickable(interactionSource = source, indication = null, onClick = { onMode(option) })
                        .padding(vertical = 12.dp, horizontal = 6.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                ) {
                    Icon(icon, null, tint = if (selected) selectedInk else colors.inkSoft, modifier = Modifier.size(19.dp))
                    Spacer(Modifier.height(6.dp))
                    Text(label, style = ShoujiType.caption.copy(fontWeight = FontWeight.SemiBold), color = if (selected) selectedInk else colors.ink)
                }
            }
        }
        Spacer(Modifier.height(11.dp))
        Text(
            "无论浅色还是深色，图片和文字都会留在暖纸色的画布上。",
            style = ShoujiType.caption.copy(lineHeight = 18.sp),
            color = colors.inkFaint,
        )
    }
}

@Composable
private fun DataCard(
    notes: Int,
    photos: Int,
    drafts: Int,
    words: Int,
    enabled: Boolean,
    onExport: () -> Unit,
    onImport: () -> Unit,
) {
    val colors = ShoujiTheme.colors
    SettingsCard {
        SectionEyebrow(ShoujiIcons.Shield, "数据与备份")
        Spacer(Modifier.height(16.dp))
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
            StatItem(value = notes, label = "篇手记", modifier = Modifier.weight(1f))
            StatItem(value = photos, label = "张照片", modifier = Modifier.weight(1f))
            StatItem(value = drafts, label = "篇草稿", modifier = Modifier.weight(1f))
            StatItem(value = words, label = "个字", modifier = Modifier.weight(1.2f))
        }
        Spacer(Modifier.height(16.dp))
        Box(Modifier.fillMaxWidth().height(1.dp).background(colors.hairline.copy(alpha = 0.8f)))
        Spacer(Modifier.height(8.dp))
        SettingsActionRow(
            icon = ShoujiIcons.Export,
            title = "导出手记备份",
            subtitle = "文字、排版和原图一起装进 .shouji.zip",
            enabled = enabled,
            onClick = onExport,
        )
        Box(Modifier.fillMaxWidth().height(1.dp).background(colors.hairline.copy(alpha = 0.6f)))
        SettingsActionRow(
            icon = ShoujiIcons.Import,
            title = "导入手记备份",
            subtitle = "合并到本机；已有的重复手记会自动跳过",
            enabled = enabled,
            onClick = onImport,
        )
        Spacer(Modifier.height(8.dp))
        Row(
            Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(16.dp))
                .background(colors.cardSoft.copy(alpha = 0.80f))
                .padding(horizontal = 12.dp, vertical = 10.dp),
            verticalAlignment = Alignment.Top,
        ) {
            Icon(ShoujiIcons.Shield, null, tint = colors.sage, modifier = Modifier.padding(top = 1.dp).size(15.dp))
            Spacer(Modifier.width(8.dp))
            Text(
                "通过系统文件选择器读写，不需要存储权限。导入前会校验文件与图片，失败不会改动现有手记。",
                style = ShoujiType.caption.copy(lineHeight = 18.sp),
                color = colors.inkSoft,
            )
        }
    }
}

@Composable
private fun StatItem(value: Int, label: String, modifier: Modifier = Modifier) {
    val colors = ShoujiTheme.colors
    Column(modifier, horizontalAlignment = Alignment.Start) {
        Text(value.toString(), style = ShoujiType.numeric.copy(fontSize = 28.sp, lineHeight = 32.sp), color = colors.ink)
        Spacer(Modifier.height(2.dp))
        Text(label, style = ShoujiType.caption, color = colors.inkFaint)
    }
}

@Composable
private fun SettingsActionRow(
    icon: ImageVector,
    title: String,
    subtitle: String,
    enabled: Boolean,
    onClick: () -> Unit,
) {
    val colors = ShoujiTheme.colors
    PressableRow(
        onClick = onClick,
        enabled = enabled,
        modifier = Modifier.fillMaxWidth().padding(vertical = 7.dp),
    ) {
        Box(
            Modifier
                .size(42.dp)
                .clip(RoundedCornerShape(14.dp))
                .background(colors.accent.copy(alpha = if (enabled) 0.13f else 0.06f)),
            contentAlignment = Alignment.Center,
        ) {
            Icon(icon, null, tint = colors.accent.copy(alpha = if (enabled) 1f else 0.38f), modifier = Modifier.size(20.dp))
        }
        Spacer(Modifier.width(12.dp))
        Column(Modifier.weight(1f)) {
            Text(title, style = ShoujiType.label.copy(fontWeight = FontWeight.SemiBold, fontSize = 14.sp), color = colors.ink.copy(alpha = if (enabled) 1f else 0.42f))
            Spacer(Modifier.height(2.dp))
            Text(subtitle, style = ShoujiType.caption.copy(lineHeight = 17.sp), color = colors.inkFaint)
        }
        Spacer(Modifier.width(8.dp))
        Icon(ShoujiIcons.ChevronRight, null, tint = colors.inkFaint.copy(alpha = if (enabled) 1f else 0.35f), modifier = Modifier.size(18.dp))
    }
}

@Composable
private fun AboutCard(versionName: String, onShowLicenses: () -> Unit) {
    val colors = ShoujiTheme.colors
    SettingsCard {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Image(
                painter = painterResource(R.drawable.ic_app_mark),
                contentDescription = "手记图标",
                modifier = Modifier.size(58.dp).clip(RoundedCornerShape(16.dp)),
            )
            Spacer(Modifier.width(13.dp))
            Column(Modifier.weight(1f)) {
                Row(verticalAlignment = Alignment.Bottom) {
                    Text("手记", style = ShoujiType.sectionTitle.copy(fontSize = 23.sp, fontWeight = FontWeight.Bold), color = colors.ink)
                    Spacer(Modifier.width(7.dp))
                    Text("v$versionName", style = ShoujiType.caption.copy(letterSpacing = 0.6.sp), color = colors.inkFaint, modifier = Modifier.padding(bottom = 3.dp))
                }
                Spacer(Modifier.height(3.dp))
                Text("随手记一下。", style = ShoujiType.italic.copy(fontSize = 14.sp), color = colors.inkSoft)
            }
        }
        Spacer(Modifier.height(17.dp))
        Box(Modifier.fillMaxWidth().height(1.dp).background(colors.hairline.copy(alpha = 0.8f)))
        Spacer(Modifier.height(15.dp))
        Row(verticalAlignment = Alignment.Top) {
            Box(
                Modifier.size(32.dp).clip(CircleShape).background(colors.accent.copy(alpha = 0.12f)),
                contentAlignment = Alignment.Center,
            ) {
                Icon(ShoujiIcons.Sparkles, null, tint = colors.accent, modifier = Modifier.size(17.dp))
            }
            Spacer(Modifier.width(11.dp))
            Column {
                Text("端侧智能，不上传任何内容", style = ShoujiType.label.copy(fontWeight = FontWeight.SemiBold), color = colors.ink)
                Spacer(Modifier.height(4.dp))
                Text(
                    "标题提炼、情绪理解、取色、智能裁切与版式推荐全部在本机离线完成，没有云端大模型。手记内容与照片不会上传，也不进入系统云备份。新建手记时会自动获取一次位置：经纬度只用于解析城市名（直连地名服务，忽略系统代理），手记里保存的是城市名，不会显示坐标。",
                    style = ShoujiType.caption.copy(lineHeight = 19.sp),
                    color = colors.inkSoft,
                )
            }
        }
        Spacer(Modifier.height(15.dp))
        Row(verticalAlignment = Alignment.Top) {
            Box(
                Modifier.size(32.dp).clip(CircleShape).background(colors.sage.copy(alpha = 0.16f)),
                contentAlignment = Alignment.Center,
            ) {
                Icon(ShoujiIcons.Shield, null, tint = colors.sage, modifier = Modifier.size(17.dp))
            }
            Spacer(Modifier.width(11.dp))
            Column {
                Text("液态玻璃 · 以 GlassUI 安卓端为基石", style = ShoujiType.label.copy(fontWeight = FontWeight.SemiBold), color = colors.ink)
                Spacer(Modifier.height(4.dp))
                Text(
                    "悬浮胶囊、按钮与底部面板采用 GlassUI 的 miuix-glass 管线：GPU 模糊、1.5× 鲜活度、SDF 边缘折射；顶部纱幕移植自 LiquidTopBlur 的五级高斯金字塔。库的加色描边在部分设备上会出现白边，这里改用干净的抗锯齿细边。",
                    style = ShoujiType.caption.copy(lineHeight = 19.sp),
                    color = colors.inkSoft,
                )
            }
        }
        Spacer(Modifier.height(16.dp))
        val source = remember { MutableInteractionSource() }
        Row(
            Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(16.dp))
                .background(colors.cardSoft.copy(alpha = 0.75f))
                .clickable(interactionSource = source, indication = null, onClick = onShowLicenses)
                .padding(horizontal = 13.dp, vertical = 11.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Icon(ShoujiIcons.Info, null, tint = colors.inkSoft, modifier = Modifier.size(16.dp))
            Spacer(Modifier.width(8.dp))
            Text("开源组件与许可", style = ShoujiType.label, color = colors.inkSoft, modifier = Modifier.weight(1f))
            Icon(ShoujiIcons.ChevronRight, null, tint = colors.inkFaint, modifier = Modifier.size(17.dp))
        }
    }
}

@Composable
private fun UpdateCard(
    update: UpdateState,
    versionName: String,
    backdrop: top.yukonga.miuix.kmp.blur.Backdrop,
    onCheck: () -> Unit,
    onDownload: () -> Unit,
    onInstall: () -> Unit,
    onOpenRelease: (String?) -> Unit,
) {
    val colors = ShoujiTheme.colors
    val failed = update as? UpdateState.Failed
    val canCheck = update is UpdateState.Idle || update is UpdateState.UpToDate ||
        (failed != null && failed.release == null)
    SettingsCard {
        SectionEyebrow(ShoujiIcons.Refresh, "应用更新")
        Spacer(Modifier.height(14.dp))
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f)) {
                Text(
                    "当前版本 v$versionName",
                    style = ShoujiType.label.copy(fontWeight = FontWeight.SemiBold, fontSize = 14.sp),
                    color = colors.ink,
                )
                Spacer(Modifier.height(3.dp))
                Text(
                    text = updateCaption(update),
                    style = ShoujiType.caption.copy(lineHeight = 17.sp),
                    color = colors.inkFaint,
                )
            }
            Spacer(Modifier.width(10.dp))
            when {
                update is UpdateState.Checking -> CircularProgressIndicator(
                    color = colors.accent,
                    strokeWidth = 2.5.dp,
                    modifier = Modifier.size(26.dp),
                )
                canCheck -> GlassPillButton(
                    text = if (failed != null) "重试" else if (update is UpdateState.UpToDate) "再检查" else "检查更新",
                    onClick = onCheck,
                    backdrop = backdrop,
                    height = 40.dp,
                    horizontalPadding = 15.dp,
                    textStyle = ShoujiType.buttonSmall,
                )
            }
        }
        when (update) {
            is UpdateState.Available -> AvailableUpdateBlock(
                release = update.release,
                backdrop = backdrop,
                onDownload = onDownload,
                onOpenRelease = onOpenRelease,
            )
            is UpdateState.Downloading -> DownloadingUpdateBlock(update)
            is UpdateState.ReadyToInstall -> ReadyUpdateBlock(
                release = update.release,
                backdrop = backdrop,
                onInstall = onInstall,
                onOpenRelease = onOpenRelease,
            )
            is UpdateState.Failed -> if (update.release != null) {
                FailedUpdateBlock(
                    release = update.release,
                    backdrop = backdrop,
                    onDownload = onDownload,
                    onOpenRelease = onOpenRelease,
                )
            }
            else -> Unit
        }
    }
}

private fun updateCaption(update: UpdateState): String = when (update) {
    UpdateState.Idle -> "从 GitHub 发布页检查新版本，下载后校验安装包再安装。"
    UpdateState.Checking -> "正在检查更新…"
    UpdateState.UpToDate -> "已经是最新版本。"
    is UpdateState.Available -> "发现新版本 v${update.release.versionName}"
    is UpdateState.Downloading -> "正在下载 v${update.release.versionName}…"
    is UpdateState.ReadyToInstall -> "v${update.release.versionName} 已下载并通过校验"
    is UpdateState.Failed -> update.message
}

@Composable
private fun UpdateDivider() {
    Box(Modifier.fillMaxWidth().height(1.dp).background(ShoujiTheme.colors.hairline.copy(alpha = 0.75f)))
}

@Composable
private fun AvailableUpdateBlock(
    release: UpdateRelease,
    backdrop: top.yukonga.miuix.kmp.blur.Backdrop,
    onDownload: () -> Unit,
    onOpenRelease: (String?) -> Unit,
) {
    val colors = ShoujiTheme.colors
    Spacer(Modifier.height(12.dp))
    UpdateDivider()
    Spacer(Modifier.height(11.dp))
    if (release.notes.isNotBlank()) {
        Text(
            text = release.notes,
            style = ShoujiType.caption.copy(lineHeight = 19.sp),
            color = colors.inkSoft,
            maxLines = 8,
            overflow = TextOverflow.Ellipsis,
        )
        Spacer(Modifier.height(9.dp))
    }
    val date = release.publishedAt.take(10)
    val meta = buildList {
        if (release.apkSize > 0) add(formatFileSize(release.apkSize))
        if (date.length == 10 && date[4] == '-') add(date)
    }.joinToString(" · ")
    if (meta.isNotEmpty()) {
        Text(meta, style = ShoujiType.caption.copy(fontSize = 10.5.sp), color = colors.inkFaint)
        Spacer(Modifier.height(12.dp))
    }
    Row(horizontalArrangement = Arrangement.spacedBy(9.dp), verticalAlignment = Alignment.CenterVertically) {
        if (!release.apkUrl.isNullOrBlank()) {
            GlassPillButton(
                text = "下载更新",
                icon = ShoujiIcons.Import,
                onClick = onDownload,
                backdrop = backdrop,
                tint = colors.accent.copy(alpha = if (colors.isDark) 0.92f else 0.90f),
                contentColor = colors.onAccent,
                height = 42.dp,
                horizontalPadding = 16.dp,
                textStyle = ShoujiType.buttonSmall,
            )
        }
        GlassPillButton(
            text = if (release.apkUrl.isNullOrBlank()) "打开发布页" else "发布页",
            icon = ShoujiIcons.ArrowUpRight,
            onClick = { onOpenRelease(release.htmlUrl) },
            backdrop = backdrop,
            height = 42.dp,
            horizontalPadding = 14.dp,
            textStyle = ShoujiType.buttonSmall,
        )
    }
}

@Composable
private fun DownloadingUpdateBlock(update: UpdateState.Downloading) {
    val colors = ShoujiTheme.colors
    val fraction = if (update.total > 0) {
        (update.downloaded.toFloat() / update.total).coerceIn(0f, 1f)
    } else {
        0f
    }
    Spacer(Modifier.height(13.dp))
    Box(Modifier.fillMaxWidth().height(6.dp).clip(CircleShape).background(colors.cardSoft)) {
        if (fraction > 0f) {
            Box(Modifier.fillMaxWidth(fraction).fillMaxHeight().background(colors.accent, CircleShape))
        }
    }
    Spacer(Modifier.height(7.dp))
    Text(
        text = if (update.total > 0) {
            "${(fraction * 100).toInt()}% · ${formatFileSize(update.downloaded)} / ${formatFileSize(update.total)}"
        } else {
            "已下载 ${formatFileSize(update.downloaded)}"
        },
        style = ShoujiType.caption,
        color = colors.inkFaint,
    )
}

@Composable
private fun ReadyUpdateBlock(
    release: UpdateRelease,
    backdrop: top.yukonga.miuix.kmp.blur.Backdrop,
    onInstall: () -> Unit,
    onOpenRelease: (String?) -> Unit,
) {
    val colors = ShoujiTheme.colors
    Spacer(Modifier.height(12.dp))
    UpdateDivider()
    Spacer(Modifier.height(11.dp))
    Text(
        "安装包已通过校验。",
        style = ShoujiType.label.copy(fontWeight = FontWeight.SemiBold, fontSize = 13.sp),
        color = colors.accent,
    )
    Spacer(Modifier.height(4.dp))
    Text(
        "点「安装更新」交给系统安装；如果系统提示允许安装未知应用，按提示打开即可。",
        style = ShoujiType.caption.copy(lineHeight = 18.sp),
        color = colors.inkSoft,
    )
    Spacer(Modifier.height(12.dp))
    Row(horizontalArrangement = Arrangement.spacedBy(9.dp), verticalAlignment = Alignment.CenterVertically) {
        GlassPillButton(
            text = "安装更新",
            icon = ShoujiIcons.Check,
            onClick = onInstall,
            backdrop = backdrop,
            tint = colors.accent.copy(alpha = if (colors.isDark) 0.92f else 0.90f),
            contentColor = colors.onAccent,
            height = 44.dp,
            horizontalPadding = 18.dp,
            textStyle = ShoujiType.buttonSmall,
        )
        GlassPillButton(
            text = "发布页",
            icon = ShoujiIcons.ArrowUpRight,
            onClick = { onOpenRelease(release.htmlUrl) },
            backdrop = backdrop,
            height = 44.dp,
            horizontalPadding = 14.dp,
            textStyle = ShoujiType.buttonSmall,
        )
    }
}

@Composable
private fun FailedUpdateBlock(
    release: UpdateRelease,
    backdrop: top.yukonga.miuix.kmp.blur.Backdrop,
    onDownload: () -> Unit,
    onOpenRelease: (String?) -> Unit,
) {
    val colors = ShoujiTheme.colors
    Spacer(Modifier.height(12.dp))
    UpdateDivider()
    Spacer(Modifier.height(12.dp))
    Row(horizontalArrangement = Arrangement.spacedBy(9.dp), verticalAlignment = Alignment.CenterVertically) {
        if (!release.apkUrl.isNullOrBlank()) {
            GlassPillButton(
                text = "重新下载",
                icon = ShoujiIcons.Import,
                onClick = onDownload,
                backdrop = backdrop,
                tint = colors.accent.copy(alpha = if (colors.isDark) 0.92f else 0.90f),
                contentColor = colors.onAccent,
                height = 42.dp,
                horizontalPadding = 16.dp,
                textStyle = ShoujiType.buttonSmall,
            )
        }
        GlassPillButton(
            text = "发布页",
            icon = ShoujiIcons.ArrowUpRight,
            onClick = { onOpenRelease(release.htmlUrl) },
            backdrop = backdrop,
            height = 42.dp,
            horizontalPadding = 14.dp,
            textStyle = ShoujiType.buttonSmall,
        )
    }
}

private fun formatFileSize(bytes: Long): String = when {
    bytes >= 1024L * 1024L -> "%.1f MB".format(bytes / 1024.0 / 1024.0)
    bytes >= 1024L -> "${bytes / 1024} KB"
    else -> "$bytes B"
}

@Composable
private fun SolidDangerRow(onClick: () -> Unit, enabled: Boolean) {
    val colors = ShoujiTheme.colors
    val danger = Color(0xFFC85747).let { if (colors.isDark) Color(0xFFF08C7B) else it }
    val source = remember { MutableInteractionSource() }
    Row(
        Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(24.dp))
            .background(if (colors.isDark) colors.card.copy(alpha = 0.72f) else colors.card.copy(alpha = 0.82f))
            .border(1.dp, danger.copy(alpha = if (enabled) 0.20f else 0.08f), RoundedCornerShape(24.dp))
            .clickable(interactionSource = source, indication = null, enabled = enabled, onClick = onClick)
            .padding(horizontal = 17.dp, vertical = 15.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(ShoujiIcons.Trash, null, tint = danger.copy(alpha = if (enabled) 0.9f else 0.35f), modifier = Modifier.size(19.dp))
        Spacer(Modifier.width(11.dp))
        Column(Modifier.weight(1f)) {
            Text("清空本机手记", style = ShoujiType.label.copy(fontWeight = FontWeight.SemiBold), color = danger.copy(alpha = if (enabled) 1f else 0.4f))
            Spacer(Modifier.height(2.dp))
            Text("删除全部文字、照片与排版记录，操作前建议先导出备份", style = ShoujiType.caption.copy(lineHeight = 17.sp), color = colors.inkFaint)
        }
        Icon(ShoujiIcons.ChevronRight, null, tint = danger.copy(alpha = if (enabled) 0.65f else 0.25f), modifier = Modifier.size(18.dp))
    }
}

@Composable
private fun LicenseSheet(backdrop: top.yukonga.miuix.kmp.blur.Backdrop, onDismiss: () -> Unit) {
    val colors = ShoujiTheme.colors
    GlassSheet(backdrop = backdrop, onDismiss = onDismiss) {
        Text("开源组件与致谢", style = ShoujiType.sectionTitle.copy(fontSize = 22.sp), color = colors.ink)
        Spacer(Modifier.height(11.dp))
        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
            LicenseBlock(
                title = "GlassUI · Android Liquid Glass",
                body = "Genlue/GlassUI（Apache-2.0）。安卓端悬浮玻璃按钮、胶囊与底部面板基于其 android-overlay 中的 miuix-glass、miuix-blur、miuix-material 与 miuix-ui（Miuix 0.9.5 · 07186eb），并按其清晰液态玻璃管线渲染。",
            )
            LicenseBlock(
                title = "Miuix",
                body = "compose-miuix-ui/miuix（Apache-2.0）。提供液态玻璃材质、RuntimeShader 透镜与模糊采样基础设施。",
            )
            LicenseBlock(
                title = "Kotlin · Jetpack Compose · AndroidX",
                body = "Apache-2.0。手记的界面、图片处理、本地存储与备份均由这些开源组件构建。",
            )
            LicenseBlock(
                title = "图标与文字",
                body = "应用图标由你提供的 1254×1254 素材重新居中裁切并适配圆角与自适应图标；界面线稿为手记原创。完整声明与许可文本见源码仓库 THIRD_PARTY_NOTICES.md。",
            )
        }
        Spacer(Modifier.height(18.dp))
        SolidSheetButton(
            text = "知道了",
            onClick = onDismiss,
            modifier = Modifier.fillMaxWidth(),
        )
    }
}

@Composable
private fun LicenseBlock(title: String, body: String) {
    val colors = ShoujiTheme.colors
    Column(
        Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(18.dp))
            .background(colors.cardSoft.copy(alpha = 0.75f))
            .padding(horizontal = 14.dp, vertical = 11.dp),
    ) {
        Text(title, style = ShoujiType.label.copy(fontWeight = FontWeight.SemiBold), color = colors.ink)
        Spacer(Modifier.height(4.dp))
        Text(body, style = ShoujiType.caption.copy(lineHeight = 19.sp), color = colors.inkSoft)
    }
}
