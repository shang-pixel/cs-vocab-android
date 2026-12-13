package com.csvocab.app

import com.csvocab.app.data.CetLevel
import com.csvocab.app.data.HighlightScene
import com.csvocab.app.data.InMemoryVocabRepository
import com.csvocab.app.data.MasteryStatus
import com.csvocab.app.data.VocabWord
import com.csvocab.app.data.WordCategory
import com.csvocab.app.viewmodel.VocabStateHolder
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDate

@OptIn(ExperimentalCoroutinesApi::class)
class VocabStateHolderTest {

    private fun fixtureScenes(): List<HighlightScene> = listOf(
        HighlightScene(
            id = "s1",
            event = "PW Shanghai Major 2024",
            year = 2024,
            eraTag = "CS2",
            player = "donk",
            team = "Team Spirit",
            map = "Mirage",
            calloutZone = "PALACE",
            stage = "PO",
            weapon = "AK-47",
            videoUrl = "",
            loopStartMs = 1000,
            loopEndMs = 5000,
            commentary = "Team Spirit palace relentless",
            translation = "绿龙宫殿毫不留情",
            words = listOf(
                VocabWord("spirit", emptyList(), "/s/", CetLevel.CET4, WordCategory.TEAM, "n.", "精神", "tip"),
                VocabWord("palace", emptyList(), "/p/", CetLevel.CET4, WordCategory.CALLOUT, "n.", "宫殿", "tip"),
            ),
        ),
        HighlightScene(
            id = "s2",
            event = "PGL Stockholm 2021",
            year = 2021,
            eraTag = "CS:GO",
            player = "s1mple",
            team = "NAVI",
            map = "Nuke",
            calloutZone = "VENT",
            stage = "GF",
            weapon = "AWP",
            videoUrl = "",
            loopStartMs = 1000,
            loopEndMs = 5000,
            commentary = "precision legacy",
            translation = "精准传奇",
            words = listOf(
                VocabWord("precision", emptyList(), "/p/", CetLevel.CET6, WordCategory.COMMENTARY, "n.", "精准", "tip"),
                VocabWord("legacy", emptyList(), "/l/", CetLevel.CET6, WordCategory.TEAM, "n.", "传奇", "tip"),
            ),
        ),
    )

    @Test
    fun `cloze attempts persist mastery and daily stats across full restart`() = runTest {
        val dispatcher = UnconfinedTestDispatcher(testScheduler)
        val repo = InMemoryVocabRepository()
        val scenes = fixtureScenes()
        val today = LocalDate.of(2026, 12, 13)

        val firstSession = VocabStateHolder(
            scenes = scenes,
            repository = repo,
            scope = TestScope(dispatcher),
            ioDispatcher = dispatcher,
            todayProvider = { today },
        )

        // 听解说填空：第一题答对（已斩杀），第二题答错（自动加入残局）
        firstSession.recordClozeAttempt(scenes[0].words[0], isCorrect = true)
        firstSession.recordClozeAttempt(scenes[0].words[1], isCorrect = false)
        firstSession.goTo(1)

        val todayStat = firstSession.todayRecord()
        assertEquals(2, todayStat.studiedCount)
        assertEquals(1, todayStat.masteredCount)
        assertEquals(1, todayStat.wrongCount)
        assertEquals(50, todayStat.headshotRatePct)
        assertEquals(1, firstSession.streakDays())

        // 模拟 App 彻底关闭后重新冷启动：从同一 Repository 加载
        val restartedSession = VocabStateHolder(
            scenes = scenes,
            repository = repo,
            scope = TestScope(dispatcher),
            ioDispatcher = dispatcher,
            todayProvider = { today },
        )

        assertEquals(1, restartedSession.currentIndex)
        assertEquals(MasteryStatus.KILLED, restartedSession.statusOf(scenes[0].words[0]))
        assertEquals(MasteryStatus.CLUTCH, restartedSession.statusOf(scenes[0].words[1]))
        assertEquals(MasteryStatus.NEW, restartedSession.statusOf(scenes[1].words[0]))
        assertEquals(2, restartedSession.todayRecord().studiedCount)
        assertEquals(50, restartedSession.todayRecord().headshotRatePct)

        val stats = restartedSession.computeStats()
        assertEquals(4, stats.totalWords)
        assertEquals(1, stats.killedWords)
        assertEquals(1, stats.clutchWords)
        assertEquals(2, stats.unlearnedWords)
        assertEquals(1, stats.commentaryCount)
        assertEquals(1, stats.calloutCount)
        assertEquals(2, stats.teamCount)
        assertTrue(restartedSession.lastSevenDays().size == 7)
    }
}
