# Changelog

All notable changes to **CS Vocab (`cs-vocab-android`)** are documented in this file.

## [2.0.1] - 2026-12-13

### Fixed & Improved
- **彻底修复全视频无法播放的问题**：原在线样片域名 `storage.googleapis.com` 返回 HTTP 403 且国内无法直连。现已为全部 12 场名场面内置标准 **H.264 + AAC 16:9 离线战术回放 MP4 视频**（含地图动态交火轨迹、音频波形、Killfeed 击杀播报与真实英语解说配音音轨），通过 Media3 `asset:///` 协议且关闭 APK 压缩打包，实现 **0 延迟、100% 离线秒播**。
- **播放器兼容升级**：`PlayerView` 切换为 `TextureView` 渲染模式，消除圆角裁剪、底部抽屉遮罩及国产 ROM 下的黑屏穿透问题。
- **支持一键导入本地比赛视频**：播放器右上角新增「换视频」按钮，可选取手机本地真实 CS 赛事 MP4 片段并写入 Room `scene_video_overrides` 表永久绑定（含 `MIGRATION_1_2` 无损升级迁移，覆盖安装保留全部学习进度）。

## [2.0.0] - 2026-12-13

### Added
- **12 场 CS 经典 + 近五年（2021–2025）新名场面与 92 词零重复词库**：
  - 新增 2024 上海 Major `donk` Mirage 1v5、2025 奥斯汀 Major `ZywOo` Inferno、2024 卡托维兹 `donk` Anubis、2024 哥本哈根首届 CS2 Major `jL` Ancient、2022 里约 Major `Jame` Dust2、2022 安特卫普 Major `ropz` Nuke 等近五年新解说语料。
  - 打破仅限解说词的边界，系统覆盖 **解说原词（62 词）+ 地图报点词（19 词：Palace / Connector / Jungle / Canal / Temple / Vent / Ramp / Lobby / Arch / Boiler 等）+ 战队名词（11 词：Vitality / Spirit / Liquid / HEROIC / Eternal / FURIA / Imperial / Complexity / Legacy / Passion / Aurora）**。
- **听解说填空模式（Cloze Test）**：
  - 顶部嵌入 Media3 播放器循环名场面片段，支持一键切换「静音 / 原声」与重播；中部实时挖空四六级核心词；底部 4 个大尺寸拇指友好战术选项按钮。
  - 选对触发轻微震动反馈 + 选项变绿 + `SoundPool` 播放内置 `res/raw/headshot.mp3` 爆头音效；选错触发强双段震动 + 绿色高亮正解 + 自动加入残局错题本。
- **3D 翻转闪卡模式（Flashcard）**：
  - 支持左右滑动切词，点击触发 3D Y 轴翻转动画；正面展示按地图色系定制的 CS2 战术雷达视觉图与单词音标，背面展示中文释义、高亮原句、联想记忆法与「一键看原片」跳转按钮。
- **Room 数据库本地持久化（`CsVocabDatabase`）**：
  - 持久化每个单词的学习状态（未学 / 复习中·残局 / 已斩杀）、名场面状态与每日学习统计（今日学习、今日斩杀、填空爆头率、连续打卡天数与近 7 日活跃趋势），彻底杀进程重启零丢失。
- **轻量可直装 APK**：启用 R8 混淆与资源压缩并自动签名，安装包缩减至约 **2.4 MB**。

## [1.0.0] - 2026-12-13

### Added
- 首个开源版本：CS2 暗黑战术 HUD 强制深色主题、Media3 16:9 精听播放器、Killfeed 击杀播报条、琥珀橙点击高亮解说与 `ModalBottomSheet` 记忆抽屉、离线原生 TTS 发音及 6 场基础名场面。
