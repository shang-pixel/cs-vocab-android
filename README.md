<div align="center">

<img src="docs/logo.svg" alt="CS Vocab Logo" width="104" height="104" />

# CS 名场面背单词 v3.0 (`cs-vocab-android`)

**Apple iOS 26 Liquid Glass 暗黑液态玻璃美学 × CS 官方原声逐字英语解说四六级背单词 App**

Jetpack Compose · Android 13+ AGSL 液态玻璃边缘折射 · 100% 音画文逐字对齐 · B站/YouTube 精确空降秒数 · Media3 本地精听 · Room 本地持久化 · SoundPool 爆头音效

<p>
  <a href="https://github.com/shang-pixel/cs-vocab-android/releases/download/v3.0.0/CS-Vocab-v3.0.0-release.apk">
    <img src="https://img.shields.io/badge/直接下载%20v3.0.0%20APK-2.32%20MB%20Liquid%20Glass%20直装-E5A93B?style=for-the-badge&logo=android&logoColor=white" alt="直接下载 APK" />
  </a>
</p>

<p>
  <a href="https://github.com/shang-pixel/cs-vocab-android/releases/latest">
    <img src="https://img.shields.io/github/v/release/shang-pixel/cs-vocab-android?style=flat-square&logo=github&color=E5A93B&label=Release" alt="Latest Release" />
  </a>
  <a href="https://github.com/shang-pixel/cs-vocab-android/actions/workflows/build-android-apk.yml">
    <img src="https://img.shields.io/github/actions/workflow/status/shang-pixel/cs-vocab-android/build-android-apk.yml?style=flat-square&logo=githubactions&logoColor=white&label=Android%20CI" alt="Android CI" />
  </a>
  <img src="https://img.shields.io/badge/Android-8.0%2B%20(API%2026~36)-6BA5FF?style=flat-square&logo=android&logoColor=white" alt="Android 8.0+" />
  <img src="https://img.shields.io/badge/Kotlin-2.2%20%2B%20Room%202.8-7F52FF?style=flat-square&logo=kotlin&logoColor=white" alt="Kotlin + Room" />
  <img src="https://img.shields.io/badge/Liquid%20Glass-AGSL%20Shader-34D37B?style=flat-square&logo=android&logoColor=white" alt="AGSL Liquid Glass" />
  <a href="LICENSE">
    <img src="https://img.shields.io/github/license/shang-pixel/cs-vocab-android?style=flat-square&color=34D37B" alt="MIT License" />
  </a>
</p>

<p>
  <a href="#-直接下载安装-apk">📥 下载 APK</a> ·
  <a href="#-v30-liquid-glass-界面预览">📱 界面预览</a> ·
  <a href="#-v30-核心升级亮点">✨ 核心升级</a> ·
  <a href="#-12-场官方原声逐字名场面与-110-词库">🎯 12 场原声名场面</a> ·
  <a href="#-工程架构">🏗️ 工程架构</a> ·
  <a href="#-本地编译">🛠️ 本地编译</a>
</p>

</div>

---

## 📥 直接下载安装 APK

