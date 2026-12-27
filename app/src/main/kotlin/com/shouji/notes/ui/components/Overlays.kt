package com.shouji.notes.ui.components

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.gestures.detectTransformGestures
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.wrapContentWidth
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.relocation.BringIntoViewRequester
import androidx.compose.foundation.relocation.bringIntoViewRequester
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.CornerSize
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.shouji.notes.BusyKind
import com.shouji.notes.SnackbarMessage
import com.shouji.notes.core.NoteImage
import com.shouji.notes.ui.theme.ShoujiTheme
import com.shouji.notes.ui.theme.ShoujiType
import com.shouji.notes.ui.theme.ensureWhiteTextContrast
import kotlinx.coroutines.delay
import top.yukonga.miuix.kmp.blur.Backdrop
import top.yukonga.miuix.kmp.glass.glassPanel
import top.yukonga.miuix.kmp.material.GlassColorBlendMode
import top.yukonga.miuix.kmp.material.GlassColorLayer
import top.yukonga.miuix.kmp.material.GlassEdgeStrokes
import top.yukonga.miuix.kmp.material.GlassMaterial
import top.yukonga.miuix.kmp.material.GlassShape

@Composable
fun SnackbarHost(
    message: SnackbarMessage?,
    backdrop: Backdrop?,
    onDismiss: (Long) -> Unit,
    onAction: (SnackbarMessage) -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = ShoujiTheme.colors
    LaunchedEffect(message?.id) {
        val current = message ?: return@LaunchedEffect
        // Give an undo action a comfortable window; plain confirmations stay light.
        delay(if (current.actionLabel != null) 8_000 else 3_800)
        onDismiss(current.id)
    }
    AnimatedContent(
        targetState = message,
        modifier = modifier,
        transitionSpec = {
            (fadeIn(tween(200)) + slideInVertically(tween(240)) { it / 3 }) togetherWith
                (fadeOut(tween(170)) + slideOutVertically(tween(200)) { it / 4 })
        },
        contentAlignment = Alignment.BottomCenter,
        label = "glassSnackbar",
    ) { msg ->
        if (msg != null) {
            GlassSurface(
                backdrop = backdrop,
                shape = RoundedCornerShape(23.dp),
                tint = colors.toastBg,
                strong = true,
                modifier = Modifier.wrapContentWidth().widthIn(max = 460.dp),
                contentPadding = androidx.compose.foundation.layout.PaddingValues(horizontal = 17.dp, vertical = 13.dp),
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Icon(
                        imageVector = if (msg.isError) ShoujiIcons.Info else ShoujiIcons.Check,
                        contentDescription = null,
                        tint = colors.toastInk.copy(alpha = if (msg.isError) 0.94f else 0.82f),
                        modifier = Modifier.size(16.dp),
                    )
                    Spacer(Modifier.width(9.dp))
                    Text(
                        text = msg.text,
                        style = ShoujiType.bodySmall.copy(fontSize = 13.sp, lineHeight = 19.sp, fontWeight = FontWeight.Medium),
                        color = colors.toastInk,
                        modifier = Modifier.widthIn(max = 300.dp),
                        maxLines = 3,
                        softWrap = true,
                    )
                    if (msg.actionLabel != null) {
                        Spacer(Modifier.width(12.dp))
                        val actionColor = if (colors.isDark) Color(0xFFD26A4D) else Color(0xFFFFC4AE)
                        val interaction = remember { MutableInteractionSource() }
                        Text(
                            text = msg.actionLabel,
                            style = ShoujiType.label.copy(fontWeight = FontWeight.Bold),
                            color = actionColor,
                            modifier = Modifier
                                .clip(CircleShape)
                                .clickable(interaction, indication = null, role = Role.Button) { onAction(msg) }
                                .padding(horizontal = 6.dp, vertical = 4.dp),
                        )
                    }
                }
            }
        }
    }
}

