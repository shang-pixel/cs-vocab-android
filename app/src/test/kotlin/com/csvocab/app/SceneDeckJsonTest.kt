package com.csvocab.app

import com.csvocab.app.data.SceneRepository
import com.csvocab.app.ui.components.findWordMatches
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File

/**
 * 校验 app/src/main/assets/scenes.json 的数据完整性，
 * 确保每一个四六级词条都能在所属名场面的英文解说原句中被正确高亮命中。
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
    fun `scenes json parses cleanly with valid fields and zero duplicate ids`() {
        val deck = SceneRepository.decode(loadAssetsJson())
        assertTrue("Expected at least 6 highlight scenes", deck.scenes.size >= 6)

        val ids = deck.scenes.map { it.id }
        assertEquals("Scene IDs must be unique", ids.size, ids.distinct().size)

        val allWordKeys = mutableSetOf<String>()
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
                assertTrue("$key: phonetic blank", word.phonetic.isNotBlank())
                assertTrue("$key: meaning blank", word.meaning.isNotBlank())
                assertTrue("$key: memoryTip blank", word.memoryTip.isNotBlank())
            }
        }
        assertTrue("Expected at least 35 CET-4/6 words", allWordKeys.size >= 35)
    }

    @Test
    fun `every vocabulary word in scenes json matches inside its commentary`() {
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
}