- **直链下载（推荐，仅 2.32 MB，v2 已签名直装，支持 Android 8.0+；内置 12 场 100% 原声逐字对齐的 B 站国内直连 + YouTube 官方双源，亦支持导入本地 MP4）**：
  👉 **[CS-Vocab-v3.0.0-release.apk](https://github.com/shang-pixel/cs-vocab-android/releases/download/v3.0.0/CS-Vocab-v3.0.0-release.apk)**
- **Release 页面**：[GitHub Releases](https://github.com/shang-pixel/cs-vocab-android/releases)

---

## 📱 v3.0 Liquid Glass 界面预览

> 以下全部截图均由本机 **Android CLI Compose Preview Sidecar** 直接渲染验收（390×844 dp，Apple iOS 26 暗黑液态玻璃体系）。

<table>
  <tr>
    <td align="center" width="20%">
      <img src="docs/screenshots/listen.png" alt="名场面精听" width="165" />
      <br />
      <sub><b>名场面精听</b><br />精确空降秒数 · 逐字原声解说</sub>
    </td>
    <td align="center" width="20%">
      <img src="docs/screenshots/drill-cloze.png" alt="听解说填空" width="165" />
      <br />
      <sub><b>听解说填空 Cloze</b><br />一屏四键玻璃按键 · 爆头音效</sub>
    </td>
    <td align="center" width="20%">
      <img src="docs/screenshots/flashcard-front.png" alt="3D 闪卡正面" width="165" />
      <br />
      <sub><b>3D 液态玻璃闪卡（正）</b><br />无界赛事封面 · 3D Y轴翻转</sub>
    </td>
    <td align="center" width="20%">
      <img src="docs/screenshots/flashcard-back.png" alt="3D 闪卡背面" width="165" />
      <br />
      <sub><b>3D 液态玻璃闪卡（背）</b><br />高亮原句 · 速记 · 一键看原片</sub>
    </td>
    <td align="center" width="20%">
      <img src="docs/screenshots/bank-armory.png" alt="错题词库与每日统计" width="165" />
      <br />
      <sub><b>错题词库 · Bento</b><br />Apple 进度环 · 7日趋势 · Room</sub>
    </td>
  </tr>
</table>

---

## ✨ v3.0 核心升级亮点

### 1. 彻底实现「音、画、文 100% 原声逐字对齐」
- **全部 12 场名场面均基于真实官方英文解说直播字幕逐字核验**（覆盖 Machine & SPUNJ、Scrawny & Launders、James Bardolph & DDK、Semmler、Anders），杜绝编造语料与音频脱节。
- **精确空降秒数（`startSec` / `bilibiliStartSec`）**：B 站（`&t=`）与 YouTube（`&start=`）双源均自动空降至目标高光解说句开头，点开即听原汁原味的解说原句；并内置超时/失败诊断浮层，一键重试或秒切备用源。
- **原声忠实 + 独立「战场情报词卡」**：76 个解说核心词 + 7 个原声自带的报点/战队词直接在英文解说正文中高亮呈现；其余 27 个地图报点与战队拓展词作为独立「战场情报词卡」展示，既不篡改一句原声，又完整涵盖 **110 个零重复 CET-4 / CET-6 核心词汇**。

### 2. 原生 Jetpack Compose 暗黑液态玻璃视觉体系（`LiquidGlass.kt`）
- **动态地图环境光画布（`AmbientGlassCanvas`）**：按当前名场面所属地图（Inferno / Mirage / Nuke / Cache / Overpass）在深空黑曜石底色 `#060912` 后渲染克制的径向氛围光，赋予前景玻璃真实透光感与空间景深。
- **Android 13+ AGSL `RuntimeShader` 边缘折光与棱镜色散**：边缘频带模拟真实凸透镜高光唇边与微弱青/琥珀色散，同时保持内部文字 100% 锐利不糊字；API 26–32 与预览态自动无损降级为多层镜面高光玻璃。
- **全面去线框化与悬浮底栏**：彻底告别密集 1dp 彩色框线；底部升级为 iOS 26 风格**悬浮液态玻璃胶囊底栏（带弹簧滑动高亮指示器）**；词库页升级为 **Apple Fitness Bento 风格渐变进度环 + 7 日胶囊柱状图**；听解说填空与 3D 闪卡智能聚焦目标句，一屏直达全部操作无需繁琐滚动。

### 3. 完整闭环学习与 Room 本地持久化
- **听解说填空（Cloze Test）**：顶部原声视频（原声/静音快切）+ 中部精准挖空原句 + 2×2 立体玻璃大按钮，答对触发轻震动 + 翡翠光晕 + `SoundPool` 播放 `headshot.mp3` 爆头音与连杀徽章；答错双段强震动并自动记入残局错题本。
- **Room 2.8.5 无损持久化**：保留全部旧版用户进度（数据库 `version = 2` 完全兼容覆盖升级），离线保存词条状态、每日学习量、填空爆头率、连续打卡天数与本地 MP4 绑定。

---

## 🎯 12 场官方原声逐字名场面与 110 词库

| # | 年份 | 赛事 | 选手 · 战队 | 官方解说员 | 空降 | 代表原声与战场词汇 |
|---:|:---:|---|---|---|:---:|---|
| 1 | **2025** | **BLAST.tv Austin Major** (`CS2`) | `ZywOo` · Team Vitality | Machine & SPUNJ | `1:38` | `flawless` `poetic` `anatomy` `vitality` `evolution` `underway` `destiny` `seize` `balcony` `arch` |
| 2 | **2024** | **PW Shanghai Major** (`CS2`) | `donk` · Team Spirit | Scrawny & Launders | `0:05` | `spirit` `heroic` `silence` `target` `prove` `nuisance` `unbelievable` `palace` `connector` `jungle` |
| 3 | **2024** | **PGL Copenhagen Major** (`CS2`) | `jL` · NAVI | Scrawny & Launders | `0:09` | `achievement` `spire` `kingdom` `arise` `gamble` `mold` `vindication` `propel` `etch` `eternal` `cave` |
| 4 | **2023** | **BLAST.tv Paris Major** | `ZywOo` · Team Vitality | Scrawny & Launders | `0:06` | `attend` `decorate` `soil` `witness` `greatness` `record` `vent` `lobby` |
| 5 | **2022** | **BLAST Premier Fall Final** | `cadiaN` · HEROIC | Scrawny & Launders | `0:04` | `claim` `creep` `lurk` `sliver` `absolute` `century` `captain` `monster` `market` `fury` |
| 6 | **2021** | **PGL Stockholm Major** | `s1mple` · NAVI | Machine & SPUNJ | `0:39` | `lifelong` `constellation` `undefeated` `celebrate` `champion` `heaven` `legacy` |
| 7 | **2021** | **ESL Pro League S13** | `cadiaN` · HEROIC | Machine & SPUNJ | `0:10` | `nervous` `league` `career` `ramp` `animal` `complexity` `tunnel` |
| 8 | 2018 | **ELEAGUE Boston Major** | `Stewie2k` · Cloud9 | James Bardolph & DDK | `0:11` | `rotation` `pyramid` `clay` `overtime` `boiler` `ruin` `passion` |
| 9 | 2016 | **ESL One Cologne** | `s1mple` · Team Liquid | James Bardolph & DDK | `0:03` | `casually` `serious` `allow` `assassin` `absolutely` `liquid` `question` `warehouse` `imperial` |
| 10 | 2016 | **MLG Columbus** | `coldzera` · Luminosity | DDK & James Bardolph | `0:05` | `pressure` `utility` `luminosity` `unthinkable` `scene` `apartment` `pit` |
| 11 | 2015 | **DreamHack Open London** | `Happy` · EnVyUs | Semmler | `0:07` | `scared` `corner` `worthy` `sacrifice` `history` `doubt` `ridiculous` `performance` `alley` `canal` |
| 12 | 2014 | **ESL One Cologne** | `olofmeister` · Fnatic | Anders & Semmler | `0:11` | `desperate` `flame` `control` `nerve` `situation` `fountain` `aurora` `temple` |

---

## 🏗️ 工程架构

```text
cs-vocab-android/
├── app/src/main/
│   ├── assets/scenes.json                             # 12 场逐字原声名场面 + 110 个四六级核心词（v4）
│   ├── res/raw/headshot.mp3                           # SoundPool 爆头提示音
│   └── kotlin/com/csvocab/app/
│       ├── MainActivity.kt                            # AmbientGlassCanvas + iOS 26 悬浮液态玻璃胶囊底栏
│       ├── audio/
│       │   ├── WordTtsEngine.kt                       # 离线原生 Android TextToSpeech 美式发音
│       │   └── TacticalFeedback.kt                    # SoundPool + 分级触觉震动
│       ├── data/
│       │   ├── Models.kt                              # HighlightScene (含 casterName / startSec) / VocabWord
│       │   ├── VocabProgressRepository.kt             # Room 持久化仓库 + 内存测试实现
│       │   └── local/CsVocabDatabase.kt               # Room 2.8.5 (version = 2, 无损迁移)
│       ├── viewmodel/VocabViewModel.kt                # 状态机（即时响应 + 异步落库 + 7日趋势）
│       └── ui/
│           ├── theme/
│           │   ├── Theme.kt                           # 暗黑液态玻璃设计令牌 + 无框柔光徽章
│           │   └── LiquidGlass.kt                     # AGSL RuntimeShader 边缘折射引擎 + 动态地图光场
│           ├── components/
│           │   ├── CommentaryHighlighter.kt           # 逐字高亮 / 情报词拆分 / 精准上下文句提取
│           │   ├── OfficialVideoPlayer.kt             # B站/YouTube 精确空降播放器 + 加载容错浮层
│           │   ├── SceneThumbnail.kt                  # 电影级比赛实景封面画布（hdslb + YouTube 双源）
│           │   └── WordDetailSheet.kt                 # 暗黑液态玻璃单词详情底部抽屉
│           ├── listen/ListenScreen.kt                 # Tab 1: 沉浸式圆角视频 + 杂志级原声解说 + 战场情报词卡
│           ├── drill/DrillScreen.kt                   # Tab 2: 一屏 Cloze 玻璃四键 + 3D 液态玻璃翻转闪卡
│           ├── bank/BankScreen.kt                     # Tab 3: Apple Fitness Bento 统计环 + 词库检索
│           └── preview/AppPreviews.kt                 # 5 屏 Jetpack Compose 视觉验收入口
└── app/src/test/kotlin/com/csvocab/app/               # JUnit 4 单元测试（10/10 全部通过）
```

---

## 🛠️ 本地编译

```bash
# 运行全部 JVM 单元测试（12 场原声逐字校验 + 110 词高亮/聚焦/挖空 + Room 冷启动恢复）
./gradlew :app:testDebugUnitTest

# 运行 Android Lint 静态检查
./gradlew :app:lintDebug

# 编译轻量已签名 Release APK（2.32 MB，位于 app/build/outputs/apk/release/app-release.apk）
./gradlew :app:assembleRelease
```

---

## 📄 开源协议

基于 [MIT License](LICENSE) 开源。欢迎 Star、Fork 或提交 PR 补充更多 CS2 原声名场面与四六级核心词！
