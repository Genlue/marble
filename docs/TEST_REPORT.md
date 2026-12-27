# 测试报告 · Marble（原「手记」）v1.0.0 → v1.3.0

> 测试日期：2026‑12‑27（Asia/Shanghai）  
> 结论：**通过**。上一轮发布验证 13 / 13 单元测试通过（修复轮已更新为 20 / 20，见第 7 节），debug 与 release 均构建成功。release 包在 MuMu Android 15（API 35）上完成冷启动、首页、搜索/筛选、详情、编辑、发布、草稿、删除撤销、主题、定位、备份导出/导入/清空恢复等全套验证；并追加在官方 **Android 17.2（API 37.2）Google APIs x86_64 系统镜像 + Android Emulator 37.4.5** 上复核冷启动、玻璃/顶纱、导入、权限弹窗与重启持久化。  
> 重要边界：**MuMu 6.8.23.0 没有 Android 17 环境**（本机两实例均为 Android 15.0；CLI 升级到 17 返回不支持；官网当前最高 Android 15）。Android 17 运行验证改用 Google 官方 Android 17.2 模拟器；未覆盖项见文末，包括 Android 17 真机、API 37 模拟器 GNSS 地名解析等。
>
> **2026-12-27 修复轮（见文末第 7 节）**：20 / 20 单测通过；标题提炼、输入法避让、首页筛选胶囊与分页归档修复在 MuMu Android 15 回归通过；该修复已随 v1.0.1 发布（GitHub Actions 自动构建 / 签名 / 发布）。本地回归构建为 `dist/手记-v1.0.0-fix-20261227.apk`（SHA‑256 `18cd37e7…4396b`，未上传 Release）。第 1–6 节保留上一轮发布验证记录。
>
> **2026-12-27 标题助手轮（见文末第 8 节）**：44 / 44 单测通过；标题助手（本地 VisionPsy2-850M / 外部 API）、取标题时机调整与 MuMu 选图修复在 MuMu Android 15 实测通过。该轮改动最终随 **v1.3.0（versionCode 5：更名 Marble、新图标、仓库迁移）** 一起发布；按用户要求，改名 / 图标 / 仓库迁移没有再用 MuMu 复测（静态与构建检查见 8.5）。

## 1. 环境与产物

| 项 | 值 |
| --- | --- |
| 主机构建 | Windows；Git Bash；JDK 21（Adoptium）；`gradle-wrapper` 直接调用 |
| 构建链 | Gradle 9.9.4 · Android Gradle Plugin 9.5.3 · Kotlin 2.5.0 · Compose UI 1.13.0 · Material3 1.5.0 · kotlinx.serialization 1.13.0 |
| Android SDK | compileSdk **37.2** · build-tools **37.0.0** · targetSdk **37** · minSdk **33** |
| GlassUI 依赖 | `glassui-maven/` 中 `top.yukonga.miuix.kmp:*-android:0.9.5-07186eb-SNAPSHOT`（来自 Genlue/GlassUI `android-overlay`） |
| 运行设备 A（主测试） | MuMu 模拟器 6.8.23.0，**Android 15 (API 35)**，1080 × 1920，ADB `127.0.0.1:7555` |
| 运行设备 B（API 37 复核） | Android Emulator **37.4.5.0**（WHPX），官方 **Android 17.2 / API 37.2** Google APIs x86_64 r08 镜像，1080 × 1920 @420dpi，ADB `emulator-5554`；`ro.build.version.release=17`、`sdk=37`、`codename=REL` |
| 被测正式包 | `com.shouji.notes` v1.0.0（versionCode 1），release，R8 + shrinkResources，APK 2.67 MB |
| 被测调试包 | `com.shouji.notes.debug` v1.0.0-debug，42 MB，与正式包并存 |
| 正式包 SHA‑256 | `c0efabf53f00686ac019de9017f0d33d6b60641acc0fdf303010155f6aaba97c` |
| 签名 | APK Signature Scheme v2；Android Debug 证书（CN=Android Debug, O=Android, C=US） |
| 自动化辅助 | `tools/ui.py`：`adb shell uiautomator dump` 定位节点 + `adb shell input tap/swipe/keyevent`，支持 `SHJ_ADB` / `SHJ_SERIAL` 切换设备；ADBKeyboard 仅作为测试用输入法注入中文，**未打进应用** |

`aapt2 dump badging` 实测：`package name='com.shouji.notes' versionName='1.0.0' platformBuildVersionName='17' compileSdkVersion='37' targetSdkVersion='37'`，`application-label='手记'`，权限仅 `ACCESS_COARSE_LOCATION`、`ACCESS_FINE_LOCATION`、`INTERNET`（另有系统自动注入的 `…DYNAMIC_RECEIVER_NOT_EXPORTED_PERMISSION`，非应用申请）。

## 2. 自动化测试

### 2.1 单元测试
命令：`gradle-wrapper :app:testDebugUnitTest --console=plain`（JDK 21）  
结果：`tests=13, failures=0, errors=0, skipped=0`，耗时约 0.13 s（`app/build/test-results/testDebugUnitTest/TEST-com.shouji.notes.NoteIntelligenceTest.xml`）。

| # | 用例 | 断言要点 | 结果 |
| --- | --- | --- | --- |
| 1 | sunset note gets editorial title and healing mood | 晚霞正文 → 标题「下班路上的粉橘色晚霞」、治愈、晚霞橘、杂志感 | PASS |
| 2 | lazy weekend becomes a cozy two character mood | 「睡到自然醒…什么都不做」→ 标题「睡到自然醒的周末」、松弛、手账拼贴 | PASS |
| 3 | bakery note prefers the menu style two noun title | 海盐卷/冰美式 → 标题「海盐卷配冰美式」、温暖、明信片、标签烘焙/咖啡 | PASS |
| 4 | blank page defaults to warm daily paper | 空输入不崩溃，给出「日常」兜底 | PASS |
| 5 | quiet reflection stays gentle for tired writing | 加班到很晚 / 想家 → 感怀、留白札记、标题含影子/想家/街之一 | PASS |
| 6 | short very casual writing still receives a complete title | 「好累。」→ 感怀、留白札记、标题长度 4–16 | PASS |
| 7 | image only note is read from light and colour | 亮暖横图 → 雀跃、明信片、标题「被镜头留住的午后」、标签影像；暗冷图 → 感怀、杂志感、夜色、暮山蓝 | PASS |
| 8 | long text with one photo gives writing the center stage | 一图长文 → 留白札记，文字居中 | PASS |
| 9 | multiple warm photos become a scrapbook collage | 多张暖调高饱和照片 → 手账拼贴 | PASS |
| 10 | layout variants cycle in a predictable order | `layoutVariants` 覆盖四态且首项为当前版式；纯文字时排除明信片 | PASS |
| 11 | old note gets its title without repeating today | 正文以「今天」开头时，标题不复读「今天」而保留具体事件 | PASS |
| 12 | body normalization keeps paragraphs and trims trailing blank lines | 段落保留、尾部空行去除 | PASS |
| 13 | explicit hashtags are respected first | 显式 #标签 优先保留 | PASS |

> 单元测试覆盖纯逻辑（智能/版式/归一化）。图片解码、JSON 存储、SAF 备份、定位权限等依赖 Android 运行时，由下面的真机手工用例覆盖。未编写仪器化（androidTest）测试与 UI 自动化测试套件。

### 2.2 构建
- `:app:assembleDebug`、`:app:assembleRelease` 均 `BUILD SUCCESSFUL`（`reference/build_final5.log`）。
- Release 经 R8 minify 与资源压缩，无缺失类/资源导致的运行崩溃；冷启动后 `logcat` 无 `FATAL EXCEPTION`。
- release APK 多次覆盖安装（`adb install -r`）后原有手记、照片、收藏、位置与登录权限状态保留。
- 图标资源重新生成后再次构建并安装验证（应用内品牌图标正常显示，自适应图标资源随包）。

## 3. 手工验证矩阵

> 「release」指正式包；未标注的为最终 release 上的验证；过程材料见 `reference/screens/` 与 `docs/screenshots/`。结果为实际观察，不把未执行的项目写成通过。

### A. 首页、导航与筛选

