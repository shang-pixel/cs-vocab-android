package com.csvocab.app.ui.preview

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Scaffold
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.tooling.preview.Preview
import com.csvocab.app.HudNavigationBar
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
import com.csvocab.app.ui.theme.CsHudTheme
import com.csvocab.app.ui.theme.Hud
import com.csvocab.app.viewmodel.VocabStateHolder
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import java.time.LocalDate

private fun sampleScenes(): List<HighlightScene> = listOf(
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
        videoUrl = "",
        loopStartMs = 1500L,
        loopEndMs = 8500L,
        commentary = "Team Spirit are down to one against HEROIC! donk sneaks past Jungle and Connector, unleashing a relentless burst from Palace — five targets dropped in seconds! A phenomenal 1v5 clutch in Shanghai that leaves the arena stunned!",
        translation = "Team Spirit 面对 HEROIC 只剩最后一人！donk 悄然绕过丛林与连接，从 A 宫殿（A 二楼）打出毫不留情的扫射——数秒内五人全灭！上海 Major 现象级 1v5 残局让全场彻底震撼！",
        sourceNote = "2024 上海 Major 经典 1v5 改编，含 Mirage 三大报点与双战队名",
        words = listOf(
            VocabWord("relentless", emptyList(), "/rɪˈlentləs/", CetLevel.CET6, WordCategory.COMMENTARY, "adj.", "毫不留情的；持续猛烈的", "re + lent(心软) + less → 绝不松懈的压枪突破。", "His relentless entry fragging broke the defense."),
            VocabWord("palace", emptyList(), "/ˈpælɪs/", CetLevel.CET4, WordCategory.CALLOUT, "n.", "宫殿（Mirage 报点：A 二楼）", "【地图报点记词】Mirage A 二楼雕梁画栋的大厅就是 Palace！", "One lurking inside A Palace."),
            VocabWord("connector", emptyList(), "/kəˈnektə(r)/", CetLevel.CET4, WordCategory.CALLOUT, "n.", "连接通道（Mirage 报点：警中连接）", "【地图报点记词】connect + or → 连接中路与 A 点的通道。", "Take Connector control early."),
            VocabWord("spirit", emptyList(), "/ˈspɪrɪt/", CetLevel.CET4, WordCategory.TEAM, "n.", "精神；气魄（Team Spirit 绿龙战队）", "【战队名记词】上海 Major 冠军队 Team Spirit！", "Team Spirit lifted the Shanghai Major trophy."),
            VocabWord("heroic", emptyList(), "/həˈrəʊɪk/", CetLevel.CET4, WordCategory.TEAM, "adj.", "英勇的（HEROIC 战队）", "【战队名记词】hero + ic，丹麦劲旅 HEROIC。", "A heroic 1v5 clutch."),
            VocabWord("phenomenal", emptyList(), "/fəˈnɒmɪnl/", CetLevel.CET6, WordCategory.COMMENTARY, "adj.", "现象级的；非凡的", "phenomenon + al → 17岁最年轻 Major MVP 堪称现象级。", "A phenomenal playoff rating."),
        ),
    ),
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
        videoUrl = "",
        loopStartMs = 1000L,
        loopEndMs = 8000L,
        commentary = "Team Vitality lock down Balcony and Library with surgical discipline! ZywOo holds the Arch angle without blinking, maintaining total supremacy in Austin!",
        translation = "Team Vitality 以手术刀般的纪律锁死阳台与书房！ZywOo 纹丝不动架死拱门枪线！",
        words = listOf(
            VocabWord("vitality", emptyList(), "/vaɪˈtæləti/", CetLevel.CET6, WordCategory.TEAM, "n.", "活力；生命力（Team Vitality 战队）", "【战队名记词】vit(生命) + ality，2025 横扫全年的小蜜蜂。", "Team Vitality dominated 2025."),
            VocabWord("arch", emptyList(), "/ɑːtʃ/", CetLevel.CET6, WordCategory.CALLOUT, "n.", "拱门（Inferno 报点：A 拱门）", "【地图报点记词】Inferno A1 通往警家的石拱门就是 Arch。", "Smoke Arch before executing A."),
            VocabWord("supremacy", emptyList(), "/suːˈpreməsi/", CetLevel.CET6, WordCategory.COMMENTARY, "n.", "霸权；至高统治力", "supreme(小地球段位) + acy → 赛场霸主。", "Total supremacy in Austin."),
            VocabWord("unprecedented", emptyList(), "/ʌnˈpresɪdentɪd/", CetLevel.CET6, WordCategory.COMMENTARY, "adj.", "史无前例的；空前的", "un + pre + ced + ented → 六级最高频长难词之一。", "An unprecedented trophy streak."),
        ),
    ),
    HighlightScene(
        id = "iem-katowice-2024-donk-anubis",
        event = "IEM Katowice 2024",
        year = 2024,
        eraTag = "CS2",
        player = "donk",
        team = "Team Spirit",
        map = "Anubis",
        calloutZone = "CANAL · TEMPLE",
        stage = "Grand Final vs FaZe Clan",
        weapon = "AK-47",
        videoUrl = "",
        loopStartMs = 1500L,
        loopEndMs = 8500L,
        commentary = "Sliding out of Canal into Temple, donk dismantles FaZe with sheer aggression!",
        translation = "从水下运河切入神庙，donk 以纯粹侵略性瓦解 FaZe！",
        words = listOf(
            VocabWord("canal", emptyList(), "/kəˈnæl/", CetLevel.CET4, WordCategory.CALLOUT, "n.", "运河（Anubis 报点：水下运河）", "【地图报点记词】Anubis 中央水路即 Canal。", "Footsteps splashing in Canal."),
            VocabWord("dismantle", listOf("dismantles"), "/dɪsˈmæntl/", CetLevel.CET6, WordCategory.COMMENTARY, "v.", "拆解；彻底瓦解", "dis + mantle → 像拆零件一样拆散防线。", "Spirit dismantled the defense."),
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
    state.wordStatus["relentless"] = MasteryStatus.CLUTCH
    state.wordStatus["palace"] = MasteryStatus.KILLED
    state.wordStatus["spirit"] = MasteryStatus.KILLED
    state.wordStatus["vitality"] = MasteryStatus.CLUTCH
    state.wordStatus["canal"] = MasteryStatus.KILLED
    state.sceneStatus[scenes[0].id] = MasteryStatus.CLUTCH
    return state
}

@Preview(name = "1_Listen_Shanghai", widthDp = 390, heightDp = 844, showBackground = true, backgroundColor = 0xFF12151A)
@Composable
fun ListenScreenPreview() {
    CsHudTheme {
        val state = previewState()
        Scaffold(
            containerColor = Hud.Bg,
            bottomBar = { HudNavigationBar(selected = HudTab.Listen, onSelect = {}) },
        ) { inner ->
            Box(Modifier.padding(inner).fillMaxSize()) {
                ListenScreen(state = state, player = null, replayJumpToken = 0, onSpeak = {}, onWordClick = {})
            }
        }
    }
}

@Preview(name = "2_Drill_Cloze", widthDp = 390, heightDp = 844, showBackground = true, backgroundColor = 0xFF12151A)
@Composable
fun ClozeDrillPreview() {
    CsHudTheme {
        val state = previewState()
        Scaffold(
            containerColor = Hud.Bg,
            bottomBar = { HudNavigationBar(selected = HudTab.Drill, onSelect = {}) },
        ) { inner ->
            Box(Modifier.padding(inner).fillMaxSize()) {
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
    }
}

@Preview(name = "3_Flashcard_Front", widthDp = 390, heightDp = 844, showBackground = true, backgroundColor = 0xFF12151A)
@Composable
fun FlashcardFrontPreview() {
    CsHudTheme {
        val state = previewState()
        Scaffold(
            containerColor = Hud.Bg,
            bottomBar = { HudNavigationBar(selected = HudTab.Drill, onSelect = {}) },
        ) { inner ->
            Box(Modifier.padding(inner).fillMaxSize()) {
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
    }
}

@Preview(name = "4_Flashcard_Back", widthDp = 390, heightDp = 844, showBackground = true, backgroundColor = 0xFF12151A)
@Composable
fun FlashcardBackPreview() {
    CsHudTheme {
        val state = previewState()
        Scaffold(
            containerColor = Hud.Bg,
            bottomBar = { HudNavigationBar(selected = HudTab.Drill, onSelect = {}) },
        ) { inner ->
            Box(Modifier.padding(inner).fillMaxSize()) {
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
    }
}

@Preview(name = "5_Bank_DailyStats", widthDp = 390, heightDp = 844, showBackground = true, backgroundColor = 0xFF12151A)
@Composable
fun BankScreenPreview() {
    CsHudTheme {
        val state = previewState()
        Scaffold(
            containerColor = Hud.Bg,
            bottomBar = { HudNavigationBar(selected = HudTab.Bank, onSelect = {}) },
        ) { inner ->
            Box(Modifier.padding(inner).fillMaxSize()) {
                BankScreen(
                    state = state,
                    onSpeak = {},
                    onWordClick = {},
                    initialFilter = BankFilter.ALL,
                )
            }
        }
    }
}
