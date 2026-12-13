package com.csvocab.app.ui.preview

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.BottomSheetDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.csvocab.app.HudNavigationBar
import com.csvocab.app.HudTab
import com.csvocab.app.data.CetLevel
import com.csvocab.app.data.HighlightScene
import com.csvocab.app.data.MasteryStatus
import com.csvocab.app.data.ProgressStore
import com.csvocab.app.data.VocabWord
import com.csvocab.app.ui.bank.BankFilter
import com.csvocab.app.ui.bank.BankScreen
import com.csvocab.app.ui.components.WordDetailContent
import com.csvocab.app.ui.drill.DrillMode
import com.csvocab.app.ui.drill.DrillScreen
import com.csvocab.app.ui.listen.ListenScreen
import com.csvocab.app.ui.theme.CsHudTheme
import com.csvocab.app.ui.theme.Hud
import com.csvocab.app.viewmodel.VocabStateHolder

private class PreviewProgressStore : ProgressStore {
    private var idx = 0
    private val scenes = mutableMapOf<String, MasteryStatus>()
    private val words = mutableMapOf<String, MasteryStatus>()
    override fun getCurrentIndex(): Int = idx
    override fun setCurrentIndex(index: Int) { idx = index }
    override fun getSceneStatus(sceneId: String): MasteryStatus? = scenes[sceneId]
    override fun setSceneStatus(sceneId: String, status: MasteryStatus) { scenes[sceneId] = status }
    override fun getWordStatus(word: String): MasteryStatus? = words[word.lowercase()]
    override fun setWordStatus(word: String, status: MasteryStatus) { words[word.lowercase()] = status }
    override fun setSceneAndWordsStatus(sceneId: String, words: List<String>, status: MasteryStatus) {
        scenes[sceneId] = status
        words.forEach { this.words[it.lowercase()] = status }
    }
}

private fun sampleScenes(): List<HighlightScene> = listOf(
    HighlightScene(
        id = "mlg-columbus-2016-coldzera-mirage",
        event = "MLG Columbus 2016",
        player = "coldzera",
        team = "Luminosity",
        map = "Mirage",
        stage = "Semi-final vs Liquid",
        weapon = "AWP",
        videoUrl = "",
        loopStartMs = 2000L,
        loopEndMs = 9000L,
        commentary = "Coldzera is desperate now, he has to make something happen... he jumps — OH MY GOD! An absolutely incredible double kill in mid-air! That is the most spectacular shot of the entire tournament, and the crowd in Columbus is going insane!",
        translation = "Coldzera 已经被逼到绝境，他必须做点什么……他起跳了——我的天！空中跳狙双杀，简直不可思议！这是整届赛事最精彩的一枪，哥伦布的观众已经疯了！",
        sourceNote = "据经典赛事解说改编，非逐字稿",
        words = listOf(
            VocabWord(
                word = "desperate",
                phonetic = "/ˈdespərət/",
                level = CetLevel.CET4,
                pos = "adj.",
                meaning = "绝望的；不顾一切的；极度渴望的",
                memoryTip = "de(去掉) + sper(希望) + ate → 希望被拿掉 → 绝望的。画面：被 Liquid 压在 Mirage B 点跳台，coldzera 陷入绝境只能搏命跳狙。",
                example = "The defending squad made a desperate push to save the match point.",
            ),
            VocabWord(
                word = "absolutely",
                phonetic = "/ˈæbsəluːtli/",
                level = CetLevel.CET4,
                pos = "adv.",
                meaning = "完全地；绝对地；（加强语气）简直",
                memoryTip = "CS 英语解说最高频口头禅！只要出现神仙操作，解说必喊 absolutely insane / incredible。",
                example = "That mid-air shot was absolutely unbelievable.",
            ),
            VocabWord(
                word = "incredible",
                phonetic = "/ɪnˈkredəbl/",
                level = CetLevel.CET4,
                pos = "adj.",
                meaning = "难以置信的；惊人的",
                memoryTip = "in(不) + cred(相信) + ible → 不能相信的。跳在半空瞬镜一发双杀，全场不敢相信自己的眼睛。",
                example = "Luminosity pulled off an incredible comeback.",
            ),
            VocabWord(
                word = "spectacular",
                phonetic = "/spekˈtækjələ(r)/",
                level = CetLevel.CET6,
                pos = "adj.",
                meaning = "壮观的；惊人的；引人注目的",
                memoryTip = "spect(看，同 inspect 检视武器 / spectator 观战者) + acular → 值得所有人围观的 → 壮观的。这一枪被画成了 Mirage B 点的永久涂鸦，所有 spectator 都在仰望。",
                example = "The semi-final delivered a spectacular show for fans worldwide.",
            ),
            VocabWord(
                word = "tournament",
                phonetic = "/ˈtʊənəmənt/",
                level = CetLevel.CET6,
                pos = "n.",
                meaning = "锦标赛；联赛",
                memoryTip = "tourn(转，同 turn) + ament → 一轮轮淘汰转下去的赛事 → 锦标赛。",
                example = "Sixteen elite rosters qualified for the Major tournament.",
            ),
            VocabWord(
                word = "insane",
                phonetic = "/ɪnˈseɪn/",
                level = CetLevel.CET6,
                pos = "adj.",
                meaning = "疯狂的；惊人的；荒唐的",
                memoryTip = "in(不) + sane(清醒的) → 疯狂的。哥伦布观众席全体起立尖叫，全场嗨翻。",
                example = "The arena went completely insane after the jumping double.",
            ),
        ),
    ),
    HighlightScene(
        id = "pgl-stockholm-2021-s1mple-nuke",
        event = "PGL Major Stockholm 2021",
        player = "s1mple",
        team = "NAVI",
        map = "Nuke",
        stage = "Grand Final vs G2",
        weapon = "AWP",
        videoUrl = "",
        loopStartMs = 1000L,
        loopEndMs = 8000L,
        commentary = "s1mple anticipates every single move, he eliminates two with surgical precision, and Natus Vincere are on the verge of claiming the Major!",
        translation = "s1mple 预判了对手的每一步，以手术刀般的精准连杀两人，NAVI 已经站在捧起 Major 奖杯的边缘！",
        words = listOf(
            VocabWord(
                word = "anticipate",
                forms = listOf("anticipates"),
                phonetic = "/ænˈtɪsɪpeɪt/",
                level = CetLevel.CET6,
                pos = "v.",
                meaning = "预期；预料；预判",
                memoryTip = "anti(提前) + cip(抓取) + ate → 提前预判对手出点。",
                example = "He anticipated the late flank.",
            ),
            VocabWord(
                word = "eliminate",
                forms = listOf("eliminates"),
                phonetic = "/ɪˈlɪmɪneɪt/",
                level = CetLevel.CET6,
                pos = "v.",
                meaning = "消除；淘汰；（比赛中）击杀",
                memoryTip = "e(出) + limin(门槛) + ate → 踢出门槛之外 → 淘汰、击杀。",
                example = "NAVI eliminated every opponent without dropping a map.",
            ),
            VocabWord(
                word = "precision",
                phonetic = "/prɪˈsɪʒn/",
                level = CetLevel.CET6,
                pos = "n.",
                meaning = "精确；精准度",
                memoryTip = "pre(提前) + cis(切割) + ion → 手术刀般的精准。",
                example = "His crosshair placement demonstrated extraordinary precision.",
            ),
            VocabWord(
                word = "legacy",
                phonetic = "/ˈleɡəsi/",
                level = CetLevel.CET6,
                pos = "n.",
                meaning = "遗产；（留给后世的）传奇、历史地位",
                memoryTip = "联想 legend(传奇)，捧杯那一刻 s1mple 的历史传奇圆满。",
                example = "Winning undefeated cemented his legacy.",
            ),
        ),
    ),
)

