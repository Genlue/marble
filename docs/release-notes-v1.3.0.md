# Marble v1.3.0 · 随手记一下

「手记」从这一版起更名为 **Marble**，换上新的玻璃弹珠罐图标，GitHub 仓库迁移到 [Genlue/marble](https://github.com/Genlue/marble)。同时把上一轮开发但尚未发布的标题助手一并带上：本地 VisionPsy2-850M、外部 API 和新的取标题时机。

## 名字、图标与仓库

- **应用名改为 Marble**：启动页、首页品牌胶囊、关于卡片、分享文案、版式上的署名、通知权限说明等都换成 Marble；应用包名仍是 `com.shouji.notes`，所以可以直接覆盖安装，原有手记不会丢。代码包名、部分资源名与原生库名保留历史前缀，不影响使用。
- **新图标**：使用提供的 1254×1254 玻璃弹珠罐插画，裁切为以罐口、弹珠、星星吊牌为中心的方形；重新生成圆角主图标、圆形图标、Android 8+ 自适应图标（前景 + `#FDE9A8` 背景）、Android 13+ 单色主题图标与应用内品牌图。预览见 `design/icon-preview.png`。
- **仓库迁移**：`Genlue/shouji` → `Genlue/marble`；应用内更新（GitHub Release API / 发布页）、CI 产物名（`marble-v1.3.0.apk`、`marble-demo-backup.zip`）、README 与文档链接全部改为新仓库。
- **备份文件名**：新导出的备份默认叫 `Marble-备份-日期-时间.marble.zip`；备份内部格式（`shouji-backup` v1）不变，旧的 `.shouji.zip` 备份仍然可以导入。

## 标题助手（上一轮开发，随本版发布）

- **取标题改到准备确认时**：新建手记不再弹标题面板；点「一键成稿」准备确认时才自动拟题并弹出确认面板，可改、可「换一题」「留空」「用回内置标题」「停止等待」。点「确定」后才进入成稿预览；编辑器标题行与预览的「改标题」仍可随时再改；内容没变不会重复询问。
- **本地模型 VisionPsy2-850M-GGUF**：设置 → 标题助手 → 本地模型，一键下载主模型 Q4_K_M（约 464 MB）+ 视觉投影 Q8（约 114 MB），共约 577 MB。支持暂停 / 继续与断点续传、文件大小与 SHA-256 校验、带二次确认的删除；下载源为 Hugging Face，失败自动切 hf-mirror.com。通过 llama.cpp + libmtmd 的 JNI 桥在本机 CPU 运行（arm64-v8a 与 x86_64）。照片缩到最长边 512 px、最多 3 张，配合内置引擎从文字中提取的中文关键词拟题；无线索时回退内置。
- **外部 API**：Base URL 默认 `https://api.deepseek.com`，可改为任意 OpenAI 兼容接口（http 地址会提示明文风险）。「获取模型」实时调用 `/models` 并列出全部模型供点选，也可手填模型 ID；「查询余额」读取 `/user/balance`；推理强度可选 默认 / 关闭 / 低 / 中 / 高 / 最高（按服务发送 `reasoning_effort`）；有图时以 base64 `image_url` 发送（最多 3 张、最长边 768 px、`detail=low`）。API Key 经 Android Keystore AES-GCM 加密保存在本机，可清除，不写进备份。
- **四种模式**：内置 / 仅本地 / 仅云端 / 云端优先（默认：外部 API → 失败或没配置时本地模型 → 再不行内置），确认面板里会写明来源或回退原因。
- **选图修复**：MuMu Android 15 的照片选择器返回的 URI 在 ImageDecoder 打不开时，自动回退 BitmapFactory + EXIF 方向解码；并修复了非预乘位图导致的 Canvas 崩溃（部分 PNG 加不进来）。

## 数据与兼容性

- 版本 **1.3.0（versionCode 5）**；签名证书 SHA-256 与 v1.0.0–v1.2.0 相同（`65f6ac70…2c94`），可直接覆盖安装；包名未变，原有手记、照片、设置、已下载的本地模型都会保留。
- 单测 44 / 44 通过；debug、release 均构建成功。本轮改名、图标与仓库迁移按你的要求**没有再到 MuMu 上复测**；标题助手与取标题时机的 MuMu Android 15 实测记录见 `docs/TEST_REPORT.md` 第 8 节。

## 已知边界

- 没有使用真实 DeepSeek API Key：DeepSeek 的模型列表、余额、推理强度按官方文档实现，只用本机 OpenAI 兼容 mock 验证了请求格式、界面与回退流程；未在真实 DeepSeek 服务上实测，也未在 arm64 真机上实测本地模型推理（本地推理只在 x86_64 MuMu 上跑过）。
- 本地模型约 577 MB，首次加载与推理需要几秒到十几秒；hf-mirror.com 回退分支与真实断网场景未单独实测。

## 安装

- 从 [Release v1.3.0](https://github.com/Genlue/marble/releases/tag/v1.3.0) 下载 `marble-v1.3.0.apk` 覆盖安装；校验值见 `SHA256SUMS.txt`。
- 已安装 v1.1.0 及之后版本时，也可以在「设置与数据 → 应用更新」里检查并安装（更新源已切到新仓库）。