| # | 检查项 | 结果 | 证据 / 备注 |
| --- | --- | --- | --- |
| A1 | release 首次启动（全新数据） | PASS | 空状态插画 +「第一张照片，会是什么颜色？」+ 写下第一篇 + 底部写手记；无崩溃（`reference/screens/68_release_first_launch.png`） |
| A2 | 导入示例后有 4 篇 / 5 张照片，首页及统计正确 | PASS | `已收录 4 篇`、`5 张照片 · 都在本机`、`4 篇`；`docs/screenshots/01_home.png` |
| A3 | 顶部胶囊为单行，品牌/筛选/搜索/设置不换行不遮挡 | PASS | `01_home.png`、`02_home_scrolled_pyramid_blur.png`；筛选名随状态变为「有图 / 收藏 / 文字」 |
| A4 | 滚动内容穿过滤镜：内容在胶囊与顶部纱幕下被模糊/折射 | PASS | 滚动截图 `02_home_scrolled_pyramid_blur.png`（胶囊内可见日落、黄昏胶片色被透镜折射）、`03_home_journal_postcard.png`（胶带与拍立得穿过顶部） |
| A5 | 卡片按版式渲染：杂志感 / 明信片 / 手账拼贴 / 留白札记 | PASS | 首页 `01/03`；详情 `10–13` |
| A6 | 点击卡片进入详情，返回保留浏览状态 | PASS | 多轮导航；返回后首页与筛选状态保留 |
| A7 | 筛选面板：点顶部筛选胶囊打开玻璃 Sheet；选「有图」→ 2 篇；「收藏」→ 2 篇（午后、拿铁）；「文字」→ 4 篇；重置「全部」→ 4 篇 | PASS | 有图为 debug 数据 3 篇中筛出 2 篇；收藏/文字/全部在 release 上验证；`04_filter_sheet_glass.png` |
| A8 | 草稿横幅只出现在「全部」；「最近编辑 · …」摘要显示正文 | PASS | `reference/screens/48_home_draft_banner.png`；切换筛选后横幅消失（debug） |
| A9 | 空筛选结果 / 0 篇空状态展示 | 未覆盖 | 未构造「筛选后为空」的专门截图；仅验证过无手记时的全空首页 |
| A10 | 编辑手记返回后回到首页而非详情 | PASS（现状记录） | 放弃修改后回到首页；数据保持原样；若希望回到详情页可后续优化 |

### B. 编辑、智能与发布

| # | 检查项 | 结果 | 证据 / 备注 |
| --- | --- | --- | --- |
| B1 | 从首页「写手记」进入，顶部单行胶囊（返回 / 随手记 / 存草稿）+ 标题区 | PASS | `22_composer_location_glass.png` |
| B2 | 文本框输入中文（ADBKeyboard 注入）、多行显示、字数上限 5000 | PASS | 多次中英文输入正常；`23_editor_live_insight.png` |
| B3 | 实时「手记会这样读」：标题、情绪、标签、配色、版式随输入更新 | PASS | 「雨停之后…热豆浆…回家」→ 标题「楼下的小路亮晶晶的」、温暖、#雨 #回家、留白札记·玫瑰茶（`23_editor_live_insight.png`）；「什么也不做…刚刚好」→ 松弛（`24` 历史截图/`reference/screens/24…`） |
| B4 | 晚霞标题修正：新算法生成「下班路上的粉橘色晚霞」而非旧「下班的晚霞」 | PASS | debug 新建晚霞 → 预览标题正确（`reference/screens/32_c_preview_fixedtitle.png`）；旧数据导入后标题仍保留旧值（无损） |
| B5 | 多选照片：一次选 3 张 → 封面标记、顺序、3/9 计数 | PASS | 选早餐、花、咖啡 → `3 / 9 · 第一张作封面`、已选照片 1–3（debug） |
| B6 | 照片调整顺序 / 移除单张 / 选满 9 张 / 超过 9 张 | 未覆盖 | 仅验证多选与 1 张、3 张；代码有移除与上限逻辑 |
| B7 | 无照片纯文字 → 留白札记；有标题、标签、定位 | PASS | debug 新建「什么也不做的午后」发布 → 详情；`docs/screenshots/10_detail_quote.png`（示例数据同版式） |
| B8 | 一键成稿 → 预览；可轮换版式（多种照片数量） | PASS | 3 图：杂志感 → 明信片（叠片 +2）→ 手账拼贴（+1）三次预览（`reference/screens/54–56`）；纯文字 → 留白札记（`24_preview_quote.png`） |
| B9 | 发布「收进手记」→ 详情页；首页/统计/月分组更新 | PASS | debug 多次发布；release 导入示例 4 篇；`手记已更新`/`已收录` 文案 |
| B10 | 存草稿 → 首页草稿横幅；点击继续写，正文恢复 | PASS | `reference/screens/48_home_draft_banner.png`、`49_resume_draft.png`；重启后草稿仍在（debug `notes.json`） |
| B11 | 退出编辑有未保存内容 → 玻璃确认面板；「不保存」丢弃 | PASS | `reference/screens/63_exit_prompt_glass.png`（新笔记：存为草稿 / 继续写 / 不保存）；release 上执行「不保存」，统计保持 4 篇 |
| B12 | 编辑已发布手记：预填正文、照片、定位；顶部「编辑手记」 | PASS | debug 打开晚霞：文本「下班路上…」、已选照片 1、位置「大連市 · 长海县」均回填 |
| B13 | 编辑修改 → 预览「保存修改」→ 详情显示修改、Snackbar「手记已更新」，不新增重复笔记 | PASS | 追加「 记一笔。」保存；`notes.json` 仍 4 条（3 发布 + 1 草稿），原正文更新、标题/位置保留；`reference/screens/debug_edit_saved_detail.png` |
| B14 | 放弃对已发布手记的修改 → 原手记不变 | PASS | 清除定位后返回 → 提示「放弃本次修改？」→ 放弃修改；首页仍 3 篇 2 图；`notes.json` 位置未变（仅在编辑态清除，未落盘） |
| B15 | 手动改标题 Sheet：输入框、字数计数、智能标题说明、按钮；保存新标题 / 用回智能标题 | 部分覆盖 | 面板打开、可读、键盘弹起正常（`reference/screens/58_title_edit_glass.png`）；未实际提交自定义标题/一键恢复 |
| B16 | 编辑已发布手记时点击「一键成稿」后取消/返回是否保留修改 | 未覆盖 | 未专门走此分支；代码与预览返回路径共用 |
| B17 | 分享为文字 → 系统分享面板发送 | 未覆盖 | 更多面板中的入口可见；未在系统分享面板实际发送 |

### C. 详情、收藏、版式轮换与撤销

| # | 检查项 | 结果 | 证据 / 备注 |
| --- | --- | --- | --- |
| C1 | 四种版式详情页：杂志感、明信片、手账拼贴、留白札记 | PASS | release 示例：`13_detail_magazine.png`、`11_detail_postcard.png`、`12_detail_journal.png`、`10_detail_quote.png` |
| C2 | 详情显示定位行「此刻定位 + 地名」、标签、相对时间、日期 | PASS | `10_detail_quote.png`、`13_detail_magazine.png`（大连市 · 长海县）、`reference/screens/34_detail_full_scrolled.png` |
| C3 | 收藏点亮/取消并持久化 | PASS（debug 交互） | debug 点击收藏，实心心形；示例备份中 2 篇 isFavorite=true；收藏筛选得 2 篇。未单独对 release 做「点击切换后重启」验证 |
| C4 | 更多面板（GlassUI 玻璃）：改标题、换版式、分享、导入导出、删除；文字可读 | PASS | `14_detail_more_sheet_glass.png`（最终版加深了副标题墨色）；三个底部面板均清晰 |
| C5 | 已保存手记换版式：更多 → 换一种版式，连续四次回到原版式 | PASS | debug 晚霞手记：杂志感 → 明信片 → 手账拼贴 → 留白札记 → 杂志感，顶部胶囊与画面同步变化 |
| C6 | 删除确认玻璃面板 → 删除 → 首页 Snackbar「已删除这篇手记」 | PASS | debug 删除 2 篇过程；Snackbar 文案与「撤销」按钮可见 |
| C7 | 删除后立即点「撤销」→ 手记恢复（含照片、位置、版式），Snackbar「已恢复手记」 | PASS | 单次连续操作脚本验证：删除「什么也不做的午后」→ Snackbar 8s 内点撤销 → `已收录 3 篇` + `已恢复手记`；`reference/screens/64_after_undo_verified.png` |
| C8 | 撤销窗口结束后不再能恢复（待删除态清理） | 未覆盖 | 只验证了窗口内恢复 |
| C9 | 大图查看：点击照片打开，黑底 Fit，返回关闭 | PASS | `docs/screenshots/26_image_viewer.png`（占位渐变泄漏已修：背景改为透明黑底） |
| C10 | 大图双指缩放、拖动、双击复位、多图滑动切换 | 未覆盖 | 仅验证单图打开/关闭；手势代码存在但未在模拟器实际多指验证 |
| C11 | 没有照片的手记点击照片区域不异常 | PASS | 纯文字卡片/详情不显示照片入口，无崩溃 |
| C12 | 旧手记（早期标题「下班的晚霞」）补齐定位/标题的迁移 | PASS（设计） | 旧数据导入后标题保留；定位只在新编辑时产生；无自动改写历史正文/标题 |

### D. 搜索

| # | 检查项 | 结果 | 证据 / 备注 |
| --- | --- | --- | --- |
| D1 | 点搜索胶囊进入搜索页，自动聚焦弹键盘 | PASS | `15_search_results.png` |
| D2 | 输入「晚霞」→「找到 2 篇」+ 命中卡片、关键词片段、标签、定位 | PASS | `15_search_results.png`；release 示例中匹配「下班路上的粉橘色晚霞」等 |
| D3 | 清空搜索按钮 / 取消返回首页 | PASS | 清空后回到空搜索态；取消/返回后首页恢复 |
| D4 | 标签或地名关键词搜索 | 未覆盖 | 搜索匹配标题/正文/标签/地名（代码），本次只输入了正文词「晚霞」 |
| D5 | 空结果提示与无结果插画 | 未覆盖 | 未输入不存在词专门截图；空结果文案已实现 |
| D6 | 中文输入组合、粘贴、英文/数字 | 部分覆盖 | ADBKeyboard 注入了中文与标点；未测英文键盘/粘贴/IMM 候选栏 |

