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
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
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
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.shouji.notes.BusyKind
import com.shouji.notes.R
import com.shouji.notes.ShoujiUiState
import com.shouji.notes.ShoujiViewModel
import com.shouji.notes.LocalModelUiState
import com.shouji.notes.TitleAssistUiState
import com.shouji.notes.core.CloudBalance
import com.shouji.notes.core.HomeLayout
import com.shouji.notes.core.TitleAssist
import com.shouji.notes.core.TitleEngineMode
import com.shouji.notes.core.TitleReasoning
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
    var showLocalModel by remember { mutableStateOf(false) }
    var showCloudApi by remember { mutableStateOf(false) }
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
                            Text("没有账号。内容只留在设备上；标题助手可选本地模型或你配置的外部 API。", style = ShoujiType.bodySmall, color = colors.inkSoft)
                        }
                    }
                    item { AppearanceCard(mode = state.themeMode, onMode = viewModel::setThemeMode) }
                    item { HomeLayoutCard(columns = state.homeColumns, onColumns = viewModel::setHomeColumns) }
                    item {
                        TitleAssistantCard(
                            assist = state.titleAssist,
                            onMode = viewModel::setTitleEngineMode,
                            onOpenLocal = { showLocalModel = true },
                            onOpenCloud = { showCloudApi = true },
                        )
                    }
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
                            "Marble $versionName  ·  本地存储 · 标题助手可选离线模型或外部 API",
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
        if (showLocalModel) {
            LocalModelSheet(
                backdrop = backdrop,
                local = state.titleAssist.local,
                onDownload = viewModel::downloadLocalModel,
                onPause = viewModel::cancelLocalModelDownload,
                onDelete = viewModel::deleteLocalModel,
                onDismiss = { showLocalModel = false },
            )
        }
        if (showCloudApi) {
            CloudApiSheet(
                backdrop = backdrop,
                assist = state.titleAssist,
                onFetchModels = viewModel::fetchTitleModels,
                onFetchBalance = viewModel::fetchCloudBalance,
                onSave = viewModel::saveCloudTitleConfig,
                onDismiss = { showCloudApi = false },
            )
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
private fun HomeLayoutCard(columns: Int, onColumns: (Int) -> Unit) {
    val colors = ShoujiTheme.colors
    SettingsCard {
        SectionEyebrow(ShoujiIcons.Grid, "首页瀑布流")
        Spacer(Modifier.height(15.dp))
        Row(Modifier.fillMaxWidth(), Arrangement.spacedBy(8.dp)) {
            for (option in HomeLayout.MIN_COLUMNS..HomeLayout.MAX_COLUMNS) {
                val selected = option == columns
                val source = remember { MutableInteractionSource() }
                val selectedFill = if (colors.isDark) colors.accent else colors.accent.ensureWhiteTextContrast()
                val selectedInk = if (colors.isDark) Color(0xFF2A1B16) else colors.onAccent
                Column(
                    Modifier
                        .weight(1f)
                        .clip(RoundedCornerShape(18.dp))
                        .background(if (selected) selectedFill else colors.cardSoft)
                        .clickable(
                            interactionSource = source,
                            indication = null,
                            role = Role.Button,
                            onClickLabel = "$option 列瀑布流",
                        ) { onColumns(option) }
                        .semantics { this.selected = selected }
                        .padding(vertical = 12.dp, horizontal = 6.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                ) {
                    ColumnPreview(
                        columns = option,
                        tint = if (selected) selectedInk else colors.inkSoft,
                        modifier = Modifier.width(34.dp).height(28.dp),
                    )
                    Spacer(Modifier.height(6.dp))
                    Text(
                        text = "$option 列",
                        style = ShoujiType.caption.copy(fontWeight = FontWeight.SemiBold),
                        color = if (selected) selectedInk else colors.ink,
                    )
                }
            }
        }
        Spacer(Modifier.height(11.dp))
        Text(
            text = when (columns) {
                2 -> "两列 · 错落瀑布流：照片做主，最多三行标题与三行摘录；纯文字卡片收成短札。"
                3 -> "三列 · 封面速览：方形封面、两行短标题与时间，适合快速翻看。"
                else -> "一列 · 整张纸片完整展开：保留杂志式的标题、正文与照片，一路向下读。"
            },
            style = ShoujiType.caption.copy(lineHeight = 18.sp),
            color = colors.inkFaint,
        )
    }
}

@Composable
private fun ColumnPreview(columns: Int, tint: Color, modifier: Modifier = Modifier) {
    Row(modifier, horizontalArrangement = Arrangement.spacedBy(2.dp)) {
        repeat(columns) { column ->
            Column(Modifier.weight(1f).fillMaxHeight(), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                val heights = when (columns) {
                    1 -> listOf(0.52f, 0.34f)
                    2 -> if (column == 0) listOf(0.42f, 0.46f) else listOf(0.56f, 0.28f)
                    else -> listOf(0.36f, 0.26f, 0.18f)
                }
                heights.forEach { fraction ->
                    Box(
                        Modifier
                            .fillMaxWidth()
                            .fillMaxHeight(fraction)
                            .clip(RoundedCornerShape(2.5.dp))
                            .background(tint.copy(alpha = 0.72f)),
                    )
                }
            }
        }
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
            subtitle = "文字、排版和原图一起装进 .marble.zip",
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
                contentDescription = "Marble 图标",
                modifier = Modifier.size(58.dp).clip(RoundedCornerShape(16.dp)),
            )
            Spacer(Modifier.width(13.dp))
            Column(Modifier.weight(1f)) {
                Row(verticalAlignment = Alignment.Bottom) {
                    Text("Marble", style = ShoujiType.sectionTitle.copy(fontSize = 23.sp, fontWeight = FontWeight.Bold), color = colors.ink)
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
                Text("默认离线，联网由你决定", style = ShoujiType.label.copy(fontWeight = FontWeight.SemiBold), color = colors.ink)
                Spacer(Modifier.height(4.dp))
                Text(
                    "情绪理解、取色、智能裁切与版式推荐在本机完成。只有拟标题这一件事可能联网：内置逻辑不联网；「本地模型」下载后全程离线；只有你主动配置并选用「外部 API」时，才会把拟题所需的手记文字和所选照片发给你填写的服务。手记不会进入系统云备份。新建手记时会自动获取一次位置：经纬度只用于解析城市名（直连地名服务，忽略系统代理），手记里保存的是城市名，不会显示坐标。",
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
                body = "Apache-2.0。Marble 的界面、图片处理、本地存储与备份均由这些开源组件构建。",
            )
            LicenseBlock(
                title = "llama.cpp · libmtmd",
                body = "MIT License（ggml-org/llama.cpp，b11938）。本地标题模型以静态链接的原生库形式随 APK 分发，推理只在本机进行。",
            )
            LicenseBlock(
                title = "VisionPsy2-850M-GGUF",
                body = "Apache-2.0（qvac/VisionPsy2-850M-GGUF，基于 Qwen/Qwen3.5-0.8B）。模型权重不随应用打包，仅在设置页由你点击后下载到应用私有目录；不使用或删除模型不会影响其他功能。",
            )
            LicenseBlock(
                title = "图标与文字",
                body = "应用图标基于提供的 1254×1254 玻璃弹珠罐插画，裁切为以罐口与弹珠为中心的方形，并适配圆角、圆形与单色主题图标；界面线稿为 Marble 原创。完整声明与许可文本见源码仓库 THIRD_PARTY_NOTICES.md。",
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

// ---- Title assistant: local model & cloud API -------------------------------

@Composable
private fun TitleAssistantCard(
    assist: TitleAssistUiState,
    onMode: (TitleEngineMode) -> Unit,
    onOpenLocal: () -> Unit,
    onOpenCloud: () -> Unit,
) {
    val colors = ShoujiTheme.colors
    SettingsCard {
        SectionEyebrow(ShoujiIcons.Sparkles, "标题助手")
        Spacer(Modifier.height(8.dp))
        Text(
            "起标题不再抢在新建时。点「一键成稿」、准备确认这篇手记时，才按照片和文字拟题，由你确定或修改。",
            style = ShoujiType.caption.copy(lineHeight = 18.sp),
            color = colors.inkFaint,
        )
        Spacer(Modifier.height(13.dp))
        Row(Modifier.fillMaxWidth(), Arrangement.spacedBy(8.dp)) {
            TitleEngineMode.entries.forEach { option ->
                val selected = option == assist.mode
                val source = remember { MutableInteractionSource() }
                val selectedFill = if (colors.isDark) colors.accent else colors.accent.ensureWhiteTextContrast()
                val selectedInk = if (colors.isDark) Color(0xFF2A1B16) else colors.onAccent
                Column(
                    Modifier
                        .weight(1f)
                        .clip(RoundedCornerShape(16.dp))
                        .background(if (selected) selectedFill else colors.cardSoft)
                        .clickable(interactionSource = source, indication = null, onClick = { onMode(option) })
                        .padding(vertical = 10.dp, horizontal = 3.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                ) {
                    Text(
                        option.label,
                        style = ShoujiType.caption.copy(fontWeight = FontWeight.SemiBold),
                        color = if (selected) selectedInk else colors.ink,
                        maxLines = 1,
                    )
                }
            }
        }
        Spacer(Modifier.height(9.dp))
        Text(assist.mode.caption, style = ShoujiType.caption.copy(lineHeight = 18.sp), color = colors.inkFaint)
        Spacer(Modifier.height(12.dp))
        Box(Modifier.fillMaxWidth().height(1.dp).background(colors.hairline.copy(alpha = 0.7f)))
        Spacer(Modifier.height(4.dp))
        TitleAssistLinkRow(
            icon = ShoujiIcons.Sparkles,
            title = "本地模型 · VisionPsy2-850M",
            subtitle = localModelSubtitle(assist.local),
            onClick = onOpenLocal,
            progress = if (assist.local.downloading) localFraction(assist.local) else null,
        )
        Box(Modifier.fillMaxWidth().height(1.dp).background(colors.hairline.copy(alpha = 0.5f)))
        TitleAssistLinkRow(
            icon = ShoujiIcons.ArrowUpRight,
            title = "外部 API",
            subtitle = cloudSubtitle(assist),
            onClick = onOpenCloud,
        )
        val hint = titleAssistHint(assist)
        if (hint != null) {
            Spacer(Modifier.height(8.dp))
            Text(hint, style = ShoujiType.caption.copy(lineHeight = 18.sp), color = colors.accent)
        }
    }
}

private fun titleAssistHint(assist: TitleAssistUiState): String? = when (assist.mode) {
    TitleEngineMode.BUILT_IN -> null
    TitleEngineMode.LOCAL -> if (assist.local.installed) null
        else "还没下载本地模型：点「本地模型」下载后才会离线拟题，否则先用内置标题。"
    TitleEngineMode.CLOUD -> if (assist.cloudConfigured) null
        else "外部 API 还没配置完整：点「外部 API」填写 Key 并选择模型。"
    TitleEngineMode.CLOUD_FIRST -> when {
        assist.cloudConfigured -> null
        assist.local.installed -> "外部 API 还没配置：现在会用本地模型兜底。"
        else -> "云端和本地都还没准备好：拟题会先用内置逻辑；配置任意一个即可启用 AI 拟题。"
    }
}

private fun localFraction(local: LocalModelUiState): Float =
    if (local.totalBytes > 0L) (local.totalDownloaded.toFloat() / local.totalBytes.toFloat()).coerceIn(0f, 1f) else 0f

private fun localModelSubtitle(local: LocalModelUiState): String = when {
    local.downloading -> {
        val percent = (localFraction(local) * 100f).toInt()
        "正在下载 · " + percent + "% · " + formatFileSize(local.totalDownloaded) + " / " + formatFileSize(local.totalBytes)
    }
    local.installed -> "已下载 · " + formatFileSize(local.installedBytes) + " · 离线可用，点这里管理或删除"
    !local.error.isNullOrBlank() -> "下载失败：" + local.error + "（点这里重试）"
    local.paused -> "已暂停 · 已下载 " + formatFileSize(local.pendingBytes) + "，点这里继续"
    local.pendingBytes > 0L -> "已下载 " + formatFileSize(local.pendingBytes) + "（未完成），点这里继续"
    else -> "未下载 · 约 577 MB（主模型 + 视觉投影）"
}

private fun cloudSubtitle(assist: TitleAssistUiState): String {
    val host = runCatching { java.net.URI(assist.baseUrl).host }.getOrNull() ?: assist.baseUrl
    return when {
        assist.cloudConfigured -> host + " · " + assist.model + " · 推理强度：" + assist.reasoning.label
        assist.hasApiKey -> host + " · 还没选择模型，点这里完成配置"
        else -> "未配置 · 默认 DeepSeek，可接任意 OpenAI 兼容接口"
    }
}

@Composable
private fun TitleAssistLinkRow(
    icon: ImageVector,
    title: String,
    subtitle: String,
    onClick: () -> Unit,
    progress: Float? = null,
) {
    val colors = ShoujiTheme.colors
    PressableRow(
        onClick = onClick,
        modifier = Modifier.fillMaxWidth().padding(vertical = 7.dp),
    ) {
        Box(
            Modifier
                .size(42.dp)
                .clip(RoundedCornerShape(14.dp))
                .background(colors.accent.copy(alpha = 0.13f)),
            contentAlignment = Alignment.Center,
        ) {
            Icon(icon, null, tint = colors.accent, modifier = Modifier.size(20.dp))
        }
        Spacer(Modifier.width(12.dp))
        Column(Modifier.weight(1f)) {
            Text(title, style = ShoujiType.label.copy(fontWeight = FontWeight.SemiBold, fontSize = 14.sp), color = colors.ink)
            Spacer(Modifier.height(2.dp))
            Text(
                subtitle,
                style = ShoujiType.caption.copy(lineHeight = 17.sp),
                color = colors.inkFaint,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
            )
            if (progress != null) {
                Spacer(Modifier.height(7.dp))
                Box(Modifier.fillMaxWidth().height(5.dp).clip(CircleShape).background(colors.cardSoft)) {
                    if (progress > 0f) {
                        Box(Modifier.fillMaxWidth(progress).fillMaxHeight().background(colors.accent, CircleShape))
                    }
                }
            }
        }
        Spacer(Modifier.width(8.dp))
        Icon(ShoujiIcons.ChevronRight, null, tint = colors.inkFaint, modifier = Modifier.size(18.dp))
    }
}

@Composable
private fun LocalModelSheet(
    backdrop: top.yukonga.miuix.kmp.blur.Backdrop,
    local: LocalModelUiState,
    onDownload: () -> Unit,
    onPause: () -> Unit,
    onDelete: () -> Unit,
    onDismiss: () -> Unit,
) {
    val colors = ShoujiTheme.colors
    var confirmDelete by remember { mutableStateOf(false) }
    GlassSheet(backdrop = backdrop, onDismiss = onDismiss) {
        Text("本地模型 · VisionPsy2-850M", style = ShoujiType.sectionTitle.copy(fontSize = 22.sp), color = colors.ink)
        Spacer(Modifier.height(5.dp))
        Text(
            "qvac/VisionPsy2-850M-GGUF · Apache-2.0 · 约 8.5 亿参数的视觉语言模型（由 Qwen3.5-0.8B 微调）。",
            style = ShoujiType.caption.copy(lineHeight = 18.sp),
            color = colors.inkFaint,
        )
        Spacer(Modifier.height(12.dp))
        Column(
            Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(18.dp))
                .background(colors.cardSoft.copy(alpha = 0.80f))
                .padding(horizontal = 13.dp, vertical = 11.dp),
        ) {
            ModelFileRow("主模型 Q4_K_M", "VisionPsy2-850M-q4_k_m-imat.gguf", "463.7 MB")
            Spacer(Modifier.height(7.dp))
            ModelFileRow("视觉投影 Q8_0", "mmproj-VisionPsy2-850M-q8.gguf", "113.6 MB")
            Spacer(Modifier.height(8.dp))
            Text(
                "合计约 577 MB（十进制）。两个文件都下载并校验通过后才能离线拟题。",
                style = ShoujiType.caption.copy(fontSize = 11.sp, lineHeight = 16.sp),
                color = colors.inkFaint,
            )
        }
        Spacer(Modifier.height(12.dp))
        Text(
            "下载后只在本机运行：照片先在机内缩到最长边 512 px，再和文字一起交给模型拟题，不上传。首次加载模型会多等几秒。下载源为 Hugging Face，连不上时会自动换 hf-mirror 镜像；支持断点续传和 SHA-256 校验。",
            style = ShoujiType.caption.copy(lineHeight = 19.sp),
            color = colors.inkSoft,
        )
        Spacer(Modifier.height(14.dp))
        when {
            local.installed -> {
                Text(
                    "已下载，可离线拟题",
                    style = ShoujiType.label.copy(fontWeight = FontWeight.SemiBold, fontSize = 14.sp),
                    color = colors.accent,
                )
                Spacer(Modifier.height(4.dp))
                Text(
                    "占用空间 " + formatFileSize(local.installedBytes) + "。删除只移除模型文件，不影响手记和其他设置。",
                    style = ShoujiType.caption.copy(lineHeight = 18.sp),
                    color = colors.inkSoft,
                )
                Spacer(Modifier.height(12.dp))
                SolidSheetButton(
                    text = "删除本地模型",
                    onClick = { confirmDelete = true },
                    modifier = Modifier.fillMaxWidth(),
                    filled = false,
                    icon = ShoujiIcons.Trash,
                )
            }
            local.downloading -> {
                val fraction = localFraction(local)
                Text(
                    "正在下载 " + local.fileName,
                    style = ShoujiType.label.copy(fontWeight = FontWeight.SemiBold, fontSize = 13.sp),
                    color = colors.ink,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Spacer(Modifier.height(9.dp))
                Box(Modifier.fillMaxWidth().height(6.dp).clip(CircleShape).background(colors.cardSoft)) {
                    if (fraction > 0f) {
                        Box(Modifier.fillMaxWidth(fraction).fillMaxHeight().background(colors.accent, CircleShape))
                    }
                }
                Spacer(Modifier.height(7.dp))
                val percent = (fraction * 100f).toInt()
                Text(
                    percent.toString() + "% · " + formatFileSize(local.totalDownloaded) + " / " + formatFileSize(local.totalBytes),
                    style = ShoujiType.caption,
                    color = colors.inkFaint,
                )
                if (local.fileTotal > 0L) {
                    Spacer(Modifier.height(3.dp))
                    Text(
                        "当前文件 " + formatFileSize(local.fileDownloaded) + " / " + formatFileSize(local.fileTotal),
                        style = ShoujiType.caption.copy(fontSize = 11.sp),
                        color = colors.inkFaint,
                    )
                }
                Spacer(Modifier.height(12.dp))
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    SolidSheetButton(
                        text = "暂停下载",
                        onClick = onPause,
                        modifier = Modifier.weight(1f),
                        filled = false,
                    )
                    SolidSheetButton(
                        text = "删除",
                        onClick = { confirmDelete = true },
                        modifier = Modifier.weight(1f),
                        filled = false,
                        icon = ShoujiIcons.Trash,
                    )
                }
            }
            else -> {
                if (!local.error.isNullOrBlank()) {
                    Text(
                        "下载失败：" + local.error,
                        style = ShoujiType.caption.copy(lineHeight = 18.sp),
                        color = if (colors.isDark) Color(0xFFF08C7B) else Color(0xFFC85747),
                    )
                    Spacer(Modifier.height(8.dp))
                } else if (local.paused || local.pendingBytes > 0L) {
                    Text(
                        "已暂停，已下载 " + formatFileSize(local.pendingBytes) + "（未完成）。继续时会从断点接着下。",
                        style = ShoujiType.caption.copy(lineHeight = 18.sp),
                        color = colors.inkSoft,
                    )
                    Spacer(Modifier.height(8.dp))
                } else {
                    Text(
                        "还没下载。点下面的按钮开始，两段下载都完成后才能离线拟题。",
                        style = ShoujiType.caption.copy(lineHeight = 18.sp),
                        color = colors.inkSoft,
                    )
                    Spacer(Modifier.height(8.dp))
                }
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    SolidSheetButton(
                        text = if (local.pendingBytes > 0L) "继续下载" else "下载模型（约 577 MB）",
                        onClick = onDownload,
                        modifier = Modifier.weight(1f),
                        filled = true,
                        icon = ShoujiIcons.Import,
                    )
                    if (local.pendingBytes > 0L) {
                        SolidSheetButton(
                            text = "删除",
                            onClick = { confirmDelete = true },
                            modifier = Modifier.weight(0.45f),
                            filled = false,
                            icon = ShoujiIcons.Trash,
                        )
                    }
                }
            }
        }
        Spacer(Modifier.height(14.dp))
        SolidSheetButton(
            text = "关闭",
            onClick = onDismiss,
            modifier = Modifier.fillMaxWidth(),
            filled = false,
        )
    }
    if (confirmDelete) {
        ConfirmSheet(
            backdrop = backdrop,
            title = "删除本地模型？",
            message = "将移除已下载的 VisionPsy2-850M 主模型和视觉投影（约 550.6 MB）。手记不受影响，之后可以重新下载。",
            primaryLabel = "删除模型",
            onPrimary = {
                confirmDelete = false
                onDelete()
            },
            secondaryLabel = "先留着",
            onSecondary = { confirmDelete = false },
            onDismiss = { confirmDelete = false },
            danger = true,
        )
    }
}

@Composable
private fun ModelFileRow(label: String, name: String, size: String) {
    val colors = ShoujiTheme.colors
    Column(Modifier.fillMaxWidth()) {
        Text(
            label + " · " + size,
            style = ShoujiType.caption.copy(fontWeight = FontWeight.SemiBold),
            color = colors.ink,
        )
        Spacer(Modifier.height(2.dp))
        Text(
            name,
            style = ShoujiType.caption.copy(fontSize = 11.sp),
            color = colors.inkFaint,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
    }
}

@Composable
private fun CloudApiSheet(
    backdrop: top.yukonga.miuix.kmp.blur.Backdrop,
    assist: TitleAssistUiState,
    onFetchModels: (String, String?) -> Unit,
    onFetchBalance: (String, String?) -> Unit,
    onSave: (String, String?, String, TitleReasoning, Boolean) -> Boolean,
    onDismiss: () -> Unit,
) {
    val colors = ShoujiTheme.colors
    val danger = if (colors.isDark) Color(0xFFF08C7B) else Color(0xFFC85747)
    var baseUrl by remember { mutableStateOf(assist.baseUrl) }
    var apiKey by remember { mutableStateOf("") }
    var model by remember { mutableStateOf(assist.model) }
    var reasoning by remember { mutableStateOf(assist.reasoning) }
    var clearKey by remember { mutableStateOf(false) }
    var showKey by remember { mutableStateOf(false) }
    val normalizedBase = remember(baseUrl) { TitleAssist.normalizeBaseUrl(baseUrl) }
    val baseChanged = normalizedBase != null && normalizedBase != assist.baseUrl
    val modelsForBase = assist.modelsBaseUrl == normalizedBase && normalizedBase != null
    GlassSheet(backdrop = backdrop, onDismiss = onDismiss) {
        Text("外部 API · 标题生成", style = ShoujiType.sectionTitle.copy(fontSize = 22.sp), color = colors.ink)
        Spacer(Modifier.height(5.dp))
        Text(
            "OpenAI 兼容接口。默认地址是 DeepSeek；Base URL、API Key、模型和推理强度都由你决定，模型列表从接口实时获取，不预置几个固定选项。",
            style = ShoujiType.caption.copy(lineHeight = 19.sp),
            color = colors.ink.copy(alpha = 0.72f),
        )
        Spacer(Modifier.height(14.dp))
        SettingsFieldLabel("Base URL")
        SettingsInputField(
            value = baseUrl,
            onValueChange = { baseUrl = it },
            placeholder = TitleAssist.DEFAULT_BASE_URL,
        )
        Spacer(Modifier.height(5.dp))
        Text(
            "默认 https://api.deepseek.com ；填 /v1 结尾的地址也可以。",
            style = ShoujiType.caption.copy(fontSize = 11.sp, lineHeight = 16.sp),
            color = colors.inkFaint,
        )
        if (baseUrl.trim().startsWith("http://", ignoreCase = true)) {
            Spacer(Modifier.height(4.dp))
            Text(
                "当前是 http:// 地址，Key 和照片会以明文传输；只建议对局域网里的自建服务这样用。",
                style = ShoujiType.caption.copy(fontSize = 11.sp, lineHeight = 16.sp),
                color = danger,
            )
        }
        Spacer(Modifier.height(12.dp))
        SettingsFieldLabel("API Key")
        SettingsInputField(
            value = apiKey,
            onValueChange = {
                apiKey = it
                if (it.isNotBlank()) clearKey = false
            },
            placeholder = when {
                clearKey -> "保存后会清除已存 Key"
                assist.hasApiKey -> "已保存，留空保持不变"
                else -> "sk-…"
            },
            password = !showKey,
        )
        Spacer(Modifier.height(5.dp))
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            Text(
                when {
                    clearKey -> "保存后会清除已存的 Key"
                    assist.hasApiKey -> "已保存在本机（Keystore 加密），不写进备份"
                    else -> "只保存在本机（Keystore 加密）"
                },
                style = ShoujiType.caption.copy(fontSize = 11.sp, lineHeight = 16.sp),
                color = colors.inkFaint,
                modifier = Modifier.weight(1f),
            )
            Spacer(Modifier.width(8.dp))
            if (assist.hasApiKey && !clearKey) {
                SettingsTextAction("清除") {
                    clearKey = true
                    apiKey = ""
                }
                Spacer(Modifier.width(10.dp))
            }
            SettingsTextAction(if (showKey) "隐藏" else "显示") { showKey = !showKey }
        }
        Spacer(Modifier.height(12.dp))
        SettingsFieldLabel("模型")
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Box(Modifier.weight(1f)) {
                SettingsInputField(
                    value = model,
                    onValueChange = { model = it },
                    placeholder = "先获取模型，或手动填模型 ID",
                )
            }
            GlassPillButton(
                text = if (assist.modelsLoading) "获取中…" else "获取模型",
                onClick = { onFetchModels(baseUrl, apiKey.ifBlank { null }) },
                backdrop = backdrop,
                enabled = !assist.modelsLoading,
                height = 42.dp,
                horizontalPadding = 13.dp,
                textStyle = ShoujiType.buttonSmall,
            )
        }
        Spacer(Modifier.height(5.dp))
        Text(
            "点「获取模型」读取接口的 /models 列表，下面会列出全部可用模型，点一个来选。",
            style = ShoujiType.caption.copy(fontSize = 11.sp, lineHeight = 16.sp),
            color = colors.inkFaint,
        )
        if (assist.modelsLoading) {
            Spacer(Modifier.height(8.dp))
            Row(verticalAlignment = Alignment.CenterVertically) {
                CircularProgressIndicator(color = colors.accent, strokeWidth = 2.dp, modifier = Modifier.size(15.dp))
                Spacer(Modifier.width(8.dp))
                Text("正在获取模型列表…", style = ShoujiType.caption, color = colors.inkSoft)
            }
        }
        if (!assist.modelsError.isNullOrBlank()) {
            Spacer(Modifier.height(6.dp))
            Text(
                assist.modelsError,
                style = ShoujiType.caption.copy(lineHeight = 17.sp),
                color = danger,
            )
        }
        if (modelsForBase && assist.models.isNotEmpty()) {
            Spacer(Modifier.height(8.dp))
            Text(
                "共 " + assist.models.size + " 个模型 · 当前选择：" + model.ifBlank { "未选择" },
                style = ShoujiType.caption,
                color = colors.inkSoft,
            )
            Spacer(Modifier.height(5.dp))
            Column(
                Modifier
                    .fillMaxWidth()
                    .heightIn(max = 180.dp)
                    .clip(RoundedCornerShape(16.dp))
                    .background(colors.cardSoft.copy(alpha = 0.78f))
                    .verticalScroll(rememberScrollState())
                    .padding(vertical = 4.dp),
            ) {
                assist.models.forEach { id ->
                    val selected = id == model
                    val source = remember { MutableInteractionSource() }
                    Row(
                        Modifier
                            .fillMaxWidth()
                            .clickable(interactionSource = source, indication = null) { model = id }
                            .background(if (selected) colors.accent.copy(alpha = 0.14f) else Color.Transparent)
                            .padding(horizontal = 12.dp, vertical = 9.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text(
                            id,
                            style = ShoujiType.caption.copy(fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Normal),
                            color = if (selected) colors.accent else colors.ink,
                            modifier = Modifier.weight(1f),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                        if (selected) {
                            Icon(ShoujiIcons.Check, null, tint = colors.accent, modifier = Modifier.size(15.dp))
                        }
                    }
                }
            }
        } else if (baseChanged && assist.models.isNotEmpty()) {
            Spacer(Modifier.height(6.dp))
            Text("Base URL 改了，点「获取模型」刷新列表。", style = ShoujiType.caption, color = colors.inkFaint)
        }
        Spacer(Modifier.height(12.dp))
        SettingsFieldLabel("推理强度")
        Column(verticalArrangement = Arrangement.spacedBy(7.dp)) {
            TitleReasoning.entries.chunked(3).forEach { rowOptions ->
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(7.dp)) {
                    rowOptions.forEach { option ->
                        val selected = option == reasoning
                        val source = remember { MutableInteractionSource() }
                        val selectedFill = if (colors.isDark) colors.accent else colors.accent.ensureWhiteTextContrast()
                        val selectedInk = if (colors.isDark) Color(0xFF2A1B16) else colors.onAccent
                        Box(
                            Modifier
                                .weight(1f)
                                .clip(CircleShape)
                                .background(if (selected) selectedFill else colors.cardSoft)
                                .clickable(interactionSource = source, indication = null) { reasoning = option }
                                .padding(vertical = 8.dp),
                            contentAlignment = Alignment.Center,
                        ) {
                            Text(
                                option.label,
                                style = ShoujiType.caption.copy(fontWeight = FontWeight.SemiBold),
                                color = if (selected) selectedInk else colors.ink,
                            )
                        }
                    }
                    if (rowOptions.size < 3) {
                        repeat(3 - rowOptions.size) { Spacer(Modifier.weight(1f)) }
                    }
                }
            }
        }
        Spacer(Modifier.height(5.dp))
        Text(
            "默认：不传推理参数（DeepSeek 默认会开启思考）。「关闭」会让 DeepSeek 不思考、拟题更快；其他 OpenAI 兼容服务通常支持 低 / 中 / 高。",
            style = ShoujiType.caption.copy(fontSize = 11.sp, lineHeight = 16.sp),
            color = colors.inkFaint,
        )
        Spacer(Modifier.height(12.dp))
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f)) {
                SettingsFieldLabel("账户余额")
                val balance = assist.balance.takeIf { assist.balanceBaseUrl == normalizedBase }
                when {
                    assist.balanceLoading -> Text("正在查询余额…", style = ShoujiType.caption, color = colors.inkFaint)
                    !assist.balanceError.isNullOrBlank() && assist.balanceBaseUrl == normalizedBase ->
                        Text(assist.balanceError, style = ShoujiType.caption.copy(lineHeight = 17.sp), color = danger)
                    balance != null -> Text(balanceText(balance), style = ShoujiType.caption.copy(lineHeight = 17.sp), color = colors.inkSoft)
                    else -> Text("点击右侧查询（余额接口目前仅确认支持 DeepSeek）", style = ShoujiType.caption.copy(fontSize = 11.sp), color = colors.inkFaint)
                }
            }
            Spacer(Modifier.width(8.dp))
            GlassPillButton(
                text = if (assist.balanceLoading) "查询中…" else "查询余额",
                onClick = { onFetchBalance(baseUrl, apiKey.ifBlank { null }) },
                backdrop = backdrop,
                enabled = !assist.balanceLoading,
                height = 40.dp,
                horizontalPadding = 13.dp,
                textStyle = ShoujiType.buttonSmall,
            )
        }
        Spacer(Modifier.height(16.dp))
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            SolidSheetButton(
                text = "取消",
                onClick = onDismiss,
                modifier = Modifier.weight(1f),
                filled = false,
            )
            SolidSheetButton(
                text = "保存",
                onClick = {
                    val saved = onSave(baseUrl, apiKey.ifBlank { null }, model, reasoning, clearKey)
                    if (saved) onDismiss()
                },
                modifier = Modifier.weight(1f),
                filled = true,
                icon = ShoujiIcons.Check,
            )
        }
        Spacer(Modifier.height(9.dp))
        Text(
            "保存后回到「标题助手」选择「仅云端」或「云端优先」（失败时自动用本地模型兜底）。",
            style = ShoujiType.caption.copy(lineHeight = 17.sp),
            color = colors.inkFaint,
        )
    }
}

private fun balanceText(balance: CloudBalance): String {
    if (balance.infos.isEmpty()) return if (balance.available) "接口没有返回余额明细" else "余额不足"
    val parts = balance.infos.map { info ->
        val symbol = when (info.currency.uppercase()) {
            "CNY" -> "¥"
            "USD" -> "$"
            else -> info.currency + " "
        }
        symbol + info.total + "（赠送 " + info.granted + " / 充值 " + info.toppedUp + "）"
    }
    return (if (balance.available) "可用余额：" else "余额不足：") + parts.joinToString("；")
}

@Composable
private fun SettingsFieldLabel(text: String) {
    val colors = ShoujiTheme.colors
    Text(
        text,
        style = ShoujiType.caption.copy(fontWeight = FontWeight.SemiBold, letterSpacing = 0.4.sp),
        color = colors.inkSoft,
    )
}

@Composable
private fun SettingsInputField(
    value: String,
    onValueChange: (String) -> Unit,
    placeholder: String,
    password: Boolean = false,
) {
    val colors = ShoujiTheme.colors
    val shape = RoundedCornerShape(16.dp)
    Box(
        Modifier
            .fillMaxWidth()
            .clip(shape)
            .background(colors.inputField)
            .border(1.dp, colors.hairline, shape)
            .padding(horizontal = 13.dp, vertical = 11.dp),
    ) {
        if (value.isEmpty()) {
            Text(
                placeholder,
                style = ShoujiType.bodySmall.copy(fontSize = 14.sp),
                color = colors.inkFaint,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
        BasicTextField(
            value = value,
            onValueChange = { if (it.length <= 512) onValueChange(it.replace("\n", "").trim()) },
            textStyle = ShoujiType.bodySmall.copy(fontSize = 14.sp, color = colors.ink),
            cursorBrush = SolidColor(colors.accent),
            singleLine = true,
            visualTransformation = if (password) PasswordVisualTransformation() else VisualTransformation.None,
            keyboardOptions = KeyboardOptions(imeAction = ImeAction.Done),
            modifier = Modifier.fillMaxWidth(),
        )
    }
}

@Composable
private fun SettingsTextAction(label: String, onClick: () -> Unit) {
    val colors = ShoujiTheme.colors
    val source = remember { MutableInteractionSource() }
    Text(
        label,
        style = ShoujiType.caption.copy(fontWeight = FontWeight.SemiBold),
        color = colors.accent,
        modifier = Modifier
            .clip(CircleShape)
            .clickable(interactionSource = source, indication = null, onClick = onClick)
            .padding(horizontal = 4.dp, vertical = 3.dp),
    )
}