/** Floating Liquid Glass bottom sheet rendered inside the screen so it can sample the page backdrop. */
@Composable
fun GlassSheet(
    backdrop: Backdrop?,
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier,
    content: @Composable ColumnScope.() -> Unit,
) {
    val colors = ShoujiTheme.colors
    var visible by remember { mutableStateOf(false) }
    val glassShape = remember {
        GlassShape(
            topStart = CornerSize(33.dp),
            topEnd = CornerSize(33.dp),
            bottomEnd = CornerSize(33.dp),
            bottomStart = CornerSize(33.dp),
            smoothing = 0.7f,
        )
    }
    // Real GlassUI core: GPU blur + 1.5x vibrancy + SDF rim refraction + dual-peak bloom.
    // The material keeps the 10dp dialog blur while using a slightly denser paper tint
    // so menu rows stay readable over photos and notes.
    val material = remember(colors.isDark) {
        GlassMaterial(
            blurRadius = 11.dp,
            first = GlassColorLayer(
                color = if (colors.isDark) Color(0xFF211F26).copy(alpha = 0.74f) else Color(0xFFFFFCF8).copy(alpha = 0.68f),
                mode = GlassColorBlendMode.SrcOver,
            ),
        )
    }
    val focusManager = LocalFocusManager.current
    LaunchedEffect(Unit) {
        // A modal sheet replaces the page underneath; don't leave a stale IME floating above it.
        focusManager.clearFocus()
        visible = true
    }
    BackHandler(enabled = true, onBack = onDismiss)
    // Sheets are drawn inside the page (so they can sample its backdrop); edge-to-edge windows
    // are not resized by the keyboard, so the sheet has to follow the IME insets itself.
    Box(modifier.fillMaxSize()) {
        AnimatedVisibility(
            visible = visible,
            enter = fadeIn(tween(220)),
            exit = fadeOut(tween(180)),
        ) {
            Box(
                Modifier
                    .fillMaxSize()
                    .background(colors.scrim)
                    .clickable(
                        interactionSource = remember { MutableInteractionSource() },
                        indication = null,
                        onClick = onDismiss,
                    ),
            )
        }
        AnimatedVisibility(
            visible = visible,
            modifier = Modifier.align(Alignment.BottomCenter).imePadding(),
            enter = slideInVertically(tween(280)) { it } + fadeIn(tween(200)),
            exit = slideOutVertically(tween(220)) { it } + fadeOut(tween(150)),
        ) {
            BoxWithConstraints(
                Modifier.fillMaxWidth().padding(horizontal = 10.dp).navigationBarsPadding().padding(bottom = 10.dp),
                contentAlignment = Alignment.BottomCenter,
            ) {
                // With a keyboard open there may not be enough room for a tall sheet; let the
                // content scroll instead of sliding underneath the IME or off the top edge.
                val sheetMaxHeight = maxHeight
                Box(
                    Modifier
                        .fillMaxWidth()
                        .widthIn(max = 560.dp)
                        .heightIn(max = sheetMaxHeight)
                        .pointerInput(Unit) { detectTapGestures { } },
                ) {
                    // GlassUI's glass surface belongs to the background layer. Keeping it out
                    // of the text's modifier chain means the fill/bloom stroke never washes
                    // out the menu copy — content stays full-contrast above the refracting glass.
                    Box(
                        Modifier
                            .matchParentSize()
                            .glassPanel(
                                backdrop = backdrop,
                                shape = glassShape,
                                material = material,
                                // The library's additive bloom stroke aliases to a white fringe on
                                // Android/MuMu; keep the pure glass core (blur + lens) and give the
                                // sheet a smooth anti-aliased hairline instead.
                                stroke = null,
                                shadow = null,
                                shading = true,
                                fallback = Modifier
                                    .clip(glassShape)
                                    .background(colors.card.copy(alpha = 0.97f))
                                    .border(1.dp, colors.hairline, glassShape),
                            )
                            .border(
                                width = 1.dp,
                                color = if (colors.isDark) Color.White.copy(alpha = 0.15f) else Color.White.copy(alpha = 0.62f),
                                shape = glassShape,
                            ),
                    )
                    Column(
                        Modifier
                            .fillMaxWidth()
                            .heightIn(max = sheetMaxHeight)
                            .verticalScroll(rememberScrollState())
                            .padding(start = 22.dp, end = 22.dp, top = 12.dp, bottom = 20.dp),
                    ) {
                        Box(
                            Modifier
                                .align(Alignment.CenterHorizontally)
                                .width(38.dp)
                                .height(4.dp)
                                .background(colors.inkFaint.copy(alpha = 0.36f), CircleShape),
                        )
                        Spacer(Modifier.height(16.dp))
                        content()
                    }
                }
            }
        }
    }
}