### E. 备份、清空与恢复

| # | 检查项 | 结果 | 证据 / 备注 |
| --- | --- | --- | --- |
| E1 | debug 导出 3 篇 2 图 → SAF 保存到 Download；Snackbar「已导出 3 篇手记 · 195 KB」 | PASS | 文件 `手记-备份-20261227-1335.shouji.zip`；拉回为 `samples/real-export-20261227.shouji.zip`；`reference/screens/38_export_done.png` |
| E2 | release 导出 4 篇 5 图 → SAF 保存到 Download；文件 672 KB；Snackbar 与统计 | PASS | `/sdcard/Download/手记-备份-20261227-1416.shouji.zip`；拉回为 `samples/release-export-4notes.shouji.zip`；解包 6 个条目（1 JSON + 5 JPG） |
| E3 | 导出归档结构、UTF‑8 中文标题、4 种版式、收藏与定位字段 | PASS | Python `zipfile/json` 校验：4 notes，标题/版式/图片数/收藏/位置均正确；`backup.json` format=shouji-backup v1 |
| E4 | 重复导入同一备份 → 不新增，跳过 3 篇（debug） | PASS | Snackbar「没有新的手记可导入，跳过 3 篇重复手记」（`reference/screens/40_import_duplicate_result.png`） |
| E5 | 清空全部：二次确认 → notes.json 为空、images 目录为空；相关 Snackbar | PASS | debug `files/notes.json` 长度 23，`notes:[]`；`files/images` 空目录；确认面板截图 `docs/screenshots/20_confirm_sheet_glass.png` |
| E6 | 清空后导入刚导出的备份 → 3 篇 2 图恢复；强制停止重启后仍在 | PASS | `reference/notes_after_restore.json` 3 条；`45_after_restore_restart.png`；冷启动后首页 3 篇 |
| E7 | release 全新安装导入示例备份 → 4 篇 5 图；重启后仍在；导入响应快 | PASS | `samples/shouji-demo-backup.zip` 导入 release，首页 `已收录 4 篇`；多次 `am force-stop` 重开仍在 |
| E8 | release 重复导入示例备份 → 全部跳过（不覆盖已有/不新增） | 未在 release 重跑 | debug 已验重复跳过；release 仅导入一次；同一 `BackupManager` 代码路径 |
| E9 | 导入校验失败无损：损坏 ZIP / 缺 backup.json / 缺图 / 路径穿越 / 超限 | 未覆盖 | 代码包含这些校验与错误文案；未在设备上构造坏样例逐项验证 |
| E10 | 导入备份时照片重新解码/压缩、元数据重算；原图尺寸到 2048 上限 | PASS（间接） | 示例备份图片以原始 1200px 作为输入，导入后缩略图/大图写入 `files/images/`，版式正常；`ImageProcessor` 单图解码/缩放被多轮导入触发 |
| E11 | SAF 不需要存储权限；拒绝/取消文件选择不修改数据 | 部分覆盖 | 导出/导入均通过系统 DocumentsUI；未单独测试取消选择器；manifest 无存储权限 |
| E12 | 空状态/无照片手记导出导入 | PASS | 纯文字手记（0 图）随 4 篇备份正常导出导入 |

### F. 定位与隐私

| # | 检查项 | 结果 | 证据 / 备注 |
| --- | --- | --- | --- |
| F1 | 首次点「获取定位」弹出系统运行时权限（精确 / 大致，仅使用期间 / 不允许） | PASS | `21_location_permission.png`（release） |
| F2 | 允许后 10s 内得到新定位并显示地名 | PASS | release 最终版：`大连市 · 长海县`（`22_composer_location_glass.png`）；debug 首轮也成功 |
| F3 | 地名使用简体中文（`zh-Hans` 修正「大連市」繁体） | PASS | release final：`大连市 · 长海县`；接口直连验证 `zh-Hans` 返回辽宁省/大连市/长海县 |
| F4 | 系统代理不可用时仍能地名解析（忽略系统代理） | PASS | 设 `settings put global http_proxy 127.0.0.1:9` → 点更新定位 → 仍得 `大連市 · 长海县`（debug 版，当时 `zh` 参数）；随后 `settings delete global http_proxy` 恢复 null（`reference/screens/66_proxy_set_locating.png`、`67_proxy_bypass_location.png`）。实现使用 `Proxy.NO_PROXY`；最终版保持同一代码并已重新定位成功 |
| F5 | 位置随 Composer 会话保存；保存后首页卡片、详情、搜索显示定位行 | PASS | debug 保存后首页/详情/搜索可见；示例数据 4 篇均有「大连市 · 长海县」`此刻定位` 行 |
| F6 | 编辑旧手记时定位回填；清除定位后不保存不影响原值 | PASS | debug 已保存晚霞：编辑页显示「大連市 · 长海县」；点「移除定位」→ 变回「让手记知道，这一刻在哪里」+「获取定位」；退出选择「放弃修改」后未落盘 |
| F7 | 编辑页「更新」按钮可重新定位 | PASS（debug） | 代理测试中即为对已有位置点「更新」，成功覆盖；最终版未重复点更新（首次定位成功） |
| F8 | 更新定位后若正在解析时退出编辑页，结果不写入其他手记 | 未覆盖（代码已处理） | `noteId` 会话校验；未用慢网/断网专门验证竞态 |
| F9 | 拒绝定位权限后的提示与再次请求 | 未覆盖 | 只走了「允许」分支；拒绝文案与 `hasPermission` 分支在代码中，未实机点「不允许」 |
| F10 | 系统定位开关关闭时提示；无信号时提示或坐标回退 | 未覆盖 | 未强制关定位/断网；API 返回失败时 `coordinateLabel` 回退存在但未在线下触发 |
| F11 | 内容与照片不随定位请求上传；仅经纬度、无账号 | PASS（代码审查 + 权限范围） | 请求只见 `latitude/longitude/localityLanguage`、UA；无分析 SDK；网络权限仅该处使用 |
| F12 | 系统云备份/换机迁移关闭 | 代码核验 | `allowBackup=false`，`dataExtractionRules` 与 `backup_rules` 全部 `exclude`；未通过 `bmgr`/云备份实测 |
| F13 | 网络在界面上的告知 | PASS | 设置页「端侧智能，不上传任何内容」与「液态玻璃」说明已更新；截图 `17_settings_about.png` |

### G. 设置、主题、图标与稳定性

| # | 检查项 | 结果 | 证据 / 备注 |
| --- | --- | --- | --- |
| G1 | 设置顶部：外观三选一，数据统计（4/5/0/字数）、导出/导入入口 | PASS | `16_settings.png`；统计数字与导入数据一致 |
| G2 | 深色模式切换 | PASS | 点「深色」立即切换；`18_settings_dark.png`、`19_home_dark.png`；深色选中块用深墨字，对比度好 |
| G3 | 浅色模式切回；默认「跟随系统」 | PASS（浅色） | 点「浅色」切回浅色并继续截图；跟随系统为首次默认，未在系统深色切换时专门验 |
| G4 | 主题选择持久化（杀进程重启） | 未单独验证 | 写入 `SharedPreferences("shouji_settings")`；测试中多次重启后保持浅色，但因系统也是浅色，未隔离证明 |
| G5 | 设置底部「开源组件与许可」/ 关于文案更新 | 部分覆盖 | 关于文案最终截图 `17_settings_about.png`；许可 Sheet 内容未打开逐条验 |
| G6 | 清空入口与二次确认面板（含数量、不可恢复、建议备份） | PASS | `20_confirm_sheet_glass.png`（4 篇/5 图）；点「再想想」关闭不执行 |
| G7 | 删除/清空/退出等危险操作字色可读，按钮有对比度 | PASS | 深红「清空全部」白字、退出面板「不保存」等；`20_confirm_sheet_glass.png`、`63_exit_prompt_glass.png` |
| G8 | 液态玻璃「写手记」主按钮边缘：修复前纯白毛刺 → 修复后平滑细边 | PASS | 像素检查：修复前上缘 `rgb(255,255,255)`＋`rgb(255,245,216)`；修复后为抗锯齿过渡；截图 `62_crop_cta.png`、`docs/screenshots/01_home.png` |
| G9 | 底部面板文字对比度修复（不自创玻璃） | PASS | 筛选/更多/清空/标题编辑面板在最终版均可读；`04/14/20` 截图；`14` 副标题墨色加深 |
| G10 | 顶部胶囊/按钮在亮色、深色、照片、纯纸四种背景 | PASS | 首页、滚动、深色首页、详情/搜索；`01/02/19/15` 等 |
| G11 | 应用图标：用户提供素材 → 圆角 / 自适应 / 单色；按反馈缩小并向右下移动；单色重绘 | PASS（预览） | `design/icon-preview.png`、`design/icon-512.png`、`tools/make_icons.py`；自适应前景 39→34.5dp、右下 2.2dp；圆角裁切缩小约 8% 并右移；单色线稿；已随最终 APK 构建；未在真实桌面启动器抽屉中截图核对蒙版效果 |
| G12 | 应用内品牌图标（圆角主图）在顶部胶囊中显示正常 | PASS | `01_home.png`、`home_final_icon_crop.png` |
| G13 | 草稿/发布/编辑/导入期间无 ANR 或闪退 | PASS | 上述流程执行后检查 `logcat -d -t … | grep FATAL EXCEPTION` 无输出；文件读写均在 IO 线程或快速原子写 |
| G14 | 大图尺寸/长文/多图性能 | 部分覆盖 | 1200px 示例与 2048 上限逻辑；未用 9 张 2048px 原图或 5000 字满负载压测 |
| G15 | 返回键 / 手势返回与面板层级 | PASS | `BackHandler` 优先关 Sheet（键盘打开时先收键盘）；面板关闭后再退页；多轮测试未见错层 |
| G16 | 低电量/深色/字体放大/横屏/平板 | 未覆盖 | 仅 1080×1920 竖屏、默认字体缩放与浅/深色 |

