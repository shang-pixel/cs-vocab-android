# HANDOFF.md — CS 名场面背单词（`cs-vocab-android`）项目交接文档

> 最后更新：2026-12-13 · 当前版本：`v3.0.0`（`versionCode = 5`）  
> GitHub 开源仓库：https://github.com/shang-pixel/cs-vocab-android  
> 当前唯一 Release：https://github.com/shang-pixel/cs-vocab-android/releases/tag/v3.0.0 （`CS-Vocab-v3.0.0-release.apk`，2.32 MB，已签名直装）

---

## 1. 项目目标与技术栈

### 1.1 项目目标
开发一款**安卓原生（Kotlin + Jetpack Compose）**四六级背单词 App，主题为 **「CS 英语解说名场面记四六级单词」**：
- **视觉定位**：强制深色模式，采用 **Apple iOS 26 Liquid Glass 暗黑液态玻璃美学 + CS2 战术深空基因**（黑曜石底 `#060912`、随地图切换的克制径向环境光、Android 13+ AGSL `RuntimeShader` 边缘折射与微弱棱镜色散、悬浮液态玻璃胶囊底栏）。
- **核心学习闭环**：竖屏单手 3-Tab（`名场面` / `战术刷词` / `词库`），将**100% 音画文逐字对齐的 CS 官方原声英语解说视频**、**精确空降秒数**、**战场情报词卡（地图报点 & 战队名）**与 **110 个 CET-4 / CET-6 核心词汇**深度融合，通过「名场面精听 → 听解说填空 → 3D 液态玻璃闪卡 → 残局错题复盘」形成完整记忆闭环。
- **交付要求**：每次迭代均需交付**可直接下载安装的轻量已签名 APK**（本地 `releases/` + GitHub Release），并及时清理旧版本。

### 1.2 核心框架与锁定依赖（`gradle/libs.versions.toml`）
| 维度 | 选型与版本（与本机缓存完全对齐） |
|---|---|
| 语言 / 构建 | Kotlin `2.2.21` · AGP `8.13.0` · Gradle `8.14.3` · JDK `21`（`jvmTarget = 17`） |
| Android SDK | `minSdk = 26`（Android 8.0+）· `compileSdk = 36` · `targetSdk = 36` |
| UI 框架 | Jetpack Compose BOM `2025.10.01` · Material 3 · `material-icons-extended` · AGSL `RuntimeShader`（API 33+） |
| 视频播放 | AndroidX Media3 `1.8.0`（本地原片）+ 硬件加速 `WebView`（B 站 `&t=` / YouTube `&start=` 官方原声精确空降） |
| 本地持久化 | AndroidX Room `2.8.5`（`version = 2` + `MIGRATION_1_2`，兼容旧版无损升级） |
| 序列化与音频 | `kotlinx-serialization-json 1.9.0` · 原生 `TextToSpeech`（离线美式发音）· `SoundPool`（`res/raw/headshot.mp3`）· `VibratorManager` |
| 测试与工具 | JUnit `4.13.2` · `kotlinx-coroutines-test 1.10.2` · 本机 `android` CLI + Compose Preview Sidecar + `gh` CLI |

---

## 2. 本次 `v3.0.0` 已完成的全部核心工作

1. **P0-1 彻底根治「音画文 100% 逐字一致」**：
   - 通过 YouTube InnerTube 直播字幕与 B 站原片逐条核验，全面重写 `app/src/main/assets/scenes.json`（`version = 4`）：12 场官方原声名场面（7 场 2021–2025 近五年 + 5 场 2014–2018 经典涂鸦/名句），全部为真实官方英文解说员逐字原话。
   - `Models.kt` 新增 `casterName`、`startSec`、`bilibiliStartSec`；`OfficialVideoPlayer.kt` 自动拼接 B 站 `&t=` 与 YouTube `&start=` 精确空降，并增加加载超时切源提示、失败诊断浮层（重试 / 切源 / 原页）与单句重听 `replayToken`。
   - `CommentaryHighlighter.kt` 新增 `partitionSceneWords`（拆分原声逐字词与独立「战场情报词卡」）、`resolveClozeContext`（自动为情报词回退至战术例句）与 `extractFocusedContext`（多句演讲智能聚焦目标句，保证 Cloze 与闪卡背面一屏完整呈现）。
   - 全词库升级至 **110 个零重复 CET-4 / CET-6 词**（76 解说原词 + 22 地图报点词 + 12 战队名词）。
