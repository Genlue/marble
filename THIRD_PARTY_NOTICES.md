# 第三方组件与素材声明

「手记」的原创应用代码（`app/src/main/kotlin/com/shouji/notes/` 下除明确标注移植/派生之外的文件、`tools/make_icons.py`、文档与截图）以 [Apache License 2.0](LICENSE) 发布。以下第三方组件、服务与素材保留其各自许可与归属；本文件不改变它们的许可条款。

## 1. 液态玻璃与 UI 组件

### Genlue/GlassUI（Apache‑2.0）
- 仓库：<https://github.com/Genlue/GlassUI>
- 许可：Apache License 2.0（其 README「License」节声明）。
- 用途：
  - 本仓库 `glassui-maven/` 提供从 GlassUI `android-overlay` 发布得到的 Android 工件，供离线/可复现构建；
  - 应用直接依赖 `top.yukonga.miuix.kmp:miuix-glass-android`、`miuix-blur-android`、`miuix-material-android`、`miuix-ui-android:0.9.5-07186eb-SNAPSHOT`；
  - 顶部纱幕 [`PyramidTopVeil.kt`](app/src/main/kotlin/com/shouji/notes/ui/components/PyramidTopVeil.kt) 移植自 GlassUI 的 `LiquidTopBlur.android.kt`（五级 `[32,18,8,2,0]dp` Blur + `BlendMode.Plus` 金字塔思路与 shader 权重结构）；应用侧做了 Compose `LayerBackdrop` 接入、高度/纸色 scrim 适配。
- 参考源码仅在开发期的 `reference/GlassUI/` 中保留，不参与构建，也不随正式 APK 分发源码。

### compose-miuix-ui/miuix（Apache‑2.0）
- 上游：<https://github.com/compose-miuix-ui/miuix>
- GlassUI 的 `android-overlay` 是对 Miuix 的液态玻璃 fork（38 个修改/新增文件，见 `reference/GlassUI/android-overlay/UPSTREAM.md` 与 `miuix-modifications.patch`）。
- `glassui-maven/` 中的 `0.9.5-07186eb-SNAPSHOT` 工件由该 fork 构建/发布到本地仓库；为在本地 Maven 解析，调整了 `.module` 元数据并使用了无时间戳的 SNAPSHOT 文件名别名。这是本地快照，不是 Miuix 官方发布的版本。
- 应用使用它的 `glassEffect`（模糊、鲜活度、SDF 折射、按压缩放）、`glassPanel`（底部面板材质）、`LayerBackdrop` / RuntimeShader 基础设施，以及图标 / 形状工具。应用侧关闭了库的加色 bloom 描边（原因见 [设计说明](docs/DESIGN.md#34-毛刺白边原因与处理)），其余光学由库管线计算。

### LiquidTab（光学参考）
- 仓库：<https://github.com/big-dictator/LiquidTab>
- GlassUI README 说明其光学参考受 LiquidTab 启发。本应用不直接依赖或复制 LiquidTab 代码；在此致谢其公开的液态玻璃设计探索。

### 其他开源依赖
以下库均为 Apache License 2.0（经 Maven 解析并按各自产物分发）：

| 组件 | 版本 | 项目 / 许可 |
| --- | --- | --- |
| Kotlin 标准库 / Compose 编译器插件 / kotlinx.serialization 插件 | 2.5.0 | <https://github.com/JetBrains/kotlin> · Apache‑2.0 |
| Jetpack Compose UI / Foundation（org.jetbrains.compose.ui） | 1.13.0 | <https://github.com/JetBrains/compose-multiplatform> · Apache‑2.0 |
| AndroidX Material3 | 1.5.0 | <https://github.com/androidx/androidx> · Apache‑2.0 |
| AndroidX Activity Compose | 1.13.1 | 同上 · Apache‑2.0 |
| AndroidX Core KTX | 1.19.1 | 同上 · Apache‑2.0 |
| AndroidX Lifecycle ViewModel / Runtime KTX | 2.11.0 | 同上 · Apache‑2.0 |
| kotlinx.coroutines | 1.11.0 | <https://github.com/Kotlin/kotlinx.coroutines> · Apache‑2.0 |
| kotlinx.serialization JSON | 1.13.0 | <https://github.com/Kotlin/kotlinx.serialization> · Apache‑2.0 |
| JUnit 4（仅测试） | 4.13.2 | <https://github.com/junit-team/junit4> · Eclipse Public License 1.0 |

各依赖的完整许可文本与 NOTICE（若有）随 Maven 工件在 `glassui-maven/` 与 Gradle 缓存中保留；APK 内亦由 Android 构建工具合并了相关许可声明。Apache License 2.0 全文见 [`LICENSE`](LICENSE)。

## 2. 网络服务

### BigDataCloud Reverse Geocode Client API（可选、按需）
- 服务：`https://api.bigdatacloud.net/data/reverse-geocode-client`
- 文档：<https://www.bigdatacloud.com/free-api/free-reverse-geocode-to-city-api>
- 用途与数据：仅在用户点击「获取定位」后，将当前经纬度（`latitude`、`longitude`）与 `localityLanguage=zh-Hans` 发送给该服务，以换取省/市/区地名。请求使用 `Proxy.NO_PROXY` 直连 HTTPS，不携带手记正文、照片、账号或设备标识。服务的使用与数据处理受 BigDataCloud 自身条款约束；离线/失败时应用回退为本地坐标文本。
- 如用于商业发行，请核对 BigDataCloud 当前的免费/商用条款与配额，或替换为你自己的地理编码服务。

## 3. 示例素材

### 图标
- `design/icon-source.png` 为用户提供的原始图标素材；由此派生的 `design/icon-*.png`、`app/src/main/res/mipmap-*/ic_launcher*`、`mipmap-anydpi-v26/*` 及单色图标为应用使用而生成。素材版权归原提供者所有。

### 演示照片（Unsplash License）
- 文件：`samples/photos/{sunset,road,coffee,breakfast,flowers}.jpg`。
- 来源：Unsplash 公开照片素材；按 [Unsplash License](https://unsplash.com/license) 用于演示与排版示例，版权归各摄影师所有；本应用与 Unsplash 无关联、未获其背书。未逐一记录摄影师姓名与原始页面 URL，如需再分发/商用请替换为自有照片或补充署名。
- 这些照片**不打进 APK**；仅作为示例备份 `samples/shouji-demo-backup.zip` 与测试导入素材，导入后副本存入应用私有目录。
- `samples/release-export-4notes.shouji.zip`、`samples/real-export-20261227.shouji.zip` 为测试过程中真实导出的数据快照，含上述示例照片副本，仅供验证参考。

## 4. 仅测试用工具（不随 APK 分发）

- **ADBKeyboard**：<https://github.com/senzhk/ADBKeyBoard>。仅在 MuMu 模拟器上作为临时输入法注入中文测试文本；未打进 APK，也不在应用运行时依赖。其归属与许可以该仓库为准。
- **MuMu 模拟器 / Android SDK / Gradle**：测试与构建环境，不随应用分发。

## 5. 字体与品牌

- 应用未内置字体文件；标题使用 Android 系统 Serif 字体族，正文使用系统 Sans 字体族；汉字实际字形由设备厂商系统字体决定。
- 「手记」应用名、界面文案、版式与截图中的原创设计归本项目所有；第三方商标为其各自权利人所有。

---

若有遗漏或归属需要更正，请指出，我们会尽快补充。完整的 Apache‑2.0 条款见 [`LICENSE`](LICENSE)，项目总览见 [`README.md`](README.md)。