## Android 17.2 / API 37 复核

### 为什么不在 MuMu 上跑 Android 17

| 核实项 | 实际结果 |
| --- | --- |
| `MuMuManager.exe info -v all` | 实例 0 与实例 1 的 `android_version` 均为 `"15.0"`；本机无其他实例 |
| `MuMuManager.exe create -h` | `--version` 仅 `auto, 12, or 15` |
| `MuMuManager.exe upgrade --vmindex 0 --android_version 17` | `{"errcode": 60018, "errmsg": "unsupported upgrade target Android version: 17"}`（选实例 0，不触碰正在运行的实例 1；`upgrade --status` 为 `idle`） |
| MuMu 官网 <https://mumu.163.com/>（2026‑12‑27 抓取） | 页面标题「MuMu模拟器官网_安卓15模拟器_网易手游模拟器」；正文「首发安卓15」「支持无限多开，安卓 15/12 同步运行」 |
| MuMu 版本 | 6.8.23.0（`MuMuManager.exe version`），当前已是最新安装版本 |

结论：**该版本的 MuMu 不提供 Android 17 引擎**，无法在其上构造 Android 17 环境。为尽量完成「Android 17 运行验证」，改用 Google 官方可用的 Android 17.2 镜像复核同一份 release APK；MuMu 仍作为 Android 15 全套手工测试环境。

### 复核环境与步骤

1. 从 Google SDK 官方仓库索引（`https://dl.google.com/android/repository/sys-img/google_apis/sys-img2-3.xml`）确认 `system-images;android-37.2;google_apis;x86_64` 可用（r08）。
2. 安装 Android cmdline-tools（`commandlinetools-win-17093898_latest.zip`）、Android Emulator 37.4.5（`emulator-windows_x64-17302827.zip`）、上述系统镜像（`x86_64-37.2_r08.zip`）；系统镜像解压至 `$ANDROID_SDK/system-images/android-37.2/google_apis/x86_64/`。
3. 创建 1080 × 1920 / 420dpi AVD（Nexus 5X 规格，4 核 / 4GB / 6GB data）；以 `-no-window -gpu swiftshader_indirect` 启动，日志确认 `WHPX on Windows 10.0.26300 detected`、`Windows Hypervisor Platform accelerator is operational`；约 40 秒内 `sys.boot_completed=1`。
4. 安装**未重新编译的同一份** `dist/手记-v1.0.0.apk`（`com.shouji.notes`，SHA‑256 `c0efabf5…a97c`）。ADBKeyboard 仅用于尝试中文输入，未放入 APK。

### 复核结果

| # | 检查项 | 结果 | 证据 / 备注 |
| --- | --- | --- | --- |
| A17‑1 | 系统确为 Android 17 / API 37 | PASS | `getprop ro.build.version.release=17`、`sdk=37`、`codename=REL`、`abi=x86_64`；`wm size` 1080×1920，density 420 |
| A17‑2 | release 安装与首次冷启动（空数据） | PASS | 安装成功；空态首页完整渲染：单行玻璃胶囊、顶纱、空态插画、主按钮；边到边正常，无 FATAL EXCEPTION；`android17/01_home_empty.png` |
| A17‑3 | 设置页渲染与统计 0/0/0/0 | PASS | 外观三态、导入/导出、关于入口正常；`android17/02_settings.png` |
| A17‑4 | Android 17 系统文件选择器导入示例备份 | PASS | DocumentsUI（英文）Recent 中选中 `shouji-demo-backup.zip` → 设置统计变为 **4 篇手记 / 5 张照片 / 0 草稿 / 167 个字**；`android17/03_imported_settings.png` |
| A17‑5 | 导入后首页 | PASS | 4 篇 / 5 图；晚霞杂志感卡片、顶部胶囊、统计与分组正确；`android17/04_home_demo.png` |
| A17‑6 | 滚动时的金字塔模糊与玻璃透镜 | PASS | 照片与卡片穿过顶部纱幕与胶囊；胶囊内可见被折射的黄昏色；无纯白毛刺边；`android17/05_home_scrolled.png` |
| A17‑7 | 详情页（杂志感） | PASS | 标题、正文、定位行「大连市 · 长海县」、标签、编辑/分享按钮；`android17/06_detail_magazine.png` |
| A17‑8 | 更多操作玻璃面板 | PASS | `glassPanel` 底板、透光模糊、主副标题可读、删除入口；`android17/07_more_sheet.png` |
| A17‑9 | 筛选玻璃面板 | PASS | 四态列表、选中态、透光背景、副标题可读；`android17/08_filter_sheet.png` |
| A17‑10 | 运行时定位权限弹窗（API 37 样式） | PASS | `Allow 手记 to access this device’s location?`；Precise / Approximate；While using the app / Don’t allow；`android17/09_location_permission.png` |
| A17‑11 | 授权后定位流程 | 部分通过 | 点 While using the app 后无崩溃；权限持久化（重启后再次点定位不再弹窗）。但 `adb emu geo fix 123.150032 39.237256` 默认模式与 `-feature -GnssGrpcV1` 模式均未让 `dumpsys location` 出现 `last location`（始终 `null`），应用约 8 秒后回到「获取定位」态；**API 37 上未复测到成功地名**。地名成功与 `Proxy.NO_PROXY` 绕过以 MuMu Android 15 实测为准（F2/F4） |
| A17‑12 | 冷重启后数据保留 | PASS | `adb emu kill` 后以同一 AVD（不带 `-wipe-data`）重启；再次打开应用，仍为 4 篇 / 5 张照片，说明持久化与导入在 API 37 冷重启后完好 |
| A17‑13 | 中文输入 / 编辑 / 发布 / 草稿 / 撤销 / 深色 / 导出 | 未在 API 37 复测 | 本 API 37 AVD 上 ADBKeyboard 广播未生效（`show_ime_with_hard_keyboard=1` 后仍无法注入），因此输入与后续编辑流程未在该模拟器上重跑；这些流程在 MuMu Android 15 上覆盖（B/C/D/E/G 节） |
| A17‑14 | 无系统崩溃 / ANR | PASS | 复核流程中 `logcat` 未见 `FATAL EXCEPTION`；应用窗口持续响应 |

截图与复现说明见 [`docs/screenshots/android17/README.md`](screenshots/android17/README.md)。

## 4. 关键缺陷与修复记录

| 缺陷 | 现象 | 根因 | 修复 | 回归 |
| --- | --- | --- | --- | --- |
| 面板文字被洗白发灰 | 筛选/更多面板的文字对比度极低，「字都看不清了」 | `glassPanel` 的 `first` 纸色层绘制在内容之上（`drawFront`），α0.60 覆盖了文字 | 将 `glassPanel` 拆为 `matchParentSize` 独立底板层，内容在普通上层；`first` 提为 0.68/0.74；说明文字加深；强调字在浅色下压深 | 筛选、更多、清空、标题编辑、退出面板全部可读（`04/14/20`） |
| 玻璃高光毛刺白边 | 主按钮/胶囊/面板边缘有纯白锯齿线；删除确认面板也有 | 库的加色 `drawLiquidBloomStroke` 在 MuMu/RuntimeShader 上饱和为纯白并抗锯齿不足 | `.stroke(false)` / `stroke = null` 关闭 bloom stroke；保留 blur/vibrancy/lens 核心；改用 1dp 抗锯齿细边（白 α0.62 浅 / α0.15 深 / 强调 α0.24） | 像素检查边缘无纯白线；截图与滚动 `01/02/04/14/20` |
| 阴影被裁 / 过浓 | 玻璃阴影被 layer 切平或黑块太重 | 库默认 `showShadow` 的投影与轮廓 layer 冲突且半径偏重 | `showShadow=false`，自绘 8dp BlurMaskFilter 环境影，范围大于组件不被裁；按浅/深/着色调 α | 多页截图边缘自然、无矩形截断 |
| 首页顶部两排胶囊 | 顶部太臃肿 | 早期把日期、筛选都做成胶囊 | 收拢为单行：品牌 + 当前筛选 + 搜索 + 设置；筛选放底部 Sheet；内容留白 74dp 与顶纱同高 | `01/02/04` |
| 顶部只有透明按钮、无模糊 | 照片穿过顶部仍然锐利，玻璃感弱 | 只有胶囊内 blur，顶部区域没有背景处理 | 移植 GlassUI `LiquidTopBlur` 五级金字塔 + scrim，置于捕获层之上、chrome 之下 | `02` 滚动截图可见内容 / 胶带被逐级模糊 |
| 图标偏大/显歪；单色糊成块 | 图标顶边、视觉重心偏上 / 单色主题是阴影剪影 | 自适应前景半径 39dp 且居中偏光心；单色直接取 alpha | 自适应前景 34.5dp + 右下 2.2dp；圆角主图裁切 1063→1150 且中心 (626,614)；单色重画线稿 | `design/icon-preview.png`、最终包构建安装 |
| 大图查看器背景露出渐变条 | Fit 图片上下露出彩色占位渐变 | `SmartImage` 加载完成后仍画占位背景 | `placeholderBackground=false`（透明黑底），仅保留加载占位图标直到图片就绪 | `26_image_viewer.png` |
| 撤销来不及点 | 删除 Snackbar 5.2s 内点不中 | 撤销窗口偏短、测试/用户操作需时间 | 带 action 的 Snackbar 延长到 8s；已验证窗口内恢复 | `已恢复手记`、`64_after_undo_verified.png` |
| 繁体地名「大連市」 | BigDataCloud `zh` 返回繁体城市名 | 接口语言回退策略 | 改 `localityLanguage=zh-Hans`，返回简体「大连市 · 长海县」 | release 最终版 `22_composer_location_glass.png` |
| 玻璃面板副标题仍偏灰 | 首轮修复后主文清晰，副标题在彩色透光上仍偏淡 | 使用 `inkFaint` / 过淡的 `inkSoft` | 面板副标题改为墨色 α0.68–0.74；设置深色选中块深字；填充强调色过 AA 工具 | `14_detail_more_sheet_glass.png` 等最终截图 |