2. **P0-2 原生 Jetpack Compose 暗黑液态玻璃视觉体系重构**：
   - 新建 `ui/theme/LiquidGlass.kt`（`AmbientGlassCanvas` 动态地图光场 + `LiquidGlassSurface` Android 13+ AGSL `RuntimeShader` 边缘折射/微弱色散 + API 26–32 多层高光降级）并全面重写 `Theme.kt`。
   - `MainActivity.kt` 升级为 **iOS 26 悬浮液态玻璃胶囊底栏**（弹簧滑动高亮指示器），内容丝滑滑入底栏下方。
   - 彻底重做 `ListenScreen.kt`、`DrillScreen.kt`、`BankScreen.kt`、`WordDetailSheet.kt`、`SceneThumbnail.kt`：去除了所有生硬 1dp 线框与双底栏叠加，引入 Apple Fitness Bento 渐变进度环与 7 日胶囊柱状图。
3. **测试、视觉验收与发布**：
   - 10 项 JUnit 单测 + `lintDebug` + `assembleRelease`（零警告）全部通过；经 Android CLI Compose Preview Sidecar 5 屏渲染并逐帧审计修复所有微排版细节。
   - 产出已签名 `releases/CS-Vocab-v3.0.0-release.apk`（**2.32 MB**，`apksigner verify` v2 签名通过），更新全部截图与文档，清理旧版 `v2.1.0`。

---

## 3. 后续可迭代方向（P1 / P2）

- [ ] **真机实测 B 站与 YouTube 各场次空降偏差微调**：部分 B 站切片（如 Austin / Paris 捧杯完整版）可继续搜寻更短的 30–60 秒纯英文原声切片替换，进一步缩短加载首帧时间。
- [ ] **离线语音/单词跟读增强**：支持在单词详情抽屉与解说卡上点击逐词慢速朗读（`0.8x` 离线 TTS）与收藏自定义词单。
- [ ] **间隔重复算法（SM-2 / 艾宾浩斯复习队列）**：基于 `word_progress.updatedAtMs` 优先推送到期遗忘词条，并在词库页展示「今日待巩固」队列。

---

## 4. 重要开发约定（底线备忘）

1. **本机工具链锁定**：`JAVA_HOME=D:\AndroidDev\jdk-21\jdk-21.0.13.1+2`，`ANDROID_HOME=D:\AndroidDev\Sdk`，`GRADLE_USER_HOME=D:\AndroidDev\.gradle`，`gh` 在 `D:\AndroidDev\gh\bin\gh.exe`。不要升级到 SDK 37 或 Gradle 9.1。
2. **Compose Preview Sidecar**：服务信息位于 `D:\AndroidDev\.android\cli\sidecars\compose-preview.json`，请求必须携带 `X-Sidecar-Conversation: <conversation-id>`，保存全部代码后再调用 `/api/render`，勿与 `./gradlew` 并发执行。
3. **Room 升级底线**：当前 `version = 2`（含 `MIGRATION_1_2`）。未来新增字段/表必须编写无损 `MIGRATION_2_3`，严禁破坏覆盖安装用户的学习存档。
4. **视频源与发布洁癖**：绝不合成 AI 视频/假语音；绝不打包盗版比赛视频进 APK；每次发布新版本验证无误后，立即清理旧版 GitHub Release / Tag 与本地旧 APK。
