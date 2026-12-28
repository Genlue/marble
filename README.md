# Marble · 随手记一下。

> Marble（原「手记」）是一款纯本地、端侧智能、以 [GlassUI](https://github.com/Genlue/GlassUI) 安卓端液态玻璃为视觉核心的手记 App。  
> 照片 + 随手写几句，Marble 替你拟题、读懂情绪、取色并选好版式。

仓库：<https://github.com/Genlue/marble> · 发布页：[Release v1.3.1](https://github.com/Genlue/marble/releases/tag/v1.3.1)

<p>
  <img src="docs/screenshots/01_home.png" width="30%" alt="首页">
  <img src="docs/screenshots/12_detail_journal.png" width="30%" alt="手账拼贴">
  <img src="docs/screenshots/14_detail_more_sheet_glass.png" width="30%" alt="液态玻璃底部面板">
</p>

| 项目 | 值 |
| --- | --- |
| 应用名 / 包名 | **Marble**（原「手记」）/ `com.shouji.notes`（debug 为 `com.shouji.notes.debug`；包名保持不变，可直接覆盖升级） |
| 版本 | v1.3.1（versionCode 6） |
| 编译 / 目标 SDK | Android 17：compileSdk **37.2**，targetSdk **37** |
| 最低系统 | Android 13（API 33，GlassUI 模糊管线要求的底线） |
| 实测环境 | MuMu 6.8.23.0，**Android 15 / API 35**（主手工测试）；Google Android Emulator 37.4.5，**Android 17.2 / API 37**（release 复核），均 1080 × 1920 |
| 安装包 | [**marble-v1.3.1.apk**](https://github.com/Genlue/marble/releases/download/v1.3.1/marble-v1.3.1.apk)（release，R8 + 资源压缩，含 arm64-v8a / x86_64 原生库，约 18 MB）；本地构建产物同时放到 `dist/marble-v1.3.1.apk` |
| 源码 | 本仓库 `main` 分支（tag `v1.3.1`）；Release 页面的 **Source code (zip)** 为 GitHub 自动生成，已包含 `glassui-maven/`、内嵌的 llama.cpp 源码、图标脚本与文档 |
| 校验值 | [`SHA256SUMS.txt`](https://github.com/Genlue/marble/releases/download/v1.3.1/SHA256SUMS.txt)（APK / 示例备份） |
| 示例备份 | [`marble-demo-backup.zip`](https://github.com/Genlue/marble/releases/download/v1.3.1/marble-demo-backup.zip)（4 篇 · 4 种版式 · 5 张照片；仓库内也有 [`samples/marble-demo-backup.zip`](samples/marble-demo-backup.zip)） |

> **关于 Android 17**：应用使用 Android 17 的 SDK（API 37.2）编译、targetSdk 37。**MuMu 模拟器目前没有 Android 17 环境**——本机 MuMu 6.8.23.0 的两个实例均为 Android 15.0；`MuMuManager.exe upgrade --vmindex 0 --android_version 17` 返回 `unsupported upgrade target Android version: 17`（errcode 60018），官网也仍以 Android 15 为最新镜像。因此除 MuMu Android 15 全套手工测试外，另安装了官方 **Android 17.2（API 37.2）Google APIs x86_64 系统镜像**，在 Android Emulator 上安装同一份 release APK 复核：冷启动、首页、滚动时金字塔模糊与玻璃胶囊、详情、更多/筛选玻璃面板、系统文件选择器导入示例备份（4 篇 / 5 张照片）、定位权限弹窗、杀进程重启后数据保留均通过（截图见 [Android 17.2 复核截图](docs/screenshots/android17/README.md)）。定位地名解析在 API 37 模拟器上因 GNSS 注入未取得 fix，仍以 MuMu Android 15 的实测为准。

### 2026-12-27 v1.3.0：更名 Marble · 新图标 · 仓库迁移

- **应用名改为 Marble**：启动页、首页品牌胶囊、关于卡片、分享与定位权限文案、版式上的署名、通知栏应用名都换成 Marble；应用包名仍是 `com.shouji.notes`（debug 仍是 `com.shouji.notes.debug`），所以可以直接覆盖升级并保留全部手记、照片、设置与已下载的本地模型。代码包名、资源名与原生库名保留历史前缀，不影响使用。
- **新图标**：使用提供的 1254×1254 玻璃弹珠罐插画，裁切为以罐口、弹珠与星星吊牌为中心的 1004×1004 方形（去掉多余的上 / 左 / 右留白）；用重写后的 `tools/make_icons.py` 生成圆角主图标、圆形图标、自适应图标前景（108dp 图层中把完整裁切图居中缩放到 72dp 可见视口，与软件内小图标同构图；最初版本为 108dp 满版，桌面图标会因此被裁切放大，已在 2026-12-28 修正）、Android 13+ 单色主题图标（罐子 + 弹珠镂空）、应用内品牌图 `ic_app_mark.png`，自适应背景色取插画里的 `#FDE9A8`。预览见 [`design/icon-preview.png`](design/icon-preview.png)。
- **仓库迁移**：GitHub 仓库从 `Genlue/shouji` 改名为 `Genlue/marble`；应用内更新（`UpdateManager` 的 `LATEST_RELEASE_API` / `RELEASES_PAGE`）、User-Agent、APK 缓存文件名、CI 产物（`marble-v<version>.apk`、`marble-demo-backup.zip`、`SHA256SUMS.txt`）、示例备份文件名与全部文档链接一并更新。
- **备份命名**：新导出的默认文件名改为 `Marble-备份-日期-时间.marble.zip`；备份内部格式（`shouji-backup` v1）保持不变，旧的 `.shouji.zip` 备份仍可正常导入。
- **验证**：`testDebugUnitTest` 44 / 44 通过；`assembleDebug` / `assembleRelease` 构建成功。按你的要求，本轮改名、图标与仓库迁移**没有再到 MuMu 模拟器上复测**；上一轮的模拟器实测记录见 [测试报告第 8 节](docs/TEST_REPORT.md)。

### 2026-12-28 图标 · 创建时间排序 · 日历 · 选择胶囊与多列瀑布流（随 v1.3.1 发布）

- **桌面图标不再放大**：自适应图标前景此前把裁切图铺满 108dp 图层，启动器只显示中间 72dp 可见视口，桌面图标因此看起来比软件内标识大一圈（画面被放大 1.5 倍）。`tools/make_icons.py` 现在把完整裁切图等比缩放到 108dp 画布正中的 72dp 视口，重新生成 mdpi→xxxhdpi 的前景与预览图；桌面图标与首页 / 启动页 / 关于页 Marble 左侧的小图标构图一致，圆角、圆形与单色主题图标仍按原规则生成。MuMu 桌面已复测。
- **严格按创建时间排序**：`NoteFeed.newestFirst / oldestFirst` 成为唯一的归档顺序（`createdAt` 优先，只有同毫秒才用 id 稳定打破平局），修改时间、草稿 / 收藏状态不再参与排序。本地读取、保存、导入备份、搜索与首页共用同一套顺序：改标题、改版式、收藏、存草稿都不会移动手记；「倒带」严格按创建时间从最旧到最新。
- **日期归档与日历**：首页由「按月归档」改为「按日归档」，每天一个日期标题（带篇数、今天标记，点标题也能打开日历）。日历面板按月展示，可前后翻月，「今天」一键回到本月；有手记的日期带圆点与篇数，点选后自动加载足够分页并滚动到那一天，落点停在顶部胶囊下方。之后上下滑会连续穿过相邻日期的分区，不会被困在单日。收藏模式下日历只标记收藏的日期；随机模式下选中日期会跳到这次洗牌里第一篇属于那天的手记。
- **顶部「全部」→「选择」胶囊**：可选项改为 **随机 / 倒带 / 收藏 / 默认**（默认 = 原来的全部，最新创建在前；随机带「换一批」重新洗牌；倒带 = 最旧到最新；收藏 = 只看红心）。菜单宽度直接取触发胶囊的宽度（没有最小宽度），四个胶囊与触发胶囊等宽；展开与收起共用一个可中断的 `Animatable` 主进度，逐项错峰落位 / 收回，弹簧收敛更柔和；收起期间不再挂载点击遮罩，快速连点不会吞掉下一次展开动画。
- **1 / 2 / 3 列瀑布流**：设置新增「首页瀑布流」，可选 1、2、3 列并持久化（`home_columns`）。一列保持原来的整张纸片式排版（标题、正文、照片完整展示）；两列是错落瀑布流（照片做主，最多 3 行标题 + 3 行摘录，纯文字卡片收成短札）；三列是封面速览（方形封面 + 2 行短标题 + 时间 + 小徽标）。日期标题、草稿 / 更新横幅与页脚始终通栏。
- **验证**：`testDebugUnitTest` 49 / 49 通过（`NoteFeedTest` 2 → 7：创建时间排序、随机洗牌可复现、按日归档、日历月网格、列数夹取）；debug / release 构建成功；MuMu Android 15（API 35，1080×1920）实测：桌面图标、1/2/3 列切换与重启持久化、随机 / 倒带 / 收藏 / 默认四种选择、日历翻月与跳转到第 2 页之后的日期（1 列 / 3 列 / 随机模式）、相邻日期连续滑动、展开 / 收起 / 快速连点动画。证据见 `reference/fix-20261228/`（本地验收材料，未入库）。
- **v1.3.1 发布**：[GitHub Actions 运行 52225793815](https://github.com/Genlue/marble/actions/runs/52225793815) 成功（7m18s；tag `v1.3.1` → commit `f70d030`；49 项单测 → `assembleRelease` → `apksigner` 校验 → GitHub Release）。资产：`marble-v1.3.1.apk`（18,499,077 字节，SHA-256 `56081d8a…c7735c`）、`marble-demo-backup.zip`（646,166 字节，SHA-256 `3e6ced54…6d87`）、`SHA256SUMS.txt`；下载复核与 `SHA256SUMS.txt` 一致，`aapt2` 读出 versionCode 6 / versionName 1.3.1 / label Marble / native-code arm64-v8a + x86_64，V2 证书 SHA-256 `65f6ac70…2c94`（与 v1.0.0–v1.3.0 相同，可覆盖升级）；CI 产物在 MuMu Android 15 覆盖安装后复核首页、顶部选择菜单、日历面板与桌面图标。发布记录见 [Release v1.3.1](https://github.com/Genlue/marble/releases/tag/v1.3.1)。

### 2026-12-27 标题助手轮（随 v1.3.0 发布）：本地 VisionPsy2-850M / 外部 API · 取标题时机

- **取标题改到准备确认时**：新建手记不再先弹标题面板；照常写文字、放照片，点「一键成稿」准备确认时才自动拟题并弹出确认面板（输入框已经填好建议标题，可以改、「换一题」、「留空」、「用回内置标题」，也可以「停止等待」）。点「确定」后才进入成稿预览。编辑器标题行与预览右上角的「改标题」仍可随时手改或再拟；内容没变时不会每次进入预览都重复询问。
- **标题助手（设置 → 标题助手）**：四选一 —— 内置（原来的本机启发式）/ 仅本地 / 仅云端 / 云端优先（默认）。云端优先的顺序是：外部 API → 失败或没配置时本地模型 → 再不行内置；每一步都会在确认面板里写明来源或回退原因。「仅云端」「仅本地」失败时回退内置并说明原因。
- **本地模型**：把 `VisionPsy2-850M-q4_k_m-imat.gguf` + `mmproj-VisionPsy2-850M-q8.gguf`（约 577 MB，qvac/VisionPsy2-850M-GGUF，Apache‑2.0；基座 Qwen3.5‑0.8B）一键下载到应用私有目录。下载源为 Hugging Face，连不上时自动改 hf-mirror.com；支持断点续传、固定字节数 + SHA‑256 校验、暂停 / 继续，以及带二次确认的删除。模型不打进 APK。推理用 llama.cpp `b11938` + libmtmd 的原生 JNI 桥（`libshouji_llama.so`，arm64‑v8a + x86_64，CPU 推理）：照片先在机内缩到最长边 512 px，最多均匀取 3 张，并配合内置引擎从手记文字提取的中文关键词拟题（短指令明显更适合这个 850M 小模型，能避免它复述原文）；纯文字或没有可识别线索时回退内置。加载与推理全部在本机，不联网。
- **外部 API**：Base URL 默认 `https://api.deepseek.com`，也可以填任意 OpenAI 兼容接口（支持 http 局域网地址，并在面板里提示明文传输风险）。「获取模型」实时读取 `GET /models` 并列出接口返回的全部模型供点选（也可以手填模型 ID 或刷新），不再只给几个固定选项；`GET /user/balance` 显示余额（总额 / 赠送 / 充值及是否可用；其他服务不支持时会显示返回的错误）；推理强度可选 默认 / 关闭 / 低 / 中 / 高 / 最高，DeepSeek 按其当前文档发送 `reasoning_effort`（`none/low/medium/high/max`），其他兼容服务只在非关闭档发送；拟题走 `POST /chat/completions`，有图时以 `image_url` 的 base64 data URL 发送（最多 3 张、最长边 768 px、`detail=low`），无图时只发文本。API Key 用 Android Keystore 的 AES‑GCM 加密后保存在本机 SharedPreferences，默认掩码显示、可清除，不写进备份；401 / 402 / 429 / 超时等都有中文错误说明。
- **隐私边界更新**：内置逻辑与本地模型不联网（只有下载模型时访问 Hugging Face / hf-mirror）；只有你选择「仅云端」或「云端优先」并且配置了外部 API 时，拟题才会把文字摘要与所选照片发给你填写的外部服务。模型文件与 API Key 不进入手记备份，也不进入系统云备份。
- **MuMu 选图修复**：MuMu Android 15 的照片选择器会返回 ImageDecoder 打不开的 URI，现在自动回退为读取字节 + BitmapFactory 解码（并应用 EXIF 方向）；同时修复了 ImageDecoder 返回非预乘位图时 Canvas 崩溃、部分 PNG 加不进来的问题。
- **验证**：`testDebugUnitTest` 44 / 44 通过（新增 `TitleAssistTest` 10 项：标题清理、图片抽样、提示词、URL 归一化、端点与推理强度、请求体、模型 / 余额 / 对话 / 错误解析、中文关键词提取）；debug 与 release 均构建成功。MuMu Android 15（Android 15 / API 35，x86_64）实测：一键下载 578 MB 模型并通过 SHA‑256、暂停 / 继续 / 删除 / 重新下载；导入的中文示例手记「下班路上的粉橘色晚霞」+ 晚霞照片 → 本地模型「粉橘色晚霞与木质栈道」；外部 API 指向本机 OpenAI 兼容 mock 时动态获取 3 个模型、显示余额 ¥88.80、请求带 `reasoning_effort=low` 与 1 张图片（约 58 KB）、标题面板显示「午后窗边的猫 / 来自：外部 API · mock-vision-one」；停掉 mock 后点「换一题」自动回退本地模型并给出原因；新建手记不再弹标题，点「一键成稿」才拟题。**未使用真实 DeepSeek API Key**：DeepSeek 的模型名、余额与推理强度按官方文档实现，只用本机 mock 验证了请求格式、界面与回退流程，没有在真实 DeepSeek 服务上实测；arm64 真机也没有实测（只在 x86_64 MuMu 上跑过本地推理）。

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
- **验证**：20 / 20 单测通过；MuMu Android 15 上用新 release 构建回归通过，截图见 [修复回归截图](docs/screenshots/fix-20261227/README.md)，详细用例见 [测试报告](docs/TEST_REPORT.md) 第 7 节。已随 v1.0.1 交由 GitHub Actions 自动构建并发布：[Release v1.0.1](https://github.com/Genlue/marble/releases/tag/v1.0.1)（`shouji-v1.0.1.apk`、`SHA256SUMS.txt`、`shouji-demo-backup.zip`）。

<p>
  <img src="docs/screenshots/fix-20261227/02_filter_capsule_menu.png" width="30%" alt="筛选胶囊向下展开">
  <img src="docs/screenshots/fix-20261227/03_title_sheet_above_ime.png" width="30%" alt="改标题面板随输入法上移">
  <img src="docs/screenshots/fix-20261227/06_home_archive_end.png" width="30%" alt="按月归档与分页">
</p>

---

## 立即体验

1. 从 [Release v1.3.0](https://github.com/Genlue/marble/releases/tag/v1.3.0) 下载 `marble-v1.3.0.apk` 后安装：`adb install -r marble-v1.3.0.apk`（也可在 Android 设备上直接点击 APK 安装）。
2. 首次启动是空状态，可以直接点 **写手记**：先写正文、放照片（不会一进来就问你标题）；点「一键成稿」准备确认时，才会根据图文拟一个标题让你改或留空，确定后进入成稿预览。想用 AI 拟题：设置 → 标题助手，下载本地模型或配置外部 API。
3. 想先看排好版的示例：把 Release 里的 `marble-demo-backup.zip`（或仓库中的 `samples/marble-demo-backup.zip`）放进手机的 `Download` 文件夹，打开 **设置与数据 → 导入手记备份** 选中它。示例包含 4 篇手记，正好覆盖四种版式：
   - **杂志感**：[`13_detail_magazine.png`](docs/screenshots/13_detail_magazine.png) · 晚霞
   - **明信片**：[`11_detail_postcard.png`](docs/screenshots/11_detail_postcard.png) · 山雾
   - **手账拼贴**：[`12_detail_journal.png`](docs/screenshots/12_detail_journal.png) · 拿铁与花（3 张照片）
   - **留白札记**：[`10_detail_quote.png`](docs/screenshots/10_detail_quote.png) · 纯文字
4. 打开新建手记时会自动定位一次（没有权限时请求一次）；授予「仅在使用该应用时允许」后显示城市名（如 `大连市 · 长海县`）。编辑页也能随时「获取定位 / 更新 / 清除」。

> 安装包使用 Android 调试证书签名，适合本地安装与验收；若要上架应用商店，请换成你自己的发布签名。应用已关闭系统云备份，数据只在设备里或你主动导出的 `.marble.zip` 里（旧版 `.shouji.zip` 备份仍可导入）。

---

## 功能

### 随手记，剩下的交给端侧智能
- **照片**：最多 9 张，系统照片选择器多选；自动旋转校正、缩小到最长边 2048 px、生成 320 px 缩略图。原图不修改。
- **文字**：最多 5000 字，保留段落；不写也能只发照片，只写也能成篇。
- **准备确认时再拟题**：新建时不再弹标题面板；点「一键成稿」时才基于照片 + 文字自动拟题，确认或修改后进入成稿预览，再点「收进手记」。在编辑器标题行或预览的「改标题」里仍可随时手改、再拟一题或留空；设置 → 标题助手决定用内置启发式、本地模型还是外部 API（详见本轮说明）。
- **四种精排版式**：杂志感（大图与留白）、明信片（满幅裁切 + 叠片）、手账拼贴（胶带拍立得）、留白札记（文字主角）。可一键轮换。
- **订正而不夺权**：自动标题不满意可自己改，也能一键换回智能标题，或干脆留空；已发布的手记可以再换版式、编辑或转草稿。
- **草稿**：写一半可「存草稿」；首页出现「有一篇草稿还没写完」；返回时若有未保存内容会询问存草稿 / 继续写 / 不保存。

### 找得到
- 全文搜索（标题、正文、心情、地名），高亮关键词片段；空结果会给出温和提示。
- 顶部「选择」胶囊：**随机 / 倒带（最旧→最新）/ 收藏 / 默认（最新创建在前，即原来的全部）**；点开后向下展开一列与触发胶囊等宽的玻璃胶囊（错峰弹簧落入、可中断），选中态与当前选择清楚显示在顶部胶囊；随机模式带「换一批」。
- 日期归档、日历与分页：首页按日归档，日期标题带当天篇数；顶部日期胶囊或日期标题打开月历，点选有圆点的日期会加载足够分页并滚动到那一天，之后上下滑连续穿过相邻日期。每页 20 篇，滑近底部自动加载，也可手动「再看 20 篇」；全部加载后显示「已按日期归档 N 篇」。
- 瀑布流：设置 →「首页瀑布流」可选 1 / 2 / 3 列，三套卡片排版规则，选择持久化。
- 收藏一键点亮；删除进入 8 秒宽限 Snackbar，点「撤销」原样找回（含照片与排版）。

### 液态玻璃，而不是半透明白卡片
- 悬浮胶囊、圆形图标按钮、主按钮、输入搜索条全部由 **GlassUI 的 `glassEffect`** 绘制：真实 backdrop 采样、GPU 模糊、1.5× 鲜活度、SDF 边缘折射、按压缩放。
- 底部菜单（更多、标题编辑、删除 / 清空 / 退出确认、许可）使用 **GlassUI 的 `glassPanel`**：`GlassMaterial(blur = 11dp, SrcOver 纸色层)` + `GlassShape(smoothing = 0.7)`，采样背后页面，而不是叠一层假透明 PNG；顶部「选择」菜单是触发胶囊展开的一列独立玻璃胶囊。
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
- 导出：系统文件选择器（SAF）保存为 `.marble.zip`（内部格式仍是 `shouji-backup` v1，旧的 `.shouji.zip` 可正常导入），内含 `backup.json` + `images/<id>.jpg`；实测 4 篇、5 张照片约 672 KB。**不需要存储权限。**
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
- **构建**：Gradle 9.9.4，Android Gradle Plugin 9.5.3，JDK 21，build-tools 37.0.0，NDK **29.0.14206865**，CMake **3.22.1**；本地推理用源码内嵌的 llama.cpp `b11938` + libmtmd（MIT）通过 JNI 链接为 `libshouji_llama.so`（arm64-v8a + x86_64）。
- **状态**：`ShoujiViewModel` + 不可变 `UiState`，Compose Navigation 状态机（Home / Composer / Preview / Detail / Search / Settings），`StateFlow` 驱动。
- **持久化**：kotlinx.serialization JSON + 原子文件写；偏好设置用 SharedPreferences；无数据库、无账号、无分析 SDK、无广告 SDK。
- **液态玻璃**：[`glassui-maven/`](glassui-maven/) 是自包含的本地 Maven 仓，包含 `miuix-glass`、`miuix-blur`、`miuix-material`、`miuix-ui` 的 `0.9.5-07186eb-SNAPSHOT` Android 工件（由 Genlue/GlassUI 的 `android-overlay` 发布而来，详见 [THIRD_PARTY_NOTICES](THIRD_PARTY_NOTICES.md)）。
- **测试**：`kotlin.test` + JUnit4，44 个纯 JVM 单测覆盖标题/情绪/取色/版式/文本归整、首页分页与按月归档、更新发布解析与版本比较、城市名解析与旧坐标标签识别、标题助手的提示词 / 关键词 / 请求体 / 模型列表 / 余额 / 对话与错误解析；手工测试记录见 [测试报告](docs/TEST_REPORT.md)。

```
app/src/main/kotlin/com/shouji/notes/
├─ MainActivity.kt / ShoujiApp.kt        # 入口、主题宿主与页面切换
├─ ShoujiViewModel.kt                    # 所有状态与意图：编辑、草稿、发布、撤销、备份、定位
├─ core/Models.kt                        # Note / NoteImage / Insight / 布局与色板
├─ core/NoteIntelligence.kt              # 端侧「智能」：标题、情绪、取色、版式
├─ core/Updates.kt                       # 更新发布解析与版本比较（纯 JVM）
├─ core/NoteFeed.kt                       # 首页分页 + 按月归档的纯逻辑
├─ core/TitleAssist.kt                   # 标题助手纯 JVM 逻辑：模式、提示词、URL、请求体与解析
├─ data/NoteRepository.kt                # 原子 JSON 存储 + 主题偏好
├─ data/ImageProcessor.kt                # 解码/旋转/缩放/JPEG、缩略图、亮度/饱和度/色温/焦点/调色板
├─ data/BackupManager.kt                 # .marble.zip 导出与校验型合并导入（兼容旧 .shouji.zip）
├─ data/UpdateManager.kt                 # GitHub Release 检查、APK 下载校验与安装
├─ data/LocationResolver.kt              # 定位 + 多源地名解析（城市名，可缓存）
├─ data/TitleAssistant.kt                # 云端 / 本地模型 / 内置启发式的选择与回退
├─ data/CloudTitleClient.kt              # OpenAI 兼容 /models、/user/balance、/chat/completions
├─ data/LocalModelManager.kt             # VisionPsy2 GGUF 下载（续传 / 校验 / 删除）
├─ data/LocalTitleEngine.kt              # 本地模型 JNI 封装、图片缩放与调用
├─ data/TitleImageCodec.kt               # RGB / JPEG 编码与缩放
├─ data/TitleAssistStore.kt / SecretVault.kt  # 标题助手偏好、Keystore 加密的 API Key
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
app/src/test/kotlin/…/TitleAssistTest.kt       # 10 个标题助手单测
app/src/main/cpp/
├─ CMakeLists.txt / llama_jni.cpp        # llama.cpp + libmtmd 的 JNI 桥（只编 llama/mtmd）
└─ llama.cpp/                            # ggml-org/llama.cpp b11938（MIT，源码内嵌）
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

上述启发式全部在进程内完成，无模型文件下载、无网络调用、无内容上传；换一台设备、同一输入得到同样结果。标题助手是可选的：只有下载本地模型或在设置里配置外部 API 后，拟题才会用到模型（见开头「标题助手轮」）。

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

环境：**JDK 21**、Android SDK Platform **API 37.2**（Android 17）、Build‑Tools **37.0.0**、**NDK 29.0.14206865**、**CMake 3.22.1**，Gradle 通过仓库自带 wrapper 获取（9.9.4）。首次构建需要能访问 Google Maven / Maven Central 拉取 AndroidX、Compose、Kotlin 依赖；GlassUI 依赖已随仓库放在 `glassui-maven/`，不需要单独发布或联网拉取。llama.cpp b11938 源码已内嵌在 `app/src/main/cpp/llama.cpp/`（已裁剪到构建 `llama`/`mtmd` 所需文件，约 37 MB），无需另外下载。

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
- 首次构建会为 arm64-v8a 与 x86_64 编译 llama.cpp / libmtmd 原生库（几分钟，需数 GB 磁盘；中间目录 `app/.cxx/` 已被忽略）。NDK 与 CMake 可用 `sdkmanager "ndk;29.0.14206865" "cmake;3.22.1"` 安装。项目 `CMakeLists.txt` 关闭了 llama 目标的 unity build，因此工程路径含中文（例如本仓库目录「手记」）也能在 Windows 上编译。
- 若在带中文的工程路径下 `./gradlew` 启动失败（本机 MSYS Bash 遇到的 wrapper 路径问题），可以直接用 JDK 运行 wrapper：
  ```bash
  "$JAVA_HOME/bin/java.exe" -cp gradle/wrapper/gradle-wrapper.jar \
      org.gradle.wrapper.GradleWrapperMain :app:assembleRelease --console=plain
  ```
  `gradle.properties` 中的 `android.overridePathCheck=true` 就是为此类路径准备的；正常路径下保留也无害。
- release 使用 Android 证书签名：本地回退到本机 debug key；GitHub Actions 通过 Secrets 注入与 v1.0.0 相同的 keystore，保证覆盖升级兼容。上架请更换为自己的发布签名。
- `local.properties` 是本机路径，不随源码包分发；请按上面的方式新建。

### 自动发布（GitHub Actions）

- 推送形如 `v1.3.1` 的 tag 会触发 [`.github/workflows/release.yml`](.github/workflows/release.yml)：JDK 21 + SDK Platform 37.2 + build-tools 37.0.0 + NDK 29.0.14206865 + CMake 3.22.1 → 44 个单测 → `assembleRelease`（含 arm64-v8a / x86_64 原生库）→ `apksigner` 校验 → 上传 `marble-v<tag>.apk`、`SHA256SUMS.txt`、`marble-demo-backup.zip` 并创建 / 更新 GitHub Release（设为 latest）。
- 手动 `workflow_dispatch` 只构建并上传 Actions artifact，不创建 Release，方便先试跑；tag 与 `versionName` 不一致会直接失败。
- 签名 Secrets：`SHOUJI_KEYSTORE_B64`（与 v1.0.0 相同的 debug 证书 keystore，base64）、`SHOUJI_KEYSTORE_PASSWORD`、`SHOUJI_KEY_ALIAS`、`SHOUJI_KEY_PASSWORD`；缺失时回退到 runner 默认 debug key（仅适合试跑，不保证覆盖升级）。

---

## 验证摘要

- **单测**：`NoteIntelligenceTest` 17 + `NoteFeedTest` 7 + `UpdateLogicTest` 8 + `LocationNameTest` 7 + `TitleAssistTest` 10，共 49 / 49 通过（0 失败、0 跳过）。
- **2026-12-28 修复 / 调整轮（v1.3.1）**：桌面图标改为 72dp 可见视口、排序严格按创建时间、新增按日归档与日历跳转、顶部胶囊改为 随机 / 倒带 / 收藏 / 默认 并修好宽度与展开 / 收起 / 快速连点动画、设置新增 1 / 2 / 3 列瀑布流；debug 与 release 在 MuMu Android 15 上实测通过（详见上方 2026-12-28 说明与 [测试报告第 9 节](docs/TEST_REPORT.md)）。
- **v1.3.1 发布**：[GitHub Actions 运行 52225793815](https://github.com/Genlue/marble/actions/runs/52225793815) 成功（7m18s），资产与校验见上方 2026-12-28 说明；CI 产物 `marble-v1.3.1.apk` 18,499,077 字节、SHA-256 `56081d8ae2e8250e825018fb45a9ce16dfa0dcc86445c3b4b0a2f97178c7735c`，已在 MuMu 上覆盖安装验证，并同时放到 `dist/release-v1.3.1/` 与 `dist/marble-v1.3.1.apk`。
- **2026-12-27 v1.3.0 更名与图标**：应用名改为 Marble、启动页 / 首页 / 关于 / 分享 / 权限 / 版式署名的品牌文案同步；新图标从提供的 1254×1254 玻璃弹珠罐插画裁切 1004×1004 生成圆角、圆形、自适应、单色主题与应用内标识；GitHub 仓库迁移到 `Genlue/marble`，更新源 / CI 产物 / 示例备份 / 文档链接同步；备份默认名改为 `.marble.zip`（内部格式不变）。`testDebugUnitTest` 44 / 44、debug 与 release 构建成功；release 证书 SHA-256 仍为 `65f6ac70…2c94`。**按要求本轮没有再用 MuMu 复测改名与图标。**
- **v1.3.0 发布**：[GitHub Actions 运行 52136727353](https://github.com/Genlue/marble/actions/runs/52136727353) 成功（tag `v1.3.0` → commit `76537bf`；44 项单测 → `assembleRelease` → `apksigner` 校验 → [GitHub Release](https://github.com/Genlue/marble/releases/tag/v1.3.0)）。资产：`marble-v1.3.0.apk`（18,561,721 字节，SHA-256 `e003129aff3fcda86a78c22366c8d530d88b290017db1c2702af79114ada5dd1`）、`SHA256SUMS.txt`、`marble-demo-backup.zip`（646,166 字节，SHA-256 `3e6ced54…6d87`）。下载复核：`application-label='Marble'`、versionName 1.3.0 / versionCode 5、V2 证书 SHA-256 `65f6ac70…2c94`（与旧版一致，可覆盖升级）、native-code arm64-v8a + x86_64 且两套 `libshouji_llama.so` 均在包内。试跑 run 52135660291（8m1s）通过（首次试跑 run 52135510111 暴露 sdkmanager 斜杠包名装不了 NDK，已改为分号包名并用试跑验证）。按你的要求没有再用 MuMu 复测 v1.3.0。
- **2026-12-27 标题助手轮（随 v1.3.0 发布）**：标题助手测试时的 v1.2.0 构建为 debug 55.6 MB、release 17.3 MB；换上 Marble 新图标后的 v1.3.0 release 为 17.7 MB（R8 + 资源压缩；arm64-v8a 与 x86_64 原生库各约 7.0 / 7.5 MB），release 签名证书 SHA-256 与 v1.0.0 相同（`65f6ac70…2c94`）。MuMu Android 15（API 35，x86_64）实测：设置页一键下载 VisionPsy2-850M 的 q4_k_m-imat + mmproj q8（约 577 MB，大小与 SHA-256 通过）、暂停时保留 31.4 MB `.part` 并继续完成、删除后清空、重新下载；中文示例手记「下班路上的粉橘色晚霞」+ 晚霞照片 → 本地模型给出「粉橘色晚霞与木质栈道」，确认后才进入成稿预览；外部 API 指向本机 OpenAI 兼容 mock 时「获取模型」列出 3 个模型、余额显示 ¥88.80、请求带 `reasoning_effort=low` 与 1 张图片（body 约 59 KB）、标题面板显示「午后窗边的猫 / 来自：外部 API · mock-vision-one」；停掉 mock 后「换一题」回退本地模型并写明原因；新建手记不弹标题，点「一键成稿」才拟题。release 包可覆盖安装 v1.0.0，原有 4 篇手记 / 5 张照片保留；并在 release 包内重新下载模型后又跑通了一次中文图文本地拟题（验证 R8 后 JNI 类名保留）。**边界**：未使用真实 DeepSeek API Key（模型列表、余额、推理强度按官方文档实现，只用本机 mock 验证请求格式、界面与回退流程），未在 arm64 真机实测本地推理；本地模型约 577 MB，首次加载与推理需数秒到十几秒。
- **2026-12-27 后续调整轮**：MuMu Android 15（API 35）上以 debug 包实测：新建手记先弹标题面板、空标题保存与预览、点「智能」生成「下班路上的晚霞」、发布后预览 / 详情 / 首页不再出现标签与「手记会这样读」；首页「改文字」套用预设并保存生效；标题步骤结束后自动弹出定位权限，允许后自动定位到 大连市 · 长海县（无坐标兜底）；设置页自动 / 手动检查更新，真实命中 GitHub API 限流时界面显示「检查得太频繁了，请过一会儿再试」；用低版本调试包实测「发现新版本 v1.0.1 → 下载 2.7 MB → SHA-256 / 安装包解析 → 提示测试版不能覆盖正式版」。release（R8 + 资源压缩，约 2.9 MB）构建成功。
- **v1.1.0 发布**：[GitHub Actions 运行 52096892808](https://github.com/Genlue/marble/actions/runs/52096892808) 成功（34 项单测 → assembleRelease → apksigner 校验 → GitHub Release）。[Release v1.1.0](https://github.com/Genlue/marble/releases/tag/v1.1.0) 资产：`shouji-v1.1.0.apk`（2,901,528 字节，versionName 1.1.0 / versionCode 3）、`SHA256SUMS.txt`、`shouji-demo-backup.zip`。APK 实际 SHA-256 与校验文件一致（`2588d606…3210cb`），签名证书 SHA-256 为 `65f6ac…2c94`，与 v1.0.0 / v1.0.1 相同；在 MuMu Android 15 上从已装 v1.0.1 直接覆盖安装成功，原有 4 篇手记 / 5 张照片 / 193 字全部保留，设置页显示 v1.1.0。
- **2026-12-27 修复轮**：MuMu Android 15 上对 release 构建验证了新标题（「清晨的雾气」「好热的天气」）、改标题面板随 IME 上移（成稿预览与详情页）、手动标题保存 / 用回智能标题、搜索列表与 Snackbar 避让、退出确认前自动收键盘、筛选胶囊弹性展开，以及 53 篇测试数据的分页加载与按月归档；证据见 [修复回归截图](docs/screenshots/fix-20261227/README.md) 与测试报告第 7 节。v1.0.1 由 tag `v1.0.1` 触发 GitHub Actions 自动构建、签名校验并发布。
- **构建**：debug、release（R8 + 资源压缩，约 2.8 MB）均成功；release 包在模拟器上冷启动并完成首页、导入、定位、编辑、预览、导出等验证。v1.0.1 的正式发布包由 GitHub Actions 构建（单测 → assembleRelease → apksigner → GitHub Release），证书 SHA-256 与 v1.0.0 相同（`65f6ac…2c94`），可直接覆盖安装。
- **自动发布**：[`.github/workflows/release.yml`](.github/workflows/release.yml) 在 `v*` tag 上自动发布，`workflow_dispatch` 可先试跑构建并下载 Actions artifact；v1.0.1 与 v1.1.0 均走该工作流。
- **Android 17.2 / API 37 复核**：官方 Android 17.2 Google APIs x86_64 镜像 + Android Emulator 37.4.5（WHPX）；release 冷启动、玻璃/顶纱、4 篇示例导入、定位权限弹窗、重启持久化均通过。MuMu 6.8.23.0 官方最高 Android 15，无法建立 Android 17 实例；已通过 CLI 与官网核实并记录在测试报告。
- **定位**：权限弹窗 → 允许 → 得到 `大连市 · 长海县`（最终版 `localityLanguage=zh-Hans`）；系统代理设为 `127.0.0.1:9` 后仍成功，证明 `Proxy.NO_PROXY` 生效。
- **备份**：导出 4 篇/5 图 → 归档 672 KB，解包含 4 篇完整手记；重复导入跳过 4 篇；清空（notes.json 为空、images 目录清空）后从备份恢复，冷启动后仍在。
- **玻璃**：底部面板文字在最终版中恢复为全对比度；关闭了 GlassUI 在 MuMu 上会产生纯白锯齿边的加色 bloom stroke，改用干净的抗锯齿细边；所有截图见上。
- **图标**：v1.0.x 时按反馈把旧图标（记事本 + 笔）自适应内容缩小并调整位置；**v1.3.0 起整套图标更换为玻璃弹珠罐插画**，由 `tools/make_icons.py` 重新生成（见开头 v1.3.0 说明与 `design/icon-preview.png`）。

未实测或仍有边界的部分请直接看 [测试报告](docs/TEST_REPORT.md) 的「未覆盖与已知边界」一节，以及本次调整新增的边界：没有真实 DeepSeek API Key（云端仅 mock 验证）、没有 arm64 真机本地推理实测、hf-mirror 回退未单独实测、改名 / 图标 / 仓库迁移没有再用 MuMu 复测；另外包括拒绝定位权限后的手动重试、弱网下多个地名服务的逐级回退、应用内更新在签名一致的正式版之间真正完成覆盖安装、超大备份与损坏归档的边界样例、平板与横屏。

---

## 文档与许可

- [设计说明](docs/DESIGN.md)：玻璃、金字塔纱幕、阴影、面板、图标与排版的设计取舍；四条关键修改的落地方式。
- [测试报告](docs/TEST_REPORT.md)：环境、步骤、证据与未覆盖项。
- [截图索引](docs/screenshots/README.md)。
- [THIRD_PARTY_NOTICES](THIRD_PARTY_NOTICES.md) / [NOTICE](NOTICE)：GlassUI、Miuix、AndroidX、Compose、Kotlin、llama.cpp（MIT）、VisionPsy2-850M-GGUF（Apache-2.0）、BigDataCloud 与示例照片的归属。
- 本项目源码以 [Apache‑2.0](LICENSE) 发布；第三方组件保留各自许可。示例照片仅用于演示，来自 Unsplash，按 [Unsplash License](https://unsplash.com/license) 使用；应用本身不内置这些照片。

<p align="center"><sub>随手记一下。</sub></p>