## 5. 未覆盖与已知边界

请把以下当作「尚未实证」而不是「已确保不存在问题」：

1. **Android 17 的运行覆盖**：已在 **Android 17.2 / API 37.2 官方模拟器**复核 release 的核心路径（见「Android 17.2 / API 37 复核」），但未在 Android 17 真机或带 Google Play 服务的设备上验证；API 37 模拟器上未复测地名解析成功路径（GNSS 注入无 fix）、中文输入/发布/撤销/深色/导出等交互（ADBKeyboard 注入未生效），也尚未对预测性返回、多窗口、折叠形态做专项验证。上线前建议在 Android 17 真机再走一遍完整回归。
2. **MuMu Android 17 环境不可得**：本机 MuMu 6.8.23.0（当前最新）仅提供 Android 15.0 / 12 引擎，CLI 升级到 17 返回 `unsupported upgrade target Android version: 17`，官网亦标注安卓 15 最新；因此「MuMu 上的 Android 17 实测」在本环境无法完成，已以官方 Android 17.2 模拟器复核并保留 MuMu Android 15 全套实测。若 MuMu 后续发布 Android 17 引擎，可直接复用 `docs/screenshots/android17/README.md` 中的复核脚本流程。
3. **权限拒绝 / 永久拒绝**：未实机点「不允许」或「不再询问」并验证后续提示；未测试"去设置开启"跳转（当前提示为 Snackbar）。相关代码分支存在但未真机走通。
4. **离线 / 无定位信号回退**：`coordinateLabel` 回退、`LocationManager` 超时与缓存回退未在飞行模式/关闭定位下实测；只验证了有网络、有缓存定位的正常路径与坏系统代理下的解析成功。Android 17.2 模拟器的定位授权后因无 GNSS fix，实际走了「未拿到位置」路径并回到按钮态（无崩溃），但未保留到地名回退/保存的完整链路。
5. **导入损坏/恶意归档**：缺图、坏图、JSON 损坏、路径穿越、超 200MB、解压炸弹等用例未逐项构造；代码有校验与失败回滚，但未做安全审计级 fuzz。
6. **大图手势与多图切换**：只验证单图打开/关闭；双指缩放、拖动、双击复位、左右滑切换未用多点触控实测。
7. **编辑/分享未走分支**：修改自定义标题的保存、用回智能标题、分享为文字、从预览返回到编辑再保存、草稿直接发布、拒绝「继续写」等分支未逐项验证；分享面板未实际发送。
8. **性能与极端数据**：9 张 2048 px 照片、5000 字、2000 篇、4000 条目导入、低内存/旋转/字体 200% 未压测；仅验证普通示例（4 篇 / 5 图）下流畅且无崩溃。
9. **屏幕形态**：仅 1080×1920 竖屏；平板、折叠屏、分屏、横屏未验证；应用允许旋转，但布局未做专门横屏适配。
10. **系统备份关闭**：仅通过 manifest / XML 代码核验，未用 `adb shell bmgr` 或实际云备份账号验证（模拟器无 Google 备份环境）。
11. **图标桌面形态**：自适应蒙版由预览脚本模拟（圆形、圆角方形）；未在 MuMu 启动器抽屉里逐个核对真实厂商蒙版；单色主题图标需桌面支持才能显示（MuMu 启动器未验证）。
12. **主题持久化**：观察到多次重启后保持浅色，但系统也是浅色，未能隔离验证「深色 → 杀进程 → 仍是深色」。
13. **安全与合规**：HTTPS + 系统证书校验；未做证书固定、未防止 root 设备本地数据被读取（依赖 Android 应用沙箱）；示例图片来自 Unsplash，正式商用请替换为自有内容。

## 6. 回归清单（下次改动后建议重跑）

```text
□ ./gradlew :app:testDebugUnitTest  (20/20)
□ :app:assembleRelease 成功、APK ≤ ~3MB、apksigner verify 通过
□ 安装覆盖后原有数据保留；冷启动空状态与 4 篇示例两种状态
□ 首页顶部单行；滚动内容穿过滤镜；胶囊/CTA 边缘像素无纯白线
□ 筛选 4 态 + 搜索命中；详情 4 版式；更多/清空/标题编辑面板可读
□ 新建：纯文字 / 单图 / 3 图；实时洞察与预览；发布
□ 草稿保存、恢复；退出面板；编辑已发布并保存；放弃修改
□ 删除 → 8s 内撤销恢复；换版式 4 连循环
□ 导出 → 校验 ZIP → 清空 → 导入恢复 → 重启仍在；重复导入跳过
□ 代理设为 127.0.0.1:9 仍能解析地名；恢复代理；简体地名
□ 深色/浅色切换；release logcat 无 FATAL EXCEPTION
□ 标题反例（整句 / 连词开头 / 无情绪线索）；弹窗与搜索页在可见键盘下不被遮挡
□ 顶部筛选胶囊展开动画；首页 20+ 篇分页自动加载与按月归档
```

## 7. 2026-12-27 修复轮（标题 / 输入法 / 首页）

> 环境：MuMu 6.8.23.0，Android 15（API 35），1080 × 1920 / 480 dpi；release 修复包（2.82 MB，R8；`app/build/outputs/apk/release/app-release.apk`，已复制为 `dist/手记-v1.0.0-fix-20261227.apk`，SHA‑256 `18cd37e7db165566a55c62329ba2636d2299876f210cd43028d93a0da934396b`）覆盖安装到原有 `com.shouji.notes`（保留 4 篇示例手记）；debug 修复包用于 53 篇分页数据。输入法：ADBKeyboard 注入中文；遮挡复现与验证临时使用开源可见键盘 Unexpected Keyboard（验证后卸载并恢复 ADBKeyboard 为默认、`show_ime_with_hard_keyboard=0`）。MuMu 自带搜狗输入法本实例 `Requested h=0`，无法用于遮挡复现。 修复轮的本地过程构建为 `dist/手记-v1.0.0-fix-20261227.apk`（SHA‑256 `18cd37e7…4396b`，versionName 1.0.0）；正式发布的 v1.0.1 由 GitHub Actions 重新构建（见 7.3，APK 为另一个文件，签名证书一致）。

### 7.1 修复内容

| 问题 | 根因 | 修复 |
| --- | --- | --- |
| 智能标题莫名其妙、常像整句 | 标题候选把正文分句原样当标题；原句与清理句同时参赛，原句因长度更接近 8 字反超；开头连词 / 时间词 / 口头语未清理；修饰词扫描会跨标点或把动词短语当修饰词；没有情绪线索时因优先级恒选「治愈」 | 分句清理改为循环剥离口头语 / 连词 / 时间词 / 人称伴语并去语气词；去掉原始整句候选；收敛「X好Y → Y的X」「第一次尝试 → 第一次」「V了 + 数量 → V + 数量」「V了很久的 → V」等句式；修饰词仅接受「……的」前 1–4 字或单字形容词 /「……色」；新增地点 / 时段 / 轻量活动组合与短句直用；情绪无线索时默认「日常」，补齐「好烦 / 难受 / 受不了」等感怀线索 |
| 改标题弹窗被输入法挡住 | 所有弹窗是页面内自绘 `GlassSheet`，只处理了导航栏 inset，没有处理 IME；edge-to-edge 下 `adjustResize` 不缩放窗口 | `GlassSheet` 统一 `.imePadding()` 跟随键盘；`BoxWithConstraints` 限制最大高度，内容可滚动；面板内空白处吞掉点击避免误触遮罩；打开面板先 `clearFocus()` 收起旧键盘；`TitleEditSheet` 增加 `BringIntoViewRequester` 保证输入框可见。一处修复覆盖更多 / 删除 / 清空 / 退出 / 许可 / 标题编辑等全部底部面板 |
| 搜索页、退出确认等键盘遮挡 | 搜索页列表与 Snackbar 无 `imePadding`；退出确认在键盘仍打开时弹出 | 搜索页内容区与 Snackbar 增加 `imePadding`；搜索点结果离开组合后键盘自动收起（实测 `mInputShown=false`）；退出确认因 `GlassSheet` 先清焦点，键盘自动收起 |
| 顶部「全部」胶囊略小 | 筛选胶囊高度 42dp，其余 44dp | 改为 44dp |
| 筛选点击弹底部大面板 | 原 `HomeFilterSheet` 使用 `GlassSheet` | 改为 `FilterCapsuleMenu`：测量筛选胶囊 `boundsInRoot`，在其下方按相同宽度（≥104dp）竖排 4 个等宽 44dp 胶囊、间距 8dp；每项从胶囊中心依次延迟 45ms，以 spring（阻尼比 0.42 / 0.36）落下并有轻微回弹；遮罩 / 返回收起，箭头 180° 弹性旋转，选中项强调色填充 |
| 手记多了没有分页、日期归档不明 | 首页一次把全部筛选结果分组进列表，只按月份分组无分页 | 新增纯 JVM `NoteFeed`：每页 20 篇，按月分组并带整月总篇数；滑近列表末尾（最后 3 项）自动加载下一页，底部同时提供「再看 x 篇」按钮与「已显示 x / y 篇 · 按月份归档」；全部加载后显示「已按月份归档 N 篇」；切换筛选重置到第一页 |