@Composable
fun ConfirmSheet(
    backdrop: Backdrop?,
    title: String,
    message: String,
    primaryLabel: String,
    onPrimary: () -> Unit,
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier,
    secondaryLabel: String? = null,
    onSecondary: (() -> Unit)? = null,
    danger: Boolean = false,
) {
    val colors = ShoujiTheme.colors
    GlassSheet(backdrop = backdrop, onDismiss = onDismiss, modifier = modifier) {
        Text(title, style = ShoujiType.sectionTitle.copy(fontSize = 22.sp), color = colors.ink)
        Spacer(Modifier.height(9.dp))
        Text(message, style = ShoujiType.bodySmall.copy(lineHeight = 22.sp), color = colors.ink.copy(alpha = 0.74f))
        Spacer(Modifier.height(22.dp))
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            if (secondaryLabel != null && onSecondary != null) {
                SolidSheetButton(
                    text = secondaryLabel,
                    onClick = onSecondary,
                    modifier = Modifier.weight(1f),
                    filled = false,
                )
            }
            SolidSheetButton(
                text = primaryLabel,
                onClick = onPrimary,
                modifier = Modifier.weight(1f),
                filled = true,
                fill = if (danger) Color(0xFFC85747) else colors.accent,
            )
        }
    }
}

/** Buttons inside an opaque sheet use a solid fill, never stacked glass. */
@Composable
fun SolidSheetButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    filled: Boolean = true,
    fill: Color? = null,
    icon: androidx.compose.ui.graphics.vector.ImageVector? = null,
) {
    val colors = ShoujiTheme.colors
    val bg = if (filled) (fill ?: colors.accent).ensureWhiteTextContrast() else colors.cardSoft
    val fg = if (filled) colors.onAccent else colors.ink
    val source = remember { MutableInteractionSource() }
    Row(
        modifier
            .height(48.dp)
            .clip(CircleShape)
            .background(bg)
            .clickable(interactionSource = source, indication = null, role = Role.Button, onClick = onClick)
            .padding(horizontal = 16.dp),
        horizontalArrangement = Arrangement.Center,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        if (icon != null) {
            Icon(icon, null, tint = fg, modifier = Modifier.size(17.dp))
            Spacer(Modifier.width(6.dp))
        }
        Text(text, style = ShoujiType.buttonSmall.copy(fontWeight = FontWeight.Bold), color = fg, maxLines = 1)
    }
}

