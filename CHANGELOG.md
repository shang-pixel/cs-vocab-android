# Changelog

## [3.0.0] - 2026-12-13

- **彻底根治音画文不一致：12 场官方原声逐字对齐 + 精确空降秒数**：
  - 全面重写 `assets/scenes.json`（`version = 4`），12 场名场面全部核验真实官方英文直播解说逐字稿（Austin Major 2025、Shanghai Major 2024、Copenhagen Major 2024、Paris Major 2023、BLAST Fall Final 2022、Stockholm Major 2021、EPL S13 2021、Boston Major 2018、Cologne 2016 s1mple、Columbus 2016 coldzera、London 2015 Happy、Cologne 2014 olofmeister）。
  - 为每场名场面新增 `casterName`（官方解说员）、`startSec` 与 `bilibiliStartSec`；`OfficialVideoPlayer` 自动携带 B 站 `&t=` 与 YouTube `&start=` 精确空降高光句起点，并新增加载超时提示与一键重试/切源诊断浮层。
  - 原声解说正文保持 100% 忠实不篡改，地图报点词与战队拓展词在首页独立呈现为「战场情报词卡」，全库扩展至 **110 个零重复 CET-4 / CET-6 核心词**（76 解说原词 + 22 地图报点词 + 12 战队名词）。
- **Apple iOS 26 Liquid Glass 暗黑液态玻璃视觉重构**：
  - 新增原生 Jetpack Compose 液态玻璃引擎 `ui/theme/LiquidGlass.kt`：内置随地图切换的深空径向环境光画布 `AmbientGlassCanvas`、Android 13+（API 33+）AGSL `RuntimeShader` 边缘折射与微弱棱镜色散光边，以及 API 26–32 多层镜面高光降级。
  - 彻底清除粗糙 1dp 彩色线框与厚重双底栏叠加：全局升级为 **iOS 26 悬浮液态玻璃胶囊底栏（弹簧滑动高亮）**；首页重构为沉浸圆角视频 + 极简无框元数据行 + 杂志级原声解说卡；战术刷词升级为玻璃分段器 + 智能聚焦目标句（一屏完整呈现 2×2 玻璃选项与 3D 闪卡背面全套记忆卡片）；词库页升级为 **Apple Fitness Bento 渐变进度环 + 7 日胶囊柱状图**。
- **质量验证与体积优化**：
  - 10 项 JUnit 单元测试与 `lintDebug` 零警告全部通过；经 Android CLI Compose Preview Sidecar 5 屏逐帧视觉验收；R8 混淆压缩后已签名 Release APK 仅 **2.32 MB**（Room `version = 2` 无损覆盖升级）。

## [2.1.0] - 2026-12-13

- 全面接入 12 场真实官方原声赛事视频（移除 AI 合成视频与 AI 雷达图），支持 B 站国内直连、YouTube 官方源与本地 MP4 三源切换，Room 本地持久化每日学习统计与 7 日趋势。
