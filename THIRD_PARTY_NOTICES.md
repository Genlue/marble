# 第三方组件与素材声明

「Marble」（原「手记」/ Shouji）的原创应用代码（`app/src/main/kotlin/com/shouji/notes/` 下除明确标注移植/派生之外的文件、`tools/make_icons.py`、文档与截图）以 [Apache License 2.0](LICENSE) 发布。以下第三方组件、服务与素材保留其各自许可与归属；本文件不改变它们的许可条款。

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
- 应用使用它的 `glassEffect`（模糊、鲜活度、SDF 折射、按压缩放）、`glassPanel`（底部面板材质）、`LayerBackdrop` / RuntimeShader 基础设施，以及图标 / 形状工具。应用侧关闭了库的加色 bloom 描边（原因见 [设计说明](docs/DESIGN.md)），其余光学由库管线计算。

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

### 标题助手：本地推理与模型

#### ggml-org/llama.cpp · libmtmd（MIT）
- 仓库：<https://github.com/ggml-org/llama.cpp>，以源码内嵌在 `app/src/main/cpp/llama.cpp/`（tag `b11938`，提交 `19cce6919992fdffd92e0ac152caaf1e2b8f254e`，2026-10-27）。
- 许可：MIT，全文见 `app/src/main/cpp/llama.cpp/LICENSE`。
- 使用方式：只编译 `llama` 与 `mtmd` 两个静态库（`LLAMA_BUILD_COMMON=OFF`、`LLAMA_BUILD_TOOLS=OFF`、`LLAMA_BUILD_MTMD=ON`），连同应用自写的 `app/src/main/cpp/llama_jni.cpp` 链接成 `libshouji_llama.so`，随 APK 分发（arm64-v8a、x86_64）。
- 应用侧改动：未修改上游源码；项目根 `app/src/main/cpp/CMakeLists.txt` 关闭了 llama 目标的 CMake unity build（生成的绝对路径 `#include` 在含中文的 Windows 工程路径下会被 clang 拒绝）。
- 用途：仅在设备本地加载已下载的 GGUF 视觉语言模型并推理，不联网。

#### VisionPsy2-850M-GGUF（Apache‑2.0）
- 模型仓库：<https://huggingface.co/qvac/VisionPsy2-850M-GGUF>（Tether AI Research / qvac）；基座模型 Qwen/Qwen3.5-0.8B（Apache‑2.0）。
- 选用文件：`VisionPsy2-850M-q4_k_m-imat.gguf`（463,741,120 字节）与 `mmproj-VisionPsy2-850M-q8.gguf`（113,564,288 字节），合计约 577 MB（十进制）。
- 分发方式：**模型权重不随 APK 打包**。只有用户在设置页点击「下载模型」后，应用才从 Hugging Face 下载（失败时改用 hf-mirror.com 镜像）到应用私有目录 `filesDir/models/visionpsy2/`，并在同一面板提供删除；下载按固定大小与官方 SHA‑256 校验，支持断点续传。
- 用途：本机图文拟题；推理只在本机进行，照片与文字不会因使用本地模型而上传。

## 2. 网络服务

### BigDataCloud Reverse Geocode Client API（可选、按需）
- 服务：`https://api.bigdatacloud.net/data/reverse-geocode-client`
- 文档：<https://www.bigdatacloud.com/free-api/free-reverse-geocode-to-city-api>
- 用途与数据：仅在用户点击「获取定位」后，将当前经纬度（`latitude`、`longitude`）与 `localityLanguage=zh-Hans` 发送给该服务，以换取省/市/区地名。请求使用 `Proxy.NO_PROXY` 直连 HTTPS，不携带手记正文、照片、账号或设备标识。服务的使用与数据处理受 BigDataCloud 自身条款约束；离线/失败时应用回退为本地坐标文本。
- 如用于商业发行，请核对 BigDataCloud 当前的免费/商用条款与配额，或替换为你自己的地理编码服务。

## 3. 示例素材

### 图标
- `design/icon-source.png` 为用户提供的原始图标素材（v1.3.0 起为 1254×1254 的玻璃弹珠罐插画）；由此裁切并派生的 `design/icon-*.png`、`app/src/main/res/drawable-nodpi/ic_app_mark.png`、`app/src/main/res/mipmap-*/ic_launcher*`、`mipmap-anydpi-v26/*` 及圆角 / 圆形 / 自适应 / 单色主题图标均为应用使用而生成。素材版权归原提供者所有。

### 演示照片（Unsplash License）
- 文件：`samples/photos/{sunset,road,coffee,breakfast,flowers}.jpg`。
- 来源：Unsplash 公开照片素材；按 [Unsplash License](https://unsplash.com/license) 用于演示与排版示例，版权归各摄影师所有；本应用与 Unsplash 无关联、未获其背书。未逐一记录摄影师姓名与原始页面 URL，如需再分发/商用请替换为自有照片或补充署名。
- 这些照片**不打进 APK**；仅作为示例备份 `samples/marble-demo-backup.zip`（v1.3.0 前文件名 `shouji-demo-backup.zip`）与测试导入素材，导入后副本存入应用私有目录。
- `samples/release-export-4notes.shouji.zip`、`samples/real-export-20261227.shouji.zip` 为测试过程中真实导出的数据快照，含上述示例照片副本，仅供验证参考。

## 4. 仅测试用工具（不随 APK 分发）

- **ADBKeyboard**：<https://github.com/senzhk/ADBKeyBoard>。仅在 MuMu 模拟器上作为临时输入法注入中文测试文本；未打进 APK，也不在应用运行时依赖。其归属与许可以该仓库为准。
- **llama-mtmd-cli（Android x86_64 测试二进制）**：由上述同一份 llama.cpp 源码用 NDK 29 单独构建，仅用于在模拟器上快速比对提示词与模型输出；不随 APK 分发，测试后已从模拟器删除。
- **`tools/mock_title_api.mjs`**：开发期自建的本机 OpenAI 兼容 mock（`/v1/models`、`/user/balance`、`/v1/chat/completions`），用于在没有真实 DeepSeek API Key 的情况下验证云端配置、余额、模型列表、图片输入与推理强度字段；不随 APK 分发，也不含任何真实凭据。
- **MuMu 模拟器 / Android SDK / Gradle**：测试与构建环境，不随应用分发。

## 5. 字体与品牌

- 应用未内置字体文件；标题使用 Android 系统 Serif 字体族，正文使用系统 Sans 字体族；汉字实际字形由设备厂商系统字体决定。
- 「Marble」（原「手记」）应用名、界面文案、版式与截图中的原创设计归本项目所有；第三方商标为其各自权利人所有。

---

若有遗漏或归属需要更正，请指出，我们会尽快补充。完整的 Apache‑2.0 条款见 [`LICENSE`](LICENSE)，项目总览见 [`README.md`](README.md)。
