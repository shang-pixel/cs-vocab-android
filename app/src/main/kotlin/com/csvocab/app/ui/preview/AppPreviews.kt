package com.csvocab.app.ui.preview

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.csvocab.app.FloatingLiquidGlassDock
import com.csvocab.app.HudTab
import com.csvocab.app.audio.TacticalFeedbackActions
import com.csvocab.app.data.CetLevel
import com.csvocab.app.data.DailyStudyRecord
import com.csvocab.app.data.HighlightScene
import com.csvocab.app.data.InMemoryVocabRepository
import com.csvocab.app.data.MasteryStatus
import com.csvocab.app.data.ProgressSnapshot
import com.csvocab.app.data.VocabWord
import com.csvocab.app.data.WordCategory
import com.csvocab.app.ui.bank.BankFilter
import com.csvocab.app.ui.bank.BankScreen
import com.csvocab.app.ui.drill.DrillMode
import com.csvocab.app.ui.drill.DrillScreen
import com.csvocab.app.ui.listen.ListenScreen
import com.csvocab.app.ui.theme.AmbientGlassCanvas
import com.csvocab.app.ui.theme.CsHudTheme
import com.csvocab.app.viewmodel.VocabStateHolder
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import java.time.LocalDate

private fun sampleScenes(): List<HighlightScene> = listOf(
    HighlightScene(
        id = "blast-austin-2025-zywoo-inferno",
        event = "BLAST.tv Austin Major 2025",
        year = 2025,
        eraTag = "CS2",
        player = "ZywOo",
        team = "Team Vitality",
        map = "Inferno",
        calloutZone = "BALCONY · LIBRARY · ARCH",
        stage = "Grand Final vs The MongolZ",
        weapon = "AWP",
        casterName = "Machine & SPUNJ",
        startSec = 98,
        bilibiliStartSec = 98,
        bilibiliBvid = "BV1tuK4zXEVa",
        youtubeId = "_RQscvMlNe4",
        loopStartMs = 98000L,
        loopEndMs = 140000L,
        commentary = "It's all in a damn near flawless form! Poetic ending on Inferno! And there is no denying that in the anatomy of Vitality, apEX and greatness are only one bone apart. ZywOo is extraordinary, and his evolution into the greatest of all time is truly underway. From the day he was born, this was his destiny — in Austin, they will seize their crown jewel!",
        translation = "一切都近乎无懈可击！炼狱小镇上极具诗意的谢幕！无可否认，在 Vitality 的肌体脉络里，apEX 与伟大仅一骨之隔。ZywOo 非凡卓绝，他迈向历史最佳的进化之路正全面展开。从出生那天起，这就是他的宿命——在奥斯汀，他们将摘下皇冠上的明珠！",
        sourceNote = "实录原声逐字稿 · BLAST.tv Austin Major 2025 决赛官方英文解说（Machine，01:38 起）",
        words = listOf(
            VocabWord("flawless", emptyList(), "/ˈflɔːləs/", CetLevel.CET6, WordCategory.COMMENTARY, "adj.", "无瑕疵的；完美的", "flaw(瑕疵) + less(无) → 小蜜蜂 2025 赛季横扫夺冠，解说盛赞其状态 damn near flawless form！", "Team Vitality maintained a flawless record throughout the playoffs."),
            VocabWord("poetic", emptyList(), "/pəʊˈetɪk/", CetLevel.CET6, WordCategory.COMMENTARY, "adj.", "诗意的；富有诗情的", "poet(诗人) + ic → Inferno 决胜图收官，Machine 脱口而出 “Poetic ending on Inferno!”", "Winning the trophy on Inferno was a poetic ending."),
            VocabWord("anatomy", emptyList(), "/əˈnætəmi/", CetLevel.CET6, WordCategory.COMMENTARY, "n.", "解剖结构；内在剖析", "ana(分开) + tom(切) + y → 解说用 “in the anatomy of Vitality” 剖析王者之师的灵魂。", "Analysts broke down the anatomy of Vitality's dominant T-side."),
            VocabWord("vitality", emptyList(), "/vaɪˈtæləti/", CetLevel.CET6, WordCategory.TEAM, "n.", "活力；生命力（Team Vitality 小蜜蜂战队）", "【战队名记词】vit(生命) + ality → 2025 统治全年的小蜜蜂正是 vitality 的代名词。", "Team Vitality lifted the Austin Major trophy."),
            VocabWord("evolution", emptyList(), "/ˌiːvəˈluːʃn/", CetLevel.CET6, WordCategory.COMMENTARY, "n.", "演变；进化", "从天才少年到历史第一人（GOAT），正是 ZywOo 的 evolution。", "His evolution into a complete AWPer amazed analysts."),
            VocabWord("destiny", emptyList(), "/ˈdestəni/", CetLevel.CET6, WordCategory.COMMENTARY, "n.", "命运；宿命", "From the day he was born, this was his destiny!", "Lifting the Major trophy in Austin felt like destiny."),
            VocabWord("balcony", listOf("balconies"), "/ˈbælkəni/", CetLevel.CET4, WordCategory.CALLOUT, "n.", "阳台（Inferno 报点：A 二楼阳台）", "【地图报点记词】Inferno A 二楼高台就是 Balcony！", "Vitality flashed over Balcony before dropping into A Pit."),
            VocabWord("library", listOf("libraries"), "/ˈlaɪbrəri/", CetLevel.CET4, WordCategory.CALLOUT, "n.", "书房（Inferno 报点：A 点书房）", "【地图报点记词】Inferno A 包点后方摆满书架的回防通道就是 Library。", "ZywOo fell back into Library to hold the angle."),
            VocabWord("arch", listOf("arches"), "/ɑːtʃ/", CetLevel.CET6, WordCategory.CALLOUT, "n.", "拱门（Inferno 报点：A 拱门）", "【地图报点记词】Inferno A1 与警家之间的石拱门就是 Arch。", "Throw a smoke toward Arch to cut off CT rotations."),
        ),
    ),
    HighlightScene(
        id = "pw-shanghai-2024-donk-mirage",
        event = "PW Shanghai Major 2024",
        year = 2024,
        eraTag = "CS2",
        player = "donk",
        team = "Team Spirit",
        map = "Mirage",
        calloutZone = "PALACE · CONNECTOR · JUNGLE",
        stage = "Elimination Stage vs HEROIC",
        weapon = "AK-47",
        casterName = "Scrawny & Launders",
        startSec = 5,
        bilibiliStartSec = 4,
        bilibiliBvid = "BV1AwqVY6EFy",
        youtubeId = "Z4bY8ybSl5Q",
        loopStartMs = 5000L,
        loopEndMs = 30000L,
        commentary = "And it seemed like we were getting ready to put Team Spirit into the playoffs, but HEROIC decide to silence Spirit! And donk will go forward alone, but there are so many targets — and he can often prove enough on his own! And can this little nuisance pull off an unbelievable — no way!",
        translation = "眼看我们正准备将 Team Spirit 送进淘汰赛，但 HEROIC 决定让绿龙哑火！donk 孤身向前推进，眼前有这么多目标——但他常凭一己之力就足以证明一切！这个小魔王难道真能打出难以置信的——不可能！",
        sourceNote = "实录原声逐字稿 · 2024 上海 Major 荒漠迷城 1v5 残局官方英文解说",
        words = listOf(
            VocabWord("spirit", emptyList(), "/ˈspɪrɪt/", CetLevel.CET4, WordCategory.TEAM, "n.", "精神；气魄（Team Spirit 绿龙战队）", "【战队名记词】上海 Major 冠军队 Team Spirit！", "Team Spirit clinched a historic playoff berth."),
            VocabWord("nuisance", listOf("nuisances"), "/ˈnjuːsns/", CetLevel.CET6, WordCategory.COMMENTARY, "n.", "讨厌的家伙；令人头疼的存在", "Scrawny 调侃 17 岁 donk 是对手的 little nuisance（令人头皮发麻的小魔王）！", "An aggressive entry fragger is a constant nuisance."),
            VocabWord("palace", emptyList(), "/ˈpælɪs/", CetLevel.CET4, WordCategory.CALLOUT, "n.", "宫殿（Mirage 报点：A 二楼）", "【地图报点记词】Mirage A 二楼雕梁画栋的大厅就是 Palace！", "donk cleared the defender near A Palace."),
        ),
    ),
    HighlightScene(
        id = "mlg-columbus-2016-coldzera-mirage",
        event = "MLG Columbus 2016",
        year = 2016,
        eraTag = "CS:GO",
        player = "coldzera",
        team = "Luminosity",
        map = "Mirage",
        calloutZone = "B APARTMENTS · VAN",
        stage = "Semi-final vs Team Liquid",
        weapon = "AWP",
        casterName = "DDK & James Bardolph",
        startSec = 5,
        bilibiliStartSec = 19,
        bilibiliBvid = "BV1S24y1U7sQ",
        youtubeId = "cjOVXdarUTs",
        loopStartMs = 5000L,
        loopEndMs = 33000L,
        commentary = "OH WHAT?! THE JUMPING DOUBLE FROM COLD! Cold has saved Luminosity with the AWP play — unthinkable scenes there on the B Apartments!",
        translation = "哦什么鬼？！来自 cold 的空中跳狙双杀！cold 用大狙拯救了 Luminosity——B 公寓上演了不可思议的一幕！",
        words = listOf(
            VocabWord("unthinkable", emptyList(), "/ʌnˈθɪŋkəbl/", CetLevel.CET6, WordCategory.COMMENTARY, "adj.", "不可想象的；难以置信的", "un + think + able → 空中跳狙双杀堪称 unthinkable！", "Landing a jumping AWP double kill was unthinkable."),
            VocabWord("apartment", listOf("apartments"), "/əˈpɑːtmənt/", CetLevel.CET4, WordCategory.CALLOUT, "n.", "公寓（Mirage 报点：B 二楼公寓）", "【地图报点+原声双命中】DDK 亲口喊出 on the B Apartments！", "Five attackers rushed out of B Apartments."),
        ),
    ),
)

