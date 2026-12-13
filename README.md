<div align="center">

<img src="docs/logo.svg" alt="CS Vocab Logo" width="104" height="104" />

# CS 名场面背单词 (`cs-vocab-android`)

**CS2 暗黑战术 HUD 风格的安卓原生四六级背单词 App —— 用 CS 经典英语解说名场面把四六级核心词刻进 DNA**

Jetpack Compose · AndroidX Media3 (ExoPlayer) · 强制深色战术 HUD · 离线 TTS 发音 · A-B 片段精听循环

<p>
  <a href="https://github.com/shang-pixel/cs-vocab-android/releases/latest">
    <img src="https://img.shields.io/github/v/release/shang-pixel/cs-vocab-android?style=flat-square&logo=android&logoColor=white&color=DE9B35&label=Download%20APK" alt="Latest Release" />
  </a>
  <a href="https://github.com/shang-pixel/cs-vocab-android/actions/workflows/build-android-apk.yml">
    <img src="https://img.shields.io/github/actions/workflow/status/shang-pixel/cs-vocab-android/build-android-apk.yml?style=flat-square&logo=githubactions&logoColor=white&label=Android%20CI" alt="Android CI" />
  </a>
  <img src="https://img.shields.io/badge/Android-8.0%2B%20(API%2026~36)-5D79AE?style=flat-square&logo=android&logoColor=white" alt="Android 8.0+" />
  <img src="https://img.shields.io/badge/Kotlin-2.2-7F52FF?style=flat-square&logo=kotlin&logoColor=white" alt="Kotlin 2.2" />
  <img src="https://img.shields.io/badge/Jetpack%20Compose-Material%203-DE9B35?style=flat-square&logo=jetpackcompose&logoColor=black" alt="Jetpack Compose" />
  <img src="https://img.shields.io/badge/Media3-ExoPlayer%201.8-5D79AE?style=flat-square" alt="Media3 ExoPlayer" />
  <a href="LICENSE">
    <img src="https://img.shields.io/github/license/shang-pixel/cs-vocab-android?style=flat-square&color=4CAF7D" alt="MIT License" />
  </a>
</p>

<p>
  <a href="#-界面预览">📱 界面预览</a> ·
  <a href="#-核心功能亮点">✨ 核心功能</a> ·
  <a href="#-内置名场面词库">🎯 内置名场面</a> ·
  <a href="#-替换真实赛事视频片段">🎬 替换真视频</a> ·
  <a href="#-工程架构">🏗️ 工程架构</a> ·
  <a href="#-本地编译与运行">🛠️ 本地编译</a>
</p>

</div>

---

## 📖 项目简介

**CS 名场面背单词（`cs-vocab-android`）** 是一款完全基于 **Kotlin + Jetpack Compose + AndroidX Media3** 构建的安卓原生背单词应用。应用强制采用 **CS2 暗黑战术 HUD** 视觉语言（背景 `#12151A`、卡片 `#1B2028`、琥珀橙高亮 `#DE9B35`、CT 蓝辅助 `#5D79AE`），专为竖屏单手操作设计，将 CS 电竞史上最燃的英语解说语境与大学英语四六级（CET-4 / CET-6）高频核心词深度结合。

---

## 📱 界面预览

> 以下截图均由本机 **Android CLI Compose Preview** 直接渲染生成（390×844 dp，CS2 强制深色 HUD）。

<table>
  <tr>
    <td align="center" width="25%">
      <img src="docs/screenshots/listen.png" alt="名场面精听页" width="205" />
      <br />
      <sub><b>名场面精听（Tab 1）</b><br />16:9 Media3 · A-B 循环 · Killfeed</sub>
    </td>
    <td align="center" width="25%">
      <img src="docs/screenshots/word-sheet.png" alt="单词联想记忆抽屉" width="205" />
      <br />
      <sub><b>名场面联想记忆抽屉</b><br />IPA 音标 · TTS 发音 · 词根+画面</sub>
    </td>
    <td align="center" width="25%">
      <img src="docs/screenshots/drill-quiz.png" alt="战术刷词页" width="205" />
      <br />
      <sub><b>战术刷词（Tab 2）</b><br />盲狙四选一 · 翻卡精刷 · 连杀</sub>
    </td>
    <td align="center" width="25%">
      <img src="docs/screenshots/bank-armory.png" alt="错题与词库页" width="205" />
      <br />
      <sub><b>错题 / 词库（Tab 3）</b><br />斩杀率统计 · 检索 · 跳转原片段</sub>
    </td>
  </tr>
