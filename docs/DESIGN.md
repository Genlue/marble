# 设计说明 · 轻一点，暖一点

> 记录 Marble（原「手记」）这一版的视觉语言、液态玻璃落地方式，以及根据反馈做的几次关键修正。配图全部来自当时最终 release 构建。

## 1. 设计立意

Marble 不是效率工具，也不是社交平台。它想接住的是一个很轻的动作：**放几张照片，随手写几句，然后看见它被认真排好。**

- **纸感**：暖燕麦色画布（`#F7F2EA` 一系）、细颗粒与极淡的暖冷光斑、衬线标题（系统 Serif）+ 简洁无衬线正文。深色主题是「暖墨纸」，不是纯黑，也不是反相。
- **不替你说话**：智能只负责拟题、读情绪、取色与排版；正文一字不改。标题、版式随时可手动覆盖或换回自动。
- **克制但真实的玻璃**：只在顶部悬浮控件、底部面板和浮层用玻璃；正文永远在干净的高对比纸面上。玻璃不是贴图，要看见背后内容被折射 / 模糊，也要保证每一个字读得清。
- **手感**：主按钮与胶囊可按压回弹（GlassUI 的 interactive lens），最小可点区域 ≥ 44dp，底部操作避开手势导航区。

## 2. 页面与信息架构

```
Home ──▶ Search
 │  └──▶ Sheet: 全部 / 收藏 / 有图 / 文字 ──▶ 同一列表过滤
 ├──▶ Settings ──▶ License sheet / Export(SAF) / Import(SAF) / Clear confirm
 ├──▶ Composer ──▶ [定位条][照片][文字][实时洞察] ──▶ Preview ──▶ Detail
 │        ▲                     │                                  │
 │        └──── 继续草稿 ──────┘        Edit / More sheet / 换版式 / 收藏 / 删除↩
 └──▶ Detail ──▶ ImageViewer
```

### 顶部一行，而不是两排
早期首页顶部有「品牌胶囊 + 日期胶囊 + 三个筛选胶囊」两排，显得臃肿。最终版收拢为**单行**：
`[图标 · 手记]  [● 全部 ⌄]  [⌕]  [☰]`。筛选入口合并为「当前筛选胶囊」，点开是底部玻璃面板；日期并入正文眉毛行。内容顶部留白 74dp（Home）/ 状态栏 + 86dp（其他页），顶纱高度与之一致，所以不会压住标题，也不会出现「玻璃下面没内容」的假模糊。

### 首页
- 日期眉毛 → 大号双行衬线主张「把日子，记成故事。」→ 两行副标题 → 「已收录 N 篇 / N 张照片 · 都在本机」。
- 草稿横幅只出现在「全部」筛选下，避免跟筛选结果混淆。
- 按月分组；卡片按版式精排；底部悬浮主按钮「＋ 写手记」。
- 滚动后，内容会从玻璃胶囊和顶部纱幕**下面**经过——这是顶部模糊成立的关键。

![首页](screenshots/01_home.png)

![滚动时内容穿过滤镜](screenshots/02_home_scrolled_pyramid_blur.png)

## 3. 液态玻璃实现