@Composable
fun TitleEditSheet(
    backdrop: Backdrop?,
    currentTitle: String,
    onSave: (String) -> Unit,
    onUseAuto: () -> Unit,
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = ShoujiTheme.colors
    var text by remember(currentTitle) { mutableStateOf(currentTitle) }
    val focusRequester = remember { FocusRequester() }
    val bringIntoViewRequester = remember { BringIntoViewRequester() }
    val keyboard = LocalSoftwareKeyboardController.current
    val focusManager = LocalFocusManager.current
    LaunchedEffect(Unit) {
        delay(220)
        runCatching { focusRequester.requestFocus() }
        keyboard?.show()
        delay(320)
        runCatching { bringIntoViewRequester.bringIntoView() }
    }
    GlassSheet(backdrop = backdrop, onDismiss = onDismiss, modifier = modifier) {
        Text("起个标题", style = ShoujiType.sectionTitle.copy(fontSize = 22.sp), color = colors.ink)
        Spacer(Modifier.height(5.dp))
        Text(
            text = "点「智能」按内容自动起标题；点「确定」就用上面的字，留空也行。",
            style = ShoujiType.caption.copy(lineHeight = 19.sp),
            color = colors.ink.copy(alpha = 0.72f),
        )
        Spacer(Modifier.height(15.dp))
        val inputShape = RoundedCornerShape(18.dp)
        Box(
            Modifier
                .fillMaxWidth()
                .clip(inputShape)
                .background(colors.inputField)
                .border(1.dp, colors.hairline, inputShape)
                .bringIntoViewRequester(bringIntoViewRequester)
                .padding(horizontal = 15.dp, vertical = 12.dp),
        ) {
            if (text.isEmpty()) {
                Text("写个标题，也可以留空", style = ShoujiType.sectionTitle.copy(fontSize = 19.sp), color = colors.inkFaint)
            }
            BasicTextField(
                value = text,
                onValueChange = { if (it.length <= 32) text = it.replace("\n", " ") },
                textStyle = ShoujiType.sectionTitle.copy(fontSize = 19.sp, lineHeight = 27.sp, color = colors.ink),
                cursorBrush = SolidColor(colors.accent),
                singleLine = true,
                keyboardOptions = KeyboardOptions(imeAction = ImeAction.Done),
                keyboardActions = KeyboardActions(onDone = {
                    keyboard?.hide()
                    focusManager.clearFocus()
                    onSave(text.trim())
                }),
                modifier = Modifier.fillMaxWidth().focusRequester(focusRequester),
            )
        }
        Spacer(Modifier.height(7.dp))
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) {
            Text(
                "${text.length} / 32",
                style = ShoujiType.caption,
                color = colors.inkFaint,
            )
        }
        Spacer(Modifier.height(10.dp))
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            SolidSheetButton(
                text = "智能",
                onClick = {
                    keyboard?.hide()
                    onUseAuto()
                },
                modifier = Modifier.weight(1f),
                filled = false,
                icon = ShoujiIcons.Sparkles,
            )
            SolidSheetButton(
                text = "确定",
                onClick = {
                    keyboard?.hide()
                    onSave(text.trim())
                },
                modifier = Modifier.weight(1f),
                filled = true,
                icon = ShoujiIcons.Check,
            )
        }
    }
}

/**
 * The title step shown when a note is ready to be confirmed (and when editing the title):
 * the chosen engine's suggestion is filled in; the author can edit it, ask for another one,
 * clear it, or fall back to the built-in heuristic title.
 */
