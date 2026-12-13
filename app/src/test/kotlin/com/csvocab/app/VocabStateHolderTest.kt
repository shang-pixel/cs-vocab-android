package com.csvocab.app

import com.csvocab.app.data.CetLevel
import com.csvocab.app.data.HighlightScene
import com.csvocab.app.data.MasteryStatus
import com.csvocab.app.data.ProgressStore
import com.csvocab.app.data.VocabWord
import com.csvocab.app.viewmodel.VocabStateHolder
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class VocabStateHolderTest {

    private class InMemoryProgressStore : ProgressStore {
        var index = 0
        val scenes = mutableMapOf<String, MasteryStatus>()
        val words = mutableMapOf<String, MasteryStatus>()
        override fun getCurrentIndex(): Int = index
        override fun setCurrentIndex(index: Int) { this.index = index }
        override fun getSceneStatus(sceneId: String): MasteryStatus? = scenes[sceneId]
        override fun setSceneStatus(sceneId: String, status: MasteryStatus) { scenes[sceneId] = status }
        override fun getWordStatus(word: String): MasteryStatus? = words[word.lowercase()]
        override fun setWordStatus(word: String, status: MasteryStatus) { words[word.lowercase()] = status }
        override fun setSceneAndWordsStatus(sceneId: String, words: List<String>, status: MasteryStatus) {
            scenes[sceneId] = status
            words.forEach { this.words[it.lowercase()] = status }
        }
    }

    private fun fixtureScenes(): List<HighlightScene> = listOf(
        HighlightScene(
            id = "s1",
            event = "MLG Columbus 2016",
            player = "coldzera",
            team = "Luminosity",
            map = "Mirage",
            stage = "SF",
            weapon = "AWP",
            videoUrl = "",
            loopStartMs = 1000,
            loopEndMs = 5000,
            commentary = "desperate incredible",
            translation = "绝望而不可思议",
            words = listOf(
                VocabWord("desperate", emptyList(), "/d/", CetLevel.CET4, "adj.", "绝望的", "tip"),
                VocabWord("incredible", emptyList(), "/i/", CetLevel.CET4, "adj.", "惊人的", "tip"),
            ),
        ),
        HighlightScene(
            id = "s2",
            event = "PGL Stockholm 2021",
            player = "s1mple",
            team = "NAVI",
            map = "Nuke",
            stage = "GF",
            weapon = "AWP",
            videoUrl = "",
            loopStartMs = 1000,
            loopEndMs = 5000,
            commentary = "precision legacy",
            translation = "精准传奇",
            words = listOf(
                VocabWord("precision", emptyList(), "/p/", CetLevel.CET6, "n.", "精准", "tip"),
                VocabWord("legacy", emptyList(), "/l/", CetLevel.CET6, "n.", "传奇", "tip"),
            ),
        ),
    )

    @Test
    fun `next and previous wrap around and persist index`() {
        val store = InMemoryProgressStore()
        val holder = VocabStateHolder(fixtureScenes(), store)

        assertEquals(0, holder.currentIndex)
        holder.previous()
        assertEquals(1, holder.currentIndex)
        assertEquals(1, store.index)

        holder.next()
        assertEquals(0, holder.currentIndex)
        assertEquals(0, store.index)

        assertTrue(holder.goToSceneById("s2"))
        assertEquals(1, holder.currentIndex)
    }

    @Test
    fun `marking scene propagates to all scene words and updates stats`() {
        val store = InMemoryProgressStore()
        val scenes = fixtureScenes()
        val holder = VocabStateHolder(scenes, store)

        holder.markScene(scenes[0], MasteryStatus.KILLED)
        assertEquals(MasteryStatus.KILLED, holder.sceneStatus["s1"])
        assertEquals(MasteryStatus.KILLED, holder.statusOf(scenes[0].words[0]))
        assertEquals(MasteryStatus.KILLED, holder.statusOf(scenes[0].words[1]))

        holder.markWord(scenes[1].words[0], MasteryStatus.CLUTCH)
        assertEquals(MasteryStatus.CLUTCH, holder.sceneStatus["s2"])

        val stats = holder.computeStats()
        assertEquals(4, stats.totalWords)
        assertEquals(2, stats.killedWords)
        assertEquals(1, stats.clutchWords)
        assertEquals(2, stats.cet4Total)
        assertEquals(2, stats.cet4Killed)
        assertEquals(2, stats.cet6Total)
        assertEquals(0, stats.cet6Killed)
        assertEquals(0.5f, stats.masteryRatio, 0.001f)
    }
}