private fun previewState(): VocabStateHolder {
    val today = LocalDate.of(2026, 12, 13)
    val daily = mapOf(
        today.minusDays(6).toString() to DailyStudyRecord(today.minusDays(6).toString(), 9, 4, 2, 5, 7),
        today.minusDays(5).toString() to DailyStudyRecord(today.minusDays(5).toString(), 14, 7, 3, 8, 10),
        today.minusDays(4).toString() to DailyStudyRecord(today.minusDays(4).toString(), 6, 3, 1, 4, 5),
        today.minusDays(3).toString() to DailyStudyRecord(today.minusDays(3).toString(), 18, 10, 2, 11, 13),
        today.minusDays(2).toString() to DailyStudyRecord(today.minusDays(2).toString(), 12, 6, 2, 7, 9),
        today.minusDays(1).toString() to DailyStudyRecord(today.minusDays(1).toString(), 22, 14, 3, 15, 17),
        today.toString() to DailyStudyRecord(today.toString(), 16, 9, 2, 11, 13),
    )
    val scenes = sampleScenes()
    val state = VocabStateHolder(
        scenes = scenes,
        repository = InMemoryVocabRepository(ProgressSnapshot(dailyStats = daily)),
        scope = CoroutineScope(Dispatchers.Unconfined),
        ioDispatcher = Dispatchers.Unconfined,
        todayProvider = { today },
    )
    state.dailyStats.putAll(daily)
    state.wordStatus["flawless"] = MasteryStatus.CLUTCH
    state.wordStatus["poetic"] = MasteryStatus.KILLED
    state.wordStatus["vitality"] = MasteryStatus.KILLED
    state.wordStatus["balcony"] = MasteryStatus.KILLED
    state.wordStatus["nuisance"] = MasteryStatus.CLUTCH
    state.wordStatus["unthinkable"] = MasteryStatus.KILLED
    state.sceneStatus[scenes[0].id] = MasteryStatus.CLUTCH
    return state
}

