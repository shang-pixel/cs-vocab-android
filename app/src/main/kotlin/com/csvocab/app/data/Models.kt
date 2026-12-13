package com.csvocab.app.data

import android.content.Context
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json

/** assets/scenes.json 的根节点 */
@Serializable
data class SceneDeck(
    val version: Int = 4,
    val scenes: List<HighlightScene> = emptyList(),
)

/** 视频播放源模式：B站官方原声（国内直连） / YouTube官方频道 / 本地导入MP4（Media3 离线精听） */
enum class VideoSourceMode(val label: String) {
    BILIBILI("B站原声"),
    YOUTUBE("YouTube"),
    LOCAL("本地原片"),
}

/** 一个“名场面”：官方原声视频源 + 真实比赛封面 + Killfeed 信息 + 英文解说与四六级核心词 */
@Serializable
data class HighlightScene(
    val id: String,
    val event: String,             // 赛事：PW Shanghai Major 2024
    val year: Int = 2024,          // 年份：2014 ~ 2025
    val eraTag: String = "CS2",    // CS2 / CS:GO
    val player: String,            // 选手：donk
    val team: String,              // 战队：Team Spirit
    val map: String,               // 地图：Mirage
    val calloutZone: String = "",  // 关键交火报点：PALACE · CONNECTOR
    val stage: String,             // 阶段：Elimination Stage vs HEROIC
    val weapon: String,            // 武器：AK-47 / AWP / DEAGLE / DEFUSE
    val casterName: String = "",   // 官方英文解说员：Machine & SPUNJ / Scrawny & Launders 等
    val startSec: Int = 0,         // YouTube 官方高光句精确空降起点（秒）
    val bilibiliStartSec: Int = -1,// B 站同源切片空降起点（秒，-1 表示复用 startSec）
    val bilibiliBvid: String = "", // 实测可用的 B 站原声解说 BV 号（国内直连）
    val youtubeId: String = "",    // 实测可嵌入的 YouTube 官方频道视频 ID
    val thumbnailUrl: String = "", // 真实比赛视频封面截图 URL（hdslb CDN，国内直连）
    val videoUrl: String = "",     // 可选自定义直链/本地 URI
    val loopStartMs: Long = 0L,    // 本地 Media3 片段循环起点（毫秒）
    val loopEndMs: Long = 15000L,  // 本地 Media3 片段循环终点（毫秒）
    val commentary: String,        // 100% 逐字对应官方视频原声的英文解说词
    val translation: String,       // 中文翻译
    val sourceNote: String = "",   // 语料来源说明
    val words: List<VocabWord> = emptyList(),
) {
    /** B 站实际空降秒数（未单独指定时自动复用 startSec） */
    val effectiveBilibiliStartSec: Int
        get() = if (bilibiliStartSec >= 0) bilibiliStartSec else startSec
}

/** 词条来源维度：解说原词 / 地图报点 / 战队名称 */
@Serializable
enum class WordCategory(val label: String, val tag: String) {
    @SerialName("COMMENTARY") COMMENTARY("解说原词", "CASTER"),
    @SerialName("CALLOUT") CALLOUT("地图报点", "CALLOUT"),
    @SerialName("TEAM") TEAM("战队名", "TEAM"),
}

/** 四六级核心词 */
@Serializable
data class VocabWord(
    val word: String,                         // 词典原形
    val forms: List<String> = emptyList(),    // 在解说中出现的变形
    val phonetic: String,                     // 国际音标
    val level: CetLevel,                      // CET-4 / CET-6
    val category: WordCategory = WordCategory.COMMENTARY,
    val pos: String,                          // 词性
    val meaning: String,                      // 中文释义
    val memoryTip: String,                    // 名场面 / 地图报点 / 战队联想记忆法
    val example: String = "",                 // 补充例句
)

@Serializable
enum class CetLevel(val label: String, val shortLabel: String) {
    @SerialName("CET4") CET4("CET-4 四级", "CET-4"),
    @SerialName("CET6") CET6("CET-6 六级", "CET-6"),
}

/**
 * 单词/名场面掌握状态：
 * NEW = 未学；CLUTCH = 复习中（残局错题）；KILLED = 已斩杀（已掌握）
 */
enum class MasteryStatus(val label: String, val shortLabel: String) {
    NEW("未学", "未学"),
    CLUTCH("复习中 · 残局", "残局"),
    KILLED("已斩杀", "已斩杀"),
}

/** 词条与所属名场面的绑定 */
data class WordEntry(
    val word: VocabWord,
    val scene: HighlightScene,
)

/** 单日学习统计（映射到 Room DailyStudyStatEntity） */
data class DailyStudyRecord(
    val dateIso: String,
    val studiedCount: Int = 0,
    val masteredCount: Int = 0,
    val wrongCount: Int = 0,
    val clozeCorrectCount: Int = 0,
    val clozeTotalCount: Int = 0,
) {
    val headshotRatePct: Int
        get() = if (clozeTotalCount == 0) 0 else (clozeCorrectCount * 100) / clozeTotalCount
}

/** 词库全局统计摘要 */
data class StudyStats(
    val totalWords: Int,
    val killedWords: Int,
    val clutchWords: Int,
    val unlearnedWords: Int,
    val cet4Total: Int,
    val cet4Killed: Int,
    val cet6Total: Int,
    val cet6Killed: Int,
    val commentaryCount: Int,
    val calloutCount: Int,
    val teamCount: Int,
) {
    val masteryRatio: Float
        get() = if (totalWords == 0) 0f else killedWords.toFloat() / totalWords
}

object SceneRepository {
    val json = Json {
        ignoreUnknownKeys = true
        isLenient = true
    }

    fun decode(rawJson: String): SceneDeck = json.decodeFromString(rawJson)

    fun load(context: Context, assetName: String = "scenes.json"): List<HighlightScene> =
        runCatching {
            context.assets.open(assetName).bufferedReader(Charsets.UTF_8).use { reader ->
                decode(reader.readText()).scenes
            }
        }.getOrElse { emptyList() }
}