</table>

---

## ✨ 核心功能亮点

### 1. 首页：名场面精听（`ListenScreen`）
- **16:9 Media3 (ExoPlayer) 战术播放器**：内置播放/暂停、定制纤细 HUD 进度条拖动、**CT 蓝 A-B 片段循环**与 `0.75x / 1.0x / 1.25x` 三档倍速切换；跨 Tab 切换自动保留播放进度，切出前台自动暂停。
- **Killfeed（击杀播报）信息条**：还原 CS2 击杀播报排版（`选手 [武器] 🎯 地图`），边框颜色随掌握状态实时切换（未交火红 / 已斩杀琥珀橙 / 残局 CT 蓝）。
- **琥珀橙可点击高亮解说**：基于 Compose 现代 `LinkAnnotation.Clickable` 引擎，自动识别原句中的四六级词汇及其时态/复数变形；支持一键切换**盲听隐藏译文**与整句离线朗读。
- **底部单词抽屉（`ModalBottomSheet`）**：点击任意橙色高亮词即弹出详情抽屉，展示音标、CET-4/6 等级、中文释义、**名场面联想记忆法**、战局例句跟读以及单卡「斩杀 / 残局」标记。
- **底部悬浮战术操作栏**：支持**左右手势滑动**或点击按钮切换上/下一个名场面，一键标记整场「斩杀（已掌握）」或「残局（需复习）」。

### 2. 战术刷词（`DrillScreen`）
- **双模式自由切换**：
  - **翻卡精刷**：点击翻面查看释义、词根联想与来源名场面，支持左右滑动切词与「斩杀 / 残局」标记。
  - **盲狙四选一**：四选一爆头速测，答对自动记「斩杀」并累计 **Killstreak 连杀徽章**（`2K DOUBLE` → `3K TRIPLE` → `4K QUADRA` → `ACE`），答错自动收入「残局错题」。
- **精准筛选**：支持「残局优先 / CET-4 / CET-6」三种卡组过滤，并可从任意词卡直接跳转回对应的名场面视频精听。

### 3. 错题 / 词库（`BankScreen`）
- **战绩统计 HUD 面板**：直观展示总体词汇斩杀率以及 CET-4 / CET-6 分项掌握进度条。
- **多维检索与筛选**：支持按英文单词、中文释义、选手 ID 或地图名称实时搜索，搭配「残局错题 / 全部词库 / 已斩杀」与「CET-4 / CET-6」双层过滤。
- **离线原生发音（`WordTtsEngine`）**：调用系统原生 Android `TextToSpeech`（US English），离线即可随时点按发音。

---

## 🎯 内置名场面词库

当前内置 **6 场 CS Major 传奇名场面**、**40 个零重复 CET-4 / CET-6 核心词汇**（`app/src/main/assets/scenes.json`）：

| # | 赛事 | 选手 · 战队 | 地图 | 武器 | 涵盖四六级核心词 |
|---|---|---|---|---|---|
| 1 | **MLG Columbus 2016** | `coldzera` · Luminosity | Mirage | AWP | `desperate`, `absolutely`, `incredible`, `spectacular`, `tournament`, `insane` |
| 2 | **ELEAGUE Major Boston 2018** | `Skadoodle` · Cloud9 | Inferno | AWP | `calm`, `enormous`, `pressure`, `achieve`, `historic`, `victory` |
| 3 | **PGL Major Stockholm 2021** | `s1mple` · NAVI | Nuke | AWP | `anticipate`, `eliminate`, `precision`, `verge`, `claim`, `performance`, `legacy` |
| 4 | **ESL One Cologne 2014** | `olofmeister` · Fnatic | Overpass | DEFUSE | `consume`, `hesitate`, `extraordinary`, `courage`, `sacrifice`, `critical`, `immortal` |
| 5 | **DreamHack Open London 2015** | `Happy` · EnVyUs | Inferno | DEAGLE | `devastating`, `sequence`, `consecutive`, `chaos`, `shatter`, `momentum`, `astonishing` |
| 6 | **BLAST.tv Paris Major 2023** | `ZywOo` · Vitality | Nuke | AWP | `compose`, `execute`, `flawless`, `dominant`, `witness`, `triumph`, `era` |