@Composable
fun TitleConfirmSheet(
    backdrop: Backdrop?,
    suggestedTitle: String?,
    currentTitle: String,
    generating: Boolean,
    sourceNote: String?,
    notice: String?,
    aiAvailable: Boolean,
    canUseBuiltIn: Boolean,
    onSave: (String) -> Unit,
    onRegenerate: () -> Unit,
    onStop: () -> Unit,
    onUseBuiltIn: () -> Unit,
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = ShoujiTheme.colors
    var text by remember { mutableStateOf(currentTitle) }
    var touched by remember { mutableStateOf(false) }
    val focusRequester = remember { FocusRequester() }
    val bringIntoViewRequester = remember { BringIntoViewRequester() }
    val keyboard = LocalSoftwareKeyboardController.current
    val focusManager = LocalFocusManager.current
    LaunchedEffect(suggestedTitle, generating) {
        if (!generating && suggestedTitle != null && !touched) text = suggestedTitle
    }
    LaunchedEffect(Unit) {
        if (generating) return@LaunchedEffect
        delay(220)
        runCatching { focusRequester.requestFocus() }
        keyboard?.show()
        delay(320)
        runCatching { bringIntoViewRequester.bringIntoView() }
    }
    GlassSheet(backdrop = backdrop, onDismiss = onDismiss, modifier = modifier) {
        Text("起个标题", style = ShoujiType.sectionTitle.copy(fontSize = 22.sp), color = colors.ink)
        Spacer(Modifier.height(5.dp))
        Text(
            text = "准备收进手记前，再按照片和文字拟一个标题。可以直接改，也可以留空。",
            style = ShoujiType.caption.copy(lineHeight = 19.sp),
            color = colors.ink.copy(alpha = 0.72f),
        )
        Spacer(Modifier.height(15.dp))
        val inputShape = RoundedCornerShape(18.dp)
        Box(
            Modifier
                .fillMaxWidth()
                .clip(inputShape)
                .background(colors.inputField)
                .border(1.dp, colors.hairline, inputShape)
                .bringIntoViewRequester(bringIntoViewRequester)
                .padding(horizontal = 15.dp, vertical = 12.dp),
        ) {
            if (text.isEmpty()) {
                Text(
                    if (generating) "正在拟题…" else "写个标题，也可以留空",
                    style = ShoujiType.sectionTitle.copy(fontSize = 19.sp),
                    color = colors.inkFaint,
                )
            }
            BasicTextField(
                value = text,
                onValueChange = {
                    if (!generating && it.length <= 32) {
                        touched = true
                        text = it.replace("\n", " ")
                    }
                },
                enabled = !generating,
                textStyle = ShoujiType.sectionTitle.copy(fontSize = 19.sp, lineHeight = 27.sp, color = colors.ink),
                cursorBrush = SolidColor(colors.accent),
                singleLine = true,
                keyboardOptions = KeyboardOptions(imeAction = ImeAction.Done),
                keyboardActions = KeyboardActions(onDone = {
                    if (!generating) {
                        keyboard?.hide()
                        focusManager.clearFocus()
                        onSave(text.trim())
                    }
                }),
                modifier = Modifier.fillMaxWidth().focusRequester(focusRequester),
            )
        }
        Spacer(Modifier.height(7.dp))
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
            Text("${text.length} / 32", style = ShoujiType.caption, color = colors.inkFaint)
            Row(horizontalArrangement = Arrangement.spacedBy(12.dp), verticalAlignment = Alignment.CenterVertically) {
                if (canUseBuiltIn && !generating) {
                    SheetTextAction("用回内置标题") {
                        keyboard?.hide()
                        onUseBuiltIn()
                    }
                }
                SheetTextAction("留空", enabled = !generating) {
                    keyboard?.hide()
                    onSave("")
                }
            }
        }
        Spacer(Modifier.height(10.dp))
        if (generating) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                CircularProgressIndicator(
                    color = colors.accent,
                    strokeWidth = 2.dp,
                    modifier = Modifier.size(16.dp),
                )
                Spacer(Modifier.width(8.dp))
                Text(
                    "正在看图和文字，拟一个标题…",
                    style = ShoujiType.label.copy(fontWeight = FontWeight.SemiBold, fontSize = 13.sp),
                    color = colors.ink,
                )
            }
            Spacer(Modifier.height(6.dp))
            Text(
                "本地模型首次加载会慢一点；也可以停止等待，先用内置标题。",
                style = ShoujiType.caption.copy(lineHeight = 18.sp),
                color = colors.inkFaint,
            )
            Spacer(Modifier.height(12.dp))
            SolidSheetButton(
                text = "停止等待，先用内置标题",
                onClick = {
                    keyboard?.hide()
                    onStop()
                },
                modifier = Modifier.fillMaxWidth(),
                filled = false,
            )
        } else {
            val status = when {
                !notice.isNullOrBlank() -> notice
                !sourceNote.isNullOrBlank() -> "来自：" + sourceNote
                else -> null
            }
            if (status != null) {
                Text(
                    text = status,
                    style = ShoujiType.caption.copy(lineHeight = 18.sp),
                    color = if (!notice.isNullOrBlank()) colors.accent else colors.inkFaint,
                )
                Spacer(Modifier.height(10.dp))
            }
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                if (aiAvailable) {
                    SolidSheetButton(
                        text = "换一题",
                        onClick = {
                            touched = false
                            keyboard?.hide()
                            onRegenerate()
                        },
                        modifier = Modifier.weight(1f),
                        filled = false,
                        icon = ShoujiIcons.Sparkles,
                    )
                }
                SolidSheetButton(
                    text = "确定",
                    onClick = {
                        keyboard?.hide()
                        onSave(text.trim())
                    },
                    modifier = Modifier.weight(1f),
                    filled = true,
                    icon = ShoujiIcons.Check,
                )
            }
        }
    }
}