@Composable
private fun PreviewGlassHost(
    tab: HudTab,
    mapName: String = "Inferno",
    content: @Composable () -> Unit,
) {
    CsHudTheme {
        AmbientGlassCanvas(mapName = mapName) {
            content()
            Box(
                Modifier
                    .align(Alignment.BottomCenter)
                    .fillMaxWidth()
                    .height(92.dp)
                    .background(
                        Brush.verticalGradient(
                            0.0f to Color.Transparent,
                            0.55f to Color(0xBB05070D),
                            1.0f to Color(0xEE05070D),
                        )
                    )
            )
            FloatingLiquidGlassDock(
                selected = tab,
                onSelect = {},
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .padding(horizontal = 20.dp, vertical = 12.dp),
            )
        }
    }
}

@Preview(name = "1_Listen_LiquidGlass", widthDp = 390, heightDp = 844, showBackground = true, backgroundColor = 0xFF060912)
@Composable
fun ListenScreenPreview() {
    val state = previewState()
    PreviewGlassHost(tab = HudTab.Listen, mapName = state.currentScene?.map ?: "Inferno") {
        ListenScreen(state = state, player = null, replayJumpToken = 0, onSpeak = {}, onWordClick = {})
    }
}

@Preview(name = "2_Drill_Cloze_LiquidGlass", widthDp = 390, heightDp = 844, showBackground = true, backgroundColor = 0xFF060912)
@Composable
fun ClozeDrillPreview() {
    val state = previewState()
    PreviewGlassHost(tab = HudTab.Drill, mapName = "Mirage") {
        DrillScreen(
            state = state,
            player = null,
            feedback = TacticalFeedbackActions(),
            onSpeak = {},
            onWatchOriginalClip = {},
            initialMode = DrillMode.CLOZE,
        )
    }
}