> **版权说明**：开源仓库中默认配置的 `videoUrl` 为 Google 公开测试样片，英文解说文本均为据经典赛事改编的学习用语料（非逐字稿）。请按下方说明替换为个人合法获取的赛事剪辑片段。

---

## 🎬 替换真实赛事视频片段

你可以通过两种方式接入自己的 CS 名场面 MP4 片段（`Media3 ExoPlayer` 原生无缝支持）：

1. **远程直链**：直接修改 [`app/src/main/assets/scenes.json`](app/src/main/assets/scenes.json) 中的 `videoUrl`（支持 `https://` MP4/HLS）以及对应的 `loopStartMs` / `loopEndMs`（毫秒）。
2. **本地离线打包**：将剪辑好的 MP4 放入 `app/src/main/res/raw/`（如 `coldzera_mirage.mp4`），然后将 `videoUrl` 改为：
   ```text
   android.resource://com.csvocab.app/raw/coldzera_mirage
   ```

---

## 🏗️ 工程架构

```text
cs-vocab-android/
├── app/src/main/
│   ├── assets/scenes.json                        # 内置 6 场 CS 名场面 + 40 个四六级核心词
│   ├── res/drawable/ic_launcher_*.xml            # CS2 战术准星自适应图标
│   └── kotlin/com/csvocab/app/
│       ├── MainActivity.kt                       # 强制深色入口、3-Tab NavigationBar 与 Media3 生命周期
│       ├── audio/WordTtsEngine.kt                # 原生离线英语 TTS 发音引擎
│       ├── data/
│       │   ├── Models.kt                         # HighlightScene / VocabWord / StudyStats 数据模型
│       │   └── ProgressStore.kt                  # SharedPreferences 进度持久化接口与实现
│       ├── viewmodel/VocabViewModel.kt           # 纯 Kotlin VocabStateHolder 状态机与 ViewModel
│       └── ui/
│           ├── theme/Theme.kt                    # CS2 暗黑战术 HUD 配色与通用组件
│           ├── components/
│           │   ├── CommentaryHighlighter.kt      # 全词边界/词形匹配 + LinkAnnotation.Clickable 高亮
│           │   └── WordDetailSheet.kt            # 单词音标与名场面联想记忆 ModalBottomSheet
│           ├── listen/ListenScreen.kt            # Tab 1: 16:9 Media3 播放器 + Killfeed + 精听解说
│           ├── drill/DrillScreen.kt              # Tab 2: 翻卡精刷 + 盲狙四选一 + 连杀系统
│           ├── bank/BankScreen.kt                # Tab 3: 斩杀率统计 + 检索 + 错题词库
│           └── preview/AppPreviews.kt            # Compose Preview 多屏视觉验收配置
├── app/src/test/kotlin/com/csvocab/app/          # JUnit 4 单元测试（词库完整性 / 高亮引擎 / 状态机）
├── docs/                                         # Logo SVG 与 Compose Preview 渲染截图
└── .github/workflows/build-android-apk.yml       # GitHub Actions 自动单测、Lint 与 APK 构建
```

---

## 🛠️ 本地编译与运行

### 环境要求
- **JDK 17+**（推荐 JDK 21）
- **Android SDK Platform 36**（`minSdk 26` / `targetSdk 36`）
- **Gradle 8.14.3**（已内置 Gradle Wrapper）

### 常用命令

```bash
# 1. 运行全部 JVM 单元测试（含 scenes.json 完整性与高亮命中校验）
./gradlew :app:testDebugUnitTest

# 2. 运行 Android Lint 静态检查
./gradlew :app:lintDebug

# 3. 编译 Debug APK（输出位于 app/build/outputs/apk/debug/app-debug.apk）
./gradlew :app:assembleDebug

# 4. 连接已开启 USB 调试的安卓设备 / 模拟器并一键启动（Android CLI）
android run
```

---

## 📄 开源协议

本项目基于 [MIT License](LICENSE) 开源。欢迎 Star、Fork 或提交 PR 补充更多 CS 经典名场面与四六级词库！
