package com.csvocab.app.data

import android.content.Context
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json

/** assets/scenes.json 的根节点 */
@Serializable
data class SceneDeck(
    val version: Int = 1,
    val scenes: List<HighlightScene> = emptyList(),
)

/** 一个“名场面”：视频片段 + Killfeed 信息 + 英文解说原句 + 四六级核心词 */
@Serializable
data class HighlightScene(
    val id: String,
    val event: String,          // 赛事：MLG Columbus 2016
    val player: String,         // 选手：coldzera
    val team: String,           // 战队：Luminosity
    val map: String,            // 地图：Mirage
    val stage: String,          // 阶段：Semi-final vs Liquid
    val weapon: String,         // 武器：AWP / DEAGLE / DEFUSE
    val videoUrl: String,       // 视频地址（http/https/asset/raw 均可）
    val loopStartMs: Long,      // 片段循环起点（毫秒）
    val loopEndMs: Long,        // 片段循环终点（毫秒）
    val commentary: String,     // 英文解说原句
    val translation: String,    // 中文翻译
    val sourceNote: String = "",// 台词来源说明
    val words: List<VocabWord> = emptyList(),
)

/** 四六级核心词 */
@Serializable
data class VocabWord(
    val word: String,                       // 词典原形
    val forms: List<String> = emptyList(),  // 在解说中可能出现的变形（achieved / claiming…）
    val phonetic: String,                   // 国际音标
    val level: CetLevel,                    // 四级 / 六级
    val pos: String,                        // 词性
    val meaning: String,                    // 中文释义
    val memoryTip: String,                  // 名场面联想记忆法
    val example: String = "",               // 补充例句
)

@Serializable
enum class CetLevel(val label: String, val shortLabel: String) {
    @SerialName("CET4") CET4("CET-4 四级", "CET-4"),
    @SerialName("CET6") CET6("CET-6 六级", "CET-6"),
}

/** 掌握状态：斩杀 = 已掌握；残局 = 需复习 */
enum class MasteryStatus(val label: String) {
    NEW("未交火"),
    KILLED("已斩杀"),
    CLUTCH("残局复习"),
}

/** 词条与所属名场面的绑定 */
data class WordEntry(
    val word: VocabWord,
    val scene: HighlightScene,
)

/** 词库统计摘要 */
data class StudyStats(
    val totalWords: Int,
    val killedWords: Int,
    val clutchWords: Int,
    val cet4Total: Int,
    val cet4Killed: Int,
    val cet6Total: Int,
    val cet6Killed: Int,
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
