# 手记 · 随手记一下。

> 一款纯本地、端侧智能、以 [GlassUI](https://github.com/Genlue/GlassUI) 安卓端液态玻璃为视觉核心的手记 App。  
> 照片 + 随手写几句，手记替你拟题、读懂情绪、取色并选好版式。

仓库：<https://github.com/Genlue/shouji> · 发布页：[Release v1.1.0](https://github.com/Genlue/shouji/releases/tag/v1.1.0)

<p>
  <img src="docs/screenshots/01_home.png" width="30%" alt="首页">
  <img src="docs/screenshots/12_detail_journal.png" width="30%" alt="手账拼贴">
  <img src="docs/screenshots/14_detail_more_sheet_glass.png" width="30%" alt="液态玻璃底部面板">
</p>

| 项目 | 值 |
| --- | --- |
| 应用名 / 包名 | 手记 / `com.shouji.notes`（debug 为 `com.shouji.notes.debug`） |
| 版本 | v1.1.0（versionCode 3） |
| 编译 / 目标 SDK | Android 17：compileSdk **37.2**，targetSdk **37** |
| 最低系统 | Android 13（API 33，GlassUI 模糊管线要求的底线） |
| 实测环境 | MuMu 6.8.23.0，**Android 15 / API 35**（主手工测试）；Google Android Emulator 37.4.5，**Android 17.2 / API 37**（release 复核），均 1080 × 1920 |
| 安装包 | [**shouji-v1.1.0.apk**](https://github.com/Genlue/shouji/releases/download/v1.1.0/shouji-v1.1.0.apk)（release，约 2.9 MB，R8 + 资源压缩，GitHub Actions 自动构建） |
| 源码 | 本仓库 `main` 分支（tag `v1.1.0`）；Release 页面的 **Source code (zip)** 为 GitHub 自动生成，已包含 `glassui-maven/`、图标脚本、文档与 Android 17.2 复核截图 |
| 校验值 | [`SHA256SUMS.txt`](https://github.com/Genlue/shouji/releases/download/v1.1.0/SHA256SUMS.txt)（APK / 示例备份） |
| 示例备份 | [`shouji-demo-backup.zip`](https://github.com/Genlue/shouji/releases/download/v1.1.0/shouji-demo-backup.zip)（4 篇 · 4 种版式 · 5 张照片；仓库内也有 [`samples/shouji-demo-backup.zip`](samples/shouji-demo-backup.zip)） |

> **关于 Android 17**：应用使用 Android 17 的 SDK（API 37.2）编译、targetSdk 37。**MuMu 模拟器目前没有 Android 17 环境**——本机 MuMu 6.8.23.0 的两个实例均为 Android 15.0；`MuMuManager.exe upgrade --vmindex 0 --android_version 17` 返回 `unsupported upgrade target Android version: 17`（errcode 60018），官网也仍以 Android 15 为最新镜像。因此除 MuMu Android 15 全套手工测试外，另安装了官方 **Android 17.2（API 37.2）Google APIs x86_64 系统镜像**，在 Android Emulator 上安装同一份 release APK 复核：冷启动、首页、滚动时金字塔模糊与玻璃胶囊、详情、更多/筛选玻璃面板、系统文件选择器导入示例备份（4 篇 / 5 张照片）、定位权限弹窗、杀进程重启后数据保留均通过（截图见 [Android 17.2 复核截图](docs/screenshots/android17/README.md)）。定位地名解析在 API 37 模拟器上因 GNSS 注入未取得 fix，仍以 MuMu Android 15 的实测为准。

### 2026-12-27 后续调整（创建标题 · 去标签 · 首页文案 · 城市定位 · 应用内更新）

- **创建先起标题**：新建手记先弹标题面板，只有「智能」「确定」两个按钮。填了字点「确定」就用你写的；留空点「确定」就是空标题（预览、成稿与详情都保留空标题，不再自动补一个智能标题）。点「智能」由端侧按之后写的内容拟题。编辑器顶部新增标题行可随时再改；成稿预览与详情页同样支持。
- **去掉标签与「手记会这样读」**：编辑页不再显示端侧实时分析卡；标签系统整体移除（不再提取、存储、展示或按标签搜索）。旧笔记 / 备份里的 tags 字段读取时忽略；旧版定位失败时写入的「北纬 … · 东经 …」坐标标签会在加载 / 导入时清理。
- **首页文字可改**：大标题和两行小字不再写死。首页日期行右侧的「改文字」打开面板：6 个预设（默认改为更直白的「随手记一下。」，原「把日子，记成故事。」保留为一个可选预设），也可完全自己写或全部留空；保存在 SharedPreferences 的 home_title / home_subtitle。
- **自动定位只给城市名**：新建手记在标题步骤结束后自动请求 / 执行一次定位（已有权限时在标题面板背后就开始定位）。地名解析依次尝试系统 Geocoder → BigDataCloud → Nominatim，只显示「城市 · 区县」一类的地名（如 大连市 · 长海县）；成功结果按约 10 km 网格缓存 30 天，全部失败时提示「没能解析出城市名」，绝不回退为经纬度。
- **应用内更新**：设置页新增「应用更新」。通过 GitHub Release API 检查最新正式版（数值化比较版本号、忽略 draft / prerelease），展示更新说明与体积，下载 APK 带进度、大小与可选 SHA-256 校验。安装前校验包名、versionCode、版本名与签名，再经 FileProvider 交给系统安装器；首次安装按系统提示允许「安装未知应用」。启动时自动检查（6 小时内不重复），限流 / 断网 / 签名不符都有中文提示。
- **验证**：testDebugUnitTest 34 / 34 通过（新增更新解析与城市名解析单测）；debug、release 构建成功；MuMu Android 15 实测创建先弹标题、空标题与智能标题、发布后无标签、首页改文字、自动定位到 大连市 · 长海县、更新检查与限流提示。

### 2026-12-27 修复更新（标题 · 输入法 · 首页）

- **智能标题更像标题**：不再把「今天早上挤地铁上班」「但是空气好清新」这类整句直接当标题；先去掉口头语、时间词、连词和语气词，再把「空气好清新 → 清新的空气」「第一次尝试做… → 第一次做…」等句式收敛，然后用主体词 / 地点 / 修饰 / 文本里的时段 / 活动组合拟题（如「清晨的雾气」「窗台的多肉」「海边的明信片」「周末爬山」）。「好累」「下雨了」「晚安」这类短句直接用原句；没有文字线索也没有照片时默认「日常」，不再被排序误判成「治愈」。
- **输入法不再挡住弹窗**：`GlassSheet` 统一按 IME insets 上移，可用高度不足时内部滚动；改标题面板（成稿预览 / 详情页）自动聚焦并保证输入框可见；打开任意底部面板会先收起旧键盘；搜索页结果区与 Snackbar 跟随键盘，从搜索进入详情自动收键盘。
- **首页筛选胶囊**：点「全部 / 收藏 / 有图 / 文字」不再弹底部大面板，而是从顶部胶囊向下弹性「分裂」出 4 个等宽胶囊（依次弹簧落入、轻微回弹；遮罩 / 返回收起）；筛选胶囊与品牌、搜索、设置统一为 44dp 高。
- **分页与日期归档**：首页继续按月份归档（月标题显示整月总篇数），每页 20 篇，滑近底部自动加载，也可点「再看 20 篇」；底部显示「已显示 x / y 篇 · 按月份归档」，全部加载后显示「已按月份归档 N 篇」；切换筛选自动回到第一页。
- **验证**：20 / 20 单测通过；MuMu Android 15 上用新 release 构建回归通过，截图见 [修复回归截图](docs/screenshots/fix-20261227/README.md)，详细用例见 [测试报告](docs/TEST_REPORT.md) 第 7 节。已随 v1.0.1 交由 GitHub Actions 自动构建并发布：[Release v1.0.1](https://github.com/Genlue/shouji/releases/tag/v1.0.1)（`shouji-v1.0.1.apk`、`SHA256SUMS.txt`、`shouji-demo-backup.zip`）。

<p>
  <img src="docs/screenshots/fix-20261227/02_filter_capsule_menu.png" width="30%" alt="筛选胶囊向下展开">
  <img src="docs/screenshots/fix-20261227/03_title_sheet_above_ime.png" width="30%" alt="改标题面板随输入法上移">
  <img src="docs/screenshots/fix-20261227/06_home_archive_end.png" width="30%" alt="按月归档与分页">
</p>

---

## 立即体验

1. 从 [Release v1.1.0](https://github.com/Genlue/shouji/releases/tag/v1.1.0) 下载 `shouji-v1.1.0.apk` 后安装：`adb install -r shouji-v1.1.0.apk`（也可在 Android 设备上直接点击 APK 安装）。
2. 首次启动是空状态，可以直接点 **写手记**：先起个标题（可以留空，也可以点「智能」），再写正文或放照片。
3. 想先看排好版的示例：把 Release 里的 `shouji-demo-backup.zip`（或仓库中的 `samples/shouji-demo-backup.zip`）放进手机的 `Download` 文件夹，打开 **设置与数据 → 导入手记备份** 选中它。示例包含 4 篇手记，正好覆盖四种版式：
   - **杂志感**：[`13_detail_magazine.png`](docs/screenshots/13_detail_magazine.png) · 晚霞
   - **明信片**：[`11_detail_postcard.png`](docs/screenshots/11_detail_postcard.png) · 山雾
   - **手账拼贴**：[`12_detail_journal.png`](docs/screenshots/12_detail_journal.png) · 拿铁与花（3 张照片）
   - **留白札记**：[`10_detail_quote.png`](docs/screenshots/10_detail_quote.png) · 纯文字
4. 新建手记时会自动定位一次（在标题步骤后询问权限）；授予「仅在使用该应用时允许」后显示城市名（如 `大连市 · 长海县`）。编辑页也能随时「获取定位 / 更新 / 清除」。

> 安装包使用 Android 调试证书签名，适合本地安装与验收；若要上架应用商店，请换成你自己的发布签名。应用已关闭系统云备份，数据只在设备里或你主动导出的 `.shouji.zip` 里。

---

## 功能

### 随手记，剩下的交给端侧智能
- **照片**：最多 9 张，系统照片选择器多选；自动旋转校正、缩小到最长边 2048 px、生成 320 px 缩略图。原图不修改。
- **文字**：最多 5000 字，保留段落；不写也能只发照片，只写也能成篇。
- **创建先起标题**：新建时先弹标题面板，「智能」按内容自动拟题，「确定」用输入的字（留空就是空标题）；编辑器、成稿预览与详情页都可再改。
- **四种精排版式**：杂志感（大图与留白）、明信片（满幅裁切 + 叠片）、手账拼贴（胶带拍立得）、留白札记（文字主角）。可一键轮换。
- **订正而不夺权**：自动标题不满意可自己改，也能一键换回智能标题，或干脆留空；已发布的手记可以再换版式、编辑或转草稿。
- **草稿**：写一半可「存草稿」；首页出现「有一篇草稿还没写完」；返回时若有未保存内容会询问存草稿 / 继续写 / 不保存。

### 找得到
- 全文搜索（标题、正文、心情、地名），高亮关键词片段；空结果会给出温和提示。
- 四种筛选：全部 / 收藏 / 有图 / 文字；点顶部筛选胶囊向下展开一列等宽玻璃胶囊（弹簧落入、依次回弹），选中态与当前筛选清楚显示在顶部胶囊。
- 时间归档与分页：首页按月份归档，月份标题带整月总篇数；每页 20 篇，滑近底部自动加载，也可手动「再看 20 篇」；全部加载后显示「已按月份归档 N 篇」。
- 收藏一键点亮；删除进入 8 秒宽限 Snackbar，点「撤销」原样找回（含照片与排版）。

### 液态玻璃，而不是半透明白卡片
- 悬浮胶囊、圆形图标按钮、主按钮、输入搜索条全部由 **GlassUI 的 `glassEffect`** 绘制：真实 backdrop 采样、GPU 模糊、1.5× 鲜活度、SDF 边缘折射、按压缩放。
- 底部菜单（更多、标题编辑、删除 / 清空 / 退出确认、许可）使用 **GlassUI 的 `glassPanel`**：`GlassMaterial(blur = 11dp, SrcOver 纸色层)` + `GlassShape(smoothing = 0.7)`，采样背后页面，而不是叠一层假透明 PNG；筛选是顶部胶囊展开的一列独立玻璃胶囊。
- 首页、编辑、预览、详情、搜索、设置顶部有 **五级高斯金字塔纱幕**（32 / 18 / 8 / 2 / 0 dp 的 Blur + `BlendMode.Plus` 叠加，再压一层淡纸色 scrim）。这是从 GlassUI 的 `LiquidTopBlur` 移植的同一套思路，滚动时能看见内容在胶囊背后被渐次模糊、提亮。
- 阴影是自绘的 8 dp 轻柔环境影，不放进会被裁切的玻璃 layer 里；浅色与深色都保持克制，没有矩形截断。
- 细节见 [设计说明](docs/DESIGN.md)。

### 此刻在哪里（新建时自动定位）
- 新建手记时自动定位一次：已有权限就直接定位；没有权限会在标题步骤结束后弹一次运行时权限（粗略/精确位置二选一均可），不申请后台定位。之后仍可在编辑页手动「获取定位 / 更新 / 移除」。
- 用 Android `LocationManager` 取网络/GPS 新定位，失败回退最近 24 小时的缓存；再交给 BigDataCloud 反向地名服务（`localityLanguage=zh-Hans`）。
- **该 HTTPS 请求明确使用 `Proxy.NO_PROXY`，忽略系统/Wi‑Fi 代理。** 已把模拟器全局代理设成不可用的 `127.0.0.1:9` 后实测，仍能解析出 `大连市 · 长海县`。
- 地名服务不可达、超时或没有网络时，不写入定位并提示「没能解析出城市名」；不再用经纬度充当地名。解析顺序为系统 Geocoder → BigDataCloud → Nominatim，成功结果按城市级网格缓存 30 天。
- 定位显示名（locationName）与经纬度一起保存，首页、详情、搜索都能看到；旧版坐标标签会在加载时清理，已保存手记不会再次触发联网。
- 隐私边界：**内容与照片永不上传**；新建时的自动定位（或手动点定位）才会把经纬度直连发给上述地名解析服务，仅用于换取城市名。系统云备份与换机迁移已显式关闭（`allowBackup=false` + `dataExtractionRules` 全部 exclude）。

### 把数据握在自己手里
- 本地原子写入：`filesDir/notes.json`（写临时文件、同步、重命名），照片与缩略图在 `filesDir/images/`。
- 导出：系统文件选择器（SAF）保存为 `.shouji.zip`，内含 `backup.json` + `images/<id>.jpg`；实测 4 篇、5 张照片约 672 KB。**不需要存储权限。**
- 导入：合并而非覆盖；校验格式、路径、条目数、解压体积与每张图片解码，先落盘再提交；重复 id 跳过，全部成功才替换状态；任何失败不改动现有手记。重复导入提示「跳过 N 篇重复手记」。
- 清空：二次确认面板说明将删除的数量；清空后照片目录也一并清空。
- 备份上限：归档 200 MB、解压 360 MB、单图 32 MB、最多 4000 条目 / 9 图每篇 / 2000 篇。

### 其他
- 深色 / 浅色 / 跟随系统，选择持久化；深色不是简单反色，而是暖墨纸底 + 暗色液态玻璃。
- 应用内更新：设置页检查 GitHub 最新 Release，展示更新说明与体积；下载完成后校验大小 / SHA-256 / 包名 / versionCode / 签名，再交给系统安装器。
- 全屏大图查看：双指缩放、拖动、双击复位、左右切换、计数；加载时不再漏出占位渐变。
- 动态取色贯穿四套版式；填充按钮与标签会按 WCAG AA 自动压深同色系（保持色相，不改变玻璃光学）。
- 中文界面、系统 `return / 返回`、边到边；所有底部面板、搜索页与编辑页都按输入法 insets 避让（面板在键盘上方弹出，空间不足时内部滚动）。

---

## 截图

下表截图来自最终 release 构建，1080 × 1920，拍摄于 MuMu Android 15 模拟器；Android 17.2 模拟器上的复核截图见 [`docs/screenshots/android17/`](docs/screenshots/android17/README.md)。更多见 [`docs/screenshots/`](docs/screenshots/)。

| | |
| --- | --- |
| ![首页](docs/screenshots/01_home.png) 首页：单行顶部玻璃胶囊 | ![滚动时的金字塔模糊](docs/screenshots/02_home_scrolled_pyramid_blur.png) 滚动：内容在顶部纱幕与胶囊背后 | 
| ![筛选玻璃面板](docs/screenshots/04_filter_sheet_glass.png) 筛选面板：GlassUI `glassPanel` | ![更多操作玻璃面板](docs/screenshots/14_detail_more_sheet_glass.png) 更多操作：可读的液态玻璃底部面板 |
| ![编辑实时分析](docs/screenshots/23_editor_live_insight.png) 边写边看：端侧实时分析 | ![编辑页定位](docs/screenshots/22_composer_location_glass.png) 编辑页：此刻定位 |
| ![定位权限](docs/screenshots/21_location_permission.png) 仅在点击时请求权限 | ![清空确认](docs/screenshots/20_confirm_sheet_glass.png) 删除确认：同一套玻璃底板 |
| ![深色首页](docs/screenshots/19_home_dark.png) 深色首页 | ![深色设置](docs/screenshots/18_settings_dark.png) 深色设置 |
| ![搜索](docs/screenshots/15_search_results.png) 搜索：结果与地名 | ![全屏大图](docs/screenshots/26_image_viewer.png) 全屏大图查看 |

![编辑页生成预览](docs/screenshots/24_preview_quote.png)

### Android 17.2（API 37）实测复核

同一份 release APK 在官方 Android 17.2 系统镜像（Google APIs x86_64 r08）+ Android Emulator 37.4.5 上运行；1080 × 1920，冷启动空态、导入示例备份、滚动顶纱、详情与玻璃面板全部正常。

<p>
  <img src="docs/screenshots/android17/01_home_empty.png" width="30%" alt="Android 17.2 首次启动空态">
  <img src="docs/screenshots/android17/05_home_scrolled.png" width="30%" alt="Android 17.2 滚动：金字塔模糊与玻璃胶囊">
  <img src="docs/screenshots/android17/07_more_sheet.png" width="30%" alt="Android 17.2 更多操作玻璃面板">
</p>

![Android 17.2 首页（已导入示例备份）](docs/screenshots/android17/04_home_demo.png)

---

## 技术栈与结构

- **语言 / UI**：Kotlin 2.5.0，Jetpack Compose（Compose Multiplatform UI 1.13.0 + AndroidX Material3 1.5.0），单 Activity，自绘图标，无 XML 布局。
- **构建**：Gradle 9.9.4，Android Gradle Plugin 9.5.3，JDK 21，build-tools 37.0.0。
- **状态**：`ShoujiViewModel` + 不可变 `UiState`，Compose Navigation 状态机（Home / Composer / Preview / Detail / Search / Settings），`StateFlow` 驱动。
- **持久化**：kotlinx.serialization JSON + 原子文件写；偏好设置用 SharedPreferences；无数据库、无账号、无分析 SDK、无广告 SDK。
- **液态玻璃**：[`glassui-maven/`](glassui-maven/) 是自包含的本地 Maven 仓，包含 `miuix-glass`、`miuix-blur`、`miuix-material`、`miuix-ui` 的 `0.9.5-07186eb-SNAPSHOT` Android 工件（由 Genlue/GlassUI 的 `android-overlay` 发布而来，详见 [THIRD_PARTY_NOTICES](THIRD_PARTY_NOTICES.md)）。
- **测试**：`kotlin.test` + JUnit4，34 个纯 JVM 单测覆盖标题/情绪/取色/版式/文本归整、首页分页与按月归档、更新发布解析与版本比较、城市名解析与旧坐标标签识别；手工测试记录见 [测试报告](docs/TEST_REPORT.md)。

```
app/src/main/kotlin/com/shouji/notes/
├─ MainActivity.kt / ShoujiApp.kt        # 入口、主题宿主与页面切换
├─ ShoujiViewModel.kt                    # 所有状态与意图：编辑、草稿、发布、撤销、备份、定位
├─ core/Models.kt                        # Note / NoteImage / Insight / 布局与色板
├─ core/NoteIntelligence.kt              # 端侧「智能」：标题、情绪、取色、版式
├─ core/Updates.kt                       # 更新发布解析与版本比较（纯 JVM）
├─ core/NoteFeed.kt                       # 首页分页 + 按月归档的纯逻辑
├─ data/NoteRepository.kt                # 原子 JSON 存储 + 主题偏好
├─ data/ImageProcessor.kt                # 解码/旋转/缩放/JPEG、缩略图、亮度/饱和度/色温/焦点/调色板
├─ data/BackupManager.kt                 # .shouji.zip 导出与校验型合并导入
├─ data/UpdateManager.kt                 # GitHub Release 检查、APK 下载校验与安装
├─ data/LocationResolver.kt              # 定位 + 多源地名解析（城市名，可缓存）
├─ ui/theme/                             # 暖纸色/深色语义色、字体、WCAG 对比辅助
├─ ui/components/
│  ├─ GlassComponents.kt                 # GlassUI glassEffect 封装：胶囊、圆钮、玻璃底、对比色
│  ├─ PyramidTopVeil.kt                  # 五级高斯金字塔顶部纱幕 + 纸色 scrim
│  ├─ Overlays.kt                        # GlassSheet(glassPanel 背景层)、Snackbar、确认/标题面板、大图查看
│  ├─ NoteArtwork.kt                     # 四种版式的精排渲染 + 定位行
│  ├─ SmartImage.kt / AmbientBackground.kt / ShoujiIcons.kt
└─ ui/screens/                           # Home / Composer / Detail / Search / Settings
app/src/test/kotlin/…/NoteIntelligenceTest.kt   # 17 个端侧智能单测
app/src/test/kotlin/…/NoteFeedTest.kt          # 2 个分页 / 归档单测
app/src/test/kotlin/…/UpdateLogicTest.kt       # 8 个更新解析 / 版本比较单测
app/src/test/kotlin/…/LocationNameTest.kt      # 7 个城市名 / 旧坐标标签单测
tools/                                   # make_icons.py、ui.py 等开发/测试脚本（不进 APK）
design/                                  # 用户提供的源图标、各形态图标与预览
samples/                                 # 示例照片、示例备份、真实导出备份
docs/                                    # 设计说明、测试报告、最终截图
dist/                                    # 最终 APK 与校验和
glassui-maven/                           # 自包含 GlassUI Android 依赖仓（离线构建用）
reference/                               # 开发过程材料：GlassUI 参考源码、过程截图、构建日志（非交付必需）
```

### 端侧智能怎么工作
`NoteIntelligence.analyze()` 是一个确定性的、可解释的中文写作 + 图像特征启发式引擎：
1. **归一化**：去多余空行，保留原文不改写。
2. **情绪**：按线索词加权（如「什么也不做 / 发呆 / 刚刚好」→ 松弛，「晚霞 / 风也软软 / 没那么糟」→ 治愈，「好烦 / 难受 / 受不了」→ 感怀），并受照片亮度/冷暖/饱和度影响；有照片时用色彩补足，两者都没有线索时默认「日常」，不会因为优先级排序被误判成「治愈」。
3. **标题**：先清理口语句子（去掉「今天 / 但是 / 感觉 / 终于 / 希望…」等开头与语气词），再收敛句式（「空气好清新 → 清新的空气」「第一次尝试做… → 第一次做…」「看了一场电影 → 看一场电影」），然后用主体词、地点、修饰词、文本里的时段（清晨 / 深夜 / 午后…）与轻量活动组合拟题（如「下班路上的粉橘色晚霞」「清晨的雾气」「窗台的多肉」「海边的明信片」「周末爬山」）；没有主体可组合时才用清理后的短句；「好累」「下雨了」「晚安」等短句直接以原句为题，纯语气词回退到按心情 / 时段的兜底标题。
4. **配色**：从照片的主色/氛围光 + 情绪基色落到 10 个纸感强调色之一（晚霞橘、蜂蜜金、陶土棕、玫瑰茶、鼠尾草、松石青、海盐蓝、暮山蓝、鸢尾紫、墨石灰）；没照片时用情绪色。
5. **版式**：照片数量、纵向/横向、明暗与冷暖、文字长度、情绪共同决定推荐——多张暖调高饱和照片 → 手账拼贴；横图、文字多、情绪安静 / 晚霞 → 杂志感；竖图或单张氛围照 + 中短文字 → 明信片；纯文字或文字为主 → 留白札记。用户随时可以轮换并保存。

所有计算在进程内完成，无模型文件下载、无网络调用、无内容上传；换一台设备、同一输入得到同样结果。

### 数据与备份格式
- 运行数据：`filesDir/notes.json`；照片 `filesDir/images/{id}.jpg`，缩略图 `{id}_thumb.jpg`。
- 导出：`backup.json` + `images/{id}.jpg`（ZIP，UTF-8）。
  ```json
  {
    "format": "shouji-backup", "version": 1, "exportedAt": 1798348800000, "appVersion": "1.0.1",
    "notes": [{
      "id": "…", "createdAt": 1798348800000, "updatedAt": 1798348800000,
      "title": "清晨的山雾", "body": "…", "layout": "POSTCARD",
      "moodKey": "calm", "moodLabel": "宁静", "accent": 4283726740,
      "isFavorite": false, "isDraft": false, "titleEdited": false,
      "locationName": "大连市 · 长海县", "latitude": 39.237256, "longitude": 123.150032,
      "images": [{ "id": "demo_road" }]
    }]
  }
  ```
  导入时图片元数据会重新在本机分析生成，因此示例备份只需提供图片文件与 id；手记 id、标题、排版与位置会保留。

---

## 从源码构建

环境：**JDK 21**、Android SDK Platform **API 37.2**（Android 17）、Build‑Tools **37.0.0**、Gradle 通过仓库自带 wrapper 获取（9.9.4）。首次构建需要能访问 Google Maven / Maven Central 拉取 AndroidX、Compose、Kotlin 依赖；GlassUI 依赖已随仓库放在 `glassui-maven/`，不需要单独发布或联网拉取。

```bash
# 1. 让 Gradle 找到 Android SDK（按你的实际路径修改；不要提交 local.properties）
#    Windows 例：sdk.dir=C\:\\Users\\you\\AppData\\Local\\Android\\Sdk

# 2. 指定 JDK 21
export JAVA_HOME=/path/to/jdk-21

# 3. 单元测试 + 调试包 + 正式包
./gradlew :app:testDebugUnitTest :app:assembleDebug :app:assembleRelease --console=plain

# Windows PowerShell 等价写法
$env:JAVA_HOME = "C:\path\to\jdk-21"
.\gradlew.bat :app:testDebugUnitTest :app:assembleDebug :app:assembleRelease --console=plain
```

- 产物：`app/build/outputs/apk/debug/app-debug.apk`、`app/build/outputs/apk/release/app-release.apk`。
- 若在带中文的工程路径下 `./gradlew` 启动失败（本机 MSYS Bash 遇到的 wrapper 路径问题），可以直接用 JDK 运行 wrapper：
  ```bash
  "$JAVA_HOME/bin/java.exe" -cp gradle/wrapper/gradle-wrapper.jar \
      org.gradle.wrapper.GradleWrapperMain :app:assembleRelease --console=plain
  ```
  `gradle.properties` 中的 `android.overridePathCheck=true` 就是为此类路径准备的；正常路径下保留也无害。
- release 使用 Android 证书签名：本地回退到本机 debug key；GitHub Actions 通过 Secrets 注入与 v1.0.0 相同的 keystore，保证覆盖升级兼容。上架请更换为自己的发布签名。
- `local.properties` 是本机路径，不随源码包分发；请按上面的方式新建。

### 自动发布（GitHub Actions）

- 推送形如 `v1.0.2` 的 tag 会触发 [`.github/workflows/release.yml`](.github/workflows/release.yml)：JDK 21 + SDK Platform 37.2 + build-tools 37.0.0 → 34 个单测 → `assembleRelease` → `apksigner` 校验 → 上传 `shouji-v<tag>.apk`、`SHA256SUMS.txt`、`shouji-demo-backup.zip` 并创建 / 更新 GitHub Release（设为 latest）。
- 手动 `workflow_dispatch` 只构建并上传 Actions artifact，不创建 Release，方便先试跑；tag 与 `versionName` 不一致会直接失败。
- 签名 Secrets：`SHOUJI_KEYSTORE_B64`（与 v1.0.0 相同的 debug 证书 keystore，base64）、`SHOUJI_KEYSTORE_PASSWORD`、`SHOUJI_KEY_ALIAS`、`SHOUJI_KEY_PASSWORD`；缺失时回退到 runner 默认 debug key（仅适合试跑，不保证覆盖升级）。

---

## 验证摘要

- **单测**：`NoteIntelligenceTest` 17 + `NoteFeedTest` 2 + `UpdateLogicTest` 8 + `LocationNameTest` 7，共 34 / 34 通过（0 失败、0 跳过）。
- **2026-12-27 后续调整轮**：MuMu Android 15（API 35）上以 debug 包实测：新建手记先弹标题面板、空标题保存与预览、点「智能」生成「下班路上的晚霞」、发布后预览 / 详情 / 首页不再出现标签与「手记会这样读」；首页「改文字」套用预设并保存生效；标题步骤结束后自动弹出定位权限，允许后自动定位到 大连市 · 长海县（无坐标兜底）；设置页自动 / 手动检查更新，真实命中 GitHub API 限流时界面显示「检查得太频繁了，请过一会儿再试」；用低版本调试包实测「发现新版本 v1.0.1 → 下载 2.7 MB → SHA-256 / 安装包解析 → 提示测试版不能覆盖正式版」。release（R8 + 资源压缩，约 2.9 MB）构建成功。
- **v1.1.0 发布**：[GitHub Actions 运行 52096892808](https://github.com/Genlue/shouji/actions/runs/52096892808) 成功（34 项单测 → assembleRelease → apksigner 校验 → GitHub Release）。[Release v1.1.0](https://github.com/Genlue/shouji/releases/tag/v1.1.0) 资产：`shouji-v1.1.0.apk`（2,901,528 字节，versionName 1.1.0 / versionCode 3）、`SHA256SUMS.txt`、`shouji-demo-backup.zip`。APK 实际 SHA-256 与校验文件一致（`2588d606…3210cb`），签名证书 SHA-256 为 `65f6ac…2c94`，与 v1.0.0 / v1.0.1 相同；在 MuMu Android 15 上从已装 v1.0.1 直接覆盖安装成功，原有 4 篇手记 / 5 张照片 / 193 字全部保留，设置页显示 v1.1.0。
- **2026-12-27 修复轮**：MuMu Android 15 上对 release 构建验证了新标题（「清晨的雾气」「好热的天气」）、改标题面板随 IME 上移（成稿预览与详情页）、手动标题保存 / 用回智能标题、搜索列表与 Snackbar 避让、退出确认前自动收键盘、筛选胶囊弹性展开，以及 53 篇测试数据的分页加载与按月归档；证据见 [修复回归截图](docs/screenshots/fix-20261227/README.md) 与测试报告第 7 节。v1.0.1 由 tag `v1.0.1` 触发 GitHub Actions 自动构建、签名校验并发布。
- **构建**：debug、release（R8 + 资源压缩，约 2.8 MB）均成功；release 包在模拟器上冷启动并完成首页、导入、定位、编辑、预览、导出等验证。v1.0.1 的正式发布包由 GitHub Actions 构建（单测 → assembleRelease → apksigner → GitHub Release），证书 SHA-256 与 v1.0.0 相同（`65f6ac…2c94`），可直接覆盖安装。
- **自动发布**：[`.github/workflows/release.yml`](.github/workflows/release.yml) 在 `v*` tag 上自动发布，`workflow_dispatch` 可先试跑构建并下载 Actions artifact；v1.0.1 与 v1.1.0 均走该工作流。
- **Android 17.2 / API 37 复核**：官方 Android 17.2 Google APIs x86_64 镜像 + Android Emulator 37.4.5（WHPX）；release 冷启动、玻璃/顶纱、4 篇示例导入、定位权限弹窗、重启持久化均通过。MuMu 6.8.23.0 官方最高 Android 15，无法建立 Android 17 实例；已通过 CLI 与官网核实并记录在测试报告。
- **定位**：权限弹窗 → 允许 → 得到 `大连市 · 长海县`（最终版 `localityLanguage=zh-Hans`）；系统代理设为 `127.0.0.1:9` 后仍成功，证明 `Proxy.NO_PROXY` 生效。
- **备份**：导出 4 篇/5 图 → 归档 672 KB，解包含 4 篇完整手记；重复导入跳过 4 篇；清空（notes.json 为空、images 目录清空）后从备份恢复，冷启动后仍在。
- **玻璃**：底部面板文字在最终版中恢复为全对比度；关闭了 GlassUI 在 MuMu 上会产生纯白锯齿边的加色 bloom stroke，改用干净的抗锯齿细边；所有截图见上。
- **图标**：按反馈把自适应图标内容缩小（半径 39dp → 34.5dp）并向右下移 2.2dp；圆角主图标的裁切也同步缩小约 8% 并向右下偏；单色主题图标重画为清晰的记事本 + 笔线形。

未实测或仍有边界的部分请直接看 [测试报告](docs/TEST_REPORT.md) 的「未覆盖与已知边界」一节，以及本次调整新增的边界：拒绝定位权限后的手动重试、弱网下多个地名服务的逐级回退、应用内更新在签名一致的正式版之间真正完成覆盖安装（v1.1.0 之前没有更新入口；本地构建与 CI 发布签名不同，本次用调试包验证到下载与校验，再用 v1.1.0 之后的版本复核安装）、超大备份与损坏归档的边界样例、平板与横屏。

---

## 文档与许可

- [设计说明](docs/DESIGN.md)：玻璃、金字塔纱幕、阴影、面板、图标与排版的设计取舍；四条关键修改的落地方式。
- [测试报告](docs/TEST_REPORT.md)：环境、步骤、证据与未覆盖项。
- [截图索引](docs/screenshots/README.md)。
- [THIRD_PARTY_NOTICES](THIRD_PARTY_NOTICES.md) / [NOTICE](NOTICE)：GlassUI、Miuix、AndroidX、Compose、Kotlin、BigDataCloud 与示例照片的归属。
- 本项目源码以 [Apache‑2.0](LICENSE) 发布；第三方组件保留各自许可。示例照片仅用于演示，来自 Unsplash，按 [Unsplash License](https://unsplash.com/license) 使用；应用本身不内置这些照片。

<p align="center"><sub>随手记一下。</sub></p>
