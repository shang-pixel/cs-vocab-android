# Changelog

All notable changes to **CS Vocab (`cs-vocab-android`)** are documented in this file.

## [1.0.0] - 2026-12-13

### Added
- **CS2 暗黑战术 HUD 强制深色主题**：精准还原 `#12151A` 深色背景、`#1B2028` 战术卡片、`#DE9B35` 琥珀橙高亮与 `#5D79AE` CT 蓝辅助色，配合竖屏单手 3-Tab `NavigationBar`。
- **名场面精听（Tab 1）**：
  - 16:9 固定比例 **AndroidX Media3 (ExoPlayer)** 视频播放器，支持播放/暂停、纤细战术 HUD 进度条拖动、CT 蓝 **A-B 片段循环**与 `0.75x / 1.0x / 1.25x` 倍速切换。
  - **Killfeed（击杀播报）** 信息条，实时联动赛事、选手、武器、地图与掌握状态边框色。
  - 英文解说原句使用现代 Compose `LinkAnnotation.Clickable` 将四六级核心词（含时态/复数变形）琥珀橙高亮，点击弹出 `ModalBottomSheet` 展示国际音标、CET-4/6 等级、中文释义、**名场面联想记忆法**与例句跟读。
  - 支持盲听模式（一键隐藏/显示中文译文）、左右手势滑动切换名场面与悬浮「斩杀 / 残局」双态操作栏。
- **战术刷词（Tab 2）**：支持「翻卡精刷」与「盲狙四选一」双刷词模式、残局优先 / CET-4 / CET-6 筛选与连杀徽章（`2K DOUBLE` ~ `ACE`）。
- **错题/词库（Tab 3）**：内置词汇斩杀率 HUD 统计卡（四级/六级分项进度条）、实时关键词检索（词形/释义/选手/地图）、状态与等级双维度过滤，并支持从词卡一键跳转至原名场面精听。
- **离线原生发音**：集成 Android `TextToSpeech`（美式英语），支持单词、例句与整句解说一键离线朗读。
- **内置 6 场 CS Major 经典名场面与 40 个四六级核心词**（`assets/scenes.json`）与完整 JUnit 单元测试校验。