@Preview(name = "3_Flashcard_Front_LiquidGlass", widthDp = 390, heightDp = 844, showBackground = true, backgroundColor = 0xFF060912)
@Composable
fun FlashcardFrontPreview() {
    val state = previewState()
    PreviewGlassHost(tab = HudTab.Drill, mapName = "Inferno") {
        DrillScreen(
            state = state,
            player = null,
            feedback = TacticalFeedbackActions(),
            onSpeak = {},
            onWatchOriginalClip = {},
            initialMode = DrillMode.FLASHCARD,
            initialFlashcardFlipped = false,
        )
    }
}

@Preview(name = "4_Flashcard_Back_LiquidGlass", widthDp = 390, heightDp = 844, showBackground = true, backgroundColor = 0xFF060912)
@Composable
fun FlashcardBackPreview() {
    val state = previewState()
    PreviewGlassHost(tab = HudTab.Drill, mapName = "Nuke") {
        DrillScreen(
            state = state,
            player = null,
            feedback = TacticalFeedbackActions(),
            onSpeak = {},
            onWatchOriginalClip = {},
            initialMode = DrillMode.FLASHCARD,
            initialFlashcardFlipped = true,
        )
    }
}

@Preview(name = "5_Bank_Bento_LiquidGlass", widthDp = 390, heightDp = 844, showBackground = true, backgroundColor = 0xFF060912)
@Composable
fun BankScreenPreview() {
    val state = previewState()
    PreviewGlassHost(tab = HudTab.Bank, mapName = "Mirage") {
        BankScreen(
            state = state,
            onSpeak = {},
            onWordClick = {},
            initialFilter = BankFilter.ALL,
        )
    }
}