### 7.2 回归结果（MuMu Android 15）

| # | 检查项 | 结果 | 证据 / 备注 |
| --- | --- | --- | --- |
| R1 | 单测：`NoteIntelligenceTest` 18 + `NoteFeedTest` 2 | PASS | `20 tests, 0 failures`（`app/build/test-results/testDebugUnitTest/`） |
| R2 | release / debug 构建 | PASS | `:app:assembleRelease` 成功，R8 + 资源压缩 2.82 MB；debug 43 MB |
| R3 | 标题：正文「清晨爬到半山腰，雾气还没散…」 | PASS | 实时卡片「清晨的雾气」（旧算法「清晨爬到半山腰」）；`fix-20261227/07_composer_live_title.png` |
| R4 | 标题：正文「今天天气好热，空调坏了…」 | PASS | 「好热的天气」（旧算法「整个人都快化了」）；ADBKeyboard 注入后 UI dump |
| R5 | 标题：成稿预览 / 详情说明行、手改标题保存、用回智能标题 | PASS | 详情说明行显示新算法拟出的「下班路上的粉橘色晚霞」；改「我的晚霞」保存成功；重新打开按钮为「用回智能标题」，点击恢复「清晨的雾气」 |
| R6 | 改标题面板 + 键盘（成稿预览） | PASS | 面板整体位于键盘上方（面板底 ≈ y1055，键盘顶 ≈ y1065），说明 / 输入框 / 计数 / 两按钮全部可见；`fix-20261227/09_title_sheet_preview_ime.png` |
| R7 | 改标题面板 + 键盘（已发布详情） | PASS | 同上；`fix-20261227/03_title_sheet_above_ime.png`（release） |
| R8 | 手改标题输入并保存 / 用回智能标题 | PASS | 输入「我的晚霞」→ 保存 → 标题变「我的晚霞」；重新打开面板按钮为「用回智能标题」；点击后恢复「清晨的雾气」 |
| R9 | 编辑中键盘打开时点返回 | PASS | 退出确认面板完整显示，键盘自动收起（`mInputShown=false`）；`fix-20261227/08_exit_prompt_ime_hidden.png` |
| R10 | 搜索页键盘避让 | PASS | 结果区收缩，滚到末条结果完整位于键盘上方；键盘保持打开可继续浏览；`fix-20261227/04_search_above_ime.png` |
| R11 | 搜索点结果进入详情 | PASS | 详情正常打开，键盘收起（`mInputShown=false`） |
| R12 | 顶部胶囊等高 | PASS | 品牌 44dp、筛选 44dp（原 42dp）、搜索 / 设置 44dp；`fix-20261227/01_home_month_archive.png` |
| R13 | 筛选胶囊展开动画与交互 | PASS | 帧序列见 `reference/fix2/filter_menu_*.png`：从胶囊中心依次落入、回弹；列表项中心间隔 156px = 44dp + 8dp；点「有图」筛选生效并收起，点遮罩 / 返回收起，重新打开正常；`fix-20261227/02_filter_capsule_menu.png` |
| R14 | 首页 53 篇分页与月份归档 | PASS | 首页首屏显示「2026年十二月 25 篇」；滚动逐页自动加载 20 → 40 → 53，跨 11 / 10 月分组，底部「已按月份归档 53 篇」；`fix-20261227/05_home_paged_first_page.png`、`06_home_archive_end.png` |
| R15 | 底部面板回归（更多 / 退出 / 标题） | PASS | 样式、圆角、背景采样与修复前一致；面板正文区域点击不再误关面板 |
| R16 | 崩溃检查 | PASS | 全流程 `logcat` 未出现应用 `FATAL EXCEPTION`（仅 uiautomator 进程自身收尾日志） |
| R17 | 测试环境恢复 | PASS | 卸载临时输入法 Unexpected Keyboard；默认输入法恢复 `ADBKeyboard`；`show_ime_with_hard_keyboard=0`；清空 debug 包内 53 篇测试数据；release 包原有 4 篇示例数据保留 |

> 未覆盖：系统字体 200% / 横屏 / 平板 / 折叠屏下的面板滚动；仅验证 1080 × 1920 竖屏默认字号。键盘高度按 MuMu 上可见测试 IME 实测（约 850 px），其它输入法高度不同但均由 insets 驱动。

### 7.3 v1.0.1 自动发布（GitHub Actions）

