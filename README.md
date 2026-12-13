<div align="center">

<img src="docs/logo.svg" alt="CS Vocab Logo" width="104" height="104" />

# CS 名场面背单词 v2.1 (`cs-vocab-android`)

**CS2 暗黑战术 HUD 风格的安卓原生四六级背单词 App —— 用 CS 官方原声英语解说、地图报点与战队名把四六级核心词刻进 DNA**

Jetpack Compose · B站直连 / YouTube 官方原声视频 · Media3 本地精听 · Room 数据库持久化 · SoundPool 爆头音效 · 3D 翻转闪卡

<p>
  <a href="https://github.com/shang-pixel/cs-vocab-android/releases/download/v2.1.0/CS-Vocab-v2.1.0-release.apk">
    <img src="https://img.shields.io/badge/直接下载%20v2.1.0%20APK-2.4%20MB%20官方原声直装-DE9B35?style=for-the-badge&logo=android&logoColor=white" alt="直接下载 APK" />
  </a>
</p>

<p>
  <a href="https://github.com/shang-pixel/cs-vocab-android/releases/latest">
    <img src="https://img.shields.io/github/v/release/shang-pixel/cs-vocab-android?style=flat-square&logo=github&color=DE9B35&label=Release" alt="Latest Release" />
  </a>
  <a href="https://github.com/shang-pixel/cs-vocab-android/actions/workflows/build-android-apk.yml">
    <img src="https://img.shields.io/github/actions/workflow/status/shang-pixel/cs-vocab-android/build-android-apk.yml?style=flat-square&logo=githubactions&logoColor=white&label=Android%20CI" alt="Android CI" />
  </a>
  <img src="https://img.shields.io/badge/Android-8.0%2B%20(API%2026~36)-5D79AE?style=flat-square&logo=android&logoColor=white" alt="Android 8.0+" />
  <img src="https://img.shields.io/badge/Kotlin-2.2%20%2B%20Room%202.8-7F52FF?style=flat-square&logo=kotlin&logoColor=white" alt="Kotlin + Room" />
  <img src="https://img.shields.io/badge/Media3-ExoPlayer%201.8-5D79AE?style=flat-square&logo=android&logoColor=white" alt="Media3 ExoPlayer" />
  <a href="LICENSE">
    <img src="https://img.shields.io/github/license/shang-pixel/cs-vocab-android?style=flat-square&color=38B26E" alt="MIT License" />
  </a>
</p>

<p>
  <a href="#-直接下载安装-apk">📥 下载 APK</a> ·
  <a href="#-v20-界面预览">📱 界面预览</a> ·
  <a href="#-v20-核心功能亮点">✨ 核心功能</a> ·
  <a href="#-12-场名场面与三维度词库">🎯 12 场名场面</a> ·
  <a href="#-工程架构与持久化">🏗️ 工程架构</a> ·
  <a href="#-本地编译与自定义资源">🛠️ 本地编译</a>
</p>

</div>

---

## 📥 直接下载安装 APK

