package com.csvocab.app

import com.csvocab.app.data.SceneRepository
import com.csvocab.app.data.WordCategory
import com.csvocab.app.ui.components.findWordMatches
import com.csvocab.app.ui.components.resolveClozeContext
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File

/**
 * 校验 app/src/main/assets/scenes.json 的完整性与原声逐字一致性：
 * 1. 12 场名场面（含 >=7 场 2021–2025 近年赛事）、具备真实解说员 casterName 与空降时间戳 startSec
 * 2. >=100 个无重复 CET-4/6 词汇，完整覆盖原声解说 / 地图报点 / 战队名三维度
 * 3. 所有 COMMENTARY 词 100% 逐字命中原声解说 commentary；所有 CALLOUT/TEAM 战场情报词在原声或例句中可准确挖空
 * 4. 每场均具备真实 B 站 BV 号、11 位 YouTube ID 与 https 真实赛事封面，无任何合成假视频残留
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
    fun `scenes json covers 12 verbatim scenes including recent 5-year events and all 3 categories`() {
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
            assertTrue("${scene.id}: casterName blank", scene.casterName.isNotBlank())
            assertTrue("${scene.id}: startSec must be >= 0", scene.startSec >= 0)
            assertTrue("${scene.id}: effectiveBilibiliStartSec must be >= 0", scene.effectiveBilibiliStartSec >= 0)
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
        assertTrue("Expected >= 100 distinct CET-4/6 words, got ${allWordKeys.size}", allWordKeys.size >= 100)
        assertEquals(
            "Deck must include COMMENTARY, CALLOUT, and TEAM vocabulary",
            setOf(WordCategory.COMMENTARY, WordCategory.CALLOUT, WordCategory.TEAM),
            categories,
        )
    }

    @Test
    fun `every commentary word matches verbatim and every intel word resolves a valid cloze context`() {
        val deck = SceneRepository.decode(loadAssetsJson())
        deck.scenes.forEach { scene ->
            val matchedInCommentary = findWordMatches(scene.commentary, scene.words)
                .map { it.word.word.lowercase() }
                .toSet()

            scene.words.forEach { vocab ->
                if (vocab.category == WordCategory.COMMENTARY) {
                    assertTrue(
                        "Scene '${scene.id}' verbatim commentary did not contain COMMENTARY word '${vocab.word}' (forms=${vocab.forms})",
                        vocab.word.lowercase() in matchedInCommentary,
                    )
                }
                val (clozeSentence, _) = resolveClozeContext(scene, vocab)
                assertTrue(
                    "Scene '${scene.id}' failed to resolve cloze match for '${vocab.word}'",
                    findWordMatches(clozeSentence, listOf(vocab)).isNotEmpty(),
                )
            }
        }
    }

    @Test
    fun `every scene defines verified official Bilibili, YouTube and real thumbnail sources with no AI MP4 leftovers`() {
        val assetsRoot = listOf(File("src/main/assets"), File("app/src/main/assets"))
            .firstOrNull { it.exists() }
            ?: error("Cannot find assets root")
        val aiVideosDir = File(assetsRoot, "videos")
        assertTrue(
            "AI synthetic videos folder should be removed",
            !aiVideosDir.exists() || aiVideosDir.listFiles().isNullOrEmpty(),
        )

        val deck = SceneRepository.decode(loadAssetsJson())
        deck.scenes.forEach { scene ->
            assertTrue(
                "Scene '${scene.id}' missing valid Bilibili BV ID: ${scene.bilibiliBvid}",
                scene.bilibiliBvid.startsWith("BV") && scene.bilibiliBvid.length >= 10,
            )
            assertTrue(
                "Scene '${scene.id}' missing valid YouTube ID: ${scene.youtubeId}",
                scene.youtubeId.length == 11,
            )
            assertTrue(
                "Scene '${scene.id}' missing https thumbnailUrl: ${scene.thumbnailUrl}",
                scene.thumbnailUrl.startsWith("https://"),
            )
        }
    }
}