@Composable
private fun SheetTextAction(
    label: String,
    enabled: Boolean = true,
    onClick: () -> Unit,
) {
    val colors = ShoujiTheme.colors
    val interaction = remember { MutableInteractionSource() }
    Text(
        text = label,
        style = ShoujiType.caption.copy(fontWeight = FontWeight.SemiBold),
        color = colors.accent.copy(alpha = if (enabled) 0.95f else 0.35f),
        modifier = Modifier
            .clip(CircleShape)
            .clickable(interactionSource = interaction, indication = null, enabled = enabled, onClick = onClick)
            .padding(horizontal = 4.dp, vertical = 3.dp),
    )
}

@Composable
fun GlassBusyOverlay(kind: BusyKind?, backdrop: Backdrop?, modifier: Modifier = Modifier) {
    if (kind == null) return
    val colors = ShoujiTheme.colors
    val title = when (kind) {
        BusyKind.IMPORTING -> "正在整理导入的手记…"
        BusyKind.EXPORTING -> "正在打包备份…"
    }
    Box(
        modifier
            .fillMaxSize()
            .background(colors.scrim)
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null,
                onClick = {},
            ),
        contentAlignment = Alignment.Center,
    ) {
        GlassSurface(
            backdrop = backdrop,
            shape = RoundedCornerShape(28.dp),
            strong = true,
            tint = colors.card.copy(alpha = 0.90f),
            modifier = Modifier.padding(horizontal = 36.dp),
            contentPadding = androidx.compose.foundation.layout.PaddingValues(horizontal = 28.dp, vertical = 26.dp),
        ) {
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                CircularProgressIndicator(
                    color = colors.accent,
                    trackColor = colors.hairline,
                    strokeWidth = 3.dp,
                    modifier = Modifier.size(36.dp),
                )
                Spacer(Modifier.height(16.dp))
                Text(title, style = ShoujiType.label.copy(fontWeight = FontWeight.SemiBold), color = colors.ink)
                Spacer(Modifier.height(5.dp))
                Text("只在处理本机文件，请稍候", style = ShoujiType.caption, color = colors.inkSoft)
            }
        }
    }
}