private fun previewState(): VocabStateHolder {
    val scenes = sampleScenes()
    val state = VocabStateHolder(scenes, PreviewProgressStore())
    state.markWord(scenes[0].words[0], MasteryStatus.KILLED)
    state.markWord(scenes[0].words[1], MasteryStatus.KILLED)
    state.markWord(scenes[0].words[3], MasteryStatus.CLUTCH)
    state.markWord(scenes[1].words[0], MasteryStatus.CLUTCH)
    state.markWord(scenes[1].words[2], MasteryStatus.KILLED)
    return state
}

@Preview(name = "1_Listen", widthDp = 390, heightDp = 844, showBackground = true, backgroundColor = 0xFF12151A)
@Composable
fun ListenScreenPreview() {
    CsHudTheme {
        val state = previewState()
        Scaffold(
            containerColor = Hud.Bg,
            bottomBar = { HudNavigationBar(selected = HudTab.Listen, onSelect = {}) },
        ) { inner ->
            Box(Modifier.padding(inner).fillMaxSize()) {
                ListenScreen(state = state, player = null, onSpeak = {}, onWordClick = {})
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Preview(name = "2_WordSheet", widthDp = 390, heightDp = 844, showBackground = true, backgroundColor = 0xFF12151A)
@Composable
fun WordDetailSheetPreview() {
    CsHudTheme {
        val state = previewState()
        val scene = state.scenes.first()
        val word = scene.words[3] // spectacular
        Box(Modifier.fillMaxSize().background(Hud.Bg)) {
            Scaffold(
                containerColor = Hud.Bg,
                bottomBar = { HudNavigationBar(selected = HudTab.Listen, onSelect = {}) },
            ) { inner ->
                Box(Modifier.padding(inner).fillMaxSize()) {
                    ListenScreen(state = state, player = null, onSpeak = {}, onWordClick = {})
                }
            }
            // 暗化遮罩 + 底部抽屉卡片预览
            Box(
                Modifier
                    .fillMaxSize()
                    .background(Color.Black.copy(alpha = 0.62f))
            )
            Surface(
                color = Hud.Card,
                shape = RoundedCornerShape(topStart = 24.dp, topEnd = 24.dp),
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .fillMaxWidth(),
            ) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    BottomSheetDefaults.DragHandle(color = Hud.Amber.copy(alpha = 0.6f))
                    WordDetailContent(
                        word = word,
                        status = MasteryStatus.CLUTCH,
                        sourceScene = scene,
                        onSpeak = {},
                        onMark = {},
                        onJumpToScene = {},
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 20.dp)
                            .padding(bottom = 24.dp),
                    )
                }
            }
        }
    }
}

@Preview(name = "3_DrillQuiz", widthDp = 390, heightDp = 844, showBackground = true, backgroundColor = 0xFF12151A)
@Composable
fun DrillQuizPreview() {
    CsHudTheme {
        val state = previewState()
        Scaffold(
            containerColor = Hud.Bg,
            bottomBar = { HudNavigationBar(selected = HudTab.Drill, onSelect = {}) },
        ) { inner ->
            Box(Modifier.padding(inner).fillMaxSize()) {
                DrillScreen(
                    state = state,
                    onSpeak = {},
                    onJumpToScene = {},
                    initialMode = DrillMode.QUIZ,
                )
            }
        }
    }
}

@Preview(name = "4_Bank", widthDp = 390, heightDp = 844, showBackground = true, backgroundColor = 0xFF12151A)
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
