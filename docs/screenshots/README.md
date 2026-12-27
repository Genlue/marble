# 截图索引

全部为最终 release 构建（`com.shouji.notes` v1.0.0，R8）在 MuMu Android 15（API 35）模拟器上的真实截图，1080 × 1920，无后期合成；示例数据由 `samples/marble-demo-backup.zip` 导入。`01`、`02`、`16`、`17` 等在图标微调后重新拍摄；`26` 取自同一最终构建的调试包（仅包名不同）。

> **Android 17.2 / API 37 复核截图**另见 [`android17/README.md`](android17/README.md)：同一份 release APK 在官方 Android 17.2 Google APIs x86_64 镜像 + Android Emulator 37.4.5 上运行，含冷启动空态、设置、导入示例备份、滚动顶纱、详情、更多/筛选玻璃面板与定位权限弹窗。MuMu 6.8.23.0 目前仅支持到 Android 15，无法建立 Android 17 实例。
>
> **2026-12-27 修复回归截图**另见 [`fix-20261227/README.md`](fix-20261227/README.md)：标题提炼优化、改标题等底部面板随输入法上移、搜索页避让、筛选胶囊展开动画、首页按月归档与分页加载。

| 文件 | 内容 |
| --- | --- |
| `01_home.png` | 首页：单行玻璃胶囊、金字塔顶纱、日期与主张、4 篇示例统计、晚霞卡片开头 |
| `02_home_scrolled_pyramid_blur.png` | 首页滚动：卡片/照片穿过顶部纱幕与玻璃胶囊，清晰可见折射、模糊与提亮 |
| `03_home_journal_postcard.png` | 首页中段：手账拼贴卡片（胶带、拍立得、+1）与明信片卡片；顶部 blur 覆盖胶带 |
| `04_filter_sheet_glass.png` | 筛选底部面板：GlassUI `glassPanel` 真实模糊背景、可读标题与说明、选中态 |
| `10_detail_quote.png` | 留白札记：纯文字「什么也不做的午后」+ 标签 + 定位行 |
| `11_detail_postcard.png` | 明信片：「清晨的山雾」满幅裁切、邮戳、底部渐变压字、海盐蓝强调色 |
| `12_detail_journal.png` | 手账拼贴：「拿铁配可颂」双拍立得 + 胶带、+1、收藏实心心形 |
| `13_detail_magazine.png` | 杂志感：「下班路上的粉橘色晚霞」大图、衬线大标题、定位行 |
| `14_detail_more_sheet_glass.png` | 更多操作面板：最终版液态玻璃底板，副标题可读；删除入口 |
| `15_search_results.png` | 搜索「晚霞」：2 篇结果，命中片段、标签、定位行 |
| `16_settings.png` | 设置顶部：外观三态、数据统计、备份/导入入口 |
| `17_settings_about.png` | 设置关于：更新后的隐私与玻璃说明（含云备份关闭、忽略代理、抗锯齿细边原因） |
| `18_settings_dark.png` | 深色设置：暖墨底、深色玻璃、选中的深色块用深墨字 |
| `19_home_dark.png` | 深色首页：暖墨画布 + 晚霞照片 + 深色玻璃胶囊 |
| `20_confirm_sheet_glass.png` | 清空全部确认面板：真实玻璃底板、数量提示、可读的警示正文、深红主按钮 |
| `21_location_permission.png` | 首次请求定位时的系统运行时权限弹窗（精确/大致，仅使用期间） |
| `22_composer_location_glass.png` | 编辑页：定位条已解析为「大连市 · 长海县」（简体），更新/清除控件，照片与文字入口，单行玻璃胶囊 |
| `23_editor_live_insight.png` | 编辑页下半：实时「手记会这样读」——标题「楼下的小路亮晶晶的」、温暖、#雨 #回家、留白札记·玫瑰茶 |
| `24_preview_quote.png` | 成稿预览：留白札记版式，可换版式 / 收进手记 |
| `26_image_viewer.png` | 全屏大图：黑底 Fit（无占位渐变渗漏）、计数、关闭按钮、手势提示 |

## 其它过程预览（非最终构建，位于 `reference/screens/`）

- `54_preview_multi_magazine.png`、`55_preview_multi_postcard.png`、`56_preview_multi_journal.png`：三图时预览的三种版式（旧版有 bloom 白边，仅作功能过程记录，不用于交付展示）。
- `63_exit_prompt_glass.png`：新笔记退出确认（玻璃）；文字对比度已在最终版进一步加深。
- `62_crop_cta.png`、`62_crop_top.png`：白边修复后主按钮 / 顶部胶囊边缘的像素裁剪对照。
- `reference/screens/28_home_two_notes_scrolled_cta.png`：修复前 CTA 边缘像素检查样本。

> 截图中的「大连市 · 长海县」来自模拟器最后一次定位缓存（约 39.2373, 123.1500）；仅是演示位置，不代表真实用户数据。