- **直链下载（推荐，仅 2.43 MB，已签名直装，支持 Android 8.0+；内置 12 场官方原声 B 站国内直连 + YouTube 官方频道双源，亦支持导入本地真视频）**：
  👉 **[CS-Vocab-v2.1.0-release.apk](https://github.com/shang-pixel/cs-vocab-android/releases/download/v2.1.0/CS-Vocab-v2.1.0-release.apk)**
- **Release 页面**：[GitHub Releases](https://github.com/shang-pixel/cs-vocab-android/releases)

---

## 📱 v2.0 界面预览

> 以下全部截图均由本机 **Android CLI Compose Preview** 直接渲染验收（390×844 dp，强制 CS2 暗黑战术 HUD）。

<table>
  <tr>
    <td align="center" width="20%">
      <img src="docs/screenshots/listen.png" alt="名场面精听" width="165" />
      <br />
      <sub><b>名场面精听</b><br />12 场速选 · Killfeed · A-B 循环</sub>
    </td>
    <td align="center" width="20%">
      <img src="docs/screenshots/drill-cloze.png" alt="听解说填空" width="165" />
      <br />
      <sub><b>听解说填空 Cloze</b><br />视频静音切换 · 爆头音效 · 震动</sub>
    </td>
    <td align="center" width="20%">
      <img src="docs/screenshots/flashcard-front.png" alt="3D 闪卡正面" width="165" />
      <br />
      <sub><b>3D 闪卡（正面）</b><br />地图雷达视觉 · 左右滑切词</sub>
    </td>
    <td align="center" width="20%">
      <img src="docs/screenshots/flashcard-back.png" alt="3D 闪卡背面" width="165" />
      <br />
      <sub><b>3D 闪卡（背面）</b><br />高亮原句 · 一键看原片</sub>
    </td>
    <td align="center" width="20%">
      <img src="docs/screenshots/bank-armory.png" alt="错题词库与每日统计" width="165" />
      <br />
      <sub><b>错题词库 · Room</b><br />每日战绩 · 7日趋势 · 3维筛选</sub>
    </td>
  </tr>
</table>

---

## ✨ v2.0 核心功能亮点

### 1. 战术刷词双模式（`DrillScreen`）
- **🎧 听解说填空模式（Cloze Test）**：
  - 上方嵌入 **Media3 (ExoPlayer)** 循环播放名场面视频，支持一键切换 **「静音 / 原声」** 与重播。
  - 中部展示挖空了四六级核心词（含时态/复数变形）的英文解说句，支持按需展开中文提示与 TTS 朗读。
  - 底部配备 **4 个大尺寸 2×2 战术选项按钮**（专攻单手拇指操作）。
  - **选对反馈**：触发轻震动反馈 + 选项变战术绿 `#38B26E` + 通过 `SoundPool` 播放 `res/raw/headshot.mp3` 爆头音效，并累计 **Killstreak 连杀徽章**（`2K DOUBLE` → `ACE`）。
  - **选错反馈**：触发较强双段震动 + 绿色高亮正确答案 + 自动将该词收入 **「残局（错题本）」**。
- **🃏 3D 翻转闪卡模式（Flashcard）**：
  - 支持**左右手势滑动切词**（带跟手位移与倾角反馈），点击卡片触发流畅的 **3D Y 轴翻转动画**。
  - **正面**：展示按地图色系定制的 CS2 战术雷达视觉截图（Mirage / Inferno / Nuke / Anubis / Ancient / Dust2 / Overpass）、大字单词、IPA 音标与离线 TTS 发音。
  - **背面**：展示中文释义、高亮目标词的解说原句、名场面联想记忆法，以及 **「一键看原片 · 精听此名场面」** 跨 Tab 跳转按钮（自动切到首页并定位至该片段开始循环播放）。

### 2. 名场面精听（`ListenScreen`）
- **16:9 固定比例 Media3 播放器**：纤细战术 HUD 进度条内嵌 CT 蓝 **A-B 片段循环**高亮段，支持 `0.75x / 1.0x / 1.25x` 三档倍速。
- **12 场名场面横向速选栏**：快速跳转 2014–2025 经典与近五年 CS2 新名场面，同时支持左右滑屏切换。
- **Killfeed 击杀播报 + 琥珀橙可点击解说**：点击任意高亮词弹出 `ModalBottomSheet` 查看音标、等级、来源维度标签（解说原词 / 地图报点 / 战队名）与联想记忆法；支持一键盲听隐藏中文译文。

### 3. Room 数据库持久化与每日战绩（`CsVocabDatabase` + `BankScreen`）
- 基于 **AndroidX Room 2.8.5** 建立 `word_progress`、`scene_progress`、`daily_study_stats`、`app_preferences` 四张本地数据表。
- 永久保存每个单词的 **未学 / 复习中（残局） / 已斩杀** 状态与每日学习指标（**今日学习、今日斩杀、填空爆头率、连续打卡天数与近 7 日活跃柱状图**），App 彻底杀进程重启进度零丢失。
- 词库支持按单词/释义/选手/地图/战队即时检索，以及「状态 × 来源维度（解说/报点/战队）× 四六级等级」三层联动过滤。

---

## 🎯 12 场名场面与三维度词库

内置 **12 场 CS 赛事名场面（含 7 场 2021–2025 近五年新解说）**，共计 **92 个零重复 CET-4 / CET-6 核心词**（`62 解说原词 + 19 地图报点词 + 11 战队名词`）：

| # | 年份 | 赛事 | 选手 · 战队 | 地图与核心报点 | 代表词汇（解说 / 报点 / 战队） |
|---:|:---:|---|---|---|---|
| 1 | 2016 | **MLG Columbus** | `coldzera` · Luminosity | Mirage · B Apartments | `liquid`(队) `apartment`(点) `desperate` `spectacular` `insane` |
| 2 | **2024** | **PW Shanghai Major** (`CS2`) | `donk` · Team Spirit | Mirage · Palace/Connector/Jungle | `spirit`(队) `heroic`(队) `palace`(点) `connector`(点) `jungle`(点) `relentless` `phenomenal` |
| 3 | **2025** | **BLAST.tv Austin Major** (`CS2`) | `ZywOo` · Team Vitality | Inferno · Balcony/Library/Arch | `vitality`(队) `balcony`(点) `library`(点) `arch`(点) `supremacy` `unprecedented` |
| 4 | **2024** | **IEM Katowice** (`CS2`) | `donk` · Team Spirit | Anubis · Canal/Temple | `canal`(点) `temple`(点) `dismantle` `aggression` `withstand` `ferocious` |
| 5 | **2024** | **PGL Copenhagen Major** (`CS2`) | `jL` · NAVI | Ancient · B Cave | `cave`(点) `eternal`(队) `conviction` `overwhelming` `defy` `skeptical` |
| 6 | **2023** | **BLAST.tv Paris Major** | `ZywOo` · Team Vitality | Nuke · Vent/Ramp | `vent`(点) `ramp`(点) `compose` `execute` `flawless` `dominant` `triumph` |
| 7 | **2022** | **IEM Rio Major** | `Jame` · Outsiders | Dust2 · Upper Tunnel/Pit | `fury`(队) `imperial`(队) `tunnel`(点) `pit`(点) `calculate` `restraint` |
| 8 | **2022** | **PGL Antwerp Major** | `ropz` · FaZe Clan | Nuke · Lobby | `lobby`(点) `complexity`(队) `unravel` `impeccable` `deadlock` `propel` |
| 9 | **2021** | **PGL Stockholm Major** | `s1mple` · NAVI | Nuke · Heaven | `anticipate` `eliminate` `precision` `verge` `claim` `legacy`(队) |
| 10 | 2018 | **ELEAGUE Boston Major** | `Skadoodle` · Cloud9 | Inferno · Boiler/Ruins | `boiler`(点) `ruin`(点) `passion`(队) `enormous` `historic` `victory` |
| 11 | 2015 | **DreamHack London** | `Happy` · EnVyUs | Inferno · Banana Alley | `alley`(点) `devastating` `consecutive` `chaos` `shatter` `momentum` |
| 12 | 2014 | **ESL One Cologne** | `olofmeister` · Fnatic | Overpass · Fountain | `fountain`(点) `aurora`(队) `consume` `hesitate` `sacrifice` `immortal` |

---

## 🏗️ 工程架构与持久化

```text
cs-vocab-android/
├── app/src/main/
│   ├── assets/scenes.json                             # 12 场名场面 + 92 个三维度四六级核心词
│   ├── res/raw/headshot.mp3                           # SoundPool 爆头提示音（支持直接替换自定义 MP3）
│   └── kotlin/com/csvocab/app/
│       ├── MainActivity.kt                            # 强制深色入口、3-Tab NavigationBar、跨页一键看原片联动
│       ├── audio/
│       │   ├── WordTtsEngine.kt                       # 离线原生 Android TextToSpeech 美式发音引擎
│       │   └── TacticalFeedback.kt                    # SoundPool (res/raw/headshot.mp3) + 轻/强分级震动
│       ├── data/
│       │   ├── Models.kt                              # HighlightScene / VocabWord / WordCategory / DailyStudyRecord
│       │   ├── VocabProgressRepository.kt             # 仓库抽象（Room 实现 + 内存测试实现）
│       │   └── local/CsVocabDatabase.kt               # Room 2.8 数据库（单词状态 + 场景状态 + 每日统计 + 偏好）
│       ├── viewmodel/VocabViewModel.kt                # 状态机（即时响应 + 异步落库 + 7日趋势/连续打卡计算）
│       └── ui/
│           ├── theme/Theme.kt                         # CS2 暗黑 HUD 配色与通用徽章
│           ├── components/
│           │   ├── CommentaryHighlighter.kt           # 全词边界高亮 + Cloze 挖空文本构建器
│           │   ├── SceneArtwork.kt                    # 7 大竞技地图专属战术雷达视觉截图画布
│           │   └── WordDetailSheet.kt                 # 单词联想记忆 ModalBottomSheet
│           ├── listen/ListenScreen.kt                 # Tab 1: 16:9 Media3 + 12 场速选条 + Killfeed + 解说精听
│           ├── drill/DrillScreen.kt                   # Tab 2: 听解说填空（视频+爆头音效）+ 3D 翻转闪卡
│           ├── bank/BankScreen.kt                     # Tab 3: Room 每日战绩/7日柱状图 + 三维检索词库
│           └── preview/AppPreviews.kt                 # 5 屏 Jetpack Compose 预览验收配置
└── app/src/test/kotlin/com/csvocab/app/               # JUnit 4 单测（词库完整性 / Cloze 挖空 / 持久化冷启恢复）
```

---

## 🛠️ 本地编译与自定义资源

- **替换真实赛事视频**：修改 [`app/src/main/assets/scenes.json`](app/src/main/assets/scenes.json) 中的 `videoUrl`（支持远程 MP4/HLS 或本地 `android.resource://com.csvocab.app/raw/<clip_name>`）。
- **替换自定义爆头音效**：直接覆盖 [`app/src/main/res/raw/headshot.mp3`](app/src/main/res/raw/headshot.mp3) 即可，无需修改任何 Kotlin 代码。
- **常用命令**：

```bash
# 运行全部 JVM 单元测试（含 12 场 / 92 词高亮与挖空校验 + 冷启动恢复测试）
./gradlew :app:testDebugUnitTest

# 编译轻量可直装 Release APK（~2.4 MB，位于 app/build/outputs/apk/release/app-release.apk）
./gradlew :app:assembleRelease

# 通过本机 Android CLI 一键部署到真机 / 模拟器
android run
```

---

## 📄 开源协议

基于 [MIT License](LICENSE) 开源。欢迎 Star、Fork 或提交 PR 补充更多 CS2 名场面、地图报点与战队词条！