| 项 | 值 |
| --- | --- |
| 版本 | v1.0.1（versionCode 2） |
| 工作流 | `.github/workflows/release.yml`：tag `v*` 触发发布；`workflow_dispatch` 只试跑构建并上传 artifact，不创建 Release |
| 试跑 | [run 52080414609](https://github.com/Genlue/marble/actions/runs/52080414609) success：单测 20 / 20 → assembleRelease → apksigner 校验 → artifact 上传；发布步骤按预期跳过 |
| 发布运行 | [run 52081194770](https://github.com/Genlue/marble/actions/runs/52081194770) success（tag `v1.0.1` → commit `6aadb0a`，走「Release 已存在 → 覆盖资产 / 更新说明」分支） |
| Release | <https://github.com/Genlue/marble/releases/tag/v1.0.1>（Latest；标题「手记 v1.0.1 · 把日子，记成故事」；正文取自 `docs/release-notes-v1.0.1.md`） |
| 资产 | `shouji-v1.0.1.apk`（2,819,140 bytes，SHA-256 `2a9cb7352731903914e60a3e1a6c83df03365e7e22cf22a1e4a1ea00c42d4c13`）、`SHA256SUMS.txt`（173 bytes，SHA-256 `9a259b6c3ba484dfd61f0cb044c80e3c2f8d632567b1810c7c30239309baf896`，其中 APK 与示例备份哈希和下载文件一致）、`shouji-demo-backup.zip`（646,166 bytes，SHA-256 `3e6ced54bf59c2f6129100932a3ac22ddbfa21ec814c19b12726d0db6cca6d87`） |
| 签名与版本 | 重新下载 Release 的 APK 后验证：APK Signature Scheme **v2** 通过；证书 SHA-256 `65f6ac7052d80fbb24b5e1fabd9c04e56ba791bb00fb193b63f339deafeb2c94`（与 v1.0.0 相同，可覆盖升级）；`aapt2 dump badging`：`versionName='1.0.1'`、`versionCode='2'` |
| 覆盖安装 | 将 Release 下载的 APK `adb install -r` 到 MuMu（覆盖上一版修复构建）→ 成功；原有 4 篇手记 / 5 张照片保留；系统包信息 versionName 1.0.1 / versionCode 2；首页截图 `reference/release_1.0.1/installed_home.png` |
| 签名 Secrets | `SHOUJI_KEYSTORE_B64`（与本机 `~/.android/debug.keystore` 相同的证书，base64）、`SHOUJI_KEYSTORE_PASSWORD`、`SHOUJI_KEY_ALIAS`、`SHOUJI_KEY_PASSWORD`；工作流构建前解码到 `$RUNNER_TEMP/shouji.keystore`，构建后由 apksigner 校验证书 |
| 过程中修复的 CI 问题 | ① runner 的新版 sdkmanager 不再有 `tools` 包，`android-actions/setup-android@v3` 失败 → 移除该 action，直接用 runner 预装 SDK，并按 `sdkmanager --list` 输出自动选择 `platforms/android-37.2`（斜杠，新）或 `platforms;android-37.2`（分号，旧）包名安装；② 发布后校验用了 gh 不支持的 `isLatest` 字段 → 改为 `tagName,isDraft,isPrerelease`，重打 tag 触发后最终运行全绿 |

---

*本报告依据实际执行记录整理；若需原始证据，见 `reference/build_final5.log`、`reference/notes_after_*.json`、`reference/screens/` 与 [`docs/screenshots/`](screenshots/)；修复轮另见 `reference/fix2/`。*


---

## 8. 2026-12-27 标题助手轮（随 v1.3.0 发布 · 本地 VisionPsy2-850M / 外部 API）

> 本节记录的标题助手改动最初按 **v1.2.0（versionCode 4，本地构建）** 测试，最终随 **v1.3.0（versionCode 5：更名 Marble、新图标、仓库迁移）** 一起发布；改名 / 图标 / 仓库迁移按用户要求未再用 MuMu 复测（见 8.5）。测试设备：MuMu 6.8.23.0，**Android 15（API 35）**，x86_64，ADB `127.0.0.1:7555`。没有真实 DeepSeek API Key，云端链路用本机 Node mock（`tools/mock_title_api.mjs`，模拟器通过 `http://10.0.2.2:8765/v1` 访问）验证。

### 8.1 环境与产物

| 项 | 值 |
| --- | --- |
| 构建链 | JDK 21、Gradle 9.9.4、Android Gradle Plugin 9.5.3、Kotlin 2.5.0、compileSdk 37.2、targetSdk 37、minSdk 33、**NDK 29.0.14206865**、**CMake 3.22.1** |
| 原生依赖 | llama.cpp `b11938`（commit `19cce6919992fdffd92e0ac152caaf1e2b8f254e`，MIT）+ libmtmd；内嵌源码裁剪到 1883 个文件 / 36.7 MB；`libshouji_llama.so` 未 strip 前 x86_64 7.51 MB、arm64-v8a 6.98 MB |
| debug APK | `app-debug.apk` 55.6 MB（含两套 ABI 原生库与调试符号） |
| release APK | `app-release.apk` 17.3 MB（18,144,365 bytes；R8 + 资源压缩）；证书 SHA-256 `65f6ac7052d80fbb24b5e1fabd9c04e56ba791bb00fb193b63f339deafeb2c94`（与 v1.0.0–v1.1.0 相同）；versionName 1.2.0 / versionCode 4；两套 ABI 均含 `libshouji_llama.so`（x86_64 7.5 MB、arm64-v8a 7.0 MB） |
| R8 | `mapping.txt` 中 `com.shouji.notes.data.LocalTitleEngine` 保持原名（JNI 按类名 / 方法名解析）；proguard 规则显式 keep |
| 单测 | 44 / 44 通过（`TitleAssistTest` 10 项 + 既有 34 项） |
| 构建 | `testDebugUnitTest` / `assembleDebug` / `assembleRelease` 成功；清理裁剪 llama.cpp 源码并删除 `app/.cxx` 后重新配置、编译两种 ABI、两种构建类型均成功 |
| UI 自动化 | `adb shell input tap/swipe/text/keyevent` + `uiautomator dump`；中文正文由导入 `samples/marble-demo-backup.zip`（当时文件名 `shouji-demo-backup.zip`）提供（本轮未安装 ADBKeyboard） |
| Mock 服务 | `tools/mock_title_api.mjs`（Node 26）：GET /v1/models、GET /v1/user/balance、POST /v1/chat/completions；每个请求记录到 `build/mock_api.log`（model、reasoning_effort、imageParts、textLength、bodyLength、hasAuth） |

### 8.2 自动化与构建

- `TitleAssistTest` 10 项覆盖：标题清理（引号、书名号、「标题：」前缀、`<think>` 块、多行、超长截断）、候选取图均匀分布（≤3 张）、云端 user prompt（照片数量 / 地点 / 文字）、本地 localPrompt（无 system 轮、媒体占位与关闭思考块）、`NoteIntelligence.titleKeywords` 中文关键词（时间 / 地点 / 修饰+主体 / 活动）、Base URL 归一化（补 https、去尾斜杠、去掉 /chat/completions、拒绝 ftp 与 query）、endpoint 与 reasoningWire（DeepSeek 的 none/low/high/max；其他服务不发 none）、chatRequestBody（图片 data URL、detail=low、reasoning_effort）、models/balance/chat/error 解析。
- 构建中修复：llama.cpp 的 CMake unity build 会生成含绝对路径的 `#include`，工程路径包含中文（「手记」）时 clang 无法打开——在应用侧 `app/src/main/cpp/CMakeLists.txt` 对 `llama` 目标关闭 `UNITY_BUILD`（不改上游源码）；Debug 原生构建也强制 `-O2`，保证调试包推理速度。

### 8.3 手工验证（MuMu Android 15，x86_64）

| # | 检查项 | 结果 | 证据 / 备注 |
| --- | --- | --- | --- |
| N1 | 新建手记不弹标题面板 | PASS | 点「写手记」直接进入编辑器，无标题弹窗；自动定位正常；`build/s2.png` |
| N2 | 准备确认时才取标题 | PASS | 写文字 / 加图后点「一键成稿」→ 标题确认面板（加载态 → 建议标题 + 来源）→「确定」→ 成稿预览；`build/t1.png`、`t2.png`、`t3.png`、`e6.png`、`e7.png` |
| N3 | 标题面板功能 | PASS | 「换一题」「留空」「用回内置标题」「停止等待，先用内置标题」、点遮罩 / 返回不改标题继续到预览；编辑器标题行与预览「改标题」打开同一面板；已确认 / 未改内容再次进入预览不重复弹窗 |
| N4 | 设置 → 标题助手 · 四模式 | PASS | 内置 / 仅本地 / 仅云端 / 云端优先，说明文字随模式切换；`build/s3.png`、`s4.png` |
| N5 | 本地模型一键下载 | PASS | Hugging Face：mmproj 113,564,288 bytes、主模型 463,741,120 bytes，SHA-256 校验通过；界面显示文件名 / 百分比 / 当前文件与总进度；`build/s6.png`、`s8.png`；文件位于 `files/models/visionpsy2/` |
| N6 | 暂停 / 继续（断点续传） | PASS | 下载到 32,899,599 bytes 时暂停，`.part` 保留、界面「已暂停，已下载 31.4 MB（未完成）」；继续下载后两文件完整（113,564,288 / 463,741,120）且校验通过 |
| N7 | 删除与重新下载 | PASS | 「删除本地模型」→ 二次确认面板 → 删除后目录清空、状态回到未下载、Snackbar「本地模型文件已删除」；重新下载再次成功；`build/f1.png`、`f2.png` |
| N8 | 本地拟题（中文图文） | PASS | 示例手记「下班路上的粉橘色晚霞」+ 晚霞照片 → 模型给出「粉橘色晚霞与木质栈道」，来源「本地模型 · VisionPsy2-850M」，确认后进入预览；`build/e6.png` |
| N9 | 本地拟题（图文线索缺失回退） | PASS | 英文手记无中文关键词时仅用照片（截图照片给出「本地模型·VisionPsy2-850M」）；纯文字无线索 / 模型未下载时回退内置并写明原因 |
| N10 | 外部 API · 获取模型 | PASS | Base URL 填 `http://10.0.2.2:8765/v1`（界面提示 http 明文风险）→「获取模型」列出 mock 的 3 个模型（按 id 排序）→ 点选 `mock-vision-one`；`build/c3.png`、`c4.png`；mock 日志 GET /v1/models `hasAuth=true` |
| N11 | 外部 API · 余额 | PASS | 「查询余额」→「可用余额：¥88.80（赠送 8.80 / 充值 80.00）」；`build/c5.png`；mock 日志 GET /v1/user/balance `hasAuth=true` |
| N12 | 外部 API · 推理强度与图片输入 | PASS | 选「低」保存；mock 日志 POST /v1/chat/completions：`reasoning_effort=low`、`model=mock-vision-one`、`hasAuth=true`、`imageParts=1`、`bodyLength=58962`（含 base64 JPEG）、`textLength=90`；界面显示「来自：外部 API · mock-vision-one」、标题「午后窗边的猫」；`build/d4.png` |
| N13 | 云端优先 · 云端失败回退本地 | PASS | 停止 mock 后点「换一题」→ 面板提示「外部 API 不可用（调用外部 API 失败，请检查网络后再试），已改用本地模型」并显示本地模型标题；`build/d6.png` |
| N14 | 云端错误信息 | PASS（单测 + 代码） | 400 / 401 / 402 / 403 / 404 / 422 / 429 / 5xx / 3xx 中文映射、服务器 message 解析、超时 / DNS / SSL 文案；未对真实 DeepSeek 触发 401 / 402 |
| N15 | API Key 存储 | PASS | SharedPreferences `shouji_title_assist` 仅存 `ks:` 前缀密文（AndroidKeyStore AES-GCM）；保存后重启应用仍可获取模型与余额；导出备份不包含该偏好 |
| N16 | MuMu 相册选图修复 | PASS | 修复前日志 ImageDecoder「Input was incomplete」/「Canvas: trying to use a non-premultiplied bitmap」；修复后日志 `BitmapFactory reports 1080x1920` 并成功写入 `files/images/`；`build/d3.png`；示例备份经系统文件选择器导入 4 篇 / 5 张照片成功（导入后 notes.json 6 篇、images 目录 10 个文件含缩略图） |
| N17 | release 包覆盖安装与启动 | PASS | `adb install -r dist/shouji-v1.2.0.apk`（最终发布的 v1.3.0 对应 `dist/marble-v1.3.0.apk`）覆盖 MuMu 上的 v1.0.0 成功；系统 versionName 1.2.0 / versionCode 4；原有 4 篇手记 / 5 张照片保留；设置页版本显示 v1.2.0 |
| N18 | release 包本地模型实测 | PASS | 在 release 包内点击下载模型（约 225 秒完成，两文件大小精确）→ 默认「云端优先」未配置云端时提示「还没配置外部 API，已改用本地模型」→ 示例手记 + 晚霞照片拟题得到「粉橘色晚霞与木质栈道」；release 包 logcat 未见 `UnsatisfiedLinkError` / 应用 `FATAL EXCEPTION`（JNI 类名保留生效） |
| N19 | 崩溃检查 | PASS | 上述流程 logcat 未见应用 `FATAL EXCEPTION`（仅 uiautomator 进程自身收尾日志） |
| N20 | 测试残留清理 | PASS | debug 包的 `shared_prefs/shouji_title_assist.xml` 已删除（云端测试配置清空、模式随默认回到「云端优先」）；模拟器 `/data/local/tmp` 的测试 CLI / 模型副本 / 提示词 / 测试照片已删除；本轮产生的 `/sdcard` 临时截图、`ui*.xml`、Download 测试备份与推送的示例照片已删除；mock 已停止；debug 与 release 包内已下载的本地模型保留 |

### 8.4 未覆盖与边界

- **没有真实 DeepSeek API Key**：DeepSeek 当前文档（2026-12）的模型列表、`/user/balance` 与 `reasoning_effort`（`none/low/high/max`，`medium` 映射为 `high`）均已按文档接入，但仅在本地 OpenAI 兼容 mock 上验证请求格式、界面与回退；实际 DeepSeek 返回质量、计费、限流未验证。其他兼容服务未逐一验证；`none` / `max` 档可能被部分服务拒绝，界面默认档为「关闭」、对非 DeepSeek 服务不发 `none`。
- **没有在 arm64 真机跑本地推理**：release / debug 都打包了 arm64-v8a 原生库，但只在 MuMu x86_64 上实际运行过模型。MuMu 上仅加载模型 + 纯文字约数秒，带照片约十几秒；真机耗时不同。
- **小模型质量边界**：VisionPsy2-850M 容易复述长文本 / 英文原文；因此本地路径采用「短中文指令 + 内置引擎提取的中文关键词 + 最多 3 张照片」，无照片或无线索时回退内置启发式。云端标题质量取决于用户填写的服务与模型。
- **图片与文字发送范围**：外部 API 最多发送 3 张均匀抽取的照片（最长边 768 px、JPEG q80、`image_url` 的 `detail=low`）与手记正文前 900 字；本地模型最多 3 张（最长边 512 px RGB）与关键词。定位名称不进入拟题提示词。
- **网络**：模型下载实测 Hugging Face 主源（578 MB 约 2 分钟完成）；hf-mirror.com 回退分支未在真实断网 / 镜像环境下单独验证；暂停后继续已验证同一主源 Range 续传与完整校验。云端 mock 经 `10.0.2.2`（宿主回环）访问，未验证真实公网 HTTPS 代理 / 证书异常场景。
- **未复测**：Android 17.2 模拟器、横屏 / 平板 / 折叠屏、系统字体 200%、多用户 / 工作资料配置下的模型目录与 Keystore 行为。

### 8.5 v1.3.0 更名 Marble / 新图标 / 仓库迁移（静态与构建检查；按要求未再用 MuMu 复测）

| # | 检查项 | 结果 | 备注 |
| --- | --- | --- | --- |
| V1 | 应用名 | PASS | `strings.xml` 的 `app_name` = Marble，`aapt2 dump badging` 的 `application-label='Marble'`；启动页、首页品牌胶囊、关于卡片、分享 / 定位权限 / 版式署名、备份文件名与更新缓存名同步；代码包名仍是 `com.shouji.notes`（debug 为 `com.shouji.notes.debug`），覆盖升级不受影响 |
| V2 | 新图标 | PASS | `design/icon-source.png` 替换为提供的 1254×1254 玻璃弹珠罐插画；裁切 `(120, 250, 1124, 1254)` = 1004×1004；`python tools/make_icons.py` 重新生成 mdpi–xxxhdpi 的 `ic_launcher` / `ic_launcher_round` / `ic_launcher_foreground` / `ic_launcher_monochrome`、`design/icon-512.png` / `icon-mark.png` / `icon-adaptive-layer.png` / `icon-preview.png` 与 `drawable-nodpi/ic_app_mark.png`；自适应背景色 `#FDE9A8`；已查看圆角 / 圆形 / 深色壁纸 / 单色主题预览 |
| V3 | 备份命名 | PASS（代码 / 构建） | `Formatters.backupName` → `Marble-备份-YYYYMMDD-HHmm.marble.zip`；备份内部格式 `shouji-backup` v1 与解析逻辑未变，旧 `.shouji.zip` 仍可导入；设置卡片文案与新文件名一致 |
| V4 | 仓库迁移 | PASS | GitHub 仓库 `Genlue/shouji` → `Genlue/marble`（`gh repo rename`）；本地 `origin` 更新；`UpdateManager.LATEST_RELEASE_API` / `RELEASES_PAGE` → `Genlue/marble`；User-Agent 改为 Marble-Android；CI 产物 `marble-v<tag>.apk` / `marble-demo-backup.zip`；README、NOTICE、第三方声明、设计 / 测试文档链接同步；示例备份 `samples/shouji-demo-backup.zip` → `samples/marble-demo-backup.zip` |
| V5 | 版本与签名 | PASS | `versionName` 1.3.0 / `versionCode` 5；本地 release 17.7 MB（18,563,265 字节，R8 + 资源压缩）；`apksigner` V2 证书 SHA-256 `65f6ac7052d80fbb24b5e1fabd9c04e56ba791bb00fb193b63f339deafeb2c94`（与 v1.0.0–v1.2.0 相同）；`aapt2` 读出 `versionCode='5'` / `versionName='1.3.0'` / label Marble |
| V6 | 单测 / 构建 | PASS | `testDebugUnitTest` 44 / 44；`assembleDebug`、`assembleRelease` 成功（原生产物在 `app/build/outputs/apk/`；本轮未改原生代码，两套 ABI 的 `libshouji_llama.so` 仍在包内） |
| V7 | 边界 | — | 按用户要求不再用 MuMu 测试；桌面图标、主题图标与启动页外观只通过资源尺寸 / 预览图 / APK 打包结果核对，没有在模拟器上目视确认 |

### 8.6 v1.3.0 GitHub 发布与资产校验

| 项 | 值 |
| --- | --- |
| 版本 | v1.3.0（versionCode 5） |
| 仓库 / 标签 | `Genlue/marble`（原 `Genlue/shouji`）· tag `v1.3.0` → commit `76537bf` |
| 试跑 1 | [run 52135510111](https://github.com/Genlue/marble/actions/runs/52135510111)（workflow_dispatch，f014ac4）失败：新版 `sdkmanager --list` 显示 `ndk/29.0.14206865` 斜杠 id，但安装 NDK 仍必须用分号包名（`Failed to find package 'ndk/29.0.14206865'`）→ 工作流改为显式 `"ndk;29.0.14206865" "cmake;3.22.1"` |
| 试跑 2 | [run 52135660291](https://github.com/Genlue/marble/actions/runs/52135660291) success（8m1s）：NDK / CMake 安装 → 44 项单测 → `assembleRelease` → `apksigner` 校验 → artifact 上传；发布步骤按预期跳过 |
| 发布运行 | [run 52136727353](https://github.com/Genlue/marble/actions/runs/52136727353) success（6m18s）：tag 与版本匹配 → 44 项单测 → release 构建 → 签名校验 → GitHub Release 发布 |
| Release | <https://github.com/Genlue/marble/releases/tag/v1.3.0>（Latest；标题「Marble v1.3.0 · 随手记一下」；发布于 2026-12-27T16:26:51Z，非草稿 / 非预发布） |
| 资产 | `marble-v1.3.0.apk`（18,561,721 字节，SHA-256 `e003129aff3fcda86a78c22366c8d530d88b290017db1c2702af79114ada5dd1`）；`SHA256SUMS.txt`（173 字节，与下载文件哈希一致）；`marble-demo-backup.zip`（646,166 字节，SHA-256 `3e6ced54bf59c2f6129100932a3ac22ddbfa21ec814c19b12726d0db6cca6d87`） |
| 发布包校验 | 重新下载后 `aapt2 dump badging`：`package com.shouji.notes versionCode='5' versionName='1.3.0'`、`application-label:'Marble'`、`native-code: 'arm64-v8a' 'x86_64'`；`apksigner` V2 证书 SHA-256 `65f6ac7052d80fbb24b5e1fabd9c04e56ba791bb00fb193b63f339deafeb2c94`（与 v1.0.0–v1.2.0 相同）；包内 `lib/arm64-v8a/libshouji_llama.so` 7,305,120 字节、`lib/x86_64/libshouji_llama.so` 7,862,208 字节 |
| 本地 / CI 差异 | 本地构建 release 18,563,265 字节（SHA-256 `6ca638da0e400a5bc4ee50077b616d3c7877c851c0d8e64335d8b31e1086c7dc`），CI 发布包 18,561,721 字节（`e003129a…`）；两者 44/44 单测与签名证书一致，正式校验以 Release 的 `SHA256SUMS.txt` 为准；下载到 `dist/release-v1.3.0/`，同一份 APK 亦置于 `dist/marble-v1.3.0.apk` |
| 未复测 | 按用户要求未在 MuMu 上安装 v1.3.0；桌面图标、启动页与通知栏名称只通过资源尺寸 / 预览图 / `aapt2` 输出核对 |
