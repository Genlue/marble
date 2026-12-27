# Android 17.2 / API 37 复核截图

运行环境：官方 **Android 17.2（API 37.2）Google APIs x86_64 r08** 系统镜像（`system-images;android-37.2;google_apis;x86_64`）+ Android Emulator `37.4.5.0`，WHPX 硬件加速，1080 × 1920，420 dpi。被测包与 MuMu 上完全相同：`dist/手记-v1.0.0.apk`（`com.shouji.notes` v1.0.0，SHA-256 `c0efabf5…a97c`，未重新编译）。

系统确认（`adb -s emulator-5554 shell getprop`）：`ro.build.version.release=17`、`ro.build.version.sdk=37`、`ro.build.version.codename=REL`、`ro.product.cpu.abi=x86_64`。  
MuMu 6.8.23.0 本机两个实例均为 Android 15.0，`MuMuManager.exe upgrade --android_version 17` 返回 `unsupported upgrade target Android version: 17`，因此 Android 17 运行复核使用 Google 官方模拟器完成；详见 [测试报告](../../TEST_REPORT.md#android-172--api-37-复核)。

| 文件 | 内容 |
| --- | --- |
| `01_home_empty.png` | API 37 首次冷启动空态：单行玻璃胶囊、顶纱、空态卡与主按钮，边到边正常 |
| `02_settings.png` | 设置页：外观三态（跟随系统 / 浅色 / 深色）、统计 0/0/0/0、导出/导入入口 |
| `03_imported_settings.png` | 用 Android 17 系统 DocumentsUI 选中 `shouji-demo-backup.zip` 导入完成：4 篇手记、5 张照片、0 草稿 |
| `04_home_demo.png` | 导入后的首页：4 篇示例、5 张照片，玻璃胶囊与卡片渲染正常 |
| `05_home_scrolled.png` | 滚动：晚霞照片与卡片从顶部纱幕与玻璃胶囊下经过，五级金字塔模糊与透镜折射可见 |
| `06_detail_magazine.png` | 杂志感详情：标题、正文、定位行、标签与底部编辑/分享按钮 |
| `07_more_sheet.png` | 更多操作面板：`glassPanel` 底板、文字可读、删除入口；与 MuMu 上观感一致 |
| `08_filter_sheet.png` | 筛选面板：四态列表、选中项、透光模糊背景 |
| `09_location_permission.png` | API 37 的运行时权限弹窗（系统英文）：Precise / Approximate、While using the app / Don’t allow |

> 说明：在 Android 17.2 模拟器上授予定位权限后，本测试尝试用 `adb emu geo fix`（含 `-feature -GnssGrpcV1` 关闭 gRPC GNSS 的方式）注入 GPS 坐标，系统 `dumpsys location` 始终 `last location=null`，未取得 fix；应用正常回到「获取定位」状态且无崩溃。API 37 上未复测地名解析成功路径，地名解析与 `Proxy.NO_PROXY` 代理绕过的成功证据以 MuMu Android 15 实测为准。  
> 另外，本 API 37 AVD 的 ADBKeyboard 注入未生效（硬件键盘与广播限制），因此没有在该模拟器上复测中文输入/发布流程；发布、编辑、草稿、删除撤销、导出等交互在 MuMu Android 15 上完整覆盖。
