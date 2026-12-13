package com.csvocab.app

import com.csvocab.app.data.SceneRepository
import com.csvocab.app.data.WordCategory
import com.csvocab.app.ui.components.findWordMatches
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File

/**
 * 校验 app/src/main/assets/scenes.json 的完整性：
 * 12 场名场面（含近五年 CS2/CS:GO 赛事）、解说词/地图报点/战队名三维度覆盖、
 * 零重复词条，且每个词条都能在其解说句中准确命中（确保精听高亮与听解说填空正常挖空）。
 */
class SceneDeckJsonTest {

    private fun loadAssetsJson(): String {
        val candidates = listOf(
            File("src/main/assets/scenes.json"),
            File("app/src/main/assets/scenes.json"),
        )
        val file = candidates.firstOrNull { it.exists() }
            ?: error("Cannot find scenes.json from ${File(".").absolutePath}")
        return file.readText(Charsets.UTF_8)
    }

    @Test
    fun `scenes json covers 12 scenes including recent 5-year CS2 events and all 3 categories`() {
        val deck = SceneRepository.decode(loadAssetsJson())
        assertTrue("Expected at least 12 highlight scenes", deck.scenes.size >= 12)

        val recentScenes = deck.scenes.count { it.year >= 2021 }
        assertTrue("Expected at least 7 scenes from 2021-2025, got $recentScenes", recentScenes >= 7)

        val ids = deck.scenes.map { it.id }
        assertEquals("Scene IDs must be unique", ids.size, ids.distinct().size)

        val allWordKeys = mutableSetOf<String>()
        val categories = mutableSetOf<WordCategory>()
        deck.scenes.forEach { scene ->
            assertTrue("${scene.id}: event blank", scene.event.isNotBlank())
            assertTrue("${scene.id}: player blank", scene.player.isNotBlank())
            assertTrue("${scene.id}: map blank", scene.map.isNotBlank())
            assertTrue("${scene.id}: commentary blank", scene.commentary.isNotBlank())
            assertTrue("${scene.id}: translation blank", scene.translation.isNotBlank())
            assertTrue(
                "${scene.id}: loopEndMs must exceed loopStartMs",
                scene.loopEndMs > scene.loopStartMs && scene.loopStartMs >= 0L,
            )
            assertTrue("${scene.id}: must have vocab words", scene.words.isNotEmpty())

            scene.words.forEach { word ->
                val key = word.word.lowercase()
                assertTrue("Duplicate vocab word across deck: $key", allWordKeys.add(key))
                categories += word.category
                assertTrue("$key: phonetic blank", word.phonetic.isNotBlank())
                assertTrue("$key: meaning blank", word.meaning.isNotBlank())
                assertTrue("$key: memoryTip blank", word.memoryTip.isNotBlank())
            }
        }
        assertTrue("Expected >= 85 distinct CET-4/6 words, got ${allWordKeys.size}", allWordKeys.size >= 85)
        assertEquals(
            "Deck must include COMMENTARY, CALLOUT, and TEAM vocabulary",
            setOf(WordCategory.COMMENTARY, WordCategory.CALLOUT, WordCategory.TEAM),
            categories,
        )
    }

    @Test
    fun `every vocabulary word in scenes json matches inside its commentary for highlighting and cloze`() {
        val deck = SceneRepository.decode(loadAssetsJson())
        deck.scenes.forEach { scene ->
            val matchedWords = findWordMatches(scene.commentary, scene.words)
                .map { it.word.word.lowercase() }
                .toSet()
            scene.words.forEach { vocab ->
                assertTrue(
                    "Scene '${scene.id}' commentary did not match word '${vocab.word}' (forms=${vocab.forms})",
                    vocab.word.lowercase() in matchedWords,
                )
            }
        }
    }

    @Test
    fun `every offline asset video referenced by scenes json exists and is a valid MP4`() {
        val assetsRoot = listOf(File("src/main/assets"), File("app/src/main/assets"))
            .firstOrNull { it.exists() }
            ?: error("Cannot find assets root")
        val deck = SceneRepository.decode(loadAssetsJson())
        deck.scenes.forEach { scene ->
            assertTrue(
                "Scene '${scene.id}' should default to offline asset:/// video, got ${scene.videoUrl}",
                scene.videoUrl.startsWith("asset:///videos/"),
            )
            val relPath = scene.videoUrl.removePrefix("asset:///")
            val mp4 = File(assetsRoot, relPath)
            assertTrue("Missing bundled MP4: ${mp4.path}", mp4.exists() && mp4.length() > 10_000L)
            val header = mp4.inputStream().use { ins -> ByteArray(12).also { ins.read(it) } }
            val ftyp = String(header, 4, 4, Charsets.US_ASCII)
            assertEquals("Invalid MP4 header in ${mp4.name}", "ftyp", ftyp)
        }
    }
}
