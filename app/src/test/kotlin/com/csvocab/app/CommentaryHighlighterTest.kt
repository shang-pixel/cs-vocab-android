package com.csvocab.app

import com.csvocab.app.data.CetLevel
import com.csvocab.app.data.HighlightScene
import com.csvocab.app.data.VocabWord
import com.csvocab.app.data.WordCategory
import com.csvocab.app.ui.components.buildClozeAnnotatedString
import com.csvocab.app.ui.components.extractFocusedContext
import com.csvocab.app.ui.components.findWordMatches
import com.csvocab.app.ui.components.partitionSceneWords
import com.csvocab.app.ui.components.resolveClozeContext
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class CommentaryHighlighterTest {

    private fun word(
        base: String,
        forms: List<String> = emptyList(),
        category: WordCategory = WordCategory.COMMENTARY,
        example: String = "",
    ) = VocabWord(
        word = base,
        forms = forms,
        phonetic = "/test/",
        level = CetLevel.CET6,
        category = category,
        pos = "v.",
        meaning = "测试",
        memoryTip = "记忆法",
        example = example,
    )

    @Test
    fun `matches base and inflected forms case-insensitively with word boundaries`() {
        val achieve = word("achieve", listOf("achieved", "achieving"))
        val claim = word("claim", listOf("claiming"))
        val text = "Cloud9 ACHIEVED greatness while reclaiming and claiming victory!"

        val matches = findWordMatches(text, listOf(achieve, claim))
        assertEquals(2, matches.size)
        assertEquals("ACHIEVED", text.substring(matches[0].start, matches[0].end))
        assertEquals("achieve", matches[0].word.word)
        assertEquals("claiming", text.substring(matches[1].start, matches[1].end))
        assertEquals("claim", matches[1].word.word)
    }

    @Test
    fun `cloze builder blanks inflected target word and restores it after answering`() {
        val dismantle = word("dismantle", listOf("dismantles"))
        val sentence = "donk dismantles FaZe from Canal!"

        val blanked = buildClozeAnnotatedString(sentence, dismantle, answered = false, isCorrect = false).text
        assertTrue(blanked.contains("[ ________ ]"))
        assertFalse(blanked.contains("dismantles"))

        val revealed = buildClozeAnnotatedString(sentence, dismantle, answered = true, isCorrect = true).text
        assertEquals(sentence, revealed)
    }

    @Test
    fun `prefers longest non-overlapping match when forms collide`() {
        val shortWord = word("shot")
        val longPhrase = word("shot clock")
        val text = "He beats the shot clock at B site."

        val matches = findWordMatches(text, listOf(shortWord, longPhrase))
        assertEquals(1, matches.size)
        assertEquals("shot clock", text.substring(matches[0].start, matches[0].end))
    }

    @Test
    fun `partitions verbatim commentary words from tactical intel callout words and resolves cloze fallback`() {
        val flawless = word("flawless", category = WordCategory.COMMENTARY)
        val arch = word("arch", category = WordCategory.CALLOUT, example = "Smoke Arch before executing A.")
        val scene = HighlightScene(
            id = "test",
            event = "Austin Major",
            player = "ZywOo",
            team = "Vitality",
            map = "Inferno",
            stage = "Final",
            weapon = "AWP",
            commentary = "It's all in a damn near flawless form!",
            translation = "近乎完美！",
            words = listOf(flawless, arch),
        )

        val (inCommentary, intel) = partitionSceneWords(scene)
        assertEquals(listOf(flawless), inCommentary)
        assertEquals(listOf(arch), intel)

        val (c1, from1) = resolveClozeContext(scene, flawless)
        assertTrue(from1)
        assertEquals(scene.commentary, c1)

        val (c2, from2) = resolveClozeContext(scene, arch)
        assertFalse(from2)
        assertEquals(arch.example, c2)
    }

    @Test
    fun `extractFocusedContext narrows multi-sentence speech to target sentence cleanly`() {
        val flawless = word("flawless")
        val speech = "It's all in a damn near flawless form! Poetic ending on Inferno! " +
            "And there is no denying that in the anatomy of Vitality, apEX and greatness are only one bone apart. " +
            "From the day he was born, this was his destiny!"
        val focused = extractFocusedContext(speech, flawless, maxChars = 155)
        assertTrue(focused.contains("flawless"))
        assertTrue(focused.length <= 155)
    }

    @Test
    fun `empty inputs return empty match list`() {
        assertTrue(findWordMatches("", listOf(word("insane"))).isEmpty())
        assertTrue(findWordMatches("going insane", emptyList()).isEmpty())
    }
}