### 3.1 依赖：用组件库的玻璃核心
- 依赖仓库内的 Android 工件：`top.yukonga.miuix.kmp:miuix-glass-android`、`miuix-blur-android`、`miuix-material-android`、`miuix-ui-android`，版本 `0.9.5-07186eb-SNAPSHOT`，来源是 [Genlue/GlassUI](https://github.com/Genlue/GlassUI) 的 `android-overlay`（从 [compose-miuix-ui/miuix](https://github.com/compose-miuix-ui/miuix) 派生，Apache‑2.0）。
- 所有玻璃视觉都在库的管线里：
  - **`Modifier.glassEffect(...)`**（`miuix-glass`）：真实采样 backdrop，GPU 模糊、1.5× 鲜活度、SDF 边缘折射（lens）、按压 4% 缩放；用于胶囊、圆形按钮、主按钮、搜索输入条、Snackbar。
  - **`Modifier.glassPanel(...)`**（`miuix-material` / `miuix-glass`）：`GlassMaterial(blur, saturation, first = GlassColorLayer(...))` + `GlassShape(smoothing)`，用于底部面板、确认与标题编辑浮层。
  - **顶部 `LayerBackdrop` + `RenderEffect` 链**：移植库的 `LiquidTopBlur.android.kt` 思路，见 3.2。
- 库的 **`glassEffect` 自带阴影默认关闭**（`showShadow = false`）；库的 **加色 bloom stroke 被显式关闭**（`.stroke(false)`，`glassPanel(stroke = null)`），原因与替代见 3.4。其余玻璃参数均由库计算，应用层只做封装、色彩可读性和抗锯齿边线。

### 3.2 顶部金字塔模糊（不是仅透明按钮）
[`PyramidTopVeil.kt`](../app/src/main/kotlin/com/shouji/notes/ui/components/PyramidTopVeil.kt) 直接移植自 GlassUI 的 `LiquidTopBlur.android.kt`：

- 五个高斯层级：`32 / 18 / 8 / 2 / 0 dp`，各自用 `RuntimeShader` 的 smoothstep 帐篷权重（`max(1 - |smoothstep(t)·4 - level|, 0)`）取出对应纵向条带。
- 五层用 `RenderEffect.createBlendModeEffect(previous, levelEffect, BlendMode.PLUS)` 相加；0dp 层保持底部清晰，所以从顶部到纱幕底缘是连续、无硬边的「金字塔」过渡，而不是一条模糊横线。
- 纱幕之下再叠一层竖向纸色 scrim（浅色 `#FFFCF7` 0.36 → 0；深色 `#171615` 0.40 → 0），让顶部深色文字始终有底。
- 位置：`Home` 的捕获层（整个滚动内容）在最底，纱幕在中间，顶部 chrome 在最上（见 HomeScreen 的捕获 `Box`）；其他页面用同一结构。因此**内容会穿过滤镜**：照片、标题、手账胶带从胶囊背后经过时，被逐级模糊再回到清晰。
- 高度：Home `statusBars + 74dp`；编辑/预览/详情/搜索/设置 `statusBars + 86dp`。每个页面纱幕和内容 padding 共用同一高度常量，避免错位。

### 3.3 底部面板：真实 `glassPanel`，且文字不被洗白
`GlassSheet`（[`Overlays.kt`](../app/src/main/kotlin/com/shouji/notes/ui/components/Overlays.kt)）最终结构：

```
Box(底部对齐)
 ├─ 背景 Box(matchParentSize)          ← 只在这里挂 Modifier.glassPanel(...)
 │    GlassMaterial(blur = 11dp,
 │      first = GlassColorLayer(#FFFCF8 α0.68 浅 / #211F26 α0.74 深, SrcOver))
 │    GlassShape(topStart/topEnd/bottomEnd/bottomStart = 33dp, smoothing = 0.7f)
 │    shading = true, shadow = null, stroke = null, fallback 为纸色圆角底
 ├─ 1dp 抗锯齿细边（浅 α0.62 白 / 深 α0.15 白）
 └─ Column(内容：标题、行、按钮…)          ← 普通内容层，不挂玻璃 modifier
```

- **踩过的坑**：直接把 `glassPanel` 挂在包着文字的同一个 `Box` 上时，库会在 `drawFront` 把 `first` 纸色层（α0.60）覆盖到内容之上，于是标题、副标题全部被「洗白」，对比度崩掉（用户截图反馈「字都看不清了」）。
- **为什么现在对**：GlassUI 的 `GlassBottomSheetSurface` 本来就是「玻璃底板层 + 前景描边层 + 内容层」叠放。现在底板为独立 `matchParentSize` 背景，内容在其上方绘制；填充色只垫在玻璃与纸之间，不盖文字。模糊与折射仍在底板层里真实采样背景。
- **可读性调参**：纸色层从 0.60 提到 0.68（浅）/ 0.74（深），模糊 11dp；面板主文 `ink` 全不透明，次级说明用 0.68–0.74 的墨色（而不是极淡的 meta 灰）；强调色作为文字时在浅色主题压深到对白底 ≥ 4.5:1。深色选中文字用深墨而非白色，避免亮珊瑚底上的白字发虚。
- **面板覆盖**：首页筛选、详情「更多操作」、标题编辑、删除确认、清空确认、退出未保存提醒、许可说明；全部同一 `GlassSheet` 底板。确认类按钮在玻璃之上的内容层里用实心圆角按钮（`SolidSheetButton`），不再嵌套第二层玻璃。

![筛选](screenshots/04_filter_sheet_glass.png)

![更多操作](screenshots/14_detail_more_sheet_glass.png)

![清空确认](screenshots/20_confirm_sheet_glass.png)

### 3.4 「毛刺白边」：原因与处理
反馈：很多带高光的组件边缘有纯白毛刺，删除提醒的面板也一样。

- **定位**：取最终截图像素检查「写手记」主按钮上缘，发现边缘两行是 `rgb(255,255,255)` 与 `rgb(255,245,216)`，之后才是按钮填充色——是一条 1–2px 的纯白高亮，不是正常柔光。
- **原因**：GlassUI 的 `drawLiquidBloomStroke` 在 `onDrawFront` 用 `BlendMode.Plus` 沿形状轮廓描 1dp 的加色高光（`LiquidTabShaders.BLOOM_STROKE`）。在 MuMu 的 GPU / RuntimeShader 管线上，这条描边会在特定背景与缩放层级下饱和成纯白，并因加色与抗锯齿不足呈现锯齿/毛刺；深色照片上尤其明显。底部面板的 `GlassEdgeStrokes.*` bloom 也是同一机制。
- **处理**：
  - `glassEffect` 侧：`LiquidGlass.Regular.tint(baseTint).stroke(false)`，保留模糊 / 折射 / 按压缩放；
  - `glassPanel` 侧：`stroke = null`；
  - 两者都改用一条普通的、圆弧抗锯齿的 **1dp 细边**：浅色普通玻璃 `Color.White α0.62`，深色玻璃 `α0.15`，强调色填充按钮 `α0.24`；面板浅 `α0.62` / 深 `α0.15`。
  - 这样边缘是平滑的柔和高光，不再是 `rgb(255,255,255)` 的锯齿线；玻璃本体仍是组件库核心。
- **如何避免自创玻璃**：应用层没有写任何模糊、折射、调色 shader，也没有用渐变仿玻璃；只做了库的 API 调用、图层拆分、材质参数和一条 border。顶部纱幕是对库 `LiquidTopBlur` 的直接移植（保留 Apache‑2.0 归属）。

### 3.5 阴影：不裁切，也不浓
- 不使用库的 `showShadow = true`（它的投影 layer 会被玻璃自身的轮廓/合成裁切，且默认半径偏重）。
- 在 [`GlassComponents.kt`](../app/src/main/kotlin/com/shouji/notes/ui/components/GlassComponents.kt) 自绘 **8dp `BlurMaskFilter` 轻柔环境影**：圆角自适应形状、向下偏移 4dp；颜色取填充的强调色或墨色，浅色普通玻璃 α≈0.09、深色 α≈0.20、着色/强调玻璃浅 α≈0.19 / 深 α≈0.24。它的绘制范围大于组件，不被任何 `clip` 截断，因此没有矩形或切除感。
- 面板本身阴影为 `null`，用底部渐隐与细边区分层次，避免弹出时出现沉重的黑块。

## 4. 四种版式

四种版式不是换标题大小，而是四套各自的构图、材质和细节；它们同时适配「只有照片」「只有文字」「照片 + 文字」与 1–9 张照片。

| 版式 | 构图 | 细节 | 适合 |
| --- | --- | --- | --- |
| **杂志感 MAGAZINE** | 大图封面 + 排版留白；多图时主图 + 右侧双叠；文字区像刊物内页 | 顶部细色条、情绪药丸、衬线大标题、首段引导短线、图注与 #标签 / 时间 / 地点三行 meta | 晚霞、旅行等有「主画面」的横图；图文并重 |
| **明信片 POSTCARD** | 满幅出血照片（按内容焦点智能裁切），底部黑色渐变压住标题；多图时右上角叠一张拍立得小相片 + `+N` | 左上 `POSTCARD · 12.27` 胶囊、右上邮戳圈、白色标题压在暗部、正文在下方纸面 | 竖图、单张氛围照、中短文字 |
| **手账拼贴 JOURNAL** | 暖纸卡上贴两张微倾斜拍立得，顶部半透明斜纹和纸胶带；多图叠放 `+N`；下方手账标题与正文 | 拍立得白边、底边小日期与手写编号、右侧小爱心、装饰四角星、手账眉题与内衬纸纹 | 多张暖调、高饱和、生活碎片（咖啡、食物、花） |
| **留白札记 QUOTE** | 去照片化，超大引号 + 衬线标题 + 大行距正文；底部纸面渐显 | 首段前导短线、极宽行距、情绪标签、静默的页脚；纯文字也像一页书 | 纯文字、文字为主、心情记录、夜间随想 |

![杂志感](screenshots/13_detail_magazine.png)

![明信片](screenshots/11_detail_postcard.png)

![手账拼贴](screenshots/12_detail_journal.png)

![留白札记](screenshots/10_detail_quote.png)

排版实现集中在 [`NoteArtwork.kt`](../app/src/main/kotlin/com/shouji/notes/ui/components/NoteArtwork.kt)（详情页、首页卡片、搜索卡片、预览共用同一渲染器，保证「所见即所得」；卡片样式通过 `NoteArtworkStyle` 控制紧凑度）。

### 取色与对比
- 每张照片在本机计算：主色、3 色调色板、亮度、饱和度、冷暖、显著区焦点。版式的主色由「情绪基色 + 照片特征」决定（如晚霞 → 晚霞橘，山雾 → 海盐蓝，拿铁 → 陶土棕，小雨归家 → 玫瑰茶）。
- 调色板只做低饱和的纸张与装饰；文字仍用墨色，不用彩色小字堆砌。
- 填充类控件（主按钮、情绪实心标签、筛选选中态、深色主题模式按钮）统一经过 [`ColorContrast.kt`](../app/src/main/kotlin/com/shouji/notes/ui/theme/ColorContrast.kt) 的 `ensureWhiteTextContrast()`：保持色相、逐步向黑色混到与白色达到 WCAG AA（4.5:1）；深色设置里的亮珊瑚选中块改用深墨文字。
- 玻璃面板内说明文字用更深的墨色（见 3.3），不再使用接近背景的极淡灰。

## 5. 字体、图标与动效

- **标题**：系统 `FontFamily.Serif`（在 MuMu 上呈现为思源宋体一系的宋体），大字号、行高紧、字距略收；正文与控件用系统无衬线。数字用衬线/等宽感加强编辑感（如日期、统计）。
- **图标**：全部为自绘 `ImageVector`（[`ShoujiIcons.kt`](../app/src/main/kotlin/com/shouji/notes/ui/components/ShoujiIcons.kt)），线性 1.8–2dp 笔触，与圆润玻璃形状互补。
- **应用图标**：v1.3.0 起使用用户提供的 1254×1254 玻璃弹珠罐插画（[`design/icon-source.png`](../design/icon-source.png)）。[`tools/make_icons.py`](../tools/make_icons.py) 把它裁切为以罐口、弹珠、星星吊牌为中心的 1004×1004 方形 `(120, 250, 1124, 1254)`，再生成：
  1. **圆角主图标 / 圆形图标**：同一方形裁切套圆角（半径比 0.232）与圆形遮罩，用于旧式启动器与设置 / 启动页的应用内标识；
  2. **自适应图标**：前景为铺满 108dp 图层的方形裁切（圆形 / 圆角方形遮罩下罐口、弹珠与吊牌都落在 72dp 可视区内），背景色取插画中的 `#FDE9A8`；
  3. **单色主题图标**：重绘「罐子 + 弹珠镂空」的白色 alpha 图形，适配 Android 13+ 主题图标；
  4. 预览见下方 contact sheet 与 [`design/icon-preview.png`](../design/icon-preview.png)（圆角主图标、自适应圆形 / 圆角方形、深色壁纸、单色主题）。
- **动效**：页面切换用淡入 + 轻微位移；面板从底部 280ms 滑入；胶囊按压缩放由 GlassUI 的 lens 层驱动；删除 Snackbar 从底部浮入；动态取色用 `animateColorAsState` 过渡。所有触感不依赖夸张弹跳。

![图标预览：圆角主图标、自适应圆形 / 圆角方形、深色壁纸预览、单色主题图标](../design/icon-preview.png)

## 6. 定位：可选、直连、可回退

```
LocationBar 点「获取定位」
  └─ 运行时权限（COARSE 或 FINE 任一；仅前台）
      └─ LocationResolver.locate()  [Dispatchers.IO]
          ├─ 45s 内缓存 → 直接用
          ├─ NETWORK 新定位（≤4.5s 或 2.5s）→ 失败再 GPS（≤3.5s / 2.0s）
          ├─ 仍无新定位 → 最近 24h 缓存（取最新）
          └─ DirectReverseGeocoder.lookupName(lat, lon)
               https://api.bigdatacloud.net/data/reverse-geocode-client
                 ?latitude=…&longitude=…&localityLanguage=zh-Hans
               URL.openConnection(Proxy.NO_PROXY)   ← 忽略系统/Wi-Fi 代理
               connect/read timeout 3.5s；失败或非 2xx → null
          └─ 地名取不到 → "北纬 39.2373° · 东经 123.1500°"
```

- 网络解析只用经纬度，不带任何手记内容、照片、设备标识或账号。
- 省 / 市 / 区取后两段，最多 36 字符；最终版用 `zh-Hans` 返回简体（修正了 `zh` 偶发返回「大連市」繁体字的问题）。
- 定位结果跟着 Composer 会话（`noteId`）保存；如果用户在解析过程中离开编辑页，结果会被丢弃，不会写进另一篇手记。
- 编辑已有手记：`locationName/latitude/longitude` 随 `EditorDraft` 初始化并参与 dirty 签名；替换 / 清除 / 更新都会正确标记修改。
- 权限流程：未授权时先请求权限；用户拒绝后点「获取定位」会得到友好提示而不是崩溃；系统定位关闭时提示先打开定位服务；无信号时提示换开阔处或稍后再试。

## 7. 数据、备份与草稿

- **Draft 与已发布共用 `Note` 模型**，以 `isDraft` 区分；草稿不进入正文列表、不参与月份计数；发布时更新 `updatedAt/createdAt` 并转为正式手记。首页只显示最近一篇草稿；统计卡分别计数。
- **保存策略**：每次退出编辑且有未发布修改时弹玻璃面板：`存为草稿 / 继续写 / 不保存`；首次空白则直接返回。发布时如已有未保存草稿则一并清除；「一键成稿」是预览态，此时不写盘，确认「收进手记」才提交（第一次发布为已发布，不会存成草稿）。
- **原子写**：`notes.json.tmp` → `fd.sync()` → rename；失败保留旧文件；图片先写临时 `.tmp` 再 rename，写入异常会清理，防止半张图。启动加载若 JSON 损坏会尝试 `.bak`? （当前实现把损坏文件另存并回退空列表，不崩溃；详见 `NoteRepository`。）
- **备份**：SAF `CreateDocument` / `OpenDocument`；导出用临时 ZIP，再拷贝到目标 `OutputStream`，完成后删除临时文件；导入先复制到 cache 并限长，再用 `ZipFile` 逐项校验与暂存图片，成功才生成新列表，失败清理暂存并保留原数据。合并按 id 去重，不覆盖已有手记。
- 细节字段与限制见 README「数据与备份格式」和 `BackupManager.kt` 常量。

## 8. 可访问性与边界

- 主要点击目标：顶部圆形按钮 48dp、胶囊高度 44–48dp、筛选行 58dp、面板按钮 48dp、Snackbar 撤销按钮最小 44dp 点击区（视觉可小）。
- 原生按钮/输入都有 `contentDescription`、`onClickLabel`、`selected` 语义；筛选面板为模态 Sheet，`BackHandler` 优先关闭。
- 字体放大尚未做全面验证（系统默认字号下测试）；横屏/平板未覆盖。
- 动画在开发者选项「移除动画」/低端设备上的降级未专门处理；所有效果都有非 shader fallback（无 RuntimeShader 时用纸色圆角底与静态渐变）。

---

*设计取舍、像素证据与变更原因均来自本次实现过程；截图见 [`docs/screenshots/`](screenshots/)，测试步骤见 [TEST_REPORT.md](TEST_REPORT.md)。*