/** Full-screen local photo viewer: pinch to zoom, drag to pan, double-tap to reset. */
@Composable
fun ImageViewer(
    images: List<NoteImage>,
    initialIndex: Int,
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier,
) {
    if (images.isEmpty()) return
    var index by remember { mutableStateOf(initialIndex.coerceIn(0, images.lastIndex)) }
    var scale by remember(index) { mutableFloatStateOf(1f) }
    var offset by remember(index) { mutableStateOf(Offset.Zero) }
    BackHandler(enabled = true, onBack = onDismiss)
    Box(
        modifier
            .fillMaxSize()
            .background(Color(0xFF0B0B0C)),
    ) {
        // Soft vignette so white chrome stays legible over bright photographs.
        Box(
            Modifier
                .fillMaxSize()
                .background(
                    Brush.verticalGradient(
                        0f to Color.Black.copy(alpha = 0.55f),
                        0.18f to Color.Transparent,
                        0.78f to Color.Transparent,
                        1f to Color.Black.copy(alpha = 0.68f),
                    ),
                ),
        )
        Box(
            Modifier
                .fillMaxSize()
                .padding(top = 84.dp, bottom = 112.dp)
                .pointerInput(index) {
                    detectTransformGestures { _, pan, zoom, _ ->
                        val nextScale = (scale * zoom).coerceIn(1f, 4f)
                        scale = nextScale
                        offset = if (nextScale <= 1.001f) {
                            Offset.Zero
                        } else {
                            val maxX = size.width * (nextScale - 1f) * 0.5f
                            val maxY = size.height * (nextScale - 1f) * 0.5f
                            Offset(
                                (offset.x + pan.x).coerceIn(-maxX, maxX),
                                (offset.y + pan.y).coerceIn(-maxY, maxY),
                            )
                        }
                    }
                }
                .pointerInput(index) {
                    detectTapGestures(onDoubleTap = {
                        if (scale > 1.01f) {
                            scale = 1f
                            offset = Offset.Zero
                        } else {
                            scale = 2.25f
                        }
                    })
                },
            contentAlignment = Alignment.Center,
        ) {
            SmartImage(
                image = images[index],
                contentScale = androidx.compose.ui.layout.ContentScale.Fit,
                maxSide = 2048,
                contentDescription = "手记照片 ${index + 1} / ${images.size}",
                placeholderIconAlpha = 0.18f,
                placeholderBackground = false,
                modifier = Modifier
                    .fillMaxSize()
                    .graphicsLayer {
                        scaleX = scale
                        scaleY = scale
                        translationX = offset.x
                        translationY = offset.y
                    },
            )
        }
        Row(
            Modifier
                .align(Alignment.TopCenter)
                .fillMaxWidth()
                .statusBarsPadding()
                .padding(horizontal = 16.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            ViewerCircleButton(ShoujiIcons.Close, "关闭大图", onDismiss)
            Spacer(Modifier.weight(1f))
            Box(
                Modifier.clip(CircleShape).background(Color.White.copy(alpha = 0.13f)).padding(horizontal = 13.dp, vertical = 7.dp),
            ) {
                Text("${index + 1}  /  ${images.size}", style = ShoujiType.label, color = Color.White.copy(alpha = 0.95f))
            }
            Spacer(Modifier.weight(1f))
            Spacer(Modifier.size(44.dp))
        }
        Column(
            Modifier
                .align(Alignment.BottomCenter)
                .fillMaxWidth()
                .navigationBarsPadding()
                .padding(bottom = 18.dp, start = 24.dp, end = 24.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            if (images.size > 1) {
                Row(
                    Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    ViewerPillButton(
                        text = "上一张",
                        icon = ShoujiIcons.ArrowLeft,
                        enabled = index > 0,
                        onClick = { index-- },
                    )
                    Text("双指缩放 · 拖动查看", style = ShoujiType.caption, color = Color.White.copy(alpha = 0.62f))
                    ViewerPillButton(
                        text = "下一张",
                        icon = ShoujiIcons.ChevronRight,
                        iconAtEnd = true,
                        enabled = index < images.lastIndex,
                        onClick = { index++ },
                    )
                }
            } else {
                Text("双指缩放 · 拖动查看 · 双击复位", style = ShoujiType.caption, color = Color.White.copy(alpha = 0.62f))
            }
        }
    }
}

@Composable
private fun ViewerCircleButton(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    description: String,
    onClick: () -> Unit,
) {
    Box(
        Modifier
            .size(44.dp)
            .clip(CircleShape)
            .background(Color.White.copy(alpha = 0.14f))
            .border(1.dp, Color.White.copy(alpha = 0.20f), CircleShape)
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null,
                role = Role.Button,
                onClickLabel = description,
                onClick = onClick,
            ),
        contentAlignment = Alignment.Center,
    ) {
        Icon(icon, description, tint = Color.White, modifier = Modifier.size(20.dp))
    }
}

@Composable
private fun ViewerPillButton(
    text: String,
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    enabled: Boolean,
    onClick: () -> Unit,
    iconAtEnd: Boolean = false,
) {
    Row(
        Modifier
            .clip(CircleShape)
            .background(Color.White.copy(alpha = if (enabled) 0.14f else 0.06f))
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null,
                enabled = enabled,
                role = Role.Button,
                onClick = onClick,
            )
            .padding(horizontal = 15.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        val tint = Color.White.copy(alpha = if (enabled) 0.94f else 0.32f)
        if (!iconAtEnd) {
            Icon(icon, null, tint = tint, modifier = Modifier.size(16.dp))
            Spacer(Modifier.width(4.dp))
        }
        Text(text, style = ShoujiType.label, color = tint)
        if (iconAtEnd) {
            Spacer(Modifier.width(2.dp))
            Icon(icon, null, tint = tint, modifier = Modifier.size(16.dp))
        }
    }
}
